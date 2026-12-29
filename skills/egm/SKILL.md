---
name: egm
description: "V2.1.0 · EGM：只对接 EGM 服务端 SDK（0.8.0，纯 IPv4、无 UI）——Gradle/AAR 集成、@EgmTool 业务工具、Rust EgmServerBuilder、bindAddresses 多选具体 IPv4 绑定（默认 127.0.0.1，0.6.0 已移除 All/0.0.0.0 模式）、validateBindAddresses 保存前校验、宿主接入契约（SDK 无 UI）、强制 Bearer token、EgmClientPrompt 接入提示词 API、EgmStatus 状态查询、工具结果契约、Host/Origin 安全、verify 验收、JNI/原生构建排障。触发词：EGM、Elegant Geek MCP Server SDK、egm-core、egm-jni、@EgmTool、@EgmToolParam、EgmServer、bindAddresses、EgmNetworks、EgmClientPrompt、EgmToken、EgmStatus、Android 接入 EGM 服务端、EGM AAR 排障、EGM SDK、EGM 构建、EGM verify。仅当任务涉及对接/开发/构建/排查 EGM 服务端 SDK 时使用；不用于 MCP 接入/连接、MCP 客户端/探针配置、端口校验与端口档案（走 mcp-link skill）；不用于通用 MCP 协议/概念问答（查 MCP 规范文档）；不用于设备连通/ADB（走 eglink）。"
metadata:
  version: "2.1.0"
  category: "workflow"
  tags: "egm, sdk, android, rust, server"
  owner: "ElegantGeek"
---

# EGM — Elegant Geek MCP Server SDK v0.8.0（skill V2.1.0）

职责边界：**只对接 EGM 服务端 SDK**——纯通用 MCP Server SDK，只提供 MCP 服务端能力（tools/resources/resource templates/prompts/completions、Streamable HTTP + stdio、具体 IPv4 地址列表绑定、强制 Bearer、Host/Origin、4 MiB 请求体、并发闸口、状态查询、EgmClientPrompt 文本提示词）；**无任何 UI / Compose / 示例工程**；业务工具、业务封装、生命周期/保活与界面由宿主 App 自行实现，SDK 不内置业务工具、不绑定部署场景。**MCP 接入/连接、MCP 客户端/探针配置、端口校验与端口档案 → `mcp-link` skill**（端口档案 `~/.mcp/mcp-ports.md` 归它管）；设备连通/ADB → `eglink`。

## 键

- `R` = EGM 仓库根；未指定先问，不猜。
- `A` = 目标宿主工程根；未给且只贴代码 → 占位 / 相对路径，落盘改文件先问。
- `V` = SDK 版本，基线 `0.8.0`；`R` 版本更高或事实冲突 → 以 `R` 源码/文档为准并先更新本 skill。

## 事实快照（0.8.0，纯 IPv4、无 UI）

