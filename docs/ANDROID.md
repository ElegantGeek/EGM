# Android 层（Kotlin AAR）说明

> 包 `com.elegantgeek.egm`，AAR 坐标 `com.elegantgeek.egm:egm:0.10.1`。SDK 为纯 SDK：
> **无任何 UI / Compose 组件**，启停与地址选择界面由宿主自行实现。

## 1. 基线要求

- minSdk 24；compileSdk 35；JDK 17 编译；ABI 仅 `arm64-v8a`。
- AAR 清单已合并 `<uses-permission android:name="android.permission.INTERNET" />`；宿主无需重复声明。
- POM 依赖 `kotlin-stdlib` 与 `kotlin-reflect`（`api` scope，随 AAR 传递引入）。

## 2. 引用方式

```kotlin
dependencies {
    implementation("com.elegantgeek.egm:egm:0.10.1")
}

// 或直接引用本地 AAR
dependencies {
    implementation(files("libs/egm-0.10.1.aar"))
}
```

## 3. 最小接入

```kotlin
class MyTools {
    @EgmTool(
        name = "note_add",
        description = "写一条备忘",
        readOnly = false,
        outputSchema = """{"type":"object"}""",
        meta = """{"egm/taskSupport":"optional"}""",
    )
    fun addNote(
        @EgmToolParam(description = "备忘文本") text: String,
    ): Map<String, Any?> = mapOf("saved" to text)

    @EgmResource(uri = "note://latest", description = "最近一条备忘")
    fun latestNote(): String = "..."

    @EgmPrompt(name = "note_draft", description = "起草备忘")
    fun draft(topic: String): String = "..."
}

val builder = EgmServer.Builder().apply {
    name = "my-app-mcp"
    version = "1.0.0"
    bindAddresses = mutableListOf("127.0.0.1")
    token = "egm_local_token" // 留空则启动自动生成 egm_…
    addTool(MyTools())
}
val tools = builder.listTools() // 完整工具列表：EgmToolInfo
val server = builder.build()

server.start() // 阻塞至监听就绪，必须在后台线程调用
val prompt = EgmClientPrompt.build(server)
val toolsAfterBuild = server.listTools() // 同样可在未启动时读取
// 退出前：server.destroy()
```

## 4. 公共 API

### `EgmServer`

只读属性：`isRunning` / `bearerToken` / `port` / `addr` / `addrs` / `path` / `bindAddresses`。
方法：`start()` / `stop()` / `status()` / `listTools()` / `auditTail(limit)` / `notifyResourceUpdated(uri)` / `destroy()`，
并实现 `AutoCloseable`（`close()` 等价 `stop()`）。

- `start()`：启动前重新执行完整参数校验；扫描工具 / 资源 / 提示、创建 native 实例、登记并启动监听；重复调用不重复启动；创建或启动失败统一包装 `EgmException` 并清理句柄。
- `stop()`：停止服务；销毁 native 句柄并清零 handle，stop 后可重新 `start()`，不泄漏旧句柄。
- `destroy()`：释放端口 / native 句柄；线程安全、幂等。
- `status()`：最近一次状态快照；未启动为 null。
- `listTools(): List<EgmToolInfo>`：返回已登记工具的完整列表（按工具名升序稳定排序）；只扫描 Builder 的工具持有类，不启动服务、不发起网络请求，未启动也可调用。
- `auditTail(limit: Int = 50): List<Map<String, Any?>>`：最近 `limit` 条审计记录（旧→新）；未启动或读取失败返回空列表；字段以 native 返回的审计条目 JSON 为准。
- `notifyResourceUpdated(uri: String)`：运行期通知某资源已更新（`notifications/resources/updated`）；服务未运行抛 `EgmException`（native 异常包装）；stop 后 registry 已清空，调用报错而非静默成功。

### `EgmServer.Builder`

基础字段：

