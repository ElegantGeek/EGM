# EGM Middleware / Host SDK API 参考

> 本文件是 `egm-middleware`（crate `egm_middleware`）与 `egm-host`（crate `egm_host`）
> 的对外 API 参考。契约基线：`docs/INTERFACES.md` §1–§2、`docs/SPEC.md` §7–§8、§10、§13.3。
> 实现可追加方法/字段，不破坏已列签名与语义。当前版本 `0.3.0`（Apache-2.0）；网络层纯 IPv4。

## 引用方式

```toml
[dependencies]
egm-middleware = { path = "../egm-middleware" }
egm-host = { path = "../egm-host" }
serde_json = "1"
```

```rust
use egm_middleware::{Envelope, Issue, IssueCode, validate_args, invalid_argument_envelope};
use egm_host::{AccessPolicy, AccessPolicyConfig, AuditStore, ConcurrencyGate, TokenVault};
```

---

# 一、egm-middleware

## 1.1 信封 `envelope`

### `Severity`

```rust
pub enum Severity { Info, Warning, Fatal }
```

| 变体 | JSON | 语义 |
| --- | --- | --- |
| `Info` | `"info"` | 提示性信息 |
| `Warning` | `"warning"` | 可纠正的拒绝（字段校验等） |
| `Fatal` | `"fatal"` | 阻塞性失败 |

### `IssueCode`

字段级问题码，JSON 为 `snake_case`：`missing` / `unknown_field` / `duplicate_field` /
`type` / `enum` / `range` / `format` / `conflict`。

### `Issue`

```rust
pub struct Issue { pub path: String, pub code: IssueCode, pub message: String }
```

- `path`：JSON Pointer 定位（根 `""`，字段 `/field`，数组 `/items/0/name`）。
- `message`：字段级要求说明，**不回显输入值**。

### `Diagnostics`

编辑/冲突现场诊断；空值字段序列化时省略。字段（camelCase）：
`workspaceId`、`editSessionId`、`locator`、`currentTargetVersion`、
`conflictingEditIndex`、`failedEditIndex`、`failures`、`changed`。

### `ErrorObject`

```rust
pub struct ErrorObject {
    pub code: String,
    pub message: String,
    pub severity: Severity,
    pub recoverable: bool,
    pub retry_same_arguments: bool,
    pub issues: Vec<Issue>,
    pub issues_truncated: bool,
    pub diagnostics: Option<Diagnostics>,
}
```

- `code`：EGM 应用码（大写下划线，见 SPEC §13.3）。
- `recoverable`：是否存在纠正路径；**不等于**可原样重试。
- `retry_same_arguments`：`false` 时客户端 MUST NOT 原样重试。
- `issues_truncated`：问题条数/字符数是否触顶截断。

构造：

- `ErrorObject::new(code, message, severity, recoverable)`：`retry_same_arguments=false`，
  `issues=[]`，`issues_truncated=false`，`diagnostics=None`。
- `ErrorObject::with_issues(issues, max_issues, max_codepoints)`：按配额截断 issues 并置
  `issues_truncated`（截断判定复用 `schema::cap_issues`）。

### `Envelope`

```rust
pub struct Envelope {
    pub ok: bool,
    pub data: Option<Value>,
    pub error: Option<ErrorObject>,
    pub next_actions: Vec<NextAction>,
}
```

| 方法 | 语义 / 返回 |
| --- | --- |
| `Envelope::success(data)` | `ok=true, data=Some, error=None, next_actions=[]` |
| `Envelope::failure(error)` | `ok=false, data=None, error=Some, next_actions=[]` |
| `with_next_actions(actions)` | 追加/替换建议动作，返回新信封 |
| `to_json()` | 序列化为 `serde_json::Value`（顶层 `{ok,data,error,nextActions}`） |
| `to_call_tool_result()` | 转 rmcp `CallToolResult`（见下） |

### `to_call_tool_result(&Envelope) -> CallToolResult`（自由函数）

双份携带：

- `structured_content = Some(信封 JSON 对象)`；
- `content = [ContentBlock::text(同构紧凑 JSON 串)]`，两处 MUST 同构；
- `is_error = Some(!ok)`；`result_type = Some(COMPLETE)`。

### `invalid_argument_envelope(issues, max_issues, max_codepoints) -> Envelope`

