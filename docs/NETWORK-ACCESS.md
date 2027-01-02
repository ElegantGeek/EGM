# 网络接入与访问控制（NETWORK-ACCESS）

> 适用版本 0.13.0。纯 IPv4；只绑定 `network.addresses` 列出的具体 IPv4 地址（默认 `["127.0.0.1"]`，
> 多选、去重保序）；强制 Bearer 鉴权。

## 1. 地址列表绑定

| 项 | 说明 |
| --- | --- |
| 绑定范围 | 仅 `bindAddresses` 列出的具体 IPv4 地址；多选 / 全选 / 清空，去重、保持输入顺序；空列表 = 0 项（不监听）。 |
| 地址默认 | `["127.0.0.1"]` 只是初始 / 未配置默认；不自动叠加地址，未列出的地址不开端口。 |
| 非法取值 | `0.0.0.0`、IPv6、方括号、主机名、链路本地 / 组播 / 广播及非法 IPv4 均报错；**空列表合法**。 |

- **Kotlin**：`EgmServer.Builder.bindAddresses: MutableList<String>`（默认 `mutableListOf("127.0.0.1")`）；
  `EgmServer.bindAddresses: List<String>` 只读返回原始输入。`validate()` / `build()` / `start()` 经 JNI
  `validateConfig` 调用 Rust 唯一校验入口；`EgmNetworks.validateIpLiteral` / `validateBindAddresses` 同源。
- **Rust**：`NetworkConfig { addresses: Vec<String> }`，默认 `["127.0.0.1"]`；
  `EgmServerBuilder::bind_addresses(ips)` / `.network(NetworkConfig)`；非法配置在启动前报错。
- **状态**：`status()` / `status_json()` 的 `addrs` 为实际绑定的具体 IPv4 `ip:port` 列表，`addr` 为首地址。

### 地址校验

地址必须是严格点分十进制 IPv4 字面量；拒绝 IPv6、方括号、主机名、`0.0.0.0`、链路本地
`169.254.0.0/16`、组播 `224.0.0.0/4`、广播 `255.255.255.255`。`127.0.0.1` 是普通可选项。

### 地址选择列表（Kotlin `EgmNetworks`）

- `list(): List<EgmNetworkInterface>`：按网卡分组枚举 up 接口的具体 IPv4（含 `127.0.0.1`、全局按地址去重；
  枚举异常时回退为含 `127.0.0.1` 的列表）。
- `validateIpLiteral(raw): String`：严格 IPv4 校验与规范化；错误字段名为 `builder.bindAddresses`。
- `validateBindAddresses(raw: List<String>): List<String>`：保存前校验，逐项校验、去重保序；**`validateBindAddresses([])` 返回 `[]`、不抛错**；
  仅非法项抛 `EgmException`（Rust 校验入口文案，与 Builder 一致）。

**宿主接入契约（SDK 不提供 UI）**：

- 可选地址：`EgmNetworks.list()` 提供检测到的全部 IPv4（含 `127.0.0.1` 普通项）；单一多选列表（宿主展平），支持多选 / 全选 / 清空；`127.0.0.1` 与其它地址同构。
- 清空即真正 0 项；SDK 不自动回填 `127.0.0.1`，默认值仅用于初始配置。
- 保存后才生效：未保存不写配置、不重启；保存按钮由宿主提供。
- 若保存后的地址列表为空（含 `advancedConfigJson` 深度合并后的生效配置 `network.addresses=[]`）：必须自动关闭 / 停止 EGM
  （释放监听与运行态，`running=false` / `isRunning=false`、`status()=null`），不弹窗报错、不阻止保存；若 EGM 正在运行，
  `EgmServer.start()` 检测到生效地址为空会自动停服并释放旧监听与 native 句柄（清理失败抛 `EgmException` 不静默）。
  空列表 `start()` 也不监听、保持停止、不抛异常、不加载 TLS 证书。
- 宿主 UI 指导：网络地址选择放在二级页面折叠展示；工具栏折叠在二级页面；MCP 工具列表折叠在二级页面。

### 配置 JSON

唯一网络配置为 `network.addresses`（具体 IPv4 字符串数组）：

- `{"network":{"addresses":["127.0.0.1","192.168.1.5"]}}`：显式列表，解析时规范化、去重保序。
- `{"network":{}}`：省略 `addresses` 时沿用默认 `["127.0.0.1"]`。
- `{"network":{"addresses":[]}}`：合法，表示 0 项（不监听、服务保持停止）；含非法项报错。
- 未配置 `network` 时可由 `bind.address` 推导：`""` / `127.0.0.1` / `localhost` → `["127.0.0.1"]`，
  其他具体 IPv4 → `[该地址]`，非法项报错；非法 / 过期网络键返回明确错误并提示 `network.addresses`。

## 2. 强制 Bearer 鉴权

- 鉴权恒开启：匿名配置在启动配置阶段报错。
- token 留空 / 空白时自动生成 `egm_` + base64url(32B 随机，无 padding)；随机源优先 OS `getrandom`，
  其次 `/dev/urandom`，全部不可用时 fail-closed panic。
