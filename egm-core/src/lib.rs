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
//! let reg = ToolRegistration {
//!     name: "echo".into(),
//!     title: None,
//!     description: "echo the caller arguments".into(),
//!     input_schema: json!({ "type": "object" }),
//!     output_schema: None,
//!     annotations: None,
//!     handler,
//! };
//! let mut builder = EgmServerBuilder::new("egm-embed", "0.9.0", "embedded MCP server")
//!     .bearer_token("egm_local_token");
//! builder.register_tool(reg).unwrap();
//! let _server = builder.build();
//! ```
//!
//! ## 模块一览
//!
//! - [`config`]：全量运行配置与 JSON 解析；
//! - [`registry`]：动态注册表（工具/资源/模板/提示/补全）；
//! - [`host`]：TokenVault、AccessPolicy、ConcurrencyGate、空闲端口绑定；
//! - [`handler`]：rmcp `ServerHandler` 协议适配；
//! - [`server`]：构造器、启动与 [`RunningServer`] 句柄。
//!
//! 线程规则
//!
//! 所有公共类型在多线程下可用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
//! 回调返回的 [`ToolFuture`] 为 `Send`，异步闭包内不得持有阻塞锁。

#![forbid(unsafe_code)]

pub mod config;
pub mod handler;
pub mod host;
pub mod layers;
pub mod registry;
pub mod server;

pub use rmcp::model::{CallToolResult, ContentBlock};

pub use config::{
    AccessConfig, AuthConfig, EgmConfig, EgmServerConfig, NetworkConfig, Transport,
    normalize_bind_addresses, validate_bind_address,
};
pub use handler::EgmHandler;
pub use host::{AccessPolicy, AccessPolicyConfig, ConcurrencyGate, PolicyDeny, TokenVault};
pub use registry::{
    CompletionRegistration, PromptRegistration, ResourceRegistration, ResourceTemplateRegistration,
    SharedRegistry, ToolEntry, ToolFuture, ToolHandler, ToolInfo, ToolRegistration,
};
pub use server::{EgmServer, EgmServerBuilder, RunningServer};
