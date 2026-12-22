# M3 — Android 层：JNI 单桥 + Kotlin AAR + Demo App

> 里程碑：M3 Android JNI/AAR（SPEC §16.2）。边界：`egm-jni/**`、`android/**`、`docs/evidence/m3/**`。
> 不改 `egm-core/**`、`egm-middleware/**`、`egm-host/**`、`examples/**`、根 `Cargo.toml`、`docs/SPEC.md`、`docs/INTERFACES.md`。

## 1. 模块结构

```
EGM/
├── egm-jni/                      # Rust cdylib（JNI 单桥）
│   ├── Cargo.toml                # cdylib + rlib，name=egm_jni
│   ├── README.md                 # 符号/线程/错误规则
│   └── src/lib.rs                # 6 个 JNI 导出 + 句柄表 + tokio 工作线程
└── android/
    ├── settings.gradle.kts       # 模块 :egm / :demo，本地 maven 仓库
    ├── build.gradle.kts          # 根：AGP 8.13.1 + Kotlin 2.4.20
    ├── build-rust.sh             # host debug + NDK 交叉编译 .so 归 jniLibs
    ├── maven/                    # 本地 maven 发布产物（AAR + POM）
    ├── egm/                      # Kotlin SDK 库（AAR）
    │   ├── README.md             # 面向接入方的使用说明
    │   ├── consumer-rules.pro    # 保留注解/公共 API 的混淆规则
    │   └── src/main/kotlin/com/elegantgeek/egm/
    │       ├── EgmTool.kt         # @EgmTool / @EgmToolParam
    │       ├── EgmNative.kt       # internal external 声明（6 符号）
    │       ├── EgmToolCallback.kt # JNI→Kotlin 回调接口
    │       ├── ToolRegistry.kt    # 反射扫描 + 描述符生成 + 入参分发/出参序列化
    │       ├── EgmServer.kt       # 门面：Builder / start / stop / status / destroy
    │       ├── EgmStatus.kt       # 状态数据类
    │       ├── EgmException.kt
    │       ├── RegistryCallback.kt
    │       └── Base64Url.kt       # 无依赖 base64url（自动 token）
    └── demo/                     # 验证用例 App（非产品主体）
        └── src/main/.../demo/    # DemoTools（echo/add/failing）+ MainActivity
```

## 2. 构建命令

环境：JDK 17、Android SDK（platforms android-35、build-tools 35.0.0）、NDK r27c、cargo-ndk 3.5.1。

### 2.1 Rust（host 冒烟 + Android 交叉编译）

```bash
# host x86_64 cdylib（JVM 冒烟加载，不进 AAR）
cargo build -p egm-jni

# Android ABI（基线至少 arm64-v8a；其余 ABI 见 §6 注）
cargo ndk -t arm64-v8a --release build -p egm-jni

# 一键：编 host + NDK，并把 .so 归到 android/egm/src/main/jniLibs/<abi>/
cd android && ./build-rust.sh
# 可选：ABIS="arm64-v8a" ./build-rust.sh
```

### 2.2 Gradle（AAR / APK / 单测）

```bash
cd android
./gradlew :egm:assembleRelease          # 产出 egm/build/outputs/aar/egm-release.aar
./gradlew :egm:assembleDebug            # debug AAR
./gradlew :demo:assembleDebug           # 产出 demo/build/outputs/apk/debug/demo-debug.apk
./gradlew :egm:testDebugUnitTest       # JVM 宿主冒烟（加载 host .so）
./gradlew :egm:publishReleasePublicationToMavenRepository   # 发布本地 maven
```

## 3. 引用方式（接入方）

### 3.1 仓库与坐标

本地 maven 仓库目录 `android/maven`，坐标：

- groupId：`com.elegantgeek.egm`
- artifactId：`egm`
- version：`0.1.0`

```kotlin
// settings.gradle.kts → dependencyResolutionManagement.repositories
// 本仓库内仓库目录为 android/maven；外部工程按实际拷贝位置填写绝对/相对路径
maven { url = uri("${rootProject.projectDir}/maven") }

// 模块依赖
dependencies {
    implementation("com.elegantgeek.egm:egm:0.1.0")
}
```

直接引用 AAR：

```kotlin
dependencies {
    implementation(files("libs/egm-0.1.0.aar"))
}
```

