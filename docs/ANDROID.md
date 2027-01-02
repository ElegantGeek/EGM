# Android 层（Kotlin AAR）说明

> 包 `com.elegantgeek.egm`，AAR 坐标 `com.elegantgeek.egm:egm:0.13.0`。SDK 为纯 SDK：
> **无任何 UI / Compose 组件**，启停与地址选择界面由宿主自行实现。

## 1. 基线要求

- minSdk 24；compileSdk 35；JDK 17 编译；ABI 仅 `arm64-v8a`。
- AAR 清单已合并 `<uses-permission android:name="android.permission.INTERNET" />`；宿主无需重复声明。
- POM 依赖 `kotlin-stdlib` 与 `kotlin-reflect`（`api` scope，随 AAR 传递引入）。

## 2. 引用方式

```kotlin
dependencies {
    implementation("com.elegantgeek.egm:egm:0.13.0")
}

// 或直接引用本地 AAR
dependencies {
    implementation(files("libs/egm-0.13.0.aar"))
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
val tools = builder.listTools() // 完整工具列表：EgmToolInfo（enabled 恒 true）
val server = builder.build()

server.start() // 阻塞至监听就绪，必须在后台线程调用
val prompt = EgmClientPrompt.build(server)
val toolsAfterBuild = server.listTools() // 未启动扫描 Builder；运行中读 native 注册表（含禁用项）

// 0.13.0 动态工具：运行期注册 / 替换 / 禁用 / 卸载，不持久化
server.upsertTool(
    EgmDynamicTool(
        name = "com.example.echo",
        description = "echo arguments",
        title = "Echo",
        inputSchemaJson = """{"type":"object","properties":{"text":{"type":"string"}}}""",
        handler = EgmToolHandler { argsJson ->
            org.json.JSONObject().put("echo", org.json.JSONObject(argsJson).optString("text")).toString()
        },
    ),
)
server.setToolEnabled("com.example.echo", false)
val disabled = server.status()?.disabledTools // ["com.example.echo"]
server.unregisterTool("com.example.echo")
// 退出前：server.destroy()
```

## 4. 公共 API

### `EgmServer`

只读属性：`isRunning` / `bearerToken` / `port` / `addr` / `addrs` / `path` / `bindAddresses`。
方法：`start()` / `stop()` / `validate()` / `status()` / `listTools()` / `upsertTool(EgmDynamicTool)` /
`unregisterTool(name)` / `setToolEnabled(name, enabled)` / `notifyResourceUpdated(uri)` / `destroy()`，
并实现 `AutoCloseable`（`close()` 等价 `stop()`）。

- `validate()`：经 JNI `validateConfig` 调用 Rust schema + validate 唯一校验入口，非法抛 `EgmException`。
- `start()`：启动前重新执行 native 唯一校验；扫描工具 / 资源 / 提示、创建 native 实例、登记并启动监听；非空地址下重复调用不重复启动；创建或启动失败统一包装 `EgmException` 并清理句柄（清理失败不静默，错误消息合并上报）。若生效配置为空（`bindAddresses` 为空或合并 `advancedConfigJson` 后 `network.addresses=[]`，合法）：不监听、保持停止（`isRunning=false`、`status()=null`、`port=null`），不抛异常、不自动回填 `127.0.0.1`；若调用时服务正在运行，则先自动停服并释放旧监听与 native 句柄（`stopLocked()` 严格清理，失败抛 `EgmException`）。非空生效配置下 native 返回 stopped 视为状态异常并抛 `EgmException`（与预期空地址停止区分）；native status 含 `error` 字段也抛错。
- `stop()`：停止服务；调用 native stop + destroy 并清空本地句柄/状态缓存，stop 后可重新 `start()`，不泄漏旧句柄；清理失败不静默——仍清空本地状态，随后抛 `EgmException`。
- `destroy()`：释放端口 / native 句柄；线程安全、幂等；native destroy 清理失败会抛 `EgmException`（不静默）。
- `status()`：未启动（或空地址保持停止）为 null；运行中每次调用实时读取 native 状态并刷新缓存（`tools` 为启用口径、`disabledTools` 为禁用口径）；读取/解析失败抛 `EgmException`。
- `listTools(): List<EgmToolInfo>`：返回完整工具列表（按工具名升序稳定排序，含 `enabled`）。运行中读取 native 注册表（静态 + 动态，含禁用项，不发起网络请求）；未运行扫描 Builder 静态持有类（`enabled` 恒 true）。native 调用或 JSON 解析失败抛 `EgmException`。
- `upsertTool(tool: EgmDynamicTool)`：运行期插入或替换动态工具（新插入启用；同名替换保留既有 `enabled` 状态；在途调用使用进入时 handler 快照）；名称/结构语义由 native 单点校验；未运行抛 `EgmException`。
- `unregisterTool(name): Boolean`：运行期卸载；true=已移除，false=不存在；未运行抛 `EgmException`。
- `setToolEnabled(name, enabled): Boolean`：运行期启用/禁用；true=工具存在且已设置，false=不存在；禁用后 `tools/list` 隐藏、`tools/call` 返回 `isError=true` 的 `tool_disabled: <name>`；未运行抛 `EgmException`。
- `notifyResourceUpdated(uri: String)`：运行期通知某资源已更新（`notifications/resources/updated`）；服务未运行抛 `EgmException`（native 异常包装）；stop 后 registry 已清空，调用报错而非静默成功。

