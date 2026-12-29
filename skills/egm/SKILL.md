---
name: egm
description: "V4.0.0 · EGM：只对接 EGM 服务端 SDK（0.10.0，纯 IPv4、无 UI）——Gradle/AAR 集成、@EgmTool/@EgmResource/@EgmPrompt 业务登记、Rust EgmServerBuilder 与 ToolContext、bindAddresses 多选具体 IPv4、validateBindAddresses 保存前校验、宿主接入契约、EgmServer.listTools/EgmToolInfo 与 Rust list_tools/ToolInfo 工具列表、强制 Bearer、RBAC 主体、JWT、OAuth 元数据、TLS/mTLS、限流、审计、指标、EgmClientPrompt、EgmStatus、工具契约、Host/Origin、verify 验收与 JNI 排障。触发词：EGM、Elegant Geek MCP Server SDK、egm-core、egm-jni、@EgmTool、@EgmToolParam、@EgmResource、@EgmPrompt、EgmServer、bindAddresses、EgmNetworks、EgmClientPrompt、EgmToken、EgmStatus、EgmToolInfo、listTools、list_tools、egmctl、Android 接入 EGM 服务端、EGM AAR 排障、EGM SDK、EGM 构建、EGM verify。仅当任务涉及对接/开发/构建/排查 EGM 服务端 SDK 时使用；不用于 MCP 接入/连接、MCP 客户端/探针配置、端口校验与端口档案（走 mcp-link skill）；不用于通用 MCP 协议/概念问答（查 MCP 规范文档）；不用于设备连通/ADB（走 eglink）。"
metadata:
  version: "4.0.0"
  category: "workflow"
  tags: "egm, sdk, android, rust, server"
  owner: "ElegantGeek"
---

# EGM — Elegant Geek MCP Server SDK v0.10.0（skill V4.0.0）

职责边界：**只对接 EGM 服务端 SDK**——通用 MCP Server SDK（tools/resources/resource templates/prompts/completions、列表游标分页、上下文工具、通知与订阅、任务扩展、Streamable HTTP + stdio、具体 IPv4 地址列表绑定、强制 Bearer、Host/Origin、4 MiB、并发闸口、RBAC、JWT、OAuth 元数据、TLS/mTLS、限流、审计、指标、状态查询、工具列表、EgmClientPrompt）；**无任何 UI / Compose / 示例工程**；业务工具、业务封装、保活与界面由宿主实现。**MCP 接入/连接、客户端/探针、端口校验与端口档案 → `mcp-link` skill**；设备连通/ADB → `eglink`。

## 键

- `R` = EGM 仓库根；未指定先问，不猜。
- `A` = 目标宿主工程根；未给且只贴代码 → 占位 / 相对路径，落盘改文件先问。
- `V` = SDK 版本，基线 `0.10.0`；`R` 版本更高或事实冲突 → 查 `R` 源码/文档并先更新本 skill。
- `C` = `egmctl` CLI：PATH 中有 `egmctl` 直接用；否则 `python3 <本 skill 目录>/egmctl.py`。仓库命令加 `--repo R` 或先 `cd R`。

## 固定事实（0.10.0）

