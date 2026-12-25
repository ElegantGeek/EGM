# EGM 内部接口契约（多代理并行开发用）

> 版本：v3（2026-12-25，0.3.0 回填）。所有跨 crate 公共 API 以本文件为准；实现方可**追加**方法/字段，但**不得破坏**本文件已列签名与语义。0.3.0 为**破坏性变更**：网络层纯 IPv4（移除 IPv6 / 双栈 / 方括号解析），下文签名已按 0.3.0 更新；旧 0.2.0 双栈签名不再兼容。
> 目录根：`/home/user/Doubao/chats/38460822811982338/EGM/`。
>
> 所有权（不要写别人的文件）：
> - **Core 代理**：`egm-core/**`、`examples/egm-demo-server/**`、`docs/evidence/m2-*/**`、`docs/CORE-API.md`。
> - **MW 代理**：`egm-middleware/**`、`egm-host/**`、`docs/evidence/m2-libs/**`。
> - **Android 代理**：`egm-jni/**`、`android/**`、`docs/evidence/m3/**`。
> - 根 `Cargo.toml` / `Cargo.lock` 由组织者维护；各代理只改自己 crate 的 `Cargo.toml`，依赖可用 workspace 依赖或直接版本号（源已配置 rsproxy，可联网拉取）。

---

## 1. `egm-middleware`（crate `egm_middleware`）

### 1.1 envelope（SPEC §8.5）

```rust
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum Severity { Info, Warning, Fatal }

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum IssueCode { Missing, UnknownField, DuplicateField, Type, Enum, Range, Format, Conflict }

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct Issue { pub path: String, pub code: IssueCode, pub message: String }

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Diagnostics {
    #[serde(skip_serializing_if = "Option::is_none")] pub workspace_id: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")] pub edit_session_id: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")] pub locator: Option<Value>,
    #[serde(skip_serializing_if = "Option::is_none")] pub current_target_version: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")] pub conflicting_edit_index: Option<u32>,
    #[serde(skip_serializing_if = "Option::is_none")] pub failed_edit_index: Option<u32>,
    #[serde(skip_serializing_if = "Option::is_none")] pub failures: Option<Vec<Value>>,
    #[serde(skip_serializing_if = "Option::is_none")] pub changed: Option<bool>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ErrorObject {
    pub code: String,
    pub message: String,
    pub severity: Severity,
    pub recoverable: bool,
    pub retry_same_arguments: bool,
    #[serde(default, skip_serializing_if = "Vec::is_empty")] pub issues: Vec<Issue>,
    #[serde(default)] pub issues_truncated: bool,
    #[serde(default)] pub diagnostics: Option<Diagnostics>,
}
impl ErrorObject {
    pub fn new(code: impl Into<String>, message: impl Into<String>, severity: Severity, recoverable: bool) -> Self;
    /// 按配额截断 issues 并设置 issues_truncated。
    pub fn with_issues(mut self, issues: Vec<Issue>, max_issues: usize, max_codepoints: usize) -> Self;
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Envelope {
    pub ok: bool,
    pub data: Option<Value>,
    pub error: Option<ErrorObject>,
    pub next_actions: Vec<NextAction>,
}
impl Envelope {
    pub fn success(data: Value) -> Self;                 // ok=true, error=None
    pub fn failure(error: ErrorObject) -> Self;          // ok=false, data=None
    pub fn with_next_actions(mut self, actions: Vec<NextAction>) -> Self;
    pub fn to_json(&self) -> Value;                      // 序列化为 JSON 对象
    pub fn to_call_tool_result(&self) -> rmcp::model::CallToolResult;
}
/// 双份携带：structured_content = Some(json)，content = [ContentBlock::text(json 紧凑串)]，is_error = Some(!ok)。
pub fn to_call_tool_result(envelope: &Envelope) -> rmcp::model::CallToolResult;

/// INVALID_ARGUMENT 错误信封快捷构造（severity=warning, recoverable=true, retrySameArguments=false）。
pub fn invalid_argument_envelope(issues: Vec<Issue>, max_issues: usize, max_codepoints: usize) -> Envelope;
```

