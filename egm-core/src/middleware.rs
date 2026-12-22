//! 中间件层（SPEC §8）薄转发：统一信封、错误对象、nextActions、schema 校验、
//! 分页游标、乐观锁、preview→apply。
//!
//! 实现位于独立 crate [`egm-middleware`]；本模块仅做顶层 re-export，
//! 对外类型与语义与历史 Core 内置实现保持不变。
//!
//! [`egm-middleware`]: egm_middleware

pub use egm_middleware::*;
