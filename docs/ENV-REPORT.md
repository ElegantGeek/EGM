# EGM 工具链环境报告

- 探测时间：2026-12-20（Asia/Shanghai）
- 探测主机：云端 Linux（4 核 / 7.9 GiB 内存）
- 探测方式：直接调用 `cargo` / `rustc` / `java` / `git` / `df`，并核对 `~/.cargo/registry` 缓存与 rmcp 3.16.0 源码 `Cargo.toml`
- 结论先行：**本机可编译、可离线（缓存预热后）跑通 EGM 协议骨架；Android NDK 工具链已就位，但本阶段未做 Android 交叉编译验证。**

> **口径说明（2026-12-20 晚段补注）**：本报告为**早期环境快照**，其中「Android NDK 交叉编译未做 / 链路未验证」「resources / prompts / logging / completions / 分页 / progress / 取消 / elicitation / MRTR 端到端未验证」「审计日志未持久化」「单测 2 passed」等旧结论**已被后续轮次取代**，不再代表当前状态。当前构建 / 测试 / 产物 / 证据口径以 [`ACCEPTANCE.md`](ACCEPTANCE.md) 与 [`SPEC.md`](SPEC.md) §0 实现状态小节为准；本文件仅保留工具链版本、缓存与离线构建等环境事实。

## 1. Rust 工具链

| 项 | 实测值 | 备注 |
| --- | --- | --- |
| cargo | 1.100.1 (3acc79c0c 2026-11-05) | 位于 `~/.cargo/bin/cargo`，当前 PATH 未包含，调用前需 `export PATH="$HOME/.cargo/bin:$PATH"` |
| rustc | 1.100.1 (20ddd0171 2026-11-25) | 同上 |
| edition | 2024 | rmcp 3.16.0 要求 `rust-version = 1.88`，1.100.1 满足 |
| rustup target（已安装） | `aarch64-linux-android`、`armv7-linux-androideabi`、`i686-linux-android`、`x86_64-linux-android`、`x86_64-unknown-linux-gnu`、`x86_64-unknown-linux-musl`、`wasm32-unknown-unknown`、`aarch64-apple-darwin`、`x86_64-apple-darwin`、`aarch64-apple-ios`、`x86_64-apple-ios`、`aarch64-apple-ios-sim`、`x86_64-pc-windows-gnu` | Android 四大 ABI 的 std 均已就位 |

## 2. Android NDK 与 cargo-ndk

| 项 | 实测值 | 备注 |
| --- | --- | --- |
| NDK 路径 | `/home/user/android-sdk/ndk/27.2.12479018` | `source.properties`：`Pkg.Revision = 27.2.12479018`，ReleaseName `r27c` |
| cargo-ndk | 3.5.1（源码缓存 `cargo-ndk-3.5.1`，二进制 `~/.cargo/bin/cargo-ndk`） | 仅能以 `cargo ndk` 子命令方式调用；直接跑 `cargo-ndk --version` 会提示 “This binary may only be called via cargo ndk” |
| 交叉编译验证 | **未执行** | 本阶段只做 host（Linux x86_64）构建；Android `.so` 交叉编译留待 JNI/UniFFI 绑定阶段 |

## 3. 其他本机工具

| 项 | 实测值 |
| --- | --- |
| Java | OpenJDK 11.0.33.1（2026-11-17，`11.0.33.1+1-post-1ubuntu1-22.04.1-Ubuntu`） |
| git | 2.34.1 |
| 磁盘 | 挂载 `/home/user`：总量 10 TiB，已用 121 GiB，可用 9.9 TiB，使用率 2% |
| CPU / 内存 | 4 核；总内存 7.9 GiB |
| 网络 | crates.io 直连返回 403；`~/.cargo/config.toml` 已配置源替换为 `sparse+https://rsproxy.cn/index/`，镜像可达 |

## 4. 依赖缓存与离线构建

### 4.1 已缓存关键 crate（`~/.cargo/registry/src`，约 816 MiB / 807 个 crate）

- `rmcp-3.16.0`、`rmcp-macros-3.16.0`
- `schemars-1.2.3`、`schemars_derive-1.2.3`
- `tokio-1.53.1 / 1.54.1 / 1.54.2`、`serde-1.0.197 / 1.0.229 / 1.0.230`、`serde_json-1.0.115 ~ 1.0.157`
- `axum-0.8.9`、`tower-0.5.3`、`hyper-1.11.1 / 1.13.0 / 1.13.1`、`http-1.5.0 / 1.6.0`、`bytes-1.12.1 / 1.12.2`
- `anyhow-1.0.75 / 1.0.104 / 1.0.105`、`thiserror-1.0.50 / 1.0.69 / 2.0.20 / 2.0.21`
- `url-2.5.8 / 2.5.9`、`pastey-0.2.3`、`tokio-util-0.7.19 / 0.7.20`

### 4.2 离线构建实测

| 步骤 | 命令 | 结果 |
| --- | --- | --- |
| 首次解析/拉取 | `cargo fetch` | 需联网：`wasi-0.11.1+wasi-snapshot-preview1`、`wasm-bindgen-0.2.130`、`jiff-static-1.1.1` 等未预装，经 rsproxy 镜像下载成功 |
| 缓存预热后离线检查 | `cargo check --offline --workspace` | 通过（`Finished dev profile`，无网络请求） |
| 单元测试 | `cargo test --workspace` | 通过（历史快照：2 passed / 0 failed；当前单测 / doctest 口径与明细见 [`ACCEPTANCE.md`](ACCEPTANCE.md)） |

