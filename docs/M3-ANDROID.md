# M3 — Android 层：JNI 单桥 + Kotlin AAR + Demo App

> 里程碑：M3 Android JNI/AAR（SPEC §16.2）。边界：`egm-jni/**`、`android/**`、`docs/evidence/m3/**`。
> 本文档当前口径：**EGM 0.3.0**（Rust workspace 0.3.0；AAR `com.elegantgeek.egm:egm:0.3.0`；demo versionName `0.3.0` / versionCode `3`；egm skill V1.3.0）。**0.3.0 为纯 IPv4 口径，彻底移除 IPv6**；v0.2.0 / v0.1.0 产物与实测记录保留为历史快照，见 §9。

## 1. 模块结构

```
EGM/
├── egm-jni/                      # Rust cdylib（JNI 单桥）
│   ├── Cargo.toml                # cdylib + rlib，name=egm_jni
│   ├── README.md                 # 符号/线程/错误规则
│   └── src/lib.rs                # 6 个 JNI 导出 + 句柄表 + tokio 工作线程
├── examples/
│   ├── egm-demo-server/          # Rust 侧 demo 服务端（强制 Bearer，匿名参数已移除）
│   └── lsposed/                  # LSPosed 模块工程模板（不编译进 AAR，compileOnly xposed api）
│       ├── README.md
│       └── EgmLsposedEntry.kt
└── android/
    ├── settings.gradle.kts       # 模块 :egm / :demo，本地 maven 仓库
    ├── build.gradle.kts          # 根：AGP 8.13.1 + Kotlin 2.4.20
    ├── build-rust.sh             # host debug + NDK 交叉编译 .so 归 jniLibs
    ├── maven/                    # 本地 maven 发布产物（AAR + POM）
    ├── egm/                      # Kotlin SDK 库（AAR）
    │   ├── README.md             # 面向接入方的使用说明
    │   ├── consumer-rules.pro    # 保留注解/公共 API 的混淆规则（无 EgmIpFamily keep）
    │   └── src/main/kotlin/com/elegantgeek/egm/
    │       ├── EgmTool.kt         # @EgmTool / @EgmToolParam
    │       ├── EgmNative.kt       # internal external 声明（6 符号）
    │       ├── EgmToolCallback.kt # JNI→Kotlin 回调接口
    │       ├── ToolRegistry.kt    # 反射扫描 + 描述符生成 + 入参分发/出参序列化
    │       ├── EgmServer.kt        # 门面：Builder / start / stop / status / destroy
    │       ├── EgmStatus.kt       # 状态数据类（addr/port/addrs/mode/path/running/tools/raw）
    │       ├── EgmNetworkMode.kt  # 三模式 sealed class：Loopback / Selected(ips) / All
    │       ├── EgmNetworks.kt      # 网卡枚举（仅 IPv4）：EgmNetworkAddress / EgmNetworkInterface
    │       ├── EgmClientPrompt.kt  # AI 客户端配置提示词生成（固定头 + 端点 + Bearer）
    │       ├── EgmToken.kt         # token 生成（egm_ + base64url(32B)）与脱敏
    │       ├── EgmTargetProcess.kt  # 主进程判断 + Holder（单例/防重复启动/停止）
    │       ├── EgmException.kt
    │       ├── RegistryCallback.kt
    │       └── Base64Url.kt        # 无依赖 base64url（自动 token）
    └── demo/                     # 验证用例 App（非产品主体）
        └── src/main/.../demo/    # DemoTools（echo/add/failing）+ MainActivity（模式单选/网卡勾选/提示词复制）
```

> 0.3.0 起 `EgmIpFamily` 已删除；`EgmNetworks` 仅枚举 / 校验 IPv4 地址，地址族不再对外暴露。

## 2. 构建命令

环境：JDK 17、Android SDK（platforms android-35、build-tools 35.0.0）、NDK r27c、cargo-ndk 3.5.1。

### 2.1 Rust（host 冒烟 + Android 交叉编译）

