# egm-core 公共 API 参考

> 面向接入方的 Rust SDK 文档。包名 `egm-core`（crate 名 `egm_core`），语义化版本 `0.3.0`，
> 许可证 Apache-2.0。本文只描述对外稳定面；内部实现细节以源码为准。
> 网络口径：**纯 IPv4**（0.3.0 破坏性变更，已移除 IPv6 / 双栈 / 方括号解析）。

## 1. 定位与边界

`egm-core` 是 MCP 服务端内核：基于 rmcp 3.x 提供协议握手、动态工具/资源/提示/补全登记、
统一信封、鉴权、访问策略、并发上限、审计落盘与 stdio / Streamable HTTP 传输。

边界红线：

- SDK **不内置业务工具**；业务能力由接入方经注册表描述符注入。
- Core 内置且仅内置两个元工具：`egm_server_status`、`egm_audit_tail`（可经 `metaTools` 关闭）。
- 演示工具只存在于 `examples/egm-demo-server`，属于验证用例，不属于产品 API。

## 2. 快速上手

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

可运行示例：`egm-core/examples/rust-embed.rs`（`cargo run -p egm-core --example rust-embed`）。

## 3. 类型与方法

### 3.1 服务器装配：`EgmServerBuilder`

| 方法 | 签名 | 说明 |
| --- | --- | --- |
| `new` | `(name: impl Into<String>, version: impl Into<String>, description: impl Into<String>) -> Self` | 起步构造器 |
| `bearer_token` | `(mut self, token: impl Into<String>) -> Self` | 启用 Bearer 鉴权并设置静态 token；0.2.0 起强制 Bearer，不允许匿名 |
| `bind_addr` | `(mut self, addr: impl Into<String>) -> Self` | 解析单冒号 `host:port` 绑定地址（IPv4 / localhost）；由地址推导网络模式（兼容旧配置）；方括号 IPv6 / `SocketAddr` 不再解析，非法值保持原文、port=0，启动校验报错 |
| `network` | `(mut self, network: NetworkConfig) -> Self` | 显式设置网络模式与勾选 IPv4 IP |
| `listen_loopback` | `(mut self) -> Self` | 仅监听本机回环（`127.0.0.1`，纯 IPv4） |
| `listen_all` | `(mut self) -> Self` | 监听全部网卡（仅 `0.0.0.0` 单个 listener，纯 IPv4） |
| `listen_selected` | `(mut self, ips: impl IntoIterator<Item: Into<String>>) -> Self` | 监听回环 + 勾选 IPv4 IP；非法 / 特殊地址拒绝 |
| `instructions` | `(mut self, instructions: impl Into<String>) -> Self` | 设置服务说明 |
| `from_config_json` | `(json: &str) -> anyhow::Result<Self>` | 从 SPEC §10 JSON 构造 |
| `register_tool` | `(&mut self, reg: ToolRegistration) -> anyhow::Result<()>` | 登记工具；重名/非法名返回 Err |
| `register_resource` | `(&mut self, reg: ResourceRegistration)` | 登记静态资源 |
| `register_template` | `(&mut self, reg: ResourceTemplateRegistration)` | 登记资源模板 |
| `register_prompt` | `(&mut self, reg: PromptRegistration)` | 登记提示 |
| `register_completion` | `(&mut self, reg: CompletionRegistration)` | 登记补全建议 |
| `build` | `(self) -> EgmServer` | 装配服务器实例 |

### 3.2 服务器实例：`EgmServer`

| 方法 | 签名 | 说明 |
| --- | --- | --- |
| `from_config` | `(config: EgmServerConfig) -> Self` | 兼容旧版链式配置构造 |
| `from_config_json` | `(json: &str) -> anyhow::Result<Self>` | 从 SPEC §10 JSON 构造 |
| `handler` | `(&self) -> Arc<EgmHandler>` | 处理器句柄 |
| `registry` | `(&self) -> Arc<SharedRegistry>` | 注册表句柄（运行期动态登记） |
| `status_json` | `(&self) -> Value` | 运行态快照（地址/端口回读、工具清单、审计、并发、能力映射） |
| `token` | `(&self) -> &str` | 当前 Bearer token（Rust-only 场景读取；状态 JSON 不回显 token） |
| `serve_stdio` | `(self) -> impl Future<Output = anyhow::Result<()>>` | stdio 传输运行直到关闭 |
| `serve_http` | `(self) -> impl Future<Output = anyhow::Result<()>>` | HTTP 传输运行直到关闭 |
| `start_http` | `(self) -> impl Future<Output = anyhow::Result<RunningServer>>` | 启动 HTTP，返回运行句柄；端口 `0` 系统分配并回读 |

