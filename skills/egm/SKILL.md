---
name: egm
description: "V1.0.2 · 在 Android App / Rust 工程接入 EGM（Elegant Geek MCP Server SDK v0.1.0 服务端）的执行手册：Gradle/AAR 集成、@EgmTool 业务工具、Rust EgmServerBuilder、token/审计/并发配置、构建打包、verify 验收与 HTTP 探针、排障。触发词：EGM、Elegant Geek MCP Server SDK、@EgmTool、EgmServer、egm-core、egm-jni、给 Android App 接 MCP 服务端、用 EGM 写 MCP 工具、EGM AAR、EGM demo 排障。仅当任务对接、开发或排查 EGM 服务端 SDK 时使用；不用于 EGM Client SDK、通用 MCP 协议问答、MT 管理器 MCP（用 mmcp）、Android 后台保活（用 egk）、旧 rmcp skill。"
metadata:
  version: "1.0.2"
  category: "workflow"
  tags: "egm, mcp, sdk, android, rust, server"
  owner: "ElegantGeek"
---

# EGM — Elegant Geek MCP Server SDK v0.1.0

职责边界：只管 EGM 服务端 SDK（Kotlin AAR + 4 个 Rust crate + demo）的接入、写业务工具、配置、构建、验证、排障；SDK 不内置业务工具；Client SDK、后台保活、通用 MCP 协议不归这里。

## 键

- `R` = EGM 仓库根（含 `Cargo.toml` / `egm-core` / `android/egm`）；未指定先问，不猜。文档在 `R/docs/`。
- `A` = 目标宿主工程根；未给且只贴代码 → 用占位 / 相对路径，不猜；要落盘改文件先问。
- `V` = SDK 版本，基线 `0.1.0`；`R` 版本更高或事实冲突 → 以 `R` 源码/文档为准，并先更新本 skill 再执行。

## 事实快照（0.1.0 最终版）

- 坐标 `com.elegantgeek.egm:egm:0.1.0`（本地 maven `R/android/maven` 或 `libs/egm-0.1.0.aar`）；minSdk 24 / compileSdk 35 / JDK 17；ABI 仅 `arm64-v8a`；AAR 清单已合并 `INTERNET`。
- POM 依赖 `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`（api）；consumer 规则源文件 `android/egm/consumer-rules.pro` → AAR 内 `proguard.txt`，保留 `EgmToolCallback` / 其实现类成员 / `RegistryCallback` / `ToolRegistry` / `kotlin.Metadata`；无 Gradle `.module`。
- 传输：Streamable HTTP（单端点，默认 `/mcp`，`host=127.0.0.1`、`port=0` 由系统分配，实际端口读 `server.port`）+ stdio；Bearer 鉴权（401 / 403 / 503）；`allowAnonymous` 仅本机调试且与 `token` 互斥；留空 token 且非匿名 → 自动生成 `egm_…`。
- 接口名：Kotlin `EgmServer(.Builder)` / `EgmStatus` / `EgmException` / `@EgmTool` / `@EgmToolParam`；Rust `EgmServerBuilder` / `EgmServer` / `RunningServer` / `EgmHandler` / 登记模型 `ToolRegistration` 等；中间件 `Envelope` / `ErrorObject` / `paginate` / `check_target_version` / `PreviewPlan` / `NextAction` / `validate_args`；宿主 `AccessPolicy` / `AuditStore` / `TokenVault` / `ConcurrencyGate`。
- 协议：tools / resources / resource templates / prompts / completions；分页 cursor + 查询指纹；`targetVersion` 乐观锁（`TARGET_VERSION_MISMATCH`）；`dryRun` preview→apply；nextActions；MRTR elicitation；Tasks（get / update / cancel，默认关）；进度 / 取消；logging。
- 限制（不得承诺）：无 `tasks/list`，Tasks 存进程内存、退出清空；`logging/setLevel` 未派发；HTTP 批量 JSON-RPC 数组 400；`Origin` 默认不校验；Schema 校验为手写子集；`suspend` / `vararg` 不支持；数据类 / 自定义对象无结构化 Schema；无 `tools/list_changed` 推送；401/403 不落审计；无请求体大小上限；`Transport::Worker`、`auth.storage`、`audit.level`、`session.idleTimeoutMs` 等配置预留未生效。
- 验收基线：`bash R/scripts/verify.sh` → PASS=47 / FAIL=0 / WARN=3（sibling 注册索引，非缺陷）；`--skip-android` 17/0/3；`cargo test --workspace --offline` 单测 48 + doctest 3；真机 `device-smoke-run4` 5/5。引用哈希 / 数字须注明来源文档。

## 流程

