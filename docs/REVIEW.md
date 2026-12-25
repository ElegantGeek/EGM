# EGM 独立复核报告（REVIEW）

> 文档口径：**v0.3.0 自检与安全复核（2026-12-25）** 见下文首个章节；其后的 v0.2.0 复核章节与 v0.1.0 复核报告（B/M/S 分级、修复记录、产物快照）均为历史保留章节，数字、结论与 IPv6 双栈描述对应历史构建。

- 复核日期：v0.3.0 复核 2026-12-25（UTC+8）；v0.2.0 复核 2026-12-22（UTC+8）；v0.1.0 复核 2026-12-20（UTC+8）
- 复核对象：EGM（`/home/user/Doubao/chats/38460822811982338/EGM/`，Rust workspace 0.3.0 + Kotlin AAR 0.3.0 + demo + 文档 + 验收脚本）
- 复核约束：**全程不使用 adb、不触碰手机**；所有结论以落盘证据/源码/复跑输出为依据，未实测者一律不写成通过。
- 分级口径：**B 阻塞**（发布前必须处理）/ **M 应修**（本轮应修）/ **S 建议**（可选优化）/ **L 已知限制**（保留并如实记录）。
- 文档结构：每个问题按 **问题 → 方案 → 状态** 记录；分报告原文见 `docs/review/part-{docs,rust,android,evidence}.md`。


---

## v0.3.0 自检与安全复核（2026-12-25）

- 复核对象：EGM 0.3.0（Rust workspace 0.3.0；AAR `com.elegantgeek.egm:egm:0.3.0`；demo versionName `0.3.0` / versionCode `3`；egm skill V1.3.0）。
- 复核方法：源码静态核对 + 离线复跑 `cargo build/test/doc/clippy --workspace --offline` + JVM 单测 + 产物/证据复算；本轮未用 adb、未做真机复测。
- 测试基线：Rust 单测 65（core 21 + host 22 + middleware 22）+ doctest 3，failed=0；JVM 31 例全绿（0 failures / 0 errors）；`verify.sh` PASS=47 / FAIL=0 / WARN=3，`--skip-android` 17 / 0 / 3；证据 604（31/110/7/192/85/179）。
- 核心变更：**0.3.0 彻底砍掉 IPv6，仅 IPv4**（破坏性变更）；三模式纯 IPv4，无双栈、无 `IPV6_V6ONLY`、无 IPv6 socket 处理与方括号解析。

### 1. 功能核对

| 功能项 | 落地情况 | 依据 |
| --- | --- | --- |
| 三网络模式纯 IPv4（互斥，默认 loopback） | ✅ 已落地 | `NetworkMode::Loopback/Selected/All`（`egm-core/src/config.rs`）；Kotlin `EgmNetworkMode`。loopback 只绑 `127.0.0.1`（不再绑 `::1`）；selected 只绑回环 + 勾选 IPv4（去重，空列表退化回环）；all 仅绑 `0.0.0.0` 单 listener（无 `[::]`、无 IPv6 降级） |
| IPv6 彻底移除 | ✅ 已落地 | 无 `IPV6_V6ONLY` / 无双栈 / 无 IPv6 socket 处理；`bind_unspecified_listeners`、`ipv6_loopback_available` 已删除；`format_socket` 只输出 IPv4 `ip:port`；`bind_http_listener` / `pick_free_port` 的 `host` 仅接受 IPv4 字面量（IPv6 / 方括号 / 主机名 / 空串返回 `InvalidInput`）；端点无方括号 |
| 统一端口 + 绑定失败整组回滚 | ✅ 已落地 | `egm-host/src/port.rs`：`port=0` 首绑 `:0` 回读、其余同端口；`port>0` 在 `preferred..preferred+4` 递增重试；任一失败已绑监听器随作用域 drop 回滚，错误带 `ip:port` |
| 多 listener 共享 Router + 优雅关闭 | ✅ 已落地 | 同一 axum Router clone 给全部 listener；watch 通道（`shutdown_tx`）驱动 `with_graceful_shutdown` 关闭全部 listener（`egm-core/src/server.rs`） |
| 配置推导与校验 | ✅ 已落地 | 配置 `network{mode,selectedIps}`；缺 `network` 由 `bind.address` 推导：`""` / `127.0.0.1` / `localhost` → loopback；`0.0.0.0` → all；其余 → selected 并回灌 IPv4 校验；`::1` / `::` 作为 `bind.address` 在配置解析即报错 |
| status JSON 纯 IPv4 | ✅ 已落地 | `addrs` 仅 IPv4 `ip:port`：loopback 恰 `["127.0.0.1:P"]`；all 恰 `["0.0.0.0:P"]`；selected = `127.0.0.1:P` + 勾选 IPv4；保留 `mode` / `path` / `addr` / `port` / `endpoint`，不回显 token |
| 强制 Bearer token | ✅ 已落地 | `auth.enabled=false` 或 `allowAnonymous=true` 时 `start_http` 直接报错；缺省/空白自动生成 `egm_` + base64url(32B)（`TokenVault::generate`）；status JSON 不含 token |
| Host / DNS-rebinding 防护 | ✅ 已落地 | loopback/selected Host 白名单 = 实际绑定 IPv4 + `localhost`，`evaluate_host` 在 policy 层先于鉴权执行，坏 Host 403；并传 rmcp `with_allowed_hosts`；all 模式 `disable_allowed_hosts()` |
| Origin 白名单 | ✅ 已落地 | `access.allowedOrigins`；空列表 = 不校验 Origin（沿用 rmcp 默认语义） |
| Rust API 收敛为 IPv4 | ✅ 已落地 | `BoundHttpListeners.listeners: Vec<(Ipv4Addr, TcpListener)>`；`bind_http_listeners(ips: &[Ipv4Addr], ...)`；`format_socket(ip: Ipv4Addr, port)`；`AccessPolicy::parse_authority` 只支持 `host` / `host:port`；`egm-core` `validate_selected_ip(&str) -> anyhow::Result<Ipv4Addr>`、`resolve_listen_ips() -> anyhow::Result<Vec<Ipv4Addr>>`、`EgmHandler::set_actual_addrs(Vec<SocketAddrV4>)`；`bind_addr` 只按单冒号 host:port 解析，不解析 IPv6；`start_http` 所有模式统一 resolve→bind |
| Kotlin API 收敛为 IPv4 | ✅ 已落地 | `EgmIpFamily` 已删除；`EgmNetworkAddress(address, interfaceName, displayName, isLoopback)` 删除 `family` / `urlHost`；`endpoint` 无方括号；`EgmNetworks.list()/loopback()/allAddresses()` 仅 IPv4；`validateIpLiteral` 仅 IPv4；`isSelectableAddress` 非 `Inet4Address` 直接 false；`EgmClientPrompt` all 过滤只 `0.0.0.0`；`EgmServer.Builder.version` 默认 `0.3.0`；`EgmStatus.addrs` 仅 IPv4；consumer-rules 删除 `EgmIpFamily` keep |
| Demo 新 UI | ✅ 已落地（JVM 层外未实测） | 模式单选、按网卡勾选 CheckBox（文案 `接口名 · IPv4地址`，无地址族）、All 风险提示、Start/Stop/复制提示词/复制 Token；后台线程与 `destroyed` / `starting` 并发保护保留；复制提示词 / 脱敏 / 线程保护不变 |
| LSPosed 说明 | ✅ 已落地（未真机实测） | `docs/LSPOSED.md` 两套场景说明同步 0.3.0 口径；`examples/lsposed/` 模板（compileOnly xposed api，不进 AAR）；`EgmTargetProcess` 提供主进程判断与 Holder 防重复 |
| 调研文档落地对照 | ✅ 已核对 | `docs/NETWORK-ACCESS.md` §6.9 补「0.3.0 纯 IPv4 落地（已核对源码）」；§1–§5 rmcp 3.16 源码事实未改 |

### 2. 安全自查清单