```bash
# host x86_64 cdylib（JVM 冒烟加载，不进 AAR）
cargo build -p egm-jni

# Android ABI（基线至少 arm64-v8a；其余 ABI 见 §7 注）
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
./gradlew :egm:testDebugUnitTest        # JVM 全量单测（31 例，加载 host .so）
./gradlew :egm:publishReleasePublicationToMavenRepository   # 发布本地 maven
```

## 3. 引用方式（接入方）

### 3.1 仓库与坐标

本地 maven 仓库目录 `android/maven`，坐标：

- groupId：`com.elegantgeek.egm`
- artifactId：`egm`
- version：`0.3.0`（历史版本 `0.1.0` / `0.2.0` 仍保留在 maven 仓库目录中）

```kotlin
// settings.gradle.kts → dependencyResolutionManagement.repositories
// 本仓库内仓库目录为 android/maven；外部工程按实际拷贝位置填写绝对/相对路径
maven { url = uri("${rootProject.projectDir}/maven") }

// 模块依赖
dependencies {
    implementation("com.elegantgeek.egm:egm:0.3.0")
}
```

直接引用 AAR：

```kotlin
dependencies {
    implementation(files("libs/egm-0.3.0.aar"))
}
```

**基线要求**：minSdk 24；compileSdk 35；JVM 17 编译；ABI 内含 `arm64-v8a`（其余 ABI 可选，见 §7 注）。运行时依赖 `kotlin-reflect:2.4.20`（POM 已声明为 `api` scope），另显式依赖 `kotlin-stdlib:2.4.20`（api）。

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
    networkMode = EgmNetworkMode.Loopback        // 默认：仅回环 127.0.0.1；可选 Selected(ips) / All
    // token 留空 → 启动时自动生成 egm_… 高熵 token；SDK 强制 Bearer，不允许匿名
    addTool(MyTools())
}.build()

Thread {                                          // start/stop/destroy 阻塞，禁主线程
    server.start()
    // UI 展示：EgmToken.mask(server.bearerToken) 脱敏；复制按钮写入剪贴板
    // 提示词：EgmClientPrompt.build(server)（固定模板全部由 SDK 生成）
}.start()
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
| `status` | `handle: Long` | `String`（JSON） | 实际 mode/addrs/addr/port/path/endpoint/tools 等（纯 IPv4） |
| `destroy` | `handle: Long` | 无 | 先 stop，再释放句柄与全局引用；幂等防 double-destroy |

### 5.2 规则

- 跨边界仅 UTF-8 JSON 字符串 + 不透明 `jlong` 句柄；无宿主对象引用泄漏到 native。
- 工具回调在 tokio 工作线程触发；native 线程以 daemon 附着 JVM，退出自动 detach。宿主实现必须线程安全，需切主线程由实现自行派发。
- Kotlin 异常被捕获（pending exception 清除）转为 `Err(String)`，内核包装为 L2 `INTERNAL` 信封；不允许 panic / Java 异常跨 FFI 逃逸。所有 FFI 入口 `catch_unwind`。
- **CheckJNI 顺序约束**：拿到 pending 异常后必须先 `exception_clear()`，再调用任何其他 JNI 方法（`call_method`/`GetObjectClass`/`getMessage` 等）；带 pending exception 调 JNI 在 Android debuggable（CheckJNI 开启）下直接 abort。`exception_describe()` 为诊断打印，允许在 clear 之前调用。
- 句柄经存活集合校验；野句柄 / 重复 destroy 直接忽略。
- 回调返回：合法 JSON 原样作为 data 载荷；空串 → `null`；非 JSON 文本包装为 `{"text": "..."}`。

## 6. 0.3.0 冒烟实测结果

> 证据目录：`docs/evidence/m3/`。下表按实测回填；未测项如实标注“未实测”。0.3.0 本轮**未使用 adb、未做真机复测**；历史真机证据见 §9。

### 6.1 自动化测试与产物核对（0.3.0，2026-12-25）

