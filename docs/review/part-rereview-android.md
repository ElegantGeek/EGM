# EGM v0.1.0 第二轮独立复核 · Android/Kotlin 与打包产物复审报告

> 复核时间：2026-12-20（UTC+8）
> 复核方式：只读审计。未改任何源码/产物，未跑 adb、未触碰手机，未执行 gradle 构建；仅用 `unzip` / `readelf` / `nm` / `strings` / `sha256sum` 等只读工具核对磁盘产物。
> 项目根：`/home/user/Doubao/chats/38460822811982338/EGM/`
> 复审重点：第一轮修复是否真正闭环、是否引入新缺陷、是否还有遗漏的阻塞/应修级问题。
> 分级口径：**B 阻塞**（发布前必须处理）/ **M 应修**（本轮应修）/ **S 建议**（可选优化）/ **N 备注**（已核对，非问题）。

---

## 一、核对表

### A. Kotlin 源码正确性

| # | 核对项 | 结论 | 证据 / 备注 |
| --- | --- | --- | --- |
| A1 | Builder 校验是否误拒合法配置（port=0 随机端口、allowAnonymous 默认、path 默认） | ✅ 通过 | `port in 0..65535` 允许 0（`EgmServer.kt:209`），KDoc 注明 0=系统分配空闲端口；JVM 冒烟以默认 port=0 启动并回读实际端口通过。`allowAnonymous` 默认 `false`（`:196`），`path` 默认 `/mcp`（`:193`），默认值均可装配。 |
| A2 | Builder 是否漏校 | ⚠️ 部分漏校（S-3） | 已覆盖 host 非空、port 范围、path 非空且以 `/` 开头、token 与匿名互斥、`maxConcurrent/shutdownTimeoutMs/auditRingSize` 正整数（`EgmServer.kt:207-217`）；`name/version` 空白、`auditPersistPath` 可写性、host 格式、path 尾斜杠归一化未校验。 |
| A3 | `isSuspend` / `isVararg` 在 Android 运行期是否可用、是否抛异常 | ✅ 通过（附 S-2 注） | 判定走 `Method.kotlinFunction?.isSuspend` / `KParameter.isVararg`（`ToolRegistry.kt:46,93`），kotlin-reflect 已在 `build.gradle.kts` 与 POM 中声明为 `api` 依赖；Android 运行期可读 Kotlin 元数据。前提是 R8 不剥离 `@kotlin.Metadata`（见 S-2）。 |
| A4 | `coerce` 包装是否保留 cause 与原行为 | ✅ 通过 | `coerce` 纳入 try/catch，类型不匹配抛 `EgmException("tool 'x' param 'y' expects <type> but got <actual>", t)`（`ToolRegistry.kt:69-77`），cause 透传；回归用例 `typeMismatchIsWrappedAsEgmException` 断言 `cause != null`。残留：Boolean 不做类型检查、未知工具抛 `IllegalArgumentException`（S-4）。 |
| A5 | 反射测试是否真的测到行为 | ✅ 通过（附 S-6） | `scanAndInvoke` 断言参数名 `text/a/b` 非 `arg0/arg1` 并真实往返 echo/add；`rejectSuspendFunction`/`rejectVarargParameter`/`typeMismatchIsWrappedAsEgmException`/`builderValidationRejectsInvalidConfig` 共 5 例覆盖拒绝与包装路径。缺重名、可选/可空 schema、未知工具分支用例（S-6）。 |
| A6 | `@Volatile` 是否用在正确属性上 | ✅ 通过 | `isRunning`/`bearerToken`/`port`/`addr` 四个跨线程读写属性均加 `@Volatile`（`EgmServer.kt:23,28,33,38`）；`handle/callback/status` 仅在 `lock` 临界区内访问，未加 volatile 属正确。 |
| A7 | 后台线程启动是否有生命周期/泄漏问题 | ⚠️ 存在 M 级问题（M-1、M-2） | 启动已切后台线程 + `runOnUiThread` 刷新（`MainActivity.kt:40-62`）；但 `onDestroy()` 在主线程直接 `destroy()`（`:79-82`），且启动线程与销毁存在竞态，可能泄漏 native 句柄。 |
| A8 | JNI 参数编码 / 边界引用 | ✅ 通过 | `EgmNative` 跨边界仅 jlong 句柄 + UTF-8 JSON 串（`EgmNative.kt:14-31`）；Rust 侧回调入参 `JString`、返回局部引用包在 `with_local_frame` 内（`egm-jni/src/lib.rs:127-156`），全局引用由 `Instance` Arc 持有、destroy 时随 drop 释放。 |
| A9 | ProGuard 是否覆盖注解 / 反射所需保留 | ⚠️ 部分加固（S-1、S-2） | 注解类、公共 API、`EgmNative`、回调接口/实现/注册表、`@EgmTool` 方法成员均已 keep（`consumer-rules.pro`）；参数注解 keep 条目的 `<parameters>` 成员关键字存疑（S-1）；未显式保留 `kotlin.Metadata`（S-2）。 |