快捷构造 `INVALID_ARGUMENT` 信封：severity=`warning`，recoverable=`true`，
retrySameArguments=`false`，message=`"Correct the reported issues and retry."`，issues 按配额截断。

### 信封 JSON 样例

成功：

```json
{ "ok": true, "data": { "items": [1, 2, 3] }, "error": null, "nextActions": [] }
```

参数错误：

```json
{
  "ok": false,
  "data": null,
  "error": {
    "code": "INVALID_ARGUMENT",
    "message": "Correct the reported issues and retry.",
    "severity": "warning",
    "recoverable": true,
    "retrySameArguments": false,
    "issues": [
      { "path": "/name", "code": "type", "message": "Expected value of type string." }
    ],
    "issuesTruncated": false,
    "diagnostics": null
  },
  "nextActions": []
}
```

## 1.2 建议动作 `next_action`

### `NextActionPurpose`

`continue`（继续翻页/续跑）/ `retry`（纠正后重试）/ `restart`（替换此前结果重新查询）。

### `NextAction`

```rust
pub struct NextAction {
    pub tool: String,
    pub purpose: NextActionPurpose,
    pub description: Option<String>,
    pub arguments: Value,
}
```

- `NextAction::new(tool, purpose, arguments)`；`with_description(d)` 补说明。
- `arguments` 携带完整续跑参数（含不透明游标/版本号），客户端原样复制、不改查询条件。
- 无动作时信封 `nextActions` 为空数组，不省略为 `null`。

## 1.3 分页 `pagination`

### 类型

- `PaginationRequest { cursor: Option<String>, limit: Option<u32> }`；`from_args(args)` 从
  JSON 对象取 `cursor`/`limit`，非对象返回默认值。
- `PageInfo { cursor: Option<String>, has_more: bool, incomplete: bool, limit: u32 }`。
- `PaginateResult<T> { items: Vec<T>, page: PageInfo }`。
- `CursorPayload { offset: usize, limit: u32, fingerprint: String }`。
- `CursorError { Malformed, QueryChanged, LimitChanged }`。

### 函数

- `query_fingerprint(args, exclude) -> String`：去掉 `exclude` 顶层字段后，按稳定键序
  规范化 JSON 求 SHA-256，取前 16 hex。
- `encode_cursor(offset, limit, fingerprint) -> String`：base64url（无 padding）JSON 载荷。
- `decode_cursor(cursor) -> Result<CursorPayload, CursorError>`：非法串/解析失败 → `Malformed`。
- `paginate(items, req, fingerprint, default_limit, max_limit) -> Result<PaginateResult<T>, CursorError>`：
  - limit 取 `req.limit` 或 `default_limit`，clamp 到 `[1, max_limit]`；
  - 有 cursor：解码后指纹不匹配 → `QueryChanged`；请求显式给了不同 limit → `LimitChanged`；
  - `has_more = end < items.len()`；`has_more=true` 带下一页游标，`has_more=false` 无游标；
  - `incomplete` 本实现固定 `false`（调用方可扩展）。

### 分页结果样例

```json
{
  "items": [4, 5, 6, 7],
  "pagination": {
    "cursor": "eyJvZmZzZXQiOjgsImxpbWl0Ijo0LCJmaW5nZXJwcmludCI6ImE5YmMxMjM0NTY3ODkwZWYifQ",
    "hasMore": true,
    "incomplete": false,
    "limit": 4
  }
}
```

## 1.4 乐观锁 `optimistic`

### `VersionMismatch { current: String }`

### 函数

- `new_target_version(seed) -> String`：`v1_` + sha256(seed) 前 16 hex。
- `check_target_version(expected, current) -> Result<(), VersionMismatch>`：
  - `expected=None`：未带 targetVersion，按「先读后写」默认拒绝，`Err(VersionMismatch{current})`；
  - `Some(e)`：一致 `Ok(())`，不一致 `Err`。
- `version_mismatch_envelope(current, expected, tool) -> Envelope`：L2 信封
  `TARGET_VERSION_MISMATCH`，severity=`fatal`，recoverable=`true`，
  retrySameArguments=`false`，issues 定位 `/targetVersion`（code=`conflict`），
  `diagnostics.currentTargetVersion=Some(current)`。nextAction（`Retry`，
  `arguments={"targetVersion": current}`）由本函数按传入 `tool` 追加，无需调用方补。

