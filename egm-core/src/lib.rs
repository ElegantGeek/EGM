//! # egm-core
//!
//! EGM（Elegant Geek MCP）协议内核：基于 [rmcp](https://crates.io/crates/rmcp) 3.x
//! 实现的纯 MCP 服务端 SDK。提供动态工具/资源/提示/补全登记、原生 MCP 工具结果、
//! Bearer 鉴权、访问策略、并发上限与 stdio / Streamable HTTP 传输。
//!
//! ## 快速上手（Rust 嵌入，10 行内）
//!
//! ```no_run
//! use std::sync::Arc;
//! use egm_core::{EgmServerBuilder, ToolRegistration, ToolFuture, CallToolResult, ContentBlock};
//! use serde_json::{json, Value};
//!
//! let handler = Arc::new(|args: Value| -> ToolFuture {
//!     Box::pin(async move { Ok(CallToolResult::structured(json!({ "echo": args }))) })
//! });
//! let reg = ToolRegistration::new(
//!     "echo",
//!     "echo the caller arguments",
//!     json!({ "type": "object" }),
//!     handler,
//! );
//! let mut builder = EgmServerBuilder::new("egm-embed", "0.10.0", "embedded MCP server")
//!     .bearer_token("egm_local_token");
//! builder.register_tool(reg).unwrap();
//! let _server = builder.build();
//! ```
//!
//! ## 模块一览
//!
//! - [`config`]：全量运行配置与 JSON 解析；
//! - [`registry`]：动态注册表（工具/资源/模板/提示/补全）与变更广播；
//! - [`context`]：工具执行上下文（进度 / 取消 / 日志 / elicitation / sampling / roots / MRTR）；
//! - [`metrics`]：运行指标（请求数、工具调用统计、限流/鉴权计数）；
//! - [`host`]：TokenVault、AccessPolicy、ConcurrencyGate、RBAC / JWT / 限流 / 审计 / TLS；
//! - [`handler`]：rmcp `ServerHandler` 协议适配（分页 / 任务 / 订阅 / 通知）；
//! - [`server`]：构造器、启动与 [`RunningServer`] 句柄。
//!
//! 线程规则
//!
//! 所有公共类型在多线程下可用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
//! 回调返回的 [`ToolFuture`] 为 `Send`，异步闭包内不得持有阻塞锁。

#![forbid(unsafe_code)]

pub mod config;
pub mod context;
pub mod handler;
pub mod host;
pub mod layers;
#[cfg(feature = "metrics")]
pub mod metrics;
pub mod registry;
pub mod server;

pub use rmcp::model::{CallToolResponse, CallToolResult, ContentBlock};

pub use config::{
    AccessConfig, AuditConfig, AuthConfig, ClientAuthMode, EgmConfig, EgmServerConfig,
    JwtAlgorithm, JwtConfig, LoggingConfig, NetworkConfig, OAuthConfig, PaginationConfig,
    PrincipalConfig, ProtectedResourceConfig, RateLimitConfig, TasksConfig, TlsConfig, Transport,
    normalize_bind_addresses, validate_bind_address,
};
pub use context::{
    ContextToolFuture, ContextToolHandler, ToolContext, elicitation_request, input_required,
    roots_request, sampling_request,
};
pub use handler::EgmHandler;
#[cfg(feature = "audit")]
pub use host::AuditEntry;
#[cfg(feature = "rbac")]
pub use host::Principal;
#[cfg(feature = "metrics")]
pub use host::ServerMetrics;
pub use host::ToolOutcome;
pub use host::{AccessPolicy, AccessPolicyConfig, ConcurrencyGate, PolicyDeny, TokenVault};
pub use registry::{
    CompletionRegistration, PromptRegistration, RegistryChange, ResourceRegistration,
    ResourceTemplateRegistration, SharedRegistry, ToolEntry, ToolFuture, ToolHandler, ToolInfo,
    ToolRegistration, ToolUpsertOutcome,
};
pub use server::{EgmServer, EgmServerBuilder, RunningServer};