### B. 打包产物只读核对

| # | 核对项 | 结论 | 证据 / 复算结果 |
| --- | --- | --- | --- |
| B1 | Release AAR 大小 / sha256 | ✅ 一致 | `android/egm/build/outputs/aar/egm-release.aar` = **2,659,758 B**，sha256 `d4d0d71f707a400d48cbceb921835dde4e2446fe5d8407bc9c67f79588e7ee73`，与任务基线及 `docs/M3-ANDROID.md:196` 一致。 |
| B2 | maven AAR 大小 / sha256 / 与 release 一致性 | ✅ 一致 | `android/maven/com/elegantgeek/egm/egm/0.1.0/egm-0.1.0.aar` = **2,659,758 B**，sha256 同上 `d4d0d71f…7ee73`，与 release AAR 逐字节同摘要。 |
| B3 | demo-debug APK 大小 / sha256 | ✅ 一致 | `android/demo/build/outputs/apk/debug/demo-debug.apk` = **22,661,361 B**，sha256 `4ce827c998885e3c14b94fe0cfaf27a13897b31339c54fa92a7afe73d3253584`，与 `docs/M3-ANDROID.md:198` 一致。 |
| B4 | `.so` 大小 / ELF 头 / ABI / 类型 | ✅ 一致 | `android/egm/src/main/jniLibs/arm64-v8a/libegm_jni.so` = **9,033,616 B**；`readelf -h`：Class ELF64、Machine AArch64、Type DYN。APK 内同名 `.so` 同大小同摘要（`e1051b09…fab6a73`），压缩方式 **Stored**（与 `extractNativeLibs="false"` 一致）。 |
| B5 | `.so` 6 个 JNI 符号与 Kotlin `external` 声明一致 | ✅ 一致 | `nm -D` 导出 6 符号：`Java_com_elegantgeek_egm_EgmNative_{create,registerTool,start,stop,status,destroy}`；symtab 计数 6。与 `EgmNative.kt:16-31` 的 `create/registerTool/start/stop/status/destroy` 逐一对应。 |
| B6 | AAR 条目清单 | ✅ 齐全 | 解包含 `classes.jar`、`jni/arm64-v8a/libegm_jni.so`、`AndroidManifest.xml`、`proguard.txt`、`R.txt`、`META-INF/.../aar-metadata.properties`；无多余 ABI 目录。 |
| B7 | AAR `proguard.txt` 与源 `consumer-rules.pro` 逐行一致 | ✅ 一致 | `diff` 无输出（完全相同）。 |
| B8 | `classes.jar` 类清单 / 回调目标存在性 | ✅ 一致 | 含 `EgmServer`/`EgmServer$Builder`/`EgmStatus`/`EgmStatus$Companion`/`EgmException`/`EgmNative`/`EgmTool`/`EgmToolParam`/`EgmToolCallback`/`RegistryCallback`/`ToolRegistry`/`RegisteredTool`/`ParamSpec`/`Base64Url`。`strings` 常量池核对：`EgmToolCallback` 接口含 `onToolCall` + 描述符 `(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;`；`RegistryCallback` 实现该接口并带 `onToolCall`；`EgmNative` 含 `create/configJson/callback`、`registerTool/handle`、`start/stop/status/destroy`。Rust 硬编码回调目标（类名 `com.elegantgeek.egm.RegistryCallback`/`EgmToolCallback`、方法 `onToolCall`）在产物中真实存在。 |
| B9 | AAR 清单 INTERNET 权限 | ✅ 一致 | AAR `AndroidManifest.xml` 含 `<uses-permission android:name="android.permission.INTERNET" />`，minSdk 24；无其他多余权限。 |
| B10 | APK `lib/` 仅 arm64-v8a | ✅ 一致 | APK `lib/` 下仅 `arm64-v8a/libegm_jni.so`，无 `armeabi-v7a`/`x86_64` 目录。 |
| B11 | APK 权限（INTERNET / DUMP 说明） | ✅ 已核对 | 合并清单：`INTERNET` 为 `uses-permission`；`android.permission.DUMP` 仅作为 `androidx.profileinstaller.ProfileInstallReceiver` 的 `permission` 属性出现（签名级保护，非本 App 请求的 uses-permission），见 N-2。 |
| B12 | APK `classes.dex` | ✅ 存在 | 4 个 dex（`classes.dex/2/3/4.dex`）；`strings` 核对 `com/elegantgeek/egm` 类名出现在 classes2/3/4.dex。 |
| B13 | POM 内容 | ✅ 一致 | 坐标 `com.elegantgeek.egm:egm:0.1.0`，packaging `aar`；依赖 `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`，scope `api`；license Apache-2.0。无 `.module`（与已知限制一致）。 |
| B14 | maven 8 个校验和复算 | ✅ 全部匹配 | AAR / POM 各 `md5/sha1/sha256/sha512` 共 8 个 sidecar，与实物逐算法复算一致（8/8 OK，无篡改/缺失）。 |
| B15 | JVM 冒烟证据计数 | ✅ 一致 | `TEST-JvmSmokeTest.xml` tests=1；`TEST-RegistryReflectionTest.xml` tests=5；合计 **6**，failures=0、errors=0。`SMOKE-RESULT.md` 记录 1 + 5 共 6 用例，与 XML 一致。 |