**基线要求**：minSdk 24；compileSdk 35；JVM 17 编译；ABI 内含 `arm64-v8a`（其余 ABI 可选，见 §6 注）。运行时依赖 `kotlin-reflect:2.4.20`（POM 已声明为 `api` scope）。

> **权限坑（必读）**：SDK 本地 HTTP 服务需在监听前创建/绑定 socket。宿主 App 必须（或经 AAR 清单合并）声明 `<uses-permission android:name="android.permission.INTERNET" />`；缺该权限时 bind 直接返回 `EPERM (os error 1)`，表现为 `start failed: egm server start failed: Operation not permitted`。库清单已默认合并 INTERNET，宿主无需重复声明。

### 3.2 最小接入示例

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

## 4. `@EgmTool` 与 Schema 推导

- 方法级 `@EgmTool`：`name`（留空取方法名）、`title`、`description`、提示位 `readOnly/destructive/idempotent/openWorld` → 工具 annotations。
- 参数级 `@EgmToolParam`：`description`、`required` 覆盖。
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

- `required`：Kotlin 非空且无默认值参数；可空 / 带默认值参数自动可选，`@EgmToolParam(required = …)` 显式覆盖。
- 返回值序列化：`Map`/`List` → 对象/数组；`String`/`Number`/`Boolean` → JSON 标量；`Unit`/`null` → `null`；其余 `toString()` 作为字符串载荷。

## 5. JNI 契约与线程 / 错误规则

### 5.1 导出符号（INTERFACES §4）

`Java_com_elegantgeek_egm_EgmNative_{create,registerTool,start,stop,status,destroy}`，对应 Kotlin `com.elegantgeek.egm.EgmNative`。

| 符号 | 入参 | 返回 | 语义 |
| --- | --- | --- | --- |
| `create` | `configJson: String`, `callback: EgmToolCallback` | `Long` 句柄（>0）；失败 0 并抛 `RuntimeException` | 解析配置、持有 JVM 全局引用，构造内核 builder |
| `registerTool` | `handle: Long`, `descriptorJson: String` | 无 | 登记宿主工具；须在 `start` 前 |
| `start` | `handle: Long` | 无 | 起专用 tokio runtime 线程，阻塞至监听就绪；失败抛异常 |
| `stop` | `handle: Long` | 无 | 优雅关闭、等待线程退出、释放端口 |
| `status` | `handle: Long` | `String`（JSON） | 实际 addr/port/status/tools 等 |
| `destroy` | `handle: Long` | 无 | 先 stop，再释放句柄与全局引用；幂等防 double-destroy |

### 5.2 规则

- 跨边界仅 UTF-8 JSON 字符串 + 不透明 `jlong` 句柄；无宿主对象引用泄漏到 native。
- 工具回调在 tokio 工作线程触发；native 线程以 daemon 附着 JVM，退出自动 detach。宿主实现必须线程安全，需切主线程由实现自行派发。
- Kotlin 异常被捕获（pending exception 清除）转为 `Err(String)`，内核包装为 L2 `INTERNAL` 信封；不允许 panic / Java 异常跨 FFI 逃逸。所有 FFI 入口 `catch_unwind`。
- **CheckJNI 顺序约束**：拿到 pending 异常后必须先 `exception_clear()`，再调用任何其他 JNI 方法（`call_method`/`GetObjectClass`/`getMessage` 等）；带 pending exception 调 JNI 在 Android debuggable（CheckJNI 开启）下直接 abort。`exception_describe()` 为诊断打印，允许在 clear 之前调用。
- 句柄经存活集合校验；野句柄 / 重复 destroy 直接忽略。
- 回调返回：合法 JSON 原样作为 data 载荷；空串 → `null`；非 JSON 文本包装为 `{"text": "..."}`。

## 6. 冒烟实测结果

> 证据目录：`docs/evidence/m3/`。下表按实测回填；未测项如实标注“未实测”。

