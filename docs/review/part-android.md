# EGM v0.1.0 Android 层独立复核报告（只读审计）

> 范围：`android/egm/**`、`android/demo/**`、`android/*.kts`、`android/build-rust.sh`、`android/maven/**`、`egm-jni/src/lib.rs`（契约两侧核对）、`docs/M3-ANDROID.md`、`android/egm/README.md`、根 `README.md` Android 章节。
> 约束：未改任何源码/产物，未跑 adb/gradle，未触碰 `android/build` 生成物；仅解包只读核对。
> 分级：**B 阻塞 / M 应修 / S 建议 / N 备注（已核对）**。格式：`ID | 位置(file:line) | 问题 | 证据 | 建议修法`。

---

## 一、B 阻塞

### B1 | `android/egm/consumer-rules.pro:14-20` | JNI 回调接口与回调方法未纳入混淆保留规则，release 宿主 R8 混淆后 Rust 侧 `call_method("onToolCall", …)` 可能找不到方法，回调链路断裂
- 证据：
  - Rust 硬编码回调方法名与签名（`egm-jni/src/lib.rs:128-136`）：`env.call_method(&*callback, "onToolCall", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", …)`，按名字+签名解析，不看 Kotlin 类型。
  - 被回调对象是内部实现 `RegistryCallback`（`RegistryCallback.kt:4-7`），实现 `internal interface EgmToolCallback`（`EgmToolCallback.kt:9-16`）。consumer 规则只 `-keep class …EgmNative`，未保留 `EgmToolCallback`/`RegistryCallback`/`onToolCall` 成员；宿主 App 开 minify 后，R8 可重命名接口方法或裁剪内部实现。
  - 当前 AAR 为库构建、未做自身混淆，故现网产物暂未暴露；一旦宿主 release 开 R8 即触发（方法被改名后 `NoSuchMethodError`，经 pending exception 转 INTERNAL 信封，工具不可用）。
- 建议修法：consumer-rules.pro 追加：
  ```pro
  -keep interface com.elegantgeek.egm.EgmToolCallback { *; }
  -keepclassmembers class * implements com.elegantgeek.egm.EgmToolCallback { *; }
  -keep class com.elegantgeek.egm.RegistryCallback { *; }
  -keep class com.elegantgeek.egm.ToolRegistry { *; }
  ```
  并在 AAR 出包后用 `--print-seeds` 复核 `onToolCall` 未被改名。

---

## 二、M 应修

### M1 | `android/egm/src/main/kotlin/com/elegantgeek/egm/EgmServer.kt:96-135, 138-196` | Builder 装配参数缺少校验：端口范围、host 空值、token 与 allowAnonymous 互斥、数值/路径字段均未拦截
- 证据：
  - `port` 直接透传 JSON（`EgmServer.kt:116`），无 `0..65535` 校验；负值/越界端口在 core 侧 `get_u16` 解析失败后被静默忽略，错误表现为启动期隐晦失败。
  - `host` 空串未拦截（`:115`）；`path`/`auditRingSize`/`maxConcurrent`/`shutdownTimeoutMs` 无范围/非空校验（`:117,122,125-126`）。
  - `token` 与 `allowAnonymous` 同时配置时未互斥/未告警：`resolveToken()` 显式 token 优先，`allowAnonymous=true` 仍原样下发 core（`:102-104,120`），鉴权语义取决于 core 组合行为，接入方无从感知。
- 建议修法：`build()` 或 `start()` 内集中校验并抛 `EgmException`：端口 ∈ [0,65535]、host 非空、token 与 allowAnonymous 不可同时生效、并发/超时/环形缓冲为正整数；互斥组合按显式优先策略写进错误信息。

