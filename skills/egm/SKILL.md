---
name: egm
description: "V1.7.1 · EGM 两大职责：(A) 对接 EGM 服务端 SDK（0.6.0，纯 IPv4、无 UI）：Gradle/AAR 集成、@EgmTool 业务工具、Rust EgmServerBuilder、bindAddresses 多选具体 IPv4 绑定（默认 127.0.0.1，无 All/0.0.0.0 模式）、强制 Bearer token、EgmClientPrompt 一键接入提示词、状态查询、verify 验收、JNI/原生构建排障；(B) 所有 MCP 配置：MCP 接入/连接、MCP 客户端/探针配置、MCP 服务配置、MCP 端口校验与冲突重选、端口档案 ~/.egm/mcp-ports.md 按项目登记更新。触发词：EGM、Elegant Geek MCP Server SDK、egm-core、egm-jni、@EgmTool、@EgmToolParam、EgmServer、bindAddresses、EgmNetworks、EgmClientPrompt、EgmToken、Android 接入 MCP 服务端、EGM AAR 排障、MCP、MCP 配置、配置 MCP、MCP 接入、连接 MCP、MCP 服务配置、MCP 客户端配置、给 App/模块加 MCP、MCP 端口校验、MCP 端口冲突、修改 MCP 端口、MCP 端口档案、mcp-ports。仅当任务涉及配置 MCP（接入、连接、端口、客户端、服务配置）或对接/开发/排查 EGM 服务端 SDK 时使用；不用于通用 MCP 协议/概念问答（查 MCP 规范文档）；每次使用第一步必须强制端口校验与档案管理。"
metadata:
  version: "1.7.1"
  category: "workflow"
  tags: "egm, mcp, sdk, android, rust, server"
  owner: "ElegantGeek"
---

# EGM — Elegant Geek MCP Server SDK v0.6.0（skill V1.7.1）

职责边界：两大块——**A. EGM SDK 对接与接入**：纯通用 MCP Server SDK，只做 MCP 服务端能力（tools/resources/templates/prompts/completions、Streamable HTTP + stdio、具体 IPv4 地址列表绑定/端口、强制 Bearer、Host/Origin、4MiB、并发控制、状态查询、EgmClientPrompt 文本提示词）；**无任何 UI / Compose / 示例工程**；业务封装由宿主 App 自行实现，SDK 不内置业务工具，不绑定部署场景。**B. MCP 配置（凡涉及配置 MCP 都归这里，都触发本 skill）**：MCP 接入/连接、MCP 客户端/探针配置与验证（initialize→tools/list→调用）、MCP 端口校验与冲突重选、端口档案 `P` 按项目登记更新。**每次使用本 skill 的强制入口（先于一切操作与结论）：读/校验/修正/登记 `P`。**

## 键

- `R` = EGM 仓库根；未指定先问，不猜。
- `A` = 目标宿主工程根；未给且只贴代码 → 占位 / 相对路径，落盘改文件先问。
- `V` = SDK 版本，基线 `0.6.0`；`R` 版本更高或事实冲突 → 以 `R` 源码/文档为准并先更新本 skill。
- `P` = MCP 端口档案，固定 `~/.egm/mcp-ports.md`（`~/.egm/` 目录由本 skill 独占管理），**每次使用本 skill 必查、必校验、必登记**（不得因之前查过或任务类型跳过）；不存在则新建，若只有旧档案 `~/.doubao/mcp-ports.md` 则首次复制迁移其记录（保留内容、不删旧文件）。每条记录：项目/位置 · 端口 · 协议 · 绑定地址 · 来源 · 日期；增量合并，不删其它项目记录；端口变化只更新对应项目条目。

## 事实快照（0.6.0，纯 IPv4、无 UI）