- Bearer 认证方案大小写不敏感（RFC 9110 / 6750）；无 token / 不匹配返回 401；策略拒绝返回 403。
- 状态 JSON、日志不回显明文 token；`EgmClientPrompt` 按用户主动复制用途包含 token。
- `tokenTtlMs` 为预留字段，当前静态 token 不轮换。
- `session.maxConcurrent` 许可绑定响应体生命周期（含工具执行期与 SSE 流）；超限返回 503 `UNAVAILABLE`
  （`max_concurrent_reached`）；`status` 的 `concurrentRequests` 为真实在途计数。

### RBAC 静态主体

- 配置：`auth.principals=[{name,token,scopes}]`；`name` / `token` 非空且不重复，`token` 不得与 `auth.token` 重复；**缺省 / 空 `scopes` = 默认拒绝（无权限），显式 `["*"]` 才全权**。
- 判定：`*` 全权；`tools:*` 为前缀通配（匹配 `tools:call` 等同前缀 scope）；其余精确匹配。
- RPC 方法 → 必需 scope（公开方法如 `initialize` / `ping` / 通知类不要求 scope）：

| 方法 | scope |
| --- | --- |
| `tools/call`、`tasks/get`、`tasks/update`、`tasks/cancel` | `tools:call` |
| `tools/list` | `tools:list` |
| `resources/read` | `resources:read` |
| `resources/list`、`resources/templates/list` | `resources:list` |
| `resources/subscribe`、`resources/unsubscribe` | `resources:read` |
| `prompts/get` | `prompts:get` |
| `prompts/list` | `prompts:list` |
| `completion/complete` | `completion:complete` |
| `subscriptions/listen` | `subscriptions:listen` |
| `logging/setLevel` | `logging:set` |

- **fail-closed 请求体校验**：非全权主体的空 body（GET / SSE）放行；非空 body 必须是合法 JSON 对象且含字符串 `method`，否则 403/400 `PERMISSION_DENIED`，reason 分别为 `invalid_json_body`（非合法 JSON）、`invalid_request_body`（非对象，含 batch 数组）、`missing_method`（缺 / 非字符串 method）。
- 无权限返回 HTTP 403，`egmCode: PERMISSION_DENIED`，`reason: scope_required:<scope>`。

### JWT Bearer 校验

- 配置：`auth.jwt{enabled,algorithm,secret,publicKeyPem,issuer,audience,leewaySecs,scopeClaim}`。
- 算法：HS256（对称，需 `secret`，且 ≥32 字节）/ RS256 / ES256（需 `publicKeyPem`，SPKI PEM）；`leewaySecs` 默认 30，`scopeClaim` 默认 `scope`。
- 校验签名、`exp` / `nbf` / `iss` / `aud` 与 scope；错误前缀：`jwt_malformed` / `jwt_unsupported_alg` /
  `jwt_bad_signature` / `jwt_expired` / `jwt_not_yet_valid` / `jwt_bad_issuer` / `jwt_bad_audience` /
  `jwt_missing_key` / `jwt_invalid_key`。

### OAuth 受保护资源元数据

- 配置：`oauth.protectedResource{resource,authorizationServers,scopesSupported}`；`resource` 必填、`authorizationServers` 非空。
- 暴露 `GET /.well-known/oauth-protected-resource`（RFC 9728）；该路由为独立 metadata router，仅经过访问策略 + 审计层，**不经鉴权 / RBAC / 限流 / 并发**；未认证 401 响应带
  `WWW-Authenticate: Bearer resource_metadata="<path>"`。

### TLS / mTLS

- 配置：`tls{enabled,certPath,keyPath,clientCaPath,clientAuth}`；启用需 `certPath` + `keyPath`；
  `clientAuth` ∈ `none` / `optional` / `require`，非 `none` 需 `clientCaPath`。
- 状态 `scheme` 为 `https`；`capabilities.tls` / `mtls` 反映 TLS 与客户端证书校验是否启用。
- **并发握手（0.11.0）**：TCP accept 后由独立任务并发完成 TLS 握手；单连接握手超时 10s，单 listener 最多 64 个在途握手（达上限暂缓 accept，由内核 backlog 排队），慢握手不再阻塞其它 TLS 连接；`tls` 为可选 feature（默认 `enterprise` 开启）；状态 `scheme/tls` 反映真实开关。空地址 `start_http` 在构建 TLS acceptor 之前直接返回停止态，不加载证书。

### 限流与审计