| 验证项 | 结果 | 证据 / 说明 |
| --- | --- | --- |
| Rust 工作区单测 | ✅ 通过 | `cargo test --workspace --offline`：单测 **65**（egm-core 21 + egm-host 22 + egm-middleware 22）+ doctest 3，**failed=0**；`cargo build` / `cargo doc --no-deps` 通过；`clippy` 0 error（warning 与 0.2.0 基线同类，无新增类别） |
| JVM 全量单测 | ✅ 通过 | **31 例全绿**，0 failures / 0 errors：`JvmSmokeTest` 1、`RegistryReflectionTest` 13、`EgmNetworksTest` 6、`EgmClientPromptTest` 5、`EgmTargetProcessTest` 3、`EgmTokenTest` 3 |
| JVM 宿主冒烟（initialize / tools/list / echo / add / failing 异常分支 / stop 端口释放） | ✅ 通过 | `docs/evidence/m3/jvm-smoke/`：`TEST-com.elegantgeek.egm.JvmSmokeTest.xml`（tests=1，failures=0/errors=0）、`TEST-com.elegantgeek.egm.RegistryReflectionTest.xml`（tests=13，failures=0/errors=0）；`01`–`05` 请求/响应落盘；`SMOKE-RESULT.md` |
| JvmSmokeTest 0.3.0 断言 | ✅ 通过 | loopback 启动后 `status.mode=="loopback"`、`addrs == ["127.0.0.1:<port>"]` 且 `size==1`（绝无 IPv6 / 方括号）；提示词含固定头、回环端点 `http://127.0.0.1:<port>/mcp`、Bearer token，且不含 `[::` / `::1`；5 场景 HTTP 200；stop 后端口释放；stdout 不打印 token |
| arm64-v8a 交叉编译（`EM_AARCH64` 动态库，6 个 JNI 符号导出） | ✅ 通过 | `android/egm/src/main/jniLibs/arm64-v8a/libegm_jni.so`；`llvm-readelf -h` = ELF64 / AArch64 / DYN，6 个 JNI 符号 |
| AAR 打包（classes.jar + `jni/arm64-v8a/*.so` + AndroidManifest + consumer proguard） | ✅ 通过 | `egm/build/outputs/aar/egm-release.aar` |
| 本地 maven 产物（AAR + POM，含 kotlin-stdlib + kotlin-reflect api 依赖） | ✅ 通过 | `android/maven/com/elegantgeek/egm/egm/0.3.0/`；`maven-metadata.xml` latest/release=`0.3.0`（versions 含 `0.1.0` + `0.2.0` + `0.3.0`）；8 个校验和一致 |
| Demo APK 构建（含 arm64 .so、INTERNET 权限） | ✅ 通过 | `demo/build/outputs/apk/debug/demo-debug.apk`，`lib/arm64-v8a/libegm_jni.so`，无其他 ABI |
| 真机安装 / 真机 UI / 真机 HTTP 探测 | ⬜ 未实测 | 0.3.0 未用 adb；IPv4-only loopback/selected/all 真机网络、demo 新 UI、LSPosed 注入、强制 token 真机行为均待装机复测（见 §7） |

**0.3.0 产物清单（2026-12-25 构建）**：

| 产物 | 路径 | 大小（B） | sha256 |
| --- | --- | --- | --- |
| Release AAR | `android/egm/build/outputs/aar/egm-release.aar` | 2,702,039 | `c86161d932f0f9b26b3c13aef4e3655998598ecba28d6b0fd688a7bb9cd8ac7f` |
| 本地 maven AAR | `android/maven/com/elegantgeek/egm/egm/0.3.0/egm-0.3.0.aar` | 2,702,039 | 与 release AAR 同摘要（`c86161d9…c7f`） |
| maven POM | `android/maven/.../egm-0.3.0.pom` | 1,087 | `ad805d2ea79f391cdd251f03c5e41d865e8707bf2f3d49f1649ea89baaf2a028` |
| Demo debug APK | `android/demo/build/outputs/apk/debug/demo-debug.apk` | 13,684,918 | `5e08f7f8fed186e3a41b0fbe5a89b4719e63671058042dcf6502a4b7f2492a11` |
| 原生库（AAR / APK 内） | `jni/arm64-v8a/libegm_jni.so` | 9,070,016 | `59c785fddf94aa0cc2da7720dafc6376d0542e2194a33b8e1330e06c3e447271`；ELF64 / AArch64 / DYN，6 个 JNI 符号 |