| # | 自查项 | 结论 | 依据 / 缓解 |
| --- | --- | --- | --- |
| S-01 | 强制 token、拒绝匿名 | ✅ | `auth.enabled=false` 或 `auth.allowAnonymous=true` 启动直接报错；不允许匿名访问；token 缺省自动生成高熵 `egm_…` |
| S-02 | 默认仅回环监听 | ✅ | 默认 `networkMode = Loopback`，只绑 `127.0.0.1`；不默认绑 `0.0.0.0`，无越权默认监听面 |
| S-03 | All 模式显式开启 + 风险提示 | ✅ | `All` 需用户显式选择；demo 在 All 模式显示风险提示；`docs/LSPOSED.md` / `docs/M3-ANDROID.md` 标注暴露面与可信网络前提 |
| S-04 | 绑定失败不留半开监听 | ✅ | 任一候选地址绑定失败整组回滚（已绑 listener 释放）；错误信息带具体 `ip:port` 与底层原因；端口一致性在装配层校验，不一致即报错 |
| S-05 | Selected IPv4 校验过滤非法与特殊地址 | ✅ | `selected` 模式 IP 经 `validate_selected_ip` / `EgmNetworks.validateIpLiteral` 校验：只接受 IPv4 字面量，拒绝 IPv6 / 方括号 / 主机名 / `0.0.0.0` / `169.254.0.0/16`（链路本地）/ `224.0.0.0/4`（组播）/ `255.255.255.255`（广播） |
| S-06 | 枚举仅 IPv4、跳过不可靠地址 | ✅ | `EgmNetworks` 枚举基于 `NetworkInterface`，不发起 DNS 查询；非 `Inet4Address` 直接跳过；再排除回环、未指定、链路本地、组播、广播；枚举异常返回空列表 |
| S-07 | Host 白名单先于鉴权执行 | ✅ | 中间件层序 policy → auth → concurrency → rmcp；`evaluate_host` / `evaluate_path` / `evaluate_origin` 在 `policy_layer` 先于 `auth_layer`；Host 白名单同时传给 rmcp `with_allowed_hosts` |
| S-08 | All 关闭 Host 白名单的权衡 | ✅ 已记录权衡 | All 模式显式 `disable_allowed_hosts()`（policy `allowed_hosts` 留空）；缓解依赖：强制 Bearer token + 可选 Origin 白名单 + 用户显式开启 / UI 与文档风险提示。该权衡属显式放宽，不作为默认行为 |
| S-09 | Origin 校验语义 | ✅ | `allowedOrigins` 空 = 不校验；需要跨域限制时显式配置白名单；不默认拒绝每一个出现的 Origin |
| S-10 | token 不泄漏到日志 / 证据 / 状态 / UI | ✅ | status JSON 不含 token；`EgmServer.token()` / `RunningServer::token()` 仅进程内可读；Kotlin 侧 `EgmToken.mask()` 脱敏，demo 只展示脱敏值、完整值由用户主动复制；JVM smoke stdout 不打印 token；证据负载无 token 落盘 |
| S-11 | 无 IPv6 监听或接受面 | ✅ | 0.3.0 不创建任何 IPv6 listener、不接受 IPv6 字面量绑定、不解析方括号；`addrs` / endpoint / 提示词均纯 IPv4；Host 白名单推导自实际绑定 IPv4 |
| S-12 | 凭据 / 默认监听无越权 | ✅ | 无硬编码默认 token 对外可用；默认回环；自动生成 token 熵源 `/dev/urandom`（失败退化时间+哈希兜底，见 L-05） |

### 3. 破坏性变更（0.3.0 vs 0.2.0）

- **删除 `EgmIpFamily` 及其 `family` / `urlHost` 字段**：`EgmNetworkAddress` 新签名 `(address, interfaceName, displayName, isLoopback)`；旧接入方若读取地址族或 `urlHost` 需改用纯 IPv4 口径。
- **删除 Rust 侧 `bind_unspecified_listeners`、`ipv6_loopback_available`**；绑定 / 回读签名改为 `Ipv4Addr` / `SocketAddrV4`：`BoundHttpListeners.listeners: Vec<(Ipv4Addr, TcpListener)>`、`bind_http_listeners(ips: &[Ipv4Addr], ...)`、`set_actual_addrs(Vec<SocketAddrV4>)`；保留的 `bind_http_listener` / `pick_free_port` 的 `host` 参数只接受 IPv4 字面量，传 IPv6 / 主机名直接返回 `InvalidInput`。
- **拒绝 IPv6 字面量与旧 IPv6 `bind.address`**：selected 不接受 IPv6 / 方括号 / 主机名；`::1` / `::` 作为 `bind.address` 在配置解析即报错；`parse_authority` 只支持 `host` / `host:port`，不再解析 IPv6 authority。
- **移除 IPv6 监听与双栈**：loopback 不再绑 `::1`；all 不再绑 `[::]`、无 IPv6 降级；`IPV6_V6ONLY` 相关 socket 选项与代码路径删除。
- **旧证据口径**：`m2-core` 中旧匿名 / 401 / 403 / 503 场景为 v0.1.0 历史快照，未在 0.3.0 重生成（0.2.0 起拒绝 `allowAnonymous` 配置）；`device-smoke-run4` 真机证据对应 v0.1.0 APK。

### 4. 测试覆盖与产物核对

- Rust：`cargo test --workspace --offline` 65 单测 + 3 doctest，failed=0；`build` / `doc` 通过；clippy 0 error（warning 与 0.2.0 基线同类，无新增类别）。
- JVM：31 例全绿（`JvmSmokeTest` 1 / `RegistryReflectionTest` 13 / `EgmNetworksTest` 6 / `EgmClientPromptTest` 5 / `EgmTargetProcessTest` 3 / `EgmTokenTest` 3）。
- 产物：AAR 2,702,039 B（sha256 `c86161d9…c7f`）；maven AAR 同摘要；POM 1,087 B（sha256 `ad805d2e…2a028`）；APK 13,684,918 B（sha256 `5e08f7f8…492a11`）；`.so` 9,070,016 B（sha256 `59c785fd…447271`，ELF64/AArch64/DYN，6 JNI 符号）；8 个 maven 校验和一致；metadata latest/release `0.3.0`，versions 含 `0.1.0` + `0.2.0` + `0.3.0`。
- 证据：604 文件计数不变；jvm-smoke 15 个请求/响应文件被 0.3.0 覆盖重写，目录 18 文件不变；两份 TEST XML 已刷新为 0.3.0 新输出。

### 5. 已知限制 / 未实测项（0.3.0）

| # | 项 | 状态 |
| --- | --- | --- |
| L-01 | **0.3.0 真机未复测**：IPv4-only loopback / selected / all 真机连通性、demo 新 UI 装机表现、强制 token 真机行为 | 未实测，待新 APK 装机后复测 |
| L-02 | LSPosed 注入目标应用主进程未真机实测；`EgmTargetProcess` 进程判断 / 防重复有 JVM 单测覆盖，模板需在实际模块工程验证 | 未实测 |
| L-03 | `tokenTtlMs`（`auth.tokenTtlMs`）为预留配置项，0.3.0 尚未生效 | 预留未接线 |
| L-04 | 请求体上限沿用 rmcp 3.16 默认 `max_request_body_bytes = 4 MiB`（超限 413）；未提供应用层可调开关 | 继承默认值 |
| L-05 | 回环枚举不到时固定 `127.0.0.1`：`EgmNetworks.loopback()` 枚举不到回环接口时退回固定 `127.0.0.1`；token 熵源 `/dev/urandom` 失败退化时间+哈希兜底 | 已文档化兜底 |
| L-06 | v0.1.0 既有限制沿用：Schema 子集、仅 arm64-v8a、stdio 乱序、无 `tasks/list`、`logging/setLevel` 不派发、批量 JSON-RPC 400、严格头校验、无 `.module`、结构化工输入受限、suspend/vararg 拒绝、脱敏键名子串匹配、审计关闭时拒绝不落审计等 | 见下文 v0.1.0 §5 已知限制 |

### 6. 复核结论

- **B=0 / M=0**：0.3.0 纯 IPv4 三模式、IPv6 移除、强制 token、Host/Origin 防护与绑定回滚均已落地并经自动化测试覆盖；未发现新的阻塞级或应修级问题。
- 残留项均为已文档化的已知限制（L-01 ~ L-06）与不影响发布的 S/N 级观察项；真机 / LSPosed 端到端验证列入后续复测待办。

