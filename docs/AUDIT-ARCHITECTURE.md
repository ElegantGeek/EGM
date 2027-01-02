# EGM 架构重叠审计与去冗余收口（0.11.0 审计基线，持续适用至 0.13.0）

本文记录 0.11.0 重构前对 EGM 与 `rmcp` / `axum` / `tower` 的重叠审计结论与最终边界。
原则：**协议语义直接复用 rmcp 类型与实现；传输复用 axum/rmcp；EGM 只保留 Android/JNI/Kotlin、纯 IPv4 绑定与 Host/Origin 策略、宿主接入契约与必要的可选治理层。**

## 1. 重叠审计矩阵

| 能力 | 上游已有实现 | 0.10.1 现状 | 0.11.0 决策 |
|---|---|---|---|
| MCP 请求/响应/通知/能力/任务/订阅模型 | `rmcp::model::*`（`Tool`/`ListToolsResult`/`CallToolResponse`/`Task`/`SubscriptionFilter`/`ServerCapabilities` 等） | `EgmHandler` 已实现 `rmcp::ServerHandler` 并大量使用 rmcp 模型 | 继续直接复用；EGM 不新增协议模型，只做注册表 → rmcp 类型映射（`tool_to_rmcp` 等） |
| JSON-RPC 分发、initialize、协议版本协商、取消、进度 | rmcp `ServerHandler` 默认实现 + `RequestContext`/`NotificationContext` | 由 `impl ServerHandler` 委托给 rmcp | 复用；EGM 仅覆写工具/资源/提示/补全/日志/任务方法与 `on_initialized`/`on_cancelled`/`on_progress` |
| HTTP Streamable 传输、会话管理、Host/Origin 校验 | `rmcp::transport::StreamableHttpService` + `LocalSessionManager` + `StreamableHttpServerConfig` | 直接使用 | 复用；EGM 仅把配置好的 `allowed_origins`/`allowed_hosts` 传入，并额外保留路径白名单与 Host/Origin 策略层 |
| stdio 传输 | `rmcp::transport::stdio()` | 直接使用 | 复用 |
| Tasks | rmcp `TaskManager` / `TaskOptions` / `TaskContext` / `TaskExit` | 包了一层 spawn/取消与并发闸口 | 复用 rmcp TaskManager 全部语义；EGM 只加并发上限（`task_gate`）与工具上下文桥接；`tasks` 为可选 feature |
| 现代订阅 `subscriptions/listen` | rmcp `SubscriptionContext` / `SubscriptionSink` / `SubscriptionFilter` | 使用 rmcp sink，但额外自读注册表广播做过滤 | 以 rmcp sink/`accepted_subscription_filter` 为语义真源；EGM 仅做资源更新广播源 |
| 旧协议 `resources/subscribe` | rmcp 仅提供 peer 通知原语，无按会话隔离集合 | EGM 自维护 `legacy_subscriptions` + `peers`（按 `peer_info` 指针隔离，上限 64） | 保留为薄 bridge（rmcp 无等价能力）；有界内存、按会话隔离 |
| MRTR / `input_required` | rmcp `CallToolResponse` / `RequestState` / `input_responses` | 经 `CallInfo`/`ToolContext` 透传 | 复用 rmcp 模型，不自定义 wire 语义 |
| 进度 | rmcp `ProgressToken` / `RequestContext` / `Peer` | 透传 `_meta.progressToken` | 复用 |
| 分页列表 | rmcp 提供 `PaginatedRequestParams` 与各 `List*Result` 模型，但不提供游标序列化 | EGM 自定义 base64url `p:<offset>` 游标 + `paginate_slice` | 保留统一薄 helper；4 个 list 方法共用同一游标/分页实现，返回 rmcp `List*Result`，不维护平行协议字段 |
| 访问策略 / 鉴权 / 治理层 | axum `Router` + `from_fn_with_state`；tower `Layer` | EGM 手写 axum 治理层序（审计→策略→鉴权→RBAC→限流→并发） | 只保留薄 axum layer；不自建 tower `Service`/`Layer` 抽象，不复制路由/协议解析 |
| TLS 监听 | axum `serve::Listener` + `tokio-rustls` | EGM 自定义 `TlsListener`（并发握手 + 超时 + 在途上限） | 保留为可选 `tls` feature；不进核心 |
| 配置类型/校验 | 无上游（EGM 自有 schema） | Rust 解析/validate + Kotlin 重复校验 + egmctl Python 重复规则 | **单一真源**：Rust `EgmConfig::from_json_str`/`validate()`；JNI `validateConfig` 与 CLI `egm-validate` 复用同一入口 |
| Android/JNI/Kotlin 宿主接入 | 上游无 | JNI 10 符号 + Kotlin Builder/反射工具注册/状态/提示词 | EGM 核心保留 |

## 2. 0.11.0 最终边界

### 核心（`egm-core --no-default-features`）
- tools / resources / prompts / completions / logging / elicitation 基础协议处理
- HTTP（`StreamableHttpService` + axum Router）与 stdio 传输
- 纯 IPv4 具体地址绑定（`network.addresses`）与 Host / Origin / 路径策略
- 强制 Bearer 静态 token（`TokenVault`）
- 基础状态快照（`status_json` 核心字段）与动态注册表 / 工具列表（`registry.list_tools()`）
- 分页、通知、旧协议订阅 bridge、MRTR、进度、取消