- AAR 内：`classes.jar` 57,888 B；`proguard.txt` 2,232 B；`jni/arm64-v8a/libegm_jni.so` 9,070,016 B，共 8 条目。
- POM：坐标 `com.elegantgeek.egm:egm:0.3.0`，packaging `aar`，license Apache-2.0；依赖 `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`（均 api scope）。
- APK：`uses-permission INTERNET`；`native-code: 'arm64-v8a'`（仅 arm64）。
- 证据计数：m3 仍 85 文件，总证据仍 604（egm-proto 31 / m2-core 110 / m2-libs 7 / interop 192 / m3 85 / mt-mcp 179）；jvm-smoke 的 15 个请求/响应文件被 0.3.0 覆盖重写，目录 18 文件不变；无 token 落盘（stdout 不打印 token，证据负载中不含 token）。

### 6.2 0.3.0 Android / 网络 / 安全实现要点

#### 网络模式三选一（纯 IPv4，互斥，默认 loopback）

- **`loopback`**：只绑 `127.0.0.1`（不再绑 `::1`）。
- **`selected`**：只绑勾选 IPv4 + 回环（去重；空列表退化回环）；未勾选 IP 端口不开。勾选 IP 经 `EgmNetworks.validateIpLiteral` 校验，只接受 IPv4 字面量，拒绝 IPv6 / 方括号 / 主机名 / `0.0.0.0` / `169.254.0.0/16`（链路本地）/ `224.0.0.0/4`（组播）/ `255.255.255.255`（广播）。
- **`all`**：仅绑 `0.0.0.0` 单 listener（无 `[::]`、无 IPv6 降级）。
- **统一端口**：`port=0` 时首绑 `:0` 回读端口、其余同端口；`port>0` 遇占用在 `preferred..preferred+4` 递增重试；任一失败整组回滚并报带 `ip:port` 的错误。多 listener 共享同一 axum Router，watch 通道优雅关闭全部 listener。
- **配置 JSON**：`network.mode`（`loopback` / `selected` / `all`）+ `network.selectedIps`（selected 模式勾选 IPv4 字面量列表）；缺 `network` 由旧 `bind.address` 推导：`""` / `127.0.0.1` / `localhost` → loopback；`0.0.0.0` → all；其余 → selected 并回灌 IPv4 校验；`::1` / `::` 作为 `bind.address` 在配置解析即报错。
- 实现：`egm-host/src/port.rs`（socket2 绑定层）、`egm-core/src/{config.rs,server.rs,handler.rs}`（装配/状态层）。

#### 强制 Bearer token

- `auth.enabled=false` 或 `auth.allowAnonymous=true` 时 `start_http` 直接报错；不允许匿名启动。
- token 缺省 / 空白自动生成 `egm_` + base64url(32B)（`TokenVault::generate`）；`EgmServer.token()` / `RunningServer::token()` 可读；status JSON **不含** token。
- Kotlin 侧：`EgmToken.generate()` / `EgmToken.mask()`；demo 只显示脱敏 token，完整值由用户主动点复制；JVM smoke stdout 不打印 token。
- `examples/egm-demo-server` 不传 `--token` 时由 SDK 自动生成 `egm_…`。

#### Host / Origin / DNS-rebinding 防护

- `loopback` / `selected`：Host 白名单 = 实际绑定 IPv4 + `localhost`；`AccessPolicy::evaluate_host` 在**鉴权层之前**校验（中间件层序：policy → auth → concurrency → rmcp），坏 Host 403；同时把白名单传给 rmcp `with_allowed_hosts`。
- `all`：显式 `disable_allowed_hosts()`（policy `allowed_hosts` 留空），依赖强制 token + 可选 Origin 白名单 + 显式开启 / 风险提示缓解；不沿用默认 loopback 白名单静默对外。
- Origin 沿用 `access.allowedOrigins`（空 = 不校验）。
- rmcp 3.16 默认 `max_request_body_bytes = 4 MiB`，超限 413；EGM 继承该默认值。

#### status JSON（0.3.0，纯 IPv4）