### M2 | `android/egm/src/main/kotlin/com/elegantgeek/egm/ToolRegistry.kt:57-90,117-143` | 反射注册对 suspend / vararg / 重载 / 类型不匹配缺少安全边界，部分异常未包装即透传
- 证据：
  - **suspend 函数**：未识别 Kotlin suspend；合成 `Continuation` 参数经 Java 反射出现在 `m.parameters` 中被当作工具入参（`:75-89`），schema 推导出未知类型，invoke 时缺 continuation 直接失败。
  - **vararg**：参数类型为数组，`schemaFor` 落入 `else → {}`（`:127`），`coerce` 把 `JSONArray` 强转后与数组形参不匹配（`:139`）。
  - **重载/重名**：扫描期只对最终工具名判重（`:41`），重载方法匿名名重名才抛 `duplicate tool`；缺少可读的“方法不支持”提示。
  - **类型不匹配未包装**：`coerce(raw, spec.kClass)` 在 `invoke` 的 `try` 块之外（`:60-63` 对照 `:64-70`）；`Boolean` 收到 String、`Number` 收到 String 时 `ClassCastException` 不经过 `EgmException` 包装直接上抛 Rust，错误信封信息劣化。
  - 静态方法、私有方法（`isAccessible=true`）、继承链方法可被注册；当前可跑，但扫描期未标注这些边界行为。
- 建议修法：扫描期识别 suspend/vararg 并明确报错；把 `coerce` 纳入 try/catch，类型不匹配时抛带工具名/参数名/期望类型/实际类型的 `EgmException`；在 README/已知限制里写清支持的形参类型集合。

### M3 | `android/demo/src/main/kotlin/com/elegantgeek/egm/demo/MainActivity.kt:32-53` | `start()` 在 UI 线程直接调用，阻塞最长约 5s，存在 ANR 风险；文档未明确禁止主线程启动
- 证据：
  - 点击回调 → `srv.start()`（`MainActivity.kt:40`）。Rust `start_impl` 在**调用线程**上 250×20ms 轮询等待就绪（`egm-jni/src/lib.rs:285-299`），即 Kotlin `start()` 是阻塞调用；UI 线程被占满可触发 ANR。
  - `EgmServer.kt:21` KDoc 与 `egm/README.md:56` 只标注“阻塞至监听就绪”，未提示需切后台线程/协程。
- 建议修法：demo 改为后台线程（或 `CoroutineScope(Dispatchers.IO)`）拉起，结果回主线程刷新 UI；README/`EgmServer` KDoc 显式写明“`start/stop/destroy` 不得在主线程调用”。

### M4 | `android/egm/build.gradle.kts:11-14` | 未声明 ABI 过滤，jniLibs 仅 `arm64-v8a`，其他 ABI 安装即 `UnsatisfiedLinkError`
- 证据：`defaultConfig` 无 `ndk { abiFilters }`；`jniLibs/` 下只有 `arm64-v8a/libegm_jni.so`（已解包核对）。x86_64 模拟器/其他架构设备 `System.loadLibrary("egm_jni")` 失败。
- 建议修法：若本期只出 arm64，在 `defaultConfig.ndk.abiFilters += "arm64-v8a"` 显式收敛；否则按 `build-rust.sh` 默认 ABIS 补齐 `.so` 并在 README 标注已支持 ABI。

### M5 | `egm-jni/src/lib.rs:126-156` | 回调局部引用（`name_j`/`args_j`/`ret_obj`）未显式释放，daemon 线程复用后局部引用表累积
- 证据：`call_kotlin` 内 `new_string`/返回对象均为 local ref，函数作用域结束未 `DeleteLocalRef`；附着线程为 daemon 且被 tokio runtime 复用，多次工具调用之间局部引用不会随方法帧弹出而释放，长会话下可能触达局部引用上限。
- 建议修法：进入回调 `PushLocalFrame`、退出 `PopLocalFrame`；或对三个 local ref 显式删除；CheckJNI 下复核无 local ref 泄漏告警。

