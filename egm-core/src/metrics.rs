//! 运行指标：原子计数 + 每工具统计（0.10.0）。
//!
//! 由 [`crate::handler::EgmHandler`] 持有，HTTP 中间件（鉴权 / RBAC / 限流 / 审计）共享同一个
//! `Arc<ServerMetrics>` 计数；通过 [`crate::handler::EgmHandler::metrics_json`] 与
//! `status_json()["metrics"]` 读取。

use std::collections::BTreeMap;
use std::sync::Mutex;
use std::sync::atomic::{AtomicU64, Ordering};

use serde_json::{Value, json};

/// 单工具调用统计。
#[derive(Debug, Clone, Copy, Default, PartialEq, Eq)]
pub struct ToolStat {
    pub calls: u64,
    pub errors: u64,
    pub cancelled: u64,
    pub total_ms: u64,
}

/// 工具调用结果分类（用于指标）。
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ToolOutcome {
    Ok,
    Error,
    Cancelled,
}

/// 服务器运行指标（线程安全，可 Clone 共享）。
#[derive(Debug, Default)]
pub struct ServerMetrics {
    requests_total: AtomicU64,
    auth_failures: AtomicU64,
    rbac_denied: AtomicU64,
    rate_limited: AtomicU64,
    tool_calls_total: AtomicU64,
    tool_calls_ok: AtomicU64,
    tool_calls_error: AtomicU64,
    tool_calls_cancelled: AtomicU64,
    tasks_created: AtomicU64,
    notifications_sent: AtomicU64,
    per_tool: Mutex<BTreeMap<String, ToolStat>>,
}

impl ServerMetrics {
    pub fn new() -> Self {
        Self::default()
    }

    pub fn record_http_request(&self) {
        self.requests_total.fetch_add(1, Ordering::Relaxed);
    }

    pub fn record_auth_failure(&self) {
        self.auth_failures.fetch_add(1, Ordering::Relaxed);
    }

    pub fn record_rbac_denied(&self) {
        self.rbac_denied.fetch_add(1, Ordering::Relaxed);
    }

    pub fn record_rate_limited(&self) {
        self.rate_limited.fetch_add(1, Ordering::Relaxed);
    }

    pub fn record_notification_sent(&self) {
        self.notifications_sent.fetch_add(1, Ordering::Relaxed);
    }

    pub fn record_task_created(&self) {
        self.tasks_created.fetch_add(1, Ordering::Relaxed);
    }

    /// 记录一次工具调用（含每工具统计与平均耗时）。
    pub fn record_tool_call(&self, tool: &str, outcome: ToolOutcome, duration_ms: u64) {
        self.tool_calls_total.fetch_add(1, Ordering::Relaxed);
        match outcome {
            ToolOutcome::Ok => self.tool_calls_ok.fetch_add(1, Ordering::Relaxed),
            ToolOutcome::Error => self.tool_calls_error.fetch_add(1, Ordering::Relaxed),
            ToolOutcome::Cancelled => self.tool_calls_cancelled.fetch_add(1, Ordering::Relaxed),
        };
        let mut map = self.per_tool.lock().expect("metrics lock poisoned");
        let stat = map.entry(tool.to_string()).or_default();
        stat.calls += 1;
        stat.total_ms += duration_ms;
        match outcome {
            ToolOutcome::Ok => {}
            ToolOutcome::Error => stat.errors += 1,
            ToolOutcome::Cancelled => stat.cancelled += 1,
        }
    }

    pub fn requests_total(&self) -> u64 {
        self.requests_total.load(Ordering::Relaxed)
    }

    pub fn rate_limited_total(&self) -> u64 {
        self.rate_limited.load(Ordering::Relaxed)
    }

    pub fn auth_failures_total(&self) -> u64 {
        self.auth_failures.load(Ordering::Relaxed)
    }

    /// 导出为 JSON（`metrics_json()` / `status_json()["metrics"]`）。
    pub fn snapshot_json(&self) -> Value {
        let tools: BTreeMap<String, Value> = {
            let map = self.per_tool.lock().expect("metrics lock poisoned");
            map.iter()
                .map(|(name, s)| {
                    let avg = if s.calls == 0 {
                        0.0
                    } else {
                        s.total_ms as f64 / s.calls as f64
                    };
                    (
                        name.clone(),
                        json!({
                            "calls": s.calls,
                            "errors": s.errors,
                            "cancelled": s.cancelled,
                            "avgMs": (avg * 100.0).round() / 100.0,
                        }),
                    )
                })
                .collect()
        };
        json!({
            "requestsTotal": self.requests_total.load(Ordering::Relaxed),
            "authFailures": self.auth_failures.load(Ordering::Relaxed),
            "rbacDenied": self.rbac_denied.load(Ordering::Relaxed),
            "rateLimited": self.rate_limited.load(Ordering::Relaxed),
            "toolCalls": {
                "total": self.tool_calls_total.load(Ordering::Relaxed),
                "ok": self.tool_calls_ok.load(Ordering::Relaxed),
                "error": self.tool_calls_error.load(Ordering::Relaxed),
                "cancelled": self.tool_calls_cancelled.load(Ordering::Relaxed),
            },
            "tasksCreated": self.tasks_created.load(Ordering::Relaxed),
            "notificationsSent": self.notifications_sent.load(Ordering::Relaxed),
            "tools": tools,
        })
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn records_tool_calls_and_exports_json() {
        let metrics = ServerMetrics::new();
        metrics.record_http_request();
        metrics.record_auth_failure();
        metrics.record_rbac_denied();
        metrics.record_rate_limited();
        metrics.record_tool_call("echo", ToolOutcome::Ok, 10);
        metrics.record_tool_call("echo", ToolOutcome::Error, 30);
        metrics.record_tool_call("slow", ToolOutcome::Cancelled, 100);
        metrics.record_task_created();
        metrics.record_notification_sent();
        let snapshot = metrics.snapshot_json();
        assert_eq!(snapshot["requestsTotal"], json!(1));
        assert_eq!(snapshot["authFailures"], json!(1));
        assert_eq!(snapshot["rbacDenied"], json!(1));
        assert_eq!(snapshot["rateLimited"], json!(1));
        assert_eq!(snapshot["toolCalls"]["total"], json!(3));
        assert_eq!(snapshot["toolCalls"]["ok"], json!(1));
        assert_eq!(snapshot["toolCalls"]["error"], json!(1));
        assert_eq!(snapshot["toolCalls"]["cancelled"], json!(1));
        assert_eq!(snapshot["tasksCreated"], json!(1));
        assert_eq!(snapshot["notificationsSent"], json!(1));
        assert_eq!(snapshot["tools"]["echo"]["calls"], json!(2));
        assert_eq!(snapshot["tools"]["echo"]["errors"], json!(1));
        assert_eq!(snapshot["tools"]["echo"]["avgMs"], json!(20.0));
        assert_eq!(snapshot["tools"]["slow"]["cancelled"], json!(1));
    }
}