### D. 文档一致性

| # | 核对项 | 结论 | 证据 |
| --- | --- | --- | --- |
| D1 | `docs/M3-ANDROID.md` 产物哈希 / 大小 | ✅ 一致 | §6 表内 AAR 2,659,758 / `d4d0d71f…`、maven AAR 同摘要、APK 22,661,361 / `4ce827c9…`、`.so` 9,033,616 B，与本次复算逐项吻合。 |
| D2 | 支持形参类型 / 阻塞约定 / 限制 | ✅ 一致 | README §「@EgmTool 与 Schema 推导」「线程与错误约定」「已知限制（M3）」列出的 `String/Int/Long/Double/Float/Number/Boolean/List/Map`、suspend/vararg 扫描期报错、`start/stop/destroy` 禁主线程、仅 arm64-v8a、无前台服务/通知渠道，与源码 `schemaFor`/`validate`/KDoc 现状一致。 |
| D3 | 旧构建 APK 标注 | ✅ 一致 | `M3-ANDROID.md:180,202` 明确 5/5 真机证据对应 21:34 旧包 `d9a7c5ee…`（22,655,977 B），新包 `4ce827c9…` 尚未真机复测，未把旧轮结论当作最新结论。 |
| D4 | 文档小偏差 | ⚠️ N-3 | `docs/ACCEPTANCE.md:39` 快照标题写「21:34 构建」，表内填的是 22:30 重建哈希；时间标注与表内产物轮次不符。 |

---

## 二、问题清单

