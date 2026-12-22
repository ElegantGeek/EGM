//! 审计环形日志（SPEC §7.4）：环形缓冲 + JSONL 追加持久化 + 递归脱敏。

use chrono::Utc;
use serde::{Deserialize, Serialize};
use serde_json::Value;
use std::collections::VecDeque;
use std::io::Write;
use std::path::PathBuf;
use std::sync::Mutex;

/// 单条审计条目。
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct AuditEntry {
    /// 单调递增序号。
    pub seq: u64,
    /// ISO-8601 UTC 时间戳。
    pub ts: String,
    /// 会话标识。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub session_id: Option<String>,
    /// 请求标识。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub request_id: Option<Value>,
    /// 方法/事件名。
    pub method: String,
    /// 来源地址等客户端信息。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub client_info: Option<String>,
    /// 结果：`"ok"` | `"error"`。
    pub result: String,
    /// EGM 应用码（可选）。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub egm_code: Option<String>,
    /// 耗时（毫秒）。
    pub latency_ms: u64,
    /// 脱敏后的明细。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub detail: Option<Value>,
}

/// 审计事件类别。
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AuditEventKind {
    /// 服务启动。
    ServerStart,
    /// 工具调用。
    ToolCall,
    /// 协议事件。
    Protocol,
    /// 鉴权事件。
    Auth,
    /// 策略拒绝事件。
    Policy,
    /// 优雅关闭。
    Shutdown,
    /// 其他。
    Other,
}

impl AuditEventKind {
    /// snake_case 类别名。
    pub fn as_str(self) -> &'static str {
        match self {
            AuditEventKind::ServerStart => "server_start",
            AuditEventKind::ToolCall => "tool_call",
            AuditEventKind::Protocol => "protocol",
            AuditEventKind::Auth => "auth",
            AuditEventKind::Policy => "policy",
            AuditEventKind::Shutdown => "shutdown",
            AuditEventKind::Other => "other",
        }
    }
}

struct Inner {
    ring: VecDeque<AuditEntry>,
    next_seq: u64,
}

/// 审计存储：环形缓冲 + 可选 JSONL 持久化。
pub struct AuditStore {
    inner: Mutex<Inner>,
    ring_size: usize,
    persist_path: Option<PathBuf>,
}

fn now_iso() -> String {
    Utc::now().format("%Y-%m-%dT%H:%M:%S%.3fZ").to_string()
}

impl AuditStore {
    /// `persist_path = Some` 时：启动回载已有 JSONL（若存在），每次 record 追加一行。
    pub fn new(ring_size: usize, persist_path: Option<PathBuf>) -> Self {
        let ring_size = ring_size.max(1);
        let mut inner = Inner {
            ring: VecDeque::new(),
            next_seq: 1,
        };
        if let Some(path) = &persist_path {
            if let Ok(text) = std::fs::read_to_string(path) {
                for line in text.lines() {
                    if line.trim().is_empty() {
                        continue;
                    }
                    if let Ok(entry) = serde_json::from_str::<AuditEntry>(line) {
                        if entry.seq >= inner.next_seq {
                            inner.next_seq = entry.seq + 1;
                        }
                        if inner.ring.len() >= ring_size {
                            inner.ring.pop_front();
                        }
                        inner.ring.push_back(entry);
                    }
                }
            }
        }
        Self {
            inner: Mutex::new(inner),
            ring_size,
            persist_path,
        }
    }

    /// 记录事件：自动分配单调 seq、ts；detail 经脱敏。
    pub fn record(&self, kind: AuditEventKind, method: impl Into<String>, detail: Value) -> u64 {
        let mut detail = Self::redact_json(&detail);
        if let Value::Object(map) = &mut detail {
            map.insert(
                "eventKind".to_string(),
                Value::String(kind.as_str().to_string()),
            );
        }
        let session_id = detail.get("sessionId").and_then(|v| v.as_str()).map(String::from);
        let request_id = detail.get("requestId").cloned();
        let client_info = detail.get("clientInfo").and_then(|v| v.as_str()).map(String::from);
        let result = detail
            .get("result")
            .and_then(|v| v.as_str())
            .unwrap_or("ok")
            .to_string();
        let egm_code = detail.get("egmCode").and_then(|v| v.as_str()).map(String::from);
        let latency_ms = detail.get("latencyMs").and_then(|v| v.as_u64()).unwrap_or(0);

        let entry = AuditEntry {
            seq: 0,
            ts: now_iso(),
            session_id,
            request_id,
            method: method.into(),
            client_info,
            result,
            egm_code,
            latency_ms,
            detail: Some(detail),
        };
        self.record_entry(entry)
    }

    /// 写入完整条目：自动分配单调 seq；ts 为空则补当前时间；写环形缓冲 + 持久化。
    pub fn record_entry(&self, mut entry: AuditEntry) -> u64 {
        let mut inner = self.inner.lock().unwrap();
        let seq = inner.next_seq;
        inner.next_seq += 1;
        entry.seq = seq;
        if entry.ts.is_empty() {
            entry.ts = now_iso();
        }
        if inner.ring.len() >= self.ring_size {
            inner.ring.pop_front();
        }
        inner.ring.push_back(entry.clone());
        drop(inner);

        self.persist(&entry).ok();
        seq
    }

