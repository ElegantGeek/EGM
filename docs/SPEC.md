# EGM Server SDK 规格（SPEC）

| 项 | 值 |
| --- | --- |
| 版本 | 0.13.0（2027-01-02） |
| 定位 | 纯粹、通用的 Android / JVM / Rust **MCP Server SDK**（Streamable HTTP + stdio），无任何 UI |
| 协议基线 | MCP 规范 2026-07-28，兼容 2025-11-25；JSON-RPC 2.0 |
| 内核底座 | 官方 Rust SDK `rmcp` 3.16（server 侧），不自研协议 / Schema / 传输栈 |
| 许可证 | Apache-2.0 |

> 边界声明：SDK **只做 MCP 协议与服务自身能力**，不内置任何业务工具，也不提供任何 UI /
> Compose 组件；业务工具、界面与业务约定由宿主注册实现。

## 1. 提供的能力

- **登记**：工具（tools）、静态资源（resources）、资源模板（resource templates）、
  提示（prompts）、补全（completions）；工具重名拒绝。工具名规则（0.13.0）：长度 1–64，字符仅
  `[A-Za-z0-9_.-]`，首字符为 ASCII 字母或数字（允许 `com.example.echo` / `a-b.c`）。
  工具支持运行期动态 upsert / unregister / set_tool_enabled 与 enabled 状态；静态 `register_tool` 仍严格重名拒绝。
- **协议**：初始化与协议能力协商、`server/discover`、`tools/list` 等工具 / 资源 / 提示 / 补全的
  列表与调用、任务协议通用方法（`tasks/get|update|cancel`）、MRTR（多轮回填）参数合并、日志等级。
- **列表分页**：`pagination.pageSize`（默认 `50`，`0` 不分页）；`tools/list`、`resources/list`、
  `resources/templates/list`、`prompts/list` 支持 `cursor` 入参并返回 `nextCursor`；
  游标为 `base64url("p:<offset>")`，非法 / 越界游标返回 JSON-RPC `-32602`（`invalid_cursor`）。
- **上下文工具**：`ToolContext` + `ContextToolHandler`；可读取工具名、请求 ID、客户端信息、
  协议版本、请求 `_meta`、进度令牌、任务 ID、取消令牌与 MRTR 回填（`inputResponses` / `requestState`）；
  提供进度通知、结构化日志、取消检测；旧协议保留服务端主动 elicitation / sampling / roots，
  现代协议（≥ `2026-07-28`）走 MRTR `input_required` + `input_responses` / `request_state`。
- **通知与订阅**：`notifications/tools|resources|prompts/list_changed`、`notifications/resources/updated`；
  旧协议 `resources/subscribe` + `subscriptions/listen`。
- **工具列表 API**：除 MCP 协议 `tools/list` 外，宿主可在进程内直接读取完整工具描述列表：
  Kotlin `EgmServer.listTools()` / `EgmServer.Builder.listTools()` → `List<EgmToolInfo>`；
  Rust `EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` / `SharedRegistry::list_tools()`
  → `Vec<ToolInfo>`（字段：name / title / description / input_schema / output_schema / annotations /
  meta / has_context / enabled，不含回调；`listTools()` 运行中为 native 宿主视图含禁用项，未运行扫描 Builder
  静态工具且 enabled 恒 true）。
- **传输**：Streamable HTTP 单端点（主路径）、stdio（桌面 / 测试）。
- **宿主基础件**：核心 = 强制 Bearer 鉴权、具体 IPv4 地址列表绑定（纯 IPv4，多选、去重保序）、
  Host / 路径 / Origin 访问策略、并发在途上限、基础状态、工具列表、优雅关闭、空闲端口探测与回读；
  可选企业模块 = RBAC、JWT、OAuth 元数据、TLS / mTLS、限流、审计、指标、Tasks（Cargo feature / module，
  默认 `enterprise` 汇总开启；`--no-default-features` 得纯核心）。
- **宿主控制与提示**：`start()` / `stop()` / `isRunning` / `status()` 启停与状态 API；
  Kotlin `EgmClientPrompt` 极简 AI 接入提示词（纯文本，无 UI）：固定头 + 端点 + 单独一行
  `端口：<port>` + Authorization，端口行全局恰好一次（端点 URL 内端口保留），端点严格按实际
  绑定的具体 IPv4 地址输出，无额外说明文字。