- `addrs` 仅 IPv4 `ip:port`：loopback 恰 `["127.0.0.1:P"]`；all 恰 `["0.0.0.0:P"]`；selected = `127.0.0.1:P` + 勾选 IPv4。
- 保留 `mode`、`path`、`addr`（首地址无括号）、`port`、`endpoint`（无方括号）；其余字段：`status/name/version/transport/tools/toolCount/audit/concurrentRequests/maxConcurrent/uptimeMs/capabilities`。

#### Kotlin API 一览（0.3.0）

| 类型 | 说明 |
| --- | --- |
| `EgmNetworkMode` | sealed class：`Loopback` / `Selected(ips: List<String>)` / `All`；`wireName` = `loopback`/`selected`/`all` |
| `EgmNetworks` | `list()` / `loopback()` / `allAddresses()` / `validateIpLiteral(raw)`；**仅 IPv4**；`EgmNetworkAddress`、`EgmNetworkInterface`（`EgmIpFamily` 已删除） |
| `EgmNetworkAddress` | 数据类 `(address, interfaceName, displayName, isLoopback)`；`endpoint(port, path)` 拼 `http://<ipv4>:<port><path>`，无 `family` / `urlHost`、无方括号 |
| `EgmClientPrompt` | `HEADER` 固定头；`build(server)`；纯函数 `build(mode, addrs, port, path, token, currentIps = allAddresses())`；all 过滤只排除 `0.0.0.0` |
| `EgmToken` | `generate()` / `mask(token)` |
| `EgmTargetProcess` | `isMainProcessOf(targetPackage, processName)`；`Holder { get() / start(targetPackage, processName, builder) / stop() }` |
| `EgmServer.Builder` | `version` 默认 `0.3.0`；`networkMode` 默认 `Loopback`；无 `host` / `allowAnonymous` |
| `EgmServer` | 只读属性 `addrs` / `path` / `networkMode`；`bearerToken` 启动后为非空 `String` |
| `EgmStatus` | `addrs` / `mode` / `path`；`addrs` 仅 IPv4 |

#### Demo UI（0.3.0）

- ScrollView 布局；模式单选：仅回环（默认）/ 按网卡勾选 / 允许所有网卡。
- “按网卡勾选”展示 `EgmNetworks.list()` 的 CheckBox，文案 `接口名 · IPv4地址`（无地址族）；非 selected 模式勾选框置灰禁用。
- “All”模式显示风险提示；按钮：Start / Stop / 复制 AI 配置提示词（仅调 `EgmClientPrompt.build(server)`）/ 复制 Token。
- 状态区显示 running / mode / addrs / port / 脱敏 token / tools；后台线程与 `destroyed` / `starting` 并发保护保留；复制提示词 / 脱敏 / 线程保护与 0.2.0 一致。

#### LSPosed 场景

普通应用与 LSPosed 模块两套接入说明、进程模型、Token 跨进程约定与防重复启动见 [`docs/LSPOSED.md`](LSPOSED.md)（0.3.0 口径）；可复制模板见 `examples/lsposed/`（依赖 compileOnly xposed api，不随 AAR 编译发布）。`EgmTargetProcess` 为该场景提供主进程判断与 `Holder` 单例辅助。

## 7. 已知限制 / 未完成项

