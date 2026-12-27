# EGM Android SDK（`com.elegantgeek.egm:egm`）

EGM 是面向 Android 的通用 MCP SDK。本模块是 Kotlin 宿主门面 AAR：反射扫描宿主工具方法，经 JNI
单桥（`egm-jni` → `egm-core`）拉起本地 Streamable HTTP MCP 服务。完整公共 API 见
[`../../docs/ANDROID.md`](../../docs/ANDROID.md)。SDK 为纯 SDK，不包含任何 UI / Compose 组件。

## 引用方式

```kotlin
// 发布坐标
dependencies {
    implementation("com.elegantgeek.egm:egm:0.5.3")
}

// 或直接引用 AAR
dependencies {
    implementation(files("libs/egm-0.5.3.aar"))
}
```

**基线要求**：minSdk 24；compileSdk 35；JDK 17 编译；ABI 仅 `arm64-v8a`。

> **权限**：本地 HTTP 服务需创建 / 绑定 socket，AAR 清单已合并
> `<uses-permission android:name="android.permission.INTERNET" />`；缺权限时 bind 直接
> `EPERM (os error 1)`。

## 最小接入示例

```kotlin
class MyTools {
    @EgmTool(name = "note_add", description = "写一条备忘", readOnly = false)
    fun addNote(
        @EgmToolParam(description = "备忘文本") text: String,
    ): Map<String, Any?> = mapOf("saved" to text)
}

val server = EgmServer.Builder().apply {
    name = "my-app-mcp"
    version = "1.0.0"
    // 默认即 Selected(listOf("127.0.0.1"))；只绑勾选 IPv4，不自动叠加 127.0.0.1
    networkMode = EgmNetworkMode.Selected(listOf("127.0.0.1"))
    // 或 All：只绑 0.0.0.0，忽略选择列表（宿主隐藏地址选择行）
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
| `EgmServer` | 门面：`start()` / `stop()` / `status()` / `destroy()`；只读属性 `isRunning` / `bearerToken` / `port` / `addr` / `addrs` / `path` / `networkMode`。 |
| `EgmServer.Builder` | `name` / `version`（默认 `0.5.3`）/ `instructions` / `token` / `networkMode`（默认 `Selected(listOf("127.0.0.1"))`）/ `port` / `path` / `taskEnabled` / `maxConcurrent` / `shutdownTimeoutMs`；`addTool(vararg)` / `addTools(List)` / `build()`。 |
| `EgmNetworkMode` | sealed：`Selected(ips)`（非空 IPv4 字面量列表，去重绑定）/ `All`（只绑 `0.0.0.0`，忽略列表）；`wireName` 对齐 `network.mode`。 |
| `EgmNetworkAddress` / `EgmNetworkInterface` | 可选 IPv4 地址与网卡描述；`endpoint(port, path)` 拼接端点。 |
| `EgmNetworks` | 统一入口 `list()`（全部可选 IPv4，含 `127.0.0.1` 且不重复）/ `validateIpLiteral(raw)`；不再提供独立回环 / 全量平铺入口。 |
| `EgmClientPrompt` | 极简 AI 接入提示词：`build(server)` 与纯函数 `build(mode, addrs, port, path, token)`；仅输出固定头 + 端点 + 单独一行 `端口：<port>` + Authorization。 |
| `EgmToken` | `generate()` 生成 `egm_` + base64url(32B)；`mask(token)` 展示脱敏。 |
| `EgmStatus` | `addr` / `port` / `addrs` / `mode`（`selected` / `all`）/ `path` / `running` / `tools` / `raw`；`EgmStatus.fromJson(String)`。 |
| `EgmException` | `message` / `cause`；native 创建 / 启动失败、句柄无效、配置非法、工具重名等运行时错误。 |
| `@EgmTool` / `@EgmToolParam` | 工具与参数注解。 |

> 内部类型（`EgmNative` / `EgmToolCallback` / `RegistryCallback` / `ToolRegistry` /
> `Base64Url`）不对外暴露。

## 注解与 Schema 推导

- `@EgmTool`：`name`（留空取方法名）、`title`、`description`、`readOnly` / `destructive` /
  `idempotent` / `openWorld`。
- `@EgmToolParam`：`description`、`required` 覆盖。
- 入参 Schema 由类型推导：`String` → string；`Int` / `Long` → integer；`Double` / `Float` /
  `Number` → number；`Boolean` → boolean；`List<*>` → array；`Map<*,*>` → object；其他透传。
- 返回值映射：`Map` → structured 结果；`String` / 其他标量 / 列表 → 文本成功结果；
  `Unit` / `null` → 空 content；异常 → `isError = true` 文本结果。

## 网络选择与提示词

- `Selected(ips)` 只绑定勾选地址（去重），不再自动叠加 `127.0.0.1`；空列表 / 非法 IP 在
  `build()` 抛 `EgmException`。`127.0.0.1` 属于可选地址列表中的普通选项。
- `All` 只绑 `0.0.0.0`，忽略选择列表；宿主可隐藏地址选择列表，SDK 不提供 UI。
- `EgmNetworks.list()` 是唯一地址枚举入口，包含 `127.0.0.1` 且去重；
  `EgmNetworks.validateIpLiteral()` 保留严格 IPv4 校验。
- `EgmClientPrompt.build(server)` 直接按实际 `status().addrs`（空时由 `addr`/`port` 兜底）
  生成极简四段提示词：固定头 + 端点 + 单独一行 `端口：<port>` + `Authorization: Bearer <token>`；
  单端点写 `端点：http://<addr>:<port><path>`，多端点写 `端点：` 后逐行列出。`端口：<port>`
  全部场景恰好输出一次（端点 URL 仍保留端口）。`Selected` 只出现勾选 IP，`All` 原样出现
  `0.0.0.0`，不过滤、不生成占位、不输出任何其它说明。

## 线程与错误约定

- `start()` / `stop()` / `destroy()` 为阻塞调用，**不得在 Android 主线程调用**，放后台线程或
  IO 协程，结果回主线程刷新 UI。
- 工具方法可能在工作线程被并发回调，实现必须线程安全。
- 不支持 `suspend` 函数与 `vararg` 参数；类型不匹配由 `EgmException` 包装上抛。
- 数据类 / 自定义对象未做结构化 Schema 映射，请用 `Map` / `List` / 原始类型。
- 前台保活服务、通知渠道由宿主 App 按需实现；SDK 不内置前台服务。
- 0.5.3 尚未在真机实测。

## 宿主嵌入

由宿主 App 在自身进程装配并启动服务；多进程 App 只在需要暴露 MCP 服务的进程启动一次。SDK 不绑定
特定部署场景，也不提供进程判定、单例持有或保活辅助类型。地址选择、启停开关等 UI 由宿主自行实现。