| ID | 级别 | 位置 | 问题 | 证据 | 建议修法 |
| --- | --- | --- | --- | --- | --- |
| M-1 | M | `android/demo/src/main/kotlin/com/elegantgeek/egm/demo/MainActivity.kt:79-82` | `onDestroy()` 在**主线程**直接调用阻塞的 `server.destroy()`，与 SDK 自身「`start/stop/destroy` 不得在主线程调用」的约定（`EgmServer.kt:19-22`、README）相悖；`destroy()` 内部 `block_on` 等待在途请求收尾 + join 运行时，最坏阻塞接近 `shutdownTimeoutMs`（默认 10000 ms）量级，存在 ANR 风险，且作为演示样板给出错误示范。 | `MainActivity.kt:80` `server?.destroy()`；Rust `stop_impl`/`destroy_impl` 经 `rt.block_on` 等待（`egm-jni/src/lib.rs:305-321,332-342`）；KDoc/README 均标注阻塞禁主线程。 | `onDestroy()` 内改投后台线程销毁（如 `Thread { server?.destroy() }.start()` 或 lifecycleScope `Dispatchers.IO`）；若需在退出前确定性释放，用 `lifecycleScope.launch(IO)` 调 `destroy()` 并避免主线程等待。 |
| M-2 | M | `android/demo/src/main/kotlin/com/elegantgeek/egm/demo/MainActivity.kt:40-62,71-77` | 启动后台线程与 Activity 销毁存在竞态：`server` 字段在子线程写（`:50`），`onDestroy` 在主线程读（`:80`）。若 Activity 在 `start()` 返回前销毁，`onDestroy` 读到 null，已拉起的 native 实例（含 tokio runtime、回调全局引用）无人 `destroy()`，形成句柄/内存泄漏；随后 `runOnUiThread` 回调在销毁状态下触碰 `statusView`。`stopServer()` 同样先主线程置 null 再开线程 `destroy()`，与销毁路径之间无状态位保护。 | `MainActivity.kt:40-52`（线程内 `server = srv`）、`:62`（销毁后仍 `runOnUiThread` 刷新）、`:71-75`（置 null 与后台 destroy 分离）。 | 增加 `@Volatile private var stopping/destroyed` 状态位；后台线程完成后先判断 `isDestroyed` 再回写字段/刷 UI；`onDestroy` 置位并在后台线程统一收尾；必要时在 `onDestroy` 取消尚未完成的启动任务。 |
| S-1 | S | `android/egm/consumer-rules.pro:29-31` | 参数注解 keep 条目使用 `-keepclassmembers class * { @com.elegantgeek.egm.EgmToolParam <parameters>; }`；ProGuard/R8 标准成员规格为 `<methods>/<fields>/<constructors>/<init>`，`<parameters>` 并非合法成员关键字，该条大概率不匹配任何成员（无效规则）。参数注解实际留存依赖 `-keepattributes RuntimeVisibleParameterAnnotations`（已在文件头部声明）。 | `consumer-rules.pro:30`；对照 ProGuard 成员规格语法。 | 删除无效的 `<parameters>` 条，或改写为方法级匹配；出包后用 `--print-seeds` / `-whyareyoukeeping` 复核 `@EgmToolParam` 注解属性在 minified 产物中仍可读。 |
| S-2 | S | `android/egm/consumer-rules.pro:6-10` | 未显式保留 `kotlin.Metadata`。`ToolRegistry` 依赖 kotlin-reflect 读取 `KParameter.name` / `isMarkedNullable` / `isOptional` / `isVararg`，这些来自类上的 `@kotlin.Metadata` 注解；宿主 App 开 R8 后若元数据被剥离，参数名退化为 `arg0/arg1`、可空/可选推导失效，且无编译期报错。 | `ToolRegistry.kt:88-101`（`kp?.name`/`isOptional`/`isMarkedNullable`/`isVararg`）；consumer 规则仅 `-keepattributes *Annotation*`，未单独 keep `kotlin.Metadata`。 | 追加 `-keep class kotlin.Metadata { *; }`（及必要的 `-keepattributes KotlinMetadata`）；在一个 minified 示例 App 上实测反射读到的参数名/可空性未被破坏。 |
| S-3 | S | `android/egm/src/main/kotlin/com/elegantgeek/egm/EgmServer.kt:207-217` | Builder 装配校验覆盖不全：`name`/`version` 空白未拒；`auditPersistPath` 未校验可写/合法路径；`host` 无格式校验；`path` 未做尾斜杠/重复斜杠归一化。这些问题目前要等到 native 启动失败才暴露，报错位置靠后。 | `validate()` 现有分支（`:208-217`）；`buildConfigJson` 直接透传 `name/version/instructions/auditPersistPath`（`:111-133`）。 | 补 `name/version` 非空校验；对 `auditPersistPath` 做基础合法性检查；`host` 至少拒绝空白与非法字符；`path` 归一化尾斜杠并拒绝空段。 |
| S-4 | S | `android/egm/src/main/kotlin/com/elegantgeek/egm/ToolRegistry.kt:65,148-159` | 异常类型不统一：① 未知工具名直接抛 `IllegalArgumentException`（非 `EgmException`）；② `coerce` 对 `Boolean` 分支原样透传 `raw`，类型不符时 `Method.invoke` 抛 `IllegalArgumentException`（非 `InvocationTargetException`），不被现有 catch 包装，错误信封信息劣化。 | `ToolRegistry.kt:65`（unknown tool）、`:156`（Boolean 透传）、`:81-84`（仅捕获 `InvocationTargetException`）。 | 未知工具改抛 `EgmException`；`coerce` 的 Boolean 分支做类型检查，非 Boolean 时抛带工具名/参数名/期望类型的 `EgmException`，与数值/字符串分支对齐。 |
| S-5 | S | `android/egm/src/main/kotlin/com/elegantgeek/egm/ToolRegistry.kt:135-145` | `schemaFor` 仅按 `List::class.java` / `Map::class.java` 识别集合形参；形参声明为 `ArrayList`/`LinkedList`/`Array`/枚举/自定义对象时落入 `else`，schema 无 type。README 已知限制部分覆盖（数据类/自定义对象未映射），但常见集合实现类未写明。 | `schemaFor` 分支（`:143-145`）；`coerce` 同样仅认 `JSONArray`/`JSONObject`（`:157-158`）。 | 补常见集合实现类（或按 `Collection`/`Array` 归类）；在 README 限制里列明「仅 `List<*>`/`Map<*,*>` 结构化，其余集合实现按透传处理」。 |
| S-6 | S | `android/egm/src/test/kotlin/com/elegantgeek/egm/RegistryReflectionTest.kt` | 反射回归覆盖缺口：无「重名工具拒绝」用例；无可空/可选参数（`String?` / 带默认值）schema 推导用例；无未知工具名分支用例；coerce 包装只测了 Int 不匹配，未测 Boolean/Map/List 不匹配。 | 现有 5 例：`scanAndInvoke`/`rejectSuspendFunction`/`rejectVarargParameter`/`typeMismatchIsWrappedAsEgmException`/`builderValidationRejectsInvalidConfig`；`ToolRegistry.kt:45` 重名分支无对应用例。 | 补上述分支用例，断言重名抛 `EgmException`、可选参数不进 `required`、未知工具/类型不匹配的包装消息与 cause。 |
| N-1 | N | `android/egm/src/main/kotlin/com/elegantgeek/egm/EgmServer.kt:17` | KDoc 写「实现 [Closeable]」，实际类声明为 `: AutoCloseable`（`close()` 等价 `stop()`）。文案小偏差，不影响行为。 | `EgmServer.kt:15` `class EgmServer … : AutoCloseable`；`:17` KDoc 「实现 Closeable」。 | KDoc 改为 `AutoCloseable`，或注明 `close()` 语义。 |
| N-2 | N | `android/demo/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml` | APK 权限说明：`INTERNET` 是 `uses-permission`；`DUMP` 只是 `ProfileInstallReceiver` 上的 `permission` 属性（签名级），不是本 App 请求的 uses-permission，无越权暴露。已核对，非问题。 | 合并清单 receiver 段 `android:permission="android.permission.DUMP"`；`uses-permission` 仅 INTERNET。 | 无需修改；文档描述时按此口径区分。 |
| N-3 | N | `docs/ACCEPTANCE.md:39` | 验收快照标题「21:34 构建」与表内 22:30 重建哈希（`d4d0d71f…` / `4ce827c9…`）轮次标注不一致；旧包 `d9a7c5ee…` 在 §被测包说明里已单独标注。 | `ACCEPTANCE.md:39` 标题；`:43-45` 哈希表；`:49` 旧包说明。 | 标题时间改为与表内产物一致的轮次，或注明「表内为晚轮重建、旧包见下」。 |
| N-4 | N | `android/maven/.../egm-0.1.0.pom:19-26` | POM `<scope>api</scope>` 是 Gradle 扩展口径，非 Maven 标准 scope（标准为 `compile/runtime/provided` 等）；纯 Maven 解析会忽略该依赖。M3 已知限制「未生成 Gradle Module Metadata（`.module`）」已部分覆盖此风险。 | POM 两个 `<scope>api</scope>`；`M3-ANDROID.md:216` 限制项。 | 发布前评估是否补 `.module`；若仅本地 Gradle 消费，现状可接受，文档注明 POM scope 口径即可。 |