### 3.3 运行句柄：`RunningServer`

| 方法 | 签名 | 说明 |
| --- | --- | --- |
| `addr` | `(&self) -> String` | 实际监听主机（首地址主 IP，回读值，不含端口）；端口见 `port` |
| `port` | `(&self) -> u16` | 实际监听端口（统一回读值） |
| `addrs` | `(&self) -> Vec<String>` | 全部实际绑定 socket 地址串（仅 IPv4 `ip:port`） |
| `mode` | `(&self) -> String` | 网络模式：`loopback` / `selected` / `all` |
| `token` | `(&self) -> &str` | 当前 Bearer token（不回显进状态 JSON） |
| `status_json` | `(&self) -> Value` | 运行态快照 JSON（含 `mode` / `addrs` / `path` / `addr` / `port` / `endpoint`） |
| `shutdown` | `(&mut self) -> impl Future<Output = ()>` | 优雅关闭：取消在途会话并等待端口释放 |
| `wait` | `(self) -> impl Future<Output = ()>` | 阻塞等待服务结束 |

### 3.4 处理器：`EgmHandler`

| 方法 | 签名 | 说明 |
| --- | --- | --- |
| `new` | `(config: Arc<EgmConfig>, registry: Arc<SharedRegistry>, audit: Arc<AuditLog>, gate: Arc<ConcurrencyGate>) -> Self` | 通常由 `EgmServerBuilder` 装配 |
| `set_actual_addrs` | `(&self, addrs: Vec<SocketAddrV4>)` | 回写实际监听地址集合（IPv4；端口 MUST 回读） |
| `status_json` | `(&self) -> Value` | 运行态快照 JSON |
| `audit` | `(&self) -> Arc<AuditLog>` | 审计句柄 |
| `logger_level` | `(&self) -> Option<LoggingLevel>` | 当前日志级别（logging 已被 SEP-2577 标记 deprecated，仅兼容旧客户端） |

### 3.5 注册表与描述符

`SharedRegistry`（线程安全，`Clone` 廉价，内部 Arc 共享）：

| 方法 | 说明 |
| --- | --- |
| `new()` | 空注册表 |
| `register_tool(ToolRegistration) -> anyhow::Result<()>` | 工具名 snake_case 校验；重名拒绝 |
| `get_tool(&str) -> Option<ToolEntry>` | 按名取工具快照 |
| `tools_snapshot() -> Vec<ToolEntry>` | 全部工具（按名排序） |
| `tool_names() -> Vec<String>` | 工具名清单（按名排序） |
| `register_resource(ResourceRegistration)` | 静态资源登记 |
| `list_resources() -> Vec<ResourceRegistration>` | 资源清单 |
| `read_resource(&str) -> Option<ResourceRegistration>` | 按 URI 读取资源 |
| `register_template(ResourceTemplateRegistration)` | 模板登记 |
| `list_templates() -> Vec<ResourceTemplateRegistration>` | 模板清单 |
| `register_prompt(PromptRegistration)` | 提示登记 |
| `list_prompts() -> Vec<PromptRegistration>` | 提示清单 |
| `get_prompt(&str) -> Option<PromptRegistration>` | 按名取提示 |
| `register_completion(CompletionRegistration)` | 补全登记 |
| `complete(&str, &str, &str) -> Vec<String>` | 按引用类型/名 + 前缀过滤取建议 |

描述符字段：

- `ToolRegistration`：`name: String`、`title: Option<String>`、`description: String`、
  `input_schema: Value`、`output_schema: Option<Value>`、`annotations: Option<Value>`、
  `middleware: Option<Value>`、`handler: ToolHandler`。