### 可选企业模块（`enterprise` 汇总 feature，可按需单独启用）
| Feature | 内容 | 主要依赖/模块 |
|---|---|---|
| `tls` | TLS/mTLS 监听与握手并发控制 | `egm-host/tls`, `tokio-rustls` |
| `jwt` | JWT Bearer 校验（HS256/RS256/ES256） | `egm-host/jwt`, `ring` |
| `rbac` | 静态主体 + RPC scope 映射/默认拒绝 | `egm-host/rbac` |
| `rate-limit` | 令牌桶限流 | `egm-host/rate-limit` |
| `audit` | HTTP/工具审计环形队列 + JSONL 落盘 | `egm-host/audit` |
| `metrics` | 原子计数/每工具指标 + `status.metrics`/`metrics_json` | `egm-core/metrics` |
| `tasks` | MCP Tasks 扩展（rmcp `TaskManager`） | `rmcp::task_manager` |
| `oauth` | OAuth Protected Resource Metadata 端点 | `egm-core/layers` |

默认构建开启 `enterprise` 保持兼容；`--no-default-features` 得到纯核心。禁用某 feature 时，对应配置段若被启用会在校验阶段返回 `... requires egm-core feature ...` 错误；公开 Builder setter 与 JNI/Kotlin 企业 API 面均按 feature/裁剪收敛。

### 不在 EGM 内重复实现
- MCP 协议模型、JSON-RPC 解析/分发、initialize/协议版本协商、Streamable HTTP 传输与会话、stdio、Tasks 状态机、订阅 sink 语义、MRTR/进度 wire 语义（全部 rmcp）。
- HTTP router、提取器、响应体包装与治理层链基础设施（axum）；不手写 tower Service。
- 配置规则副本：Kotlin Builder 只收集配置序列化 JSON；`egmctl validate-config/validate-addresses` 调用 Rust `egm-validate`（内部仍为 `validate_config_summary` → `EgmConfig::from_json_str`）。

## 3. 配置校验单一真源

```
Kotlin Builder / EgmNetworks ──JNI EgmNative.validateConfig(json)──┐
egmctl.py validate-config/addresses ──bin egm-validate──┐           ├─> egm_core::config::validate_config_json
                                                        └───────────┘      = EgmConfig::from_json_str (schema + validate)
Kotlin EgmServer.start() ──JNI create(cfg)──> EgmServerBuilder::from_config ... validate()
```

- 严格类型/范围校验全部在 Rust parser/validate：端口 0..=65535、路径非空且以 `/` 开头、`maxConcurrent >= 1`、`pageSize >= 0`、布尔/字符串数组/数字类型严格、限流 `requestsPerSecond > 0`（启用时）、审计 capacity ≥ 1、tasks poll/ttl ≥ 1、TLS/JWT/OAuth/principals 约束、以及 feature 禁用检查。
- 已删除死配置 `session.idleTimeoutMs` / `session.shutdownTimeoutMs`：Rust/Kotlin 均移除；仍出现于 JSON 时校验明确报错（0.11.0 breaking）。

## 4. 公开 API 与状态模型收敛

- Kotlin 移除重复企业配置字段与类型 `EgmPrincipal` / `EgmOAuthProtectedResource`，改为 `Builder.advancedConfigJson` 透传（深度合并进配置根，Bearer `auth.enabled/token` 仍强制）；`Builder.validate()` / `build()` / `EgmServer.validate()` / `start()` 均调用 native 校验。
- Kotlin `EgmStatus` 保留核心字段 + `scheme`/`tls` + `raw`；企业扩展（capabilities/metrics/audit/security）不再建模为公开属性，从 `raw` 读取。
- 移除 `EgmServer.auditTail()` 与 JNI `auditTail`；JNI 新符号 `validateConfig` 保持 10 符号契约。
- 工具列表能力保持并强化：Kotlin `EgmServer.listTools()` / `Builder.listTools()` / `EgmToolInfo`（name/title/description/inputSchema/annotations/outputSchema/meta）、Rust `EgmServer::list_tools()` / `list_tools()` / `ToolInfo`、MCP `tools/list`（rmcp `Tool` 映射 + 游标分页）全部保留并有测试覆盖。


## 5. 0.13.0 动态工具补充（不新增平行协议语义）

- 动态工具只扩展 EGM **注册表/宿主治理层**：`SharedRegistry` 维护工具条目 `enabled` 标记、运行期
  `upsert_tool` / `unregister_tool` / `set_tool_enabled` / `tool_enabled` / `list_enabled_tools`；不新增 MCP wire 模型，
  `tools/list` / `tools/call` / `notifications/tools/list_changed` 继续由 rmcp 类型与 `ServerHandler` 承载。
- `tools/list` 过滤禁用工具后复用既有 `paginate_slice` 游标分页；禁用工具调用复用原生 `CallToolResult` 错误结果
  （文本 `tool_disabled: <name>`），在任务物化分支前拦截，不新建任务状态机。
- `status_json()` 仅增加宿主观测字段 `disabledTools` / `registeredToolCount`，`tools` / `toolCount` 收敛为启用口径；
  不新增协议字段。
- JNI 对动态 handler 使用独立 `GlobalRef` 并避免持 `Instance` 锁回调，不复制静态 `RegistryCallback` 按名查表语义；
  工具列表 API（Kotlin `listTools()` / `EgmToolInfo.enabled`、Rust `list_tools()` / `ToolInfo.enabled`、MCP `tools/list`）
  保持不弱化。
- 0.12.0 review 遗留修复（空地址运行中自动停服与句柄释放、严格配置类型补全、空地址跳过 TLS、Kotlin 预期停止与 native
  异常区分、JNI stopped 态一致、清理失败不静默、active 延后与部分绑定回滚）均落在既有薄适配边界内，无新增平行实现。