### 1.2 next_action（SPEC §8.6）

```rust
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum NextActionPurpose { Continue, Retry, Restart }

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct NextAction {
    pub tool: String,
    pub purpose: NextActionPurpose,
    #[serde(skip_serializing_if = "Option::is_none")] pub description: Option<String>,
    pub arguments: Value,
}
impl NextAction { pub fn new(tool: impl Into<String>, purpose: NextActionPurpose, arguments: Value) -> Self; pub fn with_description(self, d: impl Into<String>) -> Self; }
```

### 1.3 pagination（SPEC §8.2）

```rust
#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct PaginationRequest { #[serde(default)] pub cursor: Option<String>, #[serde(default)] pub limit: Option<u32> }
impl PaginationRequest { pub fn from_args(args: &Value) -> Self; }

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PageInfo { pub cursor: Option<String>, pub has_more: bool, pub incomplete: bool, pub limit: u32 }

#[derive(Debug, Clone)]
pub struct PaginateResult<T> { pub items: Vec<T>, pub page: PageInfo }

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct CursorPayload { pub offset: usize, pub limit: u32, pub fingerprint: String }
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum CursorError { Malformed, QueryChanged, LimitChanged }

/// 查询参数指纹：去掉 exclude 字段（默认 cursor/limit）后对规范化 JSON 求 SHA-256 hex（短 16 hex 即可）。
pub fn query_fingerprint(args: &Value, exclude: &[&str]) -> String;
pub fn encode_cursor(offset: usize, limit: u32, fingerprint: &str) -> String; // base64url(JSON) 不透明串
pub fn decode_cursor(cursor: &str) -> Result<CursorPayload, CursorError>;
/// 切片分页：limit 取 req.limit 或 default_limit，clamp 到 [1, max_limit]。
/// 有 cursor 时：decode；fingerprint 不匹配 → Err(CursorError::QueryChanged)；
/// cursor 内 limit 与本次请求 limit 不一致（请求显式给了不同 limit）→ Err(CursorError::LimitChanged)。
/// has_more = end < items.len()；has_more 为 true 时 page.cursor 为下一页游标；否则 None。
pub fn paginate<T: Clone>(items: &[T], req: &PaginationRequest, fingerprint: &str, default_limit: u32, max_limit: u32) -> Result<PaginateResult<T>, CursorError>;
```

### 1.4 optimistic（SPEC §8.3）

```rust
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct VersionMismatch { pub current: String }

pub fn new_target_version(seed: &[u8]) -> String; // 不透明串：`v1_` + sha256(seed) 前 16 hex
/// expected 为 None => 调用方未带 targetVersion：按 SPEC 8.3 「写回类工具入参 MUST 接受 targetVersion；不带版本不强制覆盖」
/// 实现：expected=None => Err(VersionMismatch{current})（要求先读后写；调用方可按需放宽，但默认拒绝）。
pub fn check_target_version(expected: Option<&str>, current: &str) -> Result<(), VersionMismatch>;
/// L2 信封：code="TARGET_VERSION_MISMATCH", severity=fatal, recoverable=true, retrySameArguments=false,
/// issues=[{path:"/targetVersion", code:Conflict, ...}], diagnostics.currentTargetVersion=Some(current),
/// nextActions=[NextAction{tool, purpose:Retry, arguments:{"targetVersion": current}}]（由本函数追加，tool 为参数）。
pub fn version_mismatch_envelope(current: &str, expected: Option<&str>, tool: &str) -> Envelope;
```

### 1.5 preview（SPEC §8.4，EGM 自创）

```rust
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum PreviewMode { Preview, Apply }
impl PreviewMode {
    /// 读 args.mode：\"apply\" => Apply，\"preview\" => Preview，缺省按 preview_default；非法值按 preview_default。
    pub fn from_args(args: &Value, preview_default: bool) -> Self;
    pub fn as_str(&self) -> &'static str;
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ChangeItem { pub op: String, pub target: String, pub before: Option<Value>, pub after: Option<Value> }

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PreviewPlan { pub summary: String, pub changes: Vec<ChangeItem> }
impl PreviewPlan {
    /// data = {mode, dryRun: mode==Preview, summary, changes, applied: mode==Apply}，ok=true。
    pub fn to_envelope(&self, mode: PreviewMode) -> Envelope;
}
```