- `ToolEntry`：内部工具条目（字段同描述符，`handler` 为 `pub(crate)`）。
- `ResourceRegistration`：`uri`、`name`、`title`、`description`、`mime_type`、`content`。
- `ResourceTemplateRegistration`：`uri_template`、`name`、`title`、`description`、`mime_type`。
- `PromptRegistration`：`name`、`title`、`description: Option<String>`、`arguments: Vec<Value>`、
  `messages: Vec<(String, String)>`（`(role, text)`）。
- `CompletionRegistration`：`ref_kind: String`（`prompt` / `resource`）、`ref_name: String`、`values: Vec<String>`。

回调类型：

- `ToolHandler = Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>`；
- `ToolFuture = Pin<Box<dyn Future<Output = Result<Value, String>> + Send>>`；
- 回调返回 `Ok(data)` 由 SDK 包统一信封；`Err(msg)` 映射 L2 `INTERNAL` 信封。

### 3.6 配置类型

| 类型 | 说明 |
| --- | --- |
| `EgmConfig` | 全量运行配置；`from_json_str(&str) -> anyhow::Result<Self>`；`bind_socket() -> String`；`resolve_listen_ips() -> anyhow::Result<Vec<Ipv4Addr>>`（纯 IPv4）；字段 `network: NetworkConfig` |
| `NetworkMode` | 枚举 `Loopback` / `Selected` / `All`；`as_str()` / `parse(&str) -> Option<Self>` |
| `NetworkConfig` | `mode: NetworkMode`、`selected_ips: Vec<String>`；`from_legacy_address(&str) -> Self`；`validate_selected_ip(&str) -> anyhow::Result<Ipv4Addr>`（拒绝 IPv6 / 主机名 / 特殊地址） |
| `AuthConfig` | 鉴权：`enabled`、`token`、`token_ttl_ms`、`grace_period_ms`、`allow_anonymous`；0.2.0 起 `enabled=false` / `allow_anonymous=true` 启动即报错 |
| `AccessConfig` | 访问：`whitelist_paths`、`allowed_origins`（Host 白名单由 host 层 `AccessPolicyConfig.allowed_hosts` 维护） |
| `AuditConfig` | 审计：`enabled`、`ring_size`、`persist_path` |
| `SessionConfig` | 会话：`max_concurrent`、`idle_timeout_ms`、`shutdown_timeout_ms` |
| `MiddlewareConfig` | 中间件：`pagination_default_limit`、`optimistic_lock`、`preview_default`、`schema_validation` |
| `QuotaConfig` | 配额：`max_issues`、`max_issues_codepoints` |
| `MetaToolsConfig` | 元工具：`status_enabled`、`audit_tail_enabled` |
| `Transport` | `StreamableHttp` / `Stdio` / `Worker`；`as_str() -> &'static str` |
| `EgmServerConfig` | 旧版链式配置（兼容 M1/M2）：`new / with_bearer_token / with_bind_addr / with_instructions / with_audit_capacity / into_egm_config` |

### 3.7 中间件与信封

- `Envelope`：`ok: bool`、`data: Option<Value>`、`error: Option<ErrorObject>`、
  `next_actions: Vec<NextAction>`。
  - `success(data)` / `failure(error)` / `with_next_actions(actions)`
  - `to_json() -> Value` / `to_call_tool_result() -> rmcp::model::CallToolResult`
- `ErrorObject`：`code`、`message`、`severity: Severity`、`recoverable`、
  `retry_same_arguments`、`issues: Vec<Issue>`、`issues_truncated`、`diagnostics: Option<Diagnostics>`。
  - `new(code, message, severity, recoverable)`：`retry_same_arguments=false`、`issues=[]`、
    `issues_truncated=false`、`diagnostics=None`；
  - `with_issues(issues, max_issues, max_codepoints)`：按配额截断并置 `issues_truncated`；
  - `diagnostics` 为公开字段，需要时直接赋值（如 `err.diagnostics = Some(Diagnostics{...})`），无专用构造方法。
