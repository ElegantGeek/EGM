# EGM Server SDK 规格文档（SPEC）

| 项 | 值 |
| --- | --- |
| 文档版本 | v0.3（0.3.0 落地回填） |
| 日期 | 2026-12-25 |
| 状态 | 规格冻结候选，供落地对照；当前 SDK 0.3.0（纯 IPv4） |
| 定位 | EGM（Elegant Geek MCP）**服务端 SDK** 规格；面向 Android 为主，兼顾桌面/测试 |
| 配对文档 | `../EGM-Client-SDK-调研与开发文档.md`（客户端侧，只读参考，不在本仓修改） |
| 协议基线 | MCP 规范 2026-07-28（兼容 2025-11-25）；JSON-RPC 2.0；JSON Schema 2020-12 |
| 内核底座 | 官方 Rust SDK `rmcp` 3.x（实测锁定 3.16.0，Apache-2.0），不自研协议层 |
| 强制用词 | 本文 `MUST / MUST NOT / REQUIRED / SHALL / SHALL NOT / SHOULD / SHOULD NOT / RECOMMENDED / MAY / OPTIONAL` 按 [RFC 2119](https://datatracker.ietf.org/doc/html/rfc2119) 解释 |

> 边界声明：EGM Server SDK **只做 MCP 协议与服务自身能力 + 中间件约定**，**MUST NOT** 内置任何业务工具（业务工具由宿主 App / 上层集成方注册）。SDK 仅保留两个可选的内置元工具（见第 9 章）。

---

## 0. 实现状态（2026-12-25，0.3.0 回填）

> 状态图例：✅ 已实现已实测；◐ 部分实现 / 受限（见备注与红线）；☐ 未做。本节只回填落地状态，不改动下文协议规格语义。验收数字与产物摘要见 [`ACCEPTANCE.md`](ACCEPTANCE.md)。

| 能力 | 状态 | 备注 / 限制 | 证据路径 |
| --- | --- | --- | --- |
| Tools（工具登记 / 列表 / 调用） | ✅ | 动态注册表，重名拒绝 | `docs/evidence/m2-core/03`、`12`；`docs/evidence/m3/jvm-smoke/` |
| Resources（资源 / 模板） | ✅ | 静态资源 + URI 模板 | `docs/evidence/m2-core/04–06` |
| Prompts（提示模板 / get） | ✅ | 参数化消息模板 | `docs/evidence/m2-core/07–08` |
| Completion（补全） | ✅ | 引用提示 / 参数补全 | `docs/evidence/m2-core/09` |
| Logging（`logging/setLevel`） | ◐ | 现代协议版本未派发，回 -32601/404；级别启动配置固定（限制②） | `docs/evidence/m2-core/10` |
| Tasks（可选扩展） | ◐ | 已实现 get / update / cancel；无 `tasks/list`；任务存进程内存，退出清空（限制①） | `docs/evidence/m2-core/31–34` |
| 分页（cursor / hasMore / incomplete） | ✅ | 查询指纹防游标越权；限幅裁剪 | `docs/evidence/m2-core/13–16`；`docs/evidence/m2-libs/pagination-page.json` |
| 进度通知 / 取消 | ✅ | 进度与取消通知链路 | `docs/evidence/m2-core/26–27` |
| Elicitation / MRTR（InputRequired） | ✅ | 多轮回填，确认后接受写入 | `docs/evidence/m2-core/21-confirm-write-*` |
| 乐观锁（targetVersion） | ✅ | 版本冲突回 `TARGET_VERSION_MISMATCH` 与最新版本 | `docs/evidence/m2-core/17、20`；`docs/evidence/m2-libs/envelope-version-mismatch.json` |
| preview→apply（dryRun） | ✅ | preview 不落盘出变更计划；apply 落盘递增版本 | `docs/evidence/m2-core/18–19` |
| 统一信封 / 错误分级（L1/L2/L3） | ✅ | 信封双份携带；参数校验 L2 信封；未知方法 L1 | `docs/evidence/m2-core/11–12`；`docs/evidence/m2-libs/envelope-*.json` |
| nextActions 建议动作 | ✅ | continue / retry / restart 透传 | `egm-middleware/src/next_action.rs`；`docs/evidence/m2-libs/` |
| Schema 校验 | ◐ | 手写子集；`pattern` 非完整 JSON Schema 2020-12 校验器（限制⑧） | `egm-middleware/src/schema.rs` |
| 鉴权（Bearer / 401 / 403 / 503） | ✅ | **0.2.0 起强制 Bearer，不允许匿名**：`auth.enabled=false` 或 `auth.allowAnonymous=true` 启动即报错；token 缺省自动生成 `egm_`+base64url(32B)；无 Token / 错 Token 401；审计脱敏不含明文。旧 401/403/503 场景证据为 v0.1.0 快照 | `docs/evidence/m2-core/22–23`（v0.1.0 快照）；`docs/evidence/egm-proto/05–06` |
| 访问策略（Host / 路径 / Origin 白名单） | ✅ | `loopback`/`selected` 的 Host 白名单 = 实际绑定 IP + `localhost`，在**鉴权层之前**校验（坏 Host 403）；Origin 沿用 `allowed_origins`（空=不校验）；`all` 模式显式关闭 Host 白名单 | `egm-host/src/policy.rs`；`docs/NETWORK-ACCESS.md` |
| 网络接入三模式（loopback / selected / all，纯 IPv4） | ✅ | 互斥，默认 loopback；统一端口绑定、失败整组回滚；selected 校验勾选 IPv4 IP；loopback 只绑 `127.0.0.1`，all 仅绑 `0.0.0.0` 单个 listener（0.3.0 移除 IPv6 / 双栈 / 方括号解析） | `egm-host/src/port.rs`；`egm-core/src/config.rs`；`docs/NETWORK-ACCESS.md` |
| 审计环形日志 + 持久化脱敏 | ✅ | 容量覆盖最旧；JSONL 落盘；敏感键脱敏 | `docs/evidence/m2-core/29–30`；`docs/evidence/m2-libs/audit-entry.json` |
| 并发闸门 / 优雅关闭 | ✅ | 超并发拒绝；停止释放端口 | `docs/evidence/m2-core/25` |
| 中间件 crate（envelope/next_action/pagination/optimistic/preview/schema） | ✅ | 22 单测通过 | `docs/evidence/m2-libs/`；`cargo test` |
| 宿主层 crate（port/policy/audit/token/concurrency） | ✅ | 21 单测通过 | `docs/evidence/m2-libs/`；`cargo test` |
| JNI 桥（6 符号 / JSON 边界 / 异常捕获） | ✅ | JVM 单测 31（1+13+6+5+3+3）failures=0；host x86_64 `.so` 仅供单测（限制⑨） | `android/egm/src/test/kotlin/` |
| Kotlin AAR + 本地 maven 产物 | ✅ | `classes.jar` + `jni/arm64-v8a/libegm_jni.so` + POM（kotlin-stdlib + kotlin-reflect 2.4.20，api）；坐标 `com.elegantgeek.egm:egm:0.3.0`（旧 0.1.0 / 0.2.0 目录保留） | `android/egm/build/outputs/aar/egm-release.aar`；`android/maven/` |
| Kotlin 网络 / 提示词 / 令牌 / 多进程 API | ✅ | `EgmNetworkMode` / `EgmNetworks`（IPv4 枚举与校验）/ `EgmClientPrompt` / `EgmToken` / `EgmTargetProcess`；`EgmStatus` 新增 `addrs` / `mode` / `path`；0.3.0 删除 `EgmIpFamily` 与 `EgmNetworkAddress.family/urlHost` | `android/egm/src/main/kotlin/com/elegantgeek/egm/` |
| 真机安装 / 启动 / UI 控件 / 交互式 HTTP | ◐ | **0.3.0 未做真机实测**（未用 adb）：IPv4-only loopback/selected/all 连通、demo 新 UI、强制 token 真机链路、LSPosed 注入均未真机验证。下列为 v0.1.0 历史记录：`device-smoke/` 已装无崩溃、三控件在；`device-smoke-run4/` 复测 5/5 HTTP 200（APK sha `25ec9685…`）；`device-smoke-run3/`（sha `d9a7c5ee…`）历史对照；缺陷记录 `device-smoke-run/`、`device-smoke-run2/` | `docs/evidence/m3/device-smoke*`；`docs/M3-ANDROID.md` §6 |

---

## 1. 术语表

| 术语 | 含义 |
| --- | --- |
| EGM | Elegant Geek MCP 家族；本仓为服务端 SDK，配对客户端 SDK 见第 0 章 |
| 内核（Core） | Rust crate，基于 rmcp 3.x，承载协议实现、传输、会话、中间件、审计 |
| 宿主层（Host） | Kotlin AAR，运行在 Android App 进程内，负责保活、端口、Token 存储、访问策略、JNI 桥接 |
| JNI 桥 | Rust `.so` 与 Kotlin 之间的 C ABI 边界；跨边界**只传 JSON 字符串**（见第 14 章） |
| 工具（Tool） | 服务端可被客户端调用的函数；业务工具由宿主注册，SDK 不实现 |
| 资源（Resource） | 可被客户端读取/订阅的上下文对象，URI 标识 |
| 提示（Prompt） | 模板化消息/工作流 |
| MRTR | Multi-Round Turn Request，2026-07-28 的 `InputRequiredResult` 流程：一次请求可在服务端→客户端往返多轮补齐输入 |
| 中间件（Middleware） | SDK 在协议层之上施加的约定层：Schema 校验、分页、乐观锁、dryRun/preview→apply、统一错误、nextActions |
| 审计日志 | 环形缓冲记录的请求/错误/调用轨迹，供元工具与宿主排查 |
| EasyTier | 异地组网工具；Android 真机经 EasyTier 内网可达本机/手机端口（见 6.3） |
| targetVersion | 乐观锁版本号：读取时携带，写回时比对，过期即冲突（见 8.3） |
| nextActions | 服务端在结果/错误里给出的后续可调用建议（工具名 + 建议参数），客户端可照抄 |
| dryRun / preview | 写操作先出预览（不落盘），用户确认后 `apply` 落盘（见 8.4） |

## 2. 定位与边界

### 2.1 SDK MUST 提供

1. MCP 协议全量能力的服务端骨架：握手/版本协商、`server/discover`、tools / resources / prompts / completion / logging / 分页 / 缓存提示 / 进度 / 取消 / elicitation / MRTR / Tasks（可选扩展）。
2. 传输：Streamable HTTP 单端点（主路径）、stdio（桌面/测试）、worker（进程内嵌/测试）。
3. 宿主服务能力：Bearer 鉴权与 Token 生成/轮换/存储、端口探测与空闲绑定、访问策略（路径白名单/规则）、审计环形日志、会话与并发控制、优雅关闭。
4. 中间件约定与可复用实现：JSON Schema 生成与校验、分页 envelope、乐观锁、preview→apply、统一错误结构、nextActions 透传。
5. Android 交付形态：`cargo-ndk` 编 `.so` + Kotlin AAR + JNI 桥 + 前台服务保活骨架。

### 2.2 SDK MUST NOT 提供

1. **任何业务工具实现**（文件管理、APK 解析、设备操作等均属业务，由宿主注册）。
2. LLM 对话管理、agent 循环、模型调用后端。
3. 旧版 HTTP+SSE 双端点传输（2025-03-26 前已弃用；见 [MCP 弃用特性](https://modelcontextprotocol.io/specification/2026-07-28/deprecated)）。
4. fork rmcp、重写 JSON-RPC / Schema / 传输栈；确有协议缺口时 SHOULD 用最小 `[patch.crates-io]` 并记录原因（见 rmcp 红线）。
5. 默认监听 `0.0.0.0` 或在未配置鉴权时对外暴露端口（见 6.1、7.1）。

### 2.3 设计原则

- **极简极客**：接口面收敛，默认值可预期；非必要不增配项。
- **变量 Token 化**：配置项、字段名、错误码、工具名跨语言/跨端命名一致、可预期（snake_case，见第 10、11 章）；同一概念在 Rust / Kotlin / JSON wire 上使用同一名字。
- **强逻辑**：错误分级明确、校验前置、并发与会话边界可推导；不允许“静默失败”。
- **跨平台**：内核 Rust 跨桌面/Android；宿主层按 target 分离，测试可脱离 Android 跑 stdio/worker。

## 3. 架构总览（文字架构图）

```
┌──────────────────────────────────────────────────────────────┐
│ 宿主 App（Android / 桌面）                                        │
│  ├─ 业务工具注册方（向 SDK 注册工具描述 + 回调实现，SDK 不实现）    │
│  ├─ EgmHost 门面（Kotlin / 宿主语言）                             │
│  └─ 平台能力：Keystore、前台服务、网络安全配置、EasyTier 网卡       │
├──────────────────────────────────────────────────────────────┤
│ EGM Host 层（Kotlin AAR）                                       │
│  ├─ EgmServer（生命周期：start / stop / 状态查询）               │
│  ├─ TokenVault（生成 / 轮换 / 安全存储）                         │
│  ├─ PortProbe（空闲端口探测与绑定）                              │
│  ├─ AccessPolicy（路径白名单 / 规则）                            │
│  ├─ AuditRing（宿主侧环形日志缓冲）                              │
│  └─ JNI Bridge（C ABI 跳板：JSON 字符串进出，线程附着/分离）      │
├══════════════════════════════════════════════════════════════╡
│ EGM Core 层（Rust crate，rmcp 3.x 打底）                        │
│  ├─ 协议层：握手 / discover / 各 feature handler / 版本协商       │
│  ├─ 传输层：Streamable HTTP / stdio / worker                     │
│  ├─ 会话与并发：SessionManager、并发上限、空闲回收、优雅关闭       │
│  ├─ 中间件：Schema 校验 / 分页 / 乐观锁 / preview→apply / 错误   │
│  ├─ 审计：Core 侧环形日志（与宿主侧镜像/汇总）                    │
│  └─ 元工具：egm_server_status、egm_audit_tail（可选开关）        │
├──────────────────────────────────────────────────────────────┤
│ 底座依赖：rmcp 3.16.0（axum/tower、tokio、serde、schemars）      │
└──────────────────────────────────────────────────────────────┘
```

分层约束：

- Core **MUST NOT** 直接依赖 Android / Kotlin 类型；跨层只走第 14 章定义的 JNI JSON 边界。
- Host **MUST NOT** 自行拼装 JSON-RPC 报文；协议行为全部委托 Core。
- 业务工具的实现可以位于宿主侧（经 JNI 回调回 Kotlin），其**描述与参数 Schema** 仍由 Core 统一登记与对外输出。

## 4. 设计基线与来源

| 决策点 | 选择 | 来源 |
| --- | --- | --- |
| 协议栈 | 官方 rmcp 3.x，锁定 3.16.0，不自研 | [rust-sdk 仓库](https://github.com/modelcontextprotocol/rust-sdk)、[docs.rs rmcp 3.16.0](https://docs.rs/rmcp/3.16.0) |
| 协议版本 | 2026-07-28，向下兼容 2025-11-25 | [MCP 规范 2026-07-28](https://modelcontextprotocol.io/specification/2026-07-28/index) |
| 传输主路径 | Streamable HTTP 单端点 `/mcp` | [Streamable HTTP 传输规范](https://modelcontextprotocol.io/specification/2026-07-28/server) |
| MT 实测吸收的增强 | 统一信封 `{ok,data,error,nextActions}`（`structuredContent` 直放 + `content[0].text` 同构 JSON 兜底双份携带）；错误对象 `{code,message,severity,recoverable,retrySameArguments,issues[],issuesTruncated,diagnostics}`；`issues[].{path(JSON Pointer),code,message}`；`nextActions[].{tool,purpose,description,arguments}`；分页 `pagination.{hasMore,cursor}` + 不透明游标；`targetVersion` 乐观锁（陈旧 `TARGET_VERSION_MISMATCH` 回带 `currentTargetVersion`）；`workspaceId/editSessionId` 会话叠加层；每工具 `outputSchema`；凭据只存 SHA-256 摘要 + 常量时间比较 | MT-MCP 解剖 §4/§5/§6/§9（`docs/MT-MCP-解剖.md`，证据 `docs/evidence/mt-mcp/`，2026-12-20 活服务 18 组实测）；公开规范不含这些字段，属 EGM 中间件约定 |
| EGM 自创约定（MT 无此能力） | `dryRun/preview→apply` 预演通道：MT 实测未实现 `dryRun/preview/simulate`（解剖 §5.6），EGM 若需预演/试算须自行设计中间件契约，不得参照 MT | 解剖 §5.6；EGM 自设 |
| 错误模型 | JSON-RPC 标准码 + MCP 规范码 + EGM 应用码三层 | [Basic 协议 · Error Codes](https://modelcontextprotocol.io/specification/2026-07-28/basic#error-codes) |

---

## 5. 协议能力规格

### 5.1 握手与版本协商

**规范依据**：[Versioning and Compatibility](https://modelcontextprotocol.io/specification/2026-07-28/basic/versioning)、[Basic · Per-request protocol fields](https://modelcontextprotocol.io/specification/2026-07-28/basic)。

- SDK **MUST** 支持 `server/discover`（2026-07-28 能力发现）作为主握手路径；**SHOULD** 保留 `initialize` 兼容 2025-11-25 及更早客户端。
- 每个请求的 `_meta` 中，客户端 MUST 带 `io.modelcontextprotocol/protocolVersion` 与 `io.modelcontextprotocol/clientCapabilities`；服务端发现必填字段缺失时 **MUST** 以 `-32602`（Invalid params）拒绝，HTTP 下响应状态 **MUST** 为 `400 Bad Request`。
- 服务端在每个结果的 `_meta` 中 **SHOULD** 带 `io.modelcontextprotocol/serverInfo`（name/version）；EGM 默认 `serverInfo.name = "egm-server"`，版本取 Core 版本。
- 版本协商：
  - 客户端请求版本不在服务端支持集合内 → **MUST** 返回 `-32022`（`UnsupportedProtocolVersion`）。
  - 服务端 MUST 在 `server/discover` 结果的 `supportedVersions` 列出全部可接受协议版本。
- 服务端 **MUST NOT** 依赖同一连接上的历史请求推断能力/版本/身份；2026-07-28 为无状态模型，每次请求自描述（rmcp 3.x 默认无状态，factory 每请求构造 handler；共享状态用 `Clone` handle 捕获）。
- 2026-07-28 无状态路径的 HTTP 头要求（`MCP-Protocol-Version` + `Mcp-Method`，缺头 `-32020`）见 6.1。

`server/discover` 结果字段（对齐 rmcp `DiscoverResult` 与规范）：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `resultType` | string | 是 | 固定 `"complete"` |
| `supportedVersions` | string[] | 是 | 支持的协议版本列表，如 `["2026-07-28","2025-11-25"]` |
| `capabilities` | object | 是 | `ServerCapabilities`（tools/resources/prompts/completion/logging/…） |
| `instructions` | string? | 否 | 使用指引 |
| `ttlMs` | number | 是 | 发现结果可被视为新鲜的时长（毫秒）；`0` 表示不可缓存 |
| `cacheScope` | string | 是 | `private` / `shared`；跨鉴权上下文共享仅允许 `shared` |
| `_meta` | object? | 否 | 含 `io.modelcontextprotocol/serverInfo` |

### 5.2 工具（Tools）

方法：`tools/list`、`tools/call`（通知 `notifications/tools/list_changed`）。

- `tools/list` 返回工具元数据（模型见第 11 章）；每条工具 **MUST** 带 `name`（snake_case，同 server 内唯一）、`description`、`inputSchema`（JSON Schema 2020-12）。
- 工具注解 `annotations`：`readOnlyHint` / `destructiveHint` / `idempotentHint` / `openWorldHint`，按规范语义填写。
- `tools/call` 结果：
  - `content`：内容块数组（text / image / audio / resource）。
  - `structuredContent`：结构化对象；EGM 中间件 envelope（分页/错误/nextActions）放此节点（见第 8 章）。
  - `isError`：工具级失败标记（与协议级错误区分，见 5.11）。
- 工具列表变更时，服务端 **SHOULD** 推 `notifications/tools/list_changed`；无状态传输下由客户端按需重新 `tools/list`。

### 5.3 资源（Resources）

方法：`resources/list`、`resources/read`、`resources/templates/list`；订阅：`resources/subscribe` / `unsubscribe`（旧版），2026-07-28 走 `subscriptions/listen`；变更通知 `notifications/resources/updated`、`notifications/resources/list_changed`。

- SDK **MUST** 提供资源注册/列举/读取的 handler 骨架；资源 URI 必须是合法 URI scheme。
- 资源与模板的 Schema、描述、缓存提示（`_meta` 内缓存 TTL）按规范透传。
- 宿主未注册任何资源时，`resources/list` 返回空列表，**MUST NOT** 报错。

### 5.4 提示（Prompts）

方法：`prompts/list`、`prompts/get`；变更通知 `notifications/prompts/list_changed`。

- SDK **MUST** 提供 prompt 注册/列举/取模板骨架；`prompts/get` 按参数回填消息数组。
- 未注册 prompt 时同 5.3：空列表，不报错。

### 5.5 补全（Completion）

方法：`completion/complete`。

- SDK **MUST** 透传补全请求；宿主可为 resource URI / prompt 参数 / 自由文本提供补全建议。
- 结果含 `completion.values`、`total`、`hasMore`；EGM 分页字段对齐 8.2。

### 5.6 日志（Logging）

方法：`logging/setLevel`；通知 `notifications/message`。

- SDK **MUST** 支持客户端设置日志级别（`debug/info/notice/warning/error` 等规范枚举）。
- 服务端输出的日志 **SHOULD** 同时进入 Core 审计环形缓冲（7.4）；级别高于客户端设定的消息 **MUST NOT** 下发。
- 请求 `_meta.io.modelcontextprotocol/logLevel` 可逐请求覆盖级别。

### 5.7 分页与缓存提示

**规范依据**：[Pagination](https://modelcontextprotocol.io/specification/2026-07-28/basic/patterns/pagination)、[Caching](https://modelcontextprotocol.io/specification/2026-07-28/basic/patterns/caching)。

- 分页协议字段：请求带 `cursor`（不透明字符串，客户端不得解读其值）；结果带 `nextCursor`（无下一页时省略/`null`）。空串也是合法 cursor。
- EGM 中间件在协议分页之上追加工程字段（`limit` / `hasMore` / `incomplete`，见 8.2）；协议 `cursor/nextCursor` 与 EGM 字段 MUST 同时存在、语义一致。
- 缓存提示：可缓存结果 **SHOULD** 在 `_meta` 携带缓存 TTL / scope；`server/discover` 的 `ttlMs` + `cacheScope` 用于发现结果缓存。服务端 MUST 不把 `cacheScope: private` 的结果跨鉴权上下文复用。

### 5.8 进度通知与取消

- 长耗时工具：请求可在 `_meta.progressToken` 携带进度令牌；服务端 **MUST** 以 `notifications/progress` 回推 `progressToken`、`progress`（已完成）、`total`（可选）、`message`（可选）。
- 客户端取消：`notifications/cancelled`（带 `progressToken` / 可选 `reason`）；服务端收到后 **MUST** 中止对应工作并释放资源，不再向该令牌回推进度。
- SDK **MUST** 把取消信号透传给宿主侧工具回调；宿主回调 SHOULD 协同响应中断。

### 5.9 Elicitation 与 MRTR（InputRequiredResult）

**规范依据**：[Client Elicitation](https://modelcontextprotocol.io/specification/2026-07-28/client/elicitation)、[MRTR / InputRequiredResult](https://modelcontextprotocol.io/specification/2026-07-28/basic/patterns/mrtr)。

- 服务端需要用户补充信息时，可发起 `elicitation/create`（form 表单 / URL 两种模式，能力经 `ElicitationCapability` 协商）。
- MRTR 流程：`tools/call` / `prompts/get` / `resources/read` 可返回 `resultType: "input_required"` 的 `InputRequiredResult`：
  - `inputRequests`：服务端请求集合（key → sampling / elicitation / roots/list 三类之一）；
  - `inputResponses`：客户端回填结果集合（key 对应）；
  - `requestState`：服务端不透明状态，客户端**原样回显**。
- **安全约束**：`requestState` 是不可信输入——无状态服务端 MUST NOT 从中还原安全决策；需要服务端留存的状态应保存在服务端侧，`requestState` 仅作关联句柄。
- SDK MUST 限制 MRTR 往返轮次（对齐 rmcp `DEFAULT_MRTR_MAX_ROUNDS = 10`），超限即终止并返回错误，防止对端无限挂起请求。
- 客户端未声明 elicitation 能力而服务端需要 elicitation 时，MUST 返回 `-32021`（`MissingRequiredClientCapability`），`data.requiredCapabilities` 列出缺失能力。

### 5.10 Tasks（可选扩展）

**规范依据**：[Tasks extension（SEP-2663）](https://modelcontextprotocol.io/extensions/tasks/overview)。

- 扩展标识：`io.modelcontextprotocol/tasks`；默认 **OPT-OUT**（配置 `tasks.enabled = false`）。
- 启用后：`tools/call` 可返回 `resultType: "task"` 的 `CreateTaskResult`；客户端轮询 `tasks/get`，中途输入经 `tasks/update`，取消经 `tasks/cancel`。
- 任务状态机：`working` → `input_required` / `completed` / `failed` / `cancelled`；终态为 `completed/failed/cancelled`。
- SDK 提供任务句柄登记、超时与回收骨架；任务生命周期策略由宿主配置。

### 5.11 错误分级

错误分三层，SDK MUST 严格区分，不得混写：

| 层级 | 触发场景 | 载体 | 可见性 |
| --- | --- | --- | --- |
| L1 协议级 | 报文损坏、未知方法、必填能力缺失、版本不支持、header 不一致 | JSON-RPC `error`（`code/message/data`） | 对端收到错误响应 |
| L2 工具级 | 工具执行失败（业务可读错误） | `CallToolResult.isError = true` + `structuredContent` 内 EGM 错误信封 | 用户/模型可见正文 |
| L3 本地级 | SDK 内部超时、并发拒绝、宿主回调异常映射 | 宿主日志 + 审计；映射为 L2 或 L1 后对外 | 不外泄内部细节 |

- L1 下，参数/路由错误 SHOULD 用协议错误；业务失败 SHOULD 走 L2，避免把用户可读的业务报错塞进协议错误正文。
- 所有对外错误 MUST 携带可追踪标识（请求 ID / 会话 ID / 审计序号），便于 7.4 审计回溯。

---

## 6. 传输规格

### 6.1 Streamable HTTP（主路径）

- 单端点：`POST {bind.path}`，默认路径 `/mcp`；**MUST NOT** 提供旧版 SSE 双端点。
- 监听地址：默认 `127.0.0.1`；配置允许改为 `0.0.0.0`，但启用外网绑定时 SDK **SHOULD** 强制要求鉴权开启并在启动日志/状态中显式告警（见 7.1）。
- 认证：`Authorization: Bearer <token>`；缺失/无效 → HTTP `401 Unauthorized`，`WWW-Authenticate: Bearer`， body 为 L1 错误信封（见 12.7）。
- 会话：协商后的会话标识经 `Mcp-Session-Id` 头传递；重复/冲突会话头按规范拒绝（对齐 rmcp 3.16.0 对重复头的拦截）。
- **2026-07-28 无状态路径头要求**：该路径请求 MUST 带 `MCP-Protocol-Version: 2026-07-28` 与 `Mcp-Method: <method>` 两个头（`method` 与 JSON-RPC body 的 `method` 一致）；缺任一头部 → `-32020`（HeaderMismatch），HTTP `400 Bad Request`（实测证据 `evidence/egm-proto/10、11`）。body `_meta.io.modelcontextprotocol/protocolVersion` 同步携带版本。
- 响应：简单工具可开 `with_json_response(true)` 回纯 JSON；流式响应按规范 `text/event-stream`。
- 安全：明文 HTTP 仅允许 `127.0.0.1` / EasyTier 内网网段；跨网段 MUST 经 TLS 或可信组网。

### 6.2 stdio（桌面 / 测试）

- 用于 Inspector / CLI 拉起、桌面集成、自动化测试；不占网络端口。
- 启动后挂起等待 `initialize`/`server/discover` 属正常行为，不是死循环。
- stdio 模式下不启用 Bearer 鉴权与端口探测；审计日志写宿主指定通道。

### 6.3 Android 前台服务、端口选择与 EasyTier 可达

- Core `.so` 经 `cargo-ndk` + NDK 编译；宿主 AAR 内启动 `EgmServerService`（前台服务，带常驻通知）保活。
- 端口选择（MUST 先查再用）：
  1. 取配置 `bind.port`；为 `0` 时由 Core 在目标设备上探测空闲端口（绑定 `127.0.0.1:0` 后回读实际端口）。
  2. 端口 MUST 不硬编码；配置/环境变量可覆盖。
  3. 联调目标设备是手机本体时，探测在手机侧完成；经 EasyTier 暴露给开发机时，确认手机侧监听地址对 EasyTier 网卡可达。
- 对外可达：默认只绑 loopback；经 EasyTier 组网给其它设备调用时，显式配置绑定地址与访问策略（7.3）。
- 网络安全配置：宿主 `network_security_config` 仅对 localhost / 可信内网网段放行 cleartext；SDK 模板 SHOULD 给出参考配置片段。

---

## 7. 宿主层规格

### 7.1 Bearer 鉴权：生成 / 存储 / 校验

- **0.2.0 起强制 Bearer，不允许匿名**：`auth.enabled=false` 或 `auth.allowAnonymous=true` 时 `start_http()` 直接报错（`anonymous access is not allowed since EGM 0.2.0…`）；服务器装配恒 `allow_anonymous=false`，匿名分支仅保留给内部鉴权层单测。
- Token 生成：未配置静态 `auth.token`（缺省 / 空白）时，SDK 在启动前自动生成高熵 Token：`egm_` + base64url(32B 随机，无 padding)（`TokenVault::generate`）。Rust-only 场景可经 `EgmServer::token()` / `RunningServer::token()` 读取；Kotlin 侧始终在启动前用 `EgmToken.generate()` 生成 / 解析 token 并写入配置。
- 存储：Android 走 Keystore / EncryptedSharedPreferences；桌面/测试走受限权限文件或环境变量。Token **MUST NOT** 明文进日志、审计正文或 `tools/list` 输出；落盘只存 **SHA-256 摘要**，不存明文 secret；校验用**常量时间比较**（对齐 `MessageDigest.isEqual` 语义）；可维护多凭据，记录 `clientName / createdAt / lastUsedAt / expiresAt`（无 `lastIp` 字段）。
- 轮换：`auth.tokenTtlMs` 为预留字段，当前静态 token 不轮换；到期/宽限轮换未参与运行时决策。
- 校验：每个 HTTP 请求在进入业务 handler 前校验 Bearer；失败按 6.1 返回 401，`WWW-Authenticate: Bearer`（EGM 可配 realm 名）。状态 JSON **不回显** token。

### 7.2 网络接入三模式与绑定

- 网络模式互斥，默认 `loopback`，配置键 `network{mode, selectedIps}`；未提供 `network` 时由 `bind.address` 推导（`""` / `127.0.0.1` / `localhost` → loopback，`0.0.0.0` → all，其余具体 IPv4 → selected 并回灌 IPv4 校验）。`selectedIps` 仅 `selected` 允许（否则报错）；只接受严格点分十进制 IPv4 字面量，拒绝 IPv6 字面量 / 带方括号 / 主机名 / 未指定 `0.0.0.0` / 链路本地 `169.254.0.0/16` / 组播 `224.0.0.0/4` / 广播 `255.255.255.255`；`selected` 空列表退化为仅回环。`{"bind":{"address":"::1"}}`、`"::"` 在 `from_json_str` 直接报错。
- 绑定语义（纯 IPv4，0.3.0 移除 IPv6 / 双栈 / 降级分支）：
  - `loopback`：只绑 `127.0.0.1`。
  - `selected`：绑回环 `127.0.0.1` + 勾选 IPv4 IP，未勾选 IP 端口不开。
  - `all`：仅绑 `0.0.0.0` 单个 listener。
- 统一端口：所有监听共用同一端口。`port=0` 先绑首地址 `:0` 回读端口再绑其余；`port>0` 遇 `AddrInUse` 尝试 `preferred..preferred+4`。任一地址失败整组回滚并返回带 `ip:port` 的 `BindError`；多 listener 共享同一 axum Router，优雅关闭通知全部 listener。
- 实际监听地址 / 端口 MUST 回读并暴露给宿主（`egm_server_status` 与 Host 门面均可查）：status JSON 含 `addrs`（全部实际绑定地址串，仅 IPv4 `ip:port`；loopback 恰为 `["127.0.0.1:P"]`，all 恰为 `["0.0.0.0:P"]`，selected 为 `127.0.0.1:P` + 勾选 IPv4）、`mode`、`path`、`addr`（首地址主 IP）、`port`（统一实际端口）、`endpoint`（兼容旧格式）；不回显 token。
- stdio / worker 模式跳过端口逻辑。

### 7.3 访问策略（Host / 路径 / Origin 白名单）

- `access.whitelistPaths`：允许访问的端点路径白名单；默认仅 `/mcp`。
- `access.allowedOrigins`：跨域 Origin 白名单；非空时校验 `Origin` 头，不匹配拒绝；空 = 不校验。
- Host 白名单：`loopback` / `selected` 模式下 = 实际绑定 IPv4 + `localhost`，由 `AccessPolicy::evaluate_host` 在**鉴权层之前**校验（坏 Host 返回 403，防 DNS rebinding），同时传给 rmcp `StreamableHttpServerConfig::with_allowed_hosts`；`all` 模式显式 `disable_allowed_hosts()` 且 `allowed_hosts` 留空（需显式开启 + 强制 token + 可选 Origin 白名单；风险见 `docs/NETWORK-ACCESS.md`）。
- 顶层请求顺序：**policy（Host / 路径 / Origin）→ auth → concurrency → rmcp service**；默认策略 MUST 拒绝未显式放行的来源。

### 7.4 审计环形日志

- 双缓冲：Core 侧环形缓冲（Rust）与宿主侧镜像（Kotlin），条目结构一致。
- 条目字段：`seq`（单调递增）、`ts`（ISO-8601）、`sessionId`、`requestId`、`method`、`clientInfo`、`result`（ok/error）、`egmCode`（应用码，可选）、`latencyMs`、`detail`（脱敏后）。
- 容量：`audit.ringSize`（默认 1024 条），满则覆盖最旧条目；级别 `audit.level` 过滤。
- 敏感信息（Token、凭据、大体积正文）MUST 脱敏后入审计；审计条目本身可经 `egm_audit_tail` 读取（9.2）。

### 7.5 会话与并发

- `session.maxConcurrent`（默认 16）：并发在途请求上限；超限拒绝并返回 L3→L1/L2 错误（`UNAVAILABLE` / 并发拒绝）。
- `session.idleTimeoutMs`（默认 300000 = 5 分钟）：空闲会话回收；无状态传输下会话句柄仅用于关联与限流。
- 同一请求 ID 不得在途重复；SDK 按 JSON-RPC 规范拒绝 ID 冲突。
- 宿主回调（JNI 回 Kotlin）的并发规则见第 14 章：回调在 Core 工作线程触发，宿主实现 MUST 线程安全。

### 7.6 优雅关闭

- 关闭流程：停止接新请求 → 等待在途请求完成（带 `shutdownTimeoutMs` 上限）→ 取消未完成任务/进度令牌 → 释放会话与监听端口 →  flush 审计缓冲。
- 超时未完成的请求 MUST 被取消并记录；端口 MUST 释放，避免重启占用。
- Android 前台服务解绑/进程退出时走同一流程；JNI 桥在关闭后 MUST 不再回调宿主。

---

## 8. 中间件规格（EGM 协议增强层）

> 本章字段是 EGM 自有约定，**不属于** MCP 2026-07-28 规范；与客户端 SDK 的契约以本章为准。信封/错误/分页/乐观锁/nextActions 命名对齐 MT 解剖实测（§4/§5），`preview→apply` 为 EGM 自创（§8.4）。

### 8.1 JSON Schema 工具参数生成 / 校验

- 工具入参 Schema 由 Core 统一生成（rmcp `schemars`  derive）；字段注释进入 Schema 描述。
- `tools/call` 进入宿主回调前，中间件 **MUST** 按 `inputSchema` 校验参数：类型、必填、枚举、范围/格式；校验失败走 L2 错误信封（8.5），`issues[].path` 定位到出错字段。
- 输出 Schema（`outputSchema`）可选；声明后对 `structuredContent` 做校验，不一致记警告并按配置拒绝。
- Schema 方言默认 JSON Schema 2020-12；无 `$schema` 字段时按此方言解释。

### 8.2 分页约定（cursor / hasMore / incomplete / nextActions）

请求 envelope（工具入参内可出现）：

| 字段 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `cursor` | string | 省略 | 上一页返回的不透明游标；首页省略 |
| `limit` | number | `middleware.paginationDefaultLimit`（默认 50） | 本页期望条数；服务端可截断 |

结果 envelope（`structuredContent.pagination`）：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `items` | array | 本页条目 |
| `cursor` | string? | 下一页游标（协议 `nextCursor` 同源）；无下一页省略 |
| `hasMore` | boolean | 是否还有下一页 |
| `incomplete` | boolean | 是否存在未完成/未覆盖的范围（如检索未扫完全部目标）；为真时不得视为“已查完” |
| `limit` | number | 本页实际采用的上限 |

约束（对齐 MT 实测分页，解剖 §5.2）：

- `hasMore = true` 时 MUST 带 `cursor`；`hasMore = false` 时 MUST NOT 再给可翻页游标。
- `incomplete = true` 的结果 MUST 在 `message`/`nextActions` 说明未覆盖原因（如未检索的目标列表）。
- 客户端 MUST 原样回传 `cursor`，不得解读或改写其值。
- **参数冻结约定**：翻页续跑时，除 `cursor` 外的查询条件（路径、过滤、`limit` 等）MUST 与首页保持不变；游标已冻结这些参数，改动条件 MUST 重新首页查询。
- `tools/list` 本身不强制分页；列表类业务工具才走本约定。

### 8.3 乐观锁（targetVersion 改动检测）

- 读取类工具结果 MUST 可携带 `targetVersion`（版本号/ETag/哈希，字符串不透明）。
- 写回类工具入参 MUST 接受 `targetVersion`；服务端比对：
  - 一致 → 执行写操作；
  - 不一致/过期 → 返回 L2 错误 `TARGET_VERSION_MISMATCH`，诊断里回带 `currentTargetVersion`（当前实际版本），提示重读后再改；MUST NOT 强制覆盖。
- 版本与会话/目标绑定：同一 `workspaceId + editSessionId + locator` 下版本有效；跨目标不复用（对齐 MT 解剖 §5.3）。
- 配套约定：先读后写；覆盖类操作默认 `overwrite = false`；批量替换先 `preview` 再 `apply`（8.4）。

### 8.4 dryRun / preview → apply（EGM 自创，MT 无此能力）

> **事实纠偏**：MT MCP 实测未实现 `dryRun` / `preview` / `simulate` 标志（解剖 §5.6，dex 内 `preview` 仅属 web-manager 静态资源）。本节契约是 **EGM 自设中间件约定**，不得标注为借鉴 MT。

- 写操作工具入参接受 `mode`：`"preview"`（默认，不落盘）/ `"apply"`（落盘）。
- `preview` 结果 MUST 返回将要发生的变更摘要（diff / 条目清单 / 影响范围），不产生实际写入。
- `apply` 才执行落盘；`apply` 失败即停，逐项核对，不得静默继续。
- 是否强制默认 preview 由 `middleware.previewDefault`（默认 `true`）控制；只读工具 SHOULD 忽略该字段。

### 8.5 统一结果信封与错误结构

**顶层信封**（对齐 MT 实测，解剖 §5.4/§8）：工具结果统一为 `{ok, data, error, nextActions}`：

```json
{
  "ok": false,
  "data": null,
  "error": {
    "code": "INVALID_ARGUMENT",
    "message": "Correct the reported issues and retry.",
    "severity": "warning",
    "recoverable": true,
    "retrySameArguments": false,
    "issues": [
      { "path": "/query", "code": "missing", "message": "Required field." }
    ],
    "issuesTruncated": false,
    "diagnostics": null
  },
  "nextActions": []
}
```

**双份携带**：该信封 MUST 同时出现在两处——`structuredContent` 直放结构化对象（直读）；`content[0].text` 放同构 JSON 字符串（纯文本兜底，老客户端/日志可读）。两处 MUST 同构一致。

顶层字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `ok` | boolean | 业务是否成功；成功 `true`（`data` 有值、`error:null`），失败 `false`（`data:null`、`error` 有值） |
| `data` | object \| null | 成功结果；分页/条目等业务数据放此节点 |
| `error` | object \| null | 失败错误对象（下表）；成功时为 `null` |
| `nextActions` | object[] | 后续建议（8.6）；无动作为空数组 |

错误对象字段：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `code` | string | 是 | EGM 应用错误码（13.3），大写下划线 |
| `message` | string | 是 | 人类可读摘要，可直接展示给用户/模型 |
| `severity` | enum | 是 | `info`（提示）/ `warning`（可纠正拒绝）/ `fatal`（阻塞性失败） |
| `recoverable` | boolean | 是 | 是否存在纠正路径；**不等于**可原样重试 |
| `retrySameArguments` | boolean | 是 | 客户端是否可用**完全相同参数**重试；`false` 时 MUST NOT 原样重试 |
| `issues` | object[] | 否 | 字段级问题列表，一次聚合全部问题 |
| `issues[].path` | string | 是 | JSON Pointer 定位出错字段（相对工具参数，根 `""`，数组下标从 0），如 `/items/2/name` |
| `issues[].code` | enum | 是 | `missing` / `unknown_field` / `duplicate_field` / `type` / `enum` / `range` / `format` / `conflict` |
| `issues[].message` | string | 是 | 字段级要求说明 |
| `issuesTruncated` | boolean | 是 | 问题条数/字符数是否触顶截断（见 10 章配额） |
| `diagnostics` | object \| null | 否 | 编辑/冲突现场诊断（下表）；无现场为 `null` |

`diagnostics` 字段（编辑类失败回写，对齐 MT 解剖 §5.5）：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `workspaceId` | string? | 工作区标识 |
| `editSessionId` | string? | 编辑会话标识 |
| `locator` | object? | 条目定位符 |
| `currentTargetVersion` | string? | 冲突时当前实际版本 |
| `conflictingEditIndex` | number? | 冲突对应编辑下标（0 基） |
| `failedEditIndex` | number? | 运行期失败绑定的编辑下标；参数错误/版本陈旧/编译失败为 null |
| `failures[]` | object[]? | 逐项失败明细：`{locator, className, errorCode, message, line, column}` |
| `changed` | boolean? | 失败后目标状态是否已被改动；`null` 表示状态未知（重试前须先检查） |

约束：

- `issues[]` **MUST NOT** 回显输入值；条数/字符数触顶时置 `issuesTruncated = true`（配额见第 10 章）。
- `code = "TARGET_VERSION_MISMATCH"` 时 MUST 在 `diagnostics.currentTargetVersion` 带最新版本，且 `retrySameArguments = false`（必须重读）。
- 鉴权/策略拒绝类错误映射 `PERMISSION_DENIED`；找不到对象映射 `NOT_FOUND`；并发/过载映射 `UNAVAILABLE`。

### 8.6 nextActions 建议参数透传

- 结果或错误的顶层信封都可带 `nextActions`：服务端建议的后续调用（对齐 MT 解剖 §5.1）。

```json
{
  "nextActions": [
    {
      "tool": "example_read",
      "purpose": "retry",
      "description": "重读最新版本后再写",
      "arguments": { "path": "a.txt" }
    }
  ]
}
```

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `tool` | string | 建议调用的工具名 |
| `purpose` | enum | `continue`（继续翻页/续跑）/ `retry`（纠正后重试）/ `restart`（替换此前全部结果，重新查询） |
| `description` | string? | 人类可读动作说明 |
| `arguments` | object | 建议入参，携带完整续跑参数（含不透明 cursor / 版本号）；客户端原样复制、不改查询条件；仍须过 Schema 校验 |

- 中间件 MUST 原样透传 `nextActions`，不做裁剪；客户端可自主决定是否采纳。
- `nextActions` 引用的工具 MUST 已在 `tools/list` 登记（元工具除外）。
- 无动作时 MUST 为空数组，不得省略为 `null`。

---

## 9. 内置元工具（仅 2 个，可选开关）

> 除本章两个元工具外，SDK **MUST NOT** 内置任何业务工具。

### 9.1 `egm_server_status`

- 用途：返回服务端运行状态，供客户端/宿主健康检查。
- 开关：`metaTools.statusEnabled`（默认 `true`）。
- 输出（`structuredContent.status`）：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `serverInfo` | object | `{ name, version }` |
| `protocolVersions` | string[] | 支持的协议版本 |
| `transport` | string | `streamable-http` / `stdio` / `worker` |
| `endpoint` | string? | 实际监听地址（stdio 省略） |
| `capabilities` | object | 已启用能力 |
| `uptimeMs` | number | 运行时长 |
| `concurrentRequests` | number | 当前在途请求数 |
| `config` | object | 非敏感配置摘要（不含 Token） |

### 9.2 `egm_audit_tail`

- 用途：读取审计环形缓冲最近条目（分页，字段对齐 8.2）。
- 开关：`metaTools.auditTailEnabled`（默认 `true`）。
- 入参：`cursor`、`limit`（默认 20，上限 200，对齐实测 `evidence/egm-proto/12`）、`level`（可选过滤）。
- 安全：返回条目 MUST 已脱敏；不返回 Token / 凭据 / 大正文。
- 该工具本身的调用 MUST 写审计。

---

## 10. 配置项表

> 命名 Token 化：Rust 配置键、Kotlin 门面参数、环境变量、JSON 字段使用同一名字。环境变量前缀 `EGM_`，大写下划线（如 `EGM_BIND_PORT`）。

| 配置键 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `transport` | enum | `streamable-http` | `streamable-http` / `stdio` 已接线；`worker` 变体**预留未生效** |
| `server.name` | string | `egm-server` | `serverInfo.name` |
| `server.version` | string | Core 版本 | `serverInfo.version` |
| `server.instructions` | string? | 省略 | 服务端使用指引 |
| `bind.address` | string | `127.0.0.1` | 监听地址（兼容旧配置）；未提供 `network` 时由该地址推导网络模式：`""` / `127.0.0.1` / `localhost` → loopback，`0.0.0.0` → all，其余 → selected 并回灌 IPv4 校验；IPv6 字面量 / `"::"` 直接报错 |
| `bind.port` | number | `0` | `0` = 自动选空闲端口；多地址统一同一端口 |
| `bind.path` | string | `/mcp` | HTTP 端点路径 |
| `network.mode` | enum | `loopback` | `loopback` / `selected` / `all`；互斥，纯 IPv4，详见 7.2 |
| `network.selectedIps` | string[] | `[]` | 仅 `selected` 模式允许；勾选 IPv4 字面量（去重）；空列表退化为仅回环；拒绝 IPv6 / 方括号 / 主机名 / 未指定 / 链路本地 / 组播 / 广播 |
| `auth.enabled` | boolean | `true` | 是否启用 Bearer 校验；**0.2.0 起 `false` 启动即报错**（不允许匿名） |
| `auth.token` | string? | 省略 | 静态 Token；省略 / 空白则启动自动生成 `egm_`+base64url(32B) |
| `auth.tokenTtlMs` | number? | 省略 | **预留未生效**：当前静态 token 不轮换 |
| `auth.gracePeriodMs` | number | `60000` | 旧 Token 宽限时长（预留未生效） |
| `auth.allowAnonymous` | boolean | `false` | **0.2.0 起 `true` 启动即报错**：匿名访问被禁止，不再作为可选开关 |
| `auth.storage` | enum | `keystore` | **预留未生效**：`keystore` / `file` / `env` 选择器当前不解析、不接线 |
| `access.whitelistPaths` | string[] | `["/mcp"]` | 路径白名单 |
| `access.allowedOrigins` | string[] | `[]` | Origin 白名单；空=不校验 |
| `access.allowedHosts` | string[] | 自动 | Host 白名单：loopback/selected 为实际绑定 IP + `localhost`；`all` 模式留空（关闭 Host 校验） |
| `audit.enabled` | boolean | `true` | **已接线**：`false` 时 `record` 直接丢弃，不写环形缓冲 / 落盘；401 / 403 拒绝路径仍不入审计 |
| `audit.ringSize` | number | `1024` | 环形条目容量 |
| `audit.level` | enum | `info` | **预留未生效**：`debug/info/notice/warning/error` 级别过滤当前不解析 |
| `session.maxConcurrent` | number | `16` | 并发在途上限 |
| `session.idleTimeoutMs` | number | `300000` | **预留未生效**：已解析，未参与空闲会话回收 |
| `session.shutdownTimeoutMs` | number | `10000` | **预留未生效**：已解析，未参与优雅关闭等待 |
| `middleware.paginationDefaultLimit` | number | `50` | 分页默认上限 |
| `middleware.optimisticLock` | boolean | `true` | 启用 targetVersion 校验 |
| `middleware.previewDefault` | boolean | `true` | 写操作默认 preview |
| `middleware.schemaValidation` | boolean | `true` | 入参 Schema 校验 |
| `quota.maxRequestBodyBytes` | number | 预留 | **预留未接线**；当前请求体上限由 rmcp 3.16 默认 `max_request_body_bytes = 4 MiB` 决定（超限 413），EGM 侧暂不可配 |
| `quota.maxBatchResponseBytes` | number | `4194304`（4 MiB） | **预留未生效**：批量响应预算当前不强制 |
| `quota.maxIssues` | number | `32` | 单错误 `issues[]` 条数上限（已接线） |
| `quota.maxIssuesCodepoints` | number | `16384` | issues minified JSON 码点上限（已接线） |
| `quota.maxJsonDepth` | number | `64` | **预留未生效**：请求 JSON 嵌套深度上限当前不校验 |
| `quota.maxArrayItems` | number | `64` | **预留未生效**：单数组项数上限当前不校验 |
| `quota.maxJsonValues` | number | `65536` | **预留未生效**：JSON 值总数上限当前不校验 |
| `quota.maxNumberChars` | number | `128` | **预留未生效**：数字字面长度上限当前不校验 |
| `metaTools.statusEnabled` | boolean | `true` | 启用 `egm_server_status` |
| `metaTools.auditTailEnabled` | boolean | `true` | 启用 `egm_audit_tail` |
| `tasks.enabled` | boolean | `false` | Tasks 扩展开关 |
| `elicitation.enabled` | boolean | `true` | 允许发起 elicitation |
| `android.foregroundService` | boolean | `true` | **范围外 / 预留未生效**：前台保活由宿主 App 或专门项目负责，SDK 不内置 |
| `android.notificationChannel` | string? | 省略 | **范围外 / 预留未生效**：通知渠道随前台服务一并由宿主实现 |

> **注脚（2026-12-20 复核）**：上表标注「预留未生效」的键在 `EgmConfig` 解析层被忽略或仅落字段、未参与运行时决策；未知配置字段默认忽略。当前已接线的配额仅 `quota.maxIssues` / `quota.maxIssuesCodepoints`。枚举预留项（`Transport::Worker`、Policy/Auth/ServerStart/Shutdown 状态枚举等）见 `docs/CORE-API.md` 实现状态说明；审计落盘失败当前被忽略、不回传错误；401 / 403 拒绝路径不写审计。

---

## 11. 工具元数据模型

`tools/list` 单条工具对象（wire 形态，camelCase 对齐 MCP 输出；Rust/Kotlin 内部字段 snake_case）：

```json
{
  "name": "example_tool",
  "title": "示例工具",
  "description": "工具行为说明；只读/破坏性等语义写清",
  "annotations": {
    "readOnlyHint": true,
    "destructiveHint": false,
    "idempotentHint": true,
    "openWorldHint": false
  },
  "inputSchema": {
    "type": "object",
    "properties": {
      "query": { "type": "string", "description": "检索关键词" }
    },
    "required": ["query"]
  },
  "outputSchema": {
    "type": "object",
    "additionalProperties": false,
    "properties": {
      "ok": { "type": "boolean" },
      "data": { "type": ["object", "null"] },
      "error": { "type": ["object", "null"] },
      "nextActions": { "type": "array" }
    }
  },
  "middleware": {
    "pagination": true,
    "optimisticLock": { "versionField": "targetVersion" },
    "preview": { "modes": ["preview", "apply"] },
    "audit": true
  },
  "nextActions": []
}
```

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `name` | string | 是 | snake_case，同 server 内唯一；跨 server 聚合由调用方加前缀 |
| `title` | string? | 否 | 展示名 |
| `description` | string | 是 | 行为与副作用说明；模型据此判断是否调用 |
| `annotations` | object? | 否 | 规范工具注解 |
| `inputSchema` | object | 是 | 入参 JSON Schema 2020-12 |
| `outputSchema` | object? | 否 | 出参结构化 Schema。参考 MT 实测：89/89 工具均带 `outputSchema`，且 `additionalProperties:false` 闭包属性（解剖 §4.3）；EGM 工具 SHOULD 声明 outputSchema 描述 8.5 信封 `{ok,data,error,nextActions}` |
| `middleware` | object? | 否 | 中间件能力声明（分页/乐观锁/preview/审计） |
| `middleware.pagination` | boolean | 否 | 是否分页工具 |
| `middleware.optimisticLock` | object? | 否 | 乐观锁配置；`versionField` 默认 `targetVersion` |
| `middleware.preview.modes` | string[] | 否 | 支持的模式：`preview` / `apply` |
| `middleware.audit` | boolean | 否 | 是否对该工具调用写审计（默认 true） |
| `nextActions` | object[]? | 否 | 静态建议动作（同 8.6 结构） |

---

## 12. JSON-RPC 示例

### 12.1 握手：`server/discover` 请求 → 响应

请求头（2026-07-28 无状态路径必填，见 6.1）：`MCP-Protocol-Version: 2026-07-28`、`Mcp-Method: server/discover`；缺任一头部 → `-32020` / HTTP 400（证据 `evidence/egm-proto/11`）。

请求：

```json
{
  "jsonrpc": "2.0",
  "id": "req-1",
  "method": "server/discover",
  "params": {
    "_meta": {
      "io.modelcontextprotocol/protocolVersion": "2026-07-28",
      "io.modelcontextprotocol/clientInfo": { "name": "egm-client", "version": "0.1.0" },
      "io.modelcontextprotocol/clientCapabilities": { "tools": {} }
    }
  }
}
```

响应（对齐实测 `evidence/egm-proto/10`：`ttlMs:0`、`cacheScope:"private"`）：

```json
{
  "jsonrpc": "2.0",
  "id": "req-1",
  "result": {
    "resultType": "complete",
    "supportedVersions": ["2024-11-05", "2025-03-26", "2025-06-18", "2025-11-25", "2026-07-28"],
    "capabilities": { "tools": {} },
    "ttlMs": 0,
    "cacheScope": "private",
    "_meta": {
      "io.modelcontextprotocol/serverInfo": { "name": "egm-demo-server", "version": "0.3.0" }
    }
  }
}
```

兼容路径：旧客户端发 `initialize`（2025-11-25 握手），请求与响应形如：

```json
// 请求
{
  "jsonrpc": "2.0",
  "id": "req-1-legacy",
  "method": "initialize",
  "params": {
    "protocolVersion": "2025-11-25",
    "capabilities": { "tools": {} },
    "clientInfo": { "name": "egm-client", "version": "0.1.0" }
  }
}
```

```json
// 响应
{
  "jsonrpc": "2.0",
  "id": "req-1-legacy",
  "result": {
    "protocolVersion": "2025-11-25",
    "capabilities": { "tools": { "listChanged": true }, "logging": {} },
    "serverInfo": { "name": "egm-server", "version": "0.3.0" },
    "instructions": "EGM 服务端 SDK；仅提供协议与宿主能力，业务工具由宿主注册。"
  }
}
```

### 12.2 `tools/list` 响应（含一个注册工具 + 元工具）

```json
{
  "jsonrpc": "2.0",
  "id": "req-2",
  "result": {
    "resultType": "complete",
    "ttlMs": 0,
    "cacheScope": "public",
    "tools": [
      {
        "name": "example_query",
        "description": "按关键词检索（示例业务工具，由宿主注册）",
        "annotations": { "readOnlyHint": true, "destructiveHint": false, "idempotentHint": true, "openWorldHint": false },
        "inputSchema": {
          "type": "object",
          "properties": {
            "query": { "type": "string" },
            "cursor": { "type": "string" },
            "limit": { "type": "number", "default": 50 }
          },
          "required": ["query"]
        },
        "middleware": { "pagination": true, "audit": true }
      },
      {
        "name": "egm_server_status",
        "description": "返回 EGM 服务端运行状态",
        "annotations": { "readOnlyHint": true },
        "inputSchema": { "type": "object", "properties": {} }
      }
    ]
  }
}
```

### 12.3 `tools/call` 成功响应（分页结果）

请求：

```json
{
  "jsonrpc": "2.0",
  "id": "req-3",
  "method": "tools/call",
  "params": {
    "name": "example_query",
    "arguments": { "query": "demo", "limit": 20 }
  }
}
```

响应（`structuredContent` 直放信封；`content[0].text` 为同构 JSON 字符串兜底）：

```json
{
  "jsonrpc": "2.0",
  "id": "req-3",
  "result": {
    "resultType": "complete",
    "content": [{ "type": "text", "text": "{\"ok\":true,\"data\":{\"pagination\":{\"items\":[{\"id\":1,\"title\":\"demo 条目\"}],\"cursor\":\"eyJsYXN0IjoiMSJ9\",\"hasMore\":true,\"incomplete\":false,\"limit\":20}},\"error\":null,\"nextActions\":[{\"tool\":\"example_query\",\"purpose\":\"continue\",\"description\":\"加载下一页\",\"arguments\":{\"query\":\"demo\",\"cursor\":\"eyJsYXN0IjoiMSJ9\",\"limit\":20}}]}" }],
    "structuredContent": {
      "ok": true,
      "data": {
        "pagination": {
          "items": [{ "id": 1, "title": "demo 条目" }],
          "cursor": "eyJsYXN0IjoiMSJ9",
          "hasMore": true,
          "incomplete": false,
          "limit": 20
        }
      },
      "error": null,
      "nextActions": [
        { "tool": "example_query", "purpose": "continue", "description": "加载下一页", "arguments": { "query": "demo", "cursor": "eyJsYXN0IjoiMSJ9", "limit": 20 } }
      ]
    },
    "isError": false
  }
}
```

### 12.4 `tools/call` 工具级错误（L2，参数校验失败）

```json
{
  "jsonrpc": "2.0",
  "id": "req-4",
  "result": {
    "resultType": "complete",
    "content": [{ "type": "text", "text": "{\"ok\":false,\"data\":null,\"error\":{\"code\":\"INVALID_ARGUMENT\",\"message\":\"Correct the reported issues and retry.\",\"severity\":\"warning\",\"recoverable\":true,\"retrySameArguments\":false,\"issues\":[{\"path\":\"/query\",\"code\":\"missing\",\"message\":\"Required field.\"}],\"issuesTruncated\":false,\"diagnostics\":null},\"nextActions\":[]}" }],
    "structuredContent": {
      "ok": false,
      "data": null,
      "error": {
        "code": "INVALID_ARGUMENT",
        "message": "Correct the reported issues and retry.",
        "severity": "warning",
        "recoverable": true,
        "retrySameArguments": false,
        "issues": [
          { "path": "/query", "code": "missing", "message": "Required field." }
        ],
        "issuesTruncated": false,
        "diagnostics": null
      },
      "nextActions": []
    },
    "isError": true
  }
}
```

### 12.5 `tools/call` 乐观锁冲突（L2）

```json
{
  "jsonrpc": "2.0",
  "id": "req-5",
  "result": {
    "resultType": "complete",
    "content": [{ "type": "text", "text": "{\"ok\":false,\"data\":null,\"error\":{\"code\":\"TARGET_VERSION_MISMATCH\",\"message\":\"目标版本已过期\",\"severity\":\"fatal\",\"recoverable\":true,\"retrySameArguments\":false,\"issues\":[],\"issuesTruncated\":false,\"diagnostics\":{\"currentTargetVersion\":\"rev-0008\"}},\"nextActions\":[{\"tool\":\"example_read\",\"purpose\":\"retry\",\"description\":\"重读最新版本后再写\",\"arguments\":{\"path\":\"a.txt\"}}]}" }],
    "structuredContent": {
      "ok": false,
      "data": null,
      "error": {
        "code": "TARGET_VERSION_MISMATCH",
        "message": "目标版本已过期",
        "severity": "fatal",
        "recoverable": true,
        "retrySameArguments": false,
        "issues": [],
        "issuesTruncated": false,
        "diagnostics": { "currentTargetVersion": "rev-0008" }
      },
      "nextActions": [
        { "tool": "example_read", "purpose": "retry", "description": "重读最新版本后再写", "arguments": { "path": "a.txt" } }
      ]
    },
    "isError": true
  }
}
```

### 12.6 协议级错误（L1，未知方法）

```json
{
  "jsonrpc": "2.0",
  "id": "req-6",
  "error": {
    "code": -32601,
    "message": "Method not found",
    "data": { "method": "bogus/method" }
  }
}
```

### 12.7 HTTP 401（鉴权失败）

请求头：`Authorization: Bearer <invalid-or-missing>`

响应：HTTP `401 Unauthorized`，`WWW-Authenticate: Bearer`

```json
{
  "jsonrpc": "2.0",
  "id": "req-7",
  "error": {
    "code": 10001,
    "message": "Unauthorized: missing or invalid Bearer token",
    "data": { "egmCode": "PERMISSION_DENIED", "reason": "token_rejected" }
  }
}
```

> `10001` 为 EGM 自取的应用错误码：规范保留 `-32768..-32000` 区间给协议/规范使用，应用码 SHOULD 落在区间之外（正整数空间可用）；字符串语义码统一放 `data.egmCode`（见 13.3）。

---

## 13. 错误码表

### 13.1 JSON-RPC 标准码（L1，MUST 按规范语义使用）

| code | 名称 | 触发 |
| --- | --- | --- |
| `-32700` | Parse error | 请求报文不是合法 JSON |
| `-32600` | Invalid Request | 报文不是合法 JSON-RPC 请求 |
| `-32601` | Method not found | 方法未注册/不支持 |
| `-32602` | Invalid params | 参数缺失/类型错误/必填 `_meta` 缺失 |
| `-32603` | Internal error | SDK 内部未归类错误 |

### 13.2 MCP 规范码（L1，2026-07-28 定义）

| code | 名称 | 触发 |
| --- | --- | --- |
| `-32020` | HeaderMismatch | 会话/协议头与上下文不一致；2026-07-28 无状态路径缺 `MCP-Protocol-Version` / `Mcp-Method` 头即按此码拒绝（HTTP 400，证据 `evidence/egm-proto/11`） |
| `-32021` | MissingRequiredClientCapability | 所需客户端能力未声明；`data.requiredCapabilities` 列出 |
| `-32022` | UnsupportedProtocolVersion | 协议版本不在支持集合 |

> 规范保留 `-32020..-32099` 仅给规范使用；EGM **MUST NOT** 在该区间自定义码。旧版 `-32002`（资源未找到）、`-32042`（URL elicitation required）仅做兼容接收，不得主动发出。

### 13.3 EGM 应用码（L2，`structuredContent.error.code` / `data.egmCode`）

| code | HTTP 映射 | 可重试（相同参数） | 说明 |
| --- | --- | --- | --- |
| `INVALID_ARGUMENT` | 400 | 否 | 参数缺失/类型/校验失败，`issues[].path` 定位 |
| `NOT_FOUND` | 404 | 否 | 目标对象/资源不存在 |
| `PERMISSION_DENIED` | 403 | 否 | 鉴权失败/策略拒绝/匿名访问被拒 |
| `CONFLICT` | 409 | 否 | 一般状态冲突（非版本类） |
| `TARGET_VERSION_MISMATCH` | 409 | 否 | targetVersion 陈旧；`diagnostics.currentTargetVersion` 回带当前版本，须重读后再写。别名 `VERSION_CONFLICT`（旧名，兼容接收，不主动发出） |
| `TIMEOUT` | 504 | 是 | 操作超时，可谨慎重试 |
| `UNAVAILABLE` | 503 | 是 | 并发上限/过载/依赖暂不可用 |
| `RATE_LIMITED` | 429 | 是 | 触发限流；退避后重试 |
| `INTERNAL` | 500 | 否 | 宿主回调异常/内部错误；细节入审计不外泄 |

约束：

- `retrySameArguments = false` 时客户端 MUST NOT 原样重试（对齐 MT 实测约定）。
- 应用码为大写下划线字符串；同名语义在客户端 SDK 错误映射表中一一对应。
- 传输层拒绝（如 401）在 L1 `error.code` 用正整数应用码（`10001` 起，避开 `-32768..-32000` 保留区），字符串语义码放 `data.egmCode`，与上表一一对应。

---

## 14. JNI / AAR 桥边界设计建议

### 14.1 边界原则

- 跨边界 **MUST NOT** 传递 Kotlin/Java 对象、Rust 结构体或指针；唯一交换形式为 **UTF-8 JSON 字符串**（`const char*` + 长度，Rust 侧复制为 `String`）。
- Core 不链接 Android 框架库；宿主能力（存储、UI、回调）通过注册表注入。
- 不透明句柄：服务端实例、工具注册、回调句柄均以整数/字符串 ID 跨边界，Core 侧查表。

### 14.2 双向调用形态

```
Kotlin 宿主                         Rust Core
    │  registerTool(jsonDescriptor) ──▶│ 登记工具元数据（Schema/注解/中间件声明）
    │◀────────── callToolCallback(json) │  tools/call 时 Core 经回调表调用宿主实现
    │  ◀── jsonResult / jsonError ────│ 宿主回 JSON 字符串，Core 封装 CallToolResult
    │  startServer(jsonConfig) ───────▶│ 起传输/会话/审计
    │◀──────────── status(json) ────────│ 状态查询回 JSON
```

- **注册方向**：宿主在启动前把业务工具描述（第 11 章模型，JSON）注册进 Core；Core 统一对外 `tools/list`。
- **回调方向**：Core 收到 `tools/call` → 按工具名查宿主回调 → JNI 跳板在 Core 工作线程调用 Kotlin 实现 → 回传 JSON 结果/错误信封。
- 线程规则：回调可能在 Rust tokio 工作线程触发；宿主实现 MUST 线程安全，需要切主线程的逻辑由宿主自行派发；JNI 回调前后按规则附着/分离 JVM 线程。

### 14.3 错误与异常映射

- Kotlin 侧异常 MUST 捕获并序列化为 L2 错误 JSON（`INTERNAL` 或宿主指定码）回传；异常不得跨边界逃逸为 JNI crash。
- JSON 解析失败 / 句柄未知 / 回调超时 → Core 映射 `UNAVAILABLE` / `INTERNAL` 并写审计。
- 回调超时阈值可配（默认与 `session.shutdownTimeoutMs` 协同）。

### 14.4 可选路线

- **路线 A（推荐）**：Core 持有注册表，宿主工具经 JNI 回调；纯 Rust 内置工具（元工具）直接在 Core 实现。
- **路线 B**：全部工具编译进 Core（无宿主回调），AAR 仅做启动/配置；适用于工具集合固定的场景。
- 路线选择在 M3 里程碑前定档；桥接 API 先按路线 A 抽象，保持路线 B 可降级。

---

## 15. 能力矩阵（Server 提供 vs Client 调用）

> 配对客户端文档：客户端主动调用 / 提供的方向见右列；✅ 已接线，◐ 受限 / 部分接线，☐ 未实现（能力位或流程未接线），🟡 可选扩展，➖ 不适用。实现状态与 `docs/CORE-API.md` §8 对齐。

| 能力 | 方法 / 通知 | EGM Server | EGM Client | 备注 |
| --- | --- | --- | --- | --- |
| 能力发现 | `server/discover` | ✅ 提供 | ✅ 调用 | 2026-07-28 主路径 |
| 握手兼容 | `initialize` | ✅ 兼容 | ✅ 调用 | 面向 2025-11-25 及更早 |
| 工具列举 | `tools/list` | ✅ 提供 | ✅ 调用 | 含元工具 |
| 工具调用 | `tools/call` | ✅ 提供 | ✅ 调用 | 成功 / L2 错误 / MRTR |
| 工具列表变更 | `notifications/tools/list_changed` | ☐ 未实现 | ☐ 接收 | 推送事件未接线；工具描述变更需重启生效；见 CORE-API §8 |
| 资源列举 | `resources/list` | ✅ 骨架 | ✅ 调用 | 未注册为空列表 |
| 资源读取 | `resources/read` | ✅ 骨架 | ✅ 调用 |  |
| 资源模板 | `resources/templates/list` | ✅ 骨架 | ✅ 调用 |  |
| 资源订阅 | `resources/subscribe` / `subscriptions/listen` | ☐ 未实现 | ☐ 调用 | 注册表无订阅模型；见 CORE-API §8 |
| 资源更新通知 | `notifications/resources/updated` / `list_changed` | ☐ 未实现 | ☐ 接收 | 推送事件未接线；见 CORE-API §8 |
| 提示列举 | `prompts/list` | ✅ 骨架 | ✅ 调用 |  |
| 提示获取 | `prompts/get` | ✅ 骨架 | ✅ 调用 | 可走 MRTR |
| 补全 | `completion/complete` | ✅ 透传 | ✅ 调用 |  |
| 日志级别 | `logging/setLevel` | ◐ 受限 | ☐ 下发 | SEP-2577 deprecated；现代版本（2025-11-25/2026-07-28）不派发，级别仅内存留存；见 CORE-API §8 |
| 日志通知 | `notifications/message` | ☐ 未实现 | ☐ 接收 | 主动推送未接线；见 CORE-API §8 |
| 进度 | `notifications/progress` | ✅ 推送 | ✅ 接收 | 带 progressToken |
| 取消 | `notifications/cancelled` | ✅ 接收处理 | ✅ 下发 |  |
| Elicitation | `elicitation/create` | ☐ 未实现 | ☐ 应答 | 仅能力位声明，创建流程未接线；form / URL 模式待后续 |
| MRTR | `InputRequiredResult` | ✅ 返回 | ✅ 驱动多轮 | 轮次上限 10 |
| Roots | `roots/list` | ☐ 未实现 | ☐ 提供 | 客户端能力，Server 侧未接线 |
| Sampling | `sampling/createMessage` | ☐ 未实现 | ☐ 提供后端 | Server 不内置 LLM；未发起 |
| Tasks 扩展 | `tasks/get` / `update` / `cancel` | 🟡 可选 | 🟡 可选 | 默认关闭，`tasks.enabled` |
| 分页 | `cursor/nextCursor` + EGM 字段 | ✅ 中间件 | ✅ 聚合 | 8.2 |
| 缓存提示 | `ttlMs/cacheScope` / `_meta` | ✅ 输出 | ✅ 遵循 | 5.7 |
| 元工具 | `egm_server_status` / `egm_audit_tail` | ✅ 内置（开关） | ✅ 调用 | 仅这两个 |
| 业务工具 | 宿主注册 | ➖ 不内置 | ✅ 调用 | 边界红线 |
| 网络接入模式 | `network.mode` | ✅ 三模式 | ✅ 配置 | loopback / selected / all，见 7.2 |
| Host 白名单 | `Host` 头 | ✅ 策略 | ➖ | loopback/selected 鉴权前校验；all 关闭，见 7.3 |
| Bearer 鉴权 | `Authorization: Bearer` | ✅ 强制 | ✅ 携带 | 不允许匿名，见 7.1 |

---

## 16. 验收标准与里程碑

### 16.1 通用验收标准（可测）

- **AC-1 协议合规**：`server/discover`、`tools/list`、`tools/call` 成功与失败路径均可被官方 Inspector / 标准客户端连通；`_meta` 必填字段缺失返回 `-32602`/400。
- **AC-2 错误分级**：L1 走 JSON-RPC `error`；L2 走 `isError=true` + EGM 错误信封；L3 不外泄内部细节；每条错误带追踪标识。
- **AC-3 鉴权**：0.2.0 起强制 Bearer，不允许匿名；无 Token / 错 Token 返回 401；正确 Token 通过；token 缺省自动生成；日志与审计不含明文 Token（轮换 / 宽限为预留未生效）。
- **AC-4 端口与网络**：默认 `loopback`（只绑 `127.0.0.1`，纯 IPv4）；`port=0` 回读实际空闲端口；多地址统一端口；`selected` 仅绑回环 + 勾选 IPv4 IP，`all` 仅绑 `0.0.0.0` 单个 listener；重启后端口不残留占用。
- **AC-5 分页**：多页结果 `hasMore/cursor` 一致；`hasMore=false` 无可翻游标；`incomplete=true` 说明未覆盖范围。
- **AC-6 乐观锁**：`targetVersion` 过期返回 `TARGET_VERSION_MISMATCH` 并在 `diagnostics.currentTargetVersion` 给最新版本；不带版本不强制覆盖。
- **AC-7 preview→apply**：`preview` 不落盘并出变更摘要；`apply` 失败即停并可逐项核对。
- **AC-8 审计**：环形缓冲容量上限生效、覆盖最旧；`egm_audit_tail` 可读最近条目且脱敏。
- **AC-9 并发与关闭**：超并发上限被拒；优雅关闭释放端口与会话，在途任务被取消并记录。
- **AC-10 边界**：`tools/list` 中不存在 SDK 内置业务工具；仅两个元工具且可开关。
- **AC-11 JNI 边界**：跨边界仅 JSON 字符串；宿主异常被捕获为错误 JSON，不发生 JNI crash。

### 16.2 里程碑

| 阶段 | 内容 | 出口标准 |
| --- | --- | --- |
| **M0 调研** ✅ | 核对 2026-07-28 规范、rmcp 3.16.0 能力、MT 解剖增强字段；本 SPEC 定稿 | SPEC 落盘；能力矩阵与错误码冻结（已达成） |
| **M1 内核** ✅ | 建 Rust crate，接入 rmcp 3.16.0；stdio 最小 echo 工具；Schema/错误/审计骨架 | `cargo build`/`cargo test` 通过；stdio 起服务挂起等待握手正常（已达成） |
| **M2 本机跑通** ✅（受限项见 §0 与红线） | Streamable HTTP localhost + stdio。**已验证（证据 `evidence/egm-proto/01–12`、`evidence/m2-core/01–34`、`evidence/m2-libs/`）**：`initialize`（协商回 `2025-11-25`）、`server/discover`（2026-07-28 无状态路径，`MCP-Protocol-Version` + `Mcp-Method` 双头；响应 `supportedVersions` 含 `2026-07-28`、`ttlMs:0`、`cacheScope:"private"`）、`tools/list`（2026 路径 `resultType:"complete"`、`cacheScope:"public"`）、`tools/call`（HTTP + stdio）、Bearer 401 应用码 `10001`（`PERMISSION_DENIED`）；分页 / 乐观锁 / preview-apply / MRTR / 并发 / 审计 / Tasks 链路 e2e 落盘。**遗留限制**：`logging/setLevel` 未派发；无 `tasks/list`；Schema 校验为手写子集；Origin 默认不校验。 | 已验证项见上与 §0；受限项按红线标注，不宣称超出实测 |
| **M3 Android JNI/AAR** ✅（v0.1.0 历史） | `cargo-ndk` 编 `.so`；AAR + JNI 桥（路线 A）；端口探测 / TokenVault / 策略在 Rust 宿主层。**v0.1.0 已达成**：arm64-v8a `.so`、AAR、本地 maven 产物、demo APK、JVM 冒烟；真机安装启动无崩溃、UI 三控件在屏、真机交互式 HTTP 5/5（APK `25ec9685…` 证据 `device-smoke-run4/`；旧构建 `d9a7c5ee…` `device-smoke-run3/` 历史对照）。**0.2.0 未重做真机实测**。范围外：前台服务 / 通知渠道由宿主或专门项目负责，SDK 不内置；其余 ABI 未出包。 | 真机链路记录为 v0.1.0 快照；AC-9~AC-11 见 §0；JNI 无崩溃 |
| **M4 打包** ✅ | AAR 发布（local maven）、demo App、使用文档、验收脚本与报告。**已达成**：本地 maven AAR + POM、demo APK、根 README / 示例索引 / 本文状态小节、`scripts/verify.sh`、`docs/ACCEPTANCE.md`。**受限**：内部依赖 crate（core / jni / demo-server）离线 `.crate` 打包受 sibling 注册索引约束，属发布期步骤。 | 宿主按文档可引入并起服务；demo 列工具 + 调工具成功 |
| **M5 0.2.0 加固** ✅（历史；本机 / 云端构建，未真机实测） | 网络三模式与多 listener 统一端口绑定；强制 Bearer（匿名拒绝、token 自动生成）；Host/Origin/DNS-rebinding 加固；Kotlin 新增 `EgmNetworkMode` / `EgmNetworks` / `EgmClientPrompt` / `EgmToken` / `EgmTargetProcess`；LSPosed 场景文档与模板。**已验证（0.2.0 历史口径）**：`verify.sh` PASS=47 / FAIL=0 / WARN=3（`--skip-android` 17/0/3）；`cargo test` 单测 65（core 22 + host 21 + middleware 22）+ doctest 3，failed=0；JVM 单测 30，failures=0。**未实测**：selected/all 真机连通、demo 新 UI、强制 token 真机链路、LSPosed 注入。 | 本机与云端构建产物核对通过；未真机项按红线标注“未实测”，见 §0 与 `docs/LSPOSED.md` |
| **M6 0.3.0 纯 IPv4** ✅（本机 / 云端构建，未真机实测） | 网络三模式彻底砍 IPv6，仅 IPv4：loopback 只绑 `127.0.0.1`，all 仅绑 `0.0.0.0`，selected 绑回环 + 勾选 IPv4；移除双栈 / `IPV6_V6ONLY` / 方括号解析与 IPv6 降级分支；Rust 与 Kotlin 公共 API 同步破坏性收口（`Ipv4Addr` / `SocketAddrV4`，删除 `bind_unspecified_listeners` / `ipv6_loopback_available` / `EgmIpFamily` / `EgmNetworkAddress.family/urlHost`；`bind_http_listener` / `pick_free_port` 的 `host` 仅接受 IPv4 字面量）。**已验证**：`verify.sh` PASS=47 / FAIL=0 / WARN=3（`--skip-android` 17/0/3）；`cargo test --workspace --offline` 单测 65（core 21 + host 22 + middleware 22）+ doctest 3，failed=0，clippy 0 error；JVM 单测 31，failures=0。**未实测**：IPv4-only loopback/selected/all 真机连通、demo 新 UI、强制 token 真机链路、LSPosed 注入。 | 本机与云端构建产物核对通过；未真机项按红线标注“未实测”，见 §0 与 `docs/LSPOSED.md`；0.3.0 未发版 |

### 16.3 里程碑期间的红线

- 未编译/未调通的能力 MUST 标注“未实测”，不得在文档或状态中宣称已通过。
- 端口、命名先在目标设备查重再落盘；不默认绑 `0.0.0.0`，不硬编码端口。
- 协议缺口最小 patch，不 fork rmcp；大版本升级前先读迁移指南。

---

## 17. 参考来源

- MCP 规范 2026-07-28（索引）：https://modelcontextprotocol.io/specification/2026-07-28/index
- 基础协议（报文/版本协商/错误码/`_meta`）：https://modelcontextprotocol.io/specification/2026-07-28/basic
- 服务端特性（tools/resources/prompts/logging/传输）：https://modelcontextprotocol.io/specification/2026-07-28/server
- 客户端 Elicitation：https://modelcontextprotocol.io/specification/2026-07-28/client/elicitation
- MRTR / InputRequiredResult：https://modelcontextprotocol.io/specification/2026-07-28/basic/patterns/mrtr
- Tasks 扩展（SEP-2663）：https://modelcontextprotocol.io/extensions/tasks/overview
- 弃用特性（旧 SSE 双端点）：https://modelcontextprotocol.io/specification/2026-07-28/deprecated
- 官方 Rust SDK（rmcp）仓库：https://github.com/modelcontextprotocol/rust-sdk
- rmcp 3.16.0 API 文档：https://docs.rs/rmcp/3.16.0
- JSON-RPC 2.0 规范：https://www.jsonrpc.org/specification
- JSON Schema 2020-12：https://json-schema.org/draft/2020-12
- RFC 2119（强制用词）：https://datatracker.ietf.org/doc/html/rfc2119
- 配对客户端文档（本仓，只读）：`../EGM-Client-SDK-调研与开发文档.md`
- MT 管理器内置 APK MCP 解剖（本仓，只读）：`docs/MT-MCP-解剖.md`；逆向 + 活服务 18 组实测证据 `docs/evidence/mt-mcp/`（信封 `{ok,data,error,nextActions}`、错误对象、issues 枚举、nextActions `purpose`、分页游标、targetVersion、会话叠加层、凭据摘要比较、安全配额）
- EGM 协议实测证据（本仓）：`docs/evidence/egm-proto/01–12`（initialize 协商、discover 2026-07-28 双头、tools/list 2026 路径、stdio 链路、401 码 10001）
- `dryRun/preview→apply`：EGM 自创中间件约定；MT 实测无此能力（解剖 §5.6），非借鉴来源