- 坐标与基线：`com.elegantgeek.egm:egm:0.8.0`（本地 maven `R/android/maven` 或 `libs/egm-0.8.0.aar`）；minSdk 24 / compileSdk 35 / JDK 17；ABI 仅 `arm64-v8a`；AAR 清单已合并 `INTERNET`；POM 依赖 `kotlin-stdlib` + `kotlin-reflect 2.4.20`（api）；混淆 keep 规则以 AAR 内 `proguard.txt` 为准（保留 `EgmClientPrompt` 公共 API）。发布集 `R/dist/` 五件：`EGM-0.8.0.aar`、`EGM-0.8.0-maven.zip`、`EGM-0.8.0-src.tar.gz`（单一根 `EGM/`）、`EGM-CHANGELOG-v0.8.0.md`、`EGM-SHA256SUMS-v0.8.0.txt`；无安装包、示例工程或 UI。
- 传输与鉴权：Streamable HTTP（单端点，默认 `/mcp`，`port=0` 系统分配并回读）+ stdio；强制 Bearer，**不允许匿名**；token 留空/空白启动自动生成 `egm_` + Base64Url(32B)，随机源优先 OS `getrandom`、其次 `/dev/urandom`，全失败 fail-closed（不落弱 token）；`EgmToken.generate()/mask()`；status/日志不回显明文 token。Bearer 解析按 RFC 6750 大小写不敏感（`bearer <token>`、`Bearer   <token>` 均接受）。
- 网络（唯一模型）：**多选具体 IPv4 地址列表绑定**（单一多选地址范围）；0.6.0 已移除 `EgmNetworkMode` / `Selected` / `All` / `listen_all()` / `listen_selected()` / `RunningServer::mode()`，拒绝 `0.0.0.0` 通配监听。SDK 只提供「可选 IPv4 列表 + 选中地址校验/绑定」：宿主自行把 `EgmNetworks.list()` 展平成单一多选列表并实现全选 / 清空等列表操作；SDK 无 UI，不提供单独的 `127.0.0.1` 回环开关或专用 API，`127.0.0.1` 只是列表里的普通一项。
  - Kotlin `EgmServer.Builder.bindAddresses: MutableList<String>`，默认 `mutableListOf("127.0.0.1")`；`EgmServer.bindAddresses` 只读返回原始输入（不去重）；多选、去重、保序在 `build()` / `start()` / 配置序列化阶段生效；不自动叠加 `127.0.0.1`（只列它=仅本机），未列出地址不开端口；空列表抛 `EgmException`（消息含 `builder.bindAddresses 不能为空`）。
  - 校验只接受具体 IPv4 字面量，拒绝 `0.0.0.0`、IPv6、方括号、主机名、非法 IPv4、链路本地 `169.254.0.0/16`、组播 `224.0.0.0/4`、广播 `255.255.255.255`；`build()` 与 `start()` 同口径校验（build 后改字段，start 会再校验并拒绝）。
  - JSON 配置唯一网络键：`network.addresses`（具体 IPv4 字符串数组）；显式空数组、含 `0.0.0.0` 或非法项报错；省略 `addresses` 沿用默认 `["127.0.0.1"]`。旧 `network.mode`（all/selected/loopback）、`network.selectedIps`、`bind.address="0.0.0.0"` 明确报 0.6.0 迁移错误（含 `network.addresses` 提示）；无 `network` 时旧 `bind.address` 兼容：`""`/`127.0.0.1`/`localhost` → `["127.0.0.1"]`，其余具体 IPv4 → `[该地址]`。
  - Android `buildConfigJson` 显式构造 `org.json.JSONArray` 写入 `network.addresses`（Android 的 `JSONObject.put(List)` 会按 `toString()` 写成字符串；JVM 不暴露该差异；宿主自拼 JSON 也必须用 `JSONArray`）；只输出 `bind{port,path}` + `network.addresses`，不再输出 `bind.address` / `mode` / `selectedIps`。