- `Issue`：公开字段 `path`（JSON Pointer）、`code: IssueCode`、`message`；直接以结构体字面量构造
  `Issue { path, code, message }`，无 `new` 构造器。
- `IssueCode`：`Missing / UnknownField / DuplicateField / Type / Enum / Range / Format / Conflict`。
- `Diagnostics`：`workspace_id`、`edit_session_id`、`locator`、`current_target_version`、
  `conflicting_edit_index`、`failed_edit_index`、`failures`、`changed`（均可空）。
- `Severity`：`Info / Warning / Fatal`。
- `NextAction`：`tool`、`purpose: NextActionPurpose`、`description`、`arguments: Value`；
  `new(tool, purpose, arguments)` / `with_description(d)`。
- `NextActionPurpose`：`Continue / Retry / Restart`。
- 分页：`PaginationRequest{cursor, limit}`（`from_args(&Value)`）、`PageInfo{cursor, has_more, incomplete, limit}`、
  `PaginateResult<T>{items, page}`、`CursorPayload{offset, limit, fingerprint}`、`CursorError{Malformed, QueryChanged, LimitChanged}`。
- 乐观锁：`VersionMismatch{current}`、`check_target_version(Option<&str>, &str) -> Result<(), VersionMismatch>`、
  `new_target_version(seed: &[u8]) -> String`、`version_mismatch_envelope(current, expected: Option<&str>, tool: &str) -> Envelope`。
- preview：`PreviewMode{Preview, Apply}`（`from_args(&Value, preview_default)` / `as_str()`）、
  `ChangeItem{op, target, before, after}`、`PreviewPlan{summary, changes}`（`to_envelope(mode) -> Envelope`）。
- 函数：`validate_args(schema: &Value, args: &Value) -> Vec<Issue>`、
  `invalid_argument_envelope(issues, max_issues, max_codepoints) -> Envelope`、
  `cap_issues(issues, max_issues, max_codepoints) -> bool`、
  `paginate(items: &[T], req: &PaginationRequest, fingerprint: &str, default_limit: u32, max_limit: u32) -> Result<PaginateResult<T>, CursorError>`、
  `query_fingerprint(args: &Value, exclude: &[&str]) -> String`、
  `encode_cursor(offset: usize, limit: u32, fingerprint: &str) -> String`、
  `decode_cursor(cursor: &str) -> Result<CursorPayload, CursorError>`。

### 3.8 宿主能力

- `TokenVault`：
  - `from_static(token: impl Into<String>) -> Self`：静态常量时间比对；
  - `new(token_ttl_ms: Option<u64>, grace_period_ms: u64) -> Self`：轮换模式；
  - `issue(client_name: &str) -> String`、`verify(&str) -> bool`、`rotate() -> String`、
    `records() -> Vec<TokenRecord>`、`save(path) -> io::Result<()>`、`load(path) -> io::Result<Self>`；
  - 静态方法：`generate() -> String`、`digest_of(token: &str) -> String`（只落 SHA-256 摘要，不落明文）。
- `AuditStore`（egm-host）：`new(ring_size, persist_path)`、`record(kind, method, detail) -> u64`、
  `tail(limit) -> Vec<AuditEntry>`、`len() -> usize`、`capacity() -> usize`、`flush() -> io::Result<()>`、
  `redact_json(&Value) -> Value`（递归脱敏；超长字符串 >256 字符截断）。
- `AccessPolicy`：`new(AccessPolicyConfig)`、`evaluate_path(&str) -> Result<(), PolicyDeny>`、
  `evaluate_host(&str) -> Result<(), PolicyDeny>`（鉴权层之前校验，坏 Host 403）、
  `evaluate_origin(Option<&str>) -> Result<(), PolicyDeny>`；`AccessPolicyConfig.allowed_hosts`。
- `ConcurrencyGate`：`new(max: usize)`、`try_acquire() -> Result<OwnedSemaphorePermit, ()>`、
  `max() -> usize`、`in_flight() -> usize`。
