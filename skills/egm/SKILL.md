---
name: egm
description: "V1.3.1 · 仅处理 EGM 服务端 SDK（0.3.0，纯 IPv4）的接入、配置、构建与排障：装前 MCP 端口档案（增量扫当前账号各项目 MCP 端口→建档→避开已占端口再定端口）、Gradle/AAR 集成、@EgmTool 业务工具、Rust EgmServerBuilder、网络三模式与强制 Bearer token、AI 配置提示词生成、verify 验收与 HTTP 探针、排障。触发词：EGM、Elegant Geek MCP Server SDK、@EgmTool、EgmServer、egm-core、egm-jni、EgmNetworkMode、EgmNetworks、EgmToken、EgmClientPrompt、EgmTargetProcess、给 Android App 接 MCP 服务端、用 EGM 写 MCP 工具、EGM AAR、EGM demo 排障、EGM 端口、MCP 端口档案。仅当任务对接、开发或排查 EGM 服务端 SDK 时使用；通用 MCP 协议知识查底层 rmcp 与 MCP 规范文档。"
metadata:
  version: "1.3.1"
  category: "workflow"
  tags: "egm, mcp, sdk, android, rust, server"
  owner: "ElegantGeek"
---

# EGM — Elegant Geek MCP Server SDK v0.3.0（skill V1.3.1）

职责边界：仅处理 EGM 服务端 SDK（Kotlin AAR + Rust crates + demo）的接入、配置、构建与排障；SDK 不内置业务工具。

## 键

- `R` = EGM 仓库根（`Cargo.toml` / `egm-core` / `android/egm` / `docs/`）；未指定先问，不猜。
- `A` = 目标宿主工程根；未给且只贴代码 → 占位 / 相对路径，落盘改文件先问。
- `V` = SDK 版本，基线 `0.3.0`；`R` 版本更高或事实冲突 → 以 `R` 源码/文档为准并先更新本 skill。
- `P` = MCP 端口档案（当前账号共用，默认 `~/.doubao/mcp-ports.md`）：每条记 `项目 / 端口 / 协议 / 地址 / 来源 / 日期`；已存在先读后增量合并，不删他项目记录。

## 事实快照（0.3.0，纯 IPv4）

- 坐标 `com.elegantgeek.egm:egm:0.3.0`（本地 maven `R/android/maven` 或 `libs/*.aar`）；minSdk 24 / compileSdk 35 / JDK 17；ABI 仅 `arm64-v8a`；AAR 清单已合并 `INTERNET`。POM 依赖 kotlin-stdlib / kotlin-reflect（api）；混淆 keep 规则在 AAR 内 `proguard.txt`，以其为准。
- 传输：Streamable HTTP（单端点，默认 `/mcp`，`port=0` 系统分配，实际端口回读）+ stdio；鉴权强制 Bearer，**不允许匿名**；token 留空启动自动生成 `egm_…`；生成/脱敏走 `EgmToken.generate()/mask()`。
- 网络三模式互斥，Builder 字段 `networkMode`（无 `host`、`allowAnonymous` 字段）：
  - `EgmNetworkMode.Loopback`（默认）：只绑 `127.0.0.1`，外部不可达。
  - `EgmNetworkMode.Selected(ips)`：只绑勾选 IPv4 地址 + `127.0.0.1`，端口统一，未勾选 IP 不开；空列表退化仅回环；`ips` 只接受合法 IPv4 字面量（经 `EgmNetworks.validateIpLiteral()`），拒绝非 IPv4、主机名、`0.0.0.0`、`169.254.0.0/16`、`224.0.0.0/4`、`255.255.255.255`。
  - `EgmNetworkMode.All`：显式开启，只绑 `0.0.0.0`；UI/文档必须带风险提示，仅可信网络使用。