### M6 | `android/egm/build.gradle.kts:38-43` / `android/maven/.../egm-0.1.0.pom:16-23` | POM 仅声明 `kotlin-reflect`，未显式声明 `kotlin-stdlib`；纯 POM 解析的宿主工程依赖链不完整
- 证据：POM dependencies 只有 kotlin-reflect（scope api）；kotlin-reflect 会传递带入 stdlib，但 AAR 消费方若裁剪传递依赖会缺 stdlib。SDK 源码编译依赖也未把 stdlib 写成 `api`。
- 建议修法：依赖块补 `api("org.jetbrains.kotlin:kotlin-stdlib:2.4.20")`，POM 同步显式列出；出包后核对 `pom` 含两项。

---

## 三、S 建议

### S1 | `android/egm/src/main/kotlin/com/elegantgeek/egm/EgmServer.kt:26-35` | `bearerToken`/`port`/`addr` 可变属性未加 `@Volatile`，跨线程读取可见性不保证
- 证据：三个属性在锁内写入（`:53-67`），但外部读取不走锁；`isRunning` 已加 `@Volatile`，其余三个未对齐。
- 建议修法：补 `@Volatile`，或统一经 `status()` 快照读取。

### S2 | `android/build-rust.sh:18,36-48` | 脚本默认 ABIS 含 `armeabi-v7a`/`x86_64`，与仓库实际只归档 arm64 不一致；拷贝前未校验产物存在；NDK 路径硬编码用户目录
- 证据：`:18` 默认三 ABI；`:43-46` 直接 `cp -f` 未判 `src` 存在；`:15` NDK 默认 `/home/user/android-sdk/ndk/27.2.12479018`。
- 建议修法：默认 ABI 收敛为 arm64 或与 jniLibs 现状对齐；`cp` 前存在性校验并给出明确报错；NDK 路径仅作回退、缺失时提示设置环境变量。

### S3 | `android/egm/src/main/kotlin/com/elegantgeek/egm/ToolRegistry.kt:145-156` | 返回值序列化边界：Throwable 直接 `toString()` 字符串化；自定义对象/枚举/JavaBean 无结构化映射
- 证据：`else → JSONObject.quote(value.toString())`（`:155`）；文档已知限制仅提“数据类/自定义对象未做 schema 映射”（`egm/README.md:89`）。`Long` 精度经 `toString()` 保留，`JSONObject`/`JSONArray` 嵌套原样透传，null/Unit → `null`，已核对无精度丢失。
- 建议修法：在文档补一句“返回 Throwable 按字符串载荷返回，错误请走抛异常路径”；后续按需补对象 schema。

### S4 | `android/egm/proguard-rules.pro:1` | 库自身混淆规则为空文件，未被引用；consumer 规则已挂在 `consumerProguardFiles`
- 证据：`build.gradle.kts:13` 只挂 `consumer-rules.pro`；`proguard-rules.pro` 无内容。
- 建议修法：删除空文件或补注释说明规则全部走 consumer，避免后续误改。

### S5 | `android/demo/src/main/kotlin/com/elegantgeek/egm/demo/MainActivity.kt:55-59` | demo 停止只 `stop()` 不 `destroy()`，句柄保留到 `onDestroy`；重复 start 后旧实例不释放（与 M1/B1 同源 SDK 行为）
- 证据：`stopServer()` 仅 `server?.stop()`（`:56`）；`destroy()` 在 `onDestroy`（`:62`）。
- 建议修法：demo 停止按钮直接 `destroy()`，或文档注明“停止后须 destroy 释放 native 句柄”。

### S6 | `android/demo/build.gradle.kts:39` | demo 依赖 `project(":egm")`，未走本地 maven AAR；AAR 打包产物、consumer 规则、POM 依赖链未被 demo 构建链路验证
- 证据：`settings.gradle.kts:15` 已配本地 maven 仓库，但 `demo/build.gradle.kts:39` 用 `implementation(project(":egm"))`。
- 建议修法：保留 project 依赖供调试，另加一条 maven AAR 引用样例（注释或 product flavor），发布前用 AAR 方式跑一次 demo 构建。