- `AuditLog`（兼容旧名，`pub use audit::AuditLog as Audit`）：`new` / `with_persist` / `with_enabled(capacity, persist_path, enabled)` / `record` / `tail` / `len` / `is_empty` / `store`；`enabled=false` 时丢弃记录且不回载既有 JSONL。
- `AuditEventKind`：`ServerStart / ToolCall / Protocol / Auth / Policy / Shutdown / Other`；`as_str()`。
- 绑定（纯 IPv4）：`bind_http_listeners(&[Ipv4Addr], preferred_port, max_tries) -> Result<BoundHttpListeners, BindError>`（多地址统一端口，失败整组回滚）；`bind_http_listener(host, preferred_port, max_tries) -> io::Result<(TcpListener, SocketAddr)>`（`host` 仅接受 IPv4 字面量，IPv6 / 方括号 / 主机名 / 空串返回 `InvalidInput`）；`pick_free_port(host)` 同规则；`format_socket(ip: Ipv4Addr, port) -> String`（只输出 `ip:port`）；`BoundHttpListeners.listeners: Vec<(Ipv4Addr, TcpListener)>`。端口 `0` 由系统分配并回读真实 `SocketAddr`。0.3.0 已删除 `bind_unspecified_listeners` 与 `ipv6_loopback_available`，无 IPv6 降级 / 双栈分支。

## 4. 配置 JSON 字段（SPEC §10）

`EgmConfig::from_json_str` 解析 camelCase 键；缺省取默认值，未知字段忽略。

| 节 | 键 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `server` | `name` | string | `egm-server` | 服务名 |
| `server` | `version` | string | crate 版本 | 服务版本 |
| `server` | `instructions` | string | 无 | 服务说明 |
| `bind` | `address` | string | `127.0.0.1` | 绑定地址（兼容旧配置；未提供 `network` 时由该地址推导模式：`""` / `127.0.0.1` / `localhost` → loopback，`0.0.0.0` → all，其余 → selected 并回灌 IPv4 校验；IPv6 字面量 / `"::"` 直接报错） |
| `bind` | `port` | number | `0` | `0` 系统分配并回读；多地址统一端口 |
| `bind` | `path` | string | `/mcp` | HTTP 路径 |
| `network` | `mode` | string | `loopback` | `loopback` / `selected` / `all`（纯 IPv4） |
| `network` | `selectedIps` | string[] | `[]` | 仅 `selected` 允许；勾选 IPv4 字面量（去重），空列表退化为回环；拒绝 IPv6 字面量 / 方括号 / 主机名 / 未指定 / 链路本地 / 组播 / 广播 |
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
| `elicitation` | `enabled` | bool | `true` | elicitation 开关 |
| 根 | `transport` | string | `streamable-http` | `stdio` / `worker` / `streamable-http` |

## 5. 错误模型

### 5.1 分级

- **L1（JSON-RPC 错误）**：走报文 `error` 对象；传输/协议层拒绝在 L1 返回。
- **L2（EGM 业务信封）**：走 `tools/call` 结果，`isError=true`，`structuredContent` 携带 `Envelope`；
  同时 `content[0].text` 放同构紧凑 JSON。
- **L3（内部细节）**：宿主回调异常/内部错误只入审计，不外泄细节；映射 `INTERNAL`。

### 5.2 L1 标准码（SPEC §13.1 / §13.2）

| code | 名称 | 触发 |
| --- | --- | --- |
| `-32700` | Parse error | 报文不是合法 JSON |
| `-32600` | Invalid Request | 不是合法 JSON-RPC 请求 |
| `-32601` | Method not found | 方法未注册/不支持 |
| `-32602` | Invalid params | 参数缺失/类型错误/必填 `_meta` 缺失 |
| `-32603` | Internal error | SDK 内部未归类错误 |
| `-32020` | HeaderMismatch | 会话/协议头不一致；2026-07-28 无状态路径缺 `MCP-Protocol-Version` / `Mcp-Method` 头 |
| `-32021` | MissingRequiredClientCapability | 所需客户端能力未声明 |
| `-32022` | UnsupportedProtocolVersion | 协议版本不在支持集合 |

### 5.3 L2 EGM 应用码（SPEC §13.3）

