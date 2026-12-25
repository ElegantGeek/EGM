# EGM — Elegant Geek MCP Server SDK

面向 Android（兼顾桌面 / 测试）的通用 **MCP 服务端 SDK**：只做 MCP 协议与服务自身能力、中间件约定和宿主层基础件，**不内置任何业务工具**；业务工具由宿主 App / 上层集成方注册。

- 协议底座：官方 Rust SDK [`rmcp`](https://github.com/modelcontextprotocol/rust-sdk) 3.16（server 侧），不自研 JSON-RPC / schema / 传输，不 fork rmcp。
- 形态：4 个 Rust crate（core / middleware / host / jni）+ 1 个 Kotlin AAR（`com.elegantgeek.egm:egm`）+ 验证用例（Rust demo server、Android demo APK、interop 对照探针、LSPosed 接入模板）。
- 许可证：Apache-2.0；版本 `0.3.0`（Rust workspace / Android AAR / demo APK 同版本；demo `versionName 0.3.0` / `versionCode 3`）。
- 网络口径：**纯 IPv4**（0.3.0 破坏性变更，已移除 IPv6 / 双栈 / 方括号解析）；`egm` skill `V1.3.1`。
- 仓库：[github.com/ElegantGeek/EGM](https://github.com/ElegantGeek/EGM)（Releases 提供 AAR / maven / demo APK / 源码包；已发布最新仍为 v0.2.0，0.3.0 尚未发版）。

## 特性

| 层 | 能力 |
| --- | --- |
| 协议内核（`egm-core`） | 动态工具 / 资源 / 资源模板 / 提示 / 补全登记；Streamable HTTP（单端点 `/mcp`）与 stdio 双传输；`server/discover`（2026-07-28 无状态路径）与 `initialize` 兼容；强制 Bearer 鉴权（401 / 403 / 503）；分页 cursor、乐观锁 `targetVersion`、preview→apply dryRun、nextActions、MRTR elicitation、Tasks（get / update / cancel）、进度与取消通知、审计落盘 + 脱敏；两个可选内置元工具 `egm_server_status` / `egm_audit_tail`。 |
| 中间件（`egm-middleware`） | 统一结果信封（`Envelope` / `ErrorObject` / `Issue` / `Diagnostics`）、分页游标与查询指纹、乐观锁版本校验、preview/apply 变更计划、nextActions、最小 JSON Schema 校验（pattern 手写子集）。 |
| 宿主层（`egm-host`） | 多地址统一端口绑定（loopback / selected / all 三模式，纯 IPv4，失败整组回滚）、访问策略（Host / 路径 / Origin 白名单，Host 校验先于鉴权，防 DNS rebinding）、审计环形日志（JSONL 持久化 + 脱敏）、Token 保险库（摘要存储、常量时间比对；轮换预留）、并发在途闸门。 |
| Android（`android/egm`，Kotlin AAR） | `@EgmTool` / `@EgmToolParam` 注解反射注册；`EgmServer` 门面（Builder / start / stop / status / destroy / close）；`EgmStatus` / `EgmException`；`EgmNetworkMode` / `EgmNetworks`（IPv4 网卡枚举与 IP 校验）、`EgmClientPrompt`（AI 配置提示词）、`EgmToken`（生成 / 脱敏）、`EgmTargetProcess`（LSPosed / 多进程宿主）；经 JNI 单桥（`libegm_jni.so`）接入内核；minSdk 24 / compileSdk 35 / JDK 17，ABI 基线 `arm64-v8a`。 |

## 架构

```
┌──────────────────────── Android App（宿主）──────────────────────────────┐
│  Kotlin/Java 业务工具持有类                                                │
│    @EgmTool fun addNote(text: String): Map<String, Any?>                 │
│    EgmServer.Builder().addTool(MyTools()).build().start()                 │
│                │                                                          │
│                ▼                                                          │
│  com.elegantgeek.egm  EgmServer / EgmStatus / EgmException / ToolRegistry│
│                │  JSON 字符串 + jlong 句柄（JNI 边界，无对象跨边界泄漏）  │
│                ▼                                                          │
│  libegm_jni.so（egm-jni，6 个 JNI 导出符号）                              │
└────────────────┼─────────────────────────────────────────────────────────┘
                 ▼
┌──────────────── Rust 内核 ───────────────────────────────────────────────┐
│  egm-core（EgmServerBuilder / EgmServer / RunningServer / EgmHandler）    │
│    ├── egm-middleware：envelope / next_action / pagination / optimistic  │
│    │                    / preview / schema                                │
│    └── egm-host：port / policy / audit / token / concurrency              │
│    └── rmcp 3.16：JSON-RPC 2.0、stdio / Streamable HTTP、会话与协商      │
└───────────────────────────────────────────────────────────────────────────┘
```

## SDK 对外 API 面

### Rust（crate 名按 lib.rs 导出）

#### `egm-core`（`egm_core`）

- 构造与运行：`EgmServerBuilder`（`new` / `from_config_json` / `bearer_token` / `bind_addr` / `network` / `listen_loopback` / `listen_all` / `listen_selected` / `instructions` / `register_tool` / `register_resource` / `register_template` / `register_prompt` / `register_completion` / `build`）、`EgmServer`（`handler` / `registry` / `status_json` / `serve_stdio` / `serve_http` / `start_http` / `token`）、`RunningServer`（`addr` / `port` / `addrs` / `mode` / `token` / `status_json` / `wait` / `shutdown`）、`EgmHandler`（`set_actual_addrs` / `status_json` / `audit`）。
- 网络配置：`NetworkMode{Loopback,Selected,All}`（`as_str` / `parse`）、`NetworkConfig{mode,selected_ips}`（`from_legacy_address`）、`validate_selected_ip -> Result<Ipv4Addr>`、`EgmConfig.network` / `EgmConfig::resolve_listen_ips -> Result<Vec<Ipv4Addr>>`；纯 IPv4，`bind_addr` 仅解析 `host:port`（IPv4 / localhost）。
- 登记模型：`ToolRegistration`、`ResourceRegistration`、`ResourceTemplateRegistration`、`PromptRegistration`、`CompletionRegistration`、`ToolEntry`、`SharedRegistry`、`ToolHandler`（`Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>`）、`ToolFuture`。
- 配置：`EgmConfig`、`EgmServerConfig`、`AuthConfig`、`AccessConfig`、`AuditConfig`、`MiddlewareConfig`、`MetaToolsConfig`、`QuotaConfig`、`SessionConfig`、`Transport`。
- 复用导出：中间件与宿主层类型（见下两节）在 core 薄转发导出；审计 `AuditLog`（别名 `Audit`）、`AuditEventKind`。
- 完整参考：[`docs/CORE-API.md`](docs/CORE-API.md)。

#### `egm-middleware`（`egm_middleware`）

- 信封：`Envelope`、`ErrorObject`、`Issue`、`IssueCode`、`Severity`、`Diagnostics`、`to_call_tool_result`、`invalid_argument_envelope`。
- 分页：`PaginationRequest`、`PaginateResult`、`PageInfo`、`CursorPayload`、`CursorError`、`encode_cursor`、`decode_cursor`、`paginate`、`query_fingerprint`。
- 乐观锁：`check_target_version`、`new_target_version`、`version_mismatch_envelope`、`VersionMismatch`。
- 预览：`ChangeItem`、`PreviewMode`、`PreviewPlan`。
- 建议动作：`NextAction`、`NextActionPurpose`。
- 校验：`validate_args`、`cap_issues`。
- 参考：[`docs/MIDDLEWARE-HOST.md`](docs/MIDDLEWARE-HOST.md)。

#### `egm-host`（`egm_host`）

- `AccessPolicy` / `AccessPolicyConfig`（`allowed_hosts`）/ `PolicyDeny`；`evaluate_path` / `evaluate_host` / `evaluate_origin`；`AuditStore` / `AuditEntry` / `AuditEventKind`；`TokenVault` / `TokenRecord`；`ConcurrencyGate`；`bind_http_listeners`（`&[Ipv4Addr]` 统一端口，失败整组回滚）/ `bind_http_listener`（`host` 仅接受 IPv4 字面量，拒绝 IPv6/主机名）/ `pick_free_port`（同上）/ `format_socket(ip: Ipv4Addr, port)`；`BindError` / `BoundHttpListeners`（`listeners: Vec<(Ipv4Addr, TcpListener)>`）。

#### `egm-jni`（`egm_jni`）

- 6 个导出符号：`Java_com_elegantgeek_egm_EgmNative_{create,registerTool,start,stop,status,destroy}`；对内消费 `egm-core`，不对外暴露额外 Rust API。

### Kotlin / Android（包 `com.elegantgeek.egm`，AAR `egm-0.3.0`）

| 成员 | 类型 | 说明 |
| --- | --- | --- |
| `@EgmTool` | 方法注解 | `name` / `title` / `description` / `readOnly` / `destructive` / `idempotent` / `openWorld`。 |
| `@EgmToolParam` | 参数注解 | `description` / `required`（必填覆盖）。 |
| `EgmServer` | 门面类 | `start()` / `stop()` / `destroy()` / `close()` / `status()`；只读属性 `isRunning` / `bearerToken` / `port` / `addr` / `addrs` / `path` / `networkMode`。 |
| `EgmServer.Builder` | 装配器 | 属性 `name` / `version`（默认 `0.3.0`）/ `instructions` / `token` / `networkMode`（默认 `Loopback`）/ `port` / `path` / `auditRingSize` / `auditPersistPath` / `taskEnabled` / `maxConcurrent` / `shutdownTimeoutMs`；方法 `addTool(vararg)` / `addTools(List)` / `build()`。 |
| `EgmNetworkMode` | sealed | `Loopback` / `Selected(ips)`（IPv4 字面量列表）/ `All`；`wireName` 对齐 `network.mode`。 |
| `EgmNetworks` | 枚举工具 | `EgmNetworkAddress`（`address` / `interfaceName` / `displayName` / `isLoopback` / `endpoint(port,path)`）、`EgmNetworkInterface`；`list()` / `loopback()` / `allAddresses()` / `validateIpLiteral(raw)`（仅 IPv4）。 |
| `EgmClientPrompt` | 提示词构造 | `HEADER`；`build(server)` / `build(mode, addrs, port, path, token, currentIps=...)`。 |
| `EgmToken` | 令牌工具 | `generate()` / `mask(token)`（展示脱敏）。 |
| `EgmTargetProcess` | 多进程辅助 | `isMainProcessOf(targetPackage, processName)`；`Holder{get/start/stop}` 目标主进程内单例。 |
| `EgmStatus` | 数据类 | `addr` / `port` / `addrs`（IPv4 `host:port`）/ `mode` / `path` / `running` / `tools` / `raw`；`EgmStatus.fromJson(String)`。 |
| `EgmException` | 异常 | `message` / `cause`；native 创建 / 启动失败、句柄无效、配置非法、工具重名等运行时错误。 |

> 内部类型（`EgmNative` / `EgmToolCallback` / `RegistryCallback` / `ToolRegistry` / `Base64Url`）不对外暴露。后台保活 / 前台服务 / 通知渠道属范围外事项，由宿主 App 或专门项目负责，SDK 不内置 `EgmForegroundService`。
>
> **两种接入场景**：普通应用直接嵌入自身进程（场景 A）；LSPosed 模块必须注入目标应用主进程（场景 B）。进程模型、初始化位置、生命周期与 Token 安全分开说明，见 [`docs/LSPOSED.md`](docs/LSPOSED.md) 与 [`examples/lsposed/`](examples/lsposed/) 模板，勿混写。

## 引用方式

### Rust（Cargo）

本地工作区路径引用（随仓源码）：

```toml
[dependencies]
egm-core = { path = "egm-core", version = "0.3.0" }
egm-middleware = { path = "egm-middleware", version = "0.3.0" }
egm-host = { path = "egm-host", version = "0.3.0" }
```

> 发布期：`egm-core` / `egm-jni` / `egm-demo-server` 依赖内部 sibling，需 sibling 先发布到注册索引后再按版本依赖打包（见 [`docs/ACCEPTANCE.md`](docs/ACCEPTANCE.md) 打包约束）。

### Android（Gradle，本地 maven）

本地 maven 仓库目录 `android/maven`，坐标 `com.elegantgeek.egm:egm:0.3.0`（旧 `0.1.0` / `0.2.0` 目录保留）：

```kotlin
// settings.gradle.kts → dependencyResolutionManagement.repositories
maven { url = uri("${rootProject.projectDir}/maven") }

// 模块依赖
dependencies {
    implementation("com.elegantgeek.egm:egm:0.3.0")
}
```

运行时依赖 `kotlin-stdlib:2.4.20` 与 `kotlin-reflect:2.4.20`（POM 均声明为 `api` scope，随 AAR 传递引入）。

> 权限：AAR 清单已合并 `<uses-permission android:name="android.permission.INTERNET"/>`（本机 HTTP 服务创建 / 监听套接字所需），宿主无需重复声明；缺该权限真机 `bind` 报 `Operation not permitted (os error 1)`。

### 直接引用 AAR

```kotlin
dependencies {
    implementation(files("libs/egm-0.3.0.aar"))
}
```

## 构建与测试

```bash
bash scripts/verify.sh                # 一键验收：Rust build/test/doc + 打包核对 + Android 产物/AAR/APK 校验（基线 PASS=47 / FAIL=0 / WARN=3）
bash scripts/verify.sh --skip-android # 仅 Rust 侧（17 / 0 / 3）
cargo build --workspace --offline
cargo test --workspace --offline      # 单测 65（core 21 + host 22 + middleware 22）+ doctest 3，failed=0

# Android（JDK 17 + Android SDK；先交叉编译 .so 归位到 jniLibs）
cd android && ./build-rust.sh
./gradlew :egm:assembleDebug :demo:assembleDebug :egm:testDebugUnitTest
```

> JVM 单测 31（JvmSmokeTest 1 + RegistryReflectionTest 13 + EgmNetworksTest 6 + EgmClientPromptTest 5 + EgmTargetProcessTest 3 + EgmTokenTest 3），failures=0。

## 快速开始

### Rust 最小 server

```rust
use std::sync::Arc;
use egm_core::{EgmServerBuilder, ToolFuture, ToolRegistration};
use serde_json::{json, Value};

#[tokio::main]
async fn main() -> anyhow::Result<()> {
    let handler = Arc::new(|args: Value| -> ToolFuture {
        Box::pin(async move { Ok(json!({ "echo": args })) })
    });
    let reg = ToolRegistration {
        name: "echo".into(),
        title: None,
        description: "echo the caller arguments".into(),
        input_schema: json!({ "type": "object" }),
        output_schema: None,
        annotations: None,
        middleware: None,
        handler,
    };
    let mut builder = EgmServerBuilder::new("egm-demo", "0.3.0", "demo server")
        .bind_addr("127.0.0.1:7310")
        .bearer_token("dev-token");
    builder.register_tool(reg)?;
    let server = builder.build();
    server.serve_http().await // 或 server.serve_stdio().await
}
```

可编译示例：`cargo run -p egm-core --example rust-embed`（`egm-core/examples/rust-embed.rs`）。

### Kotlin 最小接入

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
    token = "dev-token"                     // 留空则启动自动生成 egm_… 高熵 token；强制 Bearer，不允许匿名
    addTool(MyTools())
}.build()

server.start()                   // 阻塞至监听就绪
println("${server.addrs}  token=${server.bearerToken}")
// 退出前：server.destroy()
```

> 给 AI 客户端的配置提示词由 `EgmClientPrompt.build(server)` 生成（端点、端口、`Authorization: Bearer <token>`、`Accept` 头一并写入），无需手拼。

### 运行 demo server（验证用例）

```bash
export PATH="$HOME/.cargo/bin:$PATH"
cargo build -p egm-demo-server --offline

# HTTP（默认 127.0.0.1:7310，Bearer token 为 dev-token）
./target/debug/egm-demo-server --transport http

# stdio（交 Inspector / 客户端拉起）
./target/debug/egm-demo-server --transport stdio

# 自定义地址 / token（v0.2.0 起强制 Bearer 鉴权，不允许匿名）
./target/debug/egm-demo-server --transport http --addr 127.0.0.1:7310 --token dev-token
./target/debug/egm-demo-server --transport http --addr 127.0.0.1:7310   # 不传 --token 由 SDK 自动生成 egm_…
```

CLI 参数：`--transport stdio|http`、`--addr <host:port>`、`--token <token>`、`--name <name>`、`--version <ver>`、`--config <path>`（JSON 配置）。`--no-token` 已移除：传入直接报错（匿名访问被禁止）。

### 客户端接入头要求

- HTTP：`Content-Type: application/json`；`Accept` **必须同时**含 `application/json` 与 `text/event-stream`（否则 406）；鉴权 `Authorization: Bearer <token>`。
- `server/discover`（2026-07-28 无状态路径）：请求头 `MCP-Protocol-Version: 2026-07-28` + `Mcp-Method: server/discover`。
- 会话：`Mcp-Session-Id` 由服务端在 initialize 响应回传，后续请求携带；缺 `_meta` / `Mcp-Name` / `Mcp-Session-Id` 等头的严格客户端可能被拒 400。
- stdio：响应可能并发乱序，客户端 MUST 按 JSON-RPC `id` 关联。

### 协议要点

- 基线：MCP 规范 2026-07-28，兼容 2025-11-25；JSON-RPC 2.0；JSON Schema 2020-12（校验为手写子集，见限制 ⑧）。
- 握手：`initialize` 协商回退到 `2025-11-25`；2026-07-28 走无状态 `server/discover` 变体（`supportedVersions` / `ttlMs` / `cacheScope`）。
- 信封：成功 `Envelope { ok: true, data }`；工具级错误走 `isError=true` + EGM 错误信封（L2）；协议级错误走 JSON-RPC `error`（L1）；内部细节不外泄（L3）。

## 已验证项（2026-12-25，本机 Linux x86_64 + 云端 Android 构建）

| 验证项 | 结果 | 证据 / 路径 |
| --- | --- | --- |
| `cargo build --workspace --offline` / `cargo doc` / `cargo clippy` | ✅ 通过（clippy 0 error） | `scripts/verify.sh`；`target/` |
| `cargo test --workspace --offline` | ✅ 单测 65（core 21 + host 22 + middleware 22）+ doctest 3，failed=0 | 同上；`docs/evidence/m2-libs/` |
| JVM 单测 | ✅ 31（JvmSmokeTest 1 + RegistryReflectionTest 13 + EgmNetworksTest 6 + EgmClientPromptTest 5 + EgmTargetProcessTest 3 + EgmTokenTest 3），failures=0 / errors=0 | `android/egm/src/test/kotlin/` |
| 验收脚本基线 | ✅ `verify.sh` PASS=47 / FAIL=0 / WARN=3；`--skip-android` 17 / 0 / 3 | `scripts/verify.sh` |
| 0.3.0 构建产物 | ✅ AAR `egm-release.aar` 2,702,039 B，sha256 `c86161d9…cd8ac7f`；maven AAR `egm-0.3.0.aar` 同大小 / 同摘要；POM `egm-0.3.0.pom` 1,087 B，sha256 `ad805d2e…2a028`；demo APK 13,684,918 B，sha256 `5e08f7f8…2a11`；`libegm_jni.so`（arm64-v8a）9,070,016 B，sha256 `59c785fd…47271`（ELF64 / AArch64 / DYN，6 个 JNI 符号） | `android/egm/build/outputs/aar/`、`android/maven/com/elegantgeek/egm/egm/0.3.0/`、`android/demo/build/outputs/apk/debug/`、`android/egm/src/main/jniLibs/` |
| 早期协议 / 互操作 / 内核 e2e 证据 | ✅ 共 604 条（egm-proto 31 / m2-core 110 / m2-libs 7 / interop 192 / m3 85 / mt-mcp 179）；jvm-smoke 15 个请求 / 响应文件被 0.3.0 覆盖重写，`TEST-*.xml` 已更新为 0.3.0 | `docs/evidence/`、`docs/INTEROP.md` |

> **历史快照说明**：m2-core / egm-proto / m3 等证据目录保留为 **v0.1.0 历史快照**，含旧 `allowAnonymous`、401 / 403 / 503 等场景，0.3.0 未重生成对应 e2e 证据；m2-core 证据未重生成。
>
> **0.3.0 未真机实测**（本轮未使用 adb）：IPv4-only loopback / selected / all 真机连通、demo 新 UI、强制 Bearer token 真机链路、LSPosed 注入目标应用主进程均未在真机验证。下列 v0.1.0 真机记录仅作历史对照：
>
> - 真机安装 + 启动进程无崩溃；demo UI 三控件（`status_view` / `start_btn` / `stop_btn`）存在：`docs/evidence/m3/device-smoke/`、`docs/M3-ANDROID.md` §6。
> - 真机交互式 HTTP 探测（initialize / tools/list / echo / add / failing 异常分支）5/5 通过（HTTP 200）：`docs/evidence/m3/device-smoke-run4/`（最终版 APK sha `25ec9685…`）；历史对照 `device-smoke-run3/`（旧构建 `d9a7c5ee…`）；修复前缺陷记录见 `device-smoke-run/`、`device-smoke-run2/`。
> - 历史产物哈希仅作对照：v0.2.0 AAR 2,710,430 B（sha `1d199762…`）、APK 13,708,246 B（`671c224e…`）、`.so` 9,076,960 B（`b32b7783…`）；v0.1.0 AAR 2,662,674 B（`c6dc0ee2…`）、APK 22,660,209 B（`25ec9685…`）、`.so` 9,032,464 B。均不代表 0.3.0 产物。

## 已知限制

1. **无 `tasks/list`**：rmcp 3.16 仅提供 get / update / cancel；任务存进程内存，退出清空。
2. **`logging/setLevel` 未派发**：rmcp 3.16 现代协议版本下返回 -32601 / 404；日志级别由启动配置固定。
3. **HTTP 批量 JSON-RPC 数组不支持**：返回 400 `-32600`（MT 支持批量）。
4. **`Origin` 默认不校验**：`AccessPolicy` 可配 `allowed_origins`，但 demo 默认未启用。
5. **HTTP `Accept` 要求**：必须同时含 `application/json` 与 `text/event-stream`，否则 406。
6. **严格客户端头要求**：缺 `_meta` / `Mcp-Name` / `Mcp-Session-Id` 等头可能被拒 400。
7. **stdio 响应乱序**：可能并发乱序，客户端 MUST 按 `id` 关联。
8. **Schema 校验为手写子集**：`pattern` 等关键字段为手写实现，非完整 JSON Schema 2020-12 校验器。
9. **ABI 覆盖**：JNI host x86_64 `.so` 仅用于 JVM 单测；真机出包仅 `arm64-v8a`，其余 ABI 需在 `android/build-rust.sh` 的 `ABIS` 追加后交叉编译。
10. **结构化入参出参受限**：数据类 / 自定义对象未做结构化 Schema 映射，暂用 `Map` / `List` / 原始类型；仅 `List<*>` / `Map<*, *>` 结构化映射 schema，`ArrayList` / `LinkedList` / `Array` 等其他集合实现类按透传处理；工具描述变更需重启服务生效（无 `tools/list_changed` 推送）。
11. **审计开关与拒绝路径**：`audit.enabled` 已接线门控审计记录 / 落盘（关闭即丢弃）；401（鉴权拒绝）/ 403（策略拒绝）路径**不写审计**；审计落盘失败被静默忽略（不回传错误）。
12. **配置项预留未生效**：`Transport::Worker` 变体、`auth.storage`、`auth.tokenTtlMs`（当前静态 token 不轮换）、`audit.level`、`session.idleTimeoutMs` / `shutdownTimeoutMs`、`quota.maxRequestBodyBytes` / `maxBatchResponseBytes` / `maxJsonDepth` / `maxArrayItems` / `maxJsonValues` / `maxNumberChars` 当前仅解析或预留，未参与运行时决策；已接线配额仅 `maxIssues` / `maxIssuesCodepoints`。
13. **脱敏为键名子串匹配**：按键名含 `token / secret / password / authorization / bearer`（大小写不敏感）命中后替换为 `***`；未命中敏感键名的值不脱敏，也不做值级正则扫描。
14. **请求体大小上限**：rmcp 3.16 默认 `max_request_body_bytes = 4 MiB`（超限回 413）；该上限当前不可由 EGM 配置调整，`quota.maxRequestBodyBytes` 仍为预留未接线字段。
15. **端口探测-绑定竞态**：`pick_free_port` 先绑定临时端口读出空闲端口再释放，存在被他人在释放与绑定之间抢占的 TOCTOU 窗口；`bind.port = 0` 直绑临时端口可规避。
16. **生命周期方法为同步阻塞调用**：Kotlin `EgmServer` 的 `start()` / `stop()` / `destroy()` 内部做就绪轮询 / 优雅关闭等待，会阻塞调用线程；须在后台线程发起，勿在 Android 主线程 / UI 线程直接调用。
17. **Kotlin 形参边界**：不支持 `suspend` 函数与 `vararg` 参数；类型不匹配由 `EgmException` 包装上抛（带工具名 / 参数名 / 期望类型 / 实际类型）。
18. **返回值序列化**：Throwable 按 `toString()` 字符串载荷返回；自定义对象 / 枚举 / JavaBean 无结构化 Schema 映射，错误路径请走抛异常而非返回错误对象。
19. **Builder 装配校验（0.2.0 破坏性变更）**：`EgmServer.Builder` 已删除 `host` 与 `allowAnonymous`，改用 `networkMode`（默认 `Loopback`）；`build()` / `start()` 集中校验端口 ∈ [0,65535]、路径非空且以 `/` 开头、`Selected` 每个 IP 经 `EgmNetworks.validateIpLiteral` 校验、并发 / 超时 / 环形缓冲为正整数；非法装配抛 `EgmException`。旧 0.1.0 写法需迁移。
20. **强制 Bearer，不允许匿名**：`auth.enabled=false` 或 `auth.allowAnonymous=true` 时 `start_http()` 直接报错；token 缺省 / 空白由 SDK 自动生成 `egm_` + base64url(32B 无 padding)。状态 JSON 不回显 token；`auth.tokenTtlMs` 预留，静态 token 当前不轮换。
21. **网络模式安全边界**：`loopback` / `selected` 的 Host 白名单 = 实际绑定 IPv4 + `localhost`，在鉴权层之前校验（坏 Host 403）；`all` 模式显式关闭 Host 白名单（`allowed_hosts` 留空），仅靠强制 token + 可选 Origin 白名单缓解，必须在可信网络下显式开启，风险已在 UI / 文档提示。
22. **网卡枚举边界**：`EgmNetworks.loopback()` 枚举不到回环接口时固定返回 `127.0.0.1`；`list()` / `allAddresses()` 仅枚举 IPv4，跳过 down / loopback / 未指定 / 链路本地 / 多播 / 广播，保留 tun / VPN 虚拟接口地址；`validateIpLiteral` 只接受严格点分十进制 IPv4，拒绝 IPv6 字面量、方括号地址、主机名与特殊地址。
23. **纯 IPv4（0.3.0 破坏性变更）**：0.3.0 已移除 IPv6 监听、双栈绑定与方括号解析，不生成也不接受 IPv6 端点；旧 IPv6 配置 / 选择器在启动校验报错。`loopback` 只绑 `127.0.0.1`，`all` 只绑 `0.0.0.0`，`selected` 绑回环 + 勾选 IPv4。
24. **0.3.0 未真机实测**：IPv4-only loopback / selected / all 连通性、demo 新 UI、强制 token 真机链路、LSPosed 注入均未在真机验证；`all` 模式关闭 Host 白名单的暴露面需按目标网络复核。

> 范围外说明：后台保活 / 前台服务 / 通知渠道由宿主 App 或专门项目负责，本 SDK 不内置 `EgmForegroundService`，不计入待办。

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [`CHANGELOG.md`](CHANGELOG.md) | 各版本变更记录（Keep a Changelog 中文；0.3.0 纯 IPv4 破坏性变更，0.2.0 / 0.1.0 历史摘要）。 |
| [`docs/SPEC.md`](docs/SPEC.md) | 协议 / 中间件 / 宿主层规格、能力矩阵、验收标准与里程碑（含实现状态小节）。 |
| [`docs/CORE-API.md`](docs/CORE-API.md) | `egm-core` Rust 公共 API 参考。 |
| [`docs/MIDDLEWARE-HOST.md`](docs/MIDDLEWARE-HOST.md) | `egm-middleware` / `egm-host` Rust 公共 API 参考。 |
| [`docs/M3-ANDROID.md`](docs/M3-ANDROID.md) | Android 层 API、引用方式、JNI 契约与真机结果。 |
| [`docs/INTEROP.md`](docs/INTEROP.md) | MT MCP vs EGM 19 场景互操作对照矩阵。 |
| [`docs/INTERFACES.md`](docs/INTERFACES.md) | 跨 crate / JNI 内部接口契约。 |
| [`docs/NETWORK-ACCESS.md`](docs/NETWORK-ACCESS.md) | 网络接入三模式、Host / Origin / DNS-rebinding 加固对照（rmcp 3.16 调研与 0.2.0 实现设计）。 |
| [`docs/LSPOSED.md`](docs/LSPOSED.md) | 两种接入场景分开说明：普通应用直接嵌入 vs LSPosed 模块注入目标应用主进程（进程模型 / 生命周期 / Token 安全 / 限制）。 |
| [`docs/ENV-REPORT.md`](docs/ENV-REPORT.md) | 工具链环境与离线构建核对。 |
| [`docs/MT-MCP-解剖.md`](docs/MT-MCP-解剖.md) | MT MCP 客户端反编译解剖与增强字段来源。 |
| [`docs/ACCEPTANCE.md`](docs/ACCEPTANCE.md) | M4 独立验收结果（日期、通过/失败、摘要、证据索引、未实测项）。 |
| [`docs/SKILL-DEV.md`](docs/SKILL-DEV.md) | EGM Skill 开发文档（交接版）：面向另一个对话的 `egm` skill 开发任务书与事实底座。 |
| [`skills/egm/SKILL.md`](skills/egm/SKILL.md) | 执行 AI 用的 `egm` skill（EGS V3.7.0 规范，V1.3.1）：装前 MCP 端口档案前置、Android / Rust 接入、写工具、配置、构建、验证、排障。 |
| [`examples/README.md`](examples/README.md) | 验证用例索引（用途 / 命令 / 预期输出 / 证据）。 |
| [`examples/lsposed/`](examples/lsposed/) | LSPosed 模块接入模板（`EgmLsposedEntry.kt`，不随 AAR 编译）；说明见 [`docs/LSPOSED.md`](docs/LSPOSED.md)。 |
| [`docs/evidence/`](docs/evidence/) | 全部落盘证据（请求 / 响应 / 头 / 测试报告 / 对照 JSON）。 |

## 目录结构

```
EGM/
├── Cargo.toml                         # workspace 根（members: core/middleware/host/jni/demo-server）
├── Cargo.lock
├── LICENSE                            # Apache-2.0
├── CHANGELOG.md                       # 各版本变更记录（0.3.0 纯 IPv4；0.2.0 / 0.1.0 历史摘要）
├── scripts/verify.sh                  # 一键验收（build/test/doc/package/产物核对）
├── egm-core/                          # 协议内核库（src/ + examples/rust-embed.rs）
├── egm-middleware/                    # 中间件 crate
├── egm-host/                          # 宿主层 crate
├── egm-jni/                           # JNI 单桥 cdylib/rlib
├── examples/
│   ├── egm-demo-server/              # 验证用例二进制（非产品主体）
│   └── lsposed/                      # LSPosed 模块接入模板（不随 AAR 编译）
├── android/
│   ├── settings.gradle.kts / build.gradle.kts / gradlew
│   ├── build-rust.sh                  # host + NDK 交叉编译归位脚本
│   ├── egm/                            # Kotlin SDK AAR 源码
│   ├── demo/                          # 验证用例 App（demo APK）
│   └── maven/                         # 本地 maven 发布产物（AAR + POM，含 0.1.0 / 0.2.0 / 0.3.0）
├── interop/                           # Python 探针 + 独立 Rust rmcp 客户端对照脚本
├── skills/
│   └── egm/SKILL.md                   # 执行 AI 用的 egm skill（EGS 规范）
└── docs/
    ├── SPEC.md / CORE-API.md / MIDDLEWARE-HOST.md / M3-ANDROID.md
    ├── NETWORK-ACCESS.md / LSPOSED.md / INTEROP.md / INTERFACES.md / ENV-REPORT.md
    └── MT-MCP-解剖.md / ACCEPTANCE.md / evidence/{egm-proto,interop,m2-core,m2-libs,m3,mt-mcp}/
```

## 版本与发布

- 当前版本：SDK `0.3.0`（Rust workspace / Android AAR / demo APK；demo `versionName 0.3.0` / `versionCode 3`）；`egm` skill `V1.3.1`（`skills/egm/SKILL.md`）。
- 仓库：<https://github.com/ElegantGeek/EGM>（main）
- 已发布最新：[v0.3.0 · EGM 0.3.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.3.0)（纯 IPv4；资产 `EGM-0.3.0.aar`、`EGM-0.3.0-demo.apk`、`EGM-0.3.0-maven.zip`、`EGM-0.3.0-src.tar.gz`、`EGM-CHANGELOG-v0.3.0.md`、`EGM-SHA256SUMS-v0.3.0.txt`）。
- 历史发布：[v0.2.0 · EGM 0.2.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.2.0)（双栈历史版；资产 `EGM-0.2.0.aar`、`EGM-0.2.0-demo.apk`、`EGM-0.2.0-maven.zip`、`EGM-0.2.0-src.tar.gz`、`EGM-CHANGELOG-v0.2.0.md`、`EGM-SHA256SUMS-v0.2.0.txt`）。
- 历史发布：[v0.1.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.1.0)（资产 `EGM-0.1.0.aar`、`EGM-0.1.0-demo.apk`、`EGM-0.1.0-maven.zip`、`EGM-0.1.0-src.tar.gz`、`EGM-CHANGELOG-v0.1.0.md`、`EGM-SHA256SUMS-v0.1.0.txt`）。