| 验证项 | 结果 | 证据 / 说明 |
| --- | --- | --- |
| JVM 宿主冒烟（initialize / tools/list / echo / add / failing 异常分支 / stop 端口释放） | ✅ 通过 | `docs/evidence/m3/jvm-smoke/`（`TEST-*.xml` failures=0；`01`–`05` 请求/响应落盘；`SMOKE-RESULT.md`） |
| 纯 JVM 反射分发回归（不经 JNI，含参数名 `text/a/b` 非 `arg0/arg1` 断言） | ✅ 通过 | `TEST-com.elegantgeek.egm.RegistryReflectionTest.xml` |
| arm64-v8a 交叉编译（`EM_AARCH64` 动态库，6 个 JNI 符号导出） | ✅ 通过 | `android/egm/src/main/jniLibs/arm64-v8a/libegm_jni.so`；`llvm-readelf -h` = ELF64 / AArch64 / DYN |
| AAR 打包（classes.jar + `jni/arm64-v8a/*.so` + AndroidManifest + consumer proguard） | ✅ 通过 | `egm/build/outputs/aar/egm-release.aar` |
| 本地 maven 产物（AAR + POM，含 kotlin-reflect api 依赖） | ✅ 通过 | `android/maven/com/elegantgeek/egm/egm/0.1.0/` |
| Demo APK 构建（含 arm64 .so） | ✅ 通过 | `demo/build/outputs/apk/debug/demo-debug.apk`，`lib/arm64-v8a/libegm_jni.so` |
| 真机安装 + 前台 UI 控件存在性 | ✅ 通过 | 一加 13 / Android 17，ABI arm64-v8a，经 EasyTier `127.0.0.1:25555`；三控件 `status_view` / `start_btn` / `stop_btn` 正常，UI 证据 `docs/evidence/m3/device-smoke/ui-after-relaunch.xml`（及 `.png`） |
| 真机交互式 HTTP 探测（initialize / tools/list / tools/call ×3） | ✅ 通过 | 修复后复测 `docs/evidence/m3/device-smoke-run3/`（5/5，均 HTTP 200 SSE）；首轮缺陷证据 `../device-smoke-run/`、中间轮次 `../device-smoke-run2/`，见 §6.2 |

> 注：`armeabi-v7a` / `x86_64` 未在 M3 出包；基线要求至少 `arm64-v8a`，其余 ABI 可在 `build-rust.sh` 的 `ABIS` 追加后按需交叉编译。

### 6.2 真机复测明细（`device-smoke-run3`，修复版 APK）

被测包：修复版 `demo-debug.apk`（21:34 构建，22,655,977 B，sha256 `d9a7c5eea89474f9f2e770526cb825edd762b62bbef83bbb20f7e32384bf7528`）；含 INTERNET 权限、`fitsSystemWindows` 布局、KParameter 参数名、CheckJNI pending-exception 顺序修复。

| # | 用例 | 状态 | 关键断言 |
| --- | --- | --- | --- |
| 01 | initialize | ✅ 200 | `protocolVersion 2025-11-25`；capabilities `logging/completions/prompts/resources/tools` 全；`serverInfo.name=egm-demo-app`，`version=0.1.0` |
| 02 | tools/list | ✅ 200 | 5 工具：`demo_add / demo_echo / demo_failing / egm_server_status / egm_audit_tail`；`demo_add` properties `a/b`（required `[a,b]`），`demo_echo` `text`；无 `arg0/arg1` |
| 03 | `demo_echo`（`text=hello-device`） | ✅ 200 | `ok:true`，`structuredContent.data.echo="hello-device"`，`isError:false` |
| 04 | `demo_add`（`a=1,b=2`） | ✅ 200 | `ok:true`，`structuredContent.data=3`，`isError:false` |
| 05 | `demo_failing`（必抛异常） | ✅ 200 | SSE 正常返回、未断连；`isError:true`，`error.code=INTERNAL`；message 含 `EgmException: tool 'demo_failing' failed: java.lang.IllegalStateException: demo_failing: 预期内的工具异常（错误路径验证）` |

真机证据轮次标注：`device-smoke-run/` = 修复前首轮（暴露 `arg0/arg1` 与 CheckJNI abort 两缺陷，`05` 为 `IncompleteRead` 0 字节）；`device-smoke-run2/` = 中间调试轮次：5 条全部 `RemoteDisconnected` / 0 字节，参数名是否已修本轮不可验证，结论以 run3 为准；`device-smoke-run3/` = 修复后复测通过。

**最终产物（第二轮复审修复后构建，2026-12-20 23:07）**：

| 产物 | 路径 | 大小（B） | sha256 |
| --- | --- | --- | --- |
| Release AAR | `android/egm/build/outputs/aar/egm-release.aar` | 2,662,674 | `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369` |
| 本地 maven AAR | `android/maven/com/elegantgeek/egm/egm/0.1.0/egm-0.1.0.aar` | 2,662,674 | 与 release AAR 一致（`c6dc0ee2…`） |
| Demo debug APK | `android/demo/build/outputs/apk/debug/demo-debug.apk` | 22,660,209 | `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd` |