- 网卡枚举：`EgmNetworks.list()`（接口名 + IPv4 地址）/ `allAddresses()`；`loopback()` 只返回 IPv4 回环，枚举不到固定 `127.0.0.1`；`EgmNetworkAddress(address, interfaceName, displayName, isLoopback)`；端点拼接走 SDK（`endpoint(port, path)` / `EgmClientPrompt`），宿主不手拼 URL。
- 提示词生成：`EgmClientPrompt.build(server)`（demo 只调它）；固定头「请帮我配置这个 MCP 服务（Streamable HTTP）：」由 SDK 生成，宿主不拼模板；设置页/模块 UI 用纯函数重载 `build(mode, addrs, port, path, token, currentIps)`；输出端点全为 `http://<IPv4>:<port><path>`。
- 状态：`EgmStatus` 含 `addrs/mode/path`；`addrs` 为纯 IPv4 `ip:port` 列表（loopback 仅 `127.0.0.1:P`，all 仅 `0.0.0.0:P`）；`EgmServer` 读 `addrs/port/networkMode/bearerToken`。
- Host/Origin 防护：loopback/selected 的 Host 白名单由绑定 IPv4 + localhost 推导，鉴权前生效；all 关闭 Host 白名单（缓解：强制 token、配 Origin 白名单、仅可信网络）；请求体上限 4 MiB（底层 rmcp 默认），超限 413。
- 破坏性变更：仅 IPv4；`EgmNetworks.validateIpLiteral` 仅校验 IPv4 字面量；Rust `bind_http_listener` / `pick_free_port` 的 `host` 与 `bind_http_listeners` 的 IP 仅接受 IPv4 字面量；`EgmServer.Builder.version` 默认 `0.3.0`。
- 接口名：Kotlin `EgmServer(.Builder)` / `EgmStatus` / `EgmException` / `@EgmTool` / `@EgmToolParam` / `EgmNetworkMode` / `EgmNetworks` / `EgmToken` / `EgmClientPrompt` / `EgmTargetProcess`；Rust `EgmServerBuilder` / `EgmServer` / `RunningServer` / `EgmHandler` / `ToolRegistration`；中间件与宿主件见 `R/docs/` 与源码。
- 限制（不得承诺）：Tasks 默认关、无 `tasks/list`、存进程内存；`logging/setLevel` 未派发；HTTP 批量 JSON-RPC 数组 400；Origin 默认不校验；Schema 校验为手写子集；`suspend`/`vararg` 不支持；数据类/自定义对象无结构化 Schema；无 `tools/list_changed` 推送；401/403 不落审计；其余预留配置以源码为准。
- 验收基线（2026-12-25 0.3.0 验收记录）：`bash R/scripts/verify.sh` → PASS=47 / FAIL=0 / WARN=3；`--skip-android` 17/0/3；`cargo test --workspace --offline` 单测 65 + doctest 3；JVM 单测 31；产物 AAR 2,702,039 B / APK 13,684,918 B / `.so` 9,070,016 B；0.3.0 未真机实测（`device-smoke-run4` 为 v0.1.0 历史证据）。哈希/数字以验收记录为准。

## 流程

1. **准入与定场景**：读懂 `R/README.md` 与对应文档（Android `docs/M3-ANDROID.md`，Rust `docs/CORE-API.md` + `docs/MIDDLEWARE-HOST.md`，协议 `docs/SPEC.md`，网络 `docs/NETWORK-ACCESS.md`，LSPosed `docs/LSPOSED.md`），核对 `V`。场景分普通应用（步 4A）与 LSPosed 模块（步 4B）。出口：`R`、`A`、场景与事实对齐。
2. **MCP 端口档案前置（装 EGM 必做）**：先读 `P`。只增量扫 `P` 未覆盖的新增 / 未登记项目根（`~/Doubao/chats/*`、`~/EGProjects`、workspace 等）中的文档 / README / `RELEASE.md` / 配置 / skill / 端口分配记录，排除 `build`/`target`/`dist`、反编译 txt 等大文件，给扫描设时限；超时即停，以 `P` 为准并在交付注明未扫项。扫到的 MCP 相关端口按 `P` 格式合并去重写入（已存在先读，已知项不重扫）。为 EGM 从档案外选一个新端口（避开档案内端口与系统常见端口），记入 `P` 并作为 Builder 的 `port`；若用 `port=0`，启动后把 `server.port` 实际端口登记回 `P`；换端口先更新 `P`。出口：`P` 已更新，EGM 端口与档案内其他项目不冲突。
3. **Android 接入**：`A` 仓库源加 `maven { url = uri("<R>/android/maven") }`，依赖 `com.elegantgeek.egm:egm:$V`（或 `files("libs/egm-0.3.0.aar")`）；核对 minSdk ≥ 24、compileSdk 35、JDK 17、`abiFilters += "arm64-v8a"`、merged manifest 含 `INTERNET`。出口：工程可编译。
4. **进程场景分支**：
   - **A 普通应用**：在应用自身进程（要暴露 MCP 的那个进程）装配并启动；多进程 App 只在目标进程拉一次。
   - **B LSPosed 模块**：把 `EgmServer` 注入目标应用主进程（`processName == targetPackage`，`EgmTargetProcess.isMainProcessOf` 判断、`Holder.start/stop` 持有）；hook `Application.attach(Context)` 后在后台线程 start；禁止在模块自身进程或目标子进程运行；目标进程死亡时 listener/线程/JNI 句柄随进程回收；token 由模块 UI `EgmToken.generate()` 生成、经模块私有配置传入目标进程，不 hardcode、不写日志。完整模板见 `R/examples/lsposed/` 与 `R/docs/LSPOSED.md`，本 skill 不展开整份模板。出口：服务跑在正确进程且防重复启动。
