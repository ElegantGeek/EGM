# Android 层（Kotlin AAR）说明

> 包 `com.elegantgeek.egm`，AAR 坐标 `com.elegantgeek.egm:egm:0.5.3`。本文描述对外公共 API、
> 引用方式与 JNI 契约。内部类型（`EgmNative` / 回调 / 注册表实现 / Base64 工具）不对外暴露。
> SDK 为纯 SDK：**无任何 UI / Compose 组件**，启停与地址选择界面由宿主自行实现。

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
    implementation("com.elegantgeek.egm:egm:0.5.3")
}

// 或直接引用本地 AAR
dependencies {
    implementation(files("libs/egm-0.5.3.aar"))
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
    // 默认即 Selected(listOf("127.0.0.1"))；只绑勾选 IPv4，不自动叠加 127.0.0.1
    networkMode = EgmNetworkMode.Selected(listOf("127.0.0.1"))
    // 或 All：只绑 0.0.0.0，忽略选择列表（宿主隐藏地址选择行）
    token = "egm_local_token"
    addTool(MyTools())
}.build()

server.start()   // 阻塞至监听就绪，必须在后台线程调用
val prompt = EgmClientPrompt.build(server) // 极简提示词：固定头 + 端点 + 单独一行端口 + Authorization
// 退出前：server.destroy()
```

## 4. 公共 API

### `EgmServer`

门面类。只读属性：`isRunning` / `bearerToken` / `port` / `addr` / `addrs` / `path` /
`networkMode`。方法：`start()` / `stop()` / `status()` / `destroy()`，并实现 `AutoCloseable`
（`close()` 等价 `stop()`）。

- `start()`：启动前重新执行与 `build()` 相同的完整参数校验；扫描工具、创建 native 实例、注册工具并启动监听；重复调用不重复启动；任一环节（含状态解析）失败都会销毁已创建
  句柄并抛 `EgmException`。
- `stop()`：停止服务并释放端口；未启动时静默返回，线程安全、幂等。
- `destroy()`：先 `stop()`，再释放 native 句柄与全局引用；幂等。
- 启停控制面仅此一组 API；SDK 不提供 UI 组件。Token 保持 `token` 配置、空白自动生成 `egm_…`、
  `bearerToken` 读取以及 `EgmToken.generate()` / `mask()`。

### `EgmServer.Builder`

| 属性 | 说明 |
| --- | --- |
| `name` | MCP 实现名称（`serverInfo.name`），默认 `egm-android`。 |
| `version` | MCP 实现版本（`serverInfo.version`），默认 `0.5.3`。 |
| `instructions` | 发给客户端的使用说明，可空。 |
| `token` | 静态 Bearer token；留空则启动时自动生成 `egm_` + Base64Url(32B)。强制 Bearer，不允许匿名。 |
| `networkMode` | `EgmNetworkMode`，默认 `Selected(listOf("127.0.0.1"))`。 |
| `port` | 绑定端口；`0` = 系统分配空闲端口（实际端口回读见 `EgmServer.port`）。 |
| `path` | MCP 端点路径，默认 `/mcp`。 |
| `taskEnabled` | 是否启用 Tasks 扩展（默认关闭）。 |
| `maxConcurrent` | 在途并发请求上限。 |
| `shutdownTimeoutMs` | 优雅关闭等待在途请求的超时（毫秒）。 |

方法：`addTool(vararg)` / `addTools(List)` / `build()`。`build()` / `start()` 使用同一套校验端口、路径、
IP 字面量与并发 / 超时配置（`build()` 后字段仍可变，`start()` 会再次校验）；`Selected` 空列表、非法 IP 均抛 `EgmException`。

### 网络类型

- `EgmNetworkMode`：sealed，只保留两种模式：
  - `Selected(ips: List<String>)`：只监听勾选 IPv4 地址（去重，不自动叠加 `127.0.0.1`）；
    `127.0.0.1` 是可选列表中的普通选项；`ips` 必须非空且均为合法 IPv4 字面量。
  - `All`：只监听 `0.0.0.0`，忽略并清空选择列表；宿主可隐藏地址选择列表行，SDK 无 UI。
  - `wireName` 对齐 `network.mode`（只输出 `selected` / `all`）。
- `EgmNetworkAddress(address, interfaceName, displayName, isLoopback)`：`endpoint(port, path)`
  拼接可访问端点 URL；`isLoopback` 仅作展示标记。
- `EgmNetworkInterface(name, displayName, addresses)`：一张网卡及其可选 IPv4 地址。
- `EgmNetworks`：统一入口 `list()` 返回全部可选 IPv4 地址（含本机 `127.0.0.1`，按地址去重、
  不重复；枚举异常时至少返回 `127.0.0.1`），`validateIpLiteral(raw)` 做严格 IPv4 校验；
  不再提供 `loopback()` / `allAddresses()` 独立入口。只枚举 IPv4，跳过 down / 未指定 / 链路本地 /
  组播 / 广播，保留 `127.0.0.1` 与 Wi-Fi / 蜂窝 / VPN / tun 等虚拟接口地址。

### 极简 AI 接入提示词：`EgmClientPrompt`

纯 SDK 文本模板，无 UI、无 Compose，也不发起网络访问；只输出固定头、端点、单独一行端口与 Authorization 四部分：

- `EgmClientPrompt.HEADER`：固定首行 `请帮我配置这个 MCP 服务（Streamable HTTP）：`。
- `EgmClientPrompt.build(server: EgmServer): String`：直接使用运行中服务器的实际 `status().addrs`
  （仅当 `addrs` 为空时由 `addr` / `port` 兜底）；服务器未启动 / 状态为空抛 `EgmException`。
- `EgmClientPrompt.build(mode, addrs, port, path, token): String`：保留签名兼容，不按 `mode`
  做任何分支，仅严格按 `addrs` 输出去重、保序的端点；`Selected` 只出现勾选 IP，`All` 原样出现
  `0.0.0.0`，不过滤、不生成占位、不出现其它 IP。
- 输出格式：固定头 → 端点 → 单独一行 `端口：<port>` → `Authorization: Bearer <token>`。
  单个端点写 `端点：http://<addr>:<port><path>`；多个端点先写 `端点：` 再逐行列出每个 URL；
  端点 URL 内保留端口。`端口：<port>` 无论单 / 多端点、`Selected` / `All` 都恰好出现一次，
  是整个提示词唯一端口行。不输出网络模式、可达性、占位替换、路径 / 请求头块、
  `Content-Type`、`Accept` 或协议步骤等任何额外文字。
