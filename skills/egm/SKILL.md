---
name: egm
description: "V3.0.0 · EGM：只对接 EGM 服务端 SDK（0.8.0，纯 IPv4、无 UI）——Gradle/AAR 集成、@EgmTool 业务工具、Rust EgmServerBuilder、bindAddresses 多选具体 IPv4 绑定（默认 127.0.0.1 仅初始值，0.6.0 已移除 All/0.0.0.0 模式）、validateBindAddresses 保存前校验、宿主接入契约（SDK 无 UI）、强制 Bearer、EgmClientPrompt、EgmStatus、工具契约、Host/Origin、verify 验收与 JNI 排障。触发词：EGM、Elegant Geek MCP Server SDK、egm-core、egm-jni、@EgmTool、@EgmToolParam、EgmServer、bindAddresses、EgmNetworks、EgmClientPrompt、EgmToken、EgmStatus、egmctl、Android 接入 EGM 服务端、EGM AAR 排障、EGM SDK、EGM 构建、EGM verify。仅当任务涉及对接/开发/构建/排查 EGM 服务端 SDK 时使用；不用于 MCP 接入/连接、MCP 客户端/探针配置、端口校验与端口档案（走 mcp-link skill）；不用于通用 MCP 协议/概念问答（查 MCP 规范文档）；不用于设备连通/ADB（走 eglink）。"
metadata:
  version: "3.0.0"
  category: "workflow"
  tags: "egm, sdk, android, rust, server"
  owner: "ElegantGeek"
---

# EGM — Elegant Geek MCP Server SDK v0.8.0（skill V3.0.0）

职责边界：**只对接 EGM 服务端 SDK**——纯通用 MCP Server SDK（tools/resources/resource templates/prompts/completions、Streamable HTTP + stdio、具体 IPv4 地址列表绑定、强制 Bearer、Host/Origin、4 MiB、并发闸口、状态查询、EgmClientPrompt）；**无任何 UI / Compose / 示例工程**；业务工具、业务封装、保活与界面由宿主实现。**MCP 接入/连接、客户端/探针、端口校验与端口档案 → `mcp-link` skill**；设备连通/ADB → `eglink`。

## 键

- `R` = EGM 仓库根；未指定先问，不猜。
- `A` = 目标宿主工程根；未给且只贴代码 → 占位 / 相对路径，落盘改文件先问。
- `V` = SDK 版本，基线 `0.8.0`；`R` 版本更高或事实冲突 → 查 `R` 源码/文档并先更新本 skill。
- `C` = `egmctl` CLI：PATH 中有 `egmctl` 直接用；否则 `python3 <本 skill 目录>/egmctl.py`。仓库命令加 `--repo R` 或先 `cd R`。

## 固定事实（0.8.0）

- **包/基线**：`com.elegantgeek.egm:egm:0.8.0`（`R/android/maven` 或 `libs/egm-0.8.0.aar`）；minSdk 24 / compileSdk 35 / JDK 17；ABI `arm64-v8a`；AAR 已合并 `INTERNET`；POM 依赖 `kotlin-stdlib`、`kotlin-reflect 2.4.20`（api）；混淆以 AAR `proguard.txt` 为准（保留 `EgmClientPrompt`）；发布集 `R/dist/` 五件（`EGM-0.8.0.aar` / `-maven.zip` / `-src.tar.gz` / `EGM-CHANGELOG-v0.8.0.md` / `EGM-SHA256SUMS-v0.8.0.txt`）；无安装包、示例或 UI。`C info --json` 可取当前版本/坐标/产物/文档。
- **传输/鉴权**：Streamable HTTP（默认 `/mcp`，`port=0` 系统分配并回读）+ stdio；强制 Bearer（禁止匿名）；token 留空自动生成 `egm_`+Base64Url(32B)，随机源失败 fail-closed；`EgmToken.generate()/mask()`；status/日志不回显 token；Bearer scheme 大小写不敏感。
- **网络唯一模型**：`EgmServer.Builder.bindAddresses: MutableList<String>` 多选具体 IPv4，默认 `["127.0.0.1"]`（仅初始/未配置默认，不是清空兜底）；`EgmServer.bindAddresses` 只读返回原始输入；`build()`/`start()`/序列化时去重保序；不自动叠加 `127.0.0.1`，未列出地址不开端口。
  - 校验仅接受具体 IPv4 字面量；拒绝 `0.0.0.0`、IPv6、方括号、主机名、非法 IPv4、链路本地 `169.254.0.0/16`、组播 `224.0.0.0/4`、广播 `255.255.255.255`。空列表抛 `EgmException`（`builder.bindAddresses 不能为空：至少需要一个具体 IPv4 地址，实际 [...]`）。
  - 0.6.0 已移除 `EgmNetworkMode`/`Selected`/`All`/`listen_all()`/`listen_selected()`/`RunningServer::mode()`；0.6.0 已移除 `0.0.0.0` 通配监听；0.7.0 已移除 `EgmNetworkAddress.isLoopback` 回环专用字段——`127.0.0.1` 只是可选项里的普通一项，无回环开关/专用 API。
  - JSON 唯一网络键 `network.addresses`（具体 IPv4 字符串数组，显式空数组/含 `0.0.0.0`/非法项报错；省略沿用默认）；旧 `network.mode`（已移除）、缺 `network` 时 `bind.address` 兼容推导（`""`/`127.0.0.1`/`localhost`→`["127.0.0.1"]`；`0.0.0.0` 报迁移错误）。Android `buildConfigJson` 用显式 `JSONArray` 写 `network.addresses`（Android `JSONObject.put(List)` 会变字符串；宿主自拼 JSON 也要用 `JSONArray`）。
