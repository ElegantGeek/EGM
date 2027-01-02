---
name: egm
description: "V5.2.0 · EGM：只对接 EGM 服务端 SDK（0.13.0，纯 IPv4、无 UI）——Gradle/AAR 集成、@EgmTool/@EgmResource/@EgmPrompt 业务登记、Rust EgmServerBuilder 与 ToolContext、bindAddresses 多选/空列表合法且不监听（保存空自动停服不弹窗、UI 折叠二级页面）、EgmNetworks/validateBindAddresses、动态工具（EgmDynamicTool/EgmToolHandler、upsertTool/unregisterTool/setToolEnabled、enabled/tool_disabled/disabledTools、不持久化）、EgmServer.listTools/EgmToolInfo 与 Rust list_tools/ToolInfo、强制 Bearer、配置校验单一真源（native validateConfig/egm-validate）、可选企业 feature、advancedConfigJson、notifyResourceUpdated、EgmClientPrompt、EgmStatus、verify 与 JNI 排障。触发词：EGM、Elegant Geek MCP Server SDK、egm-core、egm-jni、@EgmTool、EgmServer、EgmDynamicTool、EgmToolHandler、upsertTool、unregisterTool、setToolEnabled、tool_disabled、bindAddresses、EgmNetworks、listTools、list_tools、egmctl、Android 接入 EGM 服务端、EGM AAR 排障、EGM SDK、EGM 构建、EGM verify。仅当任务涉及对接/开发/构建/排查 EGM 服务端 SDK 时使用；不用于 MCP 接入/连接、MCP 客户端/探针配置、端口校验与端口档案（走 mcp-link skill）；不用于通用 MCP 协议/概念问答（查 MCP 规范文档）；不用于设备连通/ADB（走 eglink）。"
metadata:
  version: "5.2.0"
  category: "workflow"
  tags: "egm, sdk, android, rust, server"
  owner: "ElegantGeek"
---

# EGM — Elegant Geek MCP Server SDK v0.13.0（skill V5.2.0）

职责边界：**只对接 EGM 服务端 SDK**——通用 MCP Server SDK（tools/resources/resource templates/prompts/completions、列表游标分页、上下文工具、通知与订阅、任务扩展、Streamable HTTP + stdio、具体 IPv4 地址列表绑定、强制 Bearer、Host/Origin、4 MiB、并发闸口、RBAC、JWT、OAuth 元数据、TLS/mTLS、限流、审计、指标、状态查询、工具列表、EgmClientPrompt）；**无任何 UI / Compose / 示例工程**；业务工具、业务封装、保活与界面由宿主实现。**MCP 接入/连接、客户端/探针、端口校验与端口档案 → `mcp-link` skill**；设备连通/ADB → `eglink`。

## 键

- `R` = EGM 仓库根；未指定先问，不猜。
- `A` = 目标宿主工程根；未给且只贴代码 → 占位 / 相对路径，落盘改文件先问。
- `V` = SDK 版本，基线 `0.13.0`；`R` 版本更高或事实冲突 → 查 `R` 源码/文档并先更新本 skill。
- `C` = `egmctl` CLI：PATH 中有 `egmctl` 直接用；否则 `python3 <本 skill 目录>/egmctl.py`。仓库命令加 `--repo R` 或先 `cd R`。

## 固定事实（0.13.0）