- **0.13.0 动态工具重构（工具级开关 + 运行期热更新）**：
  - Rust `SharedRegistry` 新增工具 enabled 状态与 `upsert_tool` / `unregister_tool` / `set_tool_enabled` /
    `tool_enabled` / `list_enabled_tools`；`upsert_tool` 同名替换保留既有 enabled 状态并返回
    `ToolUpsertOutcome::{Inserted,Replaced}`；工具名规则放宽为 `[A-Za-z0-9_.-]`（1–64，首字符字母/数字）；
    描述符校验 `input_schema` 必须为对象，可选 `output_schema`/`annotations`/`meta` 非 null 时必须为对象；
    校验失败不修改原条目、不广播。
  - 协议语义：`tools/list` 过滤禁用工具后按启用集合分页；禁用工具调用返回原生错误结果
    `tool_disabled: <name>`（在任务物化与同步执行之前拦截，不创建任务）；启用 / 禁用 / 替换 / 卸载在有效变更后广播
    `notifications/tools/list_changed`，同值 toggle / 无效卸载不广播；已准入在途调用始终使用进入时 handler 快照。
  - `status_json()`：`tools` / `toolCount` 为启用口径，新增 `disabledTools` / `registeredToolCount`；
    `ToolInfo.enabled` 恒序列化；`list_tools()` 返回宿主视图（含禁用项），`list_enabled_tools()` 返回启用集合。
  - JNI 新增 `upsertTool` / `unregisterTool` / `setToolEnabled` / `listTools` 4 个导出（总 14）；
    动态 handler 独立 `GlobalRef`、不持 `Instance` 锁回调；未运行/空地址停止态统一报未运行；
    `destroy` 传播清理失败。Kotlin 新增 `EgmToolHandler` / `EgmDynamicTool`、`EgmToolInfo.enabled`、
    `EgmStatus.disabledTools`、`EgmServer.upsertTool/unregisterTool/setToolEnabled`，运行中 `listTools()`
    读 native、`status()` 实时刷新；动态工具不持久化，stop/start 后需宿主重新注册。
  - 0.12.0 review 遗留修复：运行中保存生效配置为空（含 advancedConfigJson 覆盖）自动停服并释放旧监听与句柄；
    Rust 严格配置类型校验补全（`auth.token` / `network` / `server` 等非预期类型拒绝）；空地址 `start_http`
    跳过 TLS 证书加载；Kotlin `start()` 区分预期停止与 native 异常状态（检查 status `error` / 非空地址停止）；
    JNI 空列表 stopped 态不保留运行注册表；`stop`/`destroy`/启动清理失败不静默；`start_http` 置 active 延后到
    全部 listener 创建成功（失败回滚）；部分绑定失败释放已绑监听。
- **0.12.0 宿主契约修正**：`bindAddresses` 支持多选 / 全选 / 清空（空列表合法 = 0 项）；`validateBindAddresses([])` 返回 `[]`；`Builder` / `validate` / `build` / JSON `network.addresses=[]` 均合法；空列表 `start()` 不监听、保持停止、不报错；保存空列表由宿主自动停止 EGM（释放监听与运行态、不弹窗、不阻止保存）；补充宿主 UI 指导（网络地址选择 / 工具栏 / MCP 工具列表均折叠在二级页面）。
- **0.11.0 去冗余收口（架构审计见 [`AUDIT-ARCHITECTURE.md`](AUDIT-ARCHITECTURE.md)）**：
  - 协议层继续直接复用 rmcp 模型/实现（`ServerHandler`、`List*Result`、`CallToolResponse`、`TaskManager`、
    `SubscriptionContext`、MRTR `input_responses`、进度/取消、Streamable HTTP / stdio），EGM 只保留注册表桥接、
    统一薄分页 helper、旧协议订阅 bridge 与 Android/JNI/Kotlin/纯 IPv4/宿主契约/可选治理层。
  - 配置校验单一真源：Rust parser+validate 为唯一规则源；Kotlin Builder 只收集并序列化 JSON，`validate()`/`start()`
    调用 JNI `validateConfig`；`EgmNetworks.validate*` 同样委托 native；`egmctl validate-config/validate-addresses`
    调用 Rust CLI `egm-validate`（内部同一 `validate_config_json`）。
  - 企业模块可选 feature：`tls`/`jwt`/`rbac`/`rate-limit`/`audit`/`metrics`/`tasks`/`oauth`，汇总 `enterprise`（默认开启）。
  - Kotlin API 收敛：移除 `EgmPrincipal`、`EgmOAuthProtectedResource`、企业专用 Builder 字段、`auditTail` 与
    `EgmStatus` 企业扩展 map；企业配置经 `Builder.advancedConfigJson` 透传（深度合并、Bearer 强制）；保留
    `listTools()`/`EgmToolInfo`/`validate()`/`status()`（核心字段 + scheme/tls + raw）。
  - 删除死配置 `session.idleTimeoutMs` / `session.shutdownTimeoutMs`，JSON 中仍出现则校验明确报错。