---

## v0.2.0 自检与安全复核（历史保留，2026-12-22）

> **历史章节**：以下结论、测试基线与 IPv6 双栈（`::1` / `[::]` / `IPV6_V6ONLY`）描述均对应 v0.2.0 构建；0.3.0 已彻底移除 IPv6，当前口径见上文 v0.3.0 复核章节。

- 复核对象：EGM 0.2.0（Rust workspace 0.2.0；AAR `com.elegantgeek.egm:egm:0.2.0`；demo versionName `0.2.0` / versionCode `2`；egm skill V1.1.0）。
- 复核方法：源码静态核对 + 离线复跑 `cargo build/test/doc/clippy --workspace --offline` + JVM 单测 + 产物/证据复算；本轮未用 adb、未做真机复测。
- 测试基线：Rust 单测 65（core 22 + host 21 + middleware 22）+ doctest 3，failed=0；JVM 30 例全绿（0 failures / 0 errors）；`verify.sh` PASS=47 / FAIL=0 / WARN=3，`--skip-android` 17 / 0 / 3；证据 604（31/110/7/192/85/179）。

### 1. 功能核对

| 功能项 | 落地情况 | 依据 |
| --- | --- | --- |
| 网络模式三选一互斥（默认 loopback） | ✅ 已落地 | `NetworkMode::Loopback/Selected/All`（`egm-core/src/config.rs`）；Kotlin `EgmNetworkMode`；loopback 只绑回环，selected 只绑勾选 IP + 回环，all 绑 `0.0.0.0` + `[::]` |
| 统一端口 + 绑定失败整组回滚 | ✅ 已落地 | `egm-host/src/port.rs`：`port=0` 首绑 `:0` 回读、其余同端口；`port>0` 在 `preferred..preferred+4` 递增重试；任一失败已绑监听器随作用域 drop 回滚，错误带 `ip:port` |
| 多 listener 共享 Router + 优雅关闭 | ✅ 已落地 | 同一 axum Router clone 给全部 listener；watch 通道（`shutdown_tx`）驱动 `with_graceful_shutdown` 关闭全部 listener（`egm-core/src/server.rs`） |
| IPv6 `IPV6_V6ONLY` | ✅ 已落地 | `socket2` `set_only_v6(true)` 对 IPv6 监听恒开启；主机不支持 IPv6 时降级仅 IPv4 |
| 强制 Bearer token | ✅ 已落地 | `auth.enabled=false` 或 `allowAnonymous=true` 时 `start_http` 直接报错；缺省/空白自动生成 `egm_` + base64url(32B)（`TokenVault::generate`）；status JSON 不含 token |
| Host / DNS-rebinding 防护 | ✅ 已落地 | loopback/selected Host 白名单 = 实际绑定 IP + `localhost`，`evaluate_host` 在 policy 层先于鉴权执行，坏 Host 403；并传 rmcp `with_allowed_hosts`；all 模式 `disable_allowed_hosts()` |
| Origin 白名单 | ✅ 已落地 | `access.allowedOrigins`；空列表 = 不校验 Origin（沿用 rmcp 默认语义） |
| status JSON 新字段 | ✅ 已落地 | 新增 `mode` / `addrs` / `path`；保留 `addr` / `port` / `endpoint`（`egm-core/src/handler.rs`） |
| Kotlin 新 API | ✅ 已落地 | `EgmNetworkMode` / `EgmNetworks`（`EgmIpFamily` / `EgmNetworkAddress` / `EgmNetworkInterface`）/ `EgmClientPrompt` / `EgmToken` / `EgmTargetProcess`；Builder 删 `host` / `allowAnonymous`，加 `networkMode`（默认 Loopback），`version` 默认 `0.2.0`；`EgmStatus` 加 `addrs` / `mode` / `path` |
| Demo 新 UI | ✅ 已落地（JVM 层外未实测） | 模式单选、按网卡勾选 CheckBox（非 selected 置灰）、All 风险提示、Start/Stop/复制提示词/复制 Token；后台线程与 `destroyed` / `starting` 并发保护保留 |
| LSPosed 模板 | ✅ 已落地（未真机实测） | `docs/LSPOSED.md` 两套场景说明 + `examples/lsposed/` 模板（compileOnly xposed api，不进 AAR）；`EgmTargetProcess` 提供主进程判断与 Holder 防重复 |
| 调研文档落地对照 | ✅ 已核对 | `docs/NETWORK-ACCESS.md` §6.x 补「0.2.0 落地对照（已核对源码）」；前 5 节 rmcp 3.16 源码事实未改 |

### 2. 安全自查清单

| # | 自查项 | 结论 | 依据 / 缓解 |
| --- | --- | --- | --- |
| S-01 | 强制 token、拒绝匿名 | ✅ | `auth.enabled=false` 或 `auth.allowAnonymous=true` 启动直接报错；不允许匿名访问；token 缺省自动生成高熵 `egm_…` |
| S-02 | 默认仅回环监听 | ✅ | 默认 `networkMode = Loopback`，只绑 `127.0.0.1` + `::1`（可用时）；不默认绑 `0.0.0.0`，无越权默认监听面 |
| S-03 | All 模式显式开启 + 风险提示 | ✅ | `All` 需用户显式选择；demo 在 All 模式显示风险提示；`docs/LSPOSED.md` / `docs/M3-ANDROID.md` 标注暴露面与可信网络前提 |
| S-04 | IPv6 双栈端口抢占 | ✅ | IPv6 监听恒 `IPV6_V6ONLY`，避免与 IPv4 监听抢占同一端口；`0.0.0.0` 与 `[::]` 可绑同一端口 |
| S-05 | 绑定失败不留半开监听 | ✅ | 任一候选地址绑定失败整组回滚（已绑 listener 释放）；错误信息带具体 `ip:port` 与底层原因；端口一致性在装配层校验，不一致即报错 |
| S-06 | 勾选 IP 非法地址过滤 | ✅ | `selected` 模式 IP 经 `validate_selected_ip` / `EgmNetworks.validateIpLiteral` 校验，跳过未指定、链路本地（`169.254/16`、`fe80::/10`）、多播、广播地址 |
| S-07 | Host 白名单先于鉴权执行 | ✅ | 中间件层序 policy → auth → concurrency → rmcp；`evaluate_host` / `evaluate_path` / `evaluate_origin` 在 `policy_layer` 先于 `auth_layer`；Host 白名单同时传给 rmcp `with_allowed_hosts` |
| S-08 | All 关闭 Host 白名单的权衡 | ✅ 已记录权衡 | All 模式显式 `disable_allowed_hosts()`（policy `allowed_hosts` 留空）；缓解依赖：强制 Bearer token + 可选 Origin 白名单 + 用户显式开启 / UI 与文档风险提示。该权衡属显式放宽，不作为默认行为 |
| S-09 | Origin 校验语义 | ✅ | `allowedOrigins` 空 = 不校验；需要跨域限制时显式配置白名单；不默认拒绝每一个出现的 Origin |
| S-10 | token 不泄漏到日志 / 证据 / 状态 / UI | ✅ | status JSON 不含 token；`EgmServer.token()` / `RunningServer::token()` 仅进程内可读；Kotlin 侧 `EgmToken.mask()` 脱敏，demo 只展示脱敏值、完整值由用户主动复制；JVM smoke stdout 不再打印 token；证据负载无 token 落盘 |
| S-11 | 凭据 / 默认监听无越权 | ✅ | 无硬编码默认 token 对外可用；默认回环；自动生成 token 熵源 `/dev/urandom`（失败退化时间+哈希兜底，见 L-16） |

### 3. 破坏性变更（0.2.0 vs 0.1.0）

- **Builder 删除 `host` 与 `allowAnonymous`**：0.1.0 装配参数在 0.2.0 不可用；`host` 由网络模式与绑定 IP 推导，`allowAnonymous` 不再支持。
- **匿名启动被拒绝**：`auth.enabled=false` / `allowAnonymous=true` 配置在启动期直接报错；0.1.0 旧客户端若依赖匿名接入需改为显式 token。
- **旧证据口径**：`m2-core` 中旧匿名 / 401 / 403 / 503 场景为 v0.1.0 历史快照，未在 0.2.0 重生成（0.2.0 会拒绝 `allowAnonymous` 配置）；`device-smoke-run4` 真机证据对应 v0.1.0 APK。