- 网卡枚举与校验：`EgmNetworks.list()` 枚举 up 接口的 IPv4（接口名 + 地址；含局域网/VPN/`tailscale0`/`tun0`/easytier 等具体 IPv4；**含 `127.0.0.1` 且按地址去重**；过滤未指定/链路本地/组播/广播；异常回退至少 `127.0.0.1`）；`EgmNetworks.validateIpLiteral(raw)` 严格校验并规范化 IPv4 字面量（拒绝 `0.0.0.0`/IPv6/方括号/主机名/链路本地/组播/广播；报错字段名 `builder.bindAddresses`）；无 `loopback()` / `allAddresses()` 独立入口。`EgmNetworkAddress(address, interfaceName, displayName)` 含 `endpoint(port, path)`（0.7.0 起无 `isLoopback` 回环专用字段，`127.0.0.1` 只是普通可选项，与其它地址同构）；`EgmNetworkInterface(name, displayName, addresses)`。`EgmNetworks.validateBindAddresses(raw: List<String>): List<String>`（0.8.0 新增，宿主保存前校验）：逐项 `validateIpLiteral`、去重保序；空列表抛 `EgmException`（`builder.bindAddresses 不能为空：至少需要一个具体 IPv4 地址，实际 [...]`，与 Builder 一致）；非法项透传错误；`Builder.validate()` / `buildConfigJson()` 统一复用它。
- 状态：`EgmServer.status()` 返回 `EgmStatus(addr, port, addrs, path, running, tools, raw)`（**无 `mode`**；`addrs` 为实际绑定具体 IPv4 `ip:port` 列表，统一端口；`addr` 为首地址；绝不出现 `0.0.0.0`）；`EgmStatus.fromJson(String)` 兼容运行态 `status:"running"` 与未运行 `running:false`。Rust `status_json()` 字段契约：`status:"running"`、`running:true`、`name/version/transport/addr/port/addrs/path/tools/toolCount/concurrentRequests/maxConcurrent/uptimeMs/capabilities`（无 `mode`、无遗留 `endpoint`、不回显 token）。宿主状态查询走此 API，不通过 MCP 工具。
- `EgmClientPrompt`（纯 SDK 公共对象，无 UI）：输出极简四段“固定头 + 端点 + 单独一行 `端口：<port>` + Authorization”；整个提示词只出现一行 `端口：<port>`（单端点/多端点均恰好一次），端点 URL 内保留端口。`HEADER` = `请帮我配置这个 MCP 服务（Streamable HTTP）：`；`build(server)` 取实际 `status().addrs`（仅 `addrs` 为空时由 `addr`/`port` 兜底；未启动/状态空抛 `EgmException`），端口取 `status().port`（回退 `server.port`）；纯函数 `build(addrs, port, path, token)`（无 mode 参数）。单端点 `端点：http://<addr>:<port><path>`；多端点先 `端点：` 再逐行 URL（去重保序）；随后固定一行 `端口：<port>`；末行 `Authorization: Bearer <token>`。**只输出实际绑定的具体 IP，防御性过滤 `0.0.0.0`**；无网络模式/可达性/占位/路径/请求头/`Content-Type`/`Accept`/协议说明；不依赖 `EgmNetworks`，无其它模板。
- 并发与安全：`session.maxConcurrent` 许可绑定到响应体生命周期（SSE 流关闭/连接断开才释放），覆盖工具真实执行期，超限返回 503 `UNAVAILABLE`（`max_concurrent_reached`）；`status_json().concurrentRequests` 为真实在途计数。Host/Origin 白名单先于鉴权；Host 白名单始终只由实际绑定的具体 IP 推导，仅绑定含 `127.0.0.1` 时允许 `localhost`（无关闭白名单特例）；Origin 白名单逻辑保留；请求体上限 4 MiB（413）；绑定整组失败回滚；`tokenTtlMs` 预留未生效。
- 工具契约：
  - Kotlin `@EgmTool(name, title, description, readOnly, destructive, idempotent, openWorld)` + `@EgmToolParam(description, required)`；禁 `suspend`/`vararg`；工具名同服务唯一；回调在工作线程，必须线程安全。
  - Kotlin 返回值映射：`Map` → `structuredContent` + JSON text；`String`/标量/列表 → text；`Unit`/`null` → 空 content；Kotlin 异常 → `isError=true` 文本；未知工具 → `isError=true` 文本 `tool_not_found: <name>`。入参 Schema 由类型推导（`String` string、`Int`/`Long` integer、`Double`/`Float`/`Number` number、`Boolean` boolean、`List` array、`Map` object）；非空且无默认值参数必填，可空/有默认值可选，`required` 可覆盖。
  - Rust `ToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>`；`ToolHandler = Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>`；`egm-core` 重导出 `CallToolResult`/`ContentBlock`；`Ok` 原样返回，`Err(msg)` 自动转 `isError=true` 错误结果，未知工具返回 `tool_not_found: <name>`。
