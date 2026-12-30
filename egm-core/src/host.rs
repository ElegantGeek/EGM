//! 宿主层（SPEC §7）薄转发：TokenVault（静态/轮换）、AccessPolicy（路径白名单 / Origin）、
//! ConcurrencyGate（并发上限）、空闲端口绑定。
//!
//! 实现位于独立 crate [`egm-host`]；本模块仅做顶层 re-export，
//! 对外类型与语义与历史 Core 内置实现保持不变。
//!
//! [`egm-host`]: egm_host

pub use egm_host::*;

// 运行指标定义在 `crate::metrics`，在此一并转发以便上层统一通过 `host::*` 引用。
#[cfg(feature = "metrics")]
pub use crate::metrics::ServerMetrics;

/// 工具调用结果分类（核心状态/可选指标共享的基础枚举）。
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ToolOutcome {
    Ok,
    Error,
    Cancelled,
}
