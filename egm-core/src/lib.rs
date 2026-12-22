//! # egm-core
//!
//! EGM（Elegant Geek MCP）协议内核：基于 [rmcp](https://crates.io/crates/rmcp) 3.x
//! 实现的 MCP 服务端 SDK。提供动态工具/资源/提示/补全登记、统一 EGM 信封、
//! Bearer 鉴权、访问策略、并发上限、审计落盘与 stdio / Streamable HTTP 传输。
//!
//! ## 快速上手（Rust 嵌入，10 行内）
//!
//! ```no_run
//! use std::sync::Arc;
//! use egm_core::{EgmServerBuilder, ToolRegistration, ToolFuture};
//! use serde_json::{json, Value};
//!
//! let handler = Arc::new(|args: Value| -> ToolFuture {
//!     Box::pin(async move { Ok(json!({ "echo": args })) })
//! });
//! let reg = ToolRegistration {
//!     name: "echo".into(),
//!     title: None,
//!     description: "echo the caller arguments".into(),
//!     input_schema: json!({ "type": "object" }),
//!     output_schema: None,
//!     annotations: None,
//!     middleware: None,
//!     handler,
//! };
//! let mut builder = EgmServerBuilder::new("egm-demo", "0.2.0", "demo server")
//!     .bearer_token("egm_local_token");
//! builder.register_tool(reg).unwrap();
//! let _server = builder.build();
//! ```
//!
//! ## 模块一览
//!
//! - [`config`]：全量运行配置与 SPEC §10 JSON 解析；
//! - [`registry`]：动态注册表（工具/资源/模板/提示/补全）；
//! - [`middleware`]：信封、错误对象、schema 校验、分页游标、乐观锁、preview→apply；
//! - [`host`]：TokenVault、AuditStore、AccessPolicy、ConcurrencyGate、空闲端口绑定；
//! - [`handler`]：rmcp `ServerHandler` 协议适配；
//! - [`server`]：构造器、启动与 [`RunningServer`] 句柄。
//!
//! ## 线程规则
//!
//! 所有公共类型在多线程下可用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
//! 回调返回的 [`ToolFuture`] 为 `Send`，异步闭包内不得持有阻塞锁。

#![forbid(unsafe_code)]

pub mod audit;
pub mod config;
pub mod handler;
pub mod host;
pub mod layers;
pub mod middleware;
pub mod registry;
pub mod server;

pub use audit::{AuditEventKind, AuditLog};
pub use config::{
    AccessConfig, AuditConfig, AuthConfig, EgmConfig, EgmServerConfig, MiddlewareConfig,
    MetaToolsConfig, NetworkConfig, NetworkMode, QuotaConfig, SessionConfig, Transport,
    validate_selected_ip,
};
pub use handler::EgmHandler;
pub use host::{
    AccessPolicy, AccessPolicyConfig, AuditStore, ConcurrencyGate, PolicyDeny, TokenVault,
};
pub use middleware::{
    cap_issues, ChangeItem, CursorError, CursorPayload, Diagnostics, Envelope, ErrorObject,
    Issue, IssueCode, NextAction, NextActionPurpose, PaginateResult, PageInfo, PaginationRequest,
    PreviewMode, PreviewPlan, Severity, VersionMismatch, check_target_version, decode_cursor,
    encode_cursor, invalid_argument_envelope, new_target_version, paginate, query_fingerprint,
    validate_args, version_mismatch_envelope,
};
pub use registry::{
    CompletionRegistration, PromptRegistration, ResourceRegistration,
    ResourceTemplateRegistration, SharedRegistry, ToolEntry, ToolFuture, ToolHandler,
    ToolRegistration,
};
pub use server::{EgmServer, EgmServerBuilder, RunningServer};

// 兼容旧版句柄类型名。
pub use audit::AuditLog as Audit;