- 坐标 `com.elegantgeek.egm:egm:0.6.0`（本地 maven `R/android/maven`，或 `libs/egm-0.6.0.aar`）；minSdk 24 / compileSdk 35 / JDK 17；ABI 仅 `arm64-v8a`；AAR 清单已合并 `INTERNET`。POM 依赖 kotlin-stdlib + kotlin-reflect 2.4.20（api）；混淆 keep 规则在 AAR 内 `proguard.txt`，以其为准。
- 发布集（`R/dist/`，由 `bash R/scripts/package-release.sh` 生成）：`EGM-0.6.0.aar`、`EGM-0.6.0-maven.zip`（本版 maven + metadata）、`EGM-0.6.0-src.tar.gz`（单一根 `EGM/`）、`EGM-CHANGELOG-v0.6.0.md`、`EGM-SHA256SUMS-v0.6.0.txt`（覆盖除自身外 4 件）；无安装包、示例工程或 UI。
- 传输：Streamable HTTP（单端点，默认 `/mcp`，`port=0` 系统分配，实际端口回读）+ stdio；鉴权强制 Bearer，**不允许匿名**；token 留空/空白启动自动生成 `egm_`+base64url(32B)，随机源优先 OS `getrandom`、其次 `/dev/urandom`，全失败 fail-closed（不落弱 token）；`EgmToken.generate()/mask()`；status/日志不回显明文 token。Bearer 解析按 RFC 6750 大小写不敏感（`bearer <token>`、`Bearer   <token>` 均接受）。
- 控制面（纯 SDK）：仅 `EgmServer.start()/stop()/destroy()`、`isRunning`、`status()` 等启停与状态 API；SDK 不提供任何 UI，开关界面与地址选择列表由宿主实现。
- 网络**只有一种模型：多选具体 IPv4 地址列表绑定**（0.6.0 已彻底移除 All / `0.0.0.0` 通配与 Selected/All 模式概念，无 `EgmNetworkMode`）：
  - Kotlin `EgmServer.Builder.bindAddresses: MutableList<String>`，默认 `mutableListOf("127.0.0.1")`（仅本机，安全默认）；`EgmServer.bindAddresses` 只读（返回配置的原始输入，不去重；去重/校验/序列化在 `build()`/`start()` 阶段）。多选、去重、保持顺序；**不自动叠加 `127.0.0.1`**（`127.0.0.1` 只是普通可选项，只列它=仅本机）；未列出的地址端口不开。空列表抛 `EgmException`（消息含 `builder.bindAddresses 不能为空`）。
  - 校验只接受具体 IPv4 字面量，拒绝 `0.0.0.0`、IPv6（`::1`/`fe80::1`/`2001:db8::1`）、方括号（`[::1]`）、主机名（`localhost`/`example.com`）、非法 IPv4、链路本地 `169.254.0.0/16`、组播 `224.0.0.0/4`、广播 `255.255.255.255`。`build()` 与 `start()` 同口径校验（build 后改字段 start 会再校验并拒绝）。
  - JSON 唯一网络配置：`network.addresses`（具体 IPv4 的 JSON 字符串数组）；`network.addresses` 显式空数组、含 `0.0.0.0` 或非法项报错；省略 `addresses` 时沿用默认 `["127.0.0.1"]`。旧 `network.mode`（all/selected/loopback）、`network.selectedIps`、`bind.address="0.0.0.0"` 一律明确报迁移错误（含 `0.6.0` 与 `network.addresses` 提示）。缺 `network` 时旧 `bind.address` 兼容：`""`/`127.0.0.1`/`localhost`→`["127.0.0.1"]`，其余具体 IPv4→`[该地址]`。
  - Android `EgmServer` 已显式构造 `org.json.JSONArray` 逐个写入 `network.addresses`（Android `JSONObject.put` 对 Kotlin/Java `List` 会按 `toString()` 写成字符串，Rust 报 `network.addresses must be an array of IP strings`；JVM `org.json` 不暴露该差异），宿主自拼配置 JSON 也必须用 `JSONArray`；`buildConfigJson` 只输出 `bind{port,path}` + `network{addresses}`，不再输出 `bind.address`/`mode`/`selectedIps`。