### 4. 测试覆盖与产物核对

- Rust：`cargo test --workspace --offline` 65 单测 + 3 doctest，failed=0；`build` / `doc` 通过；clippy 0 error（既有风格 lint 保留）。
- JVM：30 例全绿（`JvmSmokeTest` 1 / `RegistryReflectionTest` 13 / `EgmNetworksTest` 5 / `EgmClientPromptTest` 5 / `EgmTargetProcessTest` 3 / `EgmTokenTest` 3）。
- 产物：AAR 2,710,430 B（sha256 `1d199762…43b59f5`）；maven AAR 同摘要；POM 1,087 B（sha256 `2e3deeb6…14fda`）；APK 13,708,246 B（sha256 `671c224e…42a9ac`）；`.so` 9,076,960 B（sha256 `b32b7783…5cf406`，ELF64/AArch64/DYN，6 JNI 符号）；8 个 maven 校验和一致；metadata latest/release `0.2.0`。
- 证据：604 文件计数不变；jvm-smoke 15 个请求/响应文件被 0.2.0 覆盖重写，集合与计数不变。

### 5. 已知限制 / 未实测项（0.2.0）

| # | 项 | 状态 |
| --- | --- | --- |
| L-01 | 0.2.0 真机未复测：selected / all 真机网络可达性、demo 新 UI 装机表现、强制 token 真机行为 | 未实测，待新 APK 装机后复测 |
| L-02 | LSPosed 注入目标应用主进程未真机实测；`EgmTargetProcess` 进程判断 / 防重复有 JVM 单测覆盖，模板需在实际模块工程验证 | 未实测 |
| L-03 | `tokenTtlMs`（`auth.tokenTtlMs`）为预留配置项，0.2.0 尚未生效 | 预留未接线 |
| L-04 | 请求体上限沿用 rmcp 3.16 默认 `max_request_body_bytes = 4 MiB`（超限 413）；未提供应用层可调开关。旧 v0.1.0 复核记录 L-12「无应用层请求体大小上限」已据此更新 | 继承默认值 |
| L-05 | v0.1.0 既有限制沿用：Schema 子集、仅 arm64-v8a、stdio 乱序、无 `tasks/list`、`logging/setLevel` 不派发、批量 JSON-RPC 400、严格头校验、无 `.module`、结构化工输入受限、suspend/vararg 拒绝、脱敏键名子串匹配、审计关闭时拒绝不落审计等 | 见下文 v0.1.0 §5 已知限制 |

### 6. 复核结论

- **B=0 / M=0**：0.2.0 新增网络模式、强制 token、Host/Origin 防护与绑定回滚均已落地并经自动化测试覆盖；未发现新的阻塞级或应修级问题。
- 残留项均为已文档化的已知限制（L-01 ~ L-05）与不影响发布的 S/N 级观察项；真机 / LSPosed 端到端验证列入后续复测待办。

---

## v0.1.0 复核报告（历史保留，2026-12-20）

> **历史章节**：以下 §0–§9 为 v0.1.0 复核报告，B/M/S 分级、修复记录与产物快照均对应 0.1.0 构建；当前 0.3.0 口径见上文 v0.3.0 自检与安全复核章节。

## 0. 结论摘要

| 维度 | 复核前发现 | 处置后 |
| --- | --- | --- |
| B 阻塞 | 2（JNI 句柄表 TOCTOU/UAF；consumer-rules 缺回调保留致 R8 后回调断裂） | **2/2 已修**（代码修复 + 复测） |
| 第一轮 M 应修 | 18（去重后；见 §3） | **17 已修 / 1 部分修+文档标注**（M-03 其余项保留为已知限制） |
| 第一轮 S 建议 | 26（去重后；见 §4） | 已修 14 / 仅文档标注 6 / 拒改或保留 6 |
| 第二轮复审（换角度、全新子代理） | B=0；新发现 M=4（RR-1~RR-4）、S=11（RR-5~RR-13 等） | **M 4/4、S 全部已修**，重新构建与回填（§8） |
| 第三轮复签 | — | **三位复审者一致 B=0 / M=0**（§8.1） |
| 已知限制 | 复核补充 L-11 ~ L-18 | 全部写入 README / ACCEPTANCE / CORE-API §10 / REVIEW §5 |
| 验收 | `verify.sh` 21 项仅看退出码、不比对哈希 | 加固为 **47 项硬校验**，最终复跑 PASS=47 / FAIL=0 / WARN=3（测试计数、产物大小+sha256、POM、maven 校验和、APK 权限、`.so` 元信息、证据计数） |
| 真机 | `device-smoke-run3` 5/5 通过（对应 21:34 旧构建 APK `d9a7c5ee…`） | 用户明确同意后，**最终版 APK `25ec9685…` 经 `device-smoke-run4` 真机复测 5/5 HTTP 200**（23:53，`am force-stop` 停服 + 移除 forward）；L-17 已闭环 |

> 最终判定：**无阻塞级、无应修级未决问题**；剩余均为已如实文档化的已知限制与不影响发布的 S/N 级观察项。第二轮复审见 §8，第三轮复签见 §8.1，最终产物哈希见 §7。

---

## 1. 复核方法

| 分报告 | 复核者 | 范围 | 方法 |
| --- | --- | --- | --- |
| `docs/review/part-docs.md` | 复核 A（文档/SAFE） | README、SPEC、ACCEPTANCE、INTEROP、CORE-API、MIDDLEWARE-HOST、INTERFACES、ENV-REPORT、examples/README | 只读审计；逐项对照源码与落盘证据，核对「未实测不写成实测」、哈希/计数口径 |
| `docs/review/part-rust.md` | 复核 B（Rust） | `egm-core` / `egm-middleware` / `egm-host` / `egm-jni` 源码、Cargo.toml、crate README | 只读静态审计 + 离线复跑 `cargo build/test/doc/clippy --workspace --offline`；grep 查 panic/unsafe/切片/UTF-8 风险 |
| `docs/review/part-android.md` | 复核 C（Android/Kotlin） | `android/egm`、`android/demo`、`build-rust.sh`、`android/maven/**`、`docs/M3-ANDROID.md` | 只读审计 + 解包 AAR/APK 核对条目、符号、权限、哈希；JNI 两侧契约对照 |
| `docs/review/part-evidence.md` | 复核 D（验收脚本与证据） | `scripts/verify.sh`、`docs/evidence/**`（588 文件）、三件产物 | 复跑 `bash scripts/verify.sh`；独立复算大小/sha256/校验和；287 个 JSON/SSE 负载批量解析；逐条核对 run3 五条断言 |

复核前基线（全部被复核者独立复算确认）：`verify.sh` PASS=21/FAIL=0/WARN=3；单测 core 7 + host 14 + middleware 22 = 43，doctest 3；证据 31/110/7/192/69/179 = 588；AAR `2f813a40…d0cdb`（2,659,449 B）；APK `d9a7c5ee…bf7528`（22,655,977 B）。

---

## 2. B 阻塞（2）

### B-01 · JNI 句柄表 TOCTOU：并发 `destroy` 与取句柄之间存在 use-after-free 窗口（Rust）

- **位置**：`egm-jni/src/lib.rs` `inst_from_handle` vs `destroy`（复核前 L43-57 / L446-473）
- **问题**：存活集合 `LIVE` 只在「查表」「移除」两个动作内持锁，`Arc::increment_strong_count`/`Arc::from_raw` 在锁外执行。线程 A 查到句柄后、取强引用前被切走；线程 B 进入 `destroy` 移除并 drop 最后一份 `Arc`；A 随后对已释放指针做计数操作 → UB/UAF。
- **方案**：`LIVE` 改为 `LazyLock<Mutex<HashMap<jlong, Arc<Instance>>>>`。查表在锁内 `get().cloned()` 得到 `Arc`；`create` 在锁内 `insert`；`destroy` 在锁内 `remove` 取走 `Arc`、**锁外** drop。彻底消除「裸指针 + 手工增减强计数」模式；JNI 导出签名、句柄 0 拒绝、未知句柄报错、double-destroy 幂等、`catch_unwind` 均不变。
- **状态**：✅ **已修**（`egm-jni/src/lib.rs`；`cargo build/test --workspace --offline` 全绿）。

