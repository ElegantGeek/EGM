# 更新日志（CHANGELOG）

本文件记录 EGM（Elegant Geek MCP Server SDK）各版本的变更。版本号遵循语义化版本（SemVer）；
许可证 Apache-2.0。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)。

## 0.3.0 (2026-12-25)

> **破坏性变更（IPv6 移除）**：本版本彻底砍掉 IPv6 支持，仅监听 IPv4。旧的 IPv6 配置、地址选择器与
> 双栈绑定分支不再被接受；下文「Breaking changes」列出迁移点。0.2.0 曾为双栈实现（历史口径），0.3.0 已移除。

### Changed

- **网络三模式改为纯 IPv4**：`loopback` / `selected` / `all` 互斥，默认 `loopback`，绑定语义与统一端口、回读、
  `preferred..preferred+4` 重试、失败整组回滚等既有行为不变，但全部只走 IPv4。
  - `loopback`：只绑 `127.0.0.1`（不再绑 `::1`）。
  - `selected`：只绑回环 `127.0.0.1` + 勾选 IPv4 地址（去重；空列表退化为仅回环）；只接受严格点分十进制 IPv4 字面量。
  - `all`：仅绑 `0.0.0.0` 单个 listener（不再绑 `[::]`，无 IPv6 降级分支）。
- **配置 / 状态 JSON 纯 IPv4**：`network{mode, selectedIps}` 的勾选 IP 仅 IPv4；status JSON 的 `addrs`
  仅为 IPv4 `ip:port`（`loopback` 恰为 `["127.0.0.1:P"]`，`all` 恰为 `["0.0.0.0:P"]`，`selected` 为
  `127.0.0.1:P` + 勾选 IPv4）；字段 `mode` / `addrs` / `path` / `addr` / `port` / `endpoint` 不变，不回显 token。
- **legacy 配置推导纯 IPv4**：缺 `network` 时由 `bind.address` 推导——`""` / `127.0.0.1` / `localhost` → `loopback`；
  `0.0.0.0` → `all`；其余 → `selected` 并回灌 IPv4 校验。`{"bind":{"address":"::1"}}`、`"::"` 在 `from_json_str` 直接报错。
- **Android 提示词 / 枚举纯 IPv4**：`EgmClientPrompt` 在 `all` 模式过滤 `0.0.0.0`（无 `::`），输出端点全为 IPv4；
  `EgmNetworks` 只枚举 IPv4，`loopback()` 枚举不到时固定 `127.0.0.1`。
- **Demo UI 去地址族标签**：地址勾选文案为 `接口名 · IPv4地址`（无 IPv4/IPv6 族标签）；三模式单选、风险提示、
  复制 AI 配置提示词、复制 Token、脱敏、后台线程保护等其余交互不变。
- 版本口径：Rust workspace / 全部 crate `0.3.0`；Android AAR 坐标 `com.elegantgeek.egm:egm:0.3.0`；
  demo `versionName 0.3.0` / `versionCode 3`；`egm` skill `V1.3.0`。

### Removed

- Rust 侧：删除 `bind_unspecified_listeners` 与 `ipv6_loopback_available`。
- Kotlin 侧：删除 `EgmIpFamily`（`IPV4` / `IPV6`）；`EgmNetworkAddress` 删除 `family` 与 `urlHost` 字段。
- 移除 IPv6 绑定 / 解析相关实现：`IPV6_V6ONLY`、双栈监听、方括号 authority / 主机解析、IPv6 不可用时的降级分支；
  不再接受 IPv6 字面量、带方括号的 IPv6 地址或主机名。
- 配置 / 校验层拒绝 IPv6 字面量、链路本地 `169.254.0.0/16`、组播 `224.0.0.0/4`、广播 `255.255.255.255`、
  未指定地址 `0.0.0.0`（仅 `all` 模式可作为绑定目标）。

### Breaking changes

**Rust 公共 API（egm-host）**