### 版本冲突信封样例

```json
{
  "ok": false,
  "data": null,
  "error": {
    "code": "TARGET_VERSION_MISMATCH",
    "message": "Target version changed; re-read the latest version before writing.",
    "severity": "fatal",
    "recoverable": true,
    "retrySameArguments": false,
    "issues": [
      { "path": "/targetVersion", "code": "conflict", "message": "Target version is stale; re-read the latest version before writing." }
    ],
    "issuesTruncated": false,
    "diagnostics": { "currentTargetVersion": "v1_9f2c8a1b3d5e6f07" }
  },
  "nextActions": [
    { "tool": "demo_doc_write", "purpose": "retry", "arguments": { "targetVersion": "v1_9f2c8a1b3d5e6f07" } }
  ]
}
```

## 1.5 预览/应用 `preview`

### `PreviewMode`

`preview`（默认，不落盘）/ `apply`（落盘）。

- `from_args(args, preview_default)`：读 `args.mode`；`"apply"`→Apply，`"preview"`→Preview；
  缺省/非法按 `preview_default`。
- `as_str() -> &'static str`。

### `ChangeItem` / `PreviewPlan`

- `ChangeItem { op, target, before: Option<Value>, after: Option<Value> }`。
- `PreviewPlan { summary, changes: Vec<ChangeItem> }`。
- `PreviewPlan::to_envelope(mode)`：data = `{mode, dryRun: mode==Preview, summary, changes,
  applied: mode==Apply}`，`ok=true`。

## 1.6 Schema 校验 `schema`

- `validate_args(schema, args) -> Vec<Issue>`：手写最小 JSON Schema 校验器（无新依赖）。
  支持：`type`（字符串或数组，含 integer/number/string/boolean/object/array/null）、
  `required`、`properties`、`additionalProperties:false`→`unknown_field`、`enum`、
  `minimum/maximum`→`range`、`minLength/maxLength`→`range`、`pattern`→`format`、
  `items`（逐项递归）、嵌套 object/array。path 为 JSON Pointer；不回显输入值。
- `cap_issues(issues, max_issues, max_codepoints) -> bool`：条数 ≤ `max_issues` 且 minified
  JSON 码点 ≤ `max_codepoints`；返回是否发生截断（`true`=已截断）。

> pattern 为手写子集：锚点 `^`/`$`、字面量、`.`、`*`/`+`/`?`、`{n}`/`{n,m}`、
> 字符类 `[...]`、`\d\w\s`；未覆盖完整正则语法。

---

# 二、egm-host

## 2.1 端口 `port`（纯 IPv4）

- `pick_free_port(host) -> io::Result<u16>`：`host` 仅接受 IPv4 字面量；绑定 `:0` 读回端口后释放（仅探测）。
- `bind_http_listener(host, preferred_port, max_tries) -> io::Result<(TcpListener, SocketAddr)>`（`host` 仅接受 IPv4 字面量；IPv6 / 方括号 / 主机名 / 空串返回 `InvalidInput`）：
  - `preferred_port==0`：直接绑定临时端口（0）；
  - 否则依次尝试 `preferred..preferred+max_tries`，直到成功；
  - 返回 listener 与**真实** `local_addr`（端口回读，不假设等于配置值）；全部失败返回最后一个 `io::Error`。
- `bind_http_listeners(ips: &[Ipv4Addr], preferred_port, max_tries) -> Result<BoundHttpListeners, BindError>`：
  多地址统一端口绑定；空列表直接 `Err`；先绑首地址 `:0` 回读端口再绑其余；任一失败整组回滚，错误带 `ip:port`。
- `format_socket(ip: Ipv4Addr, port) -> String`：格式化 `ip:port`（仅 IPv4，无方括号）。
- `BoundHttpListeners { listeners: Vec<(Ipv4Addr, TcpListener)>, port: u16 }`；`BindError { addr: String, source: io::Error }`。
- 0.3.0 已删除 `bind_unspecified_listeners` 与 `ipv6_loopback_available`；无 `IPV6_V6ONLY` / 双栈 / IPv6 降级分支。

## 2.2 策略 `policy`

### `AccessPolicyConfig`