1. **准入与定场景**：属 Client SDK → 只报去向与现成入口（`R/interop/egm-client/` + `docs/INTEROP.md`，rmcp 3.16 客户端）并停；后台保活 → `egk` 并停；MT MCP → `mmcp` 并停；通用 MCP 协议 → 查 rmcp 3.16 文档并停；不展开其它 SDK 流程。否则读懂 `R/README.md` 与对应文档（Android → `docs/M3-ANDROID.md`，Rust → `docs/CORE-API.md` + `docs/MIDDLEWARE-HOST.md`，协议 → `docs/SPEC.md`），核对 `V`。出口：`R`、`A`、场景与事实对齐。
2. **Android 接入**：`A` 仓库源加 `maven { url = uri("<R>/android/maven") }`，依赖 `com.elegantgeek.egm:egm:$V`（或 `files("libs/egm-0.1.0.aar")`）；核对 minSdk ≥ 24、compileSdk 35、JDK 17、`abiFilters += "arm64-v8a"`、merged manifest 含 `INTERNET`。出口：工程可编译。
3. **写业务工具**：宿主类写 `@EgmTool(name = domain_action, title, description, readOnly, destructive, idempotent, openWorld)` + `@EgmToolParam(description, required)`；形参只支持 `String`→string、`Int`/`Long`→integer、`Double`/`Float`/`Number`→number、`Boolean`→boolean、`List<*>`→array、`Map<*, *>`→object，其余透传；禁 `suspend` / `vararg`；`required` 默认 true，Kotlin 非空且无默认值才必填，可空类型（`String?`）或有默认值自动可选（可显式覆盖）；返回值 Map/List → 对象/数组，String/Number/Boolean → 标量，Unit/null → null，其余 `toString()` 字符串；错误抛异常；回调在 tokio 工作线程，必须线程安全；工具名同服务唯一，改工具/描述须重启服务生效。出口：`tools/list` 可见且可调用。
4. **装配与启停**：`EgmServer.Builder().apply { name; version; instructions; token; host; port; path; auditRingSize; auditPersistPath; allowAnonymous; taskEnabled; maxConcurrent; shutdownTimeoutMs; addTool(...) }.build()`（默认 `name="egm-android"`、`version="0.1.0"`、`port=0`、`path="/mcp"`、`auditRingSize=1024`、`maxConcurrent=16`、`shutdownTimeoutMs=10000`、`allowAnonymous=false`、`taskEnabled=false`）；`build()` 非法抛 `EgmException`（host/path 空、端口越界、token 与匿名并存、并发/超时/审计非正）；`start()/stop()/destroy()` 阻塞，禁主线程 → 后台线程 / IO 协程，UI 刷新回主线程；退出调 `destroy()`；读 `addr/port/bearerToken/isRunning/status()`（`EgmStatus`）。出口：服务可起停且读到地址与 token。
5. **Rust 侧**：`EgmServerBuilder::new(name, version, description)` → `register_tool/resource/template/prompt/completion` → `build()` → `serve_stdio` / `serve_http` / `start_http` → `RunningServer::{addr, port, status_json, wait, shutdown}`；配置用 `EgmConfig` / `EgmServerConfig` / `AuthConfig` / `AccessConfig` / `AuditConfig` / `MiddlewareConfig` / `QuotaConfig` / `SessionConfig` / `Transport`；示例 `R/egm-core/examples/rust-embed.rs`；demo `cargo build -p egm-demo-server --offline` → `--transport http|stdio`、`--addr`、`--token`、`--no-token`、`--name`、`--version`、`--config`（默认 `127.0.0.1:7310` / token `dev-token`）。出口：编译并跑通。
6. **配置与安全**：token 只从运行配置 / `server.bearerToken` 取，不写死；默认只绑 `127.0.0.1`，匿名仅调试；审计环 + 可选 JSONL 落盘 + 键名子串脱敏（`token/secret/password/authorization/bearer`）；`AccessPolicy` 配 path / Origin 白名单（Origin 默认不校验）；`ConcurrencyGate` 限并发。出口：配置项逐项确认。
7. **构建打包（改 EGM 仓库 / 出 SDK 产物时）**：Rust `cargo build --workspace --offline`、`cargo test --workspace --offline`、`cargo ndk -t arm64-v8a --release build -p egm-jni`、`cd R/android && ./build-rust.sh`（脚本内 ABIS 参数追加 ABI 列表）；Gradle `:egm:assembleRelease`、`:demo:assembleDebug`、`:egm:testDebugUnitTest`、`:egm:publishReleasePublicationToMavenRepository`；产物 `R/android/egm/build/outputs/aar/egm-release.aar`、`R/android/demo/build/outputs/apk/debug/demo-debug.apk`、`libegm_jni.so`；宿主接入只跑宿主自身 Gradle 构建；改 EGM 源码前先跑 `verify.sh` 拿基线，改后全量复跑并核对 sha256。出口：产物落盘并核对。
8. **验证探测**：改 EGM 仓库或验收 SDK → `bash R/scripts/verify.sh`（可 `--skip-android`）；任何接入按 HTTP 客户端要求探针：必须 `Content-Type: application/json`、`Accept` 同时含 `application/json` 与 `text/event-stream`、`Authorization: Bearer <token>`、initialize 后带 `Mcp-Session-Id`；探针顺序 initialize（协商 `2025-11-25`；2026-07-28 走 `server/discover` + `MCP-Protocol-Version` + `Mcp-Method`）→ `tools/list` → 成功调用（`Envelope{ok:true,data}`）→ 失败调用（`isError:true` + `code=INTERNAL`）；stdio 响应可能乱序，按 JSON-RPC `id` 关联；真机复测须用户同意并守红线。出口：结果与预期一致，未实测项标注。
9. **排障**：按下方坑表定位；未命中 → 查 `R/docs/` 与源码再验证；结论区分已确认 / 推测 / 未查完。出口：根因 + 修法 + 复验。
10. **交付**：报改动文件、使用的 `V` 与产物、已跑命令与结果、未实测项、边界外路由；改过本 skill 一并说明。出口：用户可照单复现。