- **`EgmNetworks`**：`list(): List<EgmNetworkInterface>` 枚举 up 接口的具体 IPv4（接口 + `EgmNetworkAddress(address, interfaceName, displayName)`，含 `lo` 的 `127.0.0.1`，按地址去重；过滤未指定/链路本地/组播/广播；异常回退含 `127.0.0.1`）；`validateIpLiteral(raw): String`；**`validateBindAddresses(raw: List<String>): List<String>`（0.8.0，公共保存前校验）**逐项校验、去重保序、空列表抛 `EgmException`（Builder 同文案）；`Builder.validate()` / `buildConfigJson()` 统一复用。
- **宿主接入契约（SDK 不提供 UI）**：地址选择必须是单一多选 IPv4 列表（把 `EgmNetworks.list()` 展平；`127.0.0.1` 普通一项）；全选/清空操作同一列表；**清空=0 项，不得伪清空/不得自动回填 `127.0.0.1`**；默认值仅初始配置；必须有保存按钮，点击保存才写入 `bindAddresses`/应用并按需重启，未保存不生效；清空后点保存必须先调 `validateBindAddresses`，捕获 `EgmException` 弹窗报错并阻止保存/重启；SDK 只提供 `list()` + 校验 API，不加 UI/开关/弹窗。
- **`EgmClientPrompt`**：固定四段「头 + 端点 + 单独一行 `端口：<port>` + Authorization」，全局只有一行端口；`HEADER`=`请帮我配置这个 MCP 服务（Streamable HTTP）：`；`build(server)` 用 `status().addrs`（空则 `addr/port` 兜底；未启动抛 `EgmException`），`build(addrs, port, path, token)` 纯函数；单端点 `端点：http://<addr>:<port><path>`，多端点先 `端点：` 再逐行；只输出具体 IP，防御性过滤 `0.0.0.0`，无其它说明/模板。
- **状态/并发/安全**：`EgmStatus(addr, port, addrs, path, running, tools, raw)`（无 `mode`；`addrs` 为实际绑定具体 IPv4 `ip:port`，不含 `0.0.0.0`）；Rust `status_json()` 字段契约含 `status/running/name/version/transport/addr/port/addrs/path/tools/toolCount/concurrentRequests/maxConcurrent/uptimeMs/capabilities`，不含 `endpoint`/`mode`/token。`maxConcurrent` 许可随响应体/SSE 生命周期释放，真实在途计数，超限 503 `max_concurrent_reached`。Host/Origin 白名单先于鉴权；Host 仅由实际绑定具体 IP 推导（仅含 `127.0.0.1` 才允许 `localhost`）；Origin 逻辑保留；4 MiB 超限 413；绑定失败整组回滚；`tokenTtlMs` 未生效。
- **工具契约**：Kotlin `@EgmTool(name,title,description,readOnly,destructive,idempotent,openWorld)` + `@EgmToolParam(description,required)`；禁 `suspend`/`vararg`；回调工作线程且线程安全；Map→structuredContent+JSON text，String/标量/列表→text，Unit/null→空 content，异常→`isError=true`，未知工具→`tool_not_found: <name>`；入参 Schema 由 String/Int/Long/Double/Float/Number/Boolean/List/Map 推导，非空无默认必填。Rust `ToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>`；`Ok` 原样返回、`Err` 自动 `isError=true`。
- **Kotlin 门面**：`EgmServer` 只读 `isRunning/bearerToken/port/addr/addrs/path/bindAddresses`；`start()/stop()/status()/destroy()` + `AutoCloseable.close()`（等价 stop）；`start()` 重校验同 `build()`，重复启动安全，失败立即 destroy 并清空运行态。`Builder`：`name=egm-android`、`version=0.8.0`、`instructions`、`token`、`bindAddresses`、`port=0`、`path=/mcp`、`taskEnabled=false`、`maxConcurrent=16`、`shutdownTimeoutMs=10000`、`addTool(vararg)`、`addTools(List)`、`build()`。
- **Rust 门面**：`EgmServerBuilder::new(name,version,instructions)`、`.bind_addr(addr)`（仅未显式设网络时兼容推导；`0.0.0.0` 在 `start_http` 报错；已设网络只更新端口）、`.bearer_token`、`.instructions`、`.network(NetworkConfig{addresses})`、`.bind_addresses(ips)`、`.from_config_json(json)`、`.register_tool/resource/template/prompt/completion(...)`、`.build() -> EgmServer`；`EgmServer::{handler,registry,status_json,token,from_config,from_config_json,serve_stdio,serve_http,start_http}`；`RunningServer::{addr,addrs,port,token,status_json,shutdown,wait}`；`NetworkConfig{addresses}` 默认 `["127.0.0.1"]`；`EgmConfig::from_json_str` 只认 `network.addresses`。
- **限制（不得承诺）**：Tasks 默认关、无 `tasks/list`、存进程内存；`logging/setLevel` 不产生客户端日志输出；HTTP 批量 JSON-RPC 数组 400；Origin 默认不校验；`suspend`/`vararg` 不支持；数据类/自定义对象无结构化 Schema；无 `tools/list_changed` 推送；无 UI/前台服务/保活；其余以源码为准。