- `BoundHttpListeners.listeners` 类型改为 `Vec<(Ipv4Addr, TcpListener)>`。
- `bind_http_listeners(ips: &[Ipv4Addr], preferred_port: u16, max_tries: u16) -> Result<BoundHttpListeners, BindError>`
  （入参由 `IpAddr` 改为 `Ipv4Addr`）。
- `format_socket(ip: Ipv4Addr, port: u16) -> String`：只输出 `ip:port`。
- 保留 `pick_free_port(host)`、`bind_http_listener(host, preferred_port, max_tries)`，两者 `host` 仅接受 IPv4 字面量（IPv6 / 方括号 / 主机名 / 空串返回 `InvalidInput`）；`bind_one` 为私有（`Ipv4Addr`、`Domain::IPV4`）。
- `AccessPolicy::evaluate_host` / `AccessPolicyConfig.allowed_hosts` 保留；`parse_authority` 只支持 `host` 或 `host:port`，
  不再解析方括号 IPv6 authority。

**Rust 公共 API（egm-core）**

- `validate_selected_ip(raw: &str) -> anyhow::Result<std::net::Ipv4Addr>`；`EgmConfig::resolve_listen_ips(&self)
  -> anyhow::Result<Vec<std::net::Ipv4Addr>>`；`EgmHandler::set_actual_addrs(&self, addrs: Vec<std::net::SocketAddrV4>)`。
- `EgmServerBuilder::bind_addr` 仅解析单冒号 `host:port`（IPv4 / localhost）；不再解析 `SocketAddr` / 方括号 IPv6
  （`[::1]:8080`、`::1` 保持原文、port=0，启动校验报错）。
- `start_http` 所有模式统一 `resolve_listen_ips()?` → `bind_http_listeners(&ips, bind_port, 5)`。
- `EgmServer::token()`、`RunningServer::{token, addrs, mode}` 保留；`addrs` 仅 IPv4 `ip:port`。

**Kotlin 公共 API（AAR）**

- `EgmNetworkAddress` 新签名：`data class EgmNetworkAddress(val address: String, val interfaceName: String,
  val displayName: String, val isLoopback: Boolean)`；`endpoint(port, path)` 直接输出 `http://$address:$port$path`（无方括号）。
- `EgmNetworkMode.Selected.ips` 为 IPv4 字面量列表；`EgmNetworks.validateIpLiteral(raw)` 仅接受严格点分十进制 IPv4
  （不剥方括号、不解析 IPv6 / 主机名、拒绝特殊地址），异常消息含 `builder.networkMode.ips` 与原值；`isSelectableAddress`
  非 `Inet4Address` 直接 false。
- `EgmServer.Builder.version` 默认 `0.3.0`；`EgmServer.addrs` / `EgmStatus.addrs` 仅 IPv4 `host:port`。
- 旧 0.1.0 / 0.2.0 写法中涉及 IPv6 选择器、`family` / `urlHost`、双栈配置的部分需迁移到上述 IPv4 口径。

### Fixed / Internal

- 测试与验收（2026-12-25 本机 Linux x86_64 + 云端 Android 构建）：
  - `bash scripts/verify.sh` → PASS=47 / FAIL=0 / WARN=3；`--skip-android` → 17 / 0 / 3。
  - `cargo test --workspace --offline`：单测 **65**（egm-core 21 + egm-host 22 + egm-middleware 22）+ doctest **3**，0 failed；
    build / doc / clippy 通过（clippy 0 error）。
  - JVM 单测 **31** 全绿：JvmSmokeTest 1 + RegistryReflectionTest 13 + EgmNetworksTest 6 + EgmClientPromptTest 5 +
    EgmTargetProcessTest 3 + EgmTokenTest 3；JvmSmokeTest 断言 `status.mode=="loopback"`、`addrs == ["127.0.0.1:<port>"]`
    （size 1，无 IPv6 / 方括号），提示词含固定头 / 回环端点 / bearerToken 且不含 IPv6 形式；5 场景 HTTP 200；stop 释放端口。
  - 证据总数仍 604（egm-proto 31 / m2-core 110 / m2-libs 7 / interop 192 / m3 85 / mt-mcp 179）；jvm-smoke 15 个
    请求 / 响应文件被 0.3.0 覆盖重写；`TEST-*.xml` 已更新为 0.3.0；无 token 落盘。