### 1.6 schema（SPEC §8.1，最小可用 JSON Schema 校验器，不引新依赖）

```rust
/// 支持：type（含 ["integer","null"] 等数组形式）、required、properties、additionalProperties:false → unknown_field、
/// enum → enum、minimum/maximum/minimum→range、minLength/maxLength → range、pattern → format、
/// items（数组元素）、嵌套 object/array。path 用 JSON Pointer（"/a/0/b"，根 ""）。不回显输入值。
pub fn validate_args(schema: &Value, args: &Value) -> Vec<Issue>;
/// 条数 ≤ max_issues 且 minified JSON 码点 ≤ max_codepoints；返回是否被截断（true=发生截断）。
pub fn cap_issues(issues: &mut Vec<Issue>, max_issues: usize, max_codepoints: usize) -> bool;
```

## 2. `egm-host`（crate `egm_host`）

### 2.1 port

```rust
pub fn pick_free_port(host: &str) -> std::io::Result<u16>; // host 仅 IPv4 字面量；bind :0 读端口后释放；非 IPv4 返回 InvalidInput
/// preferred_port==0 => 临时端口(0)；否则尝试 preferred..preferred+max_tries 直到成功。
/// 返回 listener 及真实 local_addr（端口 MUST 回读，不能假设等于配置值）。
pub async fn bind_http_listener(host: &str, preferred_port: u16, max_tries: u16) -> std::io::Result<(tokio::net::TcpListener, std::net::SocketAddr)>; // host 仅 IPv4 字面量；IPv6 / 方括号 / 主机名 / 空串返回 InvalidInput

/// 多地址统一端口绑定（纯 IPv4）：候选 IP 列表为空直接 Err；先绑首地址 :0 回读端口再绑其余；
/// 任一地址失败整组回滚（已绑 listener drop），返回带 `ip:port` 的 `BindError`。
pub async fn bind_http_listeners(ips: &[std::net::Ipv4Addr], preferred_port: u16, max_tries: u16) -> Result<BoundHttpListeners, BindError>;
/// 格式化 `ip:port`（仅 IPv4，无方括号）。
pub fn format_socket(ip: std::net::Ipv4Addr, port: u16) -> String;

pub struct BoundHttpListeners { pub listeners: Vec<(std::net::Ipv4Addr, tokio::net::TcpListener)>, pub port: u16 }
pub struct BindError { pub addr: String, pub source: std::io::Error }
```

> 0.3.0 已删除 `bind_unspecified_listeners` 与 `ipv6_loopback_available`；无 `IPV6_V6ONLY` / 双栈 / IPv6 降级分支。`bind_one` 为私有（`Ipv4Addr`、`Domain::IPV4`）。

### 2.2 policy（SPEC §7.3）

```rust
#[derive(Debug, Clone)]
pub struct AccessPolicyConfig {
    pub whitelist_paths: Vec<String>,
    pub allowed_origins: Vec<String>,
    pub allowed_hosts: Vec<String>,
}
impl Default for AccessPolicyConfig { /* whitelist_paths=["/mcp"], allowed_origins=[], allowed_hosts=[] */ }

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PolicyDeny { pub status: u16, pub egm_code: String, pub reason: String }

pub struct AccessPolicy { /* ... */ }
impl AccessPolicy {
    pub fn new(cfg: AccessPolicyConfig) -> Self;
    /// 命中规则：path == p 或 path 以 p + "/" 开头（如 /mcp 允许 /mcp/files/x）。未命中 → status=403, egm_code="PERMISSION_DENIED"。
    pub fn evaluate_path(&self, path: &str) -> Result<(), PolicyDeny>;
    /// Host 白名单：allowed_hosts 为空 => 放行（all 模式关闭 Host 校验）；非空时 Host 缺失或不匹配 → 403。
    /// 在鉴权层之前执行（防 DNS rebinding）。
    pub fn evaluate_host(&self, host: Option<&str>) -> Result<(), PolicyDeny>;
    /// allowed_origins 为空 => 放行；Origin 头缺失（None）视为非浏览器客户端 => 放行；
    /// Origin 存在且不在白名单 => 403 PERMISSION_DENIED。
    pub fn evaluate_origin(&self, origin: Option<&str>) -> Result<(), PolicyDeny>;
}
```

