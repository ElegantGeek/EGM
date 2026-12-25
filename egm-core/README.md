# egm-core

EGM（Elegant Geek MCP）协议内核：基于 [rmcp](https://crates.io/crates/rmcp) 3.x 实现的
**MCP 服务端 SDK**。宿主进程（Rust 嵌入或 JNI 桥接）通过公共 API 动态登记工具 / 资源 /
提示 / 补全，SDK 负责协议握手、统一信封、鉴权、访问策略、并发上限、审计落盘与
stdio / Streamable HTTP 传输。

> 本 crate 只提供协议与服务自身能力，**不内置任何业务工具**；演示工具仅存在于
> `examples/egm-demo-server`，用作 SDK 验证用例。

## 特性

- 动态注册表：工具 / 资源 / 资源模板 / 提示 / 补全，运行期线程安全登记；
- 统一 EGM 信封：`{ ok, data, error, nextActions }`，双份携带 `structuredContent` 与文本；
- 参数校验：内置最小 JSON Schema（type / required / enum / 范围 / 长度 / pattern / 嵌套）；
- 分页：游标（base64url JSON）、查询指纹、limit 变更检测、三页演示；
- 乐观锁：目标版本比对，冲突返回 `TARGET_VERSION_MISMATCH` 信封与重试 nextAction；
- preview → apply：预览不落盘，提交才写入；
- 宿主能力：强制 Bearer 金库（token 缺省自动生成；轮换预留）、访问策略（Host / 路径 / Origin）、并发闸口、
  环形审计 + JSONL 落盘 + 递归脱敏；
- 网络三模式：loopback / selected / all，纯 IPv4，多地址统一端口绑定，失败整组回滚；
- 双传输：stdio、Streamable HTTP（端口 `0` 由系统分配并回读）。

## 快速上手（Rust 嵌入，10 行内）

```rust,no_run
use std::sync::Arc;
use egm_core::{EgmServerBuilder, ToolFuture, ToolRegistration};
use serde_json::{json, Value};

let handler = Arc::new(|args: Value| -> ToolFuture {
    Box::pin(async move { Ok(json!({ "echo": args })) })
});
let reg = ToolRegistration {
    name: "echo".into(), title: None, description: "echo args".into(),
    input_schema: json!({ "type": "object" }), output_schema: None,
    annotations: None, middleware: None, handler,
};
let mut builder = EgmServerBuilder::new("egm-embed", "0.3.0", "embedded server")
    .bind_addr("127.0.0.1:0")
    .bearer_token("egm_local_token");
builder.register_tool(reg)?;
let _server = builder.build();
```

完整可运行示例见 `examples/rust-embed.rs`：

```bash
cargo run -p egm-core --example rust-embed
```

## 配置（SPEC §10 JSON）

`EgmConfig::from_json_str` 解析 camelCase 配置；缺省字段取默认值，未知字段忽略。

| 节 | 键 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `server` | `name` | string | `egm-server` | 服务名 |
| `server` | `version` | string | crate 版本 | 服务版本 |
| `server` | `instructions` | string | 无 | 服务说明 |
| `bind` | `address` | string | `127.0.0.1` | 绑定地址（兼容旧配置；未提供 `network` 时推导模式） |
| `bind` | `port` | number | `0` | `0` 表示系统分配并回读；多地址统一端口 |
| `bind` | `path` | string | `/mcp` | HTTP 路径 |
| `network` | `mode` | string | `loopback` | `loopback` / `selected` / `all`（纯 IPv4） |
| `network` | `selectedIps` | string[] | `[]` | 仅 `selected` 允许；勾选 IPv4 字面量（去重），空列表退化为回环；拒绝 IPv6 / 方括号 / 主机名 / 特殊地址 |
| `auth` | `enabled` | bool | `true` | 鉴权开关；0.2.0 起 `false` 启动即报错 |
| `auth` | `token` | string | 无 | 静态 Bearer token；缺省 / 空白自动生成 `egm_`+base64url(32B) |
| `auth` | `tokenTtlMs` | number | 无 | **预留未生效**：当前静态 token 不轮换 |
| `auth` | `gracePeriodMs` | number | `60000` | 旧 token 宽限（预留未生效） |
| `auth` | `allowAnonymous` | bool | `false` | 0.2.0 起 `true` 启动即报错：匿名访问被禁止 |
| `access` | `whitelistPaths` | string[] | `["/mcp"]` | 路径白名单 |
| `access` | `allowedOrigins` | string[] | `[]` | Origin 白名单；空=不校验 |
| `audit` | `enabled` | bool | `true` | 审计开关 |
| `audit` | `ringSize` | number | `1024` | 环形容量 |
| `audit` | `persistPath` | string | 无 | JSONL 落盘路径 |
| `session` | `maxConcurrent` | number | `16` | 在途并发上限 |
| `session` | `idleTimeoutMs` | number | `300000` | 空闲超时 |
| `session` | `shutdownTimeoutMs` | number | `10000` | 优雅关闭超时 |
| `middleware` | `paginationDefaultLimit` | number | `50` | 默认分页大小 |
| `middleware` | `optimisticLock` | bool | `true` | 乐观锁开关 |
| `middleware` | `previewDefault` | bool | `true` | 默认 preview 模式 |
| `middleware` | `schemaValidation` | bool | `true` | 参数校验开关 |
| `quota` | `maxIssues` | number | `32` | 单次错误 issue 上限 |
| `quota` | `maxIssuesCodepoints` | number | `16384` | issue 码点上限 |
| `metaTools` | `statusEnabled` | bool | `true` | `egm_server_status` 开关 |
| `metaTools` | `auditTailEnabled` | bool | `true` | `egm_audit_tail` 开关 |
| `tasks` | `enabled` | bool | `false` | tasks 扩展（`tasks/get`/`update`/`cancel`） |
| `elicitation` | `enabled` | bool | `true` |  elicitation 开关 |
| 根 | `transport` | string | `streamable-http` | `stdio` / `worker` / `streamable-http` |

## 公共 API 一览

### 服务器装配

- `EgmServerBuilder::new(name, version, description)`
- `.bearer_token(token)` / `.bind_addr(addr)` / `.instructions(text)`
- `.network(NetworkConfig)` / `.listen_loopback()` / `.listen_all()` / `.listen_selected(ips)`
- `.from_config_json(json)`
- `.register_tool(ToolRegistration)` / `.register_resource(ResourceRegistration)`
- `.register_template(ResourceTemplateRegistration)` / `.register_prompt(PromptRegistration)`
- `.register_completion(CompletionRegistration)`
- `.build() -> EgmServer`
- `EgmServer::from_config(EgmServerConfig)` / `EgmServer::from_config_json(json)`
- `EgmServer::handler() -> Arc<EgmHandler>` / `EgmServer::registry() -> Arc<SharedRegistry>`
- `EgmServer::status_json() -> Value` / `EgmServer::token() -> &str`
- `EgmServer::serve_stdio()` / `EgmServer::serve_http()` / `EgmServer::start_http() -> RunningServer`
- `RunningServer::{addr, port, addrs, mode, token, status_json, shutdown, wait}`（`addrs` 仅 IPv4 `ip:port`，状态 JSON 不回显 token）

### 注册表描述符

- `SharedRegistry`：`new / register_tool / get_tool / tools_snapshot / tool_names /
  register_resource / list_resources / read_resource / register_template / list_templates /
  register_prompt / list_prompts / get_prompt / register_completion / complete`
- `ToolRegistration` / `ToolEntry` / `ToolHandler` / `ToolFuture`
- `ResourceRegistration` / `ResourceTemplateRegistration` / `PromptRegistration` / `CompletionRegistration`

### 中间件与信封

- `Envelope`：`success / failure / with_next_actions / to_json / to_call_tool_result`
- `ErrorObject` / `Issue` / `IssueCode` / `Diagnostics` / `Severity`
- `NextAction` / `NextActionPurpose`
- `PaginationRequest` / `PageInfo` / `PaginateResult` / `CursorPayload` / `CursorError`
- `PreviewMode` / `ChangeItem` / `PreviewPlan` / `VersionMismatch`
- 函数：`validate_args / invalid_argument_envelope / cap_issues / paginate /
  query_fingerprint / encode_cursor / decode_cursor / check_target_version /
  new_target_version / version_mismatch_envelope`

### 宿主能力

- `TokenVault`：`from_static / new / issue / verify / rotate / records / save / load / digest_of`
- `AuditStore`：`new / record / tail / len / capacity / flush / redact_json`
- `AccessPolicy` / `AccessPolicyConfig` / `PolicyDeny`
- `ConcurrencyGate`：`new / try_acquire / max / in_flight`
- `AuditLog`（兼容旧名）/ `AuditEventKind`

### 配置类型

`EgmConfig`、`NetworkMode`、`NetworkConfig`、`AuthConfig`、`AccessConfig`、`AuditConfig`、
`SessionConfig`、`MiddlewareConfig`、`QuotaConfig`、`MetaToolsConfig`、`Transport`、`EgmServerConfig`。

## 线程规则

所有公共类型可跨线程使用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
回调返回的 `ToolFuture` 为 `Send`，异步闭包内不得持有阻塞锁。

## 已知限制

- **`logging/setLevel` 运行时改级不可用**：该扩展已被 SEP-2577 标记 deprecated；rmcp 3.16 仅对 legacy 生命周期版本路由该方法，现代版本（`2025-11-25`/`2026-07-28`）下调用回 `-32601`/404。日志级别仅内存留存、不落盘；替代方案是在启动配置中固定所需级别，本版本不提供经 MCP 运行时改级。
- **Tasks 无 `list` 入口**：rmcp 3.16 只暴露 `tasks/get`/`update`/`cancel`，未提供 `tasks/list` 钩子；任务状态保存在进程内存，进程退出即清空。
- **解析但预留未生效**：`session.idleTimeoutMs` / `session.shutdownTimeoutMs` 已解析但本版本未接入空闲回收与关闭超时；`auth.tokenTtlMs` / `auth.gracePeriodMs` 已解析但静态 token 不轮换；`transport=worker` 可解析为枚举但无独立 Worker 分支。
- **审计覆盖缺口**：401/403 拒绝路径当前不写审计；`AuditEventKind::{Auth, Policy, ServerStart, Shutdown}` 为预留变体、生产路径零发射；审计落盘 IO 失败当前被忽略（内存缓冲保留）；脱敏按键名子串匹配，值内夹带密钥不识别。
- **其他边界**：请求体大小由 rmcp 3.16 默认 `max_request_body_bytes = 4 MiB` 决定（超限 413），EGM 侧暂不可配；`pick_free_port` 存在探测-绑定窄竞态。
- stdio 响应可能并发乱序，接入方 MUST 按 JSON-RPC `id` 关联请求/响应。

## 版本与许可证

- 语义化版本：`0.3.0`（纯 IPv4 网络口径；0.3.0 破坏性收口）；
- 许可证：Apache-2.0。
- 测试：`cargo test -p egm-core` 21 passed，failed=0（workspace 合计 65 单测 + 3 doctest）。