```rust
pub struct AccessPolicyConfig {
    pub whitelist_paths: Vec<String>,   // 默认 ["/mcp"]
    pub allowed_origins: Vec<String>,  // 默认 []（不校验）
    pub allowed_hosts: Vec<String>,     // 默认 []（不校验）；loopback/selected 填绑定 IP + localhost
}
```

### `PolicyDeny`

```rust
pub struct PolicyDeny { pub status: u16, pub egm_code: String, pub reason: String }
```

拒绝固定为 `status=403, egm_code="PERMISSION_DENIED"`。

### `AccessPolicy`

- `new(cfg)`。
- `evaluate_path(path) -> Result<(), PolicyDeny>`：命中规则 = `path == p` 或
  `path` 以 `p + "/"` 开头（如 `/mcp` 放行 `/mcp/files/x`）；未命中拒绝。
- `evaluate_host(host: Option<&str>) -> Result<(), PolicyDeny>`：`allowed_hosts` 为空 → 放行（`all` 模式关闭 Host 校验）；
  非空时 Host 缺失或不匹配 → 403。在鉴权层之前执行（防 DNS rebinding）。
- `evaluate_origin(origin: Option<&str>) -> Result<(), PolicyDeny>`：白名单为空 → 放行；
  `Origin` 头缺失（`None`，视为非浏览器客户端）→ 放行；Origin 存在且不在白名单 → 拒绝。

## 2.3 审计 `audit`

### `AuditEntry`

```rust
pub struct AuditEntry {
    pub seq: u64,
    pub ts: String,
    pub session_id: Option<String>,
    pub request_id: Option<Value>,
    pub method: String,
    pub client_info: Option<String>,
    pub result: String,          // "ok" | "error"
    pub egm_code: Option<String>,
    pub latency_ms: u64,
    pub detail: Option<Value>,
}
```

### `AuditEventKind`

`server_start` / `tool_call` / `protocol` / `auth` / `policy` / `shutdown` / `other`；
`as_str()` 返回 snake_case 名。

### `AuditStore`

- `new(ring_size, persist_path)`：环形缓冲容量；`persist_path=Some` 时启动回载已有 JSONL
  （若存在），seq 从已有最大序号后续接。
- `record(kind, method, detail)`：自动分配单调 seq + ISO-8601 UTC ts；detail 经脱敏；
  `eventKind` 写入 detail；返回 seq。
- `record_entry(entry)`：写入完整条目；自动分配 seq，ts 为空则补当前时间；写环形缓冲 + 持久化。
- `tail(limit) -> Vec<AuditEntry>`：最近 `limit` 条，旧 → 新。
- `len() / capacity()`。
- `flush() -> io::Result<()>`：将当前环形缓冲重写落盘（JSONL）。
- `redact_json(v) -> Value`：递归脱敏。键名含 `token/secret/password/authorization/bearer`
  （大小写不敏感）的值替换为 `"***"`；超长字符串（>256 字符）截断到 256 并加省略号。

### 审计条目样例

```json
{
  "seq": 1,
  "ts": "2026-12-20T12:00:00.000Z",
  "sessionId": "sess-1",
  "requestId": "req-1",
  "method": "tools/call",
  "clientInfo": "127.0.0.1:51234",
  "result": "ok",
  "egmCode": null,
  "latencyMs": 12,
  "detail": { "eventKind": "toolCall", "token": "***", "n": 1 }
}
```

## 2.4 令牌保险库 `token`

### `TokenRecord`

```rust
pub struct TokenRecord {
    pub credential_id: String,
    pub client_name: String,
    pub digest: String,            // "sha256:<hex>"，不存明文
    pub created_at: u64,
    pub last_used_at: Option<u64>,
    pub expires_at: Option<u64>,
}
```

### `TokenVault`

内部 `Mutex`，`&self` 方法可跨线程共享。时间基准为毫秒 Unix epoch。

> 0.2.0 起静态 token 不轮换：`issue` / `rotate` / 宽限轮换路径未参与生产装配（`auth.tokenTtlMs` 预留）；下列轮换相关 API 保留供后续启用。

- `new(token_ttl_ms: Option<u64>, grace_period_ms: u64)`：`None` 不轮换；宽限为旧令牌有效期。
- `from_static(token)`：静态令牌，不轮换，`verify` 走明文常量时间比对。
- `generate() -> String`：`"egm_" + base64url(32B 随机，无 padding)`。随机源 `/dev/urandom`，
  读取失败时退化为系统时间熵。