- 网卡枚举统一入口：`EgmNetworks.list()`（仅 up 接口，接口名 + IPv4 地址，**包含 `127.0.0.1` 本地选项且按地址去重、不重复**；含局域网 / VPN / tailscale0 / tun0 / easytier 等虚拟网卡具体 IPv4；过滤 `0.0.0.0`/链路本地/组播/广播；枚举异常至少返回 `127.0.0.1`）+ `EgmNetworks.validateIpLiteral()`（严格 IPv4 校验，接受 `127.0.0.1`，拒绝 IPv6/方括号/主机名/未指定/链路本地/组播/广播；报错消息字段名 `builder.bindAddresses`）；无 `loopback()` / `allAddresses()` 独立入口。`EgmNetworkAddress(address, interfaceName, displayName, isLoopback)`（含 `endpoint(port, path)`；`isLoopback` 仅展示标记）；`EgmNetworkInterface`。
- 状态：`EgmServer.status()` 返回 `EgmStatus`（**无 `mode`**；`addrs` 为实际绑定的具体 IPv4 `ip:port` 列表，统一端口；`addr` 为首个绑定地址，`port` 为统一实际端口，均不出现 `0.0.0.0`）；`EgmStatus` 另含 `running/tools/raw`、`EgmStatus.fromJson(String)` 兼容运行态 `status:"running"` 与未运行 `running:false`。Rust `status_json()` 字段契约：`status:"running"`、`running:true`、`name/version/transport/addr/port/addrs/path/tools/toolCount/concurrentRequests/maxConcurrent/uptimeMs/capabilities`（**无 `mode`**）、不含遗留 `endpoint`、不回显 token。宿主状态查询走此 API，不通过 MCP 工具。
- `EgmClientPrompt`（纯 SDK 公共对象，无 UI）：输出极简四段“固定头 + 端点 + 单独一行 `端口：<port>` + Authorization”，整个提示词只出现一行 `端口：<port>`（单端点/多端点均恰好一次）；端点 URL 内保留端口。`EgmClientPrompt.HEADER` 固定首行 `请帮我配置这个 MCP 服务（Streamable HTTP）：`；`build(server)` 直接取实际 `status().addrs`（仅 `addrs` 为空时由 `addr`/`port` 兜底；未启动/状态空抛 `EgmException`），端口取 `status().port`（回退 `server.port`）；纯函数 `build(addrs, port, path, token)`（无 mode 参数）。单端点 `端点：http://<addr>:<port><path>`；多端点先 `端点：` 再逐行 URL（去重保序）；随后固定一行 `端口：<port>`；末行 `Authorization: Bearer <token>`。**只输出实际绑定的具体 IP，防御性过滤 `0.0.0.0`（绝不出现 `0.0.0.0`）**；除上述唯一端口行外，无网络模式/可达性/占位/路径/请求头/`Content-Type`/`Accept`/协议步骤等任何额外文字；不依赖 `EgmNetworks`，无其它模板。
- 并发闸口：`session.maxConcurrent` 许可绑定到响应体生命周期，覆盖工具真实执行期（SSE 流关闭 / 连接断开才释放）；超限返回 503 `UNAVAILABLE`（`max_concurrent_reached`）；`status_json().concurrentRequests` 为真实在途计数（慢工具执行中=1），`maxConcurrent` 为上限。
- Host/Origin 防护：Host/Origin 白名单先于鉴权；Host 白名单**始终只由实际绑定的具体 IP 推导**，仅绑定含 `127.0.0.1` 时允许 `localhost`（不存在关闭 Host 白名单的特例）；Origin 白名单逻辑保留；请求体上限 4 MiB，超限 413；绑定整组失败回滚；`tokenTtlMs` 预留未生效；不新增 Origin 白名单 UI/API。
- 工具结果契约（原生 MCP `CallToolResult`）：
  - Rust `ToolFuture` 返回 `Result<CallToolResult, String>`；egm-core 重导出原生 `CallToolResult`/`ContentBlock`。
  - Kotlin `@EgmTool` 方法返回值经 JNI 变为原生 `CallToolResult`：Map → structuredContent + JSON text；String/标量/列表 → text；Unit/null → 空 content；Kotlin 异常 → `isError=true` 文本结果；未知工具 → `isError=true` 文本 `tool_not_found: <name>`。
  - 业务错误/文本由工具方法自行处理，返回原生 `CallToolResult`。