### `EgmServer.Builder`

基础字段（Kotlin Builder 只收集核心配置并序列化 JSON，不复制校验规则）：

| 属性 | 说明 |
| --- | --- |
| `name` | MCP 实现名称（`serverInfo.name`），默认 `egm-android`。 |
| `version` | MCP 实现版本（`serverInfo.version`），默认 `0.13.0`。 |
| `instructions` | 发给客户端的使用说明，可空。 |
| `token` | 静态 Bearer token；留空则启动时自动生成 `egm_` + Base64Url(32B)。强制 Bearer。 |
| `bindAddresses` | 待绑定的具体 IPv4 地址列表（`MutableList<String>`，多选 / 全选 / 清空），默认 `mutableListOf("127.0.0.1")`；空列表合法 = 0 项（不监听、`start()` 保持停止）；规则由 native 校验。 |
| `port` | 绑定端口；`0` = 系统分配空闲端口（实际端口回读 `EgmServer.port`）。 |
| `path` | MCP 端点路径，默认 `/mcp`。 |
| `maxConcurrent` | 在途并发请求上限，默认 `16`。 |
| `pageSize` | 列表分页每页条数，默认 `50`；`0` 不分页。 |
| `elicitationEnabled` | 服务端 elicitation 开关，默认 `true`。 |
| `loggingEnabled` | 结构化日志通知开关，默认 `true`。 |
| `allowedOrigins` / `whitelistPaths` | Origin / 路径白名单列表，默认空。 |
| `advancedConfigJson` | 可选企业模块配置 JSON 对象字符串（深度合并进配置根，默认 null）：支持 `tls` / `auth.jwt` / `auth.principals` / `rateLimit` / `audit` / `tasks` / `oauth` 等键，键名与 `egm-core` JSON 配置一致。 |

方法：`addTool(vararg)` / `addTools(List)` / `listTools(): List<EgmToolInfo>` / `validate()` / `build()`。
`Builder.validate()` / `build()` / `EgmServer.validate()` / `start()` 均调用 JNI `validateConfig`，规则唯一真源为
Rust `EgmConfig::from_json_str`（端口 0..65535、路径非空且以 `/` 开头、`maxConcurrent >= 1`、`pageSize >= 0`、
`network.addresses` 具体 IPv4、限流/审计/任务/TLS/JWT/OAuth/principals 约束、可选 feature 禁用检查；0.13.0 补全严格类型校验，
`auth.token` / `network` / `server` 等非预期类型一律拒绝）。
0.11.0 删除死配置 `session.idleTimeoutMs` / `session.shutdownTimeoutMs`：通过 `advancedConfigJson` 传入会被原生校验明确拒绝。

企业模块（0.11.0 起不在 Kotlin 暴露专用字段/类型；`EgmPrincipal` / `EgmOAuthProtectedResource` 已移除）通过
`advancedConfigJson` 透传，例如：