- `digest_of(token) -> String`：`"sha256:<hex>"`。
- `issue(client_name) -> String`：生成新令牌并落摘要记录，返回明文；旧 active 进入宽限。
- `verify(token) -> bool`：摘要 + 常量时间比较；过期/宽限后拒绝；命中更新 `last_used_at`。
- `rotate() -> String`：签发新 active 令牌；旧 active 在宽限期内仍可 verify，之后拒绝并移除。
- `records() -> Vec<TokenRecord>`：全部摘要记录（不含明文）。
- `save(path) / load(path)`：只落摘要 JSON；回载后 TTL/宽限取默认（不轮换、无宽限）。

### 令牌记录样例（无明文）

```json
{
  "credentialId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "clientName": "demo-client",
  "digest": "sha256:9f2c8a1b3d5e6f071234567890abcdef1234567890abcdef1234567890abcdef",
  "createdAt": 1734686400000,
  "lastUsedAt": 1734686400123,
  "expiresAt": null
}
```

## 2.5 并发 `concurrency`

### `ConcurrencyGate`

- `new(max)`：内部 `tokio::sync::Semaphore`；`max` 至少为 1。
- `try_acquire() -> Result<OwnedSemaphorePermit, ()>`：超限返回 `Err(())`。
- `max() -> usize`；`in_flight() -> usize`：`max - 可用许可数`。

---

# 三、默认配额与错误码映射

| 项 | 默认 | 出处 |
| --- | --- | --- |
| 分页默认 limit | 50 | SPEC §10 `middleware.paginationDefaultLimit` |
| 单错误 issues 条数 | 32 | SPEC §10 `quota.maxIssues` |
| issues minified JSON 码点 | 16384 | SPEC §10 `quota.maxIssuesCodepoints` |
| 审计环形容量 | 1024 | SPEC §10 `audit.ringSize` |
| 并发在途上限 | 16 | SPEC §10 `session.maxConcurrent` |
| 旧令牌宽限 | 60000 ms | SPEC §10 `auth.gracePeriodMs` |

错误映射（SPEC §8.5 / §13.3）：鉴权/策略拒绝 → `PERMISSION_DENIED`(403)；版本陈旧 →
`TARGET_VERSION_MISMATCH`(409)；并发/过载 → `UNAVAILABLE`(503)；参数校验 →
`INVALID_ARGUMENT`(400)；宿主回调异常 → `INTERNAL`(500)。

# 四、与契约的偏差 / 追加

- `PaginateResult<T>` 追加派生 `PartialEq`，类型参数附带 `T: PartialEq` 边界（契约仅要求
  `Debug, Clone`）；`PageInfo` 追加派生 `PartialEq`。均为追加，不破坏既有签名。
- `schema` 的 pattern 为手写子集，未实现完整正则语法（见 1.6 注）。
- `AuditStore::new` 回载时以文件内已有最大 seq 续接；`TokenVault::load` 不恢复 TTL/宽限配置。
- 未引入与 `egm-core` 重复定义的共享类型；信封/错误类型由本 crate 独立提供。

# 五、测试结果

```bash
cargo test -p egm-middleware -p egm-host
```

- `egm-middleware`：22 passed（信封字段/双份携带、分页首页→末页/非法游标/指纹变化/limit 变化、
  版本匹配/不匹配/缺省拒绝、preview 模式与计划信封、Schema 嵌套聚合/枚举/范围/截断/不回显值）。
- `egm-host`：22 passed（端口回读/递增尝试、旧辅助函数 host 仅接受 IPv4 字面量（IPv6/主机名/空串 `InvalidInput`）、多 listener 统一端口与失败回滚、路径 / Host / Origin 策略拒绝、环形覆盖+落盘回载+脱敏、
  令牌生成/校验/只存摘要/落盘回载、并发上限与在途计数）。
- 文档测试：3 passed（workspace doctest）。

完整输出见 `docs/evidence/m2-libs/test-output.txt`（v0.1.0 快照；0.3.0 单测计数以 `cargo test --workspace` 为准：
core 21 + host 22 + middleware 22 = 65 单测 + 3 doctest，failed=0）。
