# EGM Android SDK（`com.elegantgeek.egm:egm`）

EGM 是面向 Android 的通用 MCP SDK。本模块是 Kotlin 宿主门面 AAR：反射扫描宿主工具 / 资源 / 提示方法，
经 JNI 单桥（`egm-jni` → `egm-core`）拉起本地 Streamable HTTP MCP 服务。完整公共 API 见
[`../../docs/ANDROID.md`](../../docs/ANDROID.md)。SDK 为纯 SDK，不包含任何 UI / Compose 组件。

## 引用方式

```kotlin
// 发布坐标
dependencies {
    implementation("com.elegantgeek.egm:egm:0.13.0")
}

// 或直接引用 AAR
dependencies {
    implementation(files("libs/egm-0.13.0.aar"))
}
```

**基线要求**：minSdk 24；compileSdk 35；JDK 17 编译；ABI 仅 `arm64-v8a`。

> **权限**：本地 HTTP 服务需创建 / 绑定 socket，AAR 清单已合并
> `<uses-permission android:name="android.permission.INTERNET" />`；缺权限时 bind 直接
> `EPERM (os error 1)`。

## 最小接入示例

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

val server = EgmServer.Builder().apply {
    name = "my-app-mcp"
    version = "1.0.0"
    // 默认即 listOf("127.0.0.1")；只绑勾选 IPv4，不自动叠加 127.0.0.1
    bindAddresses = mutableListOf("127.0.0.1")
    token = "egm_local_token"               // 留空则启动自动生成 egm_…；强制 Bearer
    addTool(MyTools())
}.build()

server.start()                   // 阻塞至监听就绪，勿在主线程调用
val prompt = EgmClientPrompt.build(server) // 极简提示词：固定头 + 端点 + 单独一次端口行 + Authorization