- **包/基线**：`com.elegantgeek.egm:egm:0.10.0`（`R/android/maven` 或 `libs/egm-0.10.0.aar`）；minSdk 24 / compileSdk 35 / JDK 17；ABI `arm64-v8a`；AAR 已合并 `INTERNET`；POM 依赖 `kotlin-stdlib`、`kotlin-reflect 2.4.20`（api）；混淆以 AAR `proguard.txt` 为准；发布集 `R/dist/` 五件（`EGM-0.10.0.aar` / `-maven.zip` / `-src.tar.gz` / `EGM-CHANGELOG-v0.10.0.md` / `EGM-SHA256SUMS-v0.10.0.txt`）；无安装包、示例或 UI。`C info --json` 取当前版本/坐标/产物/文档。
- **传输/鉴权**：Streamable HTTP（默认 `/mcp`，`port=0` 系统分配并回读）+ stdio；强制 Bearer（禁止匿名）；token 留空自动生成 `egm_`+Base64Url(32B)，随机源失败 fail-closed；`EgmToken.generate()/mask()`；status/日志不回显 token；Bearer scheme 大小写不敏感。
- **安全扩展**：RBAC 静态主体 `auth.principals=[{name,token,scopes}]`（`*` 全权、`tools:*` 前缀通配；无权限 403 `scope_required:<scope>`）；JWT `auth.jwt`（HS256/RS256/ES256，ring 实现）；OAuth 受保护资源元数据 `oauth.protectedResource`（`GET /.well-known/oauth-protected-resource`，401 `WWW-Authenticate: Bearer resource_metadata="..."`）；TLS/mTLS `tls{enabled,certPath,keyPath,clientCaPath,clientAuth}`；限流 `rateLimit{enabled,requestsPerSecond,burst,perToken}`（429 + `Retry-After` + `10004 RATE_LIMITED`）；审计 `audit{enabled,capacity,persistPath}`（主体仅指纹 `sha256:12hex`，`auditTail()`）。错误码：10001 未认证 / 10002 拒绝 / 10003 并发满 / 10004 限流 / 10005 body 过大。
- **网络唯一模型**：`EgmServer.Builder.bindAddresses: MutableList<String>` 多选具体 IPv4，默认 `["127.0.0.1"]`（仅初始配置）；`EgmServer.bindAddresses` 只读返回原始输入；`build()`/`start()`/序列化时去重保序；未列出地址不开端口。拒绝 `0.0.0.0`、IPv6、方括号、主机名、非法 IPv4、链路本地/组播/广播；空列表抛 `EgmException`。JSON 唯一网络键 `network.addresses`（Android 用显式 `JSONArray` 写入）；旧/非法键报错。
- **`EgmNetworks`**：`list(): List<EgmNetworkInterface>` 枚举 up 接口具体 IPv4（含 `127.0.0.1`、按地址去重、异常回退含 `127.0.0.1`）；`validateIpLiteral(raw)`；`validateBindAddresses(raw: List<String>): List<String>` 逐项校验、去重保序、空列表抛 `EgmException`（Builder 同文案）；`Builder.validate()` / `buildConfigJson()` 统一复用。
- **宿主接入契约（SDK 不提供 UI）**：单一多选 IPv4 列表；`127.0.0.1` 是普通一项；清空=0 项，不自动回填；默认值仅初始配置；宿主必须有保存按钮（未保存不生效）；空选保存前调 `validateBindAddresses`，捕获 `EgmException` 弹窗报错并阻止保存/重启。
- **工具列表**：MCP 协议 `tools/list` 由内核提供（带分页与元数据扩展）；进程内 API——Kotlin `EgmServer.listTools()` / `EgmServer.Builder.listTools()` → `List<EgmToolInfo>`；Rust `EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` / `SharedRegistry::list_tools()` → `Vec<ToolInfo>`（name/title/description/input_schema/output_schema/annotations/meta/has_context，不含回调，按工具名排序；Kotlin 按声明顺序）。`EgmStatus.tools` 仅工具名列表。
- **0.10.0 协议能力**：分页 `pagination.pageSize`（默认 50，0=不分页；`tools/list`/`resources/list`/`resources/templates/list`/`prompts/list` 返回 `nextCursor`，游标 `base64url("p:<offset>")`，非法游标 -32602）；上下文工具 `ToolContext` + `ContextToolHandler` + `ToolRegistration::with_context(...)`（进度/取消/日志/elicitation/sampling/roots；≥2026-07-28 走 MRTR `input_required` 与 `input_responses`/`request_state`）；通知 `notifications/tools|resources|prompts/list_changed`、`notifications/resources/updated`，旧协议 `resources/subscribe` + `subscriptions/listen`；任务 `tasks{enabled,pollIntervalMs,ttlMs}`（`tasks/get|update|cancel`，客户端声明 tasks 时 `tools/call` 物化任务）；`logging.enabled`、`elicitation.enabled`；指标 `ServerMetrics`/`metrics_json()`，`status_json()` 增 `capabilities`/`security`/`audit`/`metrics`/`scheme`/`tls`。
- **`EgmClientPrompt`**：固定四段「头 + 端点 + 单独一行 `端口：<port>` + Authorization」，全局只有一行端口；`HEADER`=`请帮我配置这个 MCP 服务（Streamable HTTP）：`；`build(server)` 用 `status().addrs`（空则 `addr/port` 兜底；未启动抛 `EgmException`），纯函数 `build(addrs, port, path, token, scheme="http")`；单端点 `端点：<scheme>://<addr>:<port><path>`，多端点先 `端点：` 再逐行；只输出具体 IP，防御性过滤 `0.0.0.0`。
- **状态/并发/安全**：`EgmStatus(addr, port, addrs, path, running, tools, scheme, tls, capabilities, metrics, audit, security, raw)`；`addrs` 为实际绑定具体 IPv4 `ip:port`。Rust `status_json()` 字段含 `status/running/name/version/transport/scheme/addr/port/addrs/path/tools/toolCount/concurrentRequests/maxConcurrent/uptimeMs/capabilities/pagination/tasks/audit/security/metrics`；不回显 token。`maxConcurrent` 许可随响应体/SSE 生命周期释放，超限 503 `max_concurrent_reached`。Host/Origin 白名单先于鉴权；Host 仅由实际绑定 IP 推导（仅含 `127.0.0.1` 才允许 `localhost`）；4 MiB 超限 413；绑定失败整组回滚。
- **工具契约**：Kotlin `@EgmTool(name,title,description,readOnly,destructive,idempotent,openWorld,outputSchema,meta)` + `@EgmToolParam(description,required)`；`@EgmResource(uri,name,title,description,mimeType)`（装配期静态求值，无运行期回调，返回 String）；`@EgmPrompt(name,title,description)`（参数全 String，返回 String；无参静态求值为一条 user 消息）；禁 `suspend`/`vararg`；回调线程安全；Map→structuredContent+JSON text，String/标量/列表→text，Unit/null→空 content，异常→`isError=true`，未知工具→`tool_not_found: <name>`；入参 Schema 由 String/Int/Long/Double/Float/Number/Boolean/List/Map 推导。Rust `ToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>`。
- **Kotlin 门面**：`EgmServer` 只读 `isRunning/bearerToken/port/addr/addrs/path/bindAddresses`；`start()/stop()/status()/listTools()/auditTail(limit=50)/destroy()` + `AutoCloseable.close()`；`start()` 重校验同 `build()`，重复启动安全，失败立即 destroy 并清空运行态。`Builder`：`name=egm-android`、`version=0.10.0`、`instructions`、`token`、`bindAddresses`、`port=0`、`path=/mcp`、`taskEnabled=false`、`maxConcurrent=16`、`shutdownTimeoutMs=10000`、`pageSize=50`、`elicitationEnabled=true`、`loggingEnabled=true`、`idleTimeoutMs`、`allowedOrigins/whitelistPaths`、限流/审计/任务/TLS/JWT/主体/OAuth 字段、`addTool(vararg)`、`addTools(List)`、`listTools()`、`build()`。
- **Rust 门面**：`EgmServerBuilder::new`、`.bind_addr`、`.bearer_token`、`.instructions`、`.network`、`.bind_addresses`、`.from_config_json`、`.register_tool/resource/template/prompt/completion`、`.page_size`、`.tasks`、`.rate_limit`、`.audit`、`.jwt`、`.tls`、`.list_tools()`、`.build()`；`EgmServer::{handler,registry,list_tools,status_json,metrics_json,audit_tail,token,from_config,from_config_json,serve_stdio,serve_http,start_http}`；`RunningServer::{addr,addrs,port,token,status_json,metrics_json,audit_tail,shutdown,wait}`；`NetworkConfig{addresses}` 默认 `["127.0.0.1"]`。
- **限制（不得承诺）**：Tasks 默认关、无 `tasks/list`、存进程内存；`logging/setLevel` 受 `logging.enabled` 与级别过滤；HTTP 批量 JSON-RPC 数组 400；Origin 默认不校验；`suspend`/`vararg` 不支持；数据类/自定义对象无结构化 Schema；无 UI/前台服务/保活。

