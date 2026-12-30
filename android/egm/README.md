# EGM Android SDK（`com.elegantgeek.egm:egm`）

EGM 是面向 Android 的通用 MCP SDK。本模块是 Kotlin 宿主门面 AAR：反射扫描宿主工具 / 资源 / 提示方法，
经 JNI 单桥（`egm-jni` → `egm-core`）拉起本地 Streamable HTTP MCP 服务。完整公共 API 见
[`../../docs/ANDROID.md`](../../docs/ANDROID.md)。SDK 为纯 SDK，不包含任何 UI / Compose 组件。

## 引用方式

```kotlin
// 发布坐标
dependencies {
    implementation("com.elegantgeek.egm:egm:0.10.1")
}

// 或直接引用 AAR
dependencies {
    implementation(files("libs/egm-0.10.1.aar"))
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
// 退出前：server.destroy()
```

## 公共类型

| 类型 | 说明 |
| --- | --- |
| `EgmServer` | 门面：`start()` / `stop()` / `status()` / `listTools()` / `auditTail(limit)` / `notifyResourceUpdated(uri)` / `destroy()`；只读属性 `isRunning` / `bearerToken` / `port` / `addr` / `addrs` / `path` / `bindAddresses`。 |
| `EgmServer.Builder` | `name` / `version`（默认 `0.10.1`）/ `instructions` / `token` / `bindAddresses`（默认 `mutableListOf("127.0.0.1")`，仅是初始 / 未配置默认）/ `port` / `path` / `taskEnabled` / `maxConcurrent` / `shutdownTimeoutMs`；扩展字段 `pageSize` / `elicitationEnabled` / `loggingEnabled` / `idleTimeoutMs`（预留，当前内核不生效）/ `allowedOrigins` / `whitelistPaths` / 限流 / 审计（含 `auditPersistPath`）/ 任务轮询与 TTL / TLS / JWT / `principals` / `oauthProtectedResource`；`addTool(vararg)` / `addTools(List)` / `listTools()` / `build()`。 |
| `EgmPrincipal` | RBAC 静态主体：`name` / `token` / `scopes`（**空 / 省略 = 默认拒绝，显式 `["*"]` 才全权**）。 |
| `EgmOAuthProtectedResource` | OAuth 受保护资源元数据：`resource` / `authorizationServers` / `scopesSupported`。 |
| `EgmNetworkAddress` / `EgmNetworkInterface` | 可选 IPv4 地址与网卡描述；`endpoint(port, path)` 拼接端点。`127.0.0.1` 是普通可选项。 |
| `EgmNetworks` | 统一入口 `list()`（按网卡分组，全部可选 IPv4，含 `127.0.0.1` 且全局去重；枚举异常回退仅含 `127.0.0.1`）/ `validateIpLiteral(raw)` / `validateBindAddresses(raw: List<String>): List<String>`（保存前校验，去重保序，空列表与非法项抛 `EgmException`）；宿主自行展平 `list()` 为单一多选列表并实现全选 / 清空。 |
| `EgmToolInfo` | 工具列表条目：`name` / `title` / `description` / `inputSchema` / `readOnly` / `destructive` / `idempotent` / `openWorld` / `outputSchema` / `meta`；由 `EgmServer.listTools()` / `Builder.listTools()` 返回，按工具名升序稳定排序。 |
| `EgmClientPrompt` | 极简 AI 接入提示词：`build(server)` 与纯函数 `build(addrs: List<String>, port: Int, path: String, token: String, scheme: String = "http")`；仅输出固定头 + 端点 + 单独一行 `端口：<port>` + Authorization，`0.0.0.0` 条目防御性过滤。 |
| `EgmToken` | `generate()` 生成 `egm_` + base64url(32B)；`mask(token)` 展示脱敏。 |
| `EgmStatus` | `addr` / `port` / `addrs` / `path` / `running` / `tools` / `scheme` / `tls` / `capabilities` / `metrics` / `audit` / `security` / `raw`；`addrs` 为实际绑定的具体 IPv4 `ip:port`，`addr` 为首地址；`EgmStatus.fromJson(String)`。 |
| `EgmException` | `message` / `cause`；native 创建 / 启动失败、句柄无效、配置非法、工具重名等运行时错误。 |
| `@EgmTool` / `@EgmToolParam` | 工具与参数注解。 |
| `@EgmResource` | 静态资源注解（`uri` 必填，`name` / `title` / `description` / `mimeType`）；装配期静态求值一次，无运行期回调。 |
| `@EgmPrompt` | 静态提示注解（`name` / `title` / `description`）；参数全为 `String`，无参静态求值为一条 `user` 消息。 |

> 内部类型（`EgmNative` / `EgmToolCallback` / `RegistryCallback` / `ToolRegistry` /
> `Base64Url`）不对外暴露。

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

- `bindAddresses` 只绑定列出的具体 IPv4（生效时去重、保序；`EgmServer.bindAddresses` 只读属性返回原始配置输入）；空列表与 `0.0.0.0` / IPv6 / 主机名 / 链路本地 / 组播 / 广播等非法项在 `build()` 或 `start()` 抛 `EgmException`。
- `EgmNetworks.list()` 是地址枚举入口，包含 `127.0.0.1` 且去重；
  `EgmNetworks.validateIpLiteral()` 保留严格 IPv4 校验；
  `EgmNetworks.validateBindAddresses(raw: List<String>): List<String>` 供宿主保存配置前校验：
  逐项校验并返回去重、保序的规范化 IPv4 列表，空列表抛 `EgmException`（文案与 Builder 一致：
  `builder.bindAddresses 不能为空：至少需要一个具体 IPv4 地址，实际 [...]`），非法项透传明确错误。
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

- 单一多选 IPv4 列表；`127.0.0.1` 是普通可选项。
- 默认 `["127.0.0.1"]` 仅用于初始配置；清空 = 0 项，SDK 不自动回填；空列表保存必须失败
  （`validateBindAddresses` / `build()` / `start()` 报错并阻止保存 / 重启）。
- 宿主应提供保存按钮（未保存不生效）与空选保存错误弹窗。SDK 只提供 `EgmNetworks.list()` +
  `validateBindAddresses(...)` 做选择与保存前校验，不提供任何 UI / 保存按钮 / 弹窗。