// 0.13.0 动态工具（运行中可用；未运行调用抛 EgmException）：
server.upsertTool(
    EgmDynamicTool(
        name = "com.example.echo",
        description = "echo arguments",
        title = "Echo",
        inputSchemaJson = """{"type":"object","properties":{"text":{"type":"string"}}}""",
        metaJson = """{"egm/taskSupport":"optional"}""",
        handler = EgmToolHandler { argsJson ->
            org.json.JSONObject().put("echo", org.json.JSONObject(argsJson).optString("text")).toString()
        },
    ),
)
server.setToolEnabled("com.example.echo", false) // tools/list 隐藏；tools/call -> isError=true tool_disabled
val all = server.listTools()                     // 含 enabled=false 的条目
server.unregisterTool("com.example.echo")        // true=已移除 / false=不存在
// 退出前：server.destroy()
```

## 公共类型

| 类型 | 说明 |
| --- | --- |
| `EgmServer` | 门面：`start()` / `stop()` / `validate()` / `status()` / `listTools()` / `upsertTool(EgmDynamicTool)` / `unregisterTool(name)` / `setToolEnabled(name, enabled)` / `notifyResourceUpdated(uri)` / `destroy()`；只读属性 `isRunning` / `bearerToken` / `port` / `addr` / `addrs` / `path` / `bindAddresses`。运行中动态 API 与 `listTools()` 读 native 注册表，`status()` 实时刷新；未运行调动态 API 抛 `EgmException`。 |
| `EgmServer.Builder` | 核心字段：`name` / `version`（默认 `0.13.0`）/ `instructions` / `token` / `bindAddresses`（默认 `mutableListOf("127.0.0.1")`，仅初始配置；清空 = 0 项合法）/ `port` / `path` / `maxConcurrent` / `pageSize` / `elicitationEnabled` / `loggingEnabled` / `allowedOrigins` / `whitelistPaths` / `advancedConfigJson`（企业配置透传）；`addTool(vararg)` / `addTools(List)` / `listTools()` / `validate()` / `build()`。 |
| `EgmNetworkAddress` / `EgmNetworkInterface` | 可选 IPv4 地址与网卡描述；`endpoint(port, path)` 拼接端点。`127.0.0.1` 是普通可选项。 |
| `EgmNetworks` | 统一入口 `list()`（按网卡分组，全部可选 IPv4，含 `127.0.0.1` 且全局去重；枚举异常回退仅含 `127.0.0.1`）/ `validateIpLiteral(raw)` / `validateBindAddresses(raw: List<String>): List<String>`（保存前校验，去重保序；空列表返回 `[]`，非法项抛 `EgmException`）；宿主自行展平 `list()` 为单一多选列表并实现多选 / 全选 / 清空。 |
| `EgmToolInfo` | 工具列表条目：`name` / `title` / `description` / `inputSchema` / `readOnly` / `destructive` / `idempotent` / `openWorld` / `outputSchema` / `meta` / `enabled`（默认 true，末尾新增）；由 `EgmServer.listTools()` / `Builder.listTools()` 返回，按工具名升序稳定排序；运行中含禁用项，未运行扫描 Builder。 |
| `EgmDynamicTool` / `EgmToolHandler` | 运行期动态工具定义与 `fun interface` 回调（`call(argumentsJson): String`）；`name` / `description` / `inputSchemaJson` / `handler` + 可选 `title` / `outputSchemaJson` / `annotationsJson` / `metaJson`。Kotlin 只组装 descriptor JSON 并检查可选字段为 JSON 对象，名称/结构语义由 native 校验；同名替换保留既有 enabled 状态；新注册恒启用；不持久化（stop/start 后需重新注册）。 |
| `EgmClientPrompt` | 极简 AI 接入提示词：`build(server)` 与纯函数 `build(addrs: List<String>, port: Int, path: String, token: String, scheme: String = "http")`；仅输出固定头 + 端点 + 单独一行 `端口：<port>` + Authorization，`0.0.0.0` 条目防御性过滤。 |
| `EgmToken` | `generate()` 生成 `egm_` + base64url(32B)；`mask(token)` 展示脱敏。 |
| `EgmStatus` | `addr` / `port` / `addrs` / `path` / `running` / `tools`（启用工具名）/ `scheme` / `tls` / `raw` / `disabledTools`（默认 emptyList）；`addrs` 为实际绑定的具体 IPv4 `ip:port`，`addr` 为首地址；企业扩展字段保留在 `raw`；`EgmStatus.fromJson(String)`。 |
| `EgmException` | `message` / `cause`；native 创建 / 启动失败、句柄无效、配置非法、工具重名等运行时错误。 |
| `@EgmTool` / `@EgmToolParam` | 工具与参数注解。 |
| `@EgmResource` | 静态资源注解（`uri` 必填，`name` / `title` / `description` / `mimeType`）；装配期静态求值一次，无运行期回调。 |
| `@EgmPrompt` | 静态提示注解（`name` / `title` / `description`）；参数全为 `String`，无参静态求值为一条 `user` 消息。 |

> 内部类型（`EgmNative` / `EgmToolCallback` / `RegistryCallback` / `ToolRegistry` /
> `Base64Url`）不对外暴露。JNI 导出 14 个符号（新增 `upsertTool` / `unregisterTool` / `setToolEnabled` / `listTools`）。

## 注解与 Schema 推导

- `@EgmTool`：`name`（留空取方法名）、`title`、`description`、`readOnly` / `destructive` /
  `idempotent` / `openWorld`、`outputSchema`（输出 JSON Schema 的 JSON 字符串，留空不声明；非空必须为 JSON 对象）、
  `meta`（`Tool._meta` 扩展元数据 JSON 对象字符串，留空不声明；必须为 JSON 对象，解析失败抛 `EgmException`）。
- `@EgmToolParam`：`description`、`required` 覆盖。
- `@EgmResource`：`uri`（必填）、`name`、`title`、`description`、`mimeType`（默认 `text/plain`）；
  无参或单可选参，返回值必须是 `String`。
- `@EgmPrompt`：`name`、`title`、`description`；参数全为 `String`，返回值必须是 `String`。
- 入参 Schema 由类型推导：`String` → string；`Int` / `Long` → integer；`Double` / `Float` /
  `Number` → number；`Boolean` → boolean；`List<*>` → array；`Map<*,*>` → object；其他透传。
- 返回值映射：`Map` → structured 结果；`String` / 其他标量 / 列表 → 文本成功结果；
  `Unit` / `null` → 空 content；异常 → `isError = true` 文本结果。

## 网络选择与提示词

- `bindAddresses` 只绑定列出的具体 IPv4（生效时去重、保序；`EgmServer.bindAddresses` 只读属性返回原始配置输入）；
  多选 / 全选 / 清空，**空列表合法 = 0 项**（不监听、`start()` 保持停止且不抛异常、不自动回填）；
  `0.0.0.0` / IPv6 / 主机名 / 链路本地 / 组播 / 广播等非法项在 `build()` 或 `start()` 抛 `EgmException`。
  运行中保存生效配置为空（含 `advancedConfigJson` 合并后 `network.addresses=[]`）时，`start()` 自动停服并释放旧监听与
  native 句柄（清理失败抛 `EgmException` 不静默）；非空配置下 native 返回停止则视为异常并抛错。
- `EgmNetworks.list()` 是地址枚举入口（检测到的全部 IPv4，含 `127.0.0.1` 普通项，去重）；
  `EgmNetworks.validateIpLiteral()` 保留严格 IPv4 校验；
  `EgmNetworks.validateBindAddresses(raw: List<String>): List<String>` 供宿主保存配置前校验：
  逐项校验并返回去重、保序的规范化 IPv4 列表；**`validateBindAddresses([])` 返回 `[]`、不抛错**，仅非法项抛明确错误（与 Builder 同源）。
- `EgmClientPrompt.build(server)` 直接按实际 `status().addrs`（空时由 `addr`/`port` 兜底）
  生成极简四段提示词：固定头 + 端点 + 单独一行 `端口：<port>` + `Authorization: Bearer <token>`；
  单端点写 `端点：<scheme>://<addr>:<port><path>`，多端点写 `端点：` 后逐行列出。`端口：<port>`
  全部场景恰好输出一次（端点 URL 仍保留端口）。端点只含实际绑定的具体 IPv4，`0.0.0.0` 被
  防御性过滤，不生成占位、不输出任何其它说明。

