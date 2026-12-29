# egm-core 公共 API 参考

> 包名 `egm-core`（crate 名 `egm_core`），版本 `0.8.0`，许可证 Apache-2.0。本文描述对外稳定面；
> 内部实现细节以源码为准。网络口径：纯 IPv4，只绑定一组勾选的具体 IPv4 地址（默认 `["127.0.0.1"]`）。

## 1. 定位与边界

`egm-core` 是 MCP 服务端内核：基于 rmcp 3.x 提供协议握手、工具 / 资源 / 提示 / 补全登记、
鉴权、访问策略、并发上限与 stdio / Streamable HTTP 传输。

- SDK **不内置业务工具**；业务能力由接入方经注册表描述符注入。
- SDK **不注册任何内置 MCP 工具**；`status_json()` 仅供宿主进程内查询。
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

let mut builder = EgmServerBuilder::new("egm-embed", "0.8.0", "embedded server")
    .bind_addr("127.0.0.1:0") // 兼容推导为 ["127.0.0.1"]
    .bearer_token("egm_local_token");
builder.register_tool(reg)?;
let _server = builder.build();
```


## 3. 工具结果类型

- `ToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>`。
- `ToolHandler = Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>`。
- `CallToolResult`、`ContentBlock` 由 `egm-core` 重导出（源自 rmcp）。
- `Ok(result)` 原样返回；`Err(msg)` 自动转为 `isError = true` 的错误结果；未知工具返回
  文本为 `tool_not_found: <name>` 的错误结果。`CallToolResult` 原样透传，不附加额外字段。

## 4. 服务器装配：`EgmServerBuilder`

| 方法 | 说明 |
| --- | --- |
| `new(name, version, instructions)` | 起步构造器；`instructions` 写入服务说明；默认网络为 `["127.0.0.1"]`。 |
| `.bind_addr(addr)` | 解析 `host:port` 绑定地址（IPv4 / localhost）；仅当尚未显式设置网络配置时按旧地址推导地址列表：`127.0.0.1`/`localhost`/`""` → `["127.0.0.1"]`，`0.0.0.0` 在启动校验阶段明确报错，其他 IPv4 → `[该地址]`。已调用 `.network()` / `.bind_addresses()` 或 JSON 已含 `network` 时，后续 `.bind_addr()` 只更新端口、不覆盖地址列表。 |
| `.bearer_token(token)` | 设置静态 Bearer token；强制 Bearer，不允许匿名。 |
| `.instructions(text)` | 设置服务说明。 |
| `.network(NetworkConfig)` | 显式设置网络配置（只设 `addresses` 具体 IPv4 列表）。 |
| `.bind_addresses(ips)` | 绑定一组勾选 IPv4 地址（`I: IntoIterator<Item = S>`, `S: Into<String>`）；多选、去重、保序，不自动叠加 `127.0.0.1`；空列表 / 非法项在 `start_http` 前报错。 |
| `.from_config_json(json)` | 从配置 JSON 构造；JSON 含 `network` 键即视为显式网络配置（后续 `.bind_addr()` 不覆盖）；非法配置（含空 `addresses`、`0.0.0.0`、旧 `network.mode` / `selectedIps`）返回 `Err`。 |
| `.register_tool(reg)` | 登记工具；重名 / 非法名返回 `Err`。 |
| `.register_resource(reg)` | 登记静态资源。 |
| `.register_template(reg)` | 登记资源模板。 |
| `.register_prompt(reg)` | 登记提示。 |
| `.register_completion(reg)` | 登记补全建议。 |
| `.build() -> EgmServer` | 装配服务器。 |

> 0.6.0 已移除 `.listen_all()` / `.listen_selected()` 与旧 `NetworkMode` 枚举；需要显式表达时使用
> `.bind_addresses(["127.0.0.1"])` 或 `.network(NetworkConfig { addresses })`。

## 5. 已装配服务器：`EgmServer`

| 成员 | 说明 |
| --- | --- |
| `handler() -> Arc<EgmHandler>` | 处理器句柄。 |
| `registry() -> Arc<SharedRegistry>` | 注册表句柄。 |
| `status_json() -> Value` | 运行态状态快照，字段契约：`status:"running"`、`running:true`、`name`、`version`、`transport`、`addr`、`port`、`addrs`、`path`、`tools`、`toolCount`、`concurrentRequests`、`maxConcurrent`、`uptimeMs`、`capabilities`；不含 `endpoint` 遗留字段、不输出 `mode`，不回显 token。`addrs` 为实际绑定的具体 IPv4 `ip:port` 列表，`addr` 为首地址便利字段，绝不出现 `0.0.0.0`。`concurrentRequests` 反映真实在途请求数（含正在执行的慢工具，直到响应体 / SSE 流关闭才释放并发许可）。 |
| `token() -> &str` | 当前生效 Bearer token（显式配置或自动生成）。 |
| `from_config(EgmServerConfig)` / `from_config_json(json)` | 从配置构造。 |
| `serve_stdio()` | 以 stdio 传输运行，直到关闭。 |
| `serve_http()` | 以 HTTP 传输运行，直到关闭。 |
| `start_http() -> RunningServer` | 启动 HTTP 服务并返回运行句柄（端口 `0` 由系统分配并回读）。 |

## 6. 运行句柄：`RunningServer`

| 成员 | 说明 |
| --- | --- |
| `addr()` / `addrs()` | 实际监听主地址（首地址 IPv4）/ 全部具体 IPv4 `ip:port` 列表（仅列出的地址，绝不出现 `0.0.0.0`）。 |
| `port()` | 实际端口。 |
| `token()` | 当前 Bearer token。 |
| `status_json()` | 状态快照 JSON。 |
| `shutdown()` / `wait()` | 优雅关闭 / 等待运行结束。 |

## 7. 注册表描述符

### `ToolRegistration`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `name` | `String` | 工具名；建议 snake_case，同一服务器内唯一。 |
| `title` | `Option<String>` | 人类可读标题。 |
| `description` | `String` | 工具说明。 |
| `input_schema` | `Value` | 入参 JSON Schema。 |
| `output_schema` | `Option<Value>` | 出参 JSON Schema。 |
| `annotations` | `Option<Value>` | 工具提示位 annotations。 |
| `handler` | `ToolHandler` | 调用回调。 |

### 其他描述符

- `ResourceRegistration { uri, name, title, description, mime_type, content }`
- `ResourceTemplateRegistration { uri_template, name, title, description, mime_type }`
- `PromptRegistration { name, title, description, arguments, messages: Vec<(String, String)> }`
- `CompletionRegistration { ref_kind, ref_name, values: Vec<String> }`
- `SharedRegistry`：线程安全共享注册表（Clone 廉价，内部 `Arc` 共享），提供登记与快照查询方法。
- `ToolEntry`：登记后不可变的工具条目。

鉴权与并发口径：Bearer 认证方案按 RFC 9110 / 6750 大小写不敏感（`bearer <token>`、`Bearer   <token>` 均接受）；自动生成 token 的随机源失败时 fail-closed panic，不以时间戳等弱熵兜底；`session.maxConcurrent` 的许可绑定到响应体生命周期，超限请求返回 503 `UNAVAILABLE`（`max_concurrent_reached`），覆盖工具真实执行期。

## 8. 网络与配置类型

- `NetworkConfig { addresses: Vec<String> }`；缺省 `["127.0.0.1"]`。只绑定列出的具体 IPv4
  （校验、去重、保序，不自动加 `127.0.0.1`，空列表报错）；`0.0.0.0` 及其它非法项在启动前报错。
- `validate_bind_address(raw) -> Result<Ipv4Addr>`：校验并规范化单个 IPv4 字面量；接受 `127.0.0.1`
  等回环地址，拒绝 IPv6、方括号、主机名、未指定地址、链路本地、组播、广播。
- `normalize_bind_addresses<S: AsRef<str>>(raw: &[S]) -> Result<Vec<String>>`：逐项校验、去重并
  保持首次出现顺序；空列表报错。Kotlin（Android AAR）侧保存前校验入口 `EgmNetworks.validateBindAddresses(...)`
  见 [`ANDROID.md`](ANDROID.md)。
- `EgmConfig::from_json_str`：唯一网络键为 `network.addresses`；旧 `network.mode` /
  `network.selectedIps` 明确返回 0.6.0 迁移错误（含 `network.addresses` 提示）；
  `{"network":{}}` 沿用安全默认；未配置 `network` 时由 `bind.address` 兼容推导（`0.0.0.0` 报错）。
- `EgmConfig` / `EgmServerConfig` / `AuthConfig` / `AccessConfig` / `SessionConfig` / `Transport`：
  配置模型；未知键忽略。
- 访问策略与令牌保险库等宿主件类型在 `egm-host` 提供，`egm-core` 薄转发：
  `AccessPolicy` / `AccessPolicyConfig` / `PolicyDeny` / `TokenVault` / `ConcurrencyGate`。

## 9. 线程规则

所有公共类型可跨线程使用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
回调返回的 `ToolFuture` 为 `Send`，异步闭包内不得持有阻塞锁。