| code | HTTP 映射 | 可重试（相同参数） | 说明 |
| --- | --- | --- | --- |
| `INVALID_ARGUMENT` | 400 | 否 | 参数缺失/类型/校验失败，`issues[].path` 定位 |
| `NOT_FOUND` | 404 | 否 | 目标对象/资源不存在 |
| `PERMISSION_DENIED` | 403 | 否 | 鉴权失败/策略拒绝/匿名访问被拒 |
| `CONFLICT` | 409 | 否 | 一般状态冲突（非版本类） |
| `TARGET_VERSION_MISMATCH` | 409 | 否 | targetVersion 陈旧；`diagnostics.currentTargetVersion` 回带当前版本 |
| `TIMEOUT` | 504 | 是 | 操作超时，可谨慎重试 |
| `UNAVAILABLE` | 503 | 是 | 并发上限/过载/依赖暂不可用 |
| `RATE_LIMITED` | 429 | 是 | 限流；退避后重试 |
| `INTERNAL` | 500 | 否 | 宿主回调异常/内部错误；细节入审计不外泄 |

### 5.4 传输层拒绝映射

| 场景 | HTTP | L1 应用码 | `data.egmCode` | 附加头 |
| --- | --- | --- | --- | --- |
| 无 Authorization / 坏 token | 401 | `10001` | `PERMISSION_DENIED` | `WWW-Authenticate: Bearer` |
| 路径 / Origin 策略拒绝 | 403 | `10002` | `PERMISSION_DENIED` | — |
| 并发上限 / 过载 | 503 | `10003` | `UNAVAILABLE` | — |

约束：`retrySameArguments = false` 时客户端 MUST NOT 原样重试；应用码为大写下划线字符串；
`-32020..-32099` 规范保留区间内 MUST NOT 自定义码。

**未知对象分流**：未注册的**方法**回 L1 `-32601`（Method not found）；未注册的**工具**不复用该码，回 L2 信封 `NOT_FOUND`（`isError:true` + `structuredContent.error.code=NOT_FOUND`），证据 `m2-core/11–12`。

## 6. 生命周期

1. **构造**：`EgmServerBuilder::new`（或 `from_config_json`）创建装配器；
2. **登记**：经 `register_*` 注入工具/资源/模板/提示/补全描述符；
3. **装配**：`build()` 得到 `EgmServer`，内部创建审计、金库、并发闸口与处理器；
4. **启动**：`start_http()` 返回 `RunningServer`（端口 `0` 回读），或 `serve_stdio()` / `serve_http()` 阻塞运行；
5. **运行**：工具回调在 Core 工作线程触发；审计环形写入，配置 `persistPath` 时追加 JSONL；
6. **关闭**：`RunningServer::shutdown` 优雅关闭，取消在途会话并等待端口释放；`wait` 阻塞至服务结束。

## 7. 线程规则

- 所有公共类型可跨线程使用；`SharedRegistry` / `AuditLog` / `TokenVault` 等内部以 `Arc<Mutex>` 共享。
- 工具回调在 Core 工作线程（tokio）触发；宿主实现 MUST 线程安全。
- 回调返回的 `ToolFuture` 为 `Send`；异步闭包内不得持有阻塞锁。
- 需要切主线程的逻辑由宿主自行派发；SDK 不做线程亲和假设。
- **响应关联（F5）**：rmcp 并发处理请求，stdio 下响应可能不按请求行序到达；接入方 MUST 按 JSON-RPC `id` 关联请求/响应，不得按行序配对。HTTP Streamable 路径同样以会话 + `id` 关联。

## 8. 能力实现矩阵

状态标注：**已实测** = 本机端到端证据通过；**已实现未实测** = 代码已接线、单测覆盖、端到端证据待补；**未实现** = rmcp 侧缺口或未接线。