APK badging 含 `uses-permission: name='android.permission.INTERNET'`，`native-code: 'arm64-v8a'`（仅 arm64）；AAR 清单合并同名权限；AAR/APK 内嵌 `jni/arm64-v8a/libegm_jni.so`（9,032,464 B，sha256 `9766ec0643ddb757b38ee10d6dce4b85e5a1222bb461e761499eb36d7c4b4f9a`，ELF64/AArch64/DYN，6 符号）。POM 坐标 `com.elegantgeek.egm:egm:0.1.0`，依赖 `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`（scope `api`），license Apache-2.0。

**JVM 单测**：`JvmSmokeTest` 1 + `RegistryReflectionTest` 11 = **12 用例，failures=0 / errors=0**；证据见 `docs/evidence/m3/jvm-smoke/`（TEST XML + `SMOKE-RESULT.md`）。

> **真机复测说明**：本轮新构建（APK `25ec9685…`）**尚未在真机复测**；`device-smoke-run3/` 的 5/5 通过证据对应 21:34 旧构建 APK `d9a7c5eea89474f9f2e770526cb825edd762b62bbef83bbb20f7e32384bf7528`。本轮 Android/Kotlin 改动经 JVM 单测与打包核对验证，真机协议复测需在新 APK 装机后另行执行。

### 6.1 真机缺陷根因与修复

| # | 现象 | 根因 | 修复 |
| --- | --- | --- | --- |
| ① | `tools/list` 参数名退化为 `arg0/arg1` | `ToolRegistry.buildParamSpecs` 取 Java 反射名 `p.name`，依赖 `-java-parameters`；demo 模块未开该编译选项，接入方也不应被强制要求。 | 参数名优先取 Kotlin 元数据 `KParameter.name`（`kp?.name ?: p.name`），Java 名仅兜底；demo `compilerOptions` 另加 `javaParameters = true` 双保险。反射回归测试断言 required 为 `text/a/b`，不含 `arg0/arg1`。 |
| ② | 调 `demo_failing` 时连接中断（IncompleteRead），真机 tombstone | CheckJNI abort：`take_pending_exception()` 在异常仍 pending 时调 `describe_throwable()`（内部 `call_method`→`GetObjectClass`）。Android debuggable 开 CheckJNI，带 pending exception 调 JNI 直接 abort 杀进程；host JVM 未开 CheckJNI 故 JVM 冒烟测不出来。 | 拿到 pending 异常后顺序改为：`exception_describe()`（诊断打印，clear 前唯一允许的 JNI 调用）→ `exception_clear()` → 再 `describe_throwable` 读消息。已审查全部 `exception_occurred()` 调用点，其余 JNI 调用均在 clear 之后。 |

> 界面适配：`activity_main.xml` 根布局保留 `android:fitsSystemWindows="true"`，避免 Android 15 edge-to-edge 遮挡 Start/Stop 按钮。

### 6.3 复核修复记录（独立审计 part-android）