- 公共 API：Kotlin `EgmServer(.Builder)` / `EgmStatus` / `EgmException` / `EgmNetworkAddress` / `EgmNetworkInterface` / `EgmNetworks` / `EgmClientPrompt` / `EgmToken` / `@EgmTool` / `@EgmToolParam`（`EgmNetworkMode` 已移除）；Rust `EgmServerBuilder` / `EgmServer` / `RunningServer` / `EgmHandler` / `ToolRegistration` / `NetworkConfig{addresses}` / `validate_bind_address` / `normalize_bind_addresses`；`EgmServer.Builder.version` 默认 `0.6.0`；Rust `EgmServerBuilder` 默认绑定 `["127.0.0.1"]`，用 `.bind_addresses([...])` 多选具体 IPv4（`.network(NetworkConfig)` 同效），无 `.listen_all()` / `.listen_selected()` / `RunningServer::mode()`；`.bind_addr()` 仅在未显式设置 `network()`/`bind_addresses()`/JSON `network` 时推导地址列表（`0.0.0.0` 在 `start_http` 校验阶段明确报错），不覆盖显式网络配置。
- 限制（不得承诺）：Builder 字段 `taskEnabled` 默认 `false`（以源码为准），Tasks 默认关、无 `tasks/list`、存进程内存；`logging/setLevel` 仅记录等级、不产生客户端日志输出；HTTP 批量 JSON-RPC 数组 400；Origin 默认不校验；`suspend`/`vararg` 不支持；数据类/自定义对象无结构化 Schema；无 `tools/list_changed` 推送；无任何 UI；其余预留配置以源码为准。

## 流程