| 能力 | 方法 / 通知 | 状态 | 备注 |
| --- | --- | --- | --- |
| 能力发现 | `server/discover` | 已实测 | 证据 `m2-core/02`；基线 `egm-proto/10–11` |
| 握手兼容 | `initialize` | 已实测 | 证据 `m2-core/01`；基线 `egm-proto/01` |
| 工具列举 | `tools/list` | 已实测 | 证据 `m2-core/03`；宿主工具 + 元工具合并 |
| 工具调用 | `tools/call` | 已实测 | 证据 `m2-core/13–20`；成功 / L2 错误 / 校验信封 |
| 资源列举 | `resources/list` | 已实测 | 证据 `m2-core/04` |
| 资源读取 | `resources/read` | 已实测 | 证据 `m2-core/05`；具名资源走 `Mcp-Name` 头 |
| 资源模板 | `resources/templates/list` | 已实测 | 证据 `m2-core/06` |
| 资源订阅 | `resources/subscribe` | 未实现 | 注册表无订阅模型 |
| 资源更新通知 | `notifications/resources/updated` / `list_changed` | 未实现 | 推送事件未接线 |
| 提示列举 | `prompts/list` | 已实测 | 证据 `m2-core/07` |
| 提示获取 | `prompts/get` | 已实测 | 证据 `m2-core/08` |
| 补全 | `completion/complete` | 已实测 | 证据 `m2-core/09`；按前缀过滤 |
| 日志级别 | `logging/setLevel` | 受限 | SEP-2577 deprecated；rmcp 3.16 仅对 legacy 生命周期版本路由该方法，现代版本（`2025-11-25`/`2026-07-28`）不派发，实测回 `-32601`/404；级别仅内存留存，替代方案见 §10 |
| 日志通知 | `notifications/message` | 未实现 | 主动推送未接线 |
| 进度 | `notifications/progress`（接收） | 已实测 | 证据 `m2-core/26`；入审计；回传客户端未接线 |
| 取消 | `notifications/cancelled`（接收） | 已实测 | 证据 `m2-core/27`；入审计 |
| Elicitation | `elicitation/create` | 未实现 | 能力位声明；创建流程未接线 |
| MRTR | `InputRequiredResult` / `inputResponses` | 已实测 | 首轮回 `input_required`，回填 `inputResponses` 后完成（`m2-core/21`）；wire 键为 camelCase `inputResponses` |
| Tasks 扩展 | `tasks/get` / `update` / `cancel` | 已实测 | 证据 `m2-core/31–34`：MRTR 挂起任务 → `input_required`，回填后 `Working`，`cancel` 取消；未知任务回 `-32602` `task_not_found`。rmcp 3.16 未暴露 `tasks/list`（无对应 handler 钩子） |
| 分页 | 游标 + 指纹 + limit 检测 | 已实测 | 证据 `m2-core/13–16`；三页串联 + 非法游标 |
| 乐观锁 | `targetVersion` 比对 + 冲突信封 | 已实测 | 证据 `m2-core/17–20` |
| preview → apply | 预览不落盘 / 提交写入 | 已实测 | 证据 `m2-core/18–19` |
| 审计落盘 | 环形缓冲 + JSONL + 脱敏 | 已实测 | 证据 `m2-core/29–30`；元工具调用同样入审计 |
| 元工具 | `egm_server_status` / `egm_audit_tail` | 已实测 | 仅这两个，可经 `metaTools` 开关 |
| 未知方法 | 未注册方法 | 已实测 | 回 JSON-RPC `-32601`（`m2-core/11`） |
| 未知工具 | 未注册工具 | 已实测 | 回 L2 信封 `NOT_FOUND`（`m2-core/12`），不复用方法未找到码 |
| Roots | `roots/list` | 未实现 | 客户端能力，Server 侧未接线 |
| Sampling | `sampling/createMessage` | 未实现 | Server 不内置 LLM |

## 9. 引用方式

### 路径依赖（本地工作区）

```toml
[dependencies]
egm-core = { path = "../egm-core" }
```

### Git 依赖

```toml
[dependencies]
egm-core = { git = "<repository-url>", branch = "main", tag = "v0.3.0" }
```

### 版本约束

当前发布版本 `0.3.0`；接入方按语义化版本声明：

```toml
[dependencies]
egm-core = "0.3.0"
```

> 离线打包验证：`cargo package -p egm-core --no-verify --offline` 可列出完整打包清单；
> 若离线环境缺 registry 索引，以源码 `cargo build` / `cargo test` 为准。

## 10. 已知限制与缺口（如实标注）