```kotlin
advancedConfigJson = """
{
  "rateLimit": {"enabled": true, "requestsPerSecond": 2.5, "burst": 6, "perToken": false},
  "audit": {"enabled": true, "capacity": 256, "persistPath": "/tmp/egm-audit.jsonl"},
  "tasks": {"enabled": true, "pollIntervalMs": 1000, "ttlMs": 300000},
  "tls": {"enabled": true, "certPath": "/certs/cert.pem", "keyPath": "/certs/key.pem"},
  "auth": {"jwt": {"enabled": true, "algorithm": "HS256", "secret": "<>=32 bytes>"},
           "principals": [{"name": "reader", "token": "tok-reader", "scopes": ["tools:list"]}]},
  "oauth": {"protectedResource": {"resource": "https://r", "authorizationServers": ["https://auth"]}}
}
""".trimIndent()
```

### 工具列表类型 `EgmToolInfo`

`EgmToolInfo(name, title: String?, description, inputSchema: Map<String, Any?>, readOnly, destructive, idempotent, openWorld, outputSchema: Map<String, Any?>? = null, meta: Map<String, Any?>? = null, enabled: Boolean = true)`：
对应 MCP `tools/list` 的 Tool 项（`title` 可空；`inputSchema` 由参数类型推导；`outputSchema` /
`meta` 未设置时为 null；0.13.0 末尾新增 `enabled` 默认 true，保持源码兼容）。
`EgmServer.listTools()` 与 `EgmServer.Builder.listTools()` 均返回 `List<EgmToolInfo>`，
顺序为工具名升序稳定排序（与 Rust 注册表一致）；运行中 `EgmServer.listTools()` 读 native 注册表（含禁用项），
未运行时仅扫描 Builder 静态工具（enabled 恒 true）。

### 动态工具 `EgmDynamicTool` / `EgmToolHandler`（0.13.0）

```kotlin
fun interface EgmToolHandler { fun call(argumentsJson: String): String }

data class EgmDynamicTool(
    val name: String,
    val description: String,
    val inputSchemaJson: String = """{"type":"object"}""",
    val handler: EgmToolHandler,
    val title: String? = null,
    val outputSchemaJson: String? = null,
    val annotationsJson: String? = null,
    val metaJson: String? = null,
)
```

- Kotlin 只把 JSON 字符串组装为 descriptor（`inputSchema` / `outputSchema` / `annotations` / `meta`），并检查可选字段为合法 JSON 对象；
  工具名规则（1–64，`[A-Za-z0-9_.-]`，首字符字母/数字）与对象结构语义由 Rust native 单点校验。
- `handler.call(argumentsJson)` 可能在 tokio 线程并发执行，返回载荷按既有规则映射为 `CallToolResult`；抛出异常转为 `isError=true` 错误结果，不崩溃 JVM。
- JNI 为动态 handler 持有独立 `GlobalRef`（随 native 工具条目/实例释放），不在持 `Instance` 锁时回调 Kotlin。
- 动态工具只在运行期内存存在，不持久化；`stop()`/`destroy()` 后消失，重新 `start()` 仅恢复 Builder 静态工具。
- 有效变更（插入 / 替换 / 启用 / 禁用 / 卸载）广播 `notifications/tools/list_changed`；同名替换保留既有 `enabled` 状态并替换 handler；
  同值 `setToolEnabled` / 卸载不存在工具无变更无广播。

### 网络类型

- `bindAddresses`：具体 IPv4 地址列表；`EgmServer.bindAddresses` 只读返回原始输入（不去重），实际监听时
  按输入顺序去重保序。只接受合法 IPv4 字面量；拒绝 `0.0.0.0`、IPv6、方括号、主机名、链路本地、组播、广播。
- `EgmNetworkAddress(address, interfaceName, displayName)`：单个可选 IPv4 地址；`endpoint(port, path)`
  拼接可访问端点 URL。`EgmNetworkInterface(name, displayName, addresses)`：网卡及其可选 IPv4 地址。
- `EgmNetworks.list()`：按网卡分组枚举 up 接口的具体 IPv4（含 `127.0.0.1`、全局去重；异常回退含 `127.0.0.1`）。
- `EgmNetworks.validateIpLiteral(raw)`：调用 native `validateConfig` 校验并规范化 IPv4 字面量（规则单一真源）。
- `EgmNetworks.validateBindAddresses(raw: List<String>): List<String>`：调用 native `validateConfig` 校验/去重保序；
  `validateBindAddresses([])` 返回 `[]`（不抛错）；仅非法项抛 `EgmException`（消息来自 Rust 校验入口，与 Builder 完全一致）。

**宿主接入契约（SDK 不提供 UI）**：