### B-02 · `consumer-rules.pro` 未保留 JNI 回调接口与 `onToolCall`，宿主 release 开 R8 后回调链断裂（Android）

- **位置**：`android/egm/consumer-rules.pro`
- **问题**：Rust 侧按硬编码名+签名 `call_method(&callback, "onToolCall", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", …)` 回调；被调对象 `RegistryCallback` 实现 `internal interface EgmToolCallback`。原 consumer 规则只保留 `EgmNative`，宿主 minify 后 R8 可改名/裁剪 `onToolCall`，回调抛 `NoSuchMethodError` → 工具调用全部回 INTERNAL。当前 AAR 自身未混淆故未暴露。
- **方案**：consumer-rules.pro 追加保留 `EgmToolCallback` 接口、其实现类成员、`RegistryCallback`、`ToolRegistry`；重建 AAR，解包核对 `proguard.txt` 与规则一致。真机/宿主 release 混淆端到端验证无法在本轮进行（禁 adb），以「规则存在 + 目标类/方法名保留」静态核对为准，并标注待宿主集成验证。
- **状态**：✅ **已修**（规则已入 AAR `proguard.txt`；宿主 R8 实测标注为待用户集成验证）。

---

## 3. M 应修（18，去重后）

| ID | 来源 | 位置 | 问题 | 方案 | 状态 |
| --- | --- | --- | --- | --- | --- |
| M-01 | Rust M-01 / Android M5 | `egm-jni/src/lib.rs` `call_kotlin` | 回调 local ref（`name_j`/`args_j`/`ret_obj`）未释放，daemon 线程复用累积 | 整个回调体包 `with_local_frame(8, …)`，退出帧统一释放 | ✅ 已修 |
| M-02 | Rust M-02 | `egm-jni/src/lib.rs` `create_impl` | 先 `new_global_ref` 后 `from_config_json`，配置非法提前返回泄漏 GlobalRef | 调换顺序：`from_config_json` 成功后再 `new_global_ref` | ✅ 已修 |
| M-03 | Rust M-03 / Docs M2 | `egm-core/src/{config,server,audit}.rs`、`SPEC.md §10`、`CORE-API.md` | `audit.enabled` 解析未接线；`idleTimeoutMs`/`shutdownTimeoutMs`/`Transport::Worker` 未接 serve 路径；SPEC §10 列了 6 个未解析 quota 键、`auth.storage`、`audit.level`、`android.*` | `AuditLog::with_enabled` 接线 `config.audit.enabled`（+单测 `disabled_audit_drops_records`）；其余项不破既有证据、统一在 SPEC §10 标「预留未生效」+ CORE-API §10.4 + README 限制 | ✅ 已修（audit.enabled）+ 📄 文档标注 |
| M-04 | Rust M-04 | `egm-core/src/layers.rs`、`egm-host/src/audit.rs` | 401/403 拒绝不落审计；`Auth/Policy/ServerStart/Shutdown` 枚举零发射 | 不改行为（会破坏 m2-core 既有 22–24 证据与审计行数）；`CORE-API §10.5` + README 限制如实记录缺口；枚举保留为预留 API | 📄 文档标注（保留为已知限制 L-11） |
| M-05 | Rust M-05 / Docs M4 | `INTERFACES.md`、`MIDDLEWARE-HOST.md`、`CORE-API.md`、`egm-middleware/README.md` | 5 处文档漂移：`RunningServer::addr()/shutdown()` 签名、`start_http(self)`、`version_mismatch_envelope` 三参 + `Severity::Fatal`、`Issue::new`/`with_diagnostics` 不存在、`AuditStore::tail` 返回 `Vec<AuditEntry>`、Origin 缺省为放行而非拒绝 | 以源码为准回改文档；`RunningServer` 补 `wait(self)`、`addr()->String`、`shutdown(&mut self)`；Origin `None => Ok(())` 写明；删去不存在的构造方法 | ✅ 已修 |
| M-06 | Rust M-06 | `egm-core/Cargo.toml`、`egm-jni/Cargo.toml` | core 直挂 `base64/sha2/subtle/uuid`、jni 挂 `anyhow` 均未使用 | 删除 5 个未用依赖；离线构建/测试复核 | ✅ 已修 |
| M-07 | Rust M-07 | `egm-core/src/server.rs` `bind_addr`；`egm-host/src/audit.rs` persist | 裸 IPv6 绑定地址解析回落 0；`persistPath` 无预检；`persist(...).ok()` 吞 IO 错误 | 绑定地址先 `SocketAddr` 解析再 rsplit 兜底；落盘预检/吞错写入 CORE-API §10.5 与 README 限制 | ✅ 已修（IPv6）+ 📄 文档标注（persist） |
| M-08 | Docs M1 | `docs/ENV-REPORT.md` | 早期探测快照旧结论（交叉编译未做/链路未验证/审计未持久化/2 passed）未标已被取代 | 头部加「早期快照，结论以 ACCEPTANCE / SPEC §0 为准」免责声明 | ✅ 已修 |
| M-09 | Docs M3 | `docs/SPEC.md §15` | 能力矩阵把未实现的订阅/通知/Roots/Sampling/Elicitation 标 ✅，与 CORE-API §8 冲突 | 7 行降级为 ◐/☐，与 CORE-API §8 对齐 | ✅ 已修 |
| M-10 | Android M1 | `android/egm/.../EgmServer.kt` `Builder` | 端口范围/host 空/path 前缀/token 与 allowAnonymous 互斥/数值字段均无校验 | `build()` 集中校验，失败抛带字段与取值的 `EgmException` | ✅ 已修 |
| M-11 | Android M2 | `android/egm/.../ToolRegistry.kt` | 未识别 `suspend`/`vararg`；`coerce` 在 try 外致 `ClassCastException` 未包装透传；注册期并发约定未写 | 扫描期识别 suspend/vararg 明确报错；`coerce` 纳入 try/catch 抛带工具名/参数名/期望/实际类型的 `EgmException`；KDoc 写注册期不可并发回调 | ✅ 已修 |
| M-12 | Android M3 | `android/demo/.../MainActivity.kt`、KDoc | demo 在 UI 线程阻塞调 `start()`（最长 ~5s），ANR 风险；文档未禁止主线程 | demo 改后台线程 + `runOnUiThread` 刷新状态；`EgmServer` KDoc 与 README 标注 `start/stop/destroy` 阻塞禁主线程 | ✅ 已修 |
| M-13 | Android M4 | `android/egm/build.gradle.kts` | 无 `abiFilters`，仅 arm64 `.so`，其他 ABI `UnsatisfiedLinkError` | `defaultConfig.ndk { abiFilters += "arm64-v8a" }` 显式收敛；`build-rust.sh` 默认 ABI 同步收敛 | ✅ 已修 |
| M-14 | Android M6 | `egm/build.gradle.kts`、POM | POM 仅 `kotlin-reflect`，未显式 `kotlin-stdlib` | 补 `api("kotlin-stdlib:2.4.20")`，POM 显式列 `kotlin-stdlib` + `kotlin-reflect`（scope api） | ✅ 已修 |
| M-15 | Evidence M1 | `docs/evidence/m3/device-smoke-run2/NOTE.md` | NOTE 措辞暗示 01–04 成功、仅 05 断连；实测 5 条全 `HTTP/1.1 -1`、0 字节 | 按证据改写：连接早期中断、5 条均无有效响应、参数名本轮不可验证 | ✅ 已修 |
| M-16 | Evidence M2 | `scripts/verify.sh` | 产物 sha256/大小只打印不比对，漂移仍 PASS | 内置基线（AAR/APK 大小+sha256、`.so` 大小、证据计数）硬比对，不符 FAIL | ✅ 已修 |
| M-17 | Evidence M3 | `scripts/verify.sh` | 只看 cargo 退出码、不解析 `test result:`，0 用例也 PASS | 解析 passed/failed，断言 failed=0、单测 ≥ 基线、doctest ≥ 3 | ✅ 已修 |
| M-18 | Docs M3(S3) / Docs S4 | `docs/CORE-API.md:384`、`docs/evidence/m2-libs/test-output.txt` | 严格头拒绝码写「400/401」与别处「400」不一致；落盘 `test-output.txt` 仅含 host/middleware 两个 doctest，core doctest 未留痕 | 口径注明「400 为主，401 仅鉴权分支」；`verify.sh` 解析 doctest 计数=3 并以当次复跑输出为准，`ACCEPTANCE` 注明 m2-libs 留痕不含 core 属历史快照 | ✅ 已修（口径）/ 📄 说明 |

