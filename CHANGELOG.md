# 更新日志（CHANGELOG）

本文件记录 EGM（Elegant Geek MCP Server SDK）各版本的变更。版本号遵循语义化版本（SemVer）；
许可证 Apache-2.0。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)。

## 0.4.0 (2026-12-25)

> **定位收敛**：EGM 从“带业务中间件的 MCP 服务封装”收敛为**纯粹、通用的 MCP Server SDK**
> （Streamable HTTP + stdio）。SDK 只提供标准 MCP 服务端能力与基础宿主件；业务封装、审计、分页、
> 乐观锁、预览-提交、领域协议等一律由宿主自行实现。下文 Breaking / Removed 列出迁移点。

### Changed

- **工具回调返回原生 MCP 结果**：工具 handler 直接返回 `rmcp::model::CallToolResult`，不再由 SDK 包
  统一信封。`ToolFuture` 为 `Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>`；
  `egm-core` 重导出 `CallToolResult`、`ContentBlock`。
  - `Ok(result)` 原样返回给客户端；
  - `Err(msg)` 自动转为 `CallToolResult::error(vec![ContentBlock::text(msg)])`（`isError = true`）；
  - 未知工具返回 `CallToolResult::error`，文本为 `tool_not_found: <name>`。
- **登记模型精简**：`ToolRegistration` 字段为 `name` / `title` / `description` /
  `input_schema` / `output_schema` / `annotations` / `handler`，不再有中间件相关字段。
- **网络与鉴权口径保持纯 IPv4 + 强制 Bearer**：三模式 `loopback` / `selected` / `all`；
  `loopback` 仅 `127.0.0.1`，`selected` 仅勾选 IPv4 + 回环，`all` 仅 `0.0.0.0`（带风险提示）；
  强制 Bearer，匿名 / `auth.enabled=false` / `allowAnonymous` 被拒绝；token 留空自动生成
  `egm_` + base64url(32B)；状态 JSON、日志与提示词均不回显明文 token。
- **宿主状态查询保留但不暴露为 MCP 工具**：`status_json()` / `EgmStatus` 供宿主进程内查询使用，
  SDK 不再把状态信息注册为对内/对外的 MCP tool；状态 JSON 不含审计段。
- **交付物收敛为纯 SDK**：移除 Android 验证应用模块、示例工程与部署专项材料；仓库与发布集只保留
  Rust crate、Kotlin AAR、本地 maven 产物、源码包、CHANGELOG 与校验单。
- 版本口径：Rust workspace 全部 crate（`egm-core` / `egm-host` / `egm-jni`）`0.4.0`；
  Android AAR 坐标 `com.elegantgeek.egm:egm:0.4.0`；`egm` skill `V1.4.1`。

### Removed / Breaking changes

- **删除 `egm-middleware` crate**：信封、分页、乐观锁、预览-提交、建议动作与手写 Schema 校验整体移除。
  被移除的类型与函数（均不再作为 SDK 公共 API）：`Envelope` / `ErrorObject` / `Issue` /
  `IssueCode` / `Severity` / `Diagnostics` / `NextAction` / `NextActionPurpose` /
  `PaginationRequest` / `PaginateResult` / `PageInfo` / `CursorPayload` / `CursorError` /
  `PreviewMode` / `ChangeItem` / `PreviewPlan` / `VersionMismatch`，以及 `paginate` /
  `query_fingerprint` / `encode_cursor` / `decode_cursor` / `check_target_version` /
  `new_target_version` / `version_mismatch_envelope` / `validate_args` / `invalid_argument_envelope`
  / `cap_issues` 等中间件函数；`MiddlewareConfig` / `QuotaConfig` 一并删除。
- **删除审计能力**：Rust 侧 `AuditLog` / `AuditConfig` / `auditRingSize` / `auditPersistPath` 与
  host 侧 `AuditStore` / `AuditEntry` / 审计持久化与脱敏落盘移除；Kotlin Builder 不再提供审计相关配置。
- **删除内置元工具**：注册进 MCP 服务的 `egm_server_status`、`egm_audit_tail` 工具移除；
  相关配置 `MetaToolsConfig` 删除。
- **删除 SDK 内 Kotlin 辅助类型**：`EgmClientPrompt`、`EgmTargetProcess`、`Holder` 不再属于 AAR 公共
  API；提示词拼装、进程判断与单例持有等宿主辅助由宿主自行实现，不随 SDK 提供。
- **host 层精简**：`egm-host` 保留 IPv4 绑定辅助、`TokenVault`、`AccessPolicy` /
  `AccessPolicyConfig`、`ConcurrencyGate`、`now_ms`；审计相关类型与函数移除。
- **JNI 结果映射对齐原生 `CallToolResult`**：Kotlin 工具返回 `Map` → `CallToolResult::structured`
  （content JSON + structuredContent）；`String` → 文本成功结果；其他标量 / 列表 → 文本成功结果；
  `Unit` / `null` → 空 content；Kotlin 异常 → `isError = true` 文本结果。

### 发布资产（0.4.0）

完成 Rust 与 Android 构建后执行 `bash scripts/package-release.sh`，在 `dist/` 生成：

- `EGM-0.4.0.aar`
- `EGM-0.4.0-maven.zip`
- `EGM-0.4.0-src.tar.gz`
- `EGM-CHANGELOG-v0.4.0.md`
- `EGM-SHA256SUMS-v0.4.0.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## 0.3.0 (2026-12-25)

- **纯 IPv4**：移除 IPv6 监听、双栈绑定与方括号解析；网络三模式、状态 JSON 与网卡枚举全部只走 IPv4。
- 拒绝 IPv6 字面量、链路本地、组播、广播与主机名；`loopback` 只绑 `127.0.0.1`，`all` 只绑 `0.0.0.0`。

## 0.2.0 (2026-12-25)

- **强制 Bearer 鉴权**：匿名访问被禁止；token 缺省时由 SDK 自动生成高熵 token。
- 引入 `loopback` / `selected` / `all` 网络接入模式与 Host / 路径 / Origin 访问策略。

## 0.1.0 (2026-12-24)

- 初始版本：基于 rmcp 的 Rust MCP 服务端内核、JNI 单桥与 Kotlin AAR 门面。