## CLI（`C`）

| 命令 | 作用 | 退出码 |
| --- | --- | --- |
| `C info [--json]` | 输出当前 SDK/skill 版本、AAR 坐标、dist 产物、文档路径 | 0 成功 · 2 找不到仓库 |
| `C preflight [--json]` | 检查仓库文件、Cargo/Kotlin/Gradle/skill/README/CHANGELOG 版本一致、dist 摘要、JDK/Android 环境提示 | 0 通过 · 1 失败 · 2 仓库错误 |
| `C verify [--skip-android]` | 转调 `R/scripts/verify.sh`（全量验收） | 脚本退出码（FAIL=0 为通过） |
| `C build-rust [--abi ABIs]` | 转调 `R/android/build-rust.sh`（可设 ABIS） | 脚本退出码 |
| `C build-android` | 转调 `R/android/gradlew` 的 JVM 测试/AAR/maven 发布任务（offline） | 脚本退出码 |
| `C package` | 转调 `R/scripts/package-release.sh` 生成 dist 五件 | 脚本退出码 |
| `C validate-addresses A... [--json]` | 校验并规范化 bindAddresses 列表（空列表/0.0.0.0/IPv6/主机名/特殊地址报错） | 0 通过 · 1 校验失败 |
| `C validate-config FILE\|- [--json]` | 校验 EGM 配置 JSON 的 `network.addresses` / `bind.address` 迁移规则 | 0 通过 · 1 校验失败 |

## 流程