## 线程与错误约定

- `start()` / `stop()` / `destroy()` 为阻塞调用，**不得在 Android 主线程调用**，放后台线程或
  IO 协程，结果回主线程刷新 UI。
- 工具方法可能在工作线程被并发回调，实现必须线程安全。
- 不支持 `suspend` 函数与 `vararg` 参数；类型不匹配由 `EgmException` 包装上抛。
- 数据类 / 自定义对象未做结构化 Schema 映射，请用 `Map` / `List` / 原始类型。
- 前台保活服务、通知渠道由宿主 App 按需实现；SDK 不内置前台服务。
- 真机连通与强制 token 真机链路以实测为准。

## 宿主嵌入

由宿主 App 在自身进程装配并启动服务；多进程 App 只在需要暴露 MCP 服务的进程启动一次。SDK 不绑定
特定部署场景，也不提供进程判定、单例持有或保活辅助类型。地址选择、启停开关等 UI 由宿主自行实现。

**宿主接入契约（SDK 不提供 UI）**：

- 可选地址：`EgmNetworks.list()` 提供检测到的全部 IPv4（含 `127.0.0.1` 普通项）；单一多选列表，支持多选 / 全选 / 清空。
- 默认 `["127.0.0.1"]` 仅用于初始配置；清空 = 真正 0 项，SDK 不自动回填。
- 保存后才生效：宿主提供保存按钮（未保存不写配置、不重启）。
- 若保存后的地址列表为空：必须自动关闭 / 停止 EGM（释放监听与运行态，`running=false` / `isRunning=false`），
  **不弹窗报错、不阻止保存**；空列表 `start()` 也不监听、保持停止、不抛异常。
- 宿主 UI 指导：网络地址选择放在二级页面折叠展示；工具栏折叠在二级页面；MCP 工具列表折叠在二级页面。
- SDK 只提供 `EgmNetworks.list()` + `validateBindAddresses(...)` 做选择与保存前校验，不提供任何 UI / 保存按钮 / 弹窗。