| 项 | 问题 | 修复 | 验证方式 |
| --- | --- | --- | --- |
| B1 | JNI 回调接口/实现/注册表未进混淆保留规则，release R8 可改名 `onToolCall` 断回调 | `consumer-rules.pro` 保留 `EgmToolCallback` 接口、其实现类成员、`RegistryCallback`、`ToolRegistry` | AAR `proguard.txt` 解包核对含上述 4 条 keep |
| M1 | Builder 装配参数无校验（端口/host/path/token 互斥/数值范围） | `build()` 集中校验：`host` 非空、`port∈[0,65535]`、`path` 非空且以 `/` 开头、`token` 与 `allowAnonymous` 互斥、`maxConcurrent/shutdownTimeoutMs/auditRingSize` 正整数；失败抛 `EgmException` | `RegistryReflectionTest#builderValidationRejectsInvalidConfig` 覆盖 7 类非法配置，全绿 |
| M2 | 未识别 suspend/vararg；类型不匹配未包装即透传 | 扫描期拒绝 suspend 与 vararg；`coerce` 纳入 try/catch，类型不匹配包装 `EgmException("tool 'x' param 'y' expects <type> but got …", cause)` | `rejectSuspendFunction`、`rejectVarargParameter`、`typeMismatchIsWrappedAsEgmException` 三例断言（含 cause 透传） |
| M3 | `start()` 在 UI 线程阻塞约 5s，ANR 风险；文档未禁主线程 | demo 改为后台线程启动、`runOnUiThread` 刷新；停止走 `destroy()` 释放 native 句柄；`EgmServer` KDoc 与 README 标注阻塞调用、禁主线程 | 代码审查；demo `MainActivity` 线程模型核对 |
| M4 | 未声明 ABI 过滤，其他架构安装即 `UnsatisfiedLinkError` | `defaultConfig.ndk.abiFilters += "arm64-v8a"` | APK badging `native-code: 'arm64-v8a'` |
| M6 | POM 缺 `kotlin-stdlib`，纯 POM 解析依赖链不完整 | 依赖加 `api(kotlin-stdlib:2.4.20)`；POM 注入 stdlib + reflect 两项 | POM 解包核对两项 dependency、scope `api` |
| S1 | `bearerToken/port/addr` 跨线程可见性未保证 | 补 `@Volatile` | 代码审查 |
| S2 | 脚本默认三 ABI、cp 未判存在、NDK 路径硬编码 | `build-rust.sh` 默认 arm64-v8a（env 可覆盖）、cp 前判产物存在、NDK 路径优先 `ANDROID_NDK_HOME` 缺失报错 | 脚本执行通过，产物归档 |
| S3 | Throwable/自定义对象返回值边界未写清 | README 补「按字符串载荷返回，错误走抛异常」；suspend/vararg 不支持与支持形参类型入已知限制 | 文档核对 |
| S4 | 空 `proguard-rules.pro` 易被误改 | 补注释：规则全部走 `consumer-rules.pro` | 文件核对 |
| S5 | demo 停止只 `stop()` 不 `destroy()`，句柄延迟释放 | `stopServer()` 改为 `destroy()` | 代码审查 |

> 另：Rust 侧 `egm-jni` 句柄表改 `HashMap<jlong, Arc<Instance>>`、`call_kotlin` 用 `with_local_frame` 管理局部引用、create 先 config 后 global ref（M5，Core 代理在 Rust 侧修复）；本轮 `.so` 已据此重新交叉编译。

### 6.4 第二轮复审修复记录（换角度独立复审，B=0）

| 项 | 问题 | 修复 | 验证方式 |
| --- | --- | --- | --- |
| M-1 | `onDestroy()` 在主线程直接调阻塞 `server.destroy()`，违反「start/stop/destroy 禁主线程」约定，最坏接近 `shutdownTimeoutMs`，有 ANR 风险 | 销毁改后台线程执行；`onDestroy` 仅置位、捕获本地引用后清空字段 | 代码审查；`:demo:compileDebugKotlin` 通过 |
| M-2 | 启动后台线程与 Activity 销毁竞态：`server` 子线程写/主线程读；`onDestroy` 在 `start()` 返回前执行读到 null，native 实例无人 destroy 泄漏；销毁后 `runOnUiThread` 仍触 view | 新增 `@Volatile` `destroyed`/`starting` 状态位；启动线程 `start()` 完成后先查 `destroyed` 再回写 `server` 并刷 UI，已销毁则立即 destroy 刚创建的实例；`stopServer()` 与销毁路径互斥；UI 回调先查 `destroyed` 再碰 view；启动失败兜底释放已建实例 | 代码审查；JVM 单测全绿 |
| S-1 | `consumer-rules.pro` 的 `@EgmToolParam <parameters>;` 成员关键字非合法 ProGuard 规格 | 删除该无效条；参数注解随 `RuntimeVisibleParameterAnnotations` 保留 | AAR `proguard.txt` 解包核对无 `<parameters>` 条 |
| S-2 | R8 后 kotlin-reflect 可能读不到 `KParameter.name/isMarkedNullable/isOptional/isVararg` | 追加 `-keep class kotlin.Metadata { *; }` 并注释原因；注解/参数名 keepattributes 保留 | AAR `proguard.txt` 解包核对含 `kotlin.Metadata` keep |
| S-4 | 未知工具名抛 `IllegalArgumentException`；`coerce` Boolean 分支未做类型检查，与数值/字符串分支不一致 | 未知工具名改抛 `EgmException`；Boolean 分支非 Boolean 抛 `ClassCastException`，由 invoke 现有 catch 包装成带工具名/参数名/期望类型的 `EgmException`（cause 透传） | `unknownToolThrowsEgmException`、`booleanMismatchIsWrapped`、`listMismatchIsWrapped`、`mapMismatchIsWrapped` 四例断言 |
| S-5 | 集合结构化映射边界未写清 | README 补「仅 `List<*>`/`Map<*,*>` 推导 schema；`ArrayList/LinkedList/Array` 等其他集合实现类按透传处理」 | 文档核对 |
| S-6 | 缺重名拒绝、可空/默认值 required、未知工具名、Boolean/List/Map 类型不匹配的回归用例 | `RegistryReflectionTest` 新增 6 用例（重名拒绝、可空/可选不进 required、未知工具名、Boolean/List/Map 包装） | `RegistryReflectionTest` 11 用例 failures=0/errors=0 |
| M-D1 | §6.2 将 run2 记为「参数名已修，05 仍 RemoteDisconnected」，与 run2 `NOTE.md` 冲突 | 改为「5 条全部 `RemoteDisconnected` / 0 字节，参数名是否已修本轮不可验证，结论以 run3 为准」 | 与 `device-smoke-run2/NOTE.md` 口径对齐核对 |