### 10.1 `logging/setLevel` 运行时改级不可用

- **当前行为**：现代协议版本（`2025-11-25`、`2026-07-28`）下调用 `logging/setLevel`，SDK 回 JSON-RPC `-32601`（Method not found），HTTP 404；证据 `m2-core/10`。
- **原因**：日志级别扩展已被 SEP-2577 标记 deprecated；rmcp 3.16 的服务端分发仅对 legacy 生命周期版本路由 `setLevel`，现代版本在派发前即判定为方法未找到。SDK 未自行绕开该传输层路由。
- **级别留存**：当前日志级别只保存在进程内存中，不落盘、不跨会话恢复。
- **替代方案**：所需级别在启动配置（`config` / 环境变量）中固定；本版本不提供经 MCP 运行时下调/上调级别的能力。

### 10.2 Tasks 无 `list` 入口

- rmcp 3.16 的 `ServerHandler` 只暴露 `tasks/get`、`tasks/update`、`tasks/cancel`，未提供 `tasks/list` 钩子；SDK 未额外伪造列表方法。
- 任务状态保存在进程内存（`BTreeMap`），进程退出即清空；持久化任务队列不在本版本范围。

### 10.3 传输层头与会话

- 严格校验路径下，缺 `_meta`、`Mcp-Name`（具名方法）或 `Mcp-Session-Id` 等头的请求可能被拒（400/401）；会话头回填与传输层放宽留作后续传输层工作，本版本未宣称打通。
- stdio 响应可能并发乱序，接入方 MUST 按 JSON-RPC `id` 关联（见 §7）。

### 10.4 解析但预留未生效的配置

- `session.idleTimeoutMs`（默认 300000）与 `session.shutdownTimeoutMs`（默认 10000）：JSON 已解析进 `SessionConfig`，但本版本未接入会话空闲回收与优雅关闭超时，行为由 tokio 默认调度；后续版本生效。
- `auth.tokenTtlMs` / `auth.gracePeriodMs`：JSON 已解析进 `AuthConfig`，但当前静态 token 不轮换、无宽限轮换；`TokenVault` 的 `issue` / `rotate` 轮换路径未参与生产装配。
- `transport=worker`（`Transport::Worker`）：可解析为枚举，但本版本无独立 Worker 传输分支，不会据此启动；传输实际由 `serve_stdio` / `serve_http` / `start_http` 决定。

### 10.5 审计覆盖缺口（本版本刻意保持现状）

- **拒绝路径不落审计**：鉴权失败（401，`PERMISSION_DENIED`）与路径/Origin 策略拒绝（403，`PERMISSION_DENIED`）当前不写审计缓冲；审计条目仅覆盖已进入处理器的工具/协议调用。
- **预留事件变体**：`AuditEventKind::{Auth, Policy, ServerStart, Shutdown}` 在本版本生产路径零发射，仅为后续接入预留；当前 `record` 主要使用 `ToolCall` / `Protocol` / `Other`。
- **落盘失败忽略**：审计持久化写入失败（磁盘满、路径不可写等）当前以 `persist(...).ok()` 吞掉，不抛出、不计数告警；内存环形缓冲仍保留该条目。
- **脱敏口径**：`redact_json` 按键名子串匹配（`token` / `secret` / `password` / `authorization` / `bearer`，大小写不敏感）将值替换为 `***`；键名未命中时，值内部夹带的密钥串不会被识别脱敏。超长字符串（>256 字符）截断到 256 并加省略号。

### 10.6 其他已知边界

- **请求体上限**：当前请求体大小由 rmcp 3.16 默认 `max_request_body_bytes = 4 MiB` 决定（超限 413）；该上限 EGM 侧暂不可配，`quota.maxRequestBodyBytes` 仍为预留字段。
- **端口探测-绑定竞态**：`pick_free_port` 先绑定 `:0` 读回端口再释放，存在探测与正式绑定之间端口被抢占的窄窗口；`bind_http_listener` 从首选端口起依次尝试递增（防 u16 饱和回绕），全部失败返回最后一个 `io::Error`；两者只绑定 `Ipv4Addr`，不解析 IPv6 或主机名。