- 公共 API：
  - Kotlin `EgmServer(.Builder)` / `EgmStatus` / `EgmException` / `EgmNetworkAddress` / `EgmNetworkInterface` / `EgmNetworks` / `EgmClientPrompt` / `EgmToken` / `@EgmTool` / `@EgmToolParam`（`EgmNetworkMode` 已移除）。`EgmServer` 只读属性 `isRunning/bearerToken/port/addr/addrs/path/bindAddresses`，方法 `start()/stop()/status()/destroy()` 并实现 `AutoCloseable`（`close()` 等价 `stop()`）；`start()` 重校验同 `build()`，重复调用不重复启动，任一环节（含状态解析）失败立即 destroy 并清空运行态。`Builder` 属性 `name`（默认 `egm-android`）/`version`（默认 `0.8.0`）/`instructions`/`token`/`bindAddresses`/`port`（默认 `0`）/`path`（默认 `/mcp`）/`taskEnabled`（默认 `false`）/`maxConcurrent`（16）/`shutdownTimeoutMs`（10000）；方法 `addTool(vararg)` / `addTools(List)` / `build()`。
  - Rust `EgmServerBuilder`：`new(name, version, instructions)`、`.bind_addr(addr)`（仅未显式设网络时旧地址推导；`0.0.0.0` 在 `start_http` 校验阶段报错；已设网络时只更新端口不覆盖地址）、`.bearer_token(token)`、`.instructions(text)`、`.network(NetworkConfig{addresses})`、`.bind_addresses(ips)`、`.from_config_json(json)`、`.register_tool/resource/template/prompt/completion(...)`、`.build() -> EgmServer`。`EgmServer`：`handler()/registry()/status_json()/token()/from_config(...)/from_config_json(...)/serve_stdio()/serve_http()/start_http() -> RunningServer`。`RunningServer::{addr, addrs, port, token, status_json, shutdown, wait}`。`NetworkConfig{addresses}` 默认 `["127.0.0.1"]`；`validate_bind_address` / `normalize_bind_addresses` 可用；`EgmConfig::from_json_str` 解析 JSON（唯一网络键 `network.addresses`）。
- 限制（不得承诺）：`taskEnabled` 默认 `false`（以源码为准），Tasks 默认关、无 `tasks/list`、存进程内存；`logging/setLevel` 仅记录等级、不产生客户端日志输出；HTTP 批量 JSON-RPC 数组 400；Origin 默认不校验；`suspend`/`vararg` 不支持；数据类/自定义对象无结构化 Schema；无 `tools/list_changed` 推送；无任何 UI；不内置前台服务/保活；其余预留配置以源码为准。

## 流程