> Host 授权项解析（`parse_authority`）仅支持 `host` 或 `host:port`；不再解析方括号 IPv6 authority。`allowed_hosts` 由绑定 IPv4 + `localhost` 推导（loopback / selected），all 模式留空关闭 Host 校验。

### 2.3 audit（SPEC §7.4）

```rust
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct AuditEntry {
    pub seq: u64,
    pub ts: String,                      // ISO-8601 UTC
    #[serde(skip_serializing_if = "Option::is_none")] pub session_id: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")] pub request_id: Option<Value>,
    pub method: String,
    #[serde(skip_serializing_if = "Option::is_none")] pub client_info: Option<String>,
    pub result: String,                  // "ok" | "error"
    #[serde(skip_serializing_if = "Option::is_none")] pub egm_code: Option<String>,
    pub latency_ms: u64,
    #[serde(skip_serializing_if = "Option::is_none")] pub detail: Option<Value>,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AuditEventKind { ServerStart, ToolCall, Protocol, Auth, Policy, Shutdown, Other }
impl AuditEventKind { pub fn as_str(self) -> &'static str; } // "server_start" 等 snake_case

pub struct AuditStore { /* ... */ }
impl AuditStore {
    /// persist_path = Some 时：启动 load 已有 JSONL（若存在），每次 record 追加一行并 flush（或批量 flush）。
    pub fn new(ring_size: usize, persist_path: Option<std::path::PathBuf>) -> Self;
    /// 自动分配 seq（单调递增）、ts、写环形缓冲 + 持久化；detail 经 redact_json 脱敏。
    pub fn record(&self, kind: AuditEventKind, method: impl Into<String>, detail: Value) -> u64;
    pub fn record_entry(&self, entry: AuditEntry) -> u64;
    pub fn tail(&self, limit: usize) -> Vec<AuditEntry>; // 最近 limit 条，旧→新
    pub fn len(&self) -> usize;
    pub fn capacity(&self) -> usize;
    pub fn flush(&self) -> std::io::Result<()>;
    /// 递归脱敏：键名含 token/secret/password/authorization/bearer 的值替换为 "***"；超长字符串截断（>256 字符）。
    pub fn redact_json(v: &Value) -> Value;
}
```

### 2.4 token（SPEC §7.1）

```rust
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct TokenRecord {
    pub credential_id: String,
    pub client_name: String,
    pub digest: String,                 // "sha256:<hex>"，不存明文
    pub created_at: u64,
    #[serde(skip_serializing_if = "Option::is_none")] pub last_used_at: Option<u64>,
    #[serde(skip_serializing_if = "Option::is_none")] pub expires_at: Option<u64>,
}

/// 内部 Mutex，可跨线程共享（&self 方法）。时间基准毫秒 Unix epoch（测试可注入时钟：`with_clock` 可选）。
/// 0.2.0 起静态 token 不轮换：`issue` / `rotate` / 宽限轮换路径未参与生产装配（`auth.tokenTtlMs` 预留）。
pub struct TokenVault { /* ... */ }
impl TokenVault {
    pub fn new(token_ttl_ms: Option<u64>, grace_period_ms: u64) -> Self;
    pub fn from_static(token: impl Into<String>) -> Self;       // 不轮换，verify 明文常量时间比对
    pub fn generate() -> String;                                // "egm_" + base64url(32B 随机，无 padding)
    pub fn digest_of(token: &str) -> String;                    // "sha256:<hex>"
    pub fn issue(&self, client_name: &str) -> String;           // 生成 + 落摘要记录，返回明文 token
    pub fn verify(&self, token: &str) -> bool;                  // 摘要 + 常量时间比较（subtle::ConstantTimeEq）；过期/宽限后拒绝；命中更新 last_used_at
    pub fn rotate(&self) -> String;                             // 新 active token；旧 active 在 grace_period_ms 内仍可 verify，之后拒绝并移除
    pub fn records(&self) -> Vec<TokenRecord>;                  // 只含摘要
    pub fn save(&self, path: &std::path::Path) -> std::io::Result<()>;   // 只落摘要，不落明文
    pub fn load(path: &std::path::Path) -> std::io::Result<Self>;
}
```

