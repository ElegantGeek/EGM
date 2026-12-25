//! EGM 宿主层 crate：端口探测绑定、访问策略、令牌保险库、并发闸门。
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

#![forbid(unsafe_code)]

pub mod concurrency;
pub mod policy;
pub mod port;
pub mod token;

pub use concurrency::ConcurrencyGate;
pub use policy::{AccessPolicy, AccessPolicyConfig, PolicyDeny};
pub use port::{
    BindError, BoundHttpListeners, bind_http_listener, bind_http_listeners, format_socket, now_ms,
    pick_free_port,
};
pub use token::{TokenRecord, TokenVault};