---

## 三、第一轮修复闭环判定

| 第一轮项 | 修复内容 | 本轮闭环判定 | 说明 |
| --- | --- | --- | --- |
| B1 | consumer-rules 保留 `EgmToolCallback`/实现成员/`RegistryCallback`/`ToolRegistry` | ✅ **闭环** | 规则在源文件与 AAR `proguard.txt` 中逐行一致；`classes.jar` 内回调接口/实现/注册表齐全；接口方法 `onToolCall(String,String)String` 与 Rust 硬编码名+签名核对一致。残留加固项见 S-1、S-2。 |
| M1 | Builder `build()` 集中校验（host/port/path/互斥/三数值正整数） | ✅ **基本闭环** | 7 类非法配置均被拒绝并有对应回归用例；合法配置（port=0、默认 path/匿名开关）不误拒。覆盖缺口见 S-3。 |
| M2 | 识别 suspend/vararg；coerce 包装带工具名/参数名/期望/实际类型；KDoc 注册期不可并发回调 | ✅ **闭环** | `isSuspend`/`isVararg` 扫描期报错；coerce 异常包装并透传 cause；类 KDoc 写明扫描/回调期并发约定。残留类型覆盖与异常 typing 见 S-4、S-5。 |
| M3 | MainActivity 后台线程启动 + UI 刷新；停止走 `destroy()`；KDoc/README 标注阻塞禁主线程 | ⚠️ **部分闭环** | 启动已切后台、停止改 `destroy()`、文档约定已补；但 `onDestroy()` 仍在主线程 `destroy()`，且存在启动/销毁竞态泄漏（M-1、M-2）。 |
| M4 | `ndk { abiFilters += "arm64-v8a" }` | ✅ **闭环** | gradle 配置在位；APK `lib/` 仅 arm64-v8a。 |
| M6 | 依赖加 `api kotlin-stdlib:2.4.20`；POM 两项 api | ✅ **闭环** | `build.gradle.kts` 与 POM 均含 stdlib + reflect，scope `api`；8 个 sidecar 校验和复算匹配。 |
| S1 | `bearerToken/port/addr` 补 `@Volatile` | ✅ **闭环** | 三个属性 + `isRunning` 均已 `@Volatile`；锁内字段未误加。 |
| S2 | 脚本默认 ABI 收敛 arm64、cp 判存在、NDK 路径优先 env | ✅ **闭环** | `build-rust.sh` 默认 `ABIS=arm64-v8a`；`src` 缺失明确报错退出；`NDK_HOME` 优先 `ANDROID_NDK_HOME` 回退默认目录。 |
| S3 | 文档补返回值边界 / suspend/vararg 与支持形参限制 | ✅ **闭环** | README「线程与错误约定」「已知限制（M3）」与 M3 §7 口径一致。 |
| S4 | 空 `proguard-rules.pro` 补注释 | ✅ **闭环** | 文件已注明规则全部走 `consumer-rules.pro`。 |
| S5 | demo 停止只 `stop()` 不 `destroy()` | ✅ **闭环** | `stopServer()` 改为 `destroy()`。 |
| 产物 / 证据 | 新 AAR、APK、`.so` 哈希；JVM 测试 6 用例；`jvm-smoke` 证据刷新 | ✅ **闭环** | B1–B15 全部复算通过；TEST XML 1+5=6，failures/errors=0；`SMOKE-RESULT.md` 计数一致。 |

