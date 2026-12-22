# EGM Android SDK（`com.elegantgeek.egm:egm`）

EGM 是面向 Android 的通用 MCP SDK。本模块是 Kotlin 宿主门面 AAR：反射扫描宿主工具方法，经 JNI 单桥（`egm-jni` → `egm-core`）拉起本地 Streamable HTTP MCP 服务。

## 引用方式

### 本地 maven（仓库内默认）

`android/settings.gradle.kts` 已包含：

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("${rootProject.projectDir}/maven") }
    }
}
```

依赖：

```kotlin
dependencies {
    implementation("com.elegantgeek.egm:egm:0.1.0")
}
```

### 直接引用 AAR

```kotlin
dependencies {
    implementation(files("libs/egm-0.1.0.aar"))
}
```

**基线要求**：minSdk 24；compileSdk 35；JVM 17 编译；ABI 内含 `arm64-v8a`（`armeabi-v7a`/`x86_64` 可选，按需在 `build-rust.sh` 的 `ABIS` 追加）。

> **权限**：本地 HTTP 服务需创建/绑定 socket，宿主 App 必须（或经 AAR 清单合并）声明 `<uses-permission android:name="android.permission.INTERNET" />`；缺权限时 bind 直接 `EPERM (os error 1)`，报 `start failed: … Operation not permitted`。SDK 库清单已默认合并 INTERNET，无需宿主重复声明。

## 最小接入示例

```kotlin
class MyTools {
    @EgmTool(name = "note_add", description = "写一条备忘", readOnly = false)
    fun addNote(text: String): Map<String, Any?> = mapOf("saved" to text)
}

val server = EgmServer.Builder().apply {
    name = "my-app-mcp"
    version = "1.0.0"
    token = "dev-token"          // 留空且非匿名时自动生成高熵 token
    addTool(MyTools())
}.build()

server.start()                   // 阻塞至监听就绪
println("${server.addr}:${server.port}  token=${server.bearerToken}")
// 退出前：server.destroy()
```

## `@EgmTool` 与 Schema 推导

- 方法级注解 `@EgmTool`：`name`（留空取方法名）、`title`、`description` 与提示位 `readOnly/destructive/idempotent/openWorld`，映射为工具 annotations。
- 参数级注解 `@EgmToolParam`：`description`、`required` 覆盖。
- 入参 JSON Schema 由参数类型推导：

| Kotlin 类型 | Schema type |
| --- | --- |
| `String` | `string` |
| `Int` / `Long`（含包装类型） | `integer` |
| `Double` / `Float` / `Number` | `number` |
| `Boolean` | `boolean` |
| `List<*>` | `array`（`items: {}`） |
| `Map<*, *>` | `object` |
| 其他 | 无 type（透传） |

- `required`：Kotlin 非空且无默认值参数；可空类型 / 带默认值参数自动可选，`@EgmToolParam(required = …)` 可显式覆盖。
- 结构化 Schema 映射仅覆盖 `List<*>`（array）与 `Map<*,*>`（object）；其他集合实现类（`ArrayList`/`LinkedList`/`Array` 等）按透传处理，不单独推导 type。
- 返回值序列化：`Map` / `List` → 对象/数组；`String` / `Number` / `Boolean` → 对应 JSON 标量；`Unit` / `null` → `null`；其他类型 `toString()` 后作为字符串载荷。

## 线程与错误约定

- **`start()/stop()/destroy()` 为阻塞调用**：会等待监听就绪 / 关闭 / 释放完成，**不得在 Android 主线程调用**，应放后台线程或 IO 协程，结果回主线程刷新 UI。
- 工具方法可能在 tokio 工作线程被并发回调，实现必须线程安全；需切主线程由实现自行派发。
- 工具内抛异常：JNI 捕获为 L2 `INTERNAL` 错误信封，**不会** JNI crash；异常信息经错误信封回传。
- `start/stop/destroy` 线程安全且幂等；`stop()` 释放端口，`destroy()` 额外释放 native 句柄与全局引用。
- 返回值中的 `Throwable` / 自定义对象按 `toString()` 字符串载荷返回；需要结构化错误请走抛异常路径（由错误信封承载）。
- 跨边界仅 UTF-8 JSON 字符串 + 不透明句柄，无宿主对象引用泄漏到 native。

## 已知限制（M3）

- 数据类 / 自定义对象入参出参未做结构化 Schema 映射，请用 `Map` / `List` / 原始类型。
- 工具方法仅支持普通阻塞方法；**suspend 函数、vararg 参数在扫描期即报错**。支持的形参类型：`String`、`Int`/`Long`、`Double`/`Float`/`Number`、`Boolean`、`List<*>`、`Map<*, *>`。
- 本期 ABI 仅出 `arm64-v8a`；其他架构需在 `build-rust.sh` 的 `ABIS` 追加并交叉编译对应 `.so`。
- 前台保活服务、通知渠道由宿主 App 按需实现；本版本未内置 `EgmForegroundService`。
- 工具描述变更后需重启服务生效（无 `tools/list_changed` 推送）。