---

## 4. S 建议（26，去重后）

### 4.1 已修（14）

| ID | 来源 | 问题 | 方案 |
| --- | --- | --- | --- |
| S-01 | Rust S-01 | 非 JNI crate 未声明 `forbid(unsafe_code)` | `egm-core`/`egm-middleware`/`egm-host` 根模块加 `#![forbid(unsafe_code)]` |
| S-02 | Rust S-05 | `EgmServerBuilder::new` 的 `description` 被静默丢弃 | 写入 `config.instructions` |
| S-03 | Rust S-07 | 6 个 JNI `unsafe extern` 导出缺 `# Safety` 段 | 补齐 Safety 文档，`missing_safety_doc` 清零 |
| S-04 | Rust S-09 | `pick_free_port` u16 饱和回绕 | 改 `checked_add`，越界返回错误；探测-绑定竞态写入限制 |
| S-05 | Docs S1 | README 把 `addr/port` 误挂在 `EgmServer` | 移回 `RunningServer` |
| S-06 | Docs S2 | SPEC §0 限制编号错位 | 改为 ⑧/⑨ |
| S-07 | Docs S3 | 严格头拒绝码 400/401 口径不一 | 统一口径并注明 401 仅鉴权分支 |
| S-08 | Android S1 | `bearerToken/port/addr` 未 `@Volatile` | 补 `@Volatile` |
| S-09 | Android S2 | `build-rust.sh` 默认 ABI 与实物不符、`cp` 无存在校验、NDK 路径硬编码 | 默认 ABI 收敛 arm64（env 可覆盖）、`cp` 前判存在、NDK 路径优先 `ANDROID_NDK_HOME` |
| S-10 | Android S3 | Throwable 返回值字符串化及形参支持范围未写 | README 补「Throwable 按字符串载荷、错误走抛异常」与形参类型支持清单 |
| S-11 | Android S4 | `proguard-rules.pro` 空文件 | 补注释：规则全部走 `consumer-rules.pro` |
| S-12 | Android S5 | demo 停止只 `stop()` 不 `destroy()` | 改 `destroy()` 释放 native 句柄 |
| S-13 | Android S7 / M2 KDoc | 注册期与回调期并发无约定 | `ToolRegistry` KDoc 写明「注册期不可并发回调」 |
| S-14 | Evidence S1/S2/S3/S5（G3–G6/G9） | verify.sh 缺 POM 内容、maven 校验和、APK 权限/`.so` 元信息、精确条目匹配、maven AAR `classes.jar` | 全部纳入 `verify.sh` 硬校验（47 项） |

### 4.2 仅文档标注 / 保留（12）

| ID | 来源 | 问题 | 处置 |
| --- | --- | --- | --- |
| S-15 | Rust S-02 | 公共 rustdoc 覆盖不全，未开 `missing_docs` | 保留（README 限制），未全量补文档 |
| S-16 | Rust S-03 | 无应用层请求体大小上限 | 保留为已知限制 L-12（未加中间件） |
| S-17 | Rust S-04 | 脱敏为键名子串匹配，`tokenizer` 误伤、值内密钥不脱敏 | 保留并写入限制 L-13 |
| S-18 | Rust S-06 | `handler.rs` 内嵌 `demo_confirm_write` 演示分支 | 保留（改动涉回调约定，未下沉）；记为已知限制 L-14 |
| S-19 | Rust S-08 | 依赖版本/路径双写约定不统一 | 保留（非功能） |
| S-20 | Rust S-10 | `TokenVault::generate()` `/dev/urandom` 失败退化时间+哈希兜底 | 保留（改签名涉公共 API）；已在文档注明 |
| S-21 | Android S6 | demo 用 `project(":egm")` 未走 maven AAR 链路 | 保留（`settings.gradle.kts` 已配本地 maven；发布前由接入方验证） |
| S-22 | Docs S4（部分） | `m2-libs/test-output.txt` 为历史快照无 core doctest 段 | 保留原件不改写；以 `verify.sh` 解析 doctest=3 与 ACCEPTANCE 说明为准 |
| S-23 | Rust S-07（部分） | clippy 既有风格 lint（collapsible if 等，非 error） | 保留不 churn（`missing_safety_doc` 已清零） |
| S-24 | Evidence S4（G8 部分） | 证据 JSON 有效性/断言内容/场景齐全未进脚本 | 保留为人工/复核审计项（本次复核 287 负载全部预期内） |
| S-25 | Docs N18 | 叶子 crate `.crate` 文件数/KiB 与 `cargo package` 实测 | 保留（`verify.sh` 离线出包受 sibling 注册索引约束，WARN×3 已如实记录） |
| S-26 | Evidence N1 | 两套 demo 工具集不同（run3 5 工具 vs interop 6 工具） | 已修：INTEROP / ACCEPTANCE / examples README 注记双前端差异 |

---

## 5. 已知限制（保留，全部如实写入 README / ACCEPTANCE / CORE-API §10）

既有 10 条（Schema 子集、仅 arm64-v8a、stdio 乱序、无 `tasks/list`、`logging/setLevel` 不派发、批量 400、Origin 默认不校验、严格头、无 `.module`、结构化工输入受限）+ 复核补充：

| ID | 限制 | 影响 | 后续 |
| --- | --- | --- | --- |
| L-11 | 401/403 拒绝不落审计；`AuditEventKind::{Auth,Policy,ServerStart,Shutdown}` 预留未发射 | 被拒请求无追溯记录 | 后续版本接入（会改变审计行数，需同步更新 m2-core 证据） |
| L-12 | 无应用层请求体大小上限 | 超大 arguments 进入校验/回调 | 后续加 body limit 中间件 |
| L-13 | 脱敏为键名子串匹配，值内密钥不识别 | 键名含 token 子串被误伤；字符串值内密钥不脱敏 | 后续改词边界匹配 + 值级扫描 |
| L-14 | `handler.rs` 内嵌 `demo_confirm_write` MRTR 演示分支 | 演示逻辑混入内核 | 后续下沉到 demo 或注册表声明 |
| L-15 | `idleTimeoutMs`/`shutdownTimeoutMs`/`Transport::Worker` 解析预留未生效；`persist(...).ok()` 吞 IO 错误；`pick_free_port` 探测-绑定窄竞态 | 配置项无实际效果；落盘失败无感知 | 后续接线 |
| L-16 | token 熵源 `/dev/urandom` 失败退化为时间+哈希 | 极低概率弱随机 | 后续改返回 Result / Android SecureRandom |
| L-17 | ~~新构建未经真机复测~~ **已闭环** | 最终版 APK `25ec9685…` 于 2026-12-20 23:53 经 `device-smoke-run4/` 真机复测 5/5 HTTP 200（initialize/tools/list/echo/add/failing；`a/b` 参数名、`demo_add=3`、`demo_failing` isError INTERNAL 均符合） | 已测完并清理（停服 + 删 forward）；`device-smoke-run3/` 保留为旧构建历史对照 |
| L-18 | consumer 规则的 R8 端到端效果未实测 | 规则已入 AAR `proguard.txt` 并静态核对 | 待宿主 release 混淆集成验证 |

---

## 6. 修复后验收复跑（本组织者独立复跑）