### 2.5 concurrency（SPEC §7.5）

```rust
pub struct ConcurrencyGate { /* tokio::sync::Semaphore */ }
impl ConcurrencyGate {
    pub fn new(max: usize) -> Self;
    pub fn try_acquire(&self) -> Result<tokio::sync::OwnedSemaphorePermit, ()>; // 超限 Err
    pub fn max(&self) -> usize;
    pub fn in_flight(&self) -> usize; // max - available
}
```

## 3. `egm-core` 对 JNI 暴露的公共 API（Core 代理必须实现；Android 代理消费）

在 `egm-core/src/lib.rs` 顶层导出（`egm_core::*`）：

```rust
pub type ToolFuture = std::pin::Pin<Box<dyn std::future::Future<Output = Result<serde_json::Value, String>> + Send>>;
pub type ToolHandler = std::sync::Arc<dyn Fn(serde_json::Value) -> ToolFuture + Send + Sync>;

pub struct ToolRegistration {
    pub name: String,
    pub title: Option<String>,
    pub description: String,
    pub input_schema: serde_json::Value,          // JSON Schema 对象
    pub output_schema: Option<serde_json::Value>,
    pub annotations: Option<serde_json::Value>,   // {"readOnlyHint":true,...}
    pub middleware: Option<serde_json::Value>,
    pub handler: ToolHandler,                     // Ok(data)=成功数据（Core 包 Envelope::success）；Err(msg)=L2 INTERNAL 错误信封
}

impl EgmServerBuilder {
    /// 从 SPEC §10 JSON 配置构造（缺省字段取默认值；未知字段忽略）。
    /// 键：server{name,version,instructions}, bind{address,port,path}, network{mode,selectedIps},
    /// auth{enabled,token,tokenTtlMs,gracePeriodMs,allowAnonymous},
    /// access{whitelistPaths,allowedOrigins}, audit{enabled,ringSize,persistPath}, session{maxConcurrent,idleTimeoutMs,shutdownTimeoutMs},
    /// middleware{paginationDefaultLimit,optimisticLock,previewDefault,schemaValidation}, metaTools{statusEnabled,auditTailEnabled},
    /// tasks{enabled}, elicitation{enabled}。
    pub fn from_config_json(json: &str) -> anyhow::Result<Self>;
    /// 注册动态工具（JNI 宿主工具走这里）；重名/非法名返回 Err。
    pub fn register_tool(&mut self, reg: ToolRegistration) -> anyhow::Result<()>;
}

pub struct RunningServer { /* ... */ }
impl RunningServer {
    pub fn addr(&self) -> String;                 // 实际监听首地址主 IP（回读值，不含端口）；端口见 port()
    pub fn port(&self) -> u16;
    pub fn addrs(&self) -> Vec<String>;           // 全部实际绑定地址串（仅 IPv4 ip:port）
    pub fn mode(&self) -> String;                 // loopback / selected / all
    pub fn token(&self) -> &str;                  // 当前 Bearer token（不回显进状态 JSON）
    pub fn status_json(&self) -> serde_json::Value;
    pub async fn shutdown(&mut self);             // 优雅关闭并等待端口释放（无返回值）
    pub async fn wait(self);                       // 阻塞等待服务结束（消费句柄）
}
impl EgmServer {
    /// 非阻塞启动 HTTP：消费 self 返回 RunningServer（shutdown 可停）；实际监听端口回读。
    pub async fn start_http(self) -> anyhow::Result<RunningServer>;
    pub fn status_json(&self) -> serde_json::Value; // {name,version,running,addr,port,addrs,mode,path,tools[],audit:{...},...}
    pub fn token(&self) -> &str;                   // 当前 Bearer token
    // 兼容保留：serve_http(self)、serve_stdio(self) 继续可用。
}
```