    /// 最近 `limit` 条，旧 → 新。
    pub fn tail(&self, limit: usize) -> Vec<AuditEntry> {
        let inner = self.inner.lock().unwrap();
        let n = limit.min(inner.ring.len());
        inner.ring.iter().rev().take(n).rev().cloned().collect()
    }

    pub fn len(&self) -> usize {
        self.inner.lock().unwrap().ring.len()
    }

    pub fn capacity(&self) -> usize {
        self.ring_size
    }

    /// 落盘当前环形缓冲（重写 JSONL），保证持久化完整。
    pub fn flush(&self) -> std::io::Result<()> {
        let Some(path) = &self.persist_path else {
            return Ok(());
        };
        let inner = self.inner.lock().unwrap();
        let mut out = String::new();
        for e in &inner.ring {
            if let Ok(line) = serde_json::to_string(e) {
                out.push_str(&line);
                out.push('\n');
            }
        }
        drop(inner);
        if let Some(parent) = path.parent() {
            if !parent.as_os_str().is_empty() {
                std::fs::create_dir_all(parent)?;
            }
        }
        std::fs::write(path, out)
    }

    /// 递归脱敏：键名含 token/secret/password/authorization/bearer（大小写不敏感）
    /// 的值替换为 `"***"`；超长字符串（>256 字符）截断。
    pub fn redact_json(v: &Value) -> Value {
        match v {
            Value::Object(map) => {
                let mut out = serde_json::Map::new();
                for (k, val) in map {
                    let lower = k.to_lowercase();
                    let sensitive = ["token", "secret", "password", "authorization", "bearer"]
                        .iter()
                        .any(|s| lower.contains(s));
                    if sensitive {
                        out.insert(k.clone(), Value::String("***".to_string()));
                    } else {
                        out.insert(k.clone(), Self::redact_json(val));
                    }
                }
                Value::Object(out)
            }
            Value::Array(arr) => Value::Array(arr.iter().map(Self::redact_json).collect()),
            Value::String(s) => {
                if s.chars().count() > 256 {
                    let truncated: String = s.chars().take(256).collect();
                    Value::String(format!("{}…", truncated))
                } else {
                    v.clone()
                }
            }
            _ => v.clone(),
        }
    }

    fn persist(&self, entry: &AuditEntry) -> std::io::Result<()> {
        let Some(path) = &self.persist_path else {
            return Ok(());
        };
        if let Some(parent) = path.parent() {
            if !parent.as_os_str().is_empty() {
                std::fs::create_dir_all(parent)?;
            }
        }
        let line = serde_json::to_string(entry)?;
        let mut f = std::fs::OpenOptions::new()
            .create(true)
            .append(true)
            .open(path)?;
        writeln!(f, "{}", line)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn redact_sensitive_keys_and_long_string() {
        let v = serde_json::json!({
            "token": "abc",
            "authorization": "Bearer xyz",
            "passwordHash": "h",
            "note": "ok",
            "nested": { "secret": "s", "keep": 1 },
            "long": "x".repeat(300)
        });
        let out = AuditStore::redact_json(&v);
        assert_eq!(out["token"], Value::String("***".into()));
        assert_eq!(out["authorization"], Value::String("***".into()));
        assert_eq!(out["passwordHash"], Value::String("***".into()));
        assert_eq!(out["nested"]["secret"], Value::String("***".into()));
        assert_eq!(out["nested"]["keep"], Value::from(1));
        assert_eq!(out["note"], Value::String("ok".into()));
        assert!(out["long"].as_str().unwrap().chars().count() <= 257);
    }

    #[test]
    fn ring_overwrite_and_tail_order() {
        let store = AuditStore::new(3, None);
        for i in 0..5 {
            store.record(
                AuditEventKind::ToolCall,
                "m",
                serde_json::json!({ "n": i }),
            );
        }
        assert_eq!(store.len(), 3);
        assert_eq!(store.capacity(), 3);
        let tail = store.tail(10);
        assert_eq!(tail.len(), 3);
        assert_eq!(tail[0].detail.as_ref().unwrap()["n"], serde_json::json!(2));
        assert_eq!(tail[2].detail.as_ref().unwrap()["n"], serde_json::json!(4));
        let seqs: Vec<u64> = tail.iter().map(|e| e.seq).collect();
        assert!(seqs.windows(2).all(|w| w[0] < w[1]));
    }

    #[test]
    fn persist_and_reload() {
        let path = std::env::temp_dir().join(format!(
            "egm-audit-persist-{}.jsonl",
            std::process::id()
        ));
        {
            let store = AuditStore::new(16, Some(path.clone()));
            store.record(
                AuditEventKind::Auth,
                "login",
                serde_json::json!({ "token": "secret", "n": 1 }),
            );
            store.record(
                AuditEventKind::ToolCall,
                "call",
                serde_json::json!({ "n": 2 }),
            );
            store.flush().unwrap();
        }
        let reloaded = AuditStore::new(16, Some(path.clone()));
        assert_eq!(reloaded.len(), 2);
        let tail = reloaded.tail(10);
        assert_eq!(tail[0].detail.as_ref().unwrap()["n"], serde_json::json!(1));
        assert_eq!(tail[0].detail.as_ref().unwrap()["token"], serde_json::json!("***"));
        let seq_before = tail[1].seq;
        reloaded.record(AuditEventKind::Other, "x", serde_json::json!({}));
        assert_eq!(reloaded.tail(1)[0].seq, seq_before + 1);
        let _ = std::fs::remove_file(&path);
    }
}
