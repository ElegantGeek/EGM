# egm-core 公共 API 参考

> 包名 `egm-core`（crate 名 `egm_core`），版本 `0.9.0`，许可证 Apache-2.0。
> 网络口径：纯 IPv4，只绑定 `NetworkConfig.addresses` 列出的具体 IPv4（默认 `["127.0.0.1"]`）。

## 1. 定位与边界

`egm-core` 是 MCP 服务端内核：基于 rmcp 3.x 提供协议握手、工具 / 资源 / 提示 / 补全登记、
鉴权、访问策略、并发上限与 stdio / Streamable HTTP 传输。

- SDK **不内置业务工具**；业务能力由接入方经注册表注入。
- SDK **不注册任何内置 MCP 工具**；`status_json()` / `list_tools()` 仅供宿主进程内查询。
- SDK **不提供 UI**；启停由宿主调用 Rust API 控制。

## 2. 快速上手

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
    .bind_addr("127.0.0.1:0")
    .bearer_token("egm_local_token");
builder.register_tool(reg)?;
let listed = builder.list_tools(); // Vec<ToolInfo>，含 name/description/input_schema/annotations
let _server = builder.build();
```

## 3. 工具结果类型

- `ToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>`。
- `ToolHandler = Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>`。
- `CallToolResult`、`ContentBlock` 由 `egm-core` 重导出（源自 rmcp）。
- `Ok(result)` 原样返回；`Err(msg)` 自动转为 `isError = true` 的错误结果；未知工具返回文本为
  `tool_not_found: <name>` 的错误结果。

## 4. 服务器装配：`EgmServerBuilder`

| 方法 | 说明 |
| --- | --- |
| `new(name, version, instructions)` | 起步构造器；`instructions` 写入服务说明；默认网络 `["127.0.0.1"]`。 |
| `.bind_addr(addr)` | 解析 `host:port` 绑定地址（IPv4 / localhost）；未显式设置网络时据此推导地址列表；已设置网络时只更新端口。 |
| `.bearer_token(token)` | 设置静态 Bearer token；强制 Bearer，不允许匿名。 |
| `.instructions(text)` | 设置服务说明。 |
| `.network(NetworkConfig)` | 显式设置网络配置（只设 `addresses` 具体 IPv4 列表）。 |
| `.bind_addresses(ips)` | 绑定一组具体 IPv4（多选、去重保序）；空列表 / 非法项在启动前报错。 |
| `.from_config_json(json)` | 从配置 JSON 构造；非法配置返回 `Err`。 |
| `.register_tool(reg)` | 登记工具；重名 / 非法名返回 `Err`。 |
| `.register_resource(reg)` / `.register_template(reg)` / `.register_prompt(reg)` / `.register_completion(reg)` | 登记资源 / 模板 / 提示 / 补全。 |
| `.list_tools() -> Vec<ToolInfo>` | 当前已登记工具列表（按工具名排序，不含回调）。 |
| `.build() -> EgmServer` | 装配服务器。 |

## 5. 已装配服务器：`EgmServer`

| 成员 | 说明 |
| --- | --- |
| `handler() -> Arc<EgmHandler>` | 处理器句柄。 |
| `registry() -> Arc<SharedRegistry>` | 注册表句柄。 |
| `list_tools() -> Vec<ToolInfo>` | 当前已登记工具列表（按工具名排序，不含回调；对应协议 `tools/list` 的进程内 API）。 |
| `status_json() -> Value` | 状态快照：`status`、`running`、`name`、`version`、`transport`、`addr`、`port`、`addrs`、`path`、`tools`、`toolCount`、`concurrentRequests`、`maxConcurrent`、`uptimeMs`、`capabilities`；不回显 token。`addrs` 为实际绑定的具体 IPv4 `ip:port` 列表。 |
| `token() -> &str` | 当前生效 Bearer token。 |
| `from_config(EgmServerConfig)` / `from_config_json(json)` | 从配置构造。 |
| `serve_stdio()` / `serve_http()` | 以对应传输运行，直到关闭。 |
| `start_http() -> RunningServer` | 启动 HTTP 并返回运行句柄（端口 `0` 由系统分配并回读）。 |

## 6. 运行句柄：`RunningServer`

| 成员 | 说明 |
| --- | --- |
| `addr()` / `addrs()` | 实际监听首地址 / 全部具体 IPv4 `ip:port` 列表。 |
| `port()` / `token()` / `status_json()` | 实际端口 / Bearer token / 状态快照。 |
| `shutdown()` / `wait()` | 优雅关闭 / 等待运行结束。 |

## 7. 注册表与工具列表

- `ToolRegistration { name, title, description, input_schema, output_schema, annotations, handler }`。
- `ToolInfo { name, title, description, input_schema, output_schema, annotations }`：工具列表条目，
  不含回调，实现 `Serialize`；`EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` /
  `SharedRegistry::list_tools()` 返回按工具名排序的列表。
- `SharedRegistry`：线程安全共享注册表；提供 `register_tool` / `list_tools` / `tool_names` /
  `get_tool` / `tools_snapshot` 及资源 / 模板 / 提示 / 补全登记与查询。
- 其他描述符：`ResourceRegistration`、`ResourceTemplateRegistration`、`PromptRegistration`、
  `CompletionRegistration`。

鉴权与并发：Bearer 方案大小写不敏感（RFC 9110 / 6750）；自动生成 token 的随机源失败时 fail-closed；
`session.maxConcurrent` 许可绑定响应体生命周期，超限返回 503 `UNAVAILABLE`（`max_concurrent_reached`）。

## 8. 网络与配置类型

- `NetworkConfig { addresses: Vec<String> }`；默认 `["127.0.0.1"]`。只绑定列出的具体 IPv4；
  空列表与非法项在启动前报错。
- `validate_bind_address(raw) -> Result<Ipv4Addr>`：严格 IPv4 校验；拒绝 IPv6、方括号、主机名、
  `0.0.0.0`、链路本地、组播、广播。
- `normalize_bind_addresses<S: AsRef<str>>(raw: &[S]) -> Result<Vec<String>>`：逐项校验、去重保序；空列表报错。
- `EgmConfig::from_json_str`：网络唯一键为 `network.addresses`；非法配置（空数组、`0.0.0.0`、
  旧网络键或 `bind.address=0.0.0.0`）返回明确错误；`{"network":{}}` 用默认；未配置 `network` 时可由
  `bind.address` 推导地址列表。
- 其他类型：`EgmConfig` / `EgmServerConfig` / `AuthConfig` / `AccessConfig` / `SessionConfig` /
  `Transport`；访问策略与令牌保险库由 `egm-host` 提供（`AccessPolicy` / `AccessPolicyConfig` /
  `PolicyDeny` / `TokenVault` / `ConcurrencyGate`）。

## 9. 线程规则

所有公共类型可跨线程使用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
`ToolFuture` 为 `Send`，异步闭包内不得持有阻塞锁。