- 不提供 JSON 配置模板或其它模板。

示例（`All`，固定 4 行）：

```text
请帮我配置这个 MCP 服务（Streamable HTTP）：
端点：http://0.0.0.0:41227/mcp
端口：41227
Authorization: Bearer egm_all_token
```

### 令牌与状态

- `EgmToken`：`generate()` 生成 `egm_` + Base64Url(32B 无 padding)；`mask(token)` 展示脱敏。
- `EgmStatus(addr, port, addrs, mode, path, running, tools, raw)`；`EgmStatus.fromJson(String)` 兼容运行态 `status:"running"`（0.5.3 同时输出 `running:true`）与 JNI 未运行 `running:false`；
  `mode` 只上报 `selected` / `all`；`addrs` 只含实际绑定的纯 IPv4 `ip:port`（`Selected` 仅勾选
  地址，`All` 仅 `0.0.0.0`）。`raw` 保留原始状态 JSON 串，便于取未建模字段。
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
  调用，应放后台线程或 IO 协程，结果回主线程刷新 UI（UI 由宿主自行实现）。
- 工具方法可能在工作线程被并发回调，实现必须线程安全；需切主线程由实现自行派发。
- 不支持 `suspend` 函数与 `vararg` 参数；类型不匹配由 `EgmException` 包装上抛。
- 数据类 / 自定义对象未做结构化 Schema 映射，请用 `Map` / `List` / 原始类型。
- 前台保活服务、通知渠道由宿主 App 按需实现；SDK 不内置前台服务。
- AAR `proguard.txt` 已保留公共类 `EgmClientPrompt`（`-keep class com.elegantgeek.egm.EgmClientPrompt { public *; }`），避免宿主 R8 裁剪极简提示词 API。
- 0.5.3 尚未在真机实测，详见 [`SPEC.md`](SPEC.md) §8。

## 8. 宿主嵌入

由宿主 App 在自身进程装配并启动服务；多进程 App 只在需要暴露 MCP 服务的进程启动一次。`start()` /
`stop()` / `destroy()` 等阻塞调用放后台线程或 IO 协程，退出前调用 `destroy()`。SDK 不绑定特定
部署场景，也不提供进程判定、单例持有或保活辅助类型。

迁移：0.4.0 的 `EgmNetworkMode.Loopback` 改为默认 `EgmNetworkMode.Selected(listOf("127.0.0.1"))`；
JSON 迁移与 Host 策略见 [`NETWORK-ACCESS.md`](NETWORK-ACCESS.md)。