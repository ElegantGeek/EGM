//! 访问审计日志：环形队列、JSONL 追加落盘、令牌指纹（只存摘要，不泄露明文）。

use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};
use std::collections::VecDeque;
use std::fs::OpenOptions;
use std::io::Write;
use std::sync::{Arc, Mutex};

/// 单条审计记录。
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct AuditEntry {
    /// 递增序号（从 1 起，由 [`AuditLog::record`] 自动分配）。
    pub seq: u64,
    /// 记录时间（毫秒 Unix epoch，由 `record` 覆盖为当前时间）。
    pub ts_ms: u64,
    /// 事件类型（如 `rpc` / `auth` / `rate_limit`）。
    pub kind: String,
    /// 结果（如 `ok` / `denied` / `error`）。
    pub outcome: String,
    /// HTTP 状态码（可选）。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub status: Option<u16>,
    /// RPC 方法（可选）。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub method: Option<String>,
    /// 请求路径（可选）。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub path: Option<String>,
    /// 工具名（可选）。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub tool: Option<String>,
    /// 主体标识（可选；建议填 [`token_fingerprint`] 而非明文）。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub principal: Option<String>,
    /// 补充细节（可选）。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub detail: Option<String>,
    /// 耗时（毫秒）。
    pub duration_ms: u64,
}

/// 审计配置。
#[derive(Debug, Clone)]
pub struct AuditConfig {
    /// 是否启用入队；未启用时 `record` 仍分配序号但不进内存队列、不落盘。
    pub enabled: bool,
    /// 环形队列容量；超出后丢弃最旧记录。
    pub capacity: usize,
    /// 追加落盘路径（JSONL，每行一条）；写失败被忽略，不 panic。
    pub persist_path: Option<String>,
}

impl Default for AuditConfig {
    fn default() -> Self {
        Self {
            enabled: false,
            capacity: 256,
            persist_path: None,
        }
    }
}

#[derive(Debug)]
struct Inner {
    entries: VecDeque<AuditEntry>,
    seq: u64,
    cfg: AuditConfig,
}

/// 审计日志：内部 `Arc<Mutex<...>>`，`Clone` 后共享同一队列。
#[derive(Debug, Clone)]
pub struct AuditLog {
    inner: Arc<Mutex<Inner>>,
}

