//! EGM 宿主层 crate：端口探测绑定、访问策略、审计环形日志、令牌保险库、并发闸门
//! （契约见 `docs/INTERFACES.md` §2、`docs/SPEC.md` §7）。
//!
//! # 快速上手
//!
//! ```no_run
//! use egm_host::{AccessPolicy, AccessPolicyConfig, AuditEventKind, AuditStore, ConcurrencyGate, TokenVault};
//!
//! let policy = AccessPolicy::new(AccessPolicyConfig::default());
//! assert!(policy.evaluate_path("/mcp").is_ok());
//!
//! let gate = ConcurrencyGate::new(16);
//! let _permit = gate.try_acquire().unwrap();
//!
//! let vault = TokenVault::new(None, 60_000);
//! let token = vault.issue("demo-client");
//! assert!(vault.verify(&token));
//!
//! let audit = AuditStore::new(1024, None);
//! let _seq = audit.record(AuditEventKind::ToolCall, "demo", serde_json::json!({}));
//! ```

#![forbid(unsafe_code)]

pub mod audit;
pub mod concurrency;
pub mod policy;
pub mod port;
pub mod token;

pub use audit::{AuditEntry, AuditEventKind, AuditStore};
pub use concurrency::ConcurrencyGate;
pub use policy::{AccessPolicy, AccessPolicyConfig, PolicyDeny};
pub use port::{
    BindError, BoundHttpListeners, bind_http_listener, bind_http_listeners,
    bind_unspecified_listeners, format_socket, ipv6_loopback_available, now_ms, pick_free_port,
};
pub use token::{TokenRecord, TokenVault};
