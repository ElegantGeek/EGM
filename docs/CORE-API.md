# egm-core 公共 API 参考

> 包名 `egm-core`（crate 名 `egm_core`），版本 `0.13.0`，许可证 Apache-2.0。
> 网络口径：纯 IPv4，只绑定 `NetworkConfig.addresses` 列出的具体 IPv4（默认 `["127.0.0.1"]`）。

## 1. 定位与边界

`egm-core` 是 MCP 服务端内核：基于 rmcp 3.16 提供协议握手、工具 / 资源 / 提示 / 补全登记、
鉴权、访问策略、并发上限与 stdio / Streamable HTTP 传输。企业能力（TLS / JWT / RBAC / 限流 / 审计 /
metrics / Tasks / OAuth）为可选 Cargo feature（默认 `enterprise` 汇总开启；`--no-default-features` 得纯核心）。
架构边界与 rmcp/axum/tower 重叠审计见 [`AUDIT-ARCHITECTURE.md`](AUDIT-ARCHITECTURE.md)。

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

// 链式构造器 ToolRegistration::new(...)，再补 title / output_schema / annotations / meta。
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
    .bind_addr("127.0.0.1:0")
    .bearer_token("egm_local_token");
builder.register_tool(reg)?;
let listed = builder.list_tools(); // Vec<ToolInfo>，含 name/description/input_schema/output_schema/annotations/meta/has_context/enabled
let _server = builder.build();
```

## 3. 工具结果类型与上下文

- `ToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>`。
- `ToolHandler = Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>`。
- `ContextToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResponse, String>> + Send>>`。
- `ContextToolHandler = Arc<dyn Fn(Value, ToolContext) -> ContextToolFuture + Send + Sync>`。
- `CallToolResult`、`CallToolResponse`、`ContentBlock` 由 `egm-core` 重导出（源自 rmcp）。
- `Ok(result)` 原样返回；`Err(msg)` 自动转为 `isError = true` 的错误结果；未知工具返回文本为
  `tool_not_found: <name>` 的错误结果；已注册但被禁用工具返回文本为 `tool_disabled: <name>` 的错误结果。

### 带上下文的工具：`ToolRegistration::with_context`

需要进度通知、取消检测、结构化日志、elicitation / sampling / roots 或 MRTR 回填的工具，
用 `with_context(name, description, input_schema, context_handler)` 注册；回调第二参为 `ToolContext`。

`ToolContext` 访问器：

| 访问器 | 说明 |
| --- | --- |
| `tool_name()` / `request_id()` | 工具名 / 请求 ID。 |
| `client_name()` / `client_version()` / `protocol_version()` | 客户端声明信息（可空）。 |
| `meta()` | 请求 `_meta` 对象（始终存在，可能为空）。 |
| `progress_token()` / `supports_progress()` | 进度令牌；是否可发送进度通知。 |
| `task_id()` / `task_context()` | 任务模式下的任务 ID / rmcp 任务上下文。 |
| `is_cancelled()` / `cancelled()` | 是否已被取消；取消令牌克隆（可在 `tokio::select!` 等待）。 |
| `input_responses()` / `request_state()` | MRTR 重试回填的 `inputResponses` / `requestState`。 |
| `report_progress(progress, total, message)` | 发送进度通知；无令牌 / 失败返回 `false`。 |
| `log(level, message)` | 发送结构化日志通知；被 `logging.enabled` 或级别过滤时返回 `false`。 |
| `elicit(message, requested_schema)` | 旧协议服务端主动 elicitation；现代协议返回 `elicitation_requires_input_required`。 |
| `sample(params)` | 旧协议服务端主动 sampling；现代协议返回 `sampling_requires_input_required`。 |
| `list_roots()` | 旧协议 roots 列表；现代协议返回 `roots_requires_input_required`。 |
| `request_task_input(key, request)` | 任务模式下发起 `input_required` 并等待 `tasks/update` 回填。 |

辅助函数：`elicitation_request(key, message, requested_schema)`、`sampling_request(...)`、
`roots_request(key)`、`input_required(requests, request_state)`（构造 MRTR `input_required` 结果）。

## 4. 服务器装配：`EgmServerBuilder`

| 方法 | 说明 |
| --- | --- |
| `new(name, version, instructions)` | 起步构造器；`instructions` 写入服务说明；默认网络 `["127.0.0.1"]`。 |
| `.bind_addr(addr)` | 解析 `host:port` 绑定地址（IPv4 / localhost）；未显式设置网络时据此推导地址列表；已设置网络时只更新端口。 |
| `.bearer_token(token)` | 设置静态 Bearer token；强制 Bearer，不允许匿名。 |
| `.instructions(text)` | 设置服务说明。 |
| `.network(NetworkConfig)` | 显式设置网络配置（只设 `addresses` 具体 IPv4 列表）。 |
| `.bind_addresses(ips)` | 绑定一组具体 IPv4（多选 / 全选 / 清空，去重保序）；空列表合法（不监听、启动保持停止、不报错）；非法项报错。 |
| `.from_config_json(json)` | 从配置 JSON 构造；非法配置返回 `Err`。 |
| `.register_tool(reg)` | 静态登记工具（严格重名拒绝）；工具名 1–64 且 `[A-Za-z0-9_.-]`（首字符字母/数字）；`input_schema` 必须对象，`output_schema`/`annotations`/`meta` 非 `Some` 时必须对象；失败返回 `Err`。 |
| `.register_resource(reg)` / `.register_template(reg)` / `.register_prompt(reg)` / `.register_completion(reg)` | 登记资源 / 模板 / 提示 / 补全。 |
| `.list_tools() -> Vec<ToolInfo>` | 当前已登记工具列表（宿主视图，含禁用项，按工具名排序，不含回调，`enabled` 恒输出）。 |
| `.page_size(n)` | 设置列表分页每页条数（`0` 不分页）。 |
| `.tasks(TasksConfig)` | 任务扩展配置（`enabled` / `poll_interval_ms` / `ttl_ms`）。 |
| `.rate_limit(RateLimitConfig)` | 令牌桶限流配置。 |
| `.audit(AuditConfig)` | 审计配置。 |
| `.jwt(JwtConfig)` | JWT Bearer 校验配置。 |
| `.tls(TlsConfig)` | TLS / mTLS 配置。 |
| `.logging_enabled(bool)` / `.elicitation_enabled(bool)` | 结构化日志通知 / 服务端 elicitation 开关。 |
| `.principals(impl IntoIterator<Item = PrincipalConfig>)` | RBAC 静态主体列表。 |
| `.oauth_protected_resource(ProtectedResourceConfig)` | OAuth 受保护资源元数据。 |
| `.access(AccessConfig)` | Host / 路径 / Origin 访问策略。 |
| `.build() -> EgmServer` | 装配服务器。 |

## 5. 已装配服务器：`EgmServer`

| 成员 | 说明 |
| --- | --- |
| `handler() -> Arc<EgmHandler>` | 处理器句柄。 |
| `registry() -> Arc<SharedRegistry>` | 注册表句柄。 |
| `list_tools() -> Vec<ToolInfo>` | 当前已登记工具列表（宿主视图，含禁用项，按工具名排序，不含回调；协议 `tools/list` 仅返回启用项）。 |
| `list_enabled_tools() -> Vec<ToolInfo>` | 仅启用工具列表（按工具名排序；与协议 `tools/list` 可见集合一致）。 |
| `status_json() -> Value` | 状态快照（见下）；不回显 token。`addrs` 为实际绑定的具体 IPv4 `ip:port` 列表。 |
| `metrics_json() -> Value` | 运行指标快照（见 §8）。 |
| `audit_tail(limit) -> Vec<AuditEntry>` | 最近 `limit` 条审计记录（按时间正序，旧→新）。 |
| `token() -> &str` | 当前生效 Bearer token。 |
| `from_config(EgmServerConfig)` / `from_config_json(json)` | 从配置构造。 |
| `serve_stdio()` / `serve_http()` | 以对应传输运行，直到关闭。 |
| `start_http() -> RunningServer` | 启动 HTTP 并返回运行句柄（端口 `0` 由系统分配并回读）；空地址列表不加载 TLS、不监听、返回 stopped 句柄；任一地址绑定失败整组回滚且不置 active。 |

### `status_json()` 快照键

顶层：`status`、`running`、`name`、`version`、`transport`、`scheme`（`https` / `http`）、
`addr`、`port`、`addrs`、`path`、`tools`（**启用**工具名列表）、`toolCount`（启用数量）、
`disabledTools`（禁用工具名列表）、`registeredToolCount`（静态 + 动态全部登记数量）、`concurrentRequests`、
`maxConcurrent`、`uptimeMs`。

- `capabilities`：`tools` / `resources` / `prompts` / `completion` / `logging` / `tasks` /
  `elicitation` / `pagination` / `notifications` / `subscriptions` / `context` / `rateLimit` /
  `audit` / `rbac` / `jwt` / `tls` / `mtls`。
- `pagination{pageSize}`、`tasks{enabled,pollIntervalMs,ttlMs,running}`、
  `audit{enabled,size,capacity}`、`security{principals,rbac,jwt,jwtAlgorithm,tls,clientAuth,rateLimit{enabled,requestsPerSecond,burst,perToken},audit}`、
  `metrics`（指标快照）。

## 6. 运行句柄：`RunningServer`

| 成员 | 说明 |
| --- | --- |
| `addr()` / `addrs()` | 实际监听首地址 / 全部具体 IPv4 `ip:port` 列表。 |
| `port()` / `token()` / `status_json()` | 实际端口 / Bearer token / 状态快照。 |
| `metrics_json()` / `audit_tail(limit)` | 指标快照 / 最近审计记录。 |
| `notify_resource_updated(uri)` | 运行期广播某资源已更新（`notifications/resources/updated`）。 |
| `registry() -> Arc<SharedRegistry>` | 运行中注册表句柄（空地址 stopped 句柄无监听，仍返回注册表供进程内查询）。 |
| `upsert_tool(reg) -> Result<ToolUpsertOutcome>` | 运行期插入/替换工具（同名保留既有 enabled；校验失败不改原条目、不广播）；便捷转发到注册表。 |
| `unregister_tool(name) -> bool` / `set_tool_enabled(name, enabled) -> bool` | 运行期卸载 / 启用开关；存在则返回 true；有效变更广播 `notifications/tools/list_changed`。 |
| `shutdown()` / `wait()` | 优雅关闭 / 等待运行结束。 |

## 7. 注册表与工具列表

- `ToolRegistration { name, title, description, input_schema, output_schema, annotations, meta, handler, context_handler }`；
  链式构造：`ToolRegistration::new(name, description, input_schema, handler)`、
  `with_context(...)`、`.with_title(...)`、`.with_output_schema(...)`、`.with_annotations(...)`、`.with_meta(...)`。
- `ToolInfo { name, title, description, input_schema, output_schema, annotations, meta, has_context, enabled }`：
  工具列表条目，不含回调，实现 `Serialize`；`Option` 字段缺省时跳过序列化；`has_context` 表示是否
  注册了带上下文处理器（进程内能力提示，不进入 MCP 线协议字段）；`enabled`（0.13.0）恒序列化。
  `EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` / `SharedRegistry::list_tools()`
  返回按工具名排序的宿主视图（含禁用项）；`SharedRegistry::list_enabled_tools()` /
  `EgmServer::list_enabled_tools()` 仅返回启用项。
- 工具名校验（0.13.0）：长度 1–64，字符仅 `[A-Za-z0-9_.-]`，首字符为 ASCII 字母或数字；空、空格、`/`、`:`、
  65 长度、`.`/`-` 开头拒绝。`register_tool` 严格重名报错；`upsert_tool` 同名替换返回
  `ToolUpsertOutcome::Replaced` 并保留旧 `enabled`，新插入返回 `Inserted`（`enabled=true`）。
- `SharedRegistry`：线程安全共享注册表；提供 `register_tool` / `upsert_tool` / `unregister_tool` /
  `set_tool_enabled` / `tool_enabled` / `list_tools` / `list_enabled_tools` / `tool_names` /
  `get_tool` / `tools_snapshot` / `register_resource` / `list_resources` / `read_resource` /
  `register_template` / `list_templates` / `register_prompt` / `list_prompts` / `get_prompt` /
  `register_completion` / `complete` / `subscribe_changes` / `subscribe_resource_updates` /
  `notify_resource_updated` / `notify_change`。
- 动态工具语义（0.13.0）：`upsert_tool` / `unregister_tool` / 有效 `set_tool_enabled` 广播
  `RegistryChange::Tools`（`notifications/tools/list_changed`）；同值 toggle / 无效卸载 / 校验失败不广播；
  禁用工具从 `tools/list` 过滤（分页仅基于启用集合）；`tools/call` 返回 `tool_disabled: <name>`；
  在途调用持有进入时 `ToolEntry` handler 快照，替换/卸载不影响已准入请求；动态工具不持久化。
- 其他描述符：`ResourceRegistration`、`ResourceTemplateRegistration`、`PromptRegistration`、
  `CompletionRegistration`。

鉴权与并发：Bearer 方案大小写不敏感（RFC 9110 / 6750）；自动生成 token 的随机源失败时 fail-closed；
`session.maxConcurrent` 许可绑定响应体生命周期，超限返回 503 `UNAVAILABLE`（`max_concurrent_reached`）。
任务路径另有独立 `ConcurrencyGate`（上限同为 `session.maxConcurrent`），物化任务无槽位返回
JSON-RPC `-32603` `max_concurrent_reached`，任务结束 / 取消 / 失败 / 超时后释放。
请求层级（启用对应 feature 时）：审计（最外层）→ 访问策略 → 鉴权 → RBAC → 限流 → 并发；OAuth 元数据路由仅经策略 + 审计层。

## 7.1 动态工具（0.13.0）

- Rust 侧动态工具入口：`SharedRegistry::{upsert_tool,unregister_tool,set_tool_enabled,tool_enabled,list_enabled_tools}`
  与 `RunningServer::{registry,upsert_tool,unregister_tool,set_tool_enabled}`；`upsert_tool` 同名替换保留旧 `enabled` 并返回
  `ToolUpsertOutcome::{Inserted,Replaced}`；有效变更广播 `notifications/tools/list_changed`。
- JNI 桥面：`EgmNative.upsertTool(handle, descriptorJson, handler)` / `unregisterTool` / `setToolEnabled` / `listTools`
  （总 14 个导出）；handler 为 Kotlin `EgmToolHandler`（独立 `GlobalRef`，不持锁回调）。
- Kotlin 门面：`EgmDynamicTool` + `EgmToolHandler`，`EgmServer.upsertTool` / `unregisterTool` / `setToolEnabled`；
  运行中 `listTools()` 读 native 完整注册表（含禁用项），未运行扫描 Builder；`status()` 实时刷新。
- 语义：禁用工具不出现在协议 `tools/list`，调用返回 `tool_disabled: <name>`；在途调用使用进入时 handler 快照；
  动态工具不持久化（stop/destroy 后丢失，重新 start 仅恢复 Builder 静态工具）。

## 8. 指标：`ServerMetrics`（`metrics` feature）

未启用 `metrics` 时 `ServerMetrics`、`metrics_json()` 与 `status_json()["metrics"]` 不编译/不出现；
`ToolOutcome` 为基础枚举始终可用。

- `record_http_request()` / `record_auth_failure()` / `record_rbac_denied()` / `record_rate_limited()` /
  `record_notification_sent()` / `record_task_created()`；
  `record_tool_call(tool, outcome, duration_ms)`，`ToolOutcome` ∈ `Ok` / `Error` / `Cancelled`。
- `snapshot_json()` 键：`requestsTotal`、`authFailures`、`rbacDenied`、`rateLimited`、
  `toolCalls{total,ok,error,cancelled}`、`tasksCreated`、`notificationsSent`、
  `tools:{name:{calls,errors,cancelled,avgMs}}`。

## 9. 网络与配置类型

- `NetworkConfig { addresses: Vec<String> }`；默认 `["127.0.0.1"]`。只绑定列出的具体 IPv4；
  空列表合法并解析为空监听集合（启动不监听、保持停止、`status_json()["running"] == false`）；非法项报错。
- `validate_bind_address(raw) -> Result<Ipv4Addr>`：严格 IPv4 校验；拒绝 IPv6、方括号、主机名、
  `0.0.0.0`、链路本地、组播、广播。
- `normalize_bind_addresses<S: AsRef<str>>(raw: &[S]) -> Result<Vec<String>>`：逐项校验、去重保序；空列表合法并返回 `[]`。
- `EgmConfig::from_json_str`：网络唯一键为 `network.addresses`；非法配置（`0.0.0.0`、旧网络键或
  `bind.address=0.0.0.0`）返回明确错误；`network.addresses=[]` 合法（0 项，不监听）；`{"network":{}}` 用默认；
  未配置 `network` 时可由 `bind.address` 推导地址列表。
- **严格校验（0.11.0 单一真源）**：根必须为 JSON 对象；`bind.port` 必须是 0..=65535 整数；`bind.path`
  非空且以 `/` 开头；`session.maxConcurrent` 正整数；`pagination.pageSize` 非负整数；布尔/字符串数组/数值
  类型非法均报错；`auth.jwt` 必须为对象；`auth.principals` 必须为数组、条目 `scopes` 全为字符串；主体
  `name` / `token` 非空且不重复、`token` 不得与 `auth.token` 重复；HS256 `secret` ≥ 32 字节；限流启用时
  `requestsPerSecond` 有限且 >0、`burst` 非负整数；`audit.capacity` ≥ 1；`tasks.pollIntervalMs` / `ttlMs`
  ≥ 1；TLS / OAuth / principals 约束同上。禁用的 feature 若在配置中启用对应模块，返回
  `... requires egm-core feature \`<name>\``。