## CLI（`C`）

| 命令 | 作用 | 退出码 |
| --- | --- | --- |
| `C info [--json]` | 输出当前 SDK/skill 版本、AAR 坐标、dist 产物、文档路径与 0.10.0 能力摘要 | 0 成功 · 2 找不到仓库 |
| `C preflight [--json]` | 检查仓库文件、版本一致、dist 摘要、CI workflow 与新测试文件、JDK/Android 环境提示 | 0 通过 · 1 失败 · 2 仓库错误 |
| `C verify [--skip-android]` | 转调 `R/scripts/verify.sh`（全量验收） | 脚本退出码（FAIL=0 为通过） |
| `C build-rust [--abi ABIs]` | 转调 `R/android/build-rust.sh` | 脚本退出码 |
| `C build-android` | 转调 `R/android/gradlew` 的 JVM 测试/AAR/maven 发布任务 | 脚本退出码 |
| `C package` | 转调 `R/scripts/package-release.sh` 生成 dist 五件 | 脚本退出码 |
| `C validate-addresses A... [--json]` | 校验并规范化 bindAddresses 列表 | 0 通过 · 1 校验失败 |
| `C validate-config FILE\|- [--json]` | 校验配置 JSON：`network.addresses` / `bind.address` 及 0.10.0 扩展键（pagination/logging/tasks/rateLimit/audit/auth.principals/auth.jwt/oauth.protectedResource/tls）与取值约束 | 0 通过 · 1 校验失败 |