- 数据类 / 自定义对象入参出参未做结构化 Schema 映射，暂用 `Map`/`List`/原始类型。
- 工具方法仅支持普通阻塞方法；**suspend 函数、vararg 参数在扫描期即报错**。支持形参类型：`String`、`Int`/`Long`、`Double`/`Float`/`Number`、`Boolean`、`List<*>`、`Map<*, *>`；其余集合实现类（`ArrayList`/`LinkedList`/`Array` 等）按透传处理，不单独推导 schema。
- 本期 ABI 仅出 `arm64-v8a`；`armeabi-v7a`/`x86_64` 未打包，其他架构需在 `build-rust.sh` 的 `ABIS` 追加并交叉编译。
- 前台保活服务、通知渠道由宿主 App 按需实现；本版本未内置 `EgmForegroundService`。
- 工具描述变更需重启服务生效（无 `tools/list_changed` 推送）。
- 本地 maven 仅发布 AAR + POM（`kotlin-stdlib` + `kotlin-reflect` 2.4.20，scope `api`），未生成 Gradle Module Metadata（`.module`）；接入方以 POM 解析即可。
- **0.3.0 未实测项（不宣称通过）**：IPv4-only loopback / selected / all 模式真机网络可达性、demo 新 UI（无地址族文案）装机表现、LSPosed 注入目标应用主进程、强制 token 真机行为；均需新 APK 装机后另行复测。
- `tokenTtlMs`（`auth.tokenTtlMs`）为预留配置项，0.3.0 尚未生效；请求体上限沿用 rmcp 默认 4 MiB（413），未提供应用层可调开关。
- 回环枚举不到时 `EgmNetworks.loopback()` 固定退回 `127.0.0.1`。
- 其余见 SPEC §16.3 红线：未编译/未调通项标注“未实测”，不宣称已通过。

## 8. SDK 对外 API 面

### Kotlin（AAR，包 `com.elegantgeek.egm`）

| 成员 | 类型 | 说明 |
| --- | --- | --- |
| `@EgmTool` | 方法注解 | `name/title/description/readOnly/destructive/idempotent/openWorld` |
| `@EgmToolParam` | 参数注解 | `description/required` |
| `EgmServer` | 门面类 | `start()/stop()/destroy()/close()/status()`；只读属性 `isRunning/bearerToken/port/addr/addrs/path/networkMode` |
| `EgmServer.Builder` | 装配器 | 属性 `name/version/instructions/token/networkMode/port/path/auditRingSize/auditPersistPath/taskEnabled/maxConcurrent/shutdownTimeoutMs`；方法 `addTool(vararg)/addTools(List)/build()`；`version` 默认 `0.3.0` |
| `EgmStatus` | 数据类 | `addr/port/addrs/mode/path/running/tools/raw`；companion `fromJson(String)`；`addrs` 仅 IPv4 |
| `EgmNetworkMode` | 三模式 | `Loopback` / `Selected(ips)` / `All`；`wireName` |
| `EgmNetworks` | 网卡枚举（仅 IPv4） | `list()/loopback()/allAddresses()/validateIpLiteral(raw)` |
| `EgmNetworkAddress` | 数据类 | `address/interfaceName/displayName/isLoopback`；`endpoint(port, path)`；无 `family` / `urlHost` |
| `EgmNetworkInterface` | 数据类 | `name/displayName/addresses` |
| `EgmClientPrompt` | 提示词生成 | `HEADER`；`build(server)`；`build(mode, addrs, port, path, token, currentIps)` |
| `EgmToken` | 凭据工具 | `generate()` / `mask(token)` |
| `EgmTargetProcess` | 进程辅助 | `isMainProcessOf(targetPackage, processName)`；`Holder { get()/start(...)/stop() }` |
| `EgmException` | 异常 | `message/cause`，native/启动失败/句柄无效/工具重名等运行时错误 |

> 内部类型（`EgmNative`/`EgmToolCallback`/`RegistryCallback`/`ToolRegistry`/`Base64Url`）不对外暴露；接入方仅依赖上表公共面。`EgmIpFamily` 已在 0.3.0 删除，旧接入方不得再引用。

### Rust（`egm-jni` crate）

- 导出 6 个 `Java_com_elegantgeek_egm_EgmNative_*` 符号；对内消费 `egm-core` 的 `EgmServerBuilder / ToolRegistration / ToolHandler / RunningServer`。
- 0.3.0 Rust 侧绑定/回读签名为 IPv4：`BoundHttpListeners.listeners: Vec<(Ipv4Addr, TcpListener)>`、`bind_http_listeners(ips: &[Ipv4Addr], ...)`、`format_socket(ip: Ipv4Addr, port)`、`set_actual_addrs(Vec<SocketAddrV4>)`；`validate_selected_ip(&str) -> anyhow::Result<Ipv4Addr>`、`resolve_listen_ips() -> anyhow::Result<Vec<Ipv4Addr>>`；`bind_http_listener` / `pick_free_port` 的 `host` 也只接受 IPv4 字面量（拒绝 IPv6 / 主机名 / 空串）。
- 不对外暴露额外 Rust API；宿主经 JNI JSON 边界接入。