1. **准入与定场景**：读懂 `R/README.md` 与对应文档（协议 `docs/SPEC.md`，Rust `docs/CORE-API.md`，Android `docs/ANDROID.md`，网络 `docs/NETWORK-ACCESS.md`），核对 `V`；遇 MCP 接入/连接、客户端/探针配置、端口校验与端口档案 → 转 `mcp-link` skill；设备未连通 → `eglink`。出口：`R`、`A` 与事实对齐，范围明确。
2. **Android 接入**：`A` 仓库源加 `maven { url = uri("<R>/android/maven") }`，依赖 `com.elegantgeek.egm:egm:$V`（或 `files("libs/egm-0.8.0.aar")`）；`R/android/maven` 为空（fresh clone）先按步 8 构建发布，或直接用 `R/dist/EGM-0.8.0.aar`/本地 AAR；用本地 AAR 时 POM 不生效，必须显式加 `kotlin-stdlib` 与 `kotlin-reflect:2.4.20`；核对 minSdk ≥ 24、compileSdk 35、JDK 17、`abiFilters += "arm64-v8a"`、merged manifest 含 `INTERNET`。出口：工程可编译。
3. **宿主嵌入**：在宿主 App 自身进程（需要暴露 MCP 服务的那个进程）装配并启动；多进程 App 只在目标进程拉一次；进程判定、单例/防重复、保活、生命周期与所有 UI 由宿主实现。SDK 不提供进程判断、单例辅助或 UI 组件；一键接入文本用 `EgmClientPrompt.build(server)`（或纯函数重载），复制由用户主动操作；token 不 hardcode、不写日志。出口：服务在宿主进程内按需启停且可拿到接入提示词。
4. **写业务工具**：宿主类写 `@EgmTool(...)` + `@EgmToolParam(...)`；返回值与入参 Schema 按工具契约映射；禁 `suspend`/`vararg`；工具名唯一；回调线程安全；改工具/描述须重启服务生效。出口：`tools/list` 可见且可调用。
5. **装配与启停**：`EgmServer.Builder().apply { name; version; instructions; token; bindAddresses; port; path; taskEnabled; maxConcurrent; shutdownTimeoutMs; addTool(...) }.build()`；`bindAddresses` 默认 `mutableListOf("127.0.0.1")` 只是初始/未配置默认，多选具体 IPv4（宿主把 `EgmNetworks.list()` 展平成单一多选列表，自行做全选/清空与保存按钮；清空=0 项、不自动回填；保存前调 `validateBindAddresses`，空列表弹窗报错并阻止保存/重启，未保存不生效；SDK 无 UI）；`build()` 与 `start()` 同口径校验（端口越界、path 空/非 `/` 开头、`bindAddresses` 空列表或非法 IPv4（含 `0.0.0.0`/IPv6/方括号/主机名/链路本地/组播/广播）、并发/超时非正），非法抛 `EgmException`；`start()` 失败立即 destroy 并清空运行态；`start()/stop()/destroy()` 阻塞，禁主线程 → 后台线程/IO 协程；退出调 `destroy()`/`close()`；运行状态读 `server.status()`。出口：服务可起停且读到地址与 token。
6. **Rust 侧**：`EgmServerBuilder::new(name, version, instructions)`（默认绑定 `["127.0.0.1"]`）→ `register_tool/resource/template/prompt/completion` → `bind_addresses(["127.0.0.1", …])` / `network(NetworkConfig{addresses})` / `from_config_json` / `bind_addr`（兼容旧地址，仅未显式设网络时生效）→ `build()` → `serve_stdio` / `serve_http` / `start_http` → `RunningServer::{addr, addrs, port, status_json, wait, shutdown}`；`status_json()` 含 `status/running/concurrentRequests/maxConcurrent` 且不含 `endpoint`/`mode`；配置项见 `R/egm-core/src/config.rs` 与源码；CLI/启动入口由宿主实现。出口：编译并跑通。
7. **配置与安全**：token 只从运行配置 / `server.bearerToken` 取，不写死、不写日志；UI 只展示 `EgmToken.mask(...)` 脱敏值（UI 由宿主实现），复制为用户主动操作；多选具体 IPv4（需要跨设备就连同局域网/VPN 具体 IP 与 `127.0.0.1` 一起列；`0.0.0.0` 已被拒绝）；配置 path/Origin 白名单；并发闸门限并发；JSON 只写 `network.addresses`（旧 `network.mode`/`selectedIps`/`bind.address=0.0.0.0` 报迁移错误）。出口：配置项逐项确认。
8. **构建打包（改 EGM 仓库 / 出 SDK 产物时）**：Rust `cargo build --workspace --offline`、`cargo test --workspace --offline`、`cargo doc --workspace --no-deps --offline`、`cargo clippy --workspace --offline --all-targets`；`cd R/android && ./build-rust.sh`（host debug cdylib + arm64-v8a NDK；追加 ABI 用 `ABIS="arm64-v8a x86_64" ./build-rust.sh`）；`cd R/android && ./gradlew :egm:testDebugUnitTest :egm:assembleRelease :egm:publishReleasePublicationToMavenRepository --offline --no-build-cache`（JDK 17）；发布集 `bash R/scripts/package-release.sh` 生成到 `R/dist/`（`EGM-0.8.0.aar` / `EGM-0.8.0-maven.zip` / `EGM-0.8.0-src.tar.gz` / `EGM-CHANGELOG-v0.8.0.md` / `EGM-SHA256SUMS-v0.8.0.txt`）；宿主接入只跑宿主自身 Gradle 构建。出口：产物落盘。
9. **仓库验收（改 EGM 仓库 / 出 SDK 产物时）**：`bash R/scripts/verify.sh`（纯 SDK 全量验收，要求 FAIL=0；另可 `cargo test`/`clippy`/`doc`；脚本自动读 `R/skills/egm/SKILL.md` 版本，无需手改常量）；未真机实测项标注。出口：结果与预期一致。
10. **排障**：按下方坑表定位；未命中 → 查 `R/docs/` 与源码再验证；结论区分已确认/推测/未查完。出口：根因 + 修法 + 复验。
11. **交付**：报改动文件、使用的 `V` 与产物、已跑命令与结果、未实测项；改过本 skill 一并说明。出口：用户可照单复现。

## 坑（现象 → 根因 → 修法）

