# EGM Android SDK（`com.elegantgeek.egm:egm`）

EGM 是面向 Android 的通用 MCP SDK。本模块是 Kotlin 宿主门面 AAR：反射扫描宿主工具方法，经 JNI
单桥（`egm-jni` → `egm-core`）拉起本地 Streamable HTTP MCP 服务。完整公共 API 见
[`../../docs/ANDROID.md`](../../docs/ANDROID.md)。

## 引用方式

```kotlin
// 发布坐标
dependencies {
    implementation("com.elegantgeek.egm:egm:0.4.0")
}

// 或直接引用 AAR
dependencies {
    implementation(files("libs/egm-0.4.0.aar"))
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
    networkMode = EgmNetworkMode.Loopback   // 默认仅回环；Selected(ips) / All 显式开启
    token = "egm_local_token"               // 留空则启动自动生成 egm_…；强制 Bearer
    addTool(MyTools())
}.build()

server.start()                   // 阻塞至监听就绪，勿在主线程调用
// 退出前：server.destroy()
```

## 公共类型

| 类型 | 说明 |
| --- | --- |
| `EgmServer` | 门面：`start()` / `stop()` / `status()` / `destroy()`；只读属性 `isRunning` / `bearerToken` / `port` / `addr` / `addrs` / `path` / `networkMode`。 |
| `EgmServer.Builder` | `name` / `version`（默认 `0.4.0`）/ `instructions` / `token` / `networkMode`（默认 `Loopback`）/ `port` / `path` / `maxConcurrent` / `shutdownTimeoutMs`；`addTool(vararg)` / `addTools(List)` / `build()`。 |
| `EgmNetworkMode` | sealed：`Loopback` / `Selected(ips)`（IPv4 字面量列表）/ `All`；`wireName` 对齐 `network.mode`。 |
| `EgmNetworkAddress` / `EgmNetworkInterface` | 可选网卡地址与网卡描述；`endpoint(port, path)` 拼接端点。 |
| `EgmNetworks` | `list()` / `loopback()` / `allAddresses()` / `validateIpLiteral(raw)`（仅 IPv4）。 |
| `EgmToken` | `generate()` 生成 `egm_` + base64url(32B)；`mask(token)` 展示脱敏。 |
| `EgmStatus` | `addr` / `port` / `addrs` / `mode` / `path` / `running` / `tools` / `raw`；`EgmStatus.fromJson(String)`。 |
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

## 线程与错误约定

- `start()` / `stop()` / `destroy()` 为阻塞调用，**不得在 Android 主线程调用**，放后台线程或
  IO 协程，结果回主线程刷新 UI。
- 工具方法可能在工作线程被并发回调，实现必须线程安全。
- 不支持 `suspend` 函数与 `vararg` 参数；类型不匹配由 `EgmException` 包装上抛。
- 数据类 / 自定义对象未做结构化 Schema 映射，请用 `Map` / `List` / 原始类型。
- 前台保活服务、通知渠道由宿主 App 按需实现；SDK 不内置前台服务。

## 宿主嵌入

由宿主 App 在自身进程装配并启动服务；多进程 App 只在需要暴露 MCP 服务的进程启动一次。SDK 不绑定
特定部署场景，也不提供进程判定、单例持有或保活辅助类型。