## 模板

```kotlin
class MyTools {
    @EgmTool(name = "note_add", description = "写一条备忘", readOnly = false)
    fun addNote(@EgmToolParam(description = "备忘文本") text: String): Map<String, Any?> =
        mapOf("saved" to text)
}
val server = EgmServer.Builder().apply {
    name = "my-app-mcp"; version = "1.0.0"
    token = "dev-token" // 留空且非匿名 → 自动生成 egm_…
    addTool(MyTools())
}.build()
Thread {                 // start/stop/destroy 阻塞，禁主线程
    server.start()
    // 就绪后读 server.addr / server.port / server.bearerToken
}.start()
```

```bash
curl -sS -X POST "http://<addr>:<port>/mcp" \
  -H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' \
  -H "Authorization: Bearer <token>" \
  -d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"probe","version":"0"}}}'
```

## 坑（现象 → 根因 → 修法）

| 现象 | 根因 | 修法 |
| --- | --- | --- |
| `start failed: … Operation not permitted (os error 1)` | 缺 `INTERNET` 权限 | 核对 merged manifest（AAR 已合并，直接集成 AAR 也查合并结果） |
| 点 Start/Stop 卡死或 ANR | 主线程调阻塞 `start/stop/destroy` | 后台线程 / IO 协程调用，结果回主线程刷 UI |
| 其他机型 `UnsatisfiedLinkError` | 仅内置 `arm64-v8a` | `build-rust.sh` 的 ABIS 参数追加并交叉编译，宿主 `abiFilters` 同步 |
| HTTP 406 | `Accept` 少了 `application/json` 或 `text/event-stream` | 两者都带 |
| HTTP 401 / 403 / 503 | token 缺失 / 错误；策略拒绝；未就绪 | `Authorization: Bearer <token>`，token 取 `server.bearerToken` 或显式配置 |
| 严格客户端 400 | 缺 `_meta` / `Mcp-Name` / `Mcp-Session-Id` 等头 | 按客户端要求补头，initialize 后带 `Mcp-Session-Id` |
| 注册报错 / 调用类型错 | 重名；`suspend` / `vararg`；形参类型不支持；参数类型不匹配 | 唯一 `domain_action` 名；改普通阻塞方法；用支持类型；看异常里的工具/参数/期望/实际类型 |
| 参数名成了 `arg0` | 旧 AAR 依赖 Java 反射名 | 最终版取 `KParameter.name`，无需 `-java-parameters`；核对 AAR 版本 |
| release 混淆后调用全 `INTERNAL` | R8 裁掉 `EgmToolCallback.onToolCall` | 保留 AAR 自带 `proguard.txt` 的 keep 规则，勿手动剔除 |
| 工具描述 / 新增工具没生效 | 无 `tools/list_changed` 推送 | 重启服务（stop/destroy → 重新 build/start） |
| 后台一段时间后连接断 | ColorOS 后台冻结（SDK 范围外） | 前台保活交宿主或 `egk`，不当作 EGM 能力 |
| Android 15 demo 按钮被遮挡 | edge-to-edge | demo 用 `fitsSystemWindows`；宿主 UI 自行适配 |

## 红线

- 只对接 EGM 服务端 SDK；不承诺限制清单之外的未实现能力，不编造未实测；未测标「待实测」。
- 业务工具由宿主注册，不写进 SDK。
- `start/stop/destroy` 禁止在 Android 主线程调用。
- 真机：未获用户同意不碰手机；禁止反复 `am start` 拉起 App、禁止 uiautomator 乱摸界面；ADB 只做必要动作（装包、端口转发、清理）；需点屏幕先告知步骤或让用户手动。
- 改 EGM 源码前先 `verify.sh` 拿基线，改后全量复跑并核对产物 sha256。
- 不写死机器路径 / token / 设备地址；版本与 API 事实以 `R` 源码和文档为准；引用哈希 / 验收数字写明来源文档。
- 测试本 skill 自身开子代理跑探测 / 试跑，只带结论回主上下文。