- 已删除死配置 `SessionConfig.idle_timeout_ms` / `shutdown_timeout_ms`；JSON 中仍出现 `session.idleTimeoutMs`
  或 `session.shutdownTimeoutMs` 校验直接报错。公开校验入口：`validate_config_json(&str) -> Result<EgmConfig>`、
  `validate_config_summary(&str) -> Result<Value>`（JNI `validateConfig` 与 bin `egm-validate` 共用）。
- 配置类型：`EgmConfig` / `EgmServerConfig` / `AuthConfig` / `AccessConfig` / `SessionConfig` /
  `TasksConfig` / `PaginationConfig` / `LoggingConfig` / `PrincipalConfig` / `OAuthConfig` /
  `ProtectedResourceConfig` / `JwtConfig` / `JwtAlgorithm` / `RateLimitConfig` / `TlsConfig` /
  `ClientAuthMode` / `AuditConfig` / `Transport`；访问策略与令牌保险库由 `egm-host` 提供
  （`AccessPolicy` / `AccessPolicyConfig` / `PolicyDeny` / `TokenVault` / `ConcurrencyGate` /
  `Principal` / `PrincipalStore` / `RateLimiter` / `AuditLog` / `ServerMetrics` / `ToolOutcome`；`egm-host` 纯配置结构在 `config` 模块始终可用，实现模块按 feature 启用）。

### 错误码（JSON-RPC 正整数应用码）

| 码 | `egmCode` | HTTP | 说明 |
| --- | --- | --- | --- |
| 10001 | `PERMISSION_DENIED` | 401 | 缺 / 无效 Bearer；配 OAuth 元数据时 401 带 `WWW-Authenticate: Bearer resource_metadata="<path>"`。 |
| 10002 | `PERMISSION_DENIED` | 403 / 400 | RBAC 缺 scope（`reason:scope_required:<scope>`）或策略拒绝；fail-closed 非对象请求体：400，reason `invalid_json_body` / `invalid_request_body`（含 batch 数组）/ `missing_method`。 |
| 10003 | `UNAVAILABLE` | 503 | 并发已满（`max_concurrent_reached`）。 |
| 10004 | `RATE_LIMITED` | 429 | 限流（`retry_after_ms:<ms>`，附 `Retry-After`）。 |
| 10005 | `PAYLOAD_TOO_LARGE` | 413 | body 过大（`body_too_large`）。 |

## 10. 线程规则

所有公共类型可跨线程使用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
`ToolFuture` 为 `Send`，异步闭包内不得持有阻塞锁。