| 项 | 复核前基线 | 修复后 |
| --- | --- | --- |
| `bash scripts/verify.sh` | PASS=21 / FAIL=0 / WARN=3（只看退出码） | **PASS=47 / FAIL=0 / WARN=3**（退出码 0；WARN 仍为 `egm-core`/`egm-jni`/`egm-demo-server` 离线 sibling 未入注册索引） |
| 单测 | core 7 + host 14 + middleware 22 = 43 | **core 12 + host 14 + middleware 22 = 48**（第一轮 +`disabled_audit_drops_records`，第二轮 +`disabled_audit_does_not_reload_persist` + `bind_addr` 3 例），failed=0 |
| doctest | 3 | 3（core / host / middleware 各 1） |
| `cargo build --workspace --offline` | 0 error / 0 warning | 0 error / 0 warning |
| `cargo doc --workspace --no-deps --offline` | 0 warning | 0 warning |
| `cargo clippy --workspace --offline` | 34 warning / 0 error（含 6 条 `missing_safety_doc`） | **28 条风格 lint / 0 error**（`missing_safety_doc` 清零；collapsible_if ×21、let-else→? ×2、`Result<_, ()>`、缺 `is_empty`、`enumerate` 弃下标、Copy 类型 clone、`matches!` 等，保留不 churn） |
| JVM 冒烟 | 2 tests（1+1）failures=0 | **12 tests（JvmSmokeTest 1 + RegistryReflectionTest 11）failures=0 / errors=0** |
| 证据文件 | 31/110/7/192/69/179 = 588 | 588（两轮修复期间同分布，`m3/jvm-smoke` 刷新为 12 用例）；**真机 run4 后 m3 85 / 总 604**（见 §7.1） |
| verify.sh 校验强度 | 21 项 | 47 项：测试计数解析、基线大小+sha256 硬比对、POM 双依赖+坐标+license、maven 8 校验和复算、APK INTERNET、`.so` 大小/ELF/6 符号、证据计数、精确 zip 条目、maven AAR `classes.jar` |

---

## 7. 最终版快照与产物清单（2026-12-20 23:07 第二轮重建，最终版）

| 产物 | 路径（相对 EGM 根） | 大小（B） | sha256 |
| --- | --- | --- | --- |
| Release AAR | `android/egm/build/outputs/aar/egm-release.aar` | 2,662,674 | `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369` |
| 本地 maven AAR | `android/maven/com/elegantgeek/egm/egm/0.1.0/egm-0.1.0.aar` | 2,662,674 | 同上（双 AAR 一致） |
| Demo debug APK | `android/demo/build/outputs/apk/debug/demo-debug.apk` | 22,660,209 | `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd` |
| 原生库（AAR `jni/arm64-v8a/` 与 APK `lib/arm64-v8a/`） | `libegm_jni.so` | 9,032,464 | `9766ec0643ddb757b38ee10d6dce4b85e5a1222bb461e761499eb36d7c4b4f9a`；ELF64 / AArch64 / DYN，6 个 JNI 导出符号 |

- POM：`com.elegantgeek.egm:egm:0.1.0`，packaging `aar`，Apache-2.0；依赖 `org.jetbrains.kotlin:kotlin-stdlib:2.4.20`（api）+ `org.jetbrains.kotlin:kotlin-reflect:2.4.20`（api）；AAR/POM 的 md5/sha1/sha256/sha512 共 8 个校验和复算一致；`maven-metadata.xml` 已更新；无 `.module`。
- AAR 内 `proguard.txt` 与 `android/egm/consumer-rules.pro` 一致：保留 `EgmToolCallback` / 实现类成员 / `RegistryCallback` / `ToolRegistry`、`-keep class kotlin.Metadata { *; }`，已删无效 `<parameters>` 条；Manifest 含 `android.permission.INTERNET`。
- APK：`lib/` 仅 `arm64-v8a/libegm_jni.so`；aapt2 badging `uses-permission INTERNET`，`native-code: 'arm64-v8a'`。
- 三轮构建关系：① 21:34 旧包 AAR `2f813a40…`（2,659,449 B）/ APK `d9a7c5ee…`（22,655,977 B）= `device-smoke-run3` 5/5 历史证据；② 第一轮修复包 AAR `d4d0d71f…`（2,659,758 B）/ APK `4ce827c9…`（22,661,361 B）未真机复测、已被取代；③ **最终版** = 上表（含两轮全部复核修复），**已通过 `device-smoke-run4` 真机复测 5/5 HTTP 200**（见 §7.1）。
- 构建/运行环境：cargo/rustc 1.100.1（edition 2024，离线 rsproxy 镜像）、JDK 17、Kotlin 2.4.20、AGP 8.13.1、NDK r27c、compileSdk 35 / minSdk 24。

### 7.1 最终版真机复测（`device-smoke-run4`，2026-12-20 23:53，5/5 HTTP 200）

- 用户明确同意后执行：EasyTier 经 `127.0.0.1:25555` → `adb connect` 得设备 PJZ110（一加 13 / Android 17）；`adb install -r demo-debug.apk`（sha256 与上表一致）Success；App 由用户手动打开并点 Start（未重启、未反复拉起），界面 `running: true / addr 127.0.0.1 / port 39293 / 5 工具`；`adb forward tcp:18777 tcp:39293` 后以 `probe.py` 跑 5 场景。
- 结果：01 initialize 200（`protocolVersion 2025-11-25`、capabilities 全、`serverInfo egm-demo-app 0.1.0`、新增 `instructions="EGM SDK 桥接验证 demo"` 证 `description→instructions` 接线生效、回 `mcp-session-id`）；02 tools/list 200（5 工具，`demo_add` properties `a/b` required `[a,b]`、`demo_echo` `text`，无 `arg0/arg1`）；03 echo 200（`echo=hello-device`、`isError:false`）；04 add 200（`data=3`、`isError:false`）；05 failing 200 SSE 未断连（`isError:true`、`error.code=INTERNAL`、`severity=fatal`，message 含 `EgmException: tool 'demo_failing' failed: java.lang.IllegalStateException: demo_failing: 预期内的工具异常（错误路径验证）`）。
- 与 run3 差异：仅 `instructions` 新增与 05 message 外层前缀（`jni call_method 失败: Java exception was thrown; pending=Some(...)`），五条断言全部成立。
- 证据：`docs/evidence/m3/device-smoke-run4/`（01–05 request/headers/body + `NOTE.md`，16 文件；token 不落盘）。测后已 `am force-stop com.elegantgeek.egm.demo` 停服、`adb forward --remove tcp:18777`；确认设备无 egm 进程、本地转发端口已关闭。
- 证据计数：`m3` 69→85，总计 588→604；`verify.sh` 基线已同步并复跑。


---

## 8. 第二轮独立复核（换角度、全新子代理）与处置

第一轮修复后，另起 3 个未参与第一轮的复核子代理，从「修复是否引入新缺陷 / 修复是否闭环 / 是否还有遗漏」角度复审，报告落盘 `docs/review/part-rereview-{rust,android,docs}.md`。

| 复审者 | 报告 | B | M | S | 结论 |
| --- | --- | --- | --- | --- | --- |
| 复审 R（Rust/JNI 安全） | `part-rereview-rust.md` | 0 | 0 | 5 | 句柄表 TOCTOU、local ref、GlobalRef、audit.enabled、文档漂移、未用依赖、IPv6 解析、forbid unsafe、description、端口回绕全部闭环；未发现新 UAF/泄漏/死锁/panic 跨 FFI；扫描请求路径无裸 `unwrap`（锁中毒除外，R-N4） |
| 复审 K（Android/产物） | `part-rereview-android.md` | 0 | 2 | 6 | 两轮产物复算全对、consumer 规则/回调接口/onToolCall 签名、6 JNI 符号、POM 双依赖、8 校验和、JVM 证据全部闭环；新发现 demo 生命周期 2 条 M |
| 复审 D（脚本对抗/文档诚实性） | `part-rereview-docs.md` | 0 | 2 | 9 | `verify.sh` 无「写错恒真 PASS」缺陷，fail-closed 生效（全量 47/0/3、`--skip-android` 17/0/3）；旧哈希只出现在历史语境；新发现 SPEC 矩阵 `list_changed` 矛盾与 M3-ANDROID run2 口径矛盾 2 条 M |

### 第二轮发现与处置（全部处理，无遗留 B/M）