---

## 四、总结论

- **阻塞级（B）bug：0。** 第一轮两个 B 级问题（JNI 句柄表 UAF、回调保留规则缺失）在本轮产物与源码核对中均已闭环；未发现新的阻塞级缺陷。
- **应修级（M）bug：2**，均集中在 demo `MainActivity` 的线程模型与生命周期竞态（M-1 主线程 `destroy()`；M-2 启动/销毁竞态致 native 句柄泄漏），属演示样板的健壮性问题，不影响 SDK 库本身在已正确切后台线程接入时的正确性。
- **建议级（S）：6**（S-1 注解 keep 规则语法存疑；S-2 未显式保留 `kotlin.Metadata`；S-3 Builder 校验缺口；S-4 异常类型不统一；S-5 集合实现类 schema 覆盖窄；S-6 反射测试分支缺口）。
- **备注（N）：4**（N-1 KDoc 措辞；N-2 DUMP 权限口径；N-3 验收快照时间标注；N-4 POM scope 口径）。

> 遗留风险提示：本轮未做真机复测（任务约束禁止 adb/触机）；新包 `4ce827c9…` 的端到端协议链路仍以 `device-smoke-run3/`（旧包 `d9a7c5ee…`）证据为准，需在新 APK 装机后另行复测。minified 宿主 App 上的 kotlin-reflect 元数据保留建议在 S-2 修复后补一次 release 样例验证。

---

## 复签（第三轮）