### S7 | `android/egm/src/main/kotlin/com/elegantgeek/egm/ToolRegistry.kt:33-50` | 扫描读 `LinkedHashMap`，invoke 可并发读；扫描期与回调期无并发保护约定写明
- 证据：`tools` 为普通 `LinkedHashMap`；扫描在 `start()` 单线程完成，并发 invoke 只读。当前安全，但未在类 KDoc 写明“注册期不可并发回调”。
- 建议修法：KDoc 补生命周期约定；必要时换成并发读安全的容器或不可变快照。

---

## 四、N 备注（已核对，无问题）

### N1 | JNI 符号契约两侧对齐 | `EgmNative.kt:16-31` ↔ `egm-jni/src/lib.rs:351-474`
- 6 个 `external fun` 与 Rust 导出 `Java_com_elegantgeek_egm_EgmNative_{create,registerTool,start,stop,status,destroy}` 名称、参数顺序、返回类型逐一一致；`.so` `readelf -sW` 验证 6 符号全部 GLOBAL FUNC 导出（create/destroy/registerTool/start/status/stop）。跨边界仅 jlong + UTF-8 JSON 串，无 Kotlin 对象引用泄漏。

### N2 | 清单权限 | `egm/src/main/AndroidManifest.xml:4`；`demo/src/main/AndroidManifest.xml:4`
- egm AAR 仅声明 `INTERNET`，无多余权限（无相机/定位/存储/前台服务等）；demo 合并后含 `INTERNET`。egm 清单无 `<application>` 元素；demo launcher Activity `exported="true"` 属正常入口配置，无越权导出。`allowBackup` 仅 demo 置 true，SDK 未声明。

### N3 | 布局适配 | `demo/src/main/res/layout/activity_main.xml:7`
- 根布局 `android:fitsSystemWindows="true"`，已核对。

### N4 | consumer 规则随 AAR 下发 | AAR 内 `proguard.txt` 与 `egm/consumer-rules.pro` 逐行一致（已解包核对）；`classes.jar` 含全部 16 个类（EgmServer/Builder/EgmStatus/Companion/EgmException/EgmNative/EgmTool/EgmToolParam/EgmToolCallback/RegistryCallback/ToolRegistry/RegisteredTool/ParamSpec/Base64Url + kotlin_module）；`R.txt` 存在；`jni/arm64-v8a/libegm_jni.so` 9,028,232 B。

### N5 | Maven 产物完整性 | `android/maven/com/elegantgeek/egm/egm/0.1.0/`
- 坐标 `com.elegantgeek.egm:egm:0.1.0`，POM 依赖 `kotlin-reflect:2.4.20` scope `api`，license Apache-2.0；AAR/POM/maven-metadata 的 md5/sha1/sha256/sha512 与实物逐一复算匹配（无篡改/缺校验和）。
- AAR sha256 `2f813a40d83e32ac038d072dc71a3e6ae1f0786733b98ec409bf3919785d0cdb`（2,659,449 B）与 `docs/M3-ANDROID.md:196-197`、`docs/ACCEPTANCE.md:42-43` 一致；demo APK sha256 `d9a7c5eea89474f9f2e770526cb825edd762b62bbef83bbb20f7e32384bf7528`（22,655,977 B）与 ACCEPTANCE 一致；APK 内含 `lib/arm64-v8a/libegm_jni.so`。
- 未生成 Gradle Module Metadata（`.module`），与 `M3-ANDROID.md:216` 已知限制描述一致。

### N6 | 配置 JSON 键两侧对齐 | `EgmServer.kt:111-135` ↔ `egm-core/src/config.rs:229-340`
- `server{name,version,instructions}`、`bind{address,port,path}`、`auth{enabled,token,allowAnonymous}`、`audit{enabled,ringSize,persistPath}`、`session{maxConcurrent,shutdownTimeoutMs}`、`tasks{enabled}` 键名与 core 解析路径一致；core 缺省字段（transport/middleware/quota/metaTools/elicitation/idleTimeoutMs）走默认值，未误传。