- **历史行为与安全收紧（0.10.x 保留）**：
  - TLS 握手在 accept 后由独立任务并发完成；单连接握手超时 10s，单 listener 最多 64 个在途握手
    （达上限暂缓 accept，由内核 backlog 排队），慢握手不阻塞其它 TLS 连接。
  - 请求层级：`审计（最外层）→ 访问策略 → 鉴权 → RBAC → 限流 → 并发`；策略拒绝（Host / Origin / 路径）
    也进审计与 HTTP 指标。OAuth 元数据路由 `/.well-known/oauth-protected-resource` 独立成 router，
    仅经策略 + 审计层，不经鉴权 / RBAC / 限流 / 并发；`bind.path` 自动进入策略白名单。
  - RBAC 严格 fail-closed：非全权主体的非空请求体必须是 JSON 对象且含字符串 `method`，否则 400
    （`invalid_json_body` / `invalid_request_body` / `missing_method`）；空 body（GET / SSE）放行。
  - 任务并发独立配额：`tools/call` 物化任务前先取任务并发许可（上限 = `session.maxConcurrent`，
    独立于 HTTP 并发闸口），无槽位返回 JSON-RPC `-32603` `max_concurrent_reached`，结束 / 取消后释放。
  - 旧协议订阅按会话隔离：仅向订阅该 URI 的会话发 `notifications/resources/updated`；`subscriptions/listen`
    遇 broadcast `Lagged` 继续循环，仅 `Closed` 退出。
  - 配置严格校验：根必须为 JSON 对象；`pagination.pageSize` 非负整数；`auth.jwt` 为对象；
    `auth.principals` 为数组且 scopes 元素全字符串；HS256 `secret` ≥ 32 字节；`Retry-After` 封顶 3600s。
- **交付形态**：Rust crate（`egm-core` / `egm-host` / `egm-jni`）、JNI 单桥、Kotlin AAR；对外发布集为纯 SDK。

## 2. 不提供的能力

- 任何业务工具实现（文件管理、设备操作、领域数据等）。
- 任何 UI / Compose 组件、页面、开关控件、保存按钮或错误弹窗；启停开关与地址选择界面由宿主自行实现。
- LLM 对话管理、agent 循环、模型调用后端。
- 业务级封装或领域协议（错误码体系、批量协议、并发写入控制、两阶段提交等均由宿主自行设计）。
- 进程判定、单例持有、保活与部署场景相关能力；这些由宿主应用自行实现。
- fork rmcp 或重写 JSON-RPC / Schema / 传输栈。

## 3. 工具结果模型

工具 handler 返回原生 `rmcp::model::CallToolResult`（`egm-core` 重导出 `CallToolResult`、
`ContentBlock`）。`ToolFuture` 类型为：

```text
Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>
```

带上下文的回调为 `ContextToolHandler = Arc<dyn Fn(Value, ToolContext) -> ContextToolFuture + Send + Sync>`，
`ContextToolFuture` 为 `Pin<Box<dyn Future<Output = Result<CallToolResponse, String>> + Send>>`。

- `Ok(result)`：原样返回给客户端，SDK 不做额外包装或附加字段。
- `Err(msg)`：自动转为 `CallToolResult::error(vec![ContentBlock::text(msg)])`，`isError = true`。
- 未知工具：返回 `CallToolResult::error`，文本为 `tool_not_found: <name>`。
- 已注册但被禁用工具：返回 `CallToolResult::error`，文本为 `tool_disabled: <name>`（不创建任务、不执行 handler）。
- 宿主在需要结构化结果时，直接构造带 `structuredContent` 的 `CallToolResult`；SDK 不做额外 Schema 校验。

## 4. 网络与鉴权概览

- 纯 IPv4，只绑定 `network.addresses` 列出的具体 IPv4 地址（Kotlin `bindAddresses`），默认
  `["127.0.0.1"]`；多选 / 全选 / 清空，去重、保持顺序，不自动叠加地址、不自动回填；**空列表合法（真正 0 项）**，
  Builder / validate / build / JSON `network.addresses=[]` 均通过。校验拒绝通配地址、IPv6、方括号、主机名、
  链路本地、组播、广播与非法 IPv4。
