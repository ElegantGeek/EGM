# egm-core

EGM（Elegant Geek MCP）协议内核：基于 [rmcp](https://crates.io/crates/rmcp) 3.16 实现的
**MCP 服务端 SDK**。宿主进程（Rust 嵌入或 JNI 桥接）通过公共 API 动态登记工具 / 资源 /
模板 / 提示 / 补全，SDK 负责协议握手、鉴权、访问策略、并发上限与 stdio / Streamable HTTP 传输；
RBAC / JWT / TLS / 限流 / 审计 / 指标 / Tasks / OAuth 为可选 Cargo feature（默认 `enterprise` 开启）。

> 本 crate 只提供协议与服务自身能力，**不内置任何业务工具**；业务工具由宿主通过注册表注入。

## 特性

- 动态注册表：工具 / 资源 / 资源模板 / 提示 / 补全，运行期线程安全登记；工具支持 enabled 状态与运行期
  `upsert_tool` / `unregister_tool` / `set_tool_enabled` / `tool_enabled` / `list_enabled_tools`
  （工具名 `[A-Za-z0-9_.-]`，1–64，首字符字母/数字；同名替换保留 enabled；有效变更广播 tools list_changed）。
- 工具回调返回原生 `rmcp::model::CallToolResult`；`Ok` 原样返回，`Err` 转为 `isError = true`
  错误结果；SDK 不做额外包装。带上下文的回调经 `ContextToolHandler` 拿到 `ToolContext`
  （进度 / 取消 / 日志 / elicitation / sampling / roots / MRTR 回填）。
- 列表游标分页：`tools/list` / `resources/list` / `resources/templates/list` / `prompts/list`。
- 核心：强制 Bearer 鉴权、具体 IPv4 地址列表绑定（纯 IPv4，多选、去重保序，默认 `["127.0.0.1"]`）、
  Host / 路径 / Origin 策略、并发闸门（许可随响应体 / SSE 流生命周期释放，覆盖工具执行期；超限
  503 `max_concurrent_reached`）、基础状态快照（`status:"running"` / `running:true` /
  `concurrentRequests` / `maxConcurrent` / `capabilities` / `security`）、优雅关闭。
- 可选企业 feature：`tls` / `jwt` / `rbac` / `rate-limit` / `audit` / `metrics` / `tasks` / `oauth`
  （`enterprise` 汇总，默认开启；`--no-default-features` 得纯核心）。`status_json()` 的 `tasks` /
  `audit` / `metrics` 仅在对应 feature 开启时出现。
- 架构审计与 rmcp/axum/tower 边界：[`../docs/AUDIT-ARCHITECTURE.md`](../docs/AUDIT-ARCHITECTURE.md)。
- 双传输：stdio、Streamable HTTP（端口 `0` 由系统分配并回读）。

## 快速上手（Rust 嵌入）

```rust,ignore
use std::sync::Arc;
use egm_core::{CallToolResult, EgmServerBuilder, ToolFuture, ToolRegistration};
use serde_json::Value;

let handler: egm_core::ToolHandler = Arc::new(|args: Value| -> ToolFuture {
    Box::pin(async move {
        Ok(CallToolResult::structured(serde_json::json!({ "echo": args })))
    })
});

let reg = ToolRegistration::new(
    "echo",
    "echo args",
    serde_json::json!({ "type": "object" }),
    handler,
)
.with_title("Echo")
.with_output_schema(serde_json::json!({ "type": "object" }))
.with_meta(serde_json::json!({ "egm/taskSupport": "optional" }));

let mut builder = EgmServerBuilder::new("egm-embed", "0.13.0", "embedded server")
    .bind_addr("127.0.0.1:0") // 兼容推导为 ["127.0.0.1"]
    .bearer_token("egm_local_token");
builder.register_tool(reg)?;
let _server = builder.build();
```

## 公共 API 一览

- 装配：`EgmServerBuilder::new` / `.bearer_token` / `.bind_addr` / `.instructions` /
  `.network` / `.bind_addresses` / `.from_config_json` / `.register_tool` /
  `.register_resource` / `.register_template` / `.register_prompt` / `.register_completion` /
  `.page_size` / `.tasks` / `.rate_limit` / `.audit` / `.jwt` / `.tls` /
  `.logging_enabled` / `.elicitation_enabled` / `.principals` / `.oauth_protected_resource` / `.access` /
  `.list_tools()` / `.build()`。
- 默认网络为 `["127.0.0.1"]`；只绑列出的具体 IPv4（去重、保序、非法项报错）；空列表合法：不监听、启动保持停止（`status_json()["running"] == false`）。
- 工具列表：`EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` / `SharedRegistry::list_tools()`
  返回按名称排序的 `ToolInfo` 宿主视图（含禁用项；不含回调；含 `meta` / `has_context` / `enabled`）；
  `list_enabled_tools()` 仅启用项；协议 `tools/list` 过滤禁用工具后分页，禁用调用返回 `tool_disabled: <name>`。
- 服务器：`EgmServer`（`handler` / `registry` / `list_tools` / `list_enabled_tools` / `status_json` / `metrics_json` /
  `audit_tail` / `token` / `serve_stdio` / `serve_http` / `start_http`）；运行句柄 `RunningServer`（`addr` / `addrs` /
  `port` / `token` / `status_json` / `metrics_json` / `audit_tail` / `notify_resource_updated` / `registry` /
  `upsert_tool` / `unregister_tool` / `set_tool_enabled` / `shutdown` / `wait`）。
- 登记模型：`ToolRegistration` / `ToolInfo` / `ToolUpsertOutcome` / `ToolEntry` / `ToolHandler` / `ToolFuture` /
  `ContextToolHandler` / `ContextToolFuture` / `ToolContext` / `ResourceRegistration` /
  `ResourceTemplateRegistration` / `PromptRegistration` / `CompletionRegistration` / `SharedRegistry`。
- 结果类型：重导出 `CallToolResult` / `CallToolResponse` / `ContentBlock`。
- 配置与网络：`EgmConfig` / `EgmServerConfig` / `NetworkConfig` / `AuthConfig` / `AccessConfig` /
  `SessionConfig` / `TasksConfig` / `PaginationConfig` / `LoggingConfig` / `PrincipalConfig` /
  `OAuthConfig` / `RateLimitConfig` / `AuditConfig` / `JwtConfig` / `TlsConfig` / `validate_config_json` /
  `validate_config_summary` / `validate_bind_address` / `normalize_bind_addresses`；指标 `ServerMetrics`（`metrics` feature）/ `ToolOutcome`。
  配置校验唯一真源为 Rust `EgmConfig::from_json_str`，CLI `egm-validate` 复用同一入口。
- 完整字段与签名见 [`../docs/CORE-API.md`](../docs/CORE-API.md)。

## 线程规则

所有公共类型可跨线程使用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
回调返回的 `ToolFuture` 为 `Send`，异步闭包内不得持有阻塞锁。

## 版本与许可证

- 版本 `0.13.0`；许可证 Apache-2.0。
- 测试与验收以 `bash scripts/verify.sh` 实测为准。