| 属性 | 说明 |
| --- | --- |
| `name` | MCP 实现名称（`serverInfo.name`），默认 `egm-android`。 |
| `version` | MCP 实现版本（`serverInfo.version`），默认 `0.10.1`。 |
| `instructions` | 发给客户端的使用说明，可空。 |
| `token` | 静态 Bearer token；留空则启动时自动生成 `egm_` + Base64Url(32B)。强制 Bearer。 |
| `bindAddresses` | 待绑定的具体 IPv4 地址列表（`MutableList<String>`），默认 `mutableListOf("127.0.0.1")`；多选、去重、保持顺序（校验与去重在 `build()`/`start()`/序列化阶段生效）。 |
| `port` | 绑定端口；`0` = 系统分配空闲端口（实际端口回读 `EgmServer.port`）。 |
| `path` | MCP 端点路径，默认 `/mcp`。 |
| `taskEnabled` | 是否启用 Tasks 扩展（默认关闭）。 |
| `maxConcurrent` | 在途并发请求上限，默认 `16`。 |
| `shutdownTimeoutMs` | 优雅关闭等待在途请求的超时（毫秒），默认 `10000`。 |

扩展字段：

| 属性 | 说明 |
| --- | --- |
| `pageSize` | 列表分页每页条数，默认 `50`；`0` 不分页。 |
| `elicitationEnabled` | 服务端 elicitation 开关，默认 `true`。 |
| `loggingEnabled` | 结构化日志通知开关，默认 `true`。 |
| `idleTimeoutMs` | 会话空闲超时（毫秒）；**预留字段，当前内核不生效**（`@Deprecated` 保留）。 |
| `allowedOrigins` / `whitelistPaths` | Origin / 路径白名单列表，默认空。 |
| `rateLimitEnabled` / `rateLimitRps` / `rateLimitBurst` / `rateLimitPerToken` | 限流：默认关闭 / 0.0 / 0 / `true`（按主体分桶；`false` 为全局共享桶）；启用时 `rateLimitRps` 必须 >0。 |
| `auditEnabled` / `auditCapacity` / `auditPersistPath` | 审计：默认关闭 / 256 / 无；`auditPersistPath` 为 JSONL 追加落盘路径；启用时 `auditCapacity ≥ 1`。 |
| `taskPollIntervalMs` / `taskTtlMs` | 任务轮询间隔 / 保留时长（毫秒），默认 1000 / 300000。 |
| `tlsEnabled` / `tlsCertPath` / `tlsKeyPath` / `tlsClientCaPath` / `tlsClientAuth` | TLS / mTLS；`tlsClientAuth` ∈ `none` / `optional` / `require`（默认 `none`）；启用 TLS 需证书与私钥路径；非 none 需 `clientCaPath`。 |
| `jwtEnabled` / `jwtAlgorithm` / `jwtSecret` / `jwtPublicKeyPem` / `jwtIssuer` / `jwtAudience` / `jwtScopeClaim` / `jwtLeewaySecs` | JWT Bearer 校验；`jwtAlgorithm` ∈ HS256 / RS256 / ES256（默认 HS256）；HS256 需 `jwtSecret`（≥32 字节），非 HS256 需 `jwtPublicKeyPem`；`jwtScopeClaim` 默认 `scope`；`jwtLeewaySecs` 默认 30。 |
| `principals: MutableList<EgmPrincipal>` | RBAC 静态主体列表（见下）；name / token 非空白且唯一，token 不与 `auth.token` 重复。 |
| `oauthProtectedResource: EgmOAuthProtectedResource?` | OAuth 受保护资源元数据（见下）；`authorizationServers` 非空。 |

方法：`addTool(vararg)` / `addTools(List)` / `listTools(): List<EgmToolInfo>` / `build()`。
`build()` / `start()` / `buildConfigJson()` 与内部 `validate()` 统一复用
`EgmNetworks.validateBindAddresses(...)` 校验地址列表。`validate()` 与 Rust 对齐，另校验：`port` ∈ 0..65535、
`path` 非空且以 `/` 开头、`maxConcurrent` / `shutdownTimeoutMs` / `auditCapacity` /
`taskPollIntervalMs` / `taskTtlMs` 为正、`pageSize` / `rateLimitBurst` ≥ 0、`rateLimitEnabled` 启用时
`rateLimitRps` >0、`tlsClientAuth` ∈ none/optional/require、非 none 需 `tlsClientCaPath`、
`jwtAlgorithm` ∈ HS256/RS256/ES256（HS256 需 secret ≥32 字节，非 HS256 需 publicKeyPem）、
OAuth `authorizationServers` 非空、principals name/token 非空白且唯一、token 不与 `auth.token` 重复。