- 可选地址：`EgmNetworks.list()` 提供检测到的全部 IPv4（含 `127.0.0.1` 普通项）；单一多选列表，支持多选 / 全选 / 清空；`127.0.0.1` 与其它地址同构。
- `bindAddresses` 默认 `["127.0.0.1"]` 只用于初始配置；清空 = 真正 0 项，SDK 不自动回填。
- 保存后才生效：宿主提供保存按钮（未保存不写配置、不重启）。
- 若保存后的地址列表为空（含合并后生效配置为空）：必须自动关闭 / 停止 EGM（`stop()` / `destroy()` 释放监听与运行态，`isRunning=false`、`status()=null`），**不弹窗报错、不阻止保存**；空列表 `start()` 也不监听、保持停止、不抛异常。运行中的 `EgmServer.start()` 检测到生效配置为空会自动停服并释放旧监听与句柄（清理失败抛 `EgmException` 不静默）。
- 宿主 UI 指导（SDK 无 UI，宿主必须遵守）：网络地址选择放在二级页面折叠展示；工具栏折叠在二级页面；MCP 工具列表折叠在二级页面。

### 极简 AI 接入提示词：`EgmClientPrompt`

- `EgmClientPrompt.HEADER`：固定首行 `请帮我配置这个 MCP 服务（Streamable HTTP）：`。
- `build(server)`：使用运行中服务器的实际 `status().addrs`（空时由 `addr`/`port` 兜底）；未启动抛 `EgmException`；方案优先取状态 `scheme`，TLS 启用时回退 `https`。
- `build(addrs, port, path, token, scheme = "http")`：纯函数版本，按 `addrs` 去重保序输出；`0.0.0.0` 防御性过滤；`scheme` 非 `https` 回退 `http`。
- 输出四段：固定头 → 端点 → 单独一行 `端口：<port>` → `Authorization: Bearer <token>`。
  单端点写 `端点：<scheme>://<addr>:<port><path>`；多端点先写 `端点：` 再逐行列出。端口行全局只出现一次。

### 令牌与状态

- `EgmToken.generate()`：`egm_` + Base64Url(32B 无 padding)；`EgmToken.mask(token)` 脱敏展示。
- `EgmStatus(addr, port, addrs, path, running, tools, scheme: String? = null, tls: Boolean = false, raw: String, disabledTools: List<String> = emptyList())`：
  `tools` 为启用工具名列表，`disabledTools` 为禁用工具名列表（0.13.0 末尾新增默认 emptyList）；`addrs` 为实际绑定的具体 IPv4 `ip:port`；
  `scheme` / `tls` 缺失时取默认值；企业扩展字段（capabilities/metrics/audit/security 等）保留在 `raw` 原始状态 JSON 中，由宿主按需解析。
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
- 导出符号（14 个）：`Java_com_elegantgeek_egm_EgmNative_{create, registerTool, registerResource, registerPrompt, notifyResourceUpdated, validateConfig, upsertTool, unregisterTool, setToolEnabled, listTools, start, stop, status, destroy}`。
- 工具回调在 tokio 工作线程触发；Kotlin 异常转为错误结果，不跨 FFI 逃逸；动态 handler 使用独立 `GlobalRef`，回调期间不持 `Instance` 锁。
- 空地址启动：`start` 不保留运行句柄/注册表（stopped 态）；`status` 返回 `status:"stopped", running:false, registered:[...]`，动态 API 统一抛未运行异常。

## 7. 线程与限制

- `start()` / `stop()` / `destroy()` 为阻塞调用，不得在 Android 主线程调用。
- 工具方法可能在工作线程被并发回调，实现必须线程安全。
- 不支持 `suspend` 函数与 `vararg` 参数。
- 数据类 / 自定义对象未做结构化 Schema 映射，请用 `Map` / `List` / 原始类型。
- SDK 不内置前台服务；AAR `consumer-rules.pro` 保留公共 API（含 `EgmClientPrompt`、`EgmToolInfo`、`EgmStatus`、`EgmDynamicTool`、`EgmToolHandler`、`EgmResource`、`EgmPrompt`）。
- 真机连通与强制 token 真机链路以实测为准。

## 8. 宿主嵌入

宿主 App 在自身进程装配并启动服务；多进程 App 只在需要暴露 MCP 服务的进程启动一次。
SDK 不提供进程判定、单例持有或保活辅助类型。
