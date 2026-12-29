# egm-core

EGM（Elegant Geek MCP）协议内核：基于 [rmcp](https://crates.io/crates/rmcp) 3.x 实现的
**MCP 服务端 SDK**。宿主进程（Rust 嵌入或 JNI 桥接）通过公共 API 动态登记工具 / 资源 /
模板 / 提示 / 补全，SDK 负责协议握手、鉴权、访问策略、并发上限与 stdio / Streamable HTTP 传输。

> 本 crate 只提供协议与服务自身能力，**不内置任何业务工具**；业务工具由宿主通过注册表注入。

## 特性

- 动态注册表：工具 / 资源 / 资源模板 / 提示 / 补全，运行期线程安全登记。
- 工具回调返回原生 `rmcp::model::CallToolResult`；`Ok` 原样返回，`Err` 转为 `isError = true`
  错误结果；SDK 不做额外包装。
- 强制 Bearer 鉴权、具体 IPv4 地址列表绑定（纯 IPv4，多选、去重保序，默认 `["127.0.0.1"]`）、
  Host / 路径 / Origin 策略、并发闸门（许可随响应体 / SSE 流生命周期释放，覆盖工具执行期；超限
  503 `max_concurrent_reached`）、优雅关闭。`status_json()` 含 `status:"running"` /
  `running:true` / `concurrentRequests` / `maxConcurrent` 等。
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

let reg = ToolRegistration {
    name: "echo".into(),
    title: None,
    description: "echo args".into(),
    input_schema: serde_json::json!({ "type": "object" }),
    output_schema: None,
    annotations: None,
    handler,
};

let mut builder = EgmServerBuilder::new("egm-embed", "0.9.0", "embedded server")
    .bind_addr("127.0.0.1:0") // 兼容推导为 ["127.0.0.1"]
    .bearer_token("egm_local_token");
builder.register_tool(reg)?;
let _server = builder.build();
```

## 公共 API 一览

- 装配：`EgmServerBuilder::new` / `.bearer_token` / `.bind_addr` / `.instructions` /
  `.network` / `.bind_addresses` /
  `.from_config_json` / `.register_tool` / `.register_resource` / `.register_template` /
  `.register_prompt` / `.register_completion` / `.list_tools()` / `.build()`。
- 默认网络为 `["127.0.0.1"]`；只绑列出的具体 IPv4（去重、保序、空列表 / 非法项报错）。
- 工具列表：`EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` / `SharedRegistry::list_tools()`
  返回按名称排序的 `ToolInfo`（不含回调）。
- 服务器：`EgmServer`（`handler` / `registry` / `status_json` / `token` /
  `serve_stdio` / `serve_http` / `start_http`）；运行句柄 `RunningServer`（`addr` / `addrs` /
  `port` / `token` / `status_json` / `shutdown` / `wait`）。
- 登记模型：`ToolRegistration` / `ToolInfo` / `ToolEntry` / `ToolHandler` / `ToolFuture` /
  `ResourceRegistration` / `ResourceTemplateRegistration` / `PromptRegistration` /
  `CompletionRegistration` / `SharedRegistry`。
- 结果类型：重导出 `CallToolResult` / `ContentBlock`。
- 配置与网络：`EgmConfig` / `EgmServerConfig` / `NetworkConfig` /
  `AuthConfig` / `AccessConfig` / `SessionConfig` / `validate_bind_address` /
  `normalize_bind_addresses`。
- 完整字段与签名见 [`../docs/CORE-API.md`](../docs/CORE-API.md)。

## 线程规则

所有公共类型可跨线程使用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
回调返回的 `ToolFuture` 为 `Send`，异步闭包内不得持有阻塞锁。

## 版本与许可证

- 版本 `0.9.0`；许可证 Apache-2.0。
- 测试与验收以 `bash scripts/verify.sh` 实测为准。