1. **每次使用强制入口：MCP 端口校验与档案管理（不得跳过，先于任何 EGM/MCP 操作与结论）**：每次本 skill 被使用，无论任务类型（含 EGM 接入/更新、改端口/网络、MCP 接入/重连、排障、咨询），第一步都必须：确保并完整读取 `P`（缺失则创建/首次迁移）；核对档案格式、重复端口、过期/不一致记录；若目标项目已知则校验其配置/实际端口是否与 `P` 内其它项目重复（例：A=5555、B=5555 → 冲突），同机能查就查实际监听（`ss -ltn` / 项目已有配置）；发现档案不对/缺失/过期/端口冲突 → 当场修正档案并重新校验，涉及目标项目则改目标项目 EGM 配置（Kotlin `EgmServer.Builder.port`，Rust `EgmServerBuilder` / 配置 JSON 的 `port`，按项目实际）→ 重新构建 / 启动 → 复验实际绑定端口与第 10 步 MCP 接入 → 更新 `P` 该项目条目。`port=0` 启动后从 `server.status()` 读实际端口，再按同规则校验/登记。通过 → 在 `P` 登记项目/位置、端口（自动分配记实际端口）、协议、绑定地址、来源/日期。出口：`P` 已完成本次核对/修正/登记且端口无冲突；未完成不得做后续任何 EGM/MCP 操作。
2. **准入与定场景**：读懂 `R/README.md` 与对应文档（协议 `docs/SPEC.md`，Rust `docs/CORE-API.md`，Android `docs/ANDROID.md`，网络 `docs/NETWORK-ACCESS.md`），核对 `V`。出口：`R`、`A` 与事实对齐。
3. **Android 接入**：`A` 仓库源加 `maven { url = uri("<R>/android/maven") }`，依赖 `com.elegantgeek.egm:egm:$V`（或 `files("libs/egm-0.6.0.aar")`）；`R/android/maven` 为空（fresh clone）先按步 9 构建发布，或直接用 `R/dist/EGM-0.6.0.aar` / 本地 AAR；用本地 AAR 时 POM 不生效，必须显式加 `kotlin-stdlib` 与 `kotlin-reflect:2.4.20`；核对 minSdk ≥ 24、compileSdk 35、JDK 17、`abiFilters += "arm64-v8a"`、merged manifest 含 `INTERNET`。出口：工程可编译。
4. **宿主嵌入**：在宿主 App 自身进程（需要暴露 MCP 服务的那个进程）装配并启动；多进程 App 只在目标进程拉一次，进程判定、单例 / 防重复、保活、生命周期与所有 UI 由宿主自行实现。SDK 不绑定部署场景，也不提供进程判断、单例辅助或 UI 组件；一键 AI 接入文本用 `EgmClientPrompt.build(server)`（或纯函数 `build(addrs, port, path, token)`），复制由用户主动操作；token 不 hardcode、不写日志。出口：服务在宿主进程内按需启停且可拿到接入提示词。
5. **写业务工具**：宿主类写 `@EgmTool(name, title, description, readOnly, …)` + `@EgmToolParam(description, required)`；返回值按工具结果契约映射；禁 `suspend`/`vararg`；工具名同服务唯一；回调在工作线程，必须线程安全；改工具/描述须重启服务生效。出口：`tools/list` 可见且可调用。
6. **装配与启停**：`EgmServer.Builder().apply { name; version; instructions; token; bindAddresses; port; path; taskEnabled; maxConcurrent; shutdownTimeoutMs; addTool(...) }.build()`；`bindAddresses` 默认 `mutableListOf("127.0.0.1")`（多选具体 IPv4、去重保序，可配合 `EgmNetworks.list()` 供宿主勾选）；`build()` 与 `start()` 执行同一套校验（端口越界、path 空/非 `/` 开头、`bindAddresses` 空列表或非法 IPv4（含 `0.0.0.0`/IPv6/方括号/主机名/链路本地/组播/广播）、并发/超时非正；build 后字段仍可变，start 会重校验并拒绝），非法抛 `EgmException`；start 任一环节（含状态解析）失败立即 destroy 并清空运行态；`start()/stop()/destroy()` 阻塞，禁主线程 → 后台线程 / IO 协程，UI 刷新回主线程；退出调 `destroy()`；运行状态读 `server.status()`。出口：服务可起停且读到地址与 token。
7. **Rust 侧**：`EgmServerBuilder::new(name, version, instructions)`（默认绑定 `["127.0.0.1"]`）→ `register_tool/resource/template/prompt/completion` → `bind_addresses(["127.0.0.1", …])` / `network(NetworkConfig{addresses})` / `bind_addr`（仅未显式设网络时旧地址兼容推导，不覆盖先前的 `network`/`bind_addresses`）→ `build()` → `serve_stdio` / `serve_http` / `start_http` → `RunningServer::{addr, port, addrs, status_json, wait, shutdown}`；`status_json()` 含 `status/running/concurrentRequests/maxConcurrent` 且不含 `endpoint`/`mode`；配置项见 `R/egm-core/src/config.rs` 与源码；CLI / 启动入口由宿主实现。出口：编译并跑通。
8. **配置与安全**：token 只从运行配置 / `server.bearerToken` 取，不写死、不写日志；UI 只展示 `EgmToken.mask(...)` 脱敏值（UI 由宿主实现），复制为用户主动操作；多选具体 IPv4（需要跨设备就连同局域网/VPN 具体 IP 与 `127.0.0.1` 一起列；`0.0.0.0` 通配自 0.6.0 起被拒绝）；配置 path/Origin 白名单；并发闸门限并发；JSON 只写 `network.addresses`（旧 `network.mode`/`selectedIps`/`bind.address=0.0.0.0` 报迁移错误）。出口：配置项逐项确认。
9. **构建打包（改 EGM 仓库 / 出 SDK 产物时）**：Rust `cargo build --workspace --offline`、`cargo test --workspace --offline`、`cargo doc --workspace --no-deps --offline`、`cargo clippy --workspace --offline --all-targets`；`cd R/android && ./build-rust.sh`（host debug cdylib + arm64-v8a NDK；追加 ABI 用 `ABIS="arm64-v8a x86_64" ./build-rust.sh`）；`cd R/android && ./gradlew :egm:testDebugUnitTest :egm:assembleRelease :egm:publishReleasePublicationToMavenRepository --offline --no-build-cache`（JDK 17）；发布集 `bash R/scripts/package-release.sh` 生成到 `R/dist/`（`EGM-0.6.0.aar` / `EGM-0.6.0-maven.zip` / `EGM-0.6.0-src.tar.gz` / `EGM-CHANGELOG-v0.6.0.md` / `EGM-SHA256SUMS-v0.6.0.txt`）；宿主接入只跑宿主自身 Gradle 构建。出口：产物落盘。
10. **MCP 接入**：端口校验已过且 `P` 已登记。生成接入词：`EgmClientPrompt.build(server)`（四段：固定头 + 端点 + 单独一行 `端口：<port>` + Authorization；单端点 `端点：http://…`，多端点 `端点：` 后逐行；只列实际绑定的具体 IP，绝不出现 `0.0.0.0`；不自行改写或加工提示词）；或直接配 MCP 客户端：端点 URL、`端口：<port>`、`Authorization: Bearer <token>`，请求头 `Content-Type: application/json` + `Accept: application/json, text/event-stream`，initialize 后带 `Mcp-Session-Id`。探针验证顺序 initialize → `tools/list` → 成功调用（原生 `CallToolResult`）→ 失败调用（`isError:true`），stdio 响应可能乱序、按 JSON-RPC `id` 关联；HTTP 响应为 `text/event-stream`（SSE），首个事件可能是仅含空 `data:` + `id`/`retry` 的预热事件，须按 SSE 聚合连续 `data:` 行、跳过空事件再解析；慢工具执行期间 `status().concurrentRequests` 应为真实在途数，超 `maxConcurrent` 返回 503 `max_concurrent_reached`。失败按坑表排障。接入成功或实际监听地址变化后同步 `P`（地址/日期）。出口：客户端或探针接入成功，且 `P` 与实际监听一致。
11. **仓库验收（改 EGM 仓库 / 出 SDK 产物时）**：`bash R/scripts/verify.sh`（纯 SDK 全量验收，要求 FAIL=0，另可 `cargo test`/`clippy`/`doc`；脚本自动读 `R/skills/egm/SKILL.md` 版本，无需手改常量）；未真机实测项标注。出口：结果与预期一致。
12. **排障**：按下方坑表定位；未命中 → 查 `R/docs/` 与源码再验证；结论区分已确认 / 推测 / 未查完。出口：根因 + 修法 + 复验。
13. **交付**：报改动文件、使用的 `V` 与产物、端口校验结果（冲突证据、是否改端口、实测绑定端口）与 `P` 更新情况、MCP 接入验证结果、已跑命令与结果、未实测项；改过本 skill 一并说明。出口：用户可照单复现。