### N7 | 异常透传与 CheckJNI 顺序 | `ToolRegistry.kt:66-70`；`egm-jni/src/lib.rs:78-92,138-147`
- `InvocationTargetException` 提取 cause 并包装 `EgmException(message, cause)`，cause 透传不丢；Rust 侧 pending exception 先 `exception_describe()`（诊断）→ `exception_clear()` → 再 `describe_throwable()` 读消息，CheckJNI 顺序正确；`call_method` 返回 Err 与返回后两个分支都查 pending。所有 FFI 入口 `catch_unwind`，panic 不跨 FFI 逃逸。

### N8 | required 推导与注解默认值 | `EgmTool.kt:36-39`；`ToolRegistry.kt:79-80`
- `@EgmToolParam.required` 默认值为 **`true`**（非 false），必填不会被注解默认值拉成可选；Kotlin 可空 / 带默认值参数由 `isOptional || isMarkedNullable` 推导可选，注解 `required` 显式覆盖。已核对默认值无反向错误。

### N9 | 生命周期与并发安全 | `EgmServer.kt:15-94`；`egm-jni/src/lib.rs:22-57,330-340,440-474`
- `start/stop/status/destroy` 由内部锁串行化；`start/stop` 幂等；`destroy` 有内部 `destroyed` 标记 + `LIVE` 存活集合双重防 double-destroy，野句柄直接忽略；句柄表 `inst_from_handle` 增/减强计数配对，未发现 double free / 明显 use-after-free。`stop()` 释放端口；`destroy()` 再释放句柄与 GlobalRef。

### N10 | 回调线程模型 | `egm-jni/src/lib.rs:113-116`；`EgmToolCallback.kt:4-16`
- 回调在 tokio 工作线程触发，native 线程以 `attach_current_thread_as_daemon` 附着，退出自动 detach；KDoc 已要求宿主实现线程安全、切主线程自行派发。

### N11 | 公共 API 面与文档一致 | `docs/M3-ANDROID.md:221-233`；`egm/README.md`；根 `README.md:100-124`
- 文档列出的 `EgmServer`（`start/stop/destroy/close/status` + `port/addr/bearerToken/isRunning`）、`Builder` 全部属性与 `addTool/addTools/build`、`EgmStatus`（`addr/port/running/tools/raw` + `fromJson`）、`EgmException`、两个注解在代码中均存在且可见性匹配；内部类型（EgmNative/EgmToolCallback/RegistryCallback/ToolRegistry/Base64Url）均 `internal`，与文档“不对外暴露”一致。

### N12 | 测试证据 | `android/egm/src/test/kotlin/...`
- `RegistryReflectionTest` 断言参数名来自 Kotlin 元数据（`text/a/b`，无 `arg0/arg1`）、required 集合、echo/add 往返；`JvmSmokeTest` 走真实 JNI 拉起 HTTP 服务并覆盖成功/异常分支/端口释放。测试代码与当前实现行为一致。

---

## 五、复核结论摘要

- 阻塞项 1 个（B1：回调接口/方法未进 consumer 保留规则，release 混淆后回调断裂）。
- 应修项 6 个（M1 配置校验缺失；M2 反射边界与异常包装；M3 主线程阻塞启动；M4 ABI 未收敛；M5 JNI 局部引用泄漏；M6 POM 缺 stdlib）。
- 建议项 7 个（S1–S7）。
- 权限清单、JNI 符号契约、Maven 校验和/哈希、配置键对齐、异常透传、required 默认值、生命周期并发安全、文档 API 面一致性均已核对通过（N1–N12）。
- 未发现 double free / use-after-free / 多余权限 / 清单越权导出；未跑构建与设备，结论基于源码与产物只读核对。