> 备注：`cargo fetch --offline` 在冷缓存下会因缺 crate 报 `attempting to make an HTTP request, but --offline was specified`；预热后离线可用。

## 5. rmcp 3.16.0 feature 清单（按源码 `Cargo.toml` 核对）

### 5.1 EGM 本阶段启用的 feature

| feature | 用途 |
| --- | --- |
| `server`（default 已含） | 服务端角色、`ServerHandler`、schemars、uuid、async-rw 传输 |
| `macros`（default 已含） | `#[tool]` / `#[tool_router]` / `#[tool_handler]` 过程宏 |
| `schemars`（随 `server`） | 工具入参 JSON Schema 生成 |
| `transport-streamable-http-server` | Streamable HTTP 单端点服务端（内含 `transport-streamable-http-server-session` + `server-side-http` + `transport-worker`） |
| `transport-io` | stdio（`tokio` stdin/stdout）传输 |
| `tower` | tower-service 兼容层 |
| default 其余 | `base64`、`chrono`、`skill-digest` |

### 5.2 源码中存在、本阶段未启用的相关 feature（后续阶段按需打开）

| feature | 说明 |
| --- | --- |
| `client` / `transport-streamable-http-client-reqwest` / `transport-child-process` / `transport-worker` | 客户端角色；EGM 定位 server 侧，暂不启用 |
| `elicitation` | 工具向客户端发起 elicitation 钩子（`dep:url`） |
| `auth` / `auth-client-credentials-jwt` / `auth-enterprise-managed` | oauth2 / JWT / 企业托管鉴权；本阶段 Bearer 鉴权走 axum 层，未走 rmcp 内置 auth |
| `request-state` | 请求状态（hmac/sha2/zeroize） |
| `chrono` | 时间类型 schema 映射 |
| `transport-streamable-http-server-session` | 会话管理（已随 server feature 链间接启用） |
| `skills-fs` / `local` / `which-command` 等 | 技能目录、本地调试、子进程命令探测，暂不启用 |

### 5.3 实测协议协商行为

- **initialize 路径**：客户端 `initialize` 请求 `protocolVersion: 2026-07-28`，服务器响应 `protocolVersion: 2025-11-25`。
- 原因（rmcp 3.16.0 `service/server.rs::negotiate_protocol_version`）：`2026-07-28` 属于“无 initialize 握手”的协议变体（`NO_INITIALIZE`），`has_initialize()` 为假；走 initialize 握手时 rmcp 自动回退到“带 initialize 的最新版本”，即 `2025-11-25`。
- **2026-07-28 无状态 discover 路径**：已在 `egm-demo-server` 实测通过。`server/discover` 请求需同时带 `MCP-Protocol-Version: 2026-07-28` 头与 `Mcp-Method: server/discover` 头；成功响应 `resultType=complete`、`supportedVersions=["2024-11-05","2025-03-26","2025-06-18","2025-11-25","2026-07-28"]`、`capabilities.tools`、`ttlMs=0`、`cacheScope=private`，`_meta.io.modelcontextprotocol/serverInfo` 带 name/version/description（证据 `10-discover-2026-*`）。
- discover 缺头负向：缺 `Mcp-Method` 头 → `-32020 missing required Mcp-Method header`（HTTP 400）；缺 `MCP-Protocol-Version` 头 → `-32020 request _meta protocolVersion requires MCP-Protocol-Version header`（规范码 `-32020` HeaderMismatch，证据 `11-discover-missing-method-header-*`）。
- 2026-07-28 头路径 `tools/list` 实测成功：`resultType=complete`、`ttlMs=0`、`cacheScope=public`（证据 `12-tools-list-2026-*`）。
- 即 initialize 路径与 2026-07-28 无状态 discover 路径均已实测；如需在 initialize 握手锁定 2026-07-28，后续在 `ServerHandler::supported_protocol_versions` 覆写并配合无状态 HTTP 配置。

## 6. 已知限制与后续待办

> 本节为早期快照；条目 1 / 3 / 4 的结论已被后续轮次取代（当前口径见 [`ACCEPTANCE.md`](ACCEPTANCE.md) / README 限制项），条目 2 的 Bearer 鉴权现状仍可参照。

1. （历史快照，已取代）未做 Android 交叉编译与 `.so` 产出；NDK / cargo-ndk 仅确认就位。
2. 未启用 rmcp 内置 `auth`（oauth2/JWT）；当前 Bearer 校验为 axum 中间件层，仅做明文 token 等值比对。401 拒绝信封对齐 SPEC §12.7 / §13.3：HTTP 401 + `WWW-Authenticate: Bearer`，`error.code = 10001`，`data.egmCode = PERMISSION_DENIED`，`data.reason = token_rejected`（证据 `05` / `06`）。
3. （历史快照，已取代）未验证 resources / prompts / logging / completions / 分页 / progress / 取消 / elicitation / MRTR 钩子的端到端链路，仅搭好 server 角色与 tools 通道。
4. （历史快照，已取代）审计日志为进程内 `VecDeque` 环形缓冲，未持久化；宿主层接入点预留中。