- 既有 0.2.0 能力保持不变：强制 Bearer（`auth.enabled=false` / `allowAnonymous=true` 启动即报错；token 缺省 / 空白自动生成
  `egm_` + base64url(32B)；token 不进 status / 日志 / 证据）；loopback / selected Host 白名单由绑定 IPv4 + localhost 推导，
  policy → auth → concurrency → rmcp 顺序先于鉴权；all 关闭 Host 白名单（缓解：强制 token / Origin 白名单 / 可信网络）；
  rmcp 默认请求体 4 MiB（413）；`tokenTtlMs` 预留未生效。
- 0.3.0 产物：AAR 2,702,039 B（sha256 `c86161d9…cd8ac7f`）；maven AAR 同大小 / 同摘要，POM 1,087 B
  （sha256 `ad805d2e…2a028`）；demo APK 13,684,918 B（sha256 `5e08f7f8…2a11`）；
  `libegm_jni.so`（arm64-v8a）9,070,016 B（sha256 `59c785fd…47271`，ELF64 / AArch64 / DYN，6 个 JNI 符号）。
- **0.3.0 未真机实测**（未用 adb）：IPv4-only loopback / selected / all 真机连通、demo 新 UI、强制 token 真机链路、
  LSPosed 注入均未实测；m2-core 证据为 v0.1.0 历史快照未重生成。

## 0.2.0 (2026-12-22) — 历史

> 历史版本（双栈实现）。下列内容保留作对照，当前口径以 0.3.0 纯 IPv4 为准。

- 网络三模式：loopback / selected / all 多地址统一端口绑定，失败整组回滚；本版实现含 IPv4 + IPv6 双栈（0.3.0 已移除）。
- 强制 Bearer 鉴权：不允许匿名；token 缺省自动生成高熵 `egm_`+base64url(32B)；状态 JSON 不回显 token。
- Host / Origin / DNS-rebinding 加固：loopback / selected 校验 Host 白名单（先于鉴权），all 关闭 Host 白名单。
- Kotlin 新增 `EgmNetworkMode` / `EgmNetworks` / `EgmClientPrompt` / `EgmToken` / `EgmTargetProcess`；
  `EgmStatus` 新增 `addrs` / `mode` / `path`。
- LSPosed 场景文档与接入模板落地（`docs/LSPOSED.md`、`examples/lsposed/`）。
- 验收：`verify.sh` PASS=47 / FAIL=0 / WARN=3；Rust 单测 65（core 22 + host 21 + middleware 22）+ doctest 3；
  JVM 单测 30；未真机实测。

## 0.1.0 (2026-12-20) — 历史

> 初始发布（历史版本）。

- 首个可用版本：rmcp 3.16 server 侧接入；动态工具 / 资源 / 资源模板 / 提示 / 补全登记；Streamable HTTP（单端点 `/mcp`）
  与 stdio 双传输；统一信封、分页 cursor、乐观锁 `targetVersion`、preview→apply、MRTR elicitation、Tasks（get / update / cancel）、
  进度与取消通知、审计落盘 + 脱敏；两个可选内置元工具 `egm_server_status` / `egm_audit_tail`。
- Android JNI 单桥（`libegm_jni.so`，6 个 JNI 导出符号）+ Kotlin 门面 AAR；arm64-v8a 出包；本地 maven 产物与 demo APK。
- 真机记录：安装启动无崩溃、UI 三控件在屏、交互式 HTTP 5/5（历史证据 `device-smoke-run4/`）。