- **包/基线**：`com.elegantgeek.egm:egm:0.13.0`（`R/android/maven` 或 `libs/egm-0.13.0.aar`）；minSdk 24 / compileSdk 35 / JDK 17；ABI `arm64-v8a`；AAR 已合并 `INTERNET`；POM 依赖 `kotlin-stdlib`、`kotlin-reflect 2.4.20`（api）；混淆以 AAR `proguard.txt` 为准；发布集 `R/dist/` 五件（`EGM-0.13.0.aar` / `-maven.zip` / `-src.tar.gz` / `EGM-CHANGELOG-v0.13.0.md` / `EGM-SHA256SUMS-v0.13.0.txt`）；无安装包、示例或 UI。`C info --json` 取当前版本/坐标/产物/文档。
- **传输/鉴权**：Streamable HTTP（默认 `/mcp`，`port=0` 系统分配并回读）+ stdio；强制 Bearer（禁止匿名）；token 留空自动生成 `egm_`+Base64Url(32B)，随机源失败 fail-closed；`EgmToken.generate()/mask()`；status/日志不回显 token；Bearer scheme 大小写不敏感。
- **请求层级与路由**：审计（最外层）→ 访问策略（Host/路径/Origin）→ 鉴权（Bearer/JWT）→ RBAC → 限流 → 并发；策略拒绝也进审计与 HTTP 指标。OAuth 元数据 `GET /.well-known/oauth-protected-resource` 为独立 metadata router，仅过策略 + 审计层，不经鉴权/RBAC/限流/并发；`bind.path` 自动进策略白名单，配 OAuth 时元数据路径一并自动加入。
- **核心与可选企业模块（Cargo feature）**：核心 = tools/resources/prompts + HTTP/stdio + 纯 IPv4 绑定 + Bearer + 基础状态 + 工具列表；可选 feature `tls`/`jwt`/`rbac`/`rate-limit`/`audit`/`metrics`/`tasks`/`oauth`，汇总 `enterprise`（默认开启；`--no-default-features` 纯核心）。禁用 feature 而配置启用对应模块 → 校验报 `requires egm-core feature ...`。Kotlin 侧企业配置统一经 `Builder.advancedConfigJson`（JSON 对象，深合并；Bearer enabled/token 强制保留）透传，无企业专用 Builder 字段/类型。
- **安全扩展（可选）**：RBAC 静态主体 `auth.principals=[{name,token,scopes}]`（**缺省/空 `scopes` = 默认拒绝，显式 `["*"]` 才全权**；`tools:*` 前缀通配；无权限 403 `scope_required:<scope>`）；非全权主体空 body（GET/SSE）放行，非空 body 必须是合法 JSON 对象且含字符串 `method`，否则 400/403 `10002`，reason `invalid_json_body` / `invalid_request_body`（含 batch 数组）/ `missing_method`。JWT `auth.jwt`（HS256/RS256/ES256，ring 实现；HS256 `secret` ≥32 字节，非 HS256 需 publicKeyPem）；OAuth 受保护资源元数据 `oauth.protectedResource`（`authorizationServers` 非空）；TLS/mTLS `tls{enabled,certPath,keyPath,clientCaPath,clientAuth}`；限流 `rateLimit{enabled,requestsPerSecond,burst,perToken}`（启用时 rps>0；429 + `Retry-After`，封顶 3600s，`10004 RATE_LIMITED`）；审计 `audit{enabled,capacity,persistPath}`（主体仅指纹 `sha256:12hex`；审计条目经 Rust `audit_tail()`/JSONL 读取；Kotlin 0.11.0 已移除 `auditTail()`）。错误码：10001 未认证 / 10002 拒绝 / 10003 并发满 / 10004 限流 / 10005 body 过大。
- **RBAC scope 映射**：`tools/call|tasks/get|tasks/update|tasks/cancel`→`tools:call`；`tools/list`→`tools:list`；`resources/read`→`resources:read`；`resources/list|resources/templates/list`→`resources:list`；`resources/subscribe|resources/unsubscribe`→`resources:read`；`prompts/get`→`prompts:get`；`prompts/list`→`prompts:list`；`completion/complete`→`completion:complete`；`subscriptions/listen`→`subscriptions:listen`；`logging/setLevel`→`logging:set`；其余公开方法（initialize/ping/通知类）不要求 scope。
- **网络唯一模型**：`EgmServer.Builder.bindAddresses: MutableList<String>` 多选/全选/清空具体 IPv4，默认 `["127.0.0.1"]`（仅初始配置）；`EgmServer.bindAddresses` 只读返回原始输入；`validate()`/`start()` 经 native 校验规范（去重保序）；未列出地址不开端口。**空列表合法 = 真正 0 项，不自动回填**：Builder / `validate()` / `build()` / JSON `network.addresses=[]` 均通过；`start()` 空列表不监听（跳过 TLS 证书加载）、保持停止（`isRunning=false`、`status()=null`）、不抛异常。运行中保存生效配置为空（含 `advancedConfigJson` 合并后 `network.addresses=[]`）：`EgmServer.start()` 自动停服并释放旧监听与 native 句柄（严格清理，失败抛 `EgmException` 不静默）；非空生效配置下 native 返回 stopped 视为状态异常抛 `EgmException`（与预期空地址停止区分）。拒绝 `0.0.0.0`、IPv6、方括号、主机名、非法 IPv4、链路本地/组播/广播。JSON 唯一网络键 `network.addresses`（Android 用显式 `JSONArray` 写入）；旧/非法键报错。
- **`EgmNetworks`**：`list(): List<EgmNetworkInterface>` 提供检测到的全部 IPv4（含 `127.0.0.1` 普通项、按地址去重、异常回退含 `127.0.0.1`）；`validateIpLiteral(raw)` 与 `validateBindAddresses(raw: List<String>): List<String>` 均构造 JSON 调 JNI `validateConfig`（Rust 唯一规则源）并读 `network.addresses`；**`validateBindAddresses([])` 返回 `[]`、不抛错**；仅非法项抛 `EgmException`（Rust 英文文案，与 Builder 一致）。
- **宿主接入契约（SDK 不提供 UI，宿主必须遵守）**：
  - 地址选择：`EgmNetworks.list()` 提供检测到的全部 IPv4（含 `127.0.0.1` 普通项）作为可选项；单一多选 IPv4 列表，支持多选 / 全选 / 清空；`127.0.0.1` 是普通一项；清空 = 真正 0 项，不自动回填；默认值仅初始配置。
  - 保存才生效：宿主提供保存按钮（未保存不写配置、不重启）。
  - 保存后地址列表为空：**必须自动关闭/停止 EGM**（`stop()`/`destroy()` 释放监听与运行态，`running=false`/`isRunning=false`、`status()=null`），**不弹窗报错、不阻止保存**；保存后非空则按新列表启动/重启。空列表 `start()` 不监听、保持停止、不抛异常。
  - 宿主 UI 指导：**网络地址选择放在二级页面折叠展示；工具栏折叠在二级页面；MCP 工具列表折叠在二级页面**。