## 9. 历史快照（保留，非当前口径）

### 9.1 v0.2.0 历史（2026-12-22）

> **历史章节**：以下产物、实测数字与 IPv6 双栈描述（`::1` / `[::]` / `IPV6_V6ONLY`）均对应 v0.2.0 构建；0.3.0 已彻底移除 IPv6，当前口径见上文 §1–§8。

- **版本 / 坐标**：Rust workspace 0.2.0；AAR `com.elegantgeek.egm:egm:0.2.0`；demo versionName `0.2.0` / versionCode `2`；egm skill V1.1.0。
- **历史测试口径**：Rust 单测 65（core 22 + host 21 + middleware 22）+ doctest 3；JVM 30 例（`JvmSmokeTest` 1 / `RegistryReflectionTest` 13 / `EgmNetworksTest` 5 / `EgmClientPromptTest` 5 / `EgmTargetProcessTest` 3 / `EgmTokenTest` 3）。
- **历史产物**：Release/maven AAR 2,710,430 B（sha256 `1d199762588d5fe7db9c5f50da0ec6924e62b0dcb7131d07ecb07956443b59f5`）；POM 1,087 B（`2e3deeb6522799d22a0f2902097d94edee7a00769a30be69d620ed23bea14fda`）；Demo APK 13,708,246 B（`671c224ed4f804454ebe3bec0040d11b0cc1d10b9ff057f495c25c838c42a9ac`）；内嵌 `.so` 9,076,960 B（`b32b778397b09f5fa54ad12cbfbdf8716cf522c5f930c98eaa17d3a46a5cf406`）。
- **历史 API**：当时 `EgmIpFamily`（IPV4/IPV6）、`EgmNetworkAddress.family` / `urlHost`、`bind_unspecified_listeners` / `ipv6_loopback_available` 尚在；loopback 可绑 `::1`，all 可绑 `[::]`。这些在 0.3.0 均已删除。
- **历史未实测**：0.2.0 同样未用 adb 真机复测；selected/all 真机网络、demo 新 UI、LSPosed 注入、强制 token 真机行为待装机复测。

### 9.2 v0.1.0 历史（2026-12-20）

- **历史产物**：Release/maven AAR 2,662,674 B（sha256 `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369`）；Demo APK 22,660,209 B（sha256 `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd`）；内嵌 `.so` 9,032,464 B（sha256 `9766ec0643ddb757b38ee10d6dce4b85e5a1222bb461e761499eb36d7c4b4f9a`）。
- **历史真机证据**：`docs/evidence/m3/device-smoke-run4/`（5/5 HTTP 200，initialize/tools/list/echo/add/failing）对应 v0.1.0 最终版 APK；更早轮次 `device-smoke-run/`、`device-smoke-run2/`、`device-smoke-run3/` 一并保留。v0.1.0 真机工具集为 demo 前端 5 工具；与 interop 对照的 Rust demo-server 6 工具属不同前端，不可直接对照。
- **历史测试口径**：v0.1.0 JVM 冒烟 12 例（`JvmSmokeTest` 1 + `RegistryReflectionTest` 11）；Rust 单测 48 + doctest 3。
- **历史 m2-core 证据**：`22-no-token` / `23-bad-token` / `24-bad-origin` / `25-concurrency-0` 等旧鉴权 / Origin / 并发场景作为 v0.1.0 历史快照保留，未重生成；0.2.0 起拒绝 `allowAnonymous` 配置。
- **v0.1.0 复核修复记录**（JNI 句柄表 TOCTOU、consumer 规则回调保留、参数名 `KParameter.name`、CheckJNI pending-exception 顺序、启动/销毁竞态、ABI 收敛、POM stdlib、`@Volatile` 可见性等）见 `docs/REVIEW.md` v0.1.0 章节与 `docs/ACCEPTANCE.md` 历史章节；对应源码修复已在后续版本保留。