5. **写业务工具**：宿主类写 `@EgmTool(name = domain_action, title, description, readOnly, …)` + `@EgmToolParam(description, required)`；形参/返回值类型映射以注解处理与源码为准；禁 `suspend`/`vararg`；工具名同服务唯一；回调在 tokio 工作线程，必须线程安全；改工具/描述须重启服务生效。出口：`tools/list` 可见且可调用。
6. **装配与启停**：`EgmServer.Builder().apply { name; version; instructions; token; networkMode; port = P 里为 EGM 选定的端口; path; auditRingSize; auditPersistPath; taskEnabled; maxConcurrent; shutdownTimeoutMs; addTool(...) }.build()`；`build()` 非法抛 `EgmException`（端口越界、path 空/非 `/` 开头、Selected 填非 IPv4 字面量、并发/超时/审计非正）；`start()/stop()/destroy()` 阻塞，禁主线程 → 后台线程 / IO 协程，UI 刷新回主线程；退出调 `destroy()`；运行状态读 `server.status()`。出口：服务可起停且读到地址与 token。
7. **Rust 侧**：`EgmServerBuilder::new(name, version, description)` → `register_tool/resource/template/prompt/completion` → `build()` → `serve_stdio` / `serve_http` / `start_http` → `RunningServer::{addr, port, addrs, status_json, wait, shutdown}`；配置项见 `R/egm-core/src/config.rs` 与源码；示例 `R/examples/egm-demo-server`；CLI 标志以源码/`--help` 为准。出口：编译并跑通。
8. **配置与安全**：token 只从运行配置 / `server.bearerToken` 取，不写死、不写日志与证据；UI 只展示 `EgmToken.mask(...)` 脱敏值，复制为用户主动操作；`all` 模式必须在 UI/文档给风险提示并评估缓解；审计环 + 可选 JSONL 落盘 + 键名子串脱敏；`AccessPolicy` 配 path / Origin 白名单；`ConcurrencyGate` 限并发。出口：配置项逐项确认。
9. **构建打包（改 EGM 仓库 / 出 SDK 产物时）**：Rust `cargo build --workspace --offline`、`cargo test --workspace --offline`、`cargo ndk -t arm64-v8a --release build -p egm-jni`、`cd R/android && ./build-rust.sh`；Gradle `:egm:assembleRelease`、`:demo:assembleDebug`、`:egm:testDebugUnitTest`、`publishReleasePublicationToMavenRepository`；产物路径以 `R/android/egm/build/outputs/`、`R/android/demo/build/outputs/` 为准；宿主接入只跑宿主自身 Gradle 构建；改 EGM 源码前先跑 `verify.sh` 拿基线，改后全量复跑并核对 sha256。出口：产物落盘并核对。
10. **验证探测**：改仓库或验收 SDK → `bash R/scripts/verify.sh`（可 `--skip-android`）；接入探针：必须 `Content-Type: application/json`、`Accept` 同时含 `application/json` 与 `text/event-stream`、`Authorization: Bearer <token>`、initialize 后带 `Mcp-Session-Id`；顺序 initialize → `tools/list` → 成功调用（`Envelope{ok:true,data}`）→ 失败调用（`isError:true`）；stdio 响应可能乱序，按 JSON-RPC `id` 关联；真机复测须用户同意并守红线。出口：结果与预期一致，未实测项标注。
11. **排障**：按下方坑表定位；未命中 → 查 `R/docs/` 与源码再验证；结论区分已确认 / 推测 / 未查完。出口：根因 + 修法 + 复验。
12. **交付**：报改动文件、使用的 `V` 与产物、端口档案 `P` 的变更、已跑命令与结果、未实测项；改过本 skill 一并说明。出口：用户可照单复现。

## 模板