> 另：Rust 侧第二轮小改（R-S3/R-S4/R-S5，`egm-core/src/{audit,handler,server}.rs`：bind_addr、关闭态不回载等）由 Core 代理完成，core 单测 12 / host 14 / middleware 22 合计 48 + 3 doctest，0 error/0 warning；本轮 arm64 `.so` 已据此重新交叉编译。

## 7. 已知限制 / 未完成项

- 数据类 / 自定义对象入参出参未做结构化 Schema 映射，暂用 `Map`/`List`/原始类型。
- 工具方法仅支持普通阻塞方法；**suspend 函数、vararg 参数在扫描期即报错**。支持形参类型：`String`、`Int`/`Long`、`Double`/`Float`/`Number`、`Boolean`、`List<*>`、`Map<*, *>`；其余集合实现类（`ArrayList`/`LinkedList`/`Array` 等）按透传处理，不单独推导 schema。
- 本期 ABI 仅出 `arm64-v8a`；`armeabi-v7a`/`x86_64` 未打包，其他架构需在 `build-rust.sh` 的 `ABIS` 追加并交叉编译。
- 前台保活服务、通知渠道由宿主 App 按需实现；本版本未内置 `EgmForegroundService`。
- 工具描述变更需重启服务生效（无 `tools/list_changed` 推送）。
- 本地 maven 仅发布 AAR + POM（`kotlin-stdlib` + `kotlin-reflect` 2.4.20，scope `api`），未生成 Gradle Module Metadata（`.module`）；接入方以 POM 解析即可。
- 其余见 SPEC §16.3 红线：未编译/未调通项标注“未实测”，不宣称已通过。

## 8. SDK 对外 API 面

### Kotlin（AAR，包 `com.elegantgeek.egm`）

| 成员 | 类型 | 说明 |
| --- | --- | --- |
| `@EgmTool` | 方法注解 | 工具名/标题/描述/提示位 |
| `@EgmToolParam` | 参数注解 | 参数描述/必填覆盖 |
| `EgmServer` | 门面类 | `start()/stop()/destroy()/close()/status()`；只读属性 `port/addr/bearerToken/isRunning` |
| `EgmServer.Builder` | 装配器 | 属性 `name/version/instructions/token/host/port/path/auditRingSize/auditPersistPath/allowAnonymous/taskEnabled/maxConcurrent/shutdownTimeoutMs`；方法 `addTool(vararg)/addTools(List)/build()` |
| `EgmStatus` | 数据类 | `addr/port/running/tools/raw`；companion `fromJson(String)` |
| `EgmException` | 异常 | `message/cause`，native/启动失败/句柄无效/工具重名等运行时错误 |
| `@EgmTool` | 方法注解 | `name/title/description/readOnly/destructive/idempotent/openWorld` |
| `@EgmToolParam` | 参数注解 | `description/required` |

> 内部类型（`EgmNative`/`EgmToolCallback`/`RegistryCallback`/`ToolRegistry`/`Base64Url`）不对外暴露；接入方仅依赖上表公共面。

### Rust（`egm-jni` crate）

- 导出 6 个 `Java_com_elegantgeek_egm_EgmNative_*` 符号；对内消费 `egm-core` 的 `EgmServerBuilder / ToolRegistration / ToolHandler / RunningServer`。
- 不对外暴露额外 Rust API；宿主经 JNI JSON 边界接入。
