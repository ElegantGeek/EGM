//! 审计环形缓冲（兼容 M1/M2 API），内部委托 [`crate::host::AuditStore`]。
//!
//! 保留旧入口：`AuditLog::new(capacity)`、`record(kind, tool, detail)`、
//! `tail(limit)`、`len()`、`is_empty()`；新增持久化/脱敏能力由底层 Store 提供。

use std::sync::Arc;

use serde_json::Value;

use crate::host::AuditStore;

/// 审计事件类型（与宿主层一致）。
pub use crate::host::AuditEventKind;

/// 线程安全的环形审计日志（包装 [`AuditStore`]）。
#[derive(Clone)]
pub struct AuditLog {
    store: Arc<AuditStore>,
    enabled: bool,
}

impl AuditLog {
    /// 构造内存环形缓冲（不持久化，默认开启）。
    pub fn new(capacity: usize) -> Arc<Self> {
        Arc::new(Self {
            store: Arc::new(AuditStore::new(capacity, None)),
            enabled: true,
        })
    }

    /// 构造带持久化路径的审计缓冲（默认开启）。
    pub fn with_persist(capacity: usize, persist_path: Option<std::path::PathBuf>) -> Arc<Self> {
        Arc::new(Self {
            store: Arc::new(AuditStore::new(capacity, persist_path)),
            enabled: true,
        })
    }

    /// 构造带开关的审计缓冲；`enabled = false` 时 `record` 直接丢弃，
    /// 且不回载既有 JSONL（持久化路径置空）。
    pub fn with_enabled(
        capacity: usize,
        persist_path: Option<std::path::PathBuf>,
        enabled: bool,
    ) -> Arc<Self> {
        let store_path = if enabled { persist_path } else { None };
        Arc::new(Self {
            store: Arc::new(AuditStore::new(capacity, store_path)),
            enabled,
        })
    }

    /// 底层 Store 句柄（供宿主层接入）。
    pub fn store(&self) -> &Arc<AuditStore> {
        &self.store
    }

    /// 写入一条审计记录；审计关闭时直接丢弃。
    pub fn record(&self, kind: AuditEventKind, tool: Option<&str>, detail: Value) {
        if !self.enabled {
            return;
        }
        let method = tool.unwrap_or_default().to_string();
        self.store.record(kind, method, detail);
    }

    /// 取最近 `limit` 条（时间正序），序列化为 JSON 值。
    pub fn tail(&self, limit: usize) -> Vec<Value> {
        self.store
            .tail(limit)
            .into_iter()
            .map(|e| serde_json::to_value(e).unwrap_or(Value::Null))
            .collect()
    }

    pub fn len(&self) -> usize {
        self.store.len()
    }

    pub fn is_empty(&self) -> bool {
        self.store.len() == 0
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn ring_buffer_drops_oldest_when_full() {
        let log = AuditLog::new(3);
        for i in 0..5 {
            log.record(AuditEventKind::Other, None, json!({ "i": i }));
        }
        let tail = log.tail(10);
        assert_eq!(tail.len(), 3);
        assert_eq!(tail[0]["detail"]["i"], json!(2));
        assert_eq!(tail[2]["detail"]["i"], json!(4));
    }

    #[test]
    fn tail_respects_limit() {
        let log = AuditLog::new(10);
        for i in 0..4 {
            log.record(AuditEventKind::Other, None, json!({ "i": i }));
        }
        assert_eq!(log.tail(2).len(), 2);
        assert_eq!(log.tail(100).len(), 4);
    }

    #[test]
    fn redacts_secrets() {
        let log = AuditLog::new(10);
        log.record(AuditEventKind::Auth, None, json!({ "token": "egm_secret", "note": "ok" }));
        let tail = log.tail(1);
        assert_eq!(tail[0]["detail"]["token"], json!("***"));
        assert_eq!(tail[0]["detail"]["note"], json!("ok"));
    }

    #[test]
    fn disabled_audit_drops_records() {
        let log = AuditLog::with_enabled(10, None, false);
        log.record(AuditEventKind::ToolCall, Some("demo"), json!({ "ok": true }));
        assert_eq!(log.len(), 0);
    }

    #[test]
    fn disabled_audit_does_not_reload_persist() {
        use std::sync::atomic::{AtomicU64, Ordering};
        static COUNTER: AtomicU64 = AtomicU64::new(0);
        let n = COUNTER.fetch_add(1, Ordering::SeqCst);
        let mut path = std::env::temp_dir();
        path.push(format!("egm-audit-disabled-{}-{}.jsonl", std::process::id(), n));

        // 开启落盘：写入一条并 flush，确保既有 JSONL 存在。
        let on = AuditLog::with_enabled(10, Some(path.clone()), true);
        on.record(AuditEventKind::Other, Some("seed"), json!({ "i": 1 }));
        on.store().flush().unwrap();
        assert_eq!(on.len(), 1);

        // 关闭审计：即便指向既有 JSONL，也不回载、不记录。
        let off = AuditLog::with_enabled(10, Some(path.clone()), false);
        assert_eq!(off.len(), 0);
        off.record(AuditEventKind::Other, Some("x"), json!({ "i": 2 }));
        assert_eq!(off.len(), 0);

        let _ = std::fs::remove_file(&path);
    }
}