> 复签时间：2026-12-20（UTC+8）；方式：只读审计，未跑 gradle/adb、未触机，仅解包/复算/对照源码。复签对象：第二轮 M-1、M-2、S-1~S-6、M-D1 修复后的第三轮重建产物。

### 一、修复闭环核对

| 第二轮项 | 修复落点 | 复签结论 | 证据 |
| --- | --- | --- | --- |
| M-1（主线程 `destroy()` ANR） | `MainActivity.onDestroy()` 改为捕获本地引用后 `Thread { srv.destroy() }.start()`，阻塞释放不占主线程 | ✅ **闭环** | `MainActivity.kt:79-84`：`destroyed=true` → 取本地 `srv` → 清空字段 → 后台线程 `destroy()`；`super.onDestroy()` 在前不阻塞。 |
| M-2（启动/销毁竞态泄漏） | 新增 `@Volatile destroyed/starting` 状态位；启动线程成功后先查 `destroyed`，已销毁则自行 `destroy()` 刚建实例、不回写字段、不刷 UI；`finally` 复位 `starting`；`runOnUiThread` 回调前再判 `destroyed` | ✅ **闭环** | `MainActivity.kt:23-25,40-67`：`destroyed/starting/server` 均 `@Volatile`；销毁分支 `srv.destroy(); built=null; return@Thread`；`finally { starting=false }`；UI 回调 `if (destroyed) return@runOnUiThread`。 |
| S-1（`<parameters>` 无效 keep 条） | 删除该条，参数注解随 `RuntimeVisibleParameterAnnotations` 保留 | ✅ **闭环** | `consumer-rules.pro` 末尾仅剩 `@EgmTool <methods>` 条并附注释；AAR `proguard.txt` 同步（diff 逐行一致）。 |
| S-2（未保留 `kotlin.Metadata`） | 追加 `-keep class kotlin.Metadata { *; }` | ✅ **闭环** | `consumer-rules.pro:11`；AAR `proguard.txt:11` 同名条目在位。 |
| S-4（异常类型不统一） | 未知工具改抛 `EgmException`；Boolean 分支做 `is Boolean` 类型检查，不匹配抛 `ClassCastException` 并由 `invoke` 统一包装（工具名/参数名/期望类型/实际类型 + cause） | ✅ **闭环** | `ToolRegistry.kt:65`（`throw EgmException("unknown tool: $toolName")`）；`:156-158`（Boolean 类型检查）；包装块 `:69-77` 保留 cause。 |
| S-5（集合实现类 schema 窄） | 代码侧 `schemaFor` 仍只认 `List/Map`；README 补文档边界：其他集合实现类按透传处理 | ◐ **文档闭环、代码未扩**（S 级已知限制，非阻塞） | `ToolRegistry.kt:143-144`；`android/egm/README.md:78` 已注明 `ArrayList/LinkedList/Array` 等透传。 |
| S-6（反射测试缺口） | 新增 6 例：重名拒绝、可空/可选不进 required、未知工具名、Boolean/List/Map 类型不匹配包装 | ✅ **闭环** | `RegistryReflectionTest.kt:118-179`；11 例断言均带参数名/期望类型/cause 校验，非空跑。 |
| M-D1（run2 口径冲突） | §6.2 改为「5 条全部 RemoteDisconnected / 0 字节，参数名是否已修本轮不可验证，结论以 run3 为准」 | ✅ **闭环** | `M3-ANDROID.md:190,244`；与 `device-smoke-run2/NOTE.md` 原文一致。 |

### 二、竞态与新问题排查（针对任务点名场景）

| 场景 | 结论 | 核对说明 |
| --- | --- | --- |
| 后台线程未启动就被 onCreate 再次触发 | ✅ 无重入 | `startServer()` 前置守卫 `destroyed \|\| starting \|\| server != null`（`MainActivity.kt:42-44`）；重复点击/二次进入被拦截。 |
| `destroyed` 状态被复位 | ✅ 未复位 | `destroyed` 仅在 `onDestroy()` 置 `true`，全代码无回写 `false`；Activity 销毁后不可再启动。 |
| destroy 后重复 stop | ✅ 无重复销毁 | `stopServer()` 首行 `if (destroyed) return`；`onDestroy` 捕获本地引用后清空 `server` 字段，两条路径不会拿到同一实例二次 `destroy`；`EgmServer.destroy` 自身 `synchronized` 且 native 幂等。 |
| 启动失败路径句柄释放 | ✅ 无泄漏 | catch 内 `built?.destroy()`；`built` 在 `start()` 成功后赋值，失败时 SDK 内部 `start()` 已自行销毁句柄并抛异常，幂等兜底。 |
| 销毁后触碰 UI | ✅ 已防护 | 两处 `runOnUiThread` 回调均先判 `destroyed` 再操作 `statusView`/按钮。 |
| 新增隐患 | 未发现新的 B/M 级问题 | 残留仅为 demo 样板细节：`stopServer()` 未禁用按钮（UX，N 级）；原始 `Thread` 未走生命周期协程（demo 范围，可接受）。 |