- **配置校验单一真源**：Rust schema+validate 是唯一规则源；Kotlin `Builder.validate()` / `EgmServer.validate()` / `start()` 调 JNI `validateConfig`；`EgmNetworks.validate*` 同入口；`egmctl validate-config/validate-addresses` 调 Rust CLI `egm-validate`。Rust 公开 `validate_config_json` / `validate_config_summary`。
- **工具列表（不弱化）**：MCP 协议 `tools/list` 由内核提供（带分页与元数据扩展；0.13.0 起**过滤禁用工具后按启用集合分页**）；进程内 API——Kotlin `EgmServer.listTools()` / `EgmServer.Builder.listTools()` → `List<EgmToolInfo>`；Rust `EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` / `SharedRegistry::list_tools()` → `Vec<ToolInfo>`（name/title/description/input_schema/output_schema/annotations/meta/has_context/**enabled**，不含回调；`ToolInfo.enabled` 恒序列化；Rust 另有 `list_enabled_tools()` / `EgmServer::list_enabled_tools()`）；**两侧均按工具名升序稳定排序**。运行中 `EgmServer.listTools()` 读 native 完整注册表（静态 + 动态，含禁用项，enabled 准确）；未运行扫描 Builder 静态工具（enabled 恒 true）。`EgmStatus.tools` 为启用工具名列表，`disabledTools` 为禁用工具名列表。
- **动态工具（0.13.0）**：Kotlin `fun interface EgmToolHandler { fun call(argumentsJson: String): String }`；`data class EgmDynamicTool(name, description, inputSchemaJson={"type":"object"}, handler, title=null, outputSchemaJson=null, annotationsJson=null, metaJson=null)`；Kotlin 只组装 descriptor JSON 并检查可选字段为 JSON 对象，名称/结构语义由 native 单点校验。`EgmServer` 运行期 API：`upsertTool(tool)`（返回 Unit；插入恒启用，同名替换保留既有 enabled 并替换 handler；Rust 对应 `upsert_tool` 返回 `ToolUpsertOutcome::{Inserted,Replaced}`）、`unregisterTool(name): Boolean`、`setToolEnabled(name, enabled): Boolean`；未运行抛 `EgmException`。工具名规则：长度 1–64，字符仅 `[A-Za-z0-9_.-]`，首字符 ASCII 字母/数字（放宽 `com.example.echo`/`a-b.c`；拒绝空、空格、`/`、`:`、`.`/`-` 开头、65 长度）；描述符校验失败不改原条目、不广播；有效变更（插入/替换/启用/禁用/卸载）广播 `notifications/tools/list_changed`，同值 toggle / 无效卸载不广播；已准入在途调用使用进入时 handler 快照；禁用工具 `tools/call` 在任务物化前拦截并返回 `isError=true` 文本 `tool_disabled: <name>`（不创建任务）；JNI 新增 `upsertTool/unregisterTool/setToolEnabled/listTools` 4 导出（总 14），动态 handler 独立 `GlobalRef` 且不持锁回调；动态工具**不持久化**，`stop()`/`destroy()` 后消失，重新 `start()` 仅恢复 Builder 静态工具。
- **协议能力**：分页 `pagination.pageSize`（默认 50，0=不分页；`tools/list`/`resources/list`/`resources/templates/list`/`prompts/list` 返回 `nextCursor`，游标 `base64url("p:<offset>")`，非法游标 -32602）；上下文工具 `ToolContext` + `ContextToolHandler` + `ToolRegistration::with_context(...)`（进度/取消/日志/elicitation/sampling/roots；≥2026-07-28 走 MRTR `input_required` 与 `input_responses`/`request_state`）；协议模型/传输/分页/订阅/MRTR/Tasks 尽量透传复用 rmcp，见 `docs/AUDIT-ARCHITECTURE.md`；通知 `notifications/tools|resources|prompts/list_changed`、`notifications/resources/updated`，旧协议 `resources/subscribe` + `subscriptions/listen`（**按会话隔离**，仅向订阅该 URI 的会话发更新；`listen` 遇 broadcast `Lagged` 继续循环，仅 `Closed` 退出）；任务 `tasks{enabled,pollIntervalMs,ttlMs}`（`tasks/get|update|cancel`，客户端声明 tasks 时 `tools/call` 物化任务）；`logging.enabled`、`elicitation.enabled`；指标 `ServerMetrics`/`metrics_json()`（`metrics` feature）；`status_json()` 含核心字段 + `capabilities`/`security`/`scheme`/`tls`，`tasks`/`audit`/`metrics` 仅对应 feature 开启时出现。
- **任务并发独立配额**：`tasks.enabled` 且客户端声明 tasks 时，`tools/call` 物化任务前先取任务并发许可（上限 = `session.maxConcurrent`，独立于 HTTP 闸口）；无槽位返回 JSON-RPC `-32603` `max_concurrent_reached`；任务结束/取消/失败/超时后释放。
- **TLS 并发握手**：TCP accept 后由独立任务并发完成握手；单连接握手超时 10s，单 listener 最多 64 个在途握手（达上限暂缓 accept，由内核 backlog 排队）；慢握手不阻塞其它 TLS 连接；`tlsEnabled` 状态真实反映开关；空地址 `start_http` 在构建 TLS acceptor 前返回停止态、不加载证书。
- **`EgmClientPrompt`**：固定四段「头 + 端点 + 单独一行 `端口：<port>` + Authorization」，全局只有一行端口；`HEADER`=`请帮我配置这个 MCP 服务（Streamable HTTP）：`；`build(server)` 用 `status().addrs`（空则 `addr/port` 兜底；未启动抛 `EgmException`），纯函数 `build(addrs, port, path, token, scheme="http")`；单端点 `端点：<scheme>://<addr>:<port><path>`，多端点先 `端点：` 再逐行；只输出具体 IP，防御性过滤 `0.0.0.0`。
- **状态/并发/安全**：`EgmStatus(addr, port, addrs, path, running, tools, scheme, tls, raw, disabledTools=emptyList())`（0.11.0 移除 `capabilities`/`metrics`/`audit`/`security` 属性，企业扩展保留在 `raw` JSON；0.13.0 末尾新增 `disabledTools`）；运行中 `status()` 每次实时读 native 刷新缓存，`tools` 为启用工具名、`disabledTools` 为禁用工具名；`addrs` 为实际绑定具体 IPv4 `ip:port`。Rust `status_json()` 字段含核心 `status/running/name/version/transport/scheme/addr/port/addrs/path/tools（启用）/toolCount（启用数量）/disabledTools/registeredToolCount/concurrentRequests/maxConcurrent/uptimeMs/capabilities/pagination`，可选 `tasks`/`audit`/`security`（rbac/jwt/tls）/`metrics`；不回显 token；未运行/空地址 stopped 返回 `{status:"stopped",running:false,registered:[...]}`。`maxConcurrent` 许可随响应体/SSE 生命周期释放，超限 503 `max_concurrent_reached`。Host/Origin 白名单先于鉴权；Host 仅由实际绑定 IP 推导（仅含 `127.0.0.1` 才允许 `localhost`）；4 MiB 超限 413；任一地址绑定失败整组回滚（已绑监听释放），active 延后到全部 listener 创建成功。
- **工具契约**：Kotlin `@EgmTool(name,title,description,readOnly,destructive,idempotent,openWorld,outputSchema,meta)` + `@EgmToolParam(description,required)`；`outputSchema` / `meta` 非空时必须是 JSON 对象，否则扫描期抛 `EgmException`；工具名规则同动态工具（1–64、`[A-Za-z0-9_.-]`、首字符字母/数字）；`@EgmResource(uri,name,title,description,mimeType)`（装配期静态求值，无运行期回调，返回 String）；`@EgmPrompt(name,title,description)`（参数全 String，返回 String；无参静态求值为一条 user 消息；**带参方法 messages 为空属设计限制**）；禁 `suspend`/`vararg`；回调线程安全；Map→structuredContent+JSON text，String/标量/列表→text，Unit/null→空 content，异常→`isError=true`，未知工具→`tool_not_found: <name>`，禁用工具→`tool_disabled: <name>`；入参 Schema 由 String/Int/Long/Double/Float/Number/Boolean/List/Map 推导。Rust `ToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>`。动态工具 handler 同映射规则，由独立 GlobalRef 回调。
- **Kotlin 门面**：`EgmServer` 只读 `isRunning/bearerToken/port/addr/addrs/path/bindAddresses`；`start()/stop()/validate()/status()/listTools()/upsertTool(tool)/unregisterTool(name)/setToolEnabled(name,enabled)/notifyResourceUpdated(uri)/destroy()` + `AutoCloseable.close()`；`start()` 重校验同 `build()`，重复启动安全，创建/启动失败统一包装 `EgmException` 并清理句柄（清理失败不静默，错误合并上报）；运行中生效地址为空自动 `stopLocked()` 严格清理旧监听/句柄；空地址启动为预期停止（非空地址却 stopped 或 native status 含 `error` 抛 `EgmException`）；`stop()` 调 native stop+destroy 并清空本地句柄/状态缓存，清理失败仍清空本地状态后抛 `EgmException`；`notifyResourceUpdated(uri)` 未运行抛 `EgmException`，stop 后 registry 已清空、调用报错而非静默成功；`destroy()` 幂等且清理失败抛异常。`Builder` 核心字段：`name=egm-android`、`version=0.13.0`、`instructions`、`token`、`bindAddresses=["127.0.0.1"]`、`port=0`、`path=/mcp`、`maxConcurrent=16`、`pageSize=50`、`elicitationEnabled=true`、`loggingEnabled=true`、`allowedOrigins/whitelistPaths`、`advancedConfigJson: String?=null`，`addTool(vararg)`、`addTools(List)`、`listTools()`、`validate()`、`build()`。0.11.0 删除企业 Builder 字段、`EgmPrincipal`、`EgmOAuthProtectedResource`、`idleTimeoutMs`、`shutdownTimeoutMs`；`validate()`/`build()`/`start()` 均调 native `validateConfig`；混淆以 AAR 内 consumer 规则为准（保留 `EgmDynamicTool` / `EgmToolHandler.call`）。
- **Rust 门面**：`EgmServerBuilder::new`、`.bind_addr`、`.bearer_token`、`.instructions`、`.network`、`.bind_addresses`、`.from_config_json`、`.register_tool/resource/template/prompt/completion`、`.page_size`、`.logging_enabled`、`.elicitation_enabled`、`.access`、`.list_tools()`、`.build()`；企业 setter `.tasks`/`.rate_limit`/`.audit`/`.jwt`/`.tls`/`.principals`/`.oauth_protected_resource` 按对应 feature gate（默认 enterprise 可用）；`EgmServer::{handler,registry,list_tools,list_enabled_tools,status_json,metrics_json,audit_tail,token,from_config,from_config_json,serve_stdio,serve_http,start_http}`（`metrics_json`/`audit_tail` 按 feature）；`RunningServer::{addr,addrs,port,token,status_json,metrics_json,audit_tail,notify_resource_updated,registry,upsert_tool,unregister_tool,set_tool_enabled,shutdown,wait}`；`SharedRegistry::{register_tool,upsert_tool,unregister_tool,set_tool_enabled,tool_enabled,list_tools,list_enabled_tools,...}`，`ToolUpsertOutcome::{Inserted,Replaced}`；`NetworkConfig{addresses}` 默认 `["127.0.0.1"]`。
- **配置严格校验（0.11.0 单一真源，0.13.0 补全类型）**：根必须 JSON 对象；`bind.port` 0..=65535 整数；`bind.path` 非空且以 `/` 开头；`session.maxConcurrent` ≥1；`pagination.pageSize` 非负整数；布尔/字符串数组/数字/对象类型严格（0.13.0 补全 `transport`、`server{name,version,instructions}`、`bind{address,port,path}`、`network` 对象与 addresses 数组、`auth{token,tokenTtlMs,gracePeriodMs}`、`access`、`session`、`tasks`、`elicitation`、`pagination`、`logging`、`rateLimit`、`audit.persistPath`、`auth.jwt` 全字段、`auth.principals` 条目 `name/token/scopes`、`oauth.protectedResource{resource,authorizationServers,scopesSupported}`、`tls{certPath,keyPath,clientCaPath,clientAuth}`；如 `{"auth":{"token":123}}`、`{"network":[]}`、`{"server":{"name":123}}` 均拒绝）；`auth.jwt` 必须对象；`auth.principals` 必须数组、条目 scopes 全字符串；主体 name/token 非空且不重复、token 不与 `auth.token` 重复；HS256 secret ≥32 字节；OAuth `authorizationServers` 非空；`rateLimit` 启用 rps>0 且 burst 非负整数；`audit.capacity` ≥1；`tasks.pollIntervalMs/ttlMs` ≥1；禁用 feature 时启用对应企业配置报 `requires egm-core feature ...`。**死配置 `session.idleTimeoutMs`/`shutdownTimeoutMs` 已删除，JSON 出现即报错**。
- **限制（不得承诺）**：Tasks 默认关、无 `tasks/list`、存进程内存；`logging/setLevel` 受 `logging.enabled` 与级别过滤；HTTP 批量 JSON-RPC 数组 400；Origin 默认不校验；`suspend`/`vararg` 不支持；数据类/自定义对象无结构化 Schema；无 UI/前台服务/保活。

## CLI（`C`）

| 命令 | 作用 | 退出码 |
| --- | --- | --- |
| `C info [--json]` | 输出当前 SDK/skill 版本、AAR 坐标、dist 产物、文档路径与 0.13.0 能力摘要 | 0 成功 · 2 找不到仓库 |
| `C preflight [--json]` | 检查仓库文件、版本一致、dist 摘要、CI workflow 与新测试文件、JDK/Android 环境提示 | 0 通过 · 1 失败 · 2 仓库错误 |
| `C verify [--skip-android]` | 转调 `R/scripts/verify.sh`（全量验收，CI 同样跑 verify 门禁） | 脚本退出码（FAIL=0 为通过） |
| `C build-rust [--abi ABIs]` | 转调 `R/android/build-rust.sh` | 脚本退出码 |
| `C build-android` | 转调 `R/android/gradlew` 的 JVM 测试/AAR/maven 发布任务 | 脚本退出码 |
| `C package` | 转调 `R/scripts/package-release.sh` 生成 dist 五件 | 脚本退出码 |
| `C validate-addresses A... [--json] [--repo R]` | 调用 Rust `egm-validate` 校验并规范化 bindAddresses 列表（与 native 同源） | 0 通过 · 1 校验失败 |
| `C validate-config FILE\|- [--json] [--repo R]` | 调用 Rust `egm-validate`（`validate_config_summary` 同一入口）校验配置 JSON；输出规范化摘要 `{valid,network.addresses,bind,server}`；覆盖 0.13.0 全部严格规则与死配置拒绝 | 0 通过 · 1 校验失败 |

## 流程

1. **准入与定场景**：`C info --repo R --json` 取当前版本/坐标；按需读 `R/README.md`、`docs/SPEC.md`、`docs/ANDROID.md`、`docs/CORE-API.md`、`docs/NETWORK-ACCESS.md`、`docs/AUDIT-ARCHITECTURE.md`；MCP 接入/端口治理 → 转 `mcp-link`；设备未通 → `eglink`。出口：`R`、`A`、`V` 与范围明确。
2. **Android 接入**：`A` 加 `maven { url = uri("<R>/android/maven") }`，依赖 `com.elegantgeek.egm:egm:$V`（或本地 AAR）；核对 minSdk≥24、compileSdk 35、JDK 17、`abiFilters += "arm64-v8a"`、merged manifest 含 `INTERNET`。出口：工程可编译。
3. **宿主装配与地址契约**：宿主进程内装配启动；`Builder` 设核心字段 `name/version/instructions/token/bindAddresses/port/path/maxConcurrent/pageSize/elicitationEnabled/loggingEnabled/allowedOrigins/whitelistPaths`，企业模块用 `advancedConfigJson` 透传；地址按宿主契约（`EgmNetworks.list()` 全部 IPv4 可选、多选/全选/清空、清空=0 项不自动回填、保存才生效；保存为空自动 `stop()` 释放监听且 `running=false`、不弹窗不阻止保存；空列表 `start()` 保持停止不监听不报错）；UI 指导（网络地址选择/工具栏/MCP 工具列表均折叠在二级页面）；`start/stop/destroy` 阻塞，禁主线程；退出 `destroy()/close()`；提示词用 `EgmClientPrompt.build(server)`。出口：可起停、拿到状态与提示词。
4. **写业务工具/资源/提示**：写 `@EgmTool`/`@EgmToolParam`/`@EgmResource`/`@EgmPrompt`；禁 `suspend`/`vararg`；工具名唯一（`[A-Za-z0-9_.-]`，1–64，首字符字母/数字）；回调线程安全；静态工具/描述改须重启生效，运行期增删启停用 `EgmDynamicTool` + `server.upsertTool/unregisterTool/setToolEnabled`（不持久化，stop 后需重注册）。宿主需要列表时用 `server.listTools()` / `builder.listTools()`（或 Rust `list_tools()`/`list_enabled_tools()`）读 `EgmToolInfo`/`ToolInfo`（含 `enabled`），不要反射私有类型；运行中 `listTools()` 读 native（含禁用项），未运行扫描 Builder。出口：`tools/list` 可见启用工具且可调用、`listTools()` 返回完整列表（按名排序、含 enabled）。
5. **Rust 侧**：`EgmServerBuilder` 装配（`bind_addresses`/`network`/`from_config_json`）；登记工具/资源/模板/提示/补全；带上下文工具用 `ToolRegistration::with_context(...)`；`list_tools()` 可取工具列表（含 disabled），`list_enabled_tools()` 取启用集合；`build()` → `serve_stdio`/`serve_http`/`start_http` → `RunningServer`；运行期通知资源更新用 `notify_resource_updated(uri)`；运行期动态工具用 `running.registry().upsert_tool/unregister_tool/set_tool_enabled` 或 `RunningServer` 便捷方法，动态工具不持久化。出口：编译并跑通。
6. **配置与安全**：token 只从运行配置/`bearerToken` 取，不写死/不写日志，展示用 `EgmToken.mask(...)`；多选具体 IPv4；配置 path/Origin 白名单、并发上限、分页；企业能力按需经 `advancedConfigJson` / Rust setter / feature；RBAC 主体显式 `["*"]` 才全权，空 scopes 默认拒绝；JSON 只写 `network.addresses`；Host 403 时核对 Host 与绑定 IP。出口：配置项逐项确认。
7. **构建与验收（改 EGM 仓库/出 SDK 产物时）**：`C build-rust` → `C build-android` → `C package` → `C verify`；或 `C verify --skip-android`；验收要求 FAIL=0。固定环境变量：`JAVA_HOME=<JDK 17>`、`ANDROID_HOME=<Android SDK>`、`ANDROID_NDK_HOME=<SDK>/ndk/27.2.12479018`（按本机路径设置）；固定命令 `bash android/build-rust.sh`、`./gradlew :egm:testDebugUnitTest`、`bash scripts/package-release.sh`、`bash scripts/verify.sh`。出口：产物落盘且校验通过。
8. **排障**：按坑表；未命中查 `R/docs/` 与源码；结论区分已确认/推测/未查完。出口：根因 + 修法 + 复验。
9. **交付**：报改动文件、`V`、产物、已跑 `C` 命令与结果、未实测项。出口：用户可照单复现。

## 坑（现象 → 根因 → 修法）

| 现象 | 根因 | 修法 |
| --- | --- | --- |
| 宿主拿不到工具描述（只有名字） | `status().tools` 仅工具名 | 用 `EgmServer.listTools()` / `Builder.listTools()`（`EgmToolInfo`）或 Rust `list_tools()`（`ToolInfo`）；MCP 客户端用协议 `tools/list` |
| `bindAddresses` 清空后服务没停 / 仍监听 | 宿主保存空列表后未自动停止 EGM | 保存为空必须 `stop()`/`destroy()` 释放监听与运行态（`isRunning=false`），不弹窗、不阻止保存；空列表 `start()` 本身也不监听并保持停止 |
| 清空后仍有 `127.0.0.1` | 宿主清空时回填默认值 | 清空=0 项（`mutableListOf()`）；默认仅初始配置；`validateBindAddresses([])` 返回 `[]` |
| `0.0.0.0` / 非 IPv4 / 链路本地被拒 | 校验只接受具体 IPv4 字面量 | 用具体 IPv4；`C validate-addresses ...` 预检 |
| 只列 `192.168.1.5` 但 `127.0.0.1` 连不上 | 只绑列出的地址 | 需要本机访问就同时列 `127.0.0.1` |
| Host 403 | Host 白名单只由实际绑定 IP 推导 | 客户端 Host 用绑定 IP；本机要 `localhost` 就同时绑 `127.0.0.1` |
| 主体被拒/scope 不足 | 空/省略 `scopes` 默认拒绝；scope 不匹配 | 需要全权才显式配 `["*"]`；否则按 scope 映射表授予具体 scope |
| 非空请求体返回 400/403 `10002` | body 非 JSON 对象 / 缺 `method`（含 batch 数组） | 客户端发合法 JSON 对象且带 `method`；旧批量数组不被接受 |
| Android 报 `network.addresses must be an array of IP strings` | Android `org.json` 把 List 当 `toString()` 字符串 | 用显式 `JSONArray` 写入；宿主自拼 JSON 也用 `JSONArray` |
| 绑定失败/端口占用报错带 `ip:port` | 任一地址失败即整组回滚 | 换端口或释放占用后重启 |
| 枚举不到网卡/地址重复 | 环境差异 | `EgmNetworks.list()` 含 `127.0.0.1` 且去重；异常也回退含 `127.0.0.1` |
| `EgmClientPrompt.build(server)` 报未启动 | 服务器未运行/状态空 | 在 `start()` 成功后调用；固定四段、只输出具体 IP、过滤 `0.0.0.0` |
| `notifyResourceUpdated` 抛异常 | 服务未运行，或 stop 后 registry 已清空 | 在运行态调用；stop 后需重新 start |
| 点 Start/Stop 卡死或 ANR | 主线程调阻塞 API | 后台线程/IO 协程调用，结果回主线程刷 UI |
| `start failed: … Operation not permitted` | 缺 `INTERNET` 权限 | 核对 merged manifest（AAR 已合并） |
| 其他机型 `UnsatisfiedLinkError` | 仅内置 `arm64-v8a` | `C build-rust --abi "arm64-v8a x86_64"` 交叉编译并同步宿主 `abiFilters` |
| 注册报错/调用类型错 | 重名；`suspend`/`vararg`；类型不支持/不匹配 | 唯一工具名；普通阻塞方法；用支持类型；查异常中的工具/参数/期望/实际类型 |
| `outputSchema` / `meta` 解析失败抛 `EgmException` | 非空时必须是 JSON 对象字符串 | 留空不声明；否则写合法 JSON 对象 |
| 注册的工具顺序不符合预期 | 列表按工具名升序稳定排序（与 Rust 一致） | 不依赖声明顺序；排序由内核保证 |
| 混淆后工具回调失败/找不到 `EgmClientPrompt` | R8 裁掉入口/公共 API | 保留 AAR `proguard.txt` keep 规则 |
| 静态工具/资源描述改动不生效 | 静态注册无运行期热更新 | 重启服务（stop/destroy → 重新 build/start）；运行期工具改动用 `EgmDynamicTool` + `upsertTool/unregisterTool/setToolEnabled`（不持久化，stop 后需重新 `upsertTool`） |
| `upsertTool`/`unregisterTool`/`setToolEnabled` 抛未运行异常 | 空地址 stopped 或 stop/destroy 后无运行句柄 | 先有非空地址并 `start()` 成功；动态工具不持久化，重启后由宿主按需重新注册 |
| `tools/call` 返回 `isError=true` 文本 `tool_disabled: <name>` | 工具已注册但被禁用（`setToolEnabled(name,false)`） | 用 `EgmServer.setToolEnabled(name,true)` 恢复；`listTools()` 仍可见且 `enabled=false`，`status().disabledTools` 列出禁用工具 |
| `upsertTool` 报工具名校验错误 | 名称不符合 `[A-Za-z0-9_.-]`（1–64，首字符字母/数字） | 用 `com.example.echo` / `a-b.c` 等合法名；语义校验由 native 单点执行，勿在 Kotlin 复制规则 |
| `listTools()` 结果缺少工具 | 运行中 `tools/list` 与 `listTools()` 口径不同：协议过滤禁用工具，进程内 `listTools()` 含禁用项 | 检查 `EgmToolInfo.enabled` / `EgmStatus.disabledTools`；需要协议可见集合用 `tools/list` 或 Rust `list_enabled_tools()` |
| 动态工具 stop 后消失 | 动态工具仅内存保存、不持久化 | 重新 `start()` 后由宿主重新 `upsertTool`；静态 `@EgmTool` 不受影响 |
| 运行中保存空地址后旧端口仍占用 / `start()` 抛异常 | 旧实例未停服或清理失败被吞 | 0.13.0 起 `EgmServer.start()` 检测生效配置为空自动停服并严格清理旧监听/句柄；清理失败抛 `EgmException`，宿主展示错误并可重试 |
| `build()` 后改字段再 `start()` 抛 `EgmException` | `start()` 与 `build()` 同口径重校验 | 修正字段后重新 `build()` 或直接 `start()` |
| 慢工具期间并发不生效/`concurrentRequests` 不准 | 许可被提前释放 | 许可随响应体/SSE 释放，超限 503 `max_concurrent_reached` |
| 任务物化返回 `-32603 max_concurrent_reached` | 任务并发槽位已满（上限 `maxConcurrent`） | 降并发或等待任务结束/取消释放槽位 |
| TLS 慢握手期间其它连接被阻塞 | 0.11.0 起握手独立任务并发、10s 超时、64 在途上限 | 若仍阻塞，核对运行版本是否 0.11.0+ |
| 传 `idleTimeoutMs`/`shutdownTimeoutMs` 报配置非法 | 0.11.0 已删除死配置，JSON 出现即报错 | 删除这两个键；空闲/关闭超时不再由配置承诺 |
| 报 `requires egm-core feature ...` | 配置启用了未编译的可选企业 feature | 用默认 `enterprise` 构建，或在 Cargo 显式启用对应 feature |

## 红线

- 只做 EGM 服务端 SDK 对接/开发/构建/验收；MCP 接入/连接、客户端/探针、端口校验与端口档案交 `mcp-link` skill；设备连通交 `eglink`；不承诺限制清单外能力，不编造未实测；未测标「待实测」。
- 纯 SDK、无任何 UI/Compose：不往 SDK 加页面/控件/示例工程；业务工具由宿主注册，不写进 SDK；不绑定部署场景，不内置进程判定/单例辅助类型。
- 宿主接入契约必须遵守：`EgmNetworks.list()` 全部 IPv4 可选、单一多选列表支持全选/清空、`127.0.0.1` 普通项、默认仅初始配置、清空=0 项不自动回填、保存才生效；保存空列表必须自动停止 EGM（`running=false`）且不弹窗不阻止保存；空列表 `start()` 不监听、保持停止、不报错；网络地址选择/工具栏/MCP 工具列表折叠在二级页面。
- `start/stop/destroy` 禁止在 Android 主线程调用。
- 真机：未获用户同意不碰手机；禁止反复 `am start` 拉起 App、禁止 uiautomator 乱摸界面；ADB 只做必要动作（装包、端口转发、清理）。
- 不写死机器路径/token/设备地址；版本与 API 事实以 `R` 源码和文档为准；固定事实优先用 `C info/preflight` 取。
- 0.13.0 不声称已真机实测；测试只写 `C verify` 要求 FAIL=0，不写死用例数字/产物哈希。