fn now_ms() -> u64 {
    std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

/// 令牌指纹：`sha256:` + SHA-256 前 12 位 hex，仅用于审计关联，不泄露明文。
pub fn token_fingerprint(token: &str) -> String {
    let hash = Sha256::digest(token.as_bytes());
    let hex: String = hash.iter().map(|b| format!("{:02x}", b)).collect();
    format!("sha256:{}", &hex[..12])
}

fn append_jsonl(path: &str, entry: &AuditEntry) -> std::io::Result<()> {
    let line = serde_json::to_string(entry)?;
    let mut file = OpenOptions::new().create(true).append(true).open(path)?;
    file.write_all(line.as_bytes())?;
    file.write_all(b"\n")?;
    Ok(())
}

impl AuditLog {
    /// 按配置构造审计日志。
    pub fn new(cfg: AuditConfig) -> Self {
        Self {
            inner: Arc::new(Mutex::new(Inner {
                entries: VecDeque::with_capacity(cfg.capacity),
                seq: 0,
                cfg,
            })),
        }
    }

    /// 审计是否启用。
    pub fn enabled(&self) -> bool {
        self.inner.lock().unwrap().cfg.enabled
    }

    /// 记录一条审计：自动分配递增 `seq`、覆盖 `ts_ms`；超容量丢弃最旧；
    /// 配置了 `persist_path` 时追加一行 JSONL（写失败忽略）。
    ///
    /// 返回分配到的序号。未启用时序号仍递增分配，但记录不入队、不落盘。
    pub fn record(&self, mut entry: AuditEntry) -> u64 {
        let (seq, persist_path) = {
            let mut inner = self.inner.lock().unwrap();
            inner.seq += 1;
            entry.seq = inner.seq;
            entry.ts_ms = now_ms();
            let seq = entry.seq;
            let mut persist_path = None;
            if inner.cfg.enabled && inner.cfg.capacity > 0 {
                while inner.entries.len() >= inner.cfg.capacity {
                    inner.entries.pop_front();
                }
                inner.entries.push_back(entry.clone());
                persist_path = inner.cfg.persist_path.clone();
            }
            (seq, persist_path)
        };
        // 落盘放在锁外，避免磁盘慢 I/O 串行阻塞所有请求；失败不影响主流程，静默忽略。
        if let Some(path) = persist_path {
            let _ = append_jsonl(&path, &entry);
        }
        seq
    }

    /// 最近 `limit` 条记录，按时间正序（旧 → 新）返回。
    pub fn tail(&self, limit: usize) -> Vec<AuditEntry> {
        let inner = self.inner.lock().unwrap();
        let n = limit.min(inner.entries.len());
        inner.entries.iter().rev().take(n).cloned().rev().collect()
    }

    /// 当前队列条数。
    pub fn len(&self) -> usize {
        self.inner.lock().unwrap().entries.len()
    }

    /// 配置容量。
    pub fn capacity(&self) -> usize {
        self.inner.lock().unwrap().cfg.capacity
    }

    /// 队列是否为空。
    pub fn is_empty(&self) -> bool {
        self.inner.lock().unwrap().entries.is_empty()
    }

    /// 全量重写为 JSONL（每行一条 `AuditEntry`）；覆盖已有文件。
    pub fn persist_to(&self, path: &str) -> std::io::Result<()> {
        let inner = self.inner.lock().unwrap();
        let mut file = OpenOptions::new()
            .create(true)
            .truncate(true)
            .write(true)
            .open(path)?;
        for entry in &inner.entries {
            let line = serde_json::to_string(entry)?;
            file.write_all(line.as_bytes())?;
            file.write_all(b"\n")?;
        }
        Ok(())
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use tempfile::TempDir;

    fn sample(kind: &str, outcome: &str, duration_ms: u64) -> AuditEntry {
        AuditEntry {
            seq: 0,
            ts_ms: 0,
            kind: kind.to_string(),
            outcome: outcome.to_string(),
            status: Some(200),
            method: Some("tools/list".to_string()),
            path: Some("/mcp".to_string()),
            tool: None,
            principal: Some(token_fingerprint("token-1")),
            detail: None,
            duration_ms,
        }
    }

    #[test]
    fn seq_increments_and_tail_order() {
        let log = AuditLog::new(AuditConfig {
            enabled: true,
            capacity: 10,
            persist_path: None,
        });
        let s1 = log.record(sample("rpc", "ok", 1));
        let s2 = log.record(sample("rpc", "ok", 2));
        let s3 = log.record(sample("rpc", "denied", 3));
        assert_eq!(s1, 1);
        assert_eq!(s2, 2);
        assert_eq!(s3, 3);
        assert_eq!(log.len(), 3);

        let tail = log.tail(2);
        assert_eq!(tail.len(), 2);
        assert_eq!(tail[0].seq, 2);
        assert_eq!(tail[1].seq, 3);
        // 时间正序：旧在前。
        assert!(tail[0].ts_ms <= tail[1].ts_ms);
    }

    #[test]
    fn ring_buffer_drops_oldest() {
        let log = AuditLog::new(AuditConfig {
            enabled: true,
            capacity: 3,
            persist_path: None,
        });
        for i in 0..5 {
            log.record(sample("rpc", "ok", i));
        }
        assert_eq!(log.len(), 3);
        let tail = log.tail(10);
        let seqs: Vec<u64> = tail.iter().map(|e| e.seq).collect();
        assert_eq!(seqs, vec![3, 4, 5]);
    }

    #[test]
    fn disabled_still_allocates_seq_but_not_enqueued() {
        let log = AuditLog::new(AuditConfig::default());
        assert!(!log.enabled());
        let s1 = log.record(sample("auth", "ok", 1));
        let s2 = log.record(sample("auth", "ok", 1));
        assert_eq!(s1, 1);
        assert_eq!(s2, 2);
        assert!(log.is_empty());
        assert_eq!(log.tail(10).len(), 0);
    }

    #[test]
    fn append_jsonl_on_record_and_persist_to_rewrite() {
        let dir = TempDir::new().unwrap();
        let append_path = dir.path().join("audit.jsonl");
        let log = AuditLog::new(AuditConfig {
            enabled: true,
            capacity: 8,
            persist_path: Some(append_path.to_string_lossy().to_string()),
        });
        for i in 0..3 {
            log.record(sample("rpc", "ok", i));
        }
        let lines: Vec<String> = std::fs::read_to_string(&append_path)
            .unwrap()
            .lines()
            .map(|l| l.to_string())
            .collect();
        assert_eq!(lines.len(), 3);
        for line in &lines {
            let entry: AuditEntry = serde_json::from_str(line).unwrap();
            assert!(entry.seq >= 1);
        }

        // persist_to 全量重写：条数与内存队列一致。
        let rewrite_path = dir.path().join("rewrite.jsonl");
        log.persist_to(rewrite_path.to_str().unwrap()).unwrap();
        let rewritten: Vec<String> = std::fs::read_to_string(rewrite_path)
            .unwrap()
            .lines()
            .map(|l| l.to_string())
            .collect();
        assert_eq!(rewritten.len(), 3);
    }

    #[test]
    fn fingerprint_format() {
        let fp = token_fingerprint("secret-token");
        assert!(fp.starts_with("sha256:"));
        assert_eq!(fp.len(), "sha256:".len() + 12);
        // 相同输入指纹稳定，不同输入指纹不同。
        assert_eq!(fp, token_fingerprint("secret-token"));
        assert_ne!(fp, token_fingerprint("other-token"));
    }
}
