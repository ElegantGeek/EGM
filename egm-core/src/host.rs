//! 宿主层（SPEC §7）薄转发：TokenVault（静态/轮换）、AuditStore（环形 + JSONL 落盘 + 脱敏）、
//! AccessPolicy（路径白名单 / Origin）、ConcurrencyGate（并发上限）、空闲端口绑定。
//!
//! 实现位于独立 crate [`egm-host`]；本模块仅做顶层 re-export，
//! 对外类型与语义与历史 Core 内置实现保持不变。
//!
//! [`egm-host`]: egm_host

pub use egm_host::*;