### 主体与 OAuth 元数据类型

- `EgmPrincipal(name, token, scopes: List<String> = emptyList())`：RBAC 静态主体；**缺省 / 空 `scopes` = 默认拒绝（无权限），显式 `["*"]` 才全权**；明文 token 仅用于构造时算摘要，不落盘。
- `EgmOAuthProtectedResource(resource, authorizationServers: List<String>, scopesSupported: List<String> = emptyList())`：OAuth 受保护资源元数据（RFC 9728）；`authorizationServers` 非空。

### 工具列表类型 `EgmToolInfo`

`EgmToolInfo(name, title: String?, description, inputSchema: Map<String, Any?>, readOnly, destructive, idempotent, openWorld, outputSchema: Map<String, Any?>? = null, meta: Map<String, Any?>? = null)`：
对应 MCP `tools/list` 的 Tool 项（`title` 可空；`inputSchema` 由参数类型推导；`outputSchema` /
`meta` 未设置时为 null，新增字段带默认值，源码级兼容既有调用）。
`EgmServer.listTools()` 与 `EgmServer.Builder.listTools()` 均返回 `List<EgmToolInfo>`，
顺序为工具名升序稳定排序（与 Rust 注册表一致）。

### 网络类型

- `bindAddresses`：具体 IPv4 地址列表；`EgmServer.bindAddresses` 只读返回原始输入（不去重），实际监听时
  按输入顺序去重保序。只接受合法 IPv4 字面量；拒绝 `0.0.0.0`、IPv6、方括号、主机名、链路本地、组播、广播。
- `EgmNetworkAddress(address, interfaceName, displayName)`：单个可选 IPv4 地址；`endpoint(port, path)`
  拼接可访问端点 URL。`EgmNetworkInterface(name, displayName, addresses)`：网卡及其可选 IPv4 地址。
- `EgmNetworks.list()`：按网卡分组枚举 up 接口的具体 IPv4（含 `127.0.0.1`、全局去重；异常回退含 `127.0.0.1`）。
- `EgmNetworks.validateIpLiteral(raw)`：严格 IPv4 校验与规范化。
- `EgmNetworks.validateBindAddresses(raw: List<String>): List<String>`：保存前校验；逐项校验并去重保序；
  空列表抛 `EgmException`（文案与 Builder 一致：`builder.bindAddresses 不能为空：至少需要一个具体 IPv4 地址，实际 [...]`）。

**宿主接入契约（SDK 不提供 UI）**：

- 地址选择为单一多选 IPv4 列表；`127.0.0.1` 与其它地址同构。
- `bindAddresses` 默认 `["127.0.0.1"]` 只用于初始配置；清空 = 0 项（真正的空列表），SDK 不自动回填。
- 宿主应提供保存按钮（未保存不生效）；空列表保存前调用 `validateBindAddresses`，捕获 `EgmException`
  弹窗报错并阻止保存 / 重启。SDK 不提供 UI / 保存按钮 / 弹窗。

### 极简 AI 接入提示词：`EgmClientPrompt`

- `EgmClientPrompt.HEADER`：固定首行 `请帮我配置这个 MCP 服务（Streamable HTTP）：`。
- `build(server)`：使用运行中服务器的实际 `status().addrs`（空时由 `addr`/`port` 兜底）；未启动抛 `EgmException`；方案优先取状态 `scheme`，TLS 启用时回退 `https`。
- `build(addrs, port, path, token, scheme = "http")`：纯函数版本，按 `addrs` 去重保序输出；`0.0.0.0` 防御性过滤；`scheme` 非 `https` 回退 `http`。
- 输出四段：固定头 → 端点 → 单独一行 `端口：<port>` → `Authorization: Bearer <token>`。
  单端点写 `端点：<scheme>://<addr>:<port><path>`；多端点先写 `端点：` 再逐行列出。端口行全局只出现一次。