## 坑（现象 → 根因 → 修法）

| 现象 | 根因 | 修法 |
| --- | --- | --- |
| 启动报 `anonymous access is not allowed` | 强制 Bearer，匿名被拒 | 配 token；或留空由 SDK 自动生成 `egm_…` |
| Builder 编译找不到 `host` / `allowAnonymous` | 无此二字段 | 改用 `bindAddresses`；token 留空即自动生成 |
| 编译找不到 `EgmNetworkMode` / `.Selected` / `.All` / `.listen_selected()` / `.listen_all()` | 0.6.0 起已全部移除（无模式概念） | Kotlin 改用 `Builder.bindAddresses = mutableListOf("127.0.0.1", …)`；Rust 改用 `bind_addresses([...])` 或 `network(NetworkConfig{addresses})`；默认 `["127.0.0.1"]` |
| JSON 报 `network.mode was removed in EGM 0.6.0` / `network.selectedIps was renamed in EGM 0.6.0` | 旧模式 / 旧键已移除 | 改 `network.addresses:["127.0.0.1", "192.168.1.5"]`（列具体 IPv4） |
| 启动/装配报 `bindAddresses` 空 | 绑定地址列表必须至少一个具体 IPv4 | 至少填一个合法 IPv4（如 `127.0.0.1`） |
| 报 `bindAddresses` 拒绝 `0.0.0.0` / `bind.address=0.0.0.0` 迁移错误 | 0.6.0 已移除 All / `0.0.0.0` 通配监听 | 列具体 IPv4（本机 `127.0.0.1` + 需要的局域网/VPN 具体 IP，可取自 `EgmNetworks.list()`） |
| Android 真机启动报 `network.addresses must be an array of IP strings` | Android `org.json` 把 Kotlin/Java `List` 直接 `put` 会按 `toString()` 写成字符串（JVM `org.json` 不暴露） | 用 0.6.0 SDK（已显式 `JSONArray`）；宿主自拼配置 JSON 必须构造 `JSONArray` 逐项 `put` 字符串，不要传 `List` |
| 只填 `192.168.1.5` 但 `127.0.0.1` 连不上 | 只绑列出的地址，不自动叠加回环 | 需要本机也访问就同时列上 `127.0.0.1` |
| 填非 IPv4 / 主机名 / 特殊地址报错 | 校验仅接受具体 IPv4 字面量 | 改合法 IPv4 字面量；`0.0.0.0`、IPv6、方括号、主机名、`169.254.0.0/16`、`224.0.0.0/4`、`255.255.255.255` 均拒绝 |
| 绑定失败 / 端口占用报错带 `ip:port` | 任一地址绑定失败即回滚已绑监听 | 换端口或释放占用后重启 |
| 目标端口与 `P` 内其它项目重复 / 已被占用 | 未做端口校验或沿用旧端口（如两项目同为 5555） | 按步 1 选不重复且空闲的端口，改 `Builder.port` / 配置 JSON 的 `port`，重新构建启动、复验并更新 `P` |
| MCP 客户端连到旧端口 / 端口与提示词不一致 | 改端口后未重发接入词或未改客户端配置 | 重新 `EgmClientPrompt.build(server)`（含唯一的 `端口：<port>` 行）或改客户端配置，并同步 `P` |
| 枚举不到可用网卡 / 地址重复 | 网卡可用性随环境 | 用 `EgmNetworks.list()`（已含 `127.0.0.1` 且去重）；异常回退也保证含 `127.0.0.1` |
| `EgmClientPrompt.build(server)` 报未启动 | 服务器未运行或状态快照为空 | 在 `start()` 成功并拿到 `status()` 后调用 |
| 提示词出现网络模式/可达性/占位/路径/请求头/协议说明，或端口行缺失/重复 | 旧模板冗余说明；自行拼接易重复 | 用 0.6.0；输出固定四段：固定头 + 端点 + 单独一次 `端口：<port>` + Authorization，仍无其它说明 |
| 提示词或端点里出现 `0.0.0.0` | 旧版本允许 `0.0.0.0` 端点 | 0.6.0 起 `0.0.0.0` 被拒绝且提示词防御性过滤；升级到 0.6.0，检查配置为具体 IPv4 |
| 点 Start/Stop 卡死或 ANR | 主线程调阻塞 `start/stop/destroy` | 后台线程 / IO 协程调用，结果回主线程刷 UI |
| `start failed: … Operation not permitted` | 缺 `INTERNET` 权限 | 核对 merged manifest（AAR 已合并，集成 AAR 也查合并结果） |
| 其他机型 `UnsatisfiedLinkError` | 仅内置 `arm64-v8a` | `ABIS="arm64-v8a x86_64" ./build-rust.sh` 追加并交叉编译，宿主 `abiFilters` 同步 |
| HTTP 406 | `Accept` 少了 `application/json` 或 `text/event-stream` | 两者都带 |
| 探针解析失败 / 响应看似空事件 | HTTP 响应是 SSE，首个事件可能是仅含空 `data:` + `id`/`retry` 的预热事件 | 按 SSE 聚合 `data:` 行、跳过空事件，取 JSON-RPC 事件 |
| HTTP 401 / 403 / 503 | token 缺失 / 错误；策略拒绝；并发超限或未就绪 | `Authorization: Bearer <token>`（scheme 大小写不敏感），取 `server.bearerToken` 或显式配置；503 带 `max_concurrent_reached` 时调大 `maxConcurrent` 或等待在途工具完成 |
| 严格客户端 400 | 缺 `_meta` / `Mcp-Name` / `Mcp-Session-Id` 等头 | 按客户端要求补头，initialize 后带 `Mcp-Session-Id` |
| 注册报错 / 调用类型错 | 重名；`suspend`/`vararg`；形参类型不支持；类型不匹配 | 唯一工具名；改普通阻塞方法；用支持类型；看异常里的工具/参数/期望/实际类型 |
| release 混淆后工具回调失败 | R8 裁掉工具回调入口 | 保留 AAR 自带 `proguard.txt` 的 keep 规则，勿手动剔除 |
| 工具描述 / 新增工具没生效 | 无 `tools/list_changed` 推送 | 重启服务（stop/destroy → 重新 build/start） |
| `build()` 后改 Builder 字段再 `start()` 报 `EgmException` | `start()` 与 `build()` 同口径重校验（端口/path/网络/并发/超时） | 修正字段值后重新 `build()` 或直接 `start()`（合法值可正常启动） |
| `.bind_addresses(...).bind_addr(...)` 后绑定地址被改写 | 旧版 `bind_addr` 无条件重算网络 | 用 0.6.0（显式网络不被 `bind_addr` 覆盖）或调整调用顺序：先 `bind_addr` 再 `bind_addresses`/`network` |
| 慢工具执行期间并发仍超限 / `concurrentRequests` 不反映在途 | 0.5.1 许可在响应头返回即释放 | 用 0.6.0：许可随响应体/SSE 释放，覆盖工具真实执行期；超限返回 503 `max_concurrent_reached` |
| release 混淆后找不到 `EgmClientPrompt` | 0.5.1 及更早 `consumer-rules.pro` 未 keep 该公共类 | 用 0.6.0 SDK（AAR `proguard.txt` 已 keep `EgmClientPrompt` 公共 API） |