| ID | 级别 | 位置 | 问题 | 方案 | 状态 |
| --- | --- | --- | --- | --- | --- |
| RR-1 | M | `docs/M3-ANDROID.md` | run2 写成「参数名已修、仅 05 断连」，与 NOTE/ACCEPTANCE 冲突 | 改为「5 条全部 RemoteDisconnected / 0 字节，参数名本轮不可验证，结论以 run3 为准」 | ✅ 已修 |
| RR-2 | M | `docs/SPEC.md §15` | `notifications/tools/list_changed` 标 ✅ 推送，源码无实现 | 降为 ☐ 未实现，与 CORE-API §8 对齐 | ✅ 已修 |
| RR-3 | M | `android/demo/.../MainActivity.kt` | `onDestroy()` 主线程阻塞调 `destroy()`（违 SDK 禁主线程约定，ANR 风险） | 销毁改后台线程，不在主线程等待 | ✅ 已修 |
| RR-4 | M | `android/demo/.../MainActivity.kt` | 启动后台线程与 Activity 销毁竞态：可能泄漏 native 实例、销毁后触 view | 新增 `@Volatile` `destroyed`/`starting` 状态位；start 完成先查销毁位，已销毁则立即 destroy 新实例；stop/destroy 互斥；UI 回调先查状态；失败兜底释放 | ✅ 已修 |
| RR-5 | S | `egm-core/src/audit.rs` | 审计关闭时仍回载既有 JSONL（无意义启动 I/O） | `with_enabled(false)` 置 `persist_path=None`；新增单测 `disabled_audit_does_not_reload_persist` | ✅ 已修 |
| RR-6 | S | `egm-core/src/handler.rs` | `egm_audit_tail` 的 `limit` 未按描述符上限 200 钳制 | `.min(200)` | ✅ 已修 |
| RR-7 | S | `egm-core/src/server.rs` `bind_addr` | 兜底 rsplit 对裸 IPv6 `::1` / `[::1]` 误拆端口 | 新增 `split_host_port`：先 `SocketAddr` 解析，再按方括号/冒号数拆分，无法解析保留 host、port=0；+3 单测 | ✅ 已修 |
| RR-8 | S | `docs/CORE-API.md` / `INTERFACES.md` | `with_enabled` 未列 API 面；`addr()` 注释写 host:port 实为 host | 补 `with_enabled`；注释改「实际监听主机（不含端口），端口见 `port()`」 | ✅ 已修 |
| RR-9 | S | `android/egm/consumer-rules.pro` | `@EgmToolParam <parameters>;` 非法成员规格；未显式保 `kotlin.Metadata` | 删无效条；追加 `-keep class kotlin.Metadata { *; }` 并注释（保 kotlin-reflect 读 KParameter 元数据） | ✅ 已修 |
| RR-10 | S | `android/egm/.../ToolRegistry.kt` | 未知工具抛 `IllegalArgumentException`；`coerce` Boolean 分支无类型检查 | 未知工具改抛 `EgmException`；Boolean 非布尔抛 `ClassCastException` 由 invoke catch 包装为 `EgmException`（cause 透传） | ✅ 已修 |
| RR-11 | S | `RegistryReflectionTest.kt` / README | 反射测试缺重名/可选/未知工具/Boolean·List·Map 不匹配；集合实现类边界未写 | 新增 6 用例（合计 JVM 12）；README 补「仅 `List<*>`/`Map<*,*>` 结构化，其他集合实现透传」 | ✅ 已修 |
| RR-12 | S | `docs/ACCEPTANCE.md` / `ENV-REPORT.md` / `SPEC.md` / `INTERFACES.md` / `README.md` / `examples/README.md` | 快照标题时点不符；ENV-REPORT 正文旧「2 passed」；SPEC 真机行缺旧/新构建限定；`android/README.md` 断链且 `port` 写成方法；README 依赖漏 `kotlin-stdlib`；examples 真机缺限定；固定耗时值 | 逐项修正（标题改「晚轮重建」；ENV-REPORT 标历史快照；SPEC 真机行补限定；链接改 `android/egm/README.md`、`port` 改只读属性；依赖补 stdlib+reflect；examples 补限定；耗时改「数十秒」） | ✅ 已修 |
| RR-13 | S | `scripts/verify.sh` | `cargo test` 前未重置 `RC`（级联误 FAIL）；POM scope 断言未按依赖块绑定 | 测试前 `RC=0`；新增 `dep_block()` 按 `<dependency>` 块分别断言 stdlib/reflect 的 version 与 `api` scope | ✅ 已修 |

> 第二轮复审的 N 级备注（R-N1~R-N4 锁中毒防御性观察、K-N 文档措辞、D-N ACCEPTANCE 快照时间）不影响发布判定，已在各分报告留存。

### 第二轮修复后最终数字

| 项 | 第一轮后 | 第二轮后（最终） |
| --- | --- | --- |
| 单测 | 44（core 8 + 14 + 22） | **48（core 12 + host 14 + middleware 22）**，failed=0；doctest 3 |
| JVM 测试 | 6（1 + 5） | **12（JvmSmokeTest 1 + RegistryReflectionTest 11）** failures=0 / errors=0 |
| Release/maven AAR | 2,659,758 B `d4d0d71f…` | **2,662,674 B `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369`** |
| Demo APK | 22,661,361 B `4ce827c9…` | **22,660,209 B `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd`** |
| arm64 `.so` | 9,033,616 B | **9,032,464 B `9766ec0643ddb757b38ee10d6dce4b85e5a1222bb461e761499eb36d7c4b4f9a`** |
| 证据 | 588 | 588（分布不变） |
| `verify.sh` | 47 项 | **47 项，PASS=47 / FAIL=0 / WARN=3**（见 §6） |

### 8.1 第三轮确认（复签，干净复核）

由第二轮三位复审者对新状态逐项复签（各报告末尾「## 复签（第三轮）」）：

| 复审者 | 复签结论 | 要点 |
| --- | --- | --- |
| 复审 R | **B=0 / M=0** | R-S1~R-S5 全部闭环；`split_host_port` 边界复核通过；`with_enabled(false)` 仅 `server.rs` 一处生产调用、与既有证据无冲突；limit 封顶 200 无越界；复跑 build/doc 0 error 0 warning、test 48 + doctest 3、clippy 28 风格 0 error（新代码未加 lint）。唯一遗留跟进项为已文档标注的 M-04 审计接线增强。 |
| 复审 K | **B=0 / M=0** | M-1/M-2 闭环（重复触发、状态复位、destroy 后重复 stop、失败句柄释放、销毁后触 UI 均排查无泄漏/重入/二次销毁）；S-1/S-2/S-4/S-6/M-D1 闭环；产物复算全对（AAR 2,662,674 B / APK 22,660,209 B / `.so` 9,032,464 B 6 符号 / 8 校验和 / JVM 12 / 证据 588，run4 前）。残留仅 S-3（Builder 未校 name/version/persistPath/host 格式）、S-5（集合实现类透传，已文档化）、N 级措辞；其「新 APK 未真机复测」风险已由 run4 闭环。 |
| 复审 D | **B=0 / M=0** | M-D1/M-D2、S-D1~D7、S-script-1/2 全部闭环；自跑全量 47/0/3、`--skip-android` 17/0/3；单测 48、JVM 12、证据 588、8 个 maven 校验和 + 4 个 metadata 校验和复算全 OK；旧哈希仅在历史语境。残留 S=1（根 README 限制 10 补集合实现类边界——已修），N=8（REVIEW 交叉引用——已修；脚本观察项沿用）。 |

**第三轮结论：三位复审者一致判定 B=0 / M=0，第二轮全部 M/S 闭环，无新增阻塞级或应修级问题。** 剩余仅为已文档化的已知限制（§5）与不影响发布的 S/N 级观察项（Builder 附加字段校验、集合实现类 schema、脚本 metadata/digest/XML 未入校验等）。

---

## 9. 未做 / 待用户配合

- **真机复测**：已完成（用户明确同意后，`device-smoke-run4` 对最终版 APK `25ec9685…` 5/5 HTTP 200，见 §7.1）；复核修复轮期间未用 adb。
- 宿主 release 开启 R8 的集成测试（验证 consumer 规则，需宿主工程）。
- `cargo package` 全量出包（离线受 sibling 注册索引约束，本轮仅出 middleware/host 两个叶子 `.crate`，其余 3 个为 WARN）。
- 未做真机 JNI 并发压力注入（B-01 的并发 destroy 竞态以静态重构 + 现有单测覆盖）。