### 三、第三轮产物只读复算

| 产物 | 基线大小 / sha256 | 复算结果 | 结论 |
| --- | --- | --- | --- |
| release AAR | 2,662,674 B / `c6dc0ee2…bc6b369` | 2,662,674 B / `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369` | ✅ 一致 |
| maven AAR | 同上 | 2,662,674 B / 同摘要（与 release 逐字节同摘要） | ✅ 一致 |
| demo-debug APK | 22,660,209 B / `25ec9685…146b9edd` | 22,660,209 B / `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd` | ✅ 一致 |
| `libegm_jni.so` | 9,032,464 B / `9766ec06…c4b4f9a` | 9,032,464 B / `9766ec0643ddb757b38ee10d6dce4b85e5a1222bb461e761499eb36d7c4b4f9a`；ELF64 / AArch64 / DYN；`nm -D` 6 个 `Java_com_elegantgeek_egm_EgmNative_*` 符号 | ✅ 一致 |
| AAR 内容物 | — | `classes.jar`（14 类 + kotlin_module）、`jni/arm64-v8a/libegm_jni.so`、`AndroidManifest.xml`（INTERNET）、`proguard.txt`、`R.txt`、aar-metadata；`proguard.txt` 与源 `consumer-rules.pro` 逐行 diff 一致；`onToolCall`/`EgmToolCallback`/`RegistryCallback`/`EgmNative` 符号在 classes.jar 常量池在位 | ✅ |
| APK 内容物 | — | `lib/` 仅 `arm64-v8a`（同摘要 `.so`）；4 个 dex；清单含 INTERNET；`DUMP` 仍仅为 profileinstaller receiver 的 `permission` 属性（非 uses-permission） | ✅ |
| POM | 双依赖 api | `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`，scope `api`；AAR/POM 共 8 个 md5/sha1/sha256/sha512 sidecar 复算 8/8 匹配 | ✅ |
| 测试证据 | 1 + 11 = 12 | `TEST-JvmSmokeTest.xml` tests=1；`TEST-RegistryReflectionTest.xml` tests=11；failures=0 / errors=0；`SMOKE-RESULT.md` 记 1 + 11，与 XML 一致；m3 证据 69 文件、evidence 总计 588 | ✅ |
| 验收脚本基线 | — | `scripts/verify.sh` BASE_AAR/APK/SO 大小与 sha256 已同步为第三轮基线 | ✅ |

### 四、复签结论

- **B = 0，M = 0**：第二轮提出的 2 个应修级问题（主线程阻塞销毁、启动/销毁竞态泄漏）已真正闭环，未引入新的阻塞/应修级缺陷；S-1、S-2、S-4、S-6、M-D1 闭环；S-5 以文档化边界收口。
- **残留 S / N（不阻断发布）**：
  - S-3（沿用第二轮）：`Builder.validate()` 仍未覆盖 `name/version` 空白、`auditPersistPath` 可写性、`host` 格式、`path` 尾斜杠归一化；装配期报错面可继续扩大。
  - S-5（代码侧）：`schemaFor/coerce` 仅识别 `List/Map` 声明类型，其他集合实现类/数组按透传；README 已如实标注为 M3 限制。
  - N-1（沿用）：`EgmServer.kt:12` KDoc 仍写「实现 Closeable」，实际继承 `AutoCloseable`，措辞待对齐。
  - N-4（沿用）：POM `<scope>api</scope>` 非 Maven 标准 scope，纯 Maven 解析口径需注意；未生成 `.module`。
- **遗留风险**：第三轮 APK `25ec9685…` 尚未真机复测（任务约束禁止 adb/触机）；端到端协议链路当前仍以 `device-smoke-run3/`（旧包 `d9a7c5ee…`）5/5 证据为准，新包装机后需另行复测。