### 令牌与状态

- `EgmToken.generate()`：`egm_` + Base64Url(32B 无 padding)；`EgmToken.mask(token)` 脱敏展示。
- `EgmStatus(addr, port, addrs, path, running, tools, scheme: String? = null, tls: Boolean = false, capabilities: Map? = null, metrics: Map? = null, audit: Map? = null, security: Map? = null, raw: String)`：
  `tools` 为已注册工具名列表；`addrs` 为实际绑定的具体 IPv4 `ip:port`；`scheme` / `tls` /
  `capabilities` / `metrics` / `audit` / `security`（旧版 JSON 缺失时取默认值）；`EgmStatus.fromJson(String)` 解析 native 状态 JSON。
- `EgmException(message, cause?)`：native 创建 / 启动失败、句柄无效、配置非法、工具重名等运行时错误。

### 注解

- `@EgmTool(name, title, description, readOnly, destructive, idempotent, openWorld, outputSchema = "", meta = "")`：
  `outputSchema` 为输出 JSON Schema 的 JSON 字符串（留空不声明）；`meta` 为 `Tool._meta` 扩展元数据的
  JSON 对象字符串（留空不声明）；`outputSchema` 与 `meta` 非空时必须是 JSON 对象，扫描期解析失败抛 `EgmException`。
- `@EgmToolParam(description, required)`：参数注解。
- `@EgmResource(uri, name = "", title = "", description = "", mimeType = "text/plain")`：静态资源；
  装配 / 启动扫描期静态求值一次，无运行期回调；无参或单可选参；返回值必须是 `String`。
- `@EgmPrompt(name = "", title = "", description = "")`：静态提示模板；参数全为 `String`；返回值必须是
  `String`；无参方法在扫描期静态求值，返回文本作为一条 `user` 消息，带参方法消息列表留空。

## 5. 工具返回值与参数映射

| Kotlin 返回值 | 映射结果 |
| --- | --- |
| `Map` | `CallToolResult::structured`（content JSON + structuredContent）。 |
| `String` / 其他标量 / 列表 | 文本成功结果。 |
| `Unit` / `null` | 空 content。 |
| Kotlin 异常 | `isError = true` 文本结果。 |

入参 Schema：`String` → string；`Int` / `Long` → integer；`Double` / `Float` / `Number` → number；
`Boolean` → boolean；`List<*>` → array；`Map<*,*>` → object；其他透传。非空且无默认值参数为必填；
可空类型 / 带默认值参数自动可选，`@EgmToolParam(required = …)` 可覆盖。

## 6. JNI 契约

- 跨边界仅交换 UTF-8 JSON 字符串与不透明 `jlong` 句柄。
- 导出符号（10 个）：`Java_com_elegantgeek_egm_EgmNative_{create, registerTool, registerResource, registerPrompt, notifyResourceUpdated, auditTail, start, stop, status, destroy}`。
- 工具回调在 tokio 工作线程触发；Kotlin 异常转为错误结果，不跨 FFI 逃逸。

## 7. 线程与限制

- `start()` / `stop()` / `destroy()` 为阻塞调用，不得在 Android 主线程调用。
- 工具方法可能在工作线程被并发回调，实现必须线程安全。
- 不支持 `suspend` 函数与 `vararg` 参数。
- 数据类 / 自定义对象未做结构化 Schema 映射，请用 `Map` / `List` / 原始类型。
- SDK 不内置前台服务；AAR `proguard.txt` 保留公共 API（含 `EgmClientPrompt`、`EgmToolInfo`、`EgmPrincipal`、`EgmOAuthProtectedResource`、`EgmResource`、`EgmPrompt`）。
- 真机连通与强制 token 真机链路以实测为准。

## 8. 宿主嵌入

宿主 App 在自身进程装配并启动服务；多进程 App 只在需要暴露 MCP 服务的进程启动一次。
SDK 不提供进程判定、单例持有或保活辅助类型。
