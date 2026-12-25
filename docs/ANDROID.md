# Android 层（Kotlin AAR）说明

> 包 `com.elegantgeek.egm`，AAR 坐标 `com.elegantgeek.egm:egm:0.4.0`。本文描述对外公共 API、
> 引用方式与 JNI 契约。内部类型（`EgmNative` / 回调 / 注册表实现 / Base64 工具）不对外暴露。

## 1. 基线要求

- minSdk 24；compileSdk 35；JDK 17 编译。
- ABI 仅 `arm64-v8a`；不出 32 位库或其他 ABI。
- AAR 清单已合并 `<uses-permission android:name="android.permission.INTERNET" />`；缺该权限真机 bind
  报 `Operation not permitted (os error 1)`，宿主无需重复声明。
- POM 依赖 `kotlin-stdlib` 与 `kotlin-reflect`（`api` scope，随 AAR 传递引入）。

## 2. 引用方式

```kotlin
// 发布坐标
dependencies {
    implementation("com.elegantgeek.egm:egm:0.4.0")
}

// 或直接引用本地 AAR
dependencies {
    implementation(files("libs/egm-0.4.0.aar"))
}
```

## 3. 最小接入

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
    networkMode = EgmNetworkMode.Loopback
    token = "egm_local_token"
    addTool(MyTools())
}.build()

server.start()   // 阻塞至监听就绪，必须在后台线程调用
// 退出前：server.destroy()
```

## 4. 公共 API

### `EgmServer`

门面类。只读属性：`isRunning` / `bearerToken` / `port` / `addr` / `addrs` / `path` /
`networkMode`。方法：`start()` / `stop()` / `status()` / `destroy()`，并实现 `AutoCloseable`
（`close()` 等价 `stop()`）。

- `start()`：扫描工具、创建 native 实例、注册工具并启动监听；重复调用不重复启动；失败销毁已创建
  句柄并抛 `EgmException`。
- `stop()`：停止服务并释放端口；未启动时静默返回，线程安全、幂等。
- `destroy()`：先 `stop()`，再释放 native 句柄与全局引用；幂等。

### `EgmServer.Builder`

| 属性 | 说明 |
| --- | --- |
| `name` | MCP 实现名称（`serverInfo.name`），默认 `egm-android`。 |
| `version` | MCP 实现版本（`serverInfo.version`），默认 `0.4.0`。 |
| `instructions` | 发给客户端的使用说明，可空。 |
| `token` | 静态 Bearer token；留空则启动时自动生成 `egm_` + Base64Url(32B)。强制 Bearer，不允许匿名。 |
| `networkMode` | `EgmNetworkMode`，默认 `Loopback`。 |
| `port` | 绑定端口；`0` = 系统分配空闲端口（实际端口回读见 `EgmServer.port`）。 |
| `path` | MCP 端点路径，默认 `/mcp`。 |
| `maxConcurrent` | 在途并发请求上限。 |
| `shutdownTimeoutMs` | 优雅关闭等待在途请求的超时（毫秒）。 |

方法：`addTool(vararg)` / `addTools(List)` / `build()`。`build()` / `start()` 集中校验端口、路径、
IP 字面量与并发 / 超时配置；非法装配抛 `EgmException`。

### 网络类型

- `EgmNetworkMode`：sealed，`Loopback` / `Selected(ips: List<String>)` / `All`；`wireName` 对齐
  `network.mode`。
- `EgmNetworkAddress(address, interfaceName, displayName, isLoopback)`：`endpoint(port, path)`
  拼接可访问端点 URL。
- `EgmNetworkInterface(name, displayName, addresses)`：一张网卡及其可选 IPv4 地址。
- `EgmNetworks`：`list()` / `loopback()` / `allAddresses()` / `validateIpLiteral(raw)` /
  `isSelectableAddress(...)`；只枚举 IPv4，跳过 down / 回环 / 未指定 / 链路本地 / 组播 / 广播，
  保留 Wi-Fi / 蜂窝 / VPN / tun 等虚拟接口地址；枚举异常返回空列表。

### 令牌与状态

- `EgmToken`：`generate()` 生成 `egm_` + Base64Url(32B 无 padding)；`mask(token)` 展示脱敏。
- `EgmStatus(addr, port, addrs, mode, path, running, tools, raw)`；`EgmStatus.fromJson(String)`。
  `raw` 保留原始状态 JSON 串，便于取未建模字段。
- `EgmException(message, cause?)`：native 创建 / 启动失败、句柄无效、配置非法、工具重名等运行时错误。

### 注解

- `@EgmTool`：`name`（留空取方法名）、`title`、`description`、`readOnly` / `destructive` /
  `idempotent` / `openWorld`（映射为 annotations）。
- `@EgmToolParam`：`description`、`required`（必填覆盖）。

## 5. 工具返回值到 `CallToolResult` 的映射

| Kotlin 返回值 | 映射结果 |
| --- | --- |
| `Map` | `CallToolResult::structured`（content JSON + structuredContent）。 |
| `String` | 文本成功结果。 |
| 其他标量 / 列表 | 文本成功结果。 |
| `Unit` / `null` | 空 content。 |
| Kotlin 异常 | `isError = true` 文本结果；JNI 不 crash。 |

入参 Schema 由参数类型推导：`String` → string；`Int` / `Long` → integer；`Double` / `Float` /
`Number` → number；`Boolean` → boolean；`List<*>` → array；`Map<*,*>` → object；其他类型透传。
非空且无默认值参数为必填；可空类型 / 带默认值参数自动可选，`@EgmToolParam(required = …)` 可覆盖。

## 6. JNI 契约

- 跨边界仅交换 UTF-8 JSON 字符串与不透明 `jlong` 句柄；无宿主对象引用泄漏到 native。
- 导出符号：`Java_com_elegantgeek_egm_EgmNative_{create, registerTool, start, stop, status, destroy}`。
- 工具回调在 tokio 工作线程触发；native 线程以 daemon 方式附着 JVM，退出自动 detach。
- Kotlin 侧异常被捕获并清除 pending exception 后转为错误结果，不允许 panic / Java 异常跨 FFI 逃逸。

## 7. 线程与限制

- **`start()` / `stop()` / `destroy()` 为阻塞调用**：等待就绪 / 关闭 / 释放完成，不得在 Android 主线程
  调用，应放后台线程或 IO 协程，结果回主线程刷新 UI。
- 工具方法可能在工作线程被并发回调，实现必须线程安全；需切主线程由实现自行派发。
- 不支持 `suspend` 函数与 `vararg` 参数；类型不匹配由 `EgmException` 包装上抛。
- 数据类 / 自定义对象未做结构化 Schema 映射，请用 `Map` / `List` / 原始类型。
- 前台保活服务、通知渠道由宿主 App 按需实现；SDK 不内置前台服务。
- 0.4.0 尚未在真机实测，详见 [`SPEC.md`](SPEC.md) §8。

## 8. 宿主嵌入

由宿主 App 在自身进程装配并启动服务；多进程 App 只在需要暴露 MCP 服务的进程启动一次。`start()` /
`stop()` / `destroy()` 等阻塞调用放后台线程或 IO 协程，退出前调用 `destroy()`。SDK 不绑定特定
部署场景，也不提供进程判定、单例持有或保活辅助类型。
