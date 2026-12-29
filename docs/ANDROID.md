# Android 层（Kotlin AAR）说明

> 包 `com.elegantgeek.egm`，AAR 坐标 `com.elegantgeek.egm:egm:0.8.0`。本文描述对外公共 API、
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
    implementation("com.elegantgeek.egm:egm:0.8.0")
}

// 或直接引用本地 AAR
dependencies {
    implementation(files("libs/egm-0.8.0.aar"))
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
    // 默认即 listOf("127.0.0.1")；只绑勾选 IPv4，不自动叠加 127.0.0.1
    bindAddresses = mutableListOf("127.0.0.1")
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
`bindAddresses`。方法：`start()` / `stop()` / `status()` / `destroy()`，并实现 `AutoCloseable`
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
| `version` | MCP 实现版本（`serverInfo.version`），默认 `0.8.0`。 |
| `instructions` | 发给客户端的使用说明，可空。 |
| `token` | 静态 Bearer token；留空则启动时自动生成 `egm_` + Base64Url(32B)。强制 Bearer，不允许匿名。 |
| `bindAddresses` | 要绑定的具体 IPv4 地址列表（`MutableList<String>`），默认 `mutableListOf("127.0.0.1")` 仅是初始 / 未配置默认（不是清空后的回填值）；多选、去重、保持顺序（去重与校验在 `build()`/`start()`/配置序列化阶段生效），不自动叠加回环。 |
| `port` | 绑定端口；`0` = 系统分配空闲端口（实际端口回读见 `EgmServer.port`）。 |
| `path` | MCP 端点路径，默认 `/mcp`。 |
| `taskEnabled` | 是否启用 Tasks 扩展（默认关闭）。 |
| `maxConcurrent` | 在途并发请求上限。 |
| `shutdownTimeoutMs` | 优雅关闭等待在途请求的超时（毫秒）。 |

方法：`addTool(vararg)` / `addTools(List)` / `build()`。`build()` / `start()` / `buildConfigJson()`
与内部 `validate()` 统一复用 `EgmNetworks.validateBindAddresses(...)` 校验地址列表（端口、路径、并发 /
超时另按 Builder 规则校验；`build()` 后字段仍可变，`start()` 会再次校验）；空列表、`0.0.0.0`、
IPv6、主机名、链路本地 / 组播 / 广播等非法项均抛 `EgmException`（消息含 `builder.bindAddresses`），
四处报错文案与行为一致。

### 网络类型

- `bindAddresses`：Builder 与门面只读属性均为具体 IPv4 地址列表（`List<String>` /
  `MutableList<String>`）；只读属性返回配置的原始输入（保留顺序与重复项，不去重）。
  实际监听只绑定列出的地址（生效时按输入顺序去重、保序，不自动叠加 `127.0.0.1`）；
  `127.0.0.1` 是可选列表中的普通选项；列表必须非空且每项均为合法 IPv4 字面量。
  校验拒绝 `0.0.0.0`、IPv6（`::1`、`fe80::1`、`2001:db8::1`）、方括号（`[::1]`）、主机名
  （`localhost`、`example.com`）、非法 IPv4、链路本地 `169.254.0.0/16`、组播 `224.0.0.0/4`、
  广播 `255.255.255.255`。
- `EgmNetworkAddress(address, interfaceName, displayName)`：单个可选 IPv4 地址；`endpoint(port, path)`
  拼接可访问端点 URL。`127.0.0.1` 只是列表里的普通一项，与其它地址同构，无回环专用字段 / 开关 / 入口。
- `EgmNetworkInterface(name, displayName, addresses)`：一张网卡及其可选 IPv4 地址（`EgmNetworks.list()`
  按网卡分组返回）。
- `EgmNetworks`：统一入口 `list()` 返回全部可选 IPv4 地址（按网卡分组；含本机 `127.0.0.1`，
  全局按地址去重、不重复；枚举异常时至少返回含 `127.0.0.1` 的安全列表），`validateIpLiteral(raw)`
  做严格 IPv4 校验；不再提供 `loopback()` / `allAddresses()` 独立入口。宿主自行把 `list()` 展平成
  单一多选列表并实现全选 / 清空等列表操作；SDK 不提供 UI，也不提供单独的 `127.0.0.1` 回环开关或
  专用 API。只枚举 IPv4，跳过 down / 未指定 / 链路本地 / 组播 / 广播，保留 `127.0.0.1` 与
  Wi-Fi / 蜂窝 / VPN / tun 等虚拟接口地址。
- `EgmNetworks.validateBindAddresses(raw: List<String>): List<String>`：保存前校验一组待绑定 IPv4；
  逐项调用 `validateIpLiteral`，返回规范化 IPv4 列表（去重、保序）；空列表抛 `EgmException`，文案与
  Builder 一致：`builder.bindAddresses 不能为空：至少需要一个具体 IPv4 地址，实际 [...]`；`0.0.0.0` /
  IPv6 / 方括号 / 主机名 / 链路本地 / 组播 / 广播 / 非法 IPv4 等非法项透传 `validateIpLiteral` 的
  明确错误。供宿主保存配置前校验 / 弹窗提示使用；SDK 不提供 UI、保存按钮或弹窗。

**宿主接入契约（SDK 不提供 UI）**：

- 地址选择为单一多选 IPv4 列表；`127.0.0.1` 只是列表里的普通一项，无回环专用字段 / 开关 / 入口 / 标记。
- `bindAddresses` 默认 `["127.0.0.1"]` 仅是初始 / 未配置默认，不是清空后的回填值；清空 = 0 项（真正的
  空列表），不得伪清空或自动补回 `127.0.0.1`；空列表保存必须失败（`validateBindAddresses` / `build()` /
  `start()` 报错并阻止保存 / 重启）。
- 宿主应提供保存按钮（未保存不生效）与空选保存错误弹窗；全选 / 清空是宿主对同一列表的操作。SDK 只提供
  `EgmNetworks.list()` + `validateBindAddresses(...)` 做选择与保存前校验，不提供任何 UI / 保存按钮 / 弹窗。

### 极简 AI 接入提示词：`EgmClientPrompt`

纯 SDK 文本模板，无 UI、无 Compose，也不发起网络访问；只输出固定头、端点、单独一行端口与 Authorization 四部分：

- `EgmClientPrompt.HEADER`：固定首行 `请帮我配置这个 MCP 服务（Streamable HTTP）：`。
- `EgmClientPrompt.build(server: EgmServer): String`：直接使用运行中服务器的实际 `status().addrs`
  （仅当 `addrs` 为空时由 `addr` / `port` 兜底）；服务器未启动 / 状态为空抛 `EgmException`。
- `EgmClientPrompt.build(addrs: List<String>, port: Int, path: String, token: String): String`：
  纯函数版本，严格按 `addrs` 输出去重、保序的端点；`0.0.0.0` 条目被防御性过滤，绝不进入输出，
  不生成占位、不出现其它 IP。
- 输出格式：固定头 → 端点 → 单独一行 `端口：<port>` → `Authorization: Bearer <token>`。
  单个端点写 `端点：http://<addr>:<port><path>`；多个端点先写 `端点：` 再逐行列出每个 URL；
  端点 URL 内保留端口。`端口：<port>` 无论单 / 多端点都恰好出现一次，是整个提示词唯一端口行。
  不输出网络模式、可达性、占位替换、路径 / 请求头块、`Content-Type`、`Accept` 或协议步骤等任何额外文字。
- 不提供 JSON 配置模板或其它模板。

示例（绑定局域网地址，固定 4 行）：

```text
请帮我配置这个 MCP 服务（Streamable HTTP）：
端点：http://192.168.1.5:41227/mcp
端口：41227
Authorization: Bearer egm_local_token
```

### 令牌与状态

- `EgmToken`：`generate()` 生成 `egm_` + Base64Url(32B 无 padding)；`mask(token)` 展示脱敏。
- `EgmStatus(addr, port, addrs, path, running, tools, raw)`；`EgmStatus.fromJson(String)` 兼容运行态 `status:"running"`（运行态同时输出 `running:true`）与 JNI 未运行 `running:false`；
  `addrs` 只含实际绑定的具体 IPv4 `ip:port`（绝不出现 `0.0.0.0`），`addr` 为首个绑定地址的
  IPv4 便利字段。`raw` 保留原始状态 JSON 串，便于取未建模字段。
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
- 真机连通与强制 token 真机链路以实测为准，详见 [`SPEC.md`](SPEC.md) §8。

## 8. 宿主嵌入

由宿主 App 在自身进程装配并启动服务；多进程 App 只在需要暴露 MCP 服务的进程启动一次。`start()` /
`stop()` / `destroy()` 等阻塞调用放后台线程或 IO 协程，退出前调用 `destroy()`。SDK 不绑定特定
部署场景，也不提供进程判定、单例持有或保活辅助类型。

迁移：0.6.0 已移除 `EgmNetworkMode`（含 `Selected` / `All`）与 `networkMode` 字段，网络配置统一为
`bindAddresses` 具体 IPv4 列表；旧 JSON `network.mode` / `network.selectedIps` / `bind.address=0.0.0.0`
均报 0.6.0 迁移错误，见 [`NETWORK-ACCESS.md`](NETWORK-ACCESS.md)。