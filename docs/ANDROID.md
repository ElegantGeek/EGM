# Android 层（Kotlin AAR）说明

> 包 `com.elegantgeek.egm`，AAR 坐标 `com.elegantgeek.egm:egm:0.9.0`。SDK 为纯 SDK：
> **无任何 UI / Compose 组件**，启停与地址选择界面由宿主自行实现。

## 1. 基线要求

- minSdk 24；compileSdk 35；JDK 17 编译；ABI 仅 `arm64-v8a`。
- AAR 清单已合并 `<uses-permission android:name="android.permission.INTERNET" />`；宿主无需重复声明。
- POM 依赖 `kotlin-stdlib` 与 `kotlin-reflect`（`api` scope，随 AAR 传递引入）。

## 2. 引用方式

```kotlin
dependencies {
    implementation("com.elegantgeek.egm:egm:0.9.0")
}

// 或直接引用本地 AAR
dependencies {
    implementation(files("libs/egm-0.9.0.aar"))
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
方法：`start()` / `stop()` / `status()` / `listTools()` / `destroy()`，并实现 `AutoCloseable`
（`close()` 等价 `stop()`）。

- `start()`：启动前重新执行完整参数校验；扫描工具、创建 native 实例、注册工具并启动监听；重复调用不重复启动；
  任一环节失败都会销毁句柄并抛 `EgmException`。
- `stop()` / `destroy()`：停止并释放端口 / native 句柄；线程安全、幂等。
- `status()`：最近一次状态快照；未启动为 null。
- `listTools(): List<EgmToolInfo>`：返回已登记工具的完整列表（按声明顺序）；只扫描 Builder 的工具持有类，
  不启动服务、不发起网络请求，未启动也可调用。

### `EgmServer.Builder`

| 属性 | 说明 |
| --- | --- |
| `name` | MCP 实现名称（`serverInfo.name`），默认 `egm-android`。 |
| `version` | MCP 实现版本（`serverInfo.version`），默认 `0.9.0`。 |
| `instructions` | 发给客户端的使用说明，可空。 |
| `token` | 静态 Bearer token；留空则启动时自动生成 `egm_` + Base64Url(32B)。强制 Bearer。 |
| `bindAddresses` | 待绑定的具体 IPv4 地址列表（`MutableList<String>`），默认 `mutableListOf("127.0.0.1")`；多选、去重、保持顺序（校验与去重在 `build()`/`start()`/序列化阶段生效）。 |
| `port` | 绑定端口；`0` = 系统分配空闲端口（实际端口回读 `EgmServer.port`）。 |
| `path` | MCP 端点路径，默认 `/mcp`。 |
| `taskEnabled` | 是否启用 Tasks 扩展（默认关闭）。 |
| `maxConcurrent` | 在途并发请求上限，默认 `16`。 |
| `shutdownTimeoutMs` | 优雅关闭等待在途请求的超时（毫秒），默认 `10000`。 |

方法：`addTool(vararg)` / `addTools(List)` / `listTools(): List<EgmToolInfo>` / `build()`。
`build()` / `start()` / `buildConfigJson()` 与内部 `validate()` 统一复用
`EgmNetworks.validateBindAddresses(...)` 校验地址列表。

### 工具列表类型 `EgmToolInfo`

`EgmToolInfo(name, title, description, inputSchema: Map<String, Any?>, readOnly, destructive, idempotent, openWorld)`：
对应 MCP `tools/list` 的 Tool 项（`title` 可空；`inputSchema` 由参数类型推导）。
`EgmServer.listTools()` 与 `EgmServer.Builder.listTools()` 均返回 `List<EgmToolInfo>`，
顺序为工具添加 / 方法声明顺序。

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
- `build(server)`：使用运行中服务器的实际 `status().addrs`（空时由 `addr`/`port` 兜底）；未启动抛 `EgmException`。
- `build(addrs, port, path, token)`：纯函数版本，按 `addrs` 去重保序输出；`0.0.0.0` 防御性过滤。
- 输出四段：固定头 → 端点 → 单独一行 `端口：<port>` → `Authorization: Bearer <token>`。
  单端点写 `端点：http://<addr>:<port><path>`；多端点先写 `端点：` 再逐行列出。端口行全局只出现一次。

### 令牌与状态

- `EgmToken.generate()`：`egm_` + Base64Url(32B 无 padding)；`EgmToken.mask(token)` 脱敏展示。
- `EgmStatus(addr, port, addrs, path, running, tools, raw)`：`tools` 为已注册工具名列表；`addrs` 为实际绑定的
  具体 IPv4 `ip:port`；`EgmStatus.fromJson(String)` 解析 native 状态 JSON。
- `EgmException(message, cause?)`：native 创建 / 启动失败、句柄无效、配置非法、工具重名等运行时错误。

### 注解

- `@EgmTool`：`name`、`title`、`description`、`readOnly`、`destructive`、`idempotent`、`openWorld`。
- `@EgmToolParam`：`description`、`required`。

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
- 导出符号：`Java_com_elegantgeek_egm_EgmNative_{create, registerTool, start, stop, status, destroy}`。
- 工具回调在 tokio 工作线程触发；Kotlin 异常转为错误结果，不跨 FFI 逃逸。

## 7. 线程与限制

- `start()` / `stop()` / `destroy()` 为阻塞调用，不得在 Android 主线程调用。
- 工具方法可能在工作线程被并发回调，实现必须线程安全。
- 不支持 `suspend` 函数与 `vararg` 参数。
- 数据类 / 自定义对象未做结构化 Schema 映射，请用 `Map` / `List` / 原始类型。
- SDK 不内置前台服务；AAR `proguard.txt` 保留公共 API（含 `EgmClientPrompt`、`EgmToolInfo`）。
- 真机连通与强制 token 真机链路以实测为准。

## 8. 宿主嵌入

宿主 App 在自身进程装配并启动服务；多进程 App 只在需要暴露 MCP 服务的进程启动一次。
SDK 不提供进程判定、单例持有或保活辅助类型。