## 红线

- 端口档案 `P`（`~/.egm/mcp-ports.md`）是硬前置：**每次使用本 skill 第一步必须强制读取/校验/修正/更新 `P`，不得因之前查过或任务类型跳过**；档案缺失/过期/不一致必须当场修正并重新校验；端口校验通过且 `P` 已登记才能开始 MCP 接入；增量合并、不删其它项目记录；迁移旧档案保留内容、不删旧文件。
- 端口变化 / MCP 接入后必须同步 `P`（含实际监听地址）；交付必须报端口校验结果、是否改端口、`P` 更新与 MCP 接入验证结果。
- 只做 EGM 服务端 SDK 接入、MCP 接入与端口档案治理；不承诺限制清单之外的未实现能力，不编造未实测；未测标「待实测」。
- 纯 SDK、无任何 UI/Compose：不往 SDK 加页面/控件/示例工程；业务工具由宿主注册，不写进 SDK；不绑定部署场景，不内置进程判定 / 单例辅助类型。
- `start/stop/destroy` 禁止在 Android 主线程调用。
- 真机：未获用户同意不碰手机；禁止反复 `am start` 拉起 App、禁止 uiautomator 乱摸界面；ADB 只做必要动作（装包、端口转发、清理）；需点屏幕先告知步骤或让用户手动。
- 不写死机器路径 / token / 设备地址；版本与 API 事实以 `R` 源码和文档为准。
- 0.6.0 不声称已真机实测；测试只写运行 `verify.sh` 要求 FAIL=0，不写死用例数字 / 产物哈希。
- 测试本 skill 自身开子代理跑探测 / 试跑，只带结论回主上下文。