- 地址枚举：`EgmNetworks.list()` 返回按网卡分组的可选 IPv4（含 `127.0.0.1`、全局去重、异常回退含 `127.0.0.1`）。
- 保存前校验：`EgmNetworks.validateBindAddresses(raw)` 调用 native `validateConfig`（Rust 唯一入口）校验并去重保序；
  `validateBindAddresses([])` 返回 `[]` 不抛错；仅非法项抛 `EgmException`，与 Builder 报错一致。
- 宿主契约（SDK 不提供 UI）：
  - 地址选择：`EgmNetworks.list()` 提供检测到的全部 IPv4（含 `127.0.0.1` 普通项）作为可选项；单一多选列表，支持多选 / 全选 / 清空。
  - 清空即真正 0 项，不自动回填；默认 `["127.0.0.1"]` 仅初始配置；保存后才生效（未保存不写配置、不重启）。
  - 若保存后的地址列表为空：必须自动关闭 / 停止 EGM（释放监听与运行态，`running=false` / `isRunning=false`），不弹窗报错、不阻止保存。
  - 空列表 `start()`：不监听、保持停止、不抛异常；非空列表按保存后的地址列表启动 / 重启。
  - 宿主 UI 指导：网络地址选择放在二级页面折叠展示；工具栏折叠在二级页面；MCP 工具列表折叠在二级页面。
- 强制 Bearer 鉴权：匿名配置被拒绝；token 留空自动生成 `egm_` + base64url(32B)；状态 JSON 与日志
  不回显明文 token。Host / 路径 / Origin 白名单；Host 白名单由实际绑定 IP 推导，仅绑定含
  `127.0.0.1` 时额外允许 `localhost`。请求体上限 4 MiB（413）；多地址绑定任一失败则整组回滚。
- 对等安全：RBAC 静态主体按 scope 判定；JWT Bearer 可选校验；OAuth 受保护资源元数据可选暴露；
  TLS / mTLS、限流、审计、指标为可选开关。错误码与 scope 映射细节见
  [`NETWORK-ACCESS.md`](NETWORK-ACCESS.md) 与 [`CORE-API.md`](CORE-API.md)。

细节见 [`NETWORK-ACCESS.md`](NETWORK-ACCESS.md)。

## 5. 配置模型

配置以 JSON 传入（Rust `EgmConfig::from_json_str` / Kotlin Builder 映射）。缺省字段取默认值，
未知键忽略；已知键类型 / 取值非法时返回错误。配置承载服务名 / 版本 / 说明、端口路径、绑定地址列表、
鉴权 token、主体与 JWT、访问白名单、并发、任务、分页、日志、elicitation、限流、审计、TLS。

顶层键（camelCase）：

| 键 | 类型 / 默认 | 说明 |
| --- | --- | --- |
| `transport` | `streamable-http`（默认）/ `stdio` / `worker` | 传输类型。 |
| `server{name,version,instructions}` | 对象 | 服务信息与使用说明。 |
| `bind{address,port,path}` | 对象 | `address` 仅作缺省网络推导；`port` / `path` 为端口与端点路径（默认 `/mcp`）。 |
| `network{addresses}` | 字符串数组，默认 `["127.0.0.1"]` | 具体 IPv4 列表；空数组合法（0 项，不监听、服务保持停止）；非法项报错。 |
| `auth{enabled,token,tokenTtlMs,gracePeriodMs,allowAnonymous,principals,jwt}` | 对象 | Bearer 鉴权；强制 Bearer，匿名启动直接拒绝。 |
| `auth.principals[]` | `{name,token,scopes[]}` | RBAC 静态主体；`name` / `token` 必填、非空且不重复，`token` 不得与 `auth.token` 重复；**缺省 / 空 `scopes` = 默认拒绝，显式 `["*"]` 才全权**。 |
| `auth.jwt{enabled,algorithm,secret,publicKeyPem,issuer,audience,leewaySecs,scopeClaim}` | 对象 | JWT 校验；`algorithm` ∈ HS256 / RS256 / ES256；HS256 `secret` ≥ 32 字节；`leewaySecs` 默认 30，`scopeClaim` 默认 `scope`。 |
| `oauth{protectedResource{resource,authorizationServers,scopesSupported}}` | 对象 | OAuth 受保护资源元数据；`resource` 必填、`authorizationServers` 非空。 |
| `access{whitelistPaths,allowedOrigins}` | 字符串数组 | 路径 / Origin 白名单；默认 `whitelistPaths=["/mcp"]`、`allowedOrigins=[]`。 |
| `session{maxConcurrent}` | 整数 | 默认 16，必须 ≥ 1。旧 `idleTimeoutMs` / `shutdownTimeoutMs`（死配置）已删除，出现即报错。 |
| `tasks{enabled,pollIntervalMs,ttlMs}` | 对象 | 默认 `false` / 1000 / 300000；后两者必须 ≥ 1。 |
| `elicitation{enabled}` | 布尔，默认 `true` | 服务端 elicitation 开关。 |
| `pagination{pageSize}` | 数值，默认 `50` | `0` 表示不分页。 |
| `logging{enabled}` | 布尔，默认 `true` | 结构化日志通知开关。 |
| `rateLimit{enabled,requestsPerSecond,burst,perToken}` | 对象 | 默认 `false` / 0.0 / 0 / `true`；启用时 rps 有限且 >0；`perToken=false` 为全局共享桶。 |
| `audit{enabled,capacity,persistPath}` | 对象 | 默认 `false` / 256 / 无；启用时 `capacity ≥ 1`；`persistPath` 为 JSONL 追加落盘路径。 |
| `tls{enabled,certPath,keyPath,clientCaPath,clientAuth}` | 对象 | TLS；启用需 `certPath` + `keyPath`；`clientAuth` ∈ none / optional / require，非 none 需 `clientCaPath`。 |