1. **准入与定场景**：`C info --repo R --json` 取得当前版本/坐标；按需读 `R/README.md`、`docs/SPEC.md`、`docs/ANDROID.md`、`docs/CORE-API.md`、`docs/NETWORK-ACCESS.md`；MCP 接入/端口治理 → 转 `mcp-link`；设备未通 → `eglink`。出口：`R`、`A`、`V` 与范围明确。
2. **Android 接入**：`A` 仓库源加 `maven { url = uri("<R>/android/maven") }`，依赖 `com.elegantgeek.egm:egm:$V`（或 `files("libs/egm-0.8.0.aar")`）；`R/android/maven` 为空先用 `C build-rust`、`C build-android` 构建；本地 AAR 时显式加 `kotlin-stdlib` 与 `kotlin-reflect:2.4.20`；核对 minSdk≥24、compileSdk 35、JDK 17、`abiFilters += "arm64-v8a"`、merged manifest 含 `INTERNET`。出口：工程可编译。
3. **宿主装配与地址契约**：在宿主自身进程装配并启动（多进程只在目标进程一次；生命周期/单例/保活/UI 均由宿主实现）；`Builder` 设 `name/version/instructions/token/bindAddresses/port/path/taskEnabled/maxConcurrent/shutdownTimeoutMs/addTool(...)`；`bindAddresses` 按宿主契约做单一多选列表（清空全清、保存按钮才生效、空选保存用 `validateBindAddresses` 校验并弹窗报错、不自动回填）；`start()/stop()/destroy()` 阻塞，禁主线程；退出 `destroy()/close()`；一键接入文本用 `EgmClientPrompt.build(server)`；token 不写死/不写日志。出口：服务可起停、配置按保存生效、可拿到状态与提示词。
4. **写业务工具**：写 `@EgmTool`/`@EgmToolParam`，按工具契约处理返回值与入参类型；禁 `suspend`/`vararg`；工具名唯一；回调线程安全；改工具/描述须重启生效。出口：`tools/list` 可见且可调用。
5. **Rust 侧**：按 Rust 门面装配（默认绑定 `["127.0.0.1"]`）；用 `bind_addresses`/`network`/`from_config_json`/`bind_addr`（兼容规则）；注册工具/资源/模板/提示/补全；`build()` → `serve_stdio`/`serve_http`/`start_http` → `RunningServer`；CLI/启动入口由宿主实现。出口：编译并跑通。
6. **配置与安全**：token 只从运行配置/`server.bearerToken` 取，不写死/不写日志，UI 只展示 `EgmToken.mask(...)`（UI 宿主实现）；多选具体 IPv4（跨设备勾具体局域网/VPN IP，`0.0.0.0` 已拒绝）；配置 path/Origin 白名单、并发上限；JSON 只写 `network.addresses`（旧键报迁移错误）；Host 403 时核对 Host 与绑定 IP（`localhost` 仅绑 `127.0.0.1` 时允许）。出口：配置项逐项确认。
7. **构建与验收（改 EGM 仓库/出 SDK 产物时）**：`C build-rust` → `C build-android` → `C package` → `C verify`；或直接 `C verify --skip-android`；验收要求 FAIL=0（`verify.sh` 自带版本/文档/AAR/字节码/摘要检查）；`C preflight --json` 用于快速查版本口径与环境。出口：产物落盘且校验通过。
8. **排障**：按下方坑表；未命中查 `R/docs/` 与源码；结论区分已确认/推测/未查完。出口：根因 + 修法 + 复验。
9. **交付**：报改动文件、使用的 `V`、产物、已跑 `C` 命令与结果、未实测项；改过本 skill 一并说明。出口：用户可照单复现。

## 坑（现象 → 根因 → 修法）