- **限流**：`rateLimit{enabled,requestsPerSecond,burst,perToken}`；令牌桶，按主体指纹分桶（`perToken=true`，默认）或全局共享桶（`false`）；启用时 `requestsPerSecond` 必须 >0；超限 429 + `Retry-After`，`egmCode: RATE_LIMITED`，`reason: retry_after_ms:<ms>`；`Retry-After` 封顶 3600s。
- **审计**：`audit{enabled,capacity,persistPath}`；HTTP 级与工具级记录；主体仅存指纹 `sha256:<12hex>`；环形队列超容量丢最旧；`persistPath` 为 JSONL 追加落盘路径（文件 append 移到锁外，写失败忽略，不 panic）；`audit_tail(limit)` 读取最近记录。策略拒绝（Host / Origin / 路径）也进入审计与 HTTP 指标。
- **配置严格校验（0.11.0 单一真源）**：Rust parser + validate 是唯一规则源；Kotlin `validate()/start()` 走 JNI `validateConfig`，`EgmNetworks.validate*` 同源，`egmctl` 调 bin `egm-validate`。根必须为 JSON 对象；`bind.port` 0..=65535 整数；`bind.path` 非空且以 `/` 开头；`session.maxConcurrent` ≥ 1；`pagination.pageSize` 非负整数；类型非法（负数 / 字符串 / 非布尔 / 非字符串数组 / 非对象）一律 Err（0.13.0 补全 `auth.token` / `network` / `server` / `bind` / `access` / `session` / `tasks` / `pagination` / `logging` / `rateLimit` / `audit.persistPath` / `auth.jwt` / `principals` / `oauth.protectedResource` / `tls` 等严格类型检查）；`auth.jwt` 必须为对象；`auth.principals` 为数组且 scopes 全字符串；主体 `name`/`token` 非空且不重复、token 不与 `auth.token` 重复；HS256 `secret` ≥ 32 字节；OAuth `authorizationServers` 非空；`rateLimit` 启用时 rps >0、burst 非负整数；`audit.capacity` ≥ 1；`tasks.pollIntervalMs`/`ttlMs` ≥ 1；禁用 feature 时启用对应企业配置报 `requires egm-core feature ...`。已删除死配置 `session.idleTimeoutMs` / `session.shutdownTimeoutMs`，出现即报错。
- **订阅隔离（旧协议）**：`resources/subscribe` 按会话（`peer_info` 地址键）隔离，`broadcast_resource_updated` 仅向订阅该 URI 的会话发 `notifications/resources/updated`，发送失败清理；`subscriptions/listen` 遇 broadcast `Lagged` 继续循环，仅 `Closed` 退出。

### 应用错误码

| 码 | `egmCode` | HTTP | 说明 |
| --- | --- | --- | --- |
| 10001 | `PERMISSION_DENIED` | 401 | 缺 / 无效 Bearer。 |
| 10002 | `PERMISSION_DENIED` | 403 / 400 | RBAC 缺 scope、策略拒绝；fail-closed 非对象 / 缺 method 请求体 400（reason `invalid_json_body` / `invalid_request_body` / `missing_method`）。 |
| 10003 | `UNAVAILABLE` | 503 | 并发已满（`max_concurrent_reached`）。 |
| 10004 | `RATE_LIMITED` | 429 | 限流（附 `Retry-After`）。 |
| 10005 | `PAYLOAD_TOO_LARGE` | 413 | body 过大（`body_too_large`）。 |

## 3. Host / 路径 / Origin 策略

- **Host 白名单**：只由实际绑定的具体 IP 推导；仅当绑定地址包含 `127.0.0.1` 时额外允许 `localhost`。
  Host 校验在鉴权层之前（防 DNS rebinding）。
- **Origin 白名单**：空表示不校验；配置后只允许列表内 Origin。
- **路径白名单**：仅放行配置的 MCP 端点路径（默认 `/mcp`）；配置的 `bind.path` 自动加入白名单，配置 OAuth 时元数据路径一并自动加入。
- 层序（外 → 内）：审计（最外层）→ 访问策略（Host / 路径 / Origin）→ 鉴权（Bearer / JWT）→ RBAC → 限流 → 并发闸口 → 服务。

## 4. 绑定与端口

- 多地址绑定为同一整组：统一端口，任一地址失败即回滚已绑监听并返回含 `ip:port` 的错误。
- 端口 `0` 由系统分配空闲端口，实际端口 / 地址从状态快照回读。
- 请求体上限 4 MiB（超限 413），当前不可由 SDK 配置调整。

## 5. HTTP 与 stdio 接入要点

- HTTP：`Content-Type: application/json`；`Accept` 必须同时含 `application/json` 与 `text/event-stream`
  （否则 406）；鉴权头 `Authorization: Bearer <token>`。
- 会话：`Mcp-Session-Id` 由服务端在 initialize 响应回传，后续请求携带。
- HTTP 响应为 `text/event-stream`（SSE）：首个事件可能是预热事件，客户端须按 SSE 聚合连续 `data:` 行后解析。
- stdio：响应可能并发乱序，客户端 MUST 按 JSON-RPC `id` 关联请求 / 响应。
- HTTP 不接受批量 JSON-RPC 数组。
- `EgmClientPrompt` 生成四段极简提示词（固定头 + 端点 + 单独一行 `端口：<port>` + Authorization），
  端点按 `status().addrs` 去重保序输出，`0.0.0.0` 防御性过滤；端口行全局唯一。

## 6. 风险边界

- 只在可信网络下列出局域网 / VPN 等具体 IPv4；未列出的地址端口不开。Host 白名单、强制 token 与
  可选 Origin 白名单缓解跨设备访问风险。
- SDK 不做网络隔离、NAT / 端口转发；跨设备可达性依赖宿主所在网络环境。
- 真机连通与强制 token 真机链路以实测为准。