- 网络配置唯一键：`network.addresses`（具体 IPv4 字符串数组；空数组合法 = 不监听；`{"network":{}}` 用默认 `["127.0.0.1"]`）。
- 缺省 `network` 时支持 `bind.address` 推导：`""` / `127.0.0.1` / `localhost` → `["127.0.0.1"]`，
  其他具体 IPv4 → `[该地址]`，非法项报错。
- 具体键值与 Rust / Kotlin 类型见 [`CORE-API.md`](CORE-API.md) 与 [`ANDROID.md`](ANDROID.md)。

## 6. 线程与并发

- 所有公共类型可跨线程使用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
- `ToolFuture` 为 `Send`，异步闭包内不得持有阻塞锁。
- `session.maxConcurrent` 并发许可绑定到响应体生命周期：覆盖工具真实执行期（含 SSE 流），超限请求
  返回 503 `UNAVAILABLE`（`max_concurrent_reached`）。`status_json()` 的 `concurrentRequests` /
  `maxConcurrent` 反映实际在途与上限。
- 任务路径另有独立 `ConcurrencyGate`（上限同为 `session.maxConcurrent`，独立于 HTTP 闸口）；
  物化任务无槽位返回 `-32603` `max_concurrent_reached`，任务结束 / 取消 / 失败 / 超时后释放。
- Kotlin 侧 `start()` / `stop()` / `destroy()` 为阻塞调用，必须在后台线程发起，不得在 Android 主线程调用。

## 7. 已知边界

- Tasks 无 `tasks/list` 入口；任务状态存进程内存，退出清空。
- `logging/setLevel` 会记录等级；日志通知受 `logging.enabled` 与当前级别过滤。
- HTTP 请求不接受批量 JSON-RPC 数组；stdio 响应可能并发乱序，客户端 MUST 按 JSON-RPC `id` 关联。
- 静态 `@EgmTool` 描述变更需重启服务生效；运行期动态工具通过 `upsertTool` / `unregisterTool` /
  `setToolEnabled` 热更新（不持久化，stop/destroy 后需重新注册）；列表变更 / 资源更新通知由服务端在有效变更事件时主动广播。
- ABI 仅出 `arm64-v8a`；其他架构需在构建脚本追加交叉编译（`ABIS` 环境变量）。
- SDK 不提供 UI；地址选择、启停开关等界面由宿主自行实现。

## 8. 验收与状态

- 验收以 `bash scripts/verify.sh` 实测为准（FAIL=0 为通过）；测试计数、产物大小与校验和以脚本输出为准。
- 发布集由 `bash scripts/package-release.sh` 生成到 `dist/`：`EGM-0.13.0.aar`、
  `EGM-0.13.0-maven.zip`、`EGM-0.13.0-src.tar.gz`、`EGM-CHANGELOG-v0.13.0.md`、
  `EGM-SHA256SUMS-v0.13.0.txt`。
- 真机连通与强制 token 真机链路以实测为准。