| 现象 | 根因 | 修法 |
| --- | --- | --- |
| 启动报 `anonymous access is not allowed` | 强制 Bearer，匿名被拒 | 配 token；或留空由 SDK 自动生成 `egm_…` |
| Builder 编译找不到 `host` / `allowAnonymous` | 无此二字段 | 改用 `bindAddresses`；token 留空即自动生成 |
| 编译/运行找不到 `EgmNetworkAddress.isLoopback` 或 4 参构造 | 0.7.0 已删除回环专用展示标记（`127.0.0.1` 只是普通可选项） | 用 3 参构造 `EgmNetworkAddress(address, interfaceName, displayName)`；需要区分就由宿主按 `address` 自行判断 |
| 编译找不到 `EgmNetworkMode` / `.Selected` / `.All` / `.listen_selected()` / `.listen_all()` | 0.6.0 已移除模式概念（迁移报错） | Kotlin 改用 `Builder.bindAddresses = mutableListOf("127.0.0.1", …)`；Rust 改用 `bind_addresses([...])` 或 `network(NetworkConfig{addresses})`；默认 `["127.0.0.1"]` |
| JSON 报 `network.mode ... removed in EGM 0.6.0` / `network.selectedIps ...` | 旧模式/旧键已移除（迁移） | 改 `network.addresses:["127.0.0.1", "192.168.1.5"]`（列具体 IPv4） |
| 启动/装配报 `bindAddresses` 空 | 绑定地址列表必须至少一个具体 IPv4；空列表保存必须失败 | 宿主保存前调 `EgmNetworks.validateBindAddresses(list)` 并弹窗报错、阻止保存/重启；至少勾选一个合法 IPv4 |
| 报 `bindAddresses` 拒绝 `0.0.0.0` / `bind.address=0.0.0.0` 迁移错误 | 0.6.0 已移除 All / `0.0.0.0` 通配监听 | 列具体 IPv4（本机 `127.0.0.1` + 需要的局域网/VPN 具体 IP，可取自 `EgmNetworks.list()`） |
| Android 真机启动报 `network.addresses must be an array of IP strings` | Android `org.json` 把 Kotlin/Java `List` 直接 `put` 会按 `toString()` 写成字符串（JVM 不暴露） | 用 0.8.0 SDK（0.6.0 起已显式 `JSONArray`）；宿主自拼配置 JSON 必须构造 `JSONArray` 逐项 `put` 字符串，不要传 `List` |
| 只填 `192.168.1.5` 但 `127.0.0.1` 连不上 | 只绑列出的地址，不自动叠加回环 | 需要本机也访问就同时列上 `127.0.0.1` |
| Host 403（用 IP/localhost 访问被拒） | Host 白名单只由实际绑定 IP 推导；仅绑定含 `127.0.0.1` 才允许 `localhost` | 客户端 Host 用绑定列表中的具体 IP；本机要 `localhost` 就同时绑 `127.0.0.1` |
| 填非 IPv4/主机名/特殊地址报错 | 校验仅接受具体 IPv4 字面量 | 改合法 IPv4 字面量；`0.0.0.0`、IPv6、方括号、主机名、`169.254.0.0/16`、`224.0.0.0/4`、`255.255.255.255` 均拒绝 |
| 绑定失败/端口占用报错带 `ip:port` | 任一地址绑定失败即回滚已绑监听 | 换端口或释放占用后重启 |
| 枚举不到可用网卡/地址重复 | 网卡可用性随环境 | 用 `EgmNetworks.list()`（已含 `127.0.0.1` 且去重）；异常回退也保证含 `127.0.0.1` |
| 清空地址列表后又出现 `127.0.0.1` / 显示已清空但实际仍绑定旧地址 | 宿主“伪清空”或自动回填默认值；SDK 从不回填 | 清空就是 0 项（`mutableListOf()`）；默认 `["127.0.0.1"]` 只用于初始配置；未点保存不生效，保存前用 `validateBindAddresses` 校验，空列表弹窗报错并阻止保存 |
| `EgmClientPrompt.build(server)` 报未启动 | 服务器未运行或状态快照为空 | 在 `start()` 成功并拿到 `status()` 后调用 |
| 提示词出现网络模式/可达性/占位/路径/请求头/协议说明，或端口行缺失/重复 | 旧模板冗余说明；自行拼接易重复 | 用 0.8.0；输出固定四段：固定头 + 端点 + 单独一次 `端口：<port>` + Authorization，仍无其它说明 |
| 提示词或端点里出现 `0.0.0.0` | 旧版本允许 `0.0.0.0` 端点 | 0.6.0 起 `0.0.0.0` 被拒绝且提示词防御性过滤；升级到 0.8.0，检查配置为具体 IPv4 |
| 点 Start/Stop 卡死或 ANR | 主线程调阻塞 `start/stop/destroy` | 后台线程 / IO 协程调用，结果回主线程刷 UI |
| `start failed: … Operation not permitted` | 缺 `INTERNET` 权限 | 核对 merged manifest（AAR 已合并，集成 AAR 也查合并结果） |
| 其他机型 `UnsatisfiedLinkError` | 仅内置 `arm64-v8a` | `ABIS="arm64-v8a x86_64" ./build-rust.sh` 追加并交叉编译，宿主 `abiFilters` 同步 |
| 注册报错 / 调用类型错 | 重名；`suspend`/`vararg`；形参类型不支持；类型不匹配 | 唯一工具名；改普通阻塞方法；用支持类型；看异常里的工具/参数/期望/实际类型 |
| release 混淆后工具回调失败 | R8 裁掉工具回调入口 | 保留 AAR 自带 `proguard.txt` 的 keep 规则，勿手动剔除 |
| release 混淆后找不到 `EgmClientPrompt` | 旧版 consumer-rules 未 keep 该公共类 | 用 0.8.0 SDK（0.6.0 起 AAR `proguard.txt` 已 keep `EgmClientPrompt` 公共 API） |
| 工具描述/新增工具没生效 | 无 `tools/list_changed` 推送 | 重启服务（stop/destroy → 重新 build/start） |
| `build()` 后改 Builder 字段再 `start()` 报 `EgmException` | `start()` 与 `build()` 同口径重校验（端口/path/网络/并发/超时） | 修正字段值后重新 `build()` 或直接 `start()`（合法值可正常启动） |
| `.bind_addresses(...).bind_addr(...)` 后绑定地址被改写 | 旧版 `bind_addr` 无条件重算网络 | 用 0.8.0（0.6.0 起显式网络不被 `bind_addr` 覆盖）或调整调用顺序：先 `bind_addr` 再 `bind_addresses`/`network` |
| 慢工具执行期间并发仍超限 / `concurrentRequests` 不反映在途 | 0.5.1 许可在响应头返回即释放 | 用 0.8.0：许可随响应体/SSE 释放，覆盖工具真实执行期；超限返回 503 `max_concurrent_reached` |