> 现有 `EgmServerBuilder::new(name, version, description)`、`.bearer_token(token)`、`.bind_addr(addr)`、`.instructions(s)`、`.build()`、`EgmServer::serve_http(self)`、`serve_stdio(self)` 必须保持可用（既有演示与证据 01–12 不回归）。`.network(NetworkConfig)` / `.listen_loopback()` / `.listen_all()` / `.listen_selected(ips)` 为网络三模式装配入口；0.3.0 起全部纯 IPv4，`bind_addr` 仅解析 `host:port`。

## 4. Android / JNI 契约（Android 代理负责实现；Core 不感知 Kotlin）

- 包名 `com.elegantgeek.egm`；native 库名 `egm_jni`（`System.loadLibrary("egm_jni")`）。
- Kotlin 侧：
  ```kotlin
  internal interface EgmToolCallback { fun onToolCall(toolName: String, argumentsJson: String): String }
  internal object EgmNative {
      init { System.loadLibrary("egm_jni") }
      external fun create(configJson: String, callback: EgmToolCallback): Long   // 返回句柄 >0；失败 0
      external fun registerTool(handle: Long, descriptorJson: String)
      external fun start(handle: Long)                                           // 阻塞至监听就绪后返回；失败抛异常/留 status error
      external fun stop(handle: Long)
      external fun status(handle: Long): String                                  // JSON 字符串
      external fun destroy(handle: Long)
  }
  ```
- JNI 导出符号：`Java_com_elegantgeek_egm_EgmNative_{create,registerTool,start,stop,status,destroy}`。
- `descriptorJson`：`{name,title?,description,inputSchema,outputSchema?,annotations?,middleware?}`（即 `ToolRegistration` 去掉 handler）。
- `onToolCall` 返回 JSON 字符串：成功时返回 `data` 载荷（任意 JSON 值，Core 包 `Envelope::success`）；Kotlin 抛异常由 Rust 捕获（pending exception clear）→ `Err(msg)` → Core L2 `INTERNAL` 信封；不得 JNI crash。
- 跨边界仅 UTF-8 JSON 字符串 + 不透明 `jlong` 句柄；无对象引用泄漏。
- Kotlin 宿主 API（AAR）：`@EgmTool` 注解、`EgmServer.Builder`（`name` / `version`（默认 `0.3.0`）/ `instructions` / `token` / `networkMode`（默认 `Loopback`）/ `port` / `path` / 审计 / 并发 / 超时 / `addTool`）、`EgmServer.start()/stop()/status()` 等方法；只读属性 `port` / `addr` / `addrs`（IPv4 `host:port`）/ `path` / `networkMode` / `bearerToken`。配套类型：`EgmNetworkMode`（`Selected(ips)` 为 IPv4 字面量列表）、`EgmNetworks`（`EgmNetworkAddress` / `EgmNetworkInterface`，仅 IPv4 枚举与校验）、`EgmClientPrompt`、`EgmToken`、`EgmTargetProcess`、`EgmStatus`、`EgmException`。
- **0.3.0 破坏性变更（Kotlin）**：删除 `EgmIpFamily`；`EgmNetworkAddress` 删除 `family` / `urlHost`，新签名 `data class EgmNetworkAddress(val address: String, val interfaceName: String, val displayName: String, val isLoopback: Boolean)`，`endpoint(port, path)` 直接输出 `http://$address:$port$path`（无方括号）；`EgmNetworks.validateIpLiteral(raw)` 仅接受严格点分十进制 IPv4；`EgmClientPrompt` 在 all 模式过滤 `0.0.0.0`，输出端点全为 IPv4。详见 Android 代理文档 [`android/egm/README.md`](../android/egm/README.md)。
- 接入场景：普通应用直接嵌入自身进程；LSPosed 模块必须注入目标应用主进程（`EgmTargetProcess`），两种场景分开说明，见 [`docs/LSPOSED.md`](../docs/LSPOSED.md) 与 [`examples/lsposed/`](../examples/lsposed/)。