| 现象 | 根因 | 修法 |
| --- | --- | --- |
| 编译/运行找不到 `EgmNetworkAddress.isLoopback` 或 4 参构造 | 0.7.0 已删除回环专用展示标记 | 用 3 参 `EgmNetworkAddress(address, interfaceName, displayName)`；需要区分就按 `address` 判断 |
| 找不到 `EgmNetworkMode` / `.Selected` / `.All` / `.listen_selected()` / `.listen_all()` | 0.6.0 已移除模式概念 | Kotlin 用 `Builder.bindAddresses = mutableListOf("127.0.0.1", …)`；Rust 用 `bind_addresses([...])` 或 `network(NetworkConfig{addresses})` |
| 报 `network.mode ... removed` / `selectedIps ...` | 旧网络键已移除（0.6.0 迁移） | 改 `network.addresses:["127.0.0.1","192.168.1.5"]`；`C validate-config <file>` 可先校验 |
| 报 `bindAddresses` 空 / 保存后未生效 | 空列表非法；宿主未按保存按钮提交 | 保存前调 `EgmNetworks.validateBindAddresses(list)`，空列表弹窗报错并阻止保存/重启；未点保存不写配置 |
| 清空后又出现 `127.0.0.1` / 伪清空 | 宿主清空时回填默认值；SDK 从不回填 | 清空=0 项（`mutableListOf()`）；默认仅初始配置；保存前校验空列表并弹窗 |
| `0.0.0.0` / 非 IPv4 / 链路本地等被拒 | 校验只接受具体 IPv4 字面量 | 用具体 IPv4；`C validate-addresses ...` 预检；`0.0.0.0`/IPv6/方括号/主机名/169.254/组播/广播均拒绝 |
| 只列 `192.168.1.5` 但 `127.0.0.1` 连不上 | 只绑列出的地址，不自动叠加回环 | 需要本机也访问就同时列 `127.0.0.1` |
| Host 403（IP/localhost 被拒） | Host 白名单只由实际绑定 IP 推导；仅绑定含 `127.0.0.1` 才允许 `localhost` | 客户端 Host 用绑定 IP；本机要 `localhost` 就同时绑 `127.0.0.1` |
| Android 真机报 `network.addresses must be an array of IP strings` | Android `org.json` 把 List 当 `toString()` 字符串（JVM 不暴露） | 用 0.8.0 SDK（显式 `JSONArray`）；宿主自拼 JSON 也构造 `JSONArray` |
| 绑定失败/端口占用报错带 `ip:port` | 任一地址失败即整组回滚 | 换端口或释放占用后重启 |
| 枚举不到网卡/地址重复 | 环境差异 | `EgmNetworks.list()` 已含 `127.0.0.1` 且去重；异常也回退含 `127.0.0.1` |
| `EgmClientPrompt.build(server)` 报未启动/提示词异常 | 服务器未运行/状态空/自行拼模板 | 在 `start()` 后调用；固定四段：头+端点+唯一 `端口：<port>`+Authorization；只输出具体 IP、过滤 `0.0.0.0`，不加其它说明 |
| 点 Start/Stop 卡死或 ANR | 主线程调阻塞 API | 后台线程/IO 协程调用，结果回主线程刷 UI |
| `start failed: … Operation not permitted` | 缺 `INTERNET` 权限 | 核对 merged manifest（AAR 已合并） |
| 其他机型 `UnsatisfiedLinkError` | 仅内置 `arm64-v8a` | `C build-rust --abi "arm64-v8a x86_64"` 交叉编译并同步宿主 `abiFilters` |
| 注册报错/调用类型错 | 重名；`suspend`/`vararg`；类型不支持/不匹配 | 唯一工具名；普通阻塞方法；用支持类型；查异常中的工具/参数/期望/实际类型 |
| 混淆后工具回调失败/找不到 `EgmClientPrompt` | R8 裁掉入口/公共 API | 保留 AAR `proguard.txt` keep 规则，升级 0.8.0 |
| 工具/描述改动不生效 | 无 `tools/list_changed` 推送 | 重启服务（stop/destroy → 重新 build/start） |
| `build()` 后改字段再 `start()` 抛 `EgmException` | `start()` 与 `build()` 同口径重校验 | 修正字段后重新 `build()` 或直接 `start()` |
| 慢工具期间并发不生效/`concurrentRequests` 不准 | 旧版许可提前释放 | 用 0.8.0：许可随响应体/SSE 释放，超限 503 `max_concurrent_reached` |

## 红线

- 只做 EGM 服务端 SDK 对接/开发/构建/验收；MCP 接入/连接、客户端/探针、端口校验与端口档案交 `mcp-link` skill；设备连通交 `eglink`；不承诺限制清单外能力，不编造未实测；未测标「待实测」。
- 纯 SDK、无任何 UI/Compose：不往 SDK 加页面/控件/示例工程；业务工具由宿主注册，不写进 SDK；不绑定部署场景，不内置进程判定/单例辅助类型。
- 宿主接入契约必须遵守：单一多选 IPv4 列表、`127.0.0.1` 普通项、默认仅初始配置、清空全清不自动回填、保存按钮才生效、空选保存用 `validateBindAddresses` 弹窗报错并阻止保存/重启。
- `start/stop/destroy` 禁止在 Android 主线程调用。
- 真机：未获用户同意不碰手机；禁止反复 `am start` 拉起 App、禁止 uiautomator 乱摸界面；ADB 只做必要动作（装包、端口转发、清理）。
- 不写死机器路径/token/设备地址；版本与 API 事实以 `R` 源码和文档为准；固定事实优先用 `C info/preflight` 取，不凭记忆。
- 0.8.0 不声称已真机实测；测试只写 `C verify` 要求 FAIL=0，不写死用例数字/产物哈希。
- 测试本 skill 自身开子代理跑探测/试跑，只带结论回主上下文。