## 红线

- 只做 EGM 服务端 SDK 对接/开发/构建/验收；MCP 接入/连接、客户端/探针配置、端口校验与端口档案交 `mcp-link` skill；设备连通交 `eglink`；不承诺限制清单之外的未实现能力，不编造未实测；未测标「待实测」。
- 纯 SDK、无任何 UI/Compose：不往 SDK 加页面/控件/示例工程；业务工具由宿主注册，不写进 SDK；不绑定部署场景，不内置进程判定/单例辅助类型。
- `start/stop/destroy` 禁止在 Android 主线程调用。
- 宿主接入契约（SDK 不提供 UI）：单一多选 IPv4 列表，`127.0.0.1` 普通一项；`bindAddresses` 默认 `["127.0.0.1"]` 仅初始/未配置默认；清空必须为 0 项（不伪清空、不自动回填 `127.0.0.1`）；空列表保存必须失败并弹窗报错；宿主提供保存按钮（未保存不生效）与空选弹窗，全选/清空操作同一列表；SDK 只提供 `list()` + `validateBindAddresses()`，不加 UI/开关/弹窗。
- 真机：未获用户同意不碰手机；禁止反复 `am start` 拉起 App、禁止 uiautomator 乱摸界面；ADB 只做必要动作（装包、端口转发、清理）；需点屏幕先告知步骤或让用户手动。
- 不写死机器路径 / token / 设备地址；版本与 API 事实以 `R` 源码和文档为准。
- 0.8.0 不声称已真机实测；测试只写运行 `verify.sh` 要求 FAIL=0，不写死用例数字 / 产物哈希。
- 测试本 skill 自身开子代理跑探测 / 试跑，只带结论回主上下文。