## 流程

1. **准入与定场景**：`C info --repo R --json` 取当前版本/坐标；按需读 `R/README.md`、`docs/SPEC.md`、`docs/ANDROID.md`、`docs/CORE-API.md`、`docs/NETWORK-ACCESS.md`；MCP 接入/端口治理 → 转 `mcp-link`；设备未通 → `eglink`。出口：`R`、`A`、`V` 与范围明确。
2. **Android 接入**：`A` 加 `maven { url = uri("<R>/android/maven") }`，依赖 `com.elegantgeek.egm:egm:$V`（或本地 AAR）；核对 minSdk≥24、compileSdk 35、JDK 17、`abiFilters += "arm64-v8a"`、merged manifest 含 `INTERNET`。出口：工程可编译。
3. **宿主装配与地址契约**：宿主进程内装配启动；`Builder` 设 `name/version/instructions/token/bindAddresses/port/path/taskEnabled/maxConcurrent/shutdownTimeoutMs` 及 0.10.0 扩展字段；地址按宿主契约（单一多选、清空全清、保存才生效、空选保存弹窗报错）；`start/stop/destroy` 阻塞，禁主线程；退出 `destroy()/close()`；提示词用 `EgmClientPrompt.build(server)`。出口：可起停、拿到状态与提示词。
4. **写业务工具/资源/提示**：写 `@EgmTool`/`@EgmToolParam`/`@EgmResource`/`@EgmPrompt`；禁 `suspend`/`vararg`；工具名唯一；回调线程安全；改工具/描述须重启生效。宿主需要列表时用 `server.listTools()` / `builder.listTools()`（或 Rust `list_tools()`）读 `EgmToolInfo`/`ToolInfo`，不要反射私有类型。出口：`tools/list` 可见且可调用、`listTools()` 返回完整列表。
5. **Rust 侧**：`EgmServerBuilder` 装配（`bind_addresses`/`network`/`from_config_json`）；登记工具/资源/模板/提示/补全；带上下文工具用 `ToolRegistration::with_context(...)`；`list_tools()` 可取工具列表；`build()` → `serve_stdio`/`serve_http`/`start_http` → `RunningServer`。出口：编译并跑通。
6. **配置与安全**：token 只从运行配置/`bearerToken` 取，不写死/不写日志，展示用 `EgmToken.mask(...)`；多选具体 IPv4；配置 path/Origin 白名单、并发上限、RBAC/JWT/TLS/限流/审计/任务/分页；JSON 只写 `network.addresses`；Host 403 时核对 Host 与绑定 IP。出口：配置项逐项确认。
7. **构建与验收（改 EGM 仓库/出 SDK 产物时）**：`C build-rust` → `C build-android` → `C package` → `C verify`；或 `C verify --skip-android`；验收要求 FAIL=0。固定环境变量：`JAVA_HOME=/home/user/jdk-17.0.13+11`、`ANDROID_HOME=/home/user/android-sdk`、`ANDROID_NDK_HOME=/home/user/android-sdk/ndk/27.2.12479018`；固定命令 `bash android/build-rust.sh`、`./gradlew :egm:testDebugUnitTest`、`bash scripts/package-release.sh`、`bash scripts/verify.sh`。出口：产物落盘且校验通过。
8. **排障**：按坑表；未命中查 `R/docs/` 与源码；结论区分已确认/推测/未查完。出口：根因 + 修法 + 复验。
9. **交付**：报改动文件、`V`、产物、已跑 `C` 命令与结果、未实测项。出口：用户可照单复现。

## 坑（现象 → 根因 → 修法）

| 现象 | 根因 | 修法 |
| --- | --- | --- |
| 宿主拿不到工具描述（只有名字） | `status().tools` 仅工具名 | 用 `EgmServer.listTools()` / `Builder.listTools()`（`EgmToolInfo`）或 Rust `list_tools()`（`ToolInfo`）；MCP 客户端用协议 `tools/list` |
| 报 `bindAddresses` 空 / 保存后未生效 | 空列表非法；宿主未按保存按钮提交 | 保存前调 `EgmNetworks.validateBindAddresses(list)`，空列表弹窗报错并阻止保存/重启；未点保存不写配置 |
| 清空后仍有 `127.0.0.1` | 宿主清空时回填默认值 | 清空=0 项（`mutableListOf()`）；默认仅初始配置；空列表保存弹窗报错 |
| `0.0.0.0` / 非 IPv4 / 链路本地被拒 | 校验只接受具体 IPv4 字面量 | 用具体 IPv4；`C validate-addresses ...` 预检 |
| 只列 `192.168.1.5` 但 `127.0.0.1` 连不上 | 只绑列出的地址 | 需要本机访问就同时列 `127.0.0.1` |
| Host 403 | Host 白名单只由实际绑定 IP 推导 | 客户端 Host 用绑定 IP；本机要 `localhost` 就同时绑 `127.0.0.1` |
| Android 报 `network.addresses must be an array of IP strings` | Android `org.json` 把 List 当 `toString()` 字符串 | 用 0.10.0 SDK（显式 `JSONArray`）；宿主自拼 JSON 也用 `JSONArray` |
| 绑定失败/端口占用报错带 `ip:port` | 任一地址失败即整组回滚 | 换端口或释放占用后重启 |
| 枚举不到网卡/地址重复 | 环境差异 | `EgmNetworks.list()` 含 `127.0.0.1` 且去重；异常也回退含 `127.0.0.1` |
| `EgmClientPrompt.build(server)` 报未启动 | 服务器未运行/状态空 | 在 `start()` 成功后调用；固定四段、只输出具体 IP、过滤 `0.0.0.0` |
| 点 Start/Stop 卡死或 ANR | 主线程调阻塞 API | 后台线程/IO 协程调用，结果回主线程刷 UI |
| `start failed: … Operation not permitted` | 缺 `INTERNET` 权限 | 核对 merged manifest（AAR 已合并） |
| 其他机型 `UnsatisfiedLinkError` | 仅内置 `arm64-v8a` | `C build-rust --abi "arm64-v8a x86_64"` 交叉编译并同步宿主 `abiFilters` |
| 注册报错/调用类型错 | 重名；`suspend`/`vararg`；类型不支持/不匹配 | 唯一工具名；普通阻塞方法；用支持类型；查异常中的工具/参数/期望/实际类型 |
| `meta` 解析失败抛 `EgmException` | `@EgmTool.meta` 必须是 JSON 对象字符串 | 留空不声明；否则写合法 JSON 对象 |
| 混淆后工具回调失败/找不到 `EgmClientPrompt` | R8 裁掉入口/公共 API | 保留 AAR `proguard.txt` keep 规则 |
| 工具/资源描述改动不生效 | 无运行期热更新 | 重启服务（stop/destroy → 重新 build/start）；登记/更新事件的通知由服务端主动广播，客户端需声明对应能力 |
| `build()` 后改字段再 `start()` 抛 `EgmException` | `start()` 与 `build()` 同口径重校验 | 修正字段后重新 `build()` 或直接 `start()` |
| 慢工具期间并发不生效/`concurrentRequests` 不准 | 许可被提前释放 | 许可随响应体/SSE 释放，超限 503 `max_concurrent_reached` |

## 红线

- 只做 EGM 服务端 SDK 对接/开发/构建/验收；MCP 接入/连接、客户端/探针、端口校验与端口档案交 `mcp-link` skill；设备连通交 `eglink`；不承诺限制清单外能力，不编造未实测；未测标「待实测」。
- 纯 SDK、无任何 UI/Compose：不往 SDK 加页面/控件/示例工程；业务工具由宿主注册，不写进 SDK；不绑定部署场景，不内置进程判定/单例辅助类型。
- 宿主接入契约必须遵守：单一多选 IPv4 列表、`127.0.0.1` 普通项、默认仅初始配置、清空全清不自动回填、保存按钮才生效、空选保存用 `validateBindAddresses` 弹窗报错并阻止保存/重启。
- `start/stop/destroy` 禁止在 Android 主线程调用。
- 真机：未获用户同意不碰手机；禁止反复 `am start` 拉起 App、禁止 uiautomator 乱摸界面；ADB 只做必要动作（装包、端口转发、清理）。
- 不写死机器路径/token/设备地址；版本与 API 事实以 `R` 源码和文档为准；固定事实优先用 `C info/preflight` 取。
- 0.10.0 不声称已真机实测；测试只写 `C verify` 要求 FAIL=0，不写死用例数字/产物哈希。