```kotlin
class MyTools {
    @EgmTool(name = "note_add", description = "写一条备忘", readOnly = false)
    fun addNote(@EgmToolParam(description = "备忘文本") text: String): Map<String, Any?> =
        mapOf("saved" to text)
}
val server = EgmServer.Builder().apply {
    name = "my-app-mcp"; version = "1.0.0"
    networkMode = EgmNetworkMode.Loopback   // 默认仅回环
    port = <P 中为 EGM 选定的空闲端口>       // 先完成步 2 端口档案
    // token 留空 → 启动时自动生成 egm_…
    addTool(MyTools(applicationContext))
}.build()
Thread {                                    // start/stop/destroy 阻塞，禁主线程
    server.start()
    // 就绪后：EgmToken.mask(server.bearerToken) 展示脱敏；
    // EgmClientPrompt.build(server) 取 AI 配置提示词（模板与端点拼接全在 SDK 内）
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
| 启动报 `anonymous access is not allowed` | 强制 Bearer，匿名被拒 | 配 token；或留空由 SDK 自动生成 `egm_…` |
| Builder 编译找不到 `host` / `allowAnonymous` | 无此二字段 | 改用 `networkMode`；token 留空即自动生成 |
| `all` 模式同网络设备可尝试连接 | 只绑 `0.0.0.0`，Host 白名单关闭 | UI/文档必须风险提示；强制 token、配 Origin 白名单、仅可信网络 |
| Selected 填非 IPv4 / 主机名 / 特殊地址报错 | 校验仅接受合法 IPv4 字面量 | 改合法 IPv4 字面量；`0.0.0.0`、`169.254.0.0/16`、`224.0.0.0/4`、`255.255.255.255` 均拒绝 |
| 绑定失败 / 端口占用报错带 `ip:port` | 任一地址绑定失败即回滚已绑监听 | 换端口（先查 `P` 选档案外空闲端口并更新档案）或释放占用后重启 |
| 枚举不到可用网卡 / 回环地址 | 网卡可用性随环境 | 以真机 `EgmNetworks` 枚举为准；回环回退 `127.0.0.1`；URL 交 SDK 拼 |
| LSPosed 服务起在模块进程或目标子进程 | 未按主进程过滤 | `isMainProcessOf` 过滤 + `Holder` 单例防重复；工具类注入目标 Context |
| 点 Start/Stop 卡死或 ANR | 主线程调阻塞 `start/stop/destroy` | 后台线程 / IO 协程调用，结果回主线程刷 UI |
| `start failed: … Operation not permitted (os error 1)` | 缺 `INTERNET` 权限 | 核对 merged manifest（AAR 已合并，集成 AAR 也查合并结果） |
| 其他机型 `UnsatisfiedLinkError` | 仅内置 `arm64-v8a` | `build-rust.sh` 的 ABIS 参数追加并交叉编译，宿主 `abiFilters` 同步 |
| HTTP 406 | `Accept` 少了 `application/json` 或 `text/event-stream` | 两者都带 |
| HTTP 401 / 403 / 503 | token 缺失 / 错误；策略拒绝；未就绪 | `Authorization: Bearer <token>`，取 `server.bearerToken` 或显式配置 |
| 严格客户端 400 | 缺 `_meta` / `Mcp-Name` / `Mcp-Session-Id` 等头 | 按客户端要求补头，initialize 后带 `Mcp-Session-Id` |
| 注册报错 / 调用类型错 | 重名；`suspend`/`vararg`；形参类型不支持；类型不匹配 | 唯一 `domain_action` 名；改普通阻塞方法；用支持类型；看异常里的工具/参数/期望/实际类型 |
| release 混淆后调用全 `INTERNAL` | R8 裁掉工具回调入口 | 保留 AAR 自带 `proguard.txt` 的 keep 规则，勿手动剔除 |
| 工具描述 / 新增工具没生效 | 无 `tools/list_changed` 推送 | 重启服务（stop/destroy → 重新 build/start） |

## 红线

- 端口前置：装 EGM 必先读档案 `P` 并增量登记未覆盖项目（扫描有界，超时以 `P` 为准），再选档案外端口；EGM 端口不得与 `P` 内其他项目重复，端口变更同步回 `P`。
- 只对接 EGM 服务端 SDK；不承诺限制清单之外的未实现能力，不编造未实测；未测标「待实测」。
- 业务工具由宿主注册，不写进 SDK。
- `start/stop/destroy` 禁止在 Android 主线程调用。
- 真机：未获用户同意不碰手机；禁止反复 `am start` 拉起 App、禁止 uiautomator 乱摸界面；ADB 只做必要动作（装包、端口转发、清理）；需点屏幕先告知步骤或让用户手动。
- 改 EGM 源码前先 `verify.sh` 拿基线，改后全量复跑并核对产物 sha256。
- 不写死机器路径 / token / 设备地址；版本与 API 事实以 `R` 源码和文档为准；引用哈希 / 验收数字写明来源文档。
- 提示词模板、网卡枚举、token 生成与脱敏、端点拼接等固定逻辑一律交 SDK API，宿主不手拼。
- 测试本 skill 自身开子代理跑探测 / 试跑，只带结论回主上下文。
