//! EGM 宿主层 crate：端口探测绑定、访问策略、令牌保险库、并发闸门，
//! 以及限流、审计、RBAC、JWT、TLS 等安全基础件。
//!
//! # 快速上手
//!
//! ```no_run
//! use egm_host::{AccessPolicy, AccessPolicyConfig, ConcurrencyGate, TokenVault};
//!
//! let policy = AccessPolicy::new(AccessPolicyConfig::default());
//! assert!(policy.evaluate_path("/mcp").is_ok());
//!
//! let gate = ConcurrencyGate::new(16);
//! let _permit = gate.try_acquire().unwrap();
//!
//! let vault = TokenVault::new(None, 60_000);
//! let token = vault.issue("local-client");
//! assert!(vault.verify(&token));
//! ```
//!
//! 安全基础件示例：
//!
//! ```no_run
//! #[cfg(all(feature = "rate-limit", feature = "audit"))]
//! fn security_demo() {
//!     use egm_host::{AuditConfig, AuditLog, RateLimitConfig, RateLimiter};
//!
//!     let limiter = RateLimiter::new(RateLimitConfig {
//!         enabled: true,
//!         requests_per_second: 10.0,
//!         burst: 2,
//!     });
//!     assert!(limiter.check("client-1").is_ok());
//!
//!     let audit = AuditLog::new(AuditConfig::default());
//!     let _seq = audit.record(egm_host::AuditEntry {
//!         seq: 0,
//!         ts_ms: 0,
//!         kind: "rpc".to_string(),
//!         outcome: "ok".to_string(),
//!         status: Some(200),
//!         method: Some("tools/list".to_string()),
//!         path: None,
//!         tool: None,
//!         principal: None,
//!         detail: None,
//!         duration_ms: 1,
//!     });
//! }
//! ```

#![forbid(unsafe_code)]

pub mod concurrency;
pub mod config;
pub mod policy;
pub mod port;
pub mod token;

#[cfg(feature = "audit")]
pub mod audit;
#[cfg(feature = "jwt")]
pub mod jwt;
#[cfg(feature = "rate-limit")]
pub mod ratelimit;
#[cfg(feature = "rbac")]
pub mod rbac;
#[cfg(feature = "tls")]
pub mod tls;

pub use concurrency::ConcurrencyGate;
pub use config::{
    AuditConfig, ClientAuthMode, JwtAlgorithm, JwtConfig, RateLimitConfig, TlsConfig,
};
pub use policy::{AccessPolicy, AccessPolicyConfig, PolicyDeny};
pub use port::{
    BindError, BoundHttpListeners, bind_http_listener, bind_http_listeners, format_socket, now_ms,
    pick_free_port,
};
pub use token::{TokenRecord, TokenVault, token_fingerprint};

#[cfg(feature = "audit")]
pub use audit::{AuditEntry, AuditLog};
#[cfg(feature = "jwt")]
pub use jwt::{JwtClaims, verify_jwt};
#[cfg(feature = "rate-limit")]
pub use ratelimit::RateLimiter;
#[cfg(feature = "rbac")]
pub use rbac::{Principal, PrincipalStore, required_scope_for_rpc_method};
#[cfg(feature = "tls")]
pub use tls::build_tls_acceptor;
