# 更新日志（CHANGELOG）

本文件记录 EGM（Elegant Geek MCP Server SDK）各版本的变更。版本号遵循语义化版本（SemVer）；
许可证 Apache-2.0。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)。

## skill V5.2.0 (2027-01-02)

- **同步 EGM 0.13.0 动态工具重构**：`EgmDynamicTool` / `EgmToolHandler`、`upsertTool` / `unregisterTool` / `setToolEnabled`、`EgmToolInfo.enabled`、`EgmStatus.disabledTools`、运行中 `listTools()` 读 native / `status()` 实时刷新、工具名 `[A-Za-z0-9_.-]`、`tool_disabled` 错误结果、动态工具不持久化；补充 0.12.0 review 遗留修复口径（运行中保存空地址自动停服与严格清理、严格配置类型、空地址跳过 TLS、Kotlin 区分预期停止与 native 异常、JNI stopped 态、active 回滚）；`egmctl` 能力摘要与新测试文件；双副本同步。

## 0.13.0 (2027-01-02)

> **0.13.0 动态工具重构**：在既有 rmcp/axum 薄适配边界内为工具注册表增加运行期动态能力与工具级 enabled 开关，
> 并一并修复 0.12.0 只读 review 遗留项；保留 0.12.0 宿主契约与工具列表 API 不弱化；不碰 Hub/UI/EGK，
> 不新增 Hub 路由、打包格式或业务工具代码。

### Added

- **动态工具注册表（Rust `SharedRegistry`）**：`ToolInfo.enabled`（恒序列化）、条目级 enabled 状态；
  新增 `upsert_tool` / `unregister_tool` / `set_tool_enabled` / `tool_enabled` / `list_enabled_tools`；
  `ToolUpsertOutcome::{Inserted,Replaced}`；`register_tool` 保持静态严格重名拒绝。
- **工具名与描述符校验**：名称放宽为长度 1–64、字符 `[A-Za-z0-9_.-]`、首字符 ASCII 字母或数字（支持 `com.example.echo` / `a-b.c`；拒绝空、空格、`/`、`:`、`.`/`-` 开头、65 长度）；`input_schema` 必须是对象，`output_schema`/`annotations`/`meta` 非 null 时必须为对象；校验失败不修改原条目、不广播。
- **动态语义与协议行为**：`upsert_tool` 同名替换保留旧 enabled 并替换 handler；`tools/list` 过滤禁用工具后按启用集合分页；禁用工具 `tools/call` 返回原生错误结果 `tool_disabled: <name>`（在任务物化之前拦截，不创建任务）；有效变更（插入/替换/启用/禁用/卸载）广播 `notifications/tools/list_changed`，同值 toggle / 无效卸载不广播；已准入在途调用始终使用进入时 handler 快照；`list_tools()` 返回宿主视图（含禁用项），`list_enabled_tools()` 返回启用集合；`status_json()` 的 `tools`/`toolCount` 为启用口径，新增 `disabledTools`/`registeredToolCount`。
- **RunningServer 入口**：`RunningServer::registry()` / `upsert_tool()` / `unregister_tool()` / `set_tool_enabled()`；`EgmServer::list_enabled_tools()`。
- **JNI（总 14 个导出）**：新增 `upsertTool` / `unregisterTool` / `setToolEnabled` / `listTools`；动态 handler 使用独立 `GlobalRef`（不持 `Instance` 锁回调，异常转错误结果）；`listTools` 返回 `ToolInfo` JSON 数组（snake_case，含 enabled）；未运行/空地址 stopped 统一报未运行。
- **Kotlin SDK（0.13.0）**：`fun interface EgmToolHandler { fun call(argumentsJson: String): String }`；`EgmDynamicTool(name, description, inputSchemaJson, handler, title?, outputSchemaJson?, annotationsJson?, metaJson?)`（Kotlin 只组装 descriptor JSON 并检查可选字段为 JSON 对象，语义由 native 校验）；`EgmToolInfo.enabled: Boolean = true`；`EgmStatus.disabledTools: List<String> = emptyList()`；`EgmServer.upsertTool/unregisterTool/setToolEnabled`（未运行抛 `EgmException`）；运行中 `listTools()` 读 native 注册表、`status()` 实时刷新；动态工具不持久化（stop/start 后需重新注册）；`Builder.version` 默认 `0.13.0`；AAR consumer 规则保留新公共类型与 handler `call`。
- **测试**：Rust 注册表/协议级 `egm-core/tests/dynamic_tools.rs`（HTTP + Bearer + 动态生命周期、禁用/恢复、替换、卸载、分页仅启用集合、在途快照、状态字段、空地址跳过 TLS、禁用工具不创建任务）；Kotlin `EgmDynamicToolTest` / `DynamicToolSmokeTest`（JNI + HTTP 全生命周期与异常/在途/重启静态恢复）及运行中保存空地址自动停服测试；配置严格类型与全 workspace 回归。

### Fixed（0.12.0 review 遗留）

- **运行中保存空 `bindAddresses` 自动停服**：`EgmServer.start()` 检测生效配置（含 `advancedConfigJson` 深度合并后 `network.addresses=[]`）为空时，先严格 `stop()` 旧实例并释放旧监听与 native 句柄，保持停止且不抛异常；清理失败不静默（抛 `EgmException`）。空地址 `start()` 跳过 TLS 证书加载；JNI 空列表 stopped 态不保留运行注册表，`status` 返回 `stopped` + `registered`。
- **严格配置校验类型补全**：`transport`、`server{name,version,instructions}`、`bind{address,port,path}`、`network` 对象/`addresses` 数组、`auth{token,tokenTtlMs,gracePeriodMs}`、`access`/`session`/`tasks`/`elicitation`/`pagination`/`logging`/`rateLimit`/`audit.persistPath`、`auth.jwt` 全字段、`auth.principals` 条目 `name/token/scopes`、`oauth.protectedResource` 及 `tls` 路径/`clientAuth` 均严格类型校验；例如 `{"auth":{"token":123}}`、`{"network":[]}`、`{"server":{"name":123}}` 现在校验失败。
- **Kotlin 启动/停止错误语义**：`start()` 区分预期空地址停止与 native 状态异常（检查 status `error` 字段、非空生效地址却返回 stopped 抛 `EgmException`；JSON 解析失败也抛错）；`stop()`/`destroy()`/启动失败清理不再静默，仍清空本地状态后抛 `EgmException`（启动失败时合并清理失败信息）。
- **Rust 绑定回滚**：`start_http()` 在全部 listener 创建成功后才置 active；任一地址绑定失败释放已绑定监听并返回错误（补部分绑定失败回滚测试）。

### Changed

- `EgmStatus.tools` / `status_json().tools` 口径为**启用工具**（禁用工具列于 `disabledTools`）；`status_json().toolCount` 为启用数量，新增 `registeredToolCount` 为全部登记数量。
- 工具名允许 `.`（如 `com.example.echo`）与 `-`/`_`，仍拒绝非法字符/首字符/超长；`register_tool` 与 `upsert_tool` 共用同一校验源。
- 文档/skill/egmctl/verify：README、SPEC、ANDROID、CORE-API、NETWORK-ACCESS、AUDIT-ARCHITECTURE、各 crate/Android README、skill V5.2.0 同步动态工具、严格校验、空地址生命周期与宿主 UI 契约；`egmctl` 能力摘要新增 `dynamic-tools`/`tool-enabled-toggle`/`tool-disabled-error`/`runtime-list-tools`/`strict-config-types`/`empty-address-skip-tls`；verify 基线更新为 0.13.0、14 JNI 符号、动态公共类/方法守卫与测试计数。

### 兼容性说明（如实）

- **JNI/AAR 二进制兼容**：JNI 导出由 10 增至 14，AAR 必须整体升级（旧 `.so` 与 0.13.0 Kotlin 不兼容）；Kotlin data class 末尾新增带默认值的字段 `EgmToolInfo.enabled` / `EgmStatus.disabledTools`，源码级兼容但主构造/copy 描述符变化，预编译依赖方需随新 AAR 重编译。
- **行为/口径**：`ToolInfo` JSON 恒新增 `enabled` 字段；`status().tools`/`status_json().tools` 为启用口径（不使用新禁用 API 时与旧版等价），`disabledTools`/`registeredToolCount` 为新增字段；静态工具支持被 `setToolEnabled(false)` 禁用后协议隐藏并返回 `tool_disabled`。
- **配置严格化**：此前被宽松解析/忽略的非法类型配置（如 `auth.token` 为数字、`network` 为数组、`server.name` 为数字）在 0.13.0 会被校验拒绝；旧 0.12.0 合法配置不受影响。
- **生命周期**：空地址 `start()` 不加载 TLS、不监听、保持停止；运行中保存生效空配置会真正停止旧实例（释放旧监听与句柄）；`stop()`/`destroy()`/启动清理失败不再是静默忽略而是抛 `EgmException`（同时本地状态已清空）。
- **动态工具不持久化**：仅运行期内存存在，stop/destroy 后消失；重新 start 只恢复 Builder 静态工具，宿主需重新 `upsertTool`。

### 发布资产（0.13.0）

- `EGM-0.13.0.aar`
- `EGM-0.13.0-maven.zip`
- `EGM-0.13.0-src.tar.gz`
- `EGM-CHANGELOG-v0.13.0.md`
- `EGM-SHA256SUMS-v0.13.0.txt`

## skill V5.1.0 (2026-12-31)

- **同步 EGM 0.12.0 宿主契约修正**：`bindAddresses` 支持多选 / 全选 / 清空，空列表合法 = 真正 0 项不自动回填；`EgmNetworks.validateBindAddresses([])` 返回 `[]` 不抛错；`Builder` / `validate()` / `build()` / JSON `network.addresses=[]` 均合法；空列表 `start()` 不监听、保持停止、不抛异常；宿主保存空列表必须自动停止 EGM（释放监听与运行态、`running=false`、不弹窗、不阻止保存）；补充宿主 UI 指导（网络地址选择 / 工具栏 / MCP 工具列表均折叠在二级页面）；工具列表 API 不弱化；`egmctl validate-addresses` 空参数合法返回 `[]`；双副本同步。

## 0.12.0 (2026-12-31)

> **0.12.0 宿主契约修正**：纠正 0.11.0 把空 `bindAddresses` 当校验错误并弹窗阻止保存的错误口径。
> 空列表合法且表示真正 0 项（不自动回填）；保存空列表由宿主自动停止 EGM，不弹窗、不阻止保存；
> 空列表 `start()` 不监听、保持停止、不报错；工具列表 API 保持不变。

### Added

- **宿主 UI 指导（SDK 无 UI，宿主接入必须遵守）**：网络地址选择放在二级页面折叠展示；工具栏折叠在二级页面；MCP 工具列表折叠在二级页面。
- **空列表测试**：Rust `config` / `server` / `robustness_fuzz` 与 Kotlin `EgmNetworksTest` / `EgmServerConfigJsonTest` / `EgmServerValidationTest` / `RegistryReflectionTest` 覆盖 `validateBindAddresses([])==[]`、Builder/validate/build/JSON `network.addresses=[]`、空列表 `start()` 保持停止（`running=false` / `isRunning=false`、`status()=null`、`port=null`、`addrs=null`）、`advancedConfigJson` 空地址、stop/destroy 幂等。

### Changed / 修复

- **Rust 配置校验**：`normalize_bind_addresses([])` 返回 `Ok(vec![])`；`EgmConfig::from_json_str` 接受 `{"network":{"addresses":[]}}`；`resolve_listen_ips()` 返回空集合；非法地址（`0.0.0.0`、IPv6、主机名、链路本地/组播/广播等）继续报错；`{"network":{}}` 仍默认 `["127.0.0.1"]`。
- **Rust 服务生命周期**：`start_http()` 空地址列表不创建 listener / 任务，返回 inactive `RunningServer`（`port()==0`、`addrs()==[]`、`status_json()` 为 `status:"stopped"`、`running:false`、`addr:""`、`port:0`、`addrs:[]`、`uptimeMs:0`）；`shutdown()` / `wait()` 安全返回；非空绑定后 `active=true`。
- **Kotlin 行为**：`EgmNetworks.validateBindAddresses([])` 返回空列表；`EgmServer.start()` 在 native 启动后若状态非运行（空列表）则销毁句柄、清空状态（`isRunning=false`、`status/port/addr/addrs=null`）并正常返回，不抛异常；Builder 默认 `["127.0.0.1"]` 仅初始配置；`stop()` / `destroy()` 释放运行态。
- **宿主契约**：`EgmNetworks.list()` 提供检测到的全部 IPv4（含 `127.0.0.1` 普通项）；`bindAddresses` 多选 / 全选 / 清空，保存后才生效；保存后地址列表为空必须自动关闭/停止 EGM（释放监听与运行态、`running=false`），不弹窗报错、不阻止保存。
- **egmctl / verify / 文档**：`egmctl validate-addresses` 空参数合法返回 `[]`；README / SPEC / ANDROID / NETWORK-ACCESS / CORE-API / 各 README 与 skill 同步；`egmctl` 能力摘要与校验入口复用 Rust `egm-validate`。

### 兼容性说明（如实）

- **行为修正（非 API breaking）**：0.11.0 会拒绝空 `bindAddresses`；0.12.0 改为合法（0 项），依赖旧报错的宿主校验/弹窗逻辑需移除；`0.0.0.0` / IPv6 / 主机名等非法项仍报错。
- **生命周期**：空列表启动不再报错但也不监听；`start()` 返回后 `isRunning=false`、`status()==null`；宿主保存空列表时应主动 `stop()` / `destroy()` 释放既有监听与运行态。
- **工具列表能力未弱化**：Kotlin `EgmServer.listTools()` / `Builder.listTools()` / `EgmToolInfo`、Rust `list_tools()` / `ToolInfo`、MCP `tools/list` 及元数据/分页全部保留并测试。
- **配置/JNI 兼容**：JNI 10 符号与 JSON 字段不新增/不删除；仅空 `network.addresses` 校验结果变化。

### 发布资产（0.12.0）

- `EGM-0.12.0.aar`
- `EGM-0.12.0-maven.zip`
- `EGM-0.12.0-src.tar.gz`
- `EGM-CHANGELOG-v0.12.0.md`
- `EGM-SHA256SUMS-v0.12.0.txt`

## skill V5.0.0 (2026-12-30)

- **同步 EGM 0.11.0 去冗余收口**：配置校验单一真源（Rust → JNI `validateConfig` / CLI `egm-validate` → Kotlin / egmctl）、企业模块可选 Cargo feature、Kotlin 企业 Builder 字段与 `auditTail` / `EgmStatus` 扩展 map 收敛为 `advancedConfigJson` + 核心字段、删除死配置 `idleTimeoutMs`/`shutdownTimeoutMs`、工具列表能力保持；`egmctl` 校验命令改为调用 Rust 唯一入口；双副本同步。

## 0.11.0 (2026-12-30)

> **0.11.0 去冗余收口（breaking）**：先做 EGM vs rmcp/axum/tower 重叠审计，协议层继续薄适配/复用 rmcp；
> 配置校验收口到 Rust 唯一真源；企业功能模块化；公开 API/状态模型收敛；工具列表能力不弱化。
> 完整审计矩阵见 [`docs/AUDIT-ARCHITECTURE.md`](docs/AUDIT-ARCHITECTURE.md)。

### Added

- **架构审计文档**：`docs/AUDIT-ARCHITECTURE.md` 记录协议模型/传输/Tasks/订阅/MRTR/分页/中间件与 rmcp、axum、tower 的重叠及最终边界。
- **Cargo feature 模块化**：`egm-core` / `egm-jni` 新增 `tls` / `jwt` / `rbac` / `rate-limit` / `audit` / `metrics` / `tasks` / `oauth` 与汇总 `enterprise`（默认开启，保持默认行为）；`egm-host` 重依赖模块按 feature 启用，纯配置类型抽到始终编译的 `config` 模块；`--no-default-features` 可构建纯核心（tools/resources/prompts + HTTP/stdio + IPv4 绑定 + Bearer + 基础状态 + 工具列表）。禁用 feature 而配置启用对应企业模块时校验报 `... requires egm-core feature ...`。
- **校验单一入口**：Rust 新增 `validate_config_json` / `validate_config_summary` 与 CLI bin `egm-validate`；JNI 新增 `validateConfig(configJson): String`（替换 `auditTail`，保持 10 符号契约）；Kotlin `Builder.validate()` / `build()` / `EgmServer.validate()` / `start()` 与 `EgmNetworks.validate*` 均委托 native；`egmctl validate-config` / `validate-addresses` 改为调用 `egm-validate`（删除 Python 重复规则）。
- **严格类型校验补齐**：`bind.port` 0..=65535 整数、`bind.path` 非空且以 `/` 开头、`session.maxConcurrent >= 1`、布尔/字符串数组/数字类型严格报错、`rateLimit.requestsPerSecond` 有限且非负（启用时 >0）、`burst` 非负整数、`audit.capacity >= 1`、`tasks.pollIntervalMs/ttlMs >= 1`、`auth.token` 类型严格。
- **Kotlin 可选企业配置透传**：`EgmServer.Builder.advancedConfigJson` 深度合并企业配置段（`tls`/`auth.jwt`/`auth.principals`/`rateLimit`/`audit`/`tasks`/`oauth` 等），Bearer `auth.enabled/token` 仍强制；公开 `Builder.validate()` 与 `EgmServer.validate()`。
- **测试**：配置严格校验/死配置拒绝/`validate_config_summary` 单测；Kotlin `EgmServerConfigJsonTest` / `EgmServerValidationTest` / `EgmStatusTest` 重写覆盖 `advancedConfigJson`、native 单源校验与核心状态；工具列表（Kotlin `listTools()`/`EgmToolInfo`、Rust `list_tools()`/`ToolInfo`、MCP `tools/list` 元数据/分页）测试保持并随新 API 验证。

### Changed（去冗余）

- **协议层继续复用 rmcp**：`ServerHandler`、各 `List*Result`、`CallToolResponse`、`TaskManager`/`SubscriptionContext`/MRTR `input_responses`/`ProgressToken`、`StreamableHttpService`/`LocalSessionManager`/stdio 均为 rmcp 真源；EGM 仅保留注册表桥接、统一薄分页 helper、旧协议订阅 bridge、Host/Origin/路径策略与 Android/JNI/Kotlin 宿主契约。
- **Kotlin API 收敛**：移除 `EgmPrincipal`、`EgmOAuthProtectedResource` 与 Builder 企业专用字段（`task*` / `rateLimit*` / `audit*` / `tls*` / `jwt*` / `principals` / `oauthProtectedResource`），移除 `EgmServer.auditTail()` 与 `EgmStatus` 的 `capabilities`/`metrics`/`audit`/`security` 映射字段（企业扩展保留在 `raw`）；核心字段 + `scheme`/`tls`/`raw` 保留。
- **删除死配置**：Rust `SessionConfig.idle_timeout_ms`/`shutdown_timeout_ms` 与 Kotlin `idleTimeoutMs`/`shutdownTimeoutMs` 移除；JSON 中仍出现 `session.idleTimeoutMs` / `session.shutdownTimeoutMs` 校验明确报错。
- **JNI 符号**：`auditTail` → `validateConfig`（仍 10 个导出符号）。

### 兼容性说明（如实）

- **Rust**：默认启用 `enterprise` 时行为与协议不变；但 `SessionConfig` 删除了 `idle_timeout_ms` / `shutdown_timeout_ms` 字段，直接构造/读取这两个字段的源码不兼容（需删除）；使用 `--no-default-features` 时企业模块类型/方法不存在。
- **JNI / Android**：JNI 符号 `auditTail` 替换为 `validateConfig`，旧 AAR `.so` 与新 Kotlin 不兼容，必须整体升级并重新编译；Kotlin 源码级 breaking —— 删除 `EgmPrincipal`、`EgmOAuthProtectedResource`、企业 Builder 字段、`EgmServer.auditTail()`、`EgmStatus` 四个企业扩展 map 属性；`EgmStatus` data class 主构造/copy 描述符变化，二进制不兼容需重编译依赖方。迁移：企业配置改用 `Builder.advancedConfigJson`；审计读取改用原生/文件日志；状态扩展字段从 `EgmStatus.raw` 解析。
- **配置/JNI 输入**：`session.idleTimeoutMs`/`shutdownTimeoutMs` 不再被忽略而是报错；严格类型校验可能拒绝此前被静默忽略的非法类型配置；`bindAddresses` 原始列表在 Builder JSON 中保持输入顺序（规范化与外层去重由 native 校验返回）；`EgmNetworks.validate*` 抛出的错误消息改为 Rust 校验入口文案。
- **工具列表能力未弱化**：Kotlin `EgmServer.listTools()` / `Builder.listTools()` / `EgmToolInfo`、Rust `list_tools()` / `ToolInfo`、MCP `tools/list` 及元数据/分页全部保留。

### 发布资产（0.11.0）

- `EGM-0.11.0.aar`
- `EGM-0.11.0-maven.zip`
- `EGM-0.11.0-src.tar.gz`
- `EGM-CHANGELOG-v0.11.0.md`
- `EGM-SHA256SUMS-v0.11.0.txt`

## skill V4.0.1 (2026-12-30)

- **同步 EGM 0.10.1 事实**：skill 补 TLS 并发握手、Kotlin `notifyResourceUpdated` 与 stop 后句柄清理、任务并发上限、RBAC 严格 fail-closed 与新 scope 表、scopes 默认拒绝、HS256 密钥长度、OAuth 元数据路由层级、`idleTimeoutMs` 预留、`listTools()` 排序与 `outputSchema` 对象要求；`egmctl validate-config` 对齐 0.10.1 严格校验；双副本同步。

## 0.10.1 (2026-12-30)

> **0.10.1 修复集**：TLS 慢握手隔离、任务并发独立配额、RBAC fail-closed、配置严格校验、
> 审计最外层与元数据路由层级收敛；行为与配置口径以本版为准。

### Added

- **Kotlin 运行期资源通知**：`EgmServer.notifyResourceUpdated(uri)` 公开方法，未运行（句柄为 0 / 非运行态）抛 `EgmException`；native 侧异常包装为 `EgmException`。
- **Rust 构造器补全 setter**：`EgmServerBuilder` 新增 `logging_enabled` / `elicitation_enabled` / `principals` / `oauth_protected_resource` / `access`；`RunningServer::notify_resource_updated(uri)`；`EgmHandler::set_tls_enabled` 真实写入状态。
- **测试**：Rust e2e `custom_path_is_auto_allowed_by_policy`、`tasks_respect_max_concurrent_limit`，RBAC 恶意 / 批量体断言、OAuth 元数据策略 + 审计断言、TLS 慢握手不阻塞后续连接；Kotlin 新增 `outputSchema` 非对象、Builder 校验、`notifyResourceUpdated` 生命周期测试。
- **CI**：`.github/workflows/ci.yml` 追加 `bash scripts/verify.sh` 门禁（Rust fmt / clippy / test / doc + Android JDK 17 之后执行全量验收）。

### Changed / 修复

- **TLS 并发握手**：`TlsListener` 在 TCP accept 后由独立任务并发握手；单连接握手超时 10s，单 listener 最多 64 个在途握手（达到上限暂缓 accept，由内核 backlog 排队）；慢握手不再阻塞其它 TLS 连接。
- **Kotlin 句柄生命周期**：`stop()` 后销毁 native 句柄并清零（stop 后可重新 `start`，不泄漏旧句柄）；`start()` 创建 / 启动失败统一包装 `EgmException` 并清理；egm-jni stop 同时清空 registry（stop 后再调 `notifyResourceUpdated` 报错）。
- **任务并发配额**：`tasks.enabled` 且客户端声明 tasks 时，`tools/call` 物化任务前先获取任务并发许可（上限 = `session.maxConcurrent`，独立于 HTTP 并发闸口）；无槽位返回 JSON-RPC `-32603`，消息 `max_concurrent_reached`；任务结束 / 取消 / 失败 / 超时后释放许可。
- **层序与路由**：请求层级为 `审计 → 访问策略 → 鉴权 → RBAC → 限流 → 并发`；审计位于最外层，策略拒绝（Host / Origin / 路径）也进审计与 HTTP 指标。OAuth 元数据路由 `/.well-known/oauth-protected-resource` 经过策略 + 审计层，不经鉴权 / RBAC / 限流 / 并发；路径白名单自动包含配置的 `bind.path` 与（配置 OAuth 时）元数据路径。
- **RBAC 严格 fail-closed**：非全权主体的非空请求体必须是 JSON 对象且含字符串 `method`，否则 400 + code `10002 PERMISSION_DENIED`，reason 分别为 `invalid_json_body` / `invalid_request_body`（含 batch 数组）/ `missing_method`。scope 映射更新：`resources/subscribe|unsubscribe` → `resources:read`；`subscriptions/listen` → `subscriptions:listen`；`logging/setLevel` → `logging:set`。
- **旧协议订阅按会话隔离**：按会话（`peer_info` Arc 地址键）隔离，仅向订阅该 URI 的会话发 `notifications/resources/updated`；`subscriptions/listen` 遇 broadcast `Lagged` 继续循环，仅 `Closed` 退出。
- **配置严格校验**：根必须是 JSON 对象；`pagination.pageSize` 必须为非负整数（负数 / 字符串 Err）；`auth.jwt` 必须是对象；`auth.principals` 必须是数组、条目 `scopes` 必须全为字符串；主体 `name` / `token` 非空且不重复、`token` 不得与 `auth.token` 重复；**缺省 / 空 `scopes` = 无权限（默认拒绝），显式 `["*"]` 才全权**；JWT HS256 `secret` 至少 32 字节。
- **其它行为修正**：`Retry-After` 封顶 3600s；审计 `persistPath` 写文件移到锁外；日志级别 `Debug` 与“未设置”区分（`logger_level` 返回 `Some(Debug)`）；`status.security.principals` 含默认主体计数，`rbac` 在 JWT 启用时也为 `true`；`idleTimeoutMs` 明确为预留字段、当前内核不生效（Kotlin `@Deprecated` 保留字段）；`EgmServer.Builder` 新增 `auditPersistPath`；Builder 校验与 Rust 对齐（`rateLimitRps` 启用时必须 >0；JWT 密钥、TLS client CA、OAuth `authorizationServers` 非空、principals 非空 / 重名 / 重复 token）。
- **工具列表排序与 Schema 校验**：`ToolRegistry.listTools()` 按工具名升序稳定排序（与 Rust 一致）；`@EgmTool(outputSchema=...)` 必须是 JSON 对象，否则扫描期抛 `EgmException`。
- **已知限制**：带参 `@EgmPrompt` 的 `prompts/get` messages 为空属设计限制（参数全 `String`、无运行期回填），详见 [`docs/ANDROID.md`](docs/ANDROID.md)。

### 兼容性说明

- **0.10.1 为加法式兼容**：Rust / Kotlin 既有 API 与调用方式保持不变，仅新增 `EgmServer.notifyResourceUpdated(uri)`、`Builder.auditPersistPath`、`RunningServer::notify_resource_updated(uri)`、`EgmServerBuilder` 新 setter 等；无移除、无既有签名变更。0.10.0 本身的 Rust 源级迁移与 Kotlin 构造参数变化见上一段 0.10.0 兼容性说明。
- **安全与校验行为收紧（非 API 破坏，但既有部署需复核）**：RBAC 空 / 省略 `scopes` 默认拒绝（显式 `["*"]` 才全权）；非全权主体的非空请求体必须为 JSON 对象且含字符串 `method`，否则 400；配置严格校验（根对象、`pageSize` 非负整数、`auth.jwt` 对象、`auth.principals` 数组且 scopes 全字符串、主体 name/token 非空且不重复、token 不与 `auth.token` 重复、HS256 secret ≥32 字节）；任务并发独立配额；`Retry-After` 封顶 3600s。
- **分页行为沿用 0.10.0**：`pagination.pageSize` 默认 50；超过 50 条的列表返回 `nextCursor`，旧客户端需处理游标或显式设 `pageSize=0` 不分页。

### 发布资产（0.10.1）

- `EGM-0.10.1.aar`
- `EGM-0.10.1-maven.zip`
- `EGM-0.10.1-src.tar.gz`
- `EGM-CHANGELOG-v0.10.1.md`
- `EGM-SHA256SUMS-v0.10.1.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## skill V4.0.0 (2026-12-30)

- **同步 EGM 0.10.0 事实**：skill 补协议完整度（分页 / 上下文工具 / 通知 / 任务扩展）、对等安全（RBAC 主体 / JWT / OAuth 元数据 / TLS / 限流 / 审计）、可观测性（指标 / 状态快照扩展）与 Kotlin 新注解 / 新字段 / `auditTail()` 事实；`egmctl` 增 0.10.0 配置键校验、CI 与新测试文件预检；双副本同步。

## 0.10.0 (2026-12-30)

> **协议完整度 + 对等与企业级安全 + 可观测性**：补齐列表分页、带上下文工具执行、通知与任务扩展；
> 新增 RBAC 静态主体与 scope 判定、JWT Bearer 校验、OAuth 受保护资源元数据、TLS / mTLS、令牌桶限流、
> 访问审计与运行指标快照；Kotlin 侧补齐与 Rust 对等的 `outputSchema` / `meta` / 资源 / 提示注解与状态字段。

### Added

- **协议完整度（P0）**：
  - **列表分页**：`pagination.pageSize`（默认 `50`，`0` 表示不分页）；`tools/list`、`resources/list`、`resources/templates/list`、`prompts/list` 返回 `nextCursor`；游标为 `base64url("p:<offset>")`，非法游标返回 JSON-RPC `-32602`（`invalid_cursor`）。
  - **上下文工具**：`ToolContext` + `ContextToolHandler` + `ToolRegistration::with_context(...)`；可访问工具名 / 请求 ID / 客户端信息 / 协议版本 / 请求 `_meta` / 进度令牌 / 任务 ID / 取消令牌 / MRTR 回填（`inputResponses` / `requestState`）；支持进度通知、结构化日志、取消检测；旧协议（< `2026-07-28`）保留服务端主动 elicitation / sampling / roots，现代协议走 MRTR `input_required` + `input_responses` / `request_state`。
  - **通知与订阅**：`notifications/tools|resources|prompts/list_changed`、`notifications/resources/updated`；旧协议 `resources/subscribe` + `subscriptions/listen`。
  - **日志 / elicitation 开关**：`logging.enabled`、`elicitation.enabled`。
  - **任务扩展**：`tasks{enabled,pollIntervalMs,ttlMs}` 接入 rmcp TaskManager（`tasks/get|update|cancel`）；客户端声明 tasks 能力时 `tools/call` 物化为任务。
  - **状态能力快照**：`status_json()["capabilities"]` 扩展 tools / resources / prompts / completion / logging / tasks / elicitation / pagination / notifications / subscriptions / context / rateLimit / audit / rbac / jwt / tls / mtls。
- **对等与企业级安全（P1）**：
  - **RBAC 静态主体**：`auth.principals=[{name,token,scopes}]`；`*` 全权、`tools:*` 前缀通配、其余精确匹配；无权限返回 HTTP 403 `egmCode:PERMISSION_DENIED`，`reason:scope_required:<scope>`。RPC 方法 → scope 映射见 `egm-host/src/rbac.rs`。
  - **JWT Bearer**：`auth.jwt`（HS256 / RS256 / ES256，ring 实现，无外部 JWT crate）；校验 `exp` / `nbf` / `iss` / `aud` / scope claim；错误前缀 `jwt_malformed` / `jwt_unsupported_alg` / `jwt_bad_signature` / `jwt_expired` / `jwt_not_yet_valid` / `jwt_bad_issuer` / `jwt_bad_audience` / `jwt_missing_key` / `jwt_invalid_key`。
  - **OAuth 受保护资源元数据**：`oauth.protectedResource{resource,authorizationServers,scopesSupported}`；暴露 `GET /.well-known/oauth-protected-resource`；401 响应带 `WWW-Authenticate: Bearer resource_metadata="<path>"`。
  - **TLS / mTLS**：`tls{enabled,certPath,keyPath,clientCaPath,clientAuth}`；`clientAuth` ∈ `none|optional|require`；rustls 0.23 ring provider。
  - **限流**：`rateLimit{enabled,requestsPerSecond,burst,perToken}`；令牌桶，按主体分桶或全局共享桶；超限 429 + `Retry-After` + `10004 RATE_LIMITED`。
  - **审计**：`audit{enabled,capacity,persistPath}`；HTTP 级与工具级记录；主体仅存指纹 `sha256:12hex`；`RunningServer::audit_tail` / `EgmServer::audit_tail` / Kotlin `auditTail()`；`status_json()["audit"]`。
  - **错误码表**：`10001` 未认证（401）/ `10002` 拒绝（403）/ `10003` 并发满（503）/ `10004` 限流（429）/ `10005` body 过大（413）；字符串语义码在 `data.egmCode`。
- **对等 Kotlin API**：
  - `EgmToolInfo` 增 `outputSchema` / `meta`；`@EgmTool` 增 `outputSchema` / `meta`（`meta` 必须为 JSON 对象，扫描期解析失败抛 `EgmException`）。
  - 新注解 `@EgmResource(uri,name,title,description,mimeType)`（装配期静态求值一次，无运行期回调）与 `@EgmPrompt(name,title,description)`（参数全为 `String`，无参静态求值为一条 `user` 消息）。
  - `EgmPrincipal` / `EgmOAuthProtectedResource`；Builder 新增限流 / 审计 / 任务轮询与 TTL / TLS / JWT / 主体 / OAuth 元数据 / 分页 / 日志 / elicitation / 空闲超时 / Origin 与路径白名单字段。
  - `EgmServer.auditTail(limit)`；`EgmStatus` 增 `scheme` / `tls` / `capabilities` / `metrics` / `audit` / `security`；`EgmClientPrompt.build(..., scheme)` 支持 `https` 方案。
  - Rust `ToolInfo` 增 `meta` / `has_context`；`tools/list` 透出 `outputSchema` / `annotations` / `_meta`。
- **可观测性与运维（P2）**：`ServerMetrics` / `metrics_json()`；`status_json()["metrics"]` / `["security"]` / `scheme` / `tls` 字段；CI（`.github/workflows/ci.yml`：Rust fmt / clippy / test / doc + Android JDK 17）；协议兼容矩阵（`egm-core/tests/protocol_compat.rs`，5 个协议版本 `2024-11-05` / `2025-03-26` / `2025-06-18` / `2025-11-25` / `2026-07-28`）；健壮性模糊（`robustness_fuzz.rs`）；端到端（`features_e2e.rs`）；多 ABI（`ABIS` 环境变量，`android/build-rust.sh`）。

### Changed

- 版本全链升 `0.10.0`：Rust workspace 三 crate / `Cargo.lock`、Android AAR / POM、本地 maven、`EgmServer.Builder.version` 默认值、发布脚本与验收脚本。
- **兼容性（需迁移，非无感升级）**：
  - **Rust 源级不兼容**：`EgmHandler::new` 由 3 参变为 5 参；`ToolRegistration` / `ToolInfo` / `ToolEntry` 新增公开字段；旧网络 API / 字段已移除。v0.9 按结构体字面量构造 `ToolRegistration` 的代码需迁移到 `ToolRegistration::new(...)` 链式构造器（`.with_title` / `.with_output_schema` / `.with_annotations` / `.with_meta`）。
  - **Kotlin 源码兼容 / 二进制兼容边界**：既有调用方式与配置路径为扩展而非替换（`listTools()` / `list_tools()`、`EgmClientPrompt.build(..., scheme)` 保留旧重载，`Builder` 仅新增可变字段），按常规 Kotlin SDK 口径视为二进制兼容；但 `EgmToolInfo` / `EgmStatus` 是 data class，新增字段虽有默认值使源码兼容，主构造与 `copy` 描述符仍随字段变化，预编译消费方需随新 AAR 重新编译（非源码不兼容）。
  - **默认行为变更**：`pagination.pageSize` 默认 `50`；超过 50 条的列表会返回 `nextCursor`，旧客户端需处理游标，或显式设 `pageSize=0` 关闭分页。
  - 0.10.1 在 0.10.0 基础上为**加法式兼容**（新增 `notifyResourceUpdated(uri)` / `auditPersistPath` / `RunningServer::notify_resource_updated` 等），但其安全与校验行为收紧（RBAC 空 scopes 默认拒绝、非对象请求 400、严格配置校验等），见 0.10.1 段。

### 发布资产（0.10.0）

- `EGM-0.10.0.aar`
- `EGM-0.10.0-maven.zip`
- `EGM-0.10.0-src.tar.gz`
- `EGM-CHANGELOG-v0.10.0.md`
- `EGM-SHA256SUMS-v0.10.0.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## skill V3.1.0 (2026-12-30)

- **清理 skill 冗余与过期能力描述**：删除网络模式/旧字段/回环专用标记等过期历史说明与重复段落，保留当前 SDK 事实、宿主契约、流程、坑表与红线。
- **新增工具列表 API 事实**：Kotlin `EgmServer.listTools()` / `Builder.listTools()` → `List<EgmToolInfo>`；Rust `EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` / `SharedRegistry::list_tools()` → `Vec<ToolInfo>`；同步 0.9.0 版本与 `egmctl` 校验文案。

## 0.9.0 (2026-12-30)

> **新增宿主侧工具列表 API + 全仓清理冗余/过期描述**：SDK 除 MCP 协议 `tools/list` 外，新增进程内 `listTools()` / `list_tools()` 返回完整工具描述；清理文档与 skill 中对已移除能力、旧字段和重复条款的冗余说明。

### Added

- **Kotlin 工具列表 API**：
  - `EgmToolInfo(name, title, description, inputSchema, readOnly, destructive, idempotent, openWorld)`：对应 MCP `tools/list` 的 Tool 项。
  - `EgmServer.listTools(): List<EgmToolInfo>` 与 `EgmServer.Builder.listTools(): List<EgmToolInfo>`：扫描 Builder 工具持有类，返回声明顺序的完整工具描述，不启动服务、不发起网络请求。
  - `consumer-rules.pro` 保留 `EgmToolInfo`。
- **Rust 工具列表 API**：
  - `ToolInfo`（name / title / description / input_schema / output_schema / annotations，不含回调，实现 `Serialize`）。
  - `SharedRegistry::list_tools()`、`EgmServerBuilder::list_tools()`、`EgmServer::list_tools()`，按工具名排序。
- **测试**：Kotlin `EgmToolListTest`（Builder/Server 返回工具顺序、描述、Schema、annotations、空列表）；Rust `registry::tests::list_tools_returns_sorted_metadata_without_handlers`。
- **文档与 skill**：README / SPEC / ANDROID / CORE-API / NETWORK-ACCESS / 各 crate README 增加工具列表 API 说明；删除重复条款及已移除能力的历史描述；`egm` skill 升 `V3.1.0` 并同步双副本。

### Changed

- 版本全链升 `0.9.0`：Rust workspace 三 crate / `Cargo.lock`、Android AAR / POM、本地 maven、`EgmServer.Builder.version` 默认值、发布脚本与验收脚本。
- 无 breaking：既有 API 与行为保持不变；`listTools()` / `list_tools()` 为新增能力。

### 发布资产（0.9.0）

- `EGM-0.9.0.aar`
- `EGM-0.9.0-maven.zip`
- `EGM-0.9.0-src.tar.gz`
- `EGM-CHANGELOG-v0.9.0.md`
- `EGM-SHA256SUMS-v0.9.0.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## skill V3.0.0 (2026-12-29)

- **`egm` skill 重构为「薄 skill + CLI」**（V2.1.0 → V3.0.0）：新增零依赖 CLI `skills/egm/egmctl.py`（安装软链 `~/.local/bin/egmctl`），提供 `info / preflight / verify / build-rust / build-android / package / validate-addresses / validate-config`；固定事实、版本核对、构建验收与地址/配置校验交 CLI，skill 只保留职责边界、判断流程、宿主接入契约与红线；仓库/安装副本同步，`egs-lint` PASS。

## skill V2.0.0 (2026-12-29)

- **`egm` skill 重建为纯 EGM SDK 对接手册**（V1.8.0 → V2.0.0）：按 EGM 0.6.0 源码/文档核对并补齐 Kotlin/Rust 公共 API、`AutoCloseable`、`addTools`、JSON `from_config_json`、`EgmStatus`/`EgmClientPrompt` 细节、工具入参 Schema 与返回值契约、Host 403 等排障项；触发词去掉泛 MCP 项，MCP 接入/端口治理仍指引到 `mcp-link`、设备连通指引到 `eglink`；双副本同步，`egs-lint` PASS。

## skill V1.8.0 (2026-12-29)

- **`egm` skill 收窄为只负责 EGM 服务端 SDK**（V1.7.1 → V1.8.0）：移除 MCP 接入/连接、MCP 客户端/探针配置、端口校验与端口档案 `~/.egm/mcp-ports.md` 职责与坑表；这些通用能力拆分到新 skill `mcp-link`（V1.0.0，端口档案迁至 `~/.mcp/mcp-ports.md`）。
- `egm` 遇 MCP 接入/客户端/探针/端口治理需求时指引到 `mcp-link`；双副本同步，`egs-lint` PASS。

## 0.8.0 (2026-12-29)

> **纯 SDK + 前置校验 API + 宿主接入契约**：新增 `EgmNetworks.validateBindAddresses(raw)` 供宿主在
> 保存配置前校验（错误文案与 Builder 一致）；`Builder.validate()` / `buildConfigJson()` 统一复用。
> 明确宿主接入契约：`bindAddresses` 默认 `["127.0.0.1"]` 只是初始 / 未配置默认；清空必须为真正的
> 0 项（不得「伪清空」或自动回填 `127.0.0.1`）；空列表保存必须失败；宿主应提供保存按钮（未保存不生效）
> 与空选保存错误弹窗。SDK 不提供 UI / 保存按钮 / 弹窗，也不提供回环专用开关。

### Added

- **`EgmNetworks.validateBindAddresses(raw: List<String>): List<String>`**（Kotlin 公共 API）：
  - 逐项调用 `validateIpLiteral`（拒绝 `0.0.0.0`、IPv6、方括号、主机名、链路本地 `169.254.0.0/16`、
    组播 `224.0.0.0/4`、广播 `255.255.255.255`、非法 IPv4，非法项透传明确错误），返回规范化 IPv4
    列表（去重、保持输入顺序）。
  - 空列表抛 `EgmException`，文案与 Builder 现有空列表报错一致：
    `builder.bindAddresses 不能为空：至少需要一个具体 IPv4 地址，实际 [...]`。
  - KDoc 写明用途：宿主保存前校验 / 弹窗提示使用；默认值仅初始配置；清空必须为空、不得自动回填
    `127.0.0.1`；SDK 不提供 UI / 保存按钮 / 弹窗。
- **宿主接入契约（SDK 不提供 UI）**（文档 + 测试 + skill 同步）：
  - 单一多选 IPv4 列表；`127.0.0.1` 只是普通一项（无回环专用字段 / 开关 / 入口 / 标记）。
  - `bindAddresses` 默认 `["127.0.0.1"]` 只是初始 / 未配置默认，不是清空后的回填值；清空 = 0 项（真正
    的空列表），不得「伪清空」或自动补回 `127.0.0.1`；空列表保存必须失败（`validateBindAddresses` /
    `build()` / `start()` 报错并阻止保存 / 重启）。
  - 宿主应提供保存按钮（未保存不生效）与空选保存错误弹窗；全选 / 清空是宿主对同一列表的操作。
  - SDK 只提供 `EgmNetworks.list()` + `EgmNetworks.validateBindAddresses(...)` 做选择与保存前校验，
    不提供 UI / 保存按钮 / 弹窗。

### Changed

- **`EgmServer.Builder.validate()` 与 `buildConfigJson()` 统一复用 `EgmNetworks.validateBindAddresses`**：
  空列表与非法地址的报错文案、去重保序行为在 `validateBindAddresses` / `build()` / `start()` / 配置序列化
  四处完全一致；Builder 原有报错文案与对外行为不变。
- **测试**：`EgmNetworksTest` 新增 `validateBindAddresses` 用例（多 IP 去重保序含空白规范化、空列表报错
  含字段名 / 实际列表 / 提示、拒绝 `0.0.0.0` / IPv6 / 方括号 / 主机名 / 链路本地、Builder 与
  `validateBindAddresses` 空列表报错文案一致）；保留 0.7.0 `isLoopback` 移除检查（反射 + AAR class
  字节校验）；JVM 冒烟 / 状态测试版本夹具同步 `0.8.0`。
- **版本与同步**：SDK 升 `0.8.0`（Rust workspace 三 crate / `Cargo.lock`、Android AAR / POM 坐标、本地
  maven 仅保留 `0.8.0`、`EgmServer.Builder.version` 默认 `0.8.0`、README / docs / 各 crate README /
  脚本与基线同步）；`egm` skill 对齐 `0.8.0` 并升 `V2.1.0`（补 `validateBindAddresses` 与宿主接入契约，
  双副本同步，`egs-lint` PASS）。
- 版本口径：Rust workspace 全部 crate `0.8.0`；Android AAR 坐标 `com.elegantgeek.egm:egm:0.8.0`；
  `EgmServer.Builder.version` 默认 `0.8.0`；`egm` skill `V2.1.0`。
- 本地 maven 只保留 `0.8.0`（删除 `0.7.0` 目录并重写 metadata / 校验和），零历史版本残留。
- 无 breaking：`EgmNetworkAddress`（0.7.0 已去 `isLoopback`）、`bindAddresses`、JSON `network.addresses`、
  `status`、Host / Origin 白名单、`EgmClientPrompt`、Rust API 均与 0.7.0 一致。

### 发布资产（0.8.0）

完成 Rust 与 Android 构建后执行 `bash scripts/package-release.sh`，在 `dist/` 生成：

- `EGM-0.8.0.aar`
- `EGM-0.8.0-maven.zip`
- `EGM-0.8.0-src.tar.gz`
- `EGM-CHANGELOG-v0.8.0.md`
- `EGM-SHA256SUMS-v0.8.0.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## 0.7.0 (2026-12-29)

> **纯 SDK 只暴露「多选具体 IPv4 地址列表」，不把 `127.0.0.1` 特殊化**：删除
> `EgmNetworkAddress.isLoopback` 公共字段（breaking）；`127.0.0.1` 只是可选地址列表里的普通一项，
> 不存在任何回环专用字段 / 开关 / 入口 / 标记。SDK 只提供「可选 IPv4 列表 + 选中地址校验 / 绑定」；
> 宿主自行把 `EgmNetworks.list()` 展平成单一多选列表，并实现全选 / 清空等列表操作；SDK 不提供 UI。

### Breaking

- **Kotlin `EgmNetworkAddress` 移除公共 `isLoopback` 字段**：构造签名改为
  `EgmNetworkAddress(address: String, interfaceName: String, displayName: String)`；保留
  `address` / `interfaceName` / `displayName` 与 `endpoint(port, path)`。数据类失去
  `isLoopback` 属性，外部解构 / `copy(... isLoopback = ...)` / 读 `isLoopback` 需迁移（见下）。

### Changed

- **网络口径（单一多选地址范围，纯 SDK 无 UI）**：
  - SDK 只提供「可选 IPv4 列表（`EgmNetworks.list()`）+ 选中地址的校验 / 绑定
    （`EgmServer.Builder.bindAddresses`，默认 `["127.0.0.1"]`，多选、去重保序、空列表报错、拒绝
    `0.0.0.0`）」。`127.0.0.1` 与其它地址同构，无回环专用字段 / 开关 / 入口 / 标记。
  - 宿主自行把 `EgmNetworks.list()` 展平成单一多选列表，并由宿主实现「全选 / 清空」等列表操作；
    SDK 不提供 UI，也不提供单独的 `127.0.0.1` 回环开关或专用 API。
  - `EgmNetworks.list()` 行为不变：包含 `lo` 的 `127.0.0.1`、只枚举 up 接口的具体 IPv4（含局域网 /
    VPN / `tailscale0` / `tun0` / easytier 虚拟网卡）、按地址去重、过滤 `0.0.0.0` / 链路本地 / 组播 /
    广播、异常回退含 `127.0.0.1` 的列表；`EgmNetworkInterface` 分组保留。`validateIpLiteral` 规则不变。
  - `EgmServer.Builder.bindAddresses` 模型、JSON `network.addresses`、`status`（无 `mode`、`addrs`
    只输出实际绑定具体 IP）、Host / Origin 白名单推导、`EgmClientPrompt` 行为均不变（`0.6.0` 既有权重）。
- **测试**：`EgmNetworksTest` 不再依赖 `isLoopback`，改为断言 `127.0.0.1` 出现在普通地址列表中、
  三项构造与列表项等价、反射确认 `EgmNetworkAddress` 无含 `loopback` 的字段；`EgmNetworks` 枚举与校验
  单测保持；Android JVM 测试与 JVM 冒烟中的版本夹具同步 `0.7.0`。
- **版本与同步**：SDK 升 `0.7.0`（Rust workspace 三 crate、AAR / POM 坐标、本地 maven 仅保留 `0.7.0`、
  README / docs / 各 crate README / 脚本与基线同步）；`egm` skill 对齐 `0.7.0` 事实并升 `V2.0.1`
  （双副本同步，`egs-lint` PASS）。
- 版本口径：Rust workspace 全部 crate（`egm-core` / `egm-host` / `egm-jni`）`0.7.0`；Android AAR 坐标
  `com.elegantgeek.egm:egm:0.7.0`；`EgmServer.Builder.version` 默认 `0.7.0`；`egm` skill `V2.0.1`。
- 本地 maven 只保留 `0.7.0`（删除 `0.6.0` 目录并重写 metadata / 校验和），零历史版本残留。

### 迁移（0.6.0 → 0.7.0）

- Kotlin `EgmNetworkAddress("127.0.0.1", "lo", "lo", isLoopback = true)` →
  `EgmNetworkAddress("127.0.0.1", "lo", "lo")`；需要展示/区分时由宿主按地址自行判断（如
  `address == "127.0.0.1"` 或 `address.startsWith("127.")`），SDK 不再提供该标记。
- 宿主如曾把 `127.0.0.1` 单独做成「监听回环」开关 → 改为把 `EgmNetworks.list()` 展平成单一多选列表，
  由宿主实现全选 / 清空；`127.0.0.1` 只是列表里的普通一项。
- Rust / JSON / `EgmServer` / `EgmStatus` / `EgmClientPrompt` / `EgmNetworks.list()` API 与 0.6.0 一致，
  无需改动。

### 发布资产（0.7.0）

完成 Rust 与 Android 构建后执行 `bash scripts/package-release.sh`，在 `dist/` 生成：

- `EGM-0.7.0.aar`
- `EGM-0.7.0-maven.zip`
- `EGM-0.7.0-src.tar.gz`
- `EGM-CHANGELOG-v0.7.0.md`
- `EGM-SHA256SUMS-v0.7.0.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## 0.6.0 (2026-12-28)

> **彻底移除 All / `0.0.0.0` 网络模式**：只保留「多选具体 IPv4 地址列表」绑定（默认 `["127.0.0.1"]`）。
> `EgmNetworkMode` / `Selected` / `All` 概念、`listen_all()` / `listen_selected()` / `RunningServer::mode()`、
> JSON `network.mode` / `network.selectedIps`、`status.mode`、`All` 关闭 Host 白名单特例全部删除；
> 出现 `0.0.0.0` 一律明确拒绝并报迁移错误。

### Changed

- **网络模型（0.6.0 唯一模型：绑定具体 IPv4 地址列表）**：
  - Kotlin：删除 `EgmNetworkMode.kt`（`Selected` / `All` 不再存在）。`EgmServer.Builder.bindAddresses:
    MutableList<String>`（默认 `mutableListOf("127.0.0.1")`），`EgmServer.bindAddresses` 只读；多选、
    去重、保持顺序，空列表抛 `EgmException`；校验拒绝 `0.0.0.0`、IPv6、方括号、主机名、链路本地
    `169.254.0.0/16`、组播 `224.0.0.0/4`、广播、非法 IPv4；不自动叠加 `127.0.0.1`，未列出的地址端口不开。
    `EgmServer.Builder.version` 默认 `0.6.0`。`buildConfigJson` 只输出 `bind{port,path}` +
    `network.addresses`（显式 `JSONArray` 逐项写入），不再输出 `bind.address` / `mode` / `selectedIps`。
  - Rust：删除 `NetworkMode` 枚举与 `NetworkConfig.mode`/`selected_ips`；`NetworkConfig { addresses }`
    （默认 `["127.0.0.1"]`）。`EgmServerBuilder::bind_addresses(ips)` 多选具体 IPv4（`.network(...)`
    同效），删除 `listen_all()` / `listen_selected()` / `RunningServer::mode()`；导出
    `validate_bind_address` / `normalize_bind_addresses`。`bind_addr("0.0.0.0")` 不再进入通配模式，
    `start_http` 校验阶段明确报错（含 `0.0.0.0` 与 `0.6.0`）；`bind_addr` 仅在未显式设置网络时
    兼容推导地址列表，不覆盖显式 `network` / `bind_addresses`。
  - JSON：唯一网络配置为 `network: { "addresses": ["127.0.0.1", "192.168.1.5"] }`。旧 `network.mode`
    （`all` / `selected` / `loopback`）与 `network.selectedIps` 报迁移错误（含 `0.6.0` 与
    `network.addresses` 提示）；旧 `bind.address="0.0.0.0"` 同样报迁移错误；`bind.address` 兼容推导
    仅保留 `""`/`127.0.0.1`/`localhost` → `["127.0.0.1"]`、其余具体 IPv4 → `[该地址]`；`network.addresses`
    显式空数组报错，省略 `addresses` 沿用默认 `["127.0.0.1"]`。
  - egm-host `bind_http_listeners`：空列表或含 `0.0.0.0` 返回 `InvalidInput` 错误（0.6.0 已移除通配监听）。
- **`EgmNetworks`**：`list()` 继续包含 `127.0.0.1` 并列出 up 接口的具体 IPv4（含局域网 / VPN /
  `tailscale0` / `tun0` / easytier 虚拟网卡），过滤 `0.0.0.0` / 链路本地 / 组播 / 广播，去重，异常回退至少
  `127.0.0.1`；`validateIpLiteral` 继续拒绝 `0.0.0.0` 等，报错字段名改为 `builder.bindAddresses`。
- **status / 安全**：`EgmStatus` 删除 `mode` 字段；Rust `status_json()` 不再输出 `mode`，`addrs` 只返回
  实际绑定的具体 `ip:port`，`addr` 为首个绑定地址便利字段，绝不出现 `0.0.0.0`。Host 白名单始终只由
  实际绑定的具体 IP 推导（仅当绑定含 `127.0.0.1` 时允许 `localhost`），删除 `All` 关闭 Host 白名单特例
  （rmcp 始终 `with_allowed_hosts`）；Origin 白名单逻辑保留。
- **`EgmClientPrompt`**：`build(server)` 用 `status().addrs`；纯函数改为
  `build(addrs: List<String>, port: Int, path: String, token: String)`（去掉 `mode` 参数）；防御性过滤
  `0.0.0.0`，绝不出现 `0.0.0.0`；保留四段：固定头 + 端点（单行 / 多端点逐行）+ 单独一行
  `端口：<port>`（全局唯一）+ `Authorization: Bearer <token>`；无占位 / 可达性 / 网络模式 /
  `Content-Type` / `Accept` / 协议说明。
- **ProGuard**：`consumer-rules.pro` 移除 `EgmNetworkMode` / `EgmNetworkMode$*` keep 规则（其余公共 API
  keep 保留）。
- **测试**：删除全部 `All` / `0.0.0.0` 正向用例；新增拒绝 `0.0.0.0`（Builder / JSON `network.addresses` /
  `bind.address=0.0.0.0` / Rust config）、多选 `127.0.0.1` + 局域网 / 次要 IP（去重保序）、`status.addrs`
  与无 `mode`、提示词不含 `0.0.0.0`（含纯函数过滤）、Host 白名单仅由绑定具体 IP 推导（含 127.0.0.1 才
  允许 `localhost`）等回归；更新 `JvmSmokeTest`（新增多选 `127.0.0.1` + `127.0.0.2` 同端口双监听）、
  `EgmServerConfigJsonTest`、`EgmStatusTest`、`EgmServerValidationTest`、`EgmNetworksTest`、
  `RegistryReflectionTest` 与 Rust 单测。当前规模：Rust 单测 / 集成 47 通过 + doctest 2；Android JVM 单测 39。
- **版本与同步**：SDK 升 `0.6.0`（Rust workspace 三 crate、AAR/POM 坐标、本地 maven 仅保留 `0.6.0`、
  README / docs / 各 crate README / 脚本与基线同步）；`egm` skill 对齐 `0.6.0` 并升 `V1.7.1`（双副本同步，
  `egs-lint` PASS）。
- 版本口径：Rust workspace 全部 crate（`egm-core` / `egm-host` / `egm-jni`）`0.6.0`；Android AAR 坐标
  `com.elegantgeek.egm:egm:0.6.0`；`EgmServer.Builder.version` 默认 `0.6.0`；`egm` skill `V1.7.1`。
- 本地 maven 只保留 `0.6.0`（删除 `0.5.3` 目录并重写 metadata / 校验和），零历史版本残留。

### 迁移（0.5.x → 0.6.0）

- Kotlin：`networkMode = EgmNetworkMode.Selected(listOf("127.0.0.1", "192.168.1.5"))` →
  `bindAddresses = mutableListOf("127.0.0.1", "192.168.1.5")`；`EgmNetworkMode.All` 无替代，改为列出具体 IPv4。
- Rust：`.listen_selected([...])` → `.bind_addresses([...])`（或 `.network(NetworkConfig{addresses})`）；
  `.listen_all()` 无替代，改为列出具体 IPv4；`RunningServer::mode()` / `status_json()["mode"]` 删除。
- JSON：`network: { "mode": "selected", "selectedIps": [...] }` → `network: { "addresses": [...] }`；
  `network: { "mode": "all" }` / `bind.address: "0.0.0.0"` → 改为 `network.addresses` 列具体 IPv4。

### 发布资产（0.6.0）

完成 Rust 与 Android 构建后执行 `bash scripts/package-release.sh`，在 `dist/` 生成：

- `EGM-0.6.0.aar`
- `EGM-0.6.0-maven.zip`
- `EGM-0.6.0-src.tar.gz`
- `EGM-CHANGELOG-v0.6.0.md`
- `EGM-SHA256SUMS-v0.6.0.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## 0.5.3 (2026-12-28)

> **`EgmClientPrompt` 加回单独端口行**：在 0.5.2 极简三段（固定头 + 端点 + Authorization）基础上，
> 增加单独一行 `端口：<port>`，使提示词成为极简四段；整个提示词全局只出现一次端口行（单 / 多端点、
> `Selected` / `All` 均输出一次），端点 URL 内仍保留端口不变。仍不输出网络模式 / 可达性 / 占位 /
> 路径 / 请求头 / `Content-Type` / `Accept` / 协议步骤等额外说明。

### Changed

- **`EgmClientPrompt` 四段极简输出**：
  - 顺序固定为：固定头 `请帮我配置这个 MCP 服务（Streamable HTTP）：` → 端点（单端点写
    `端点：http://<addr>:<port><path>`；多端点先写 `端点：` 再逐行 URL）→ 单独一行
    `端口：<port>` → `Authorization: Bearer <token>`。
  - `端口：<port>` 无论单 / 多端点、`Selected` / `All` 均恰好输出一次；`build(server)` 取实际
    `status().port`（回退 `server.port`），纯函数重载取 `port` 参数。
  - 端点 URL 内端口保留；`Selected` 只出现勾选 IP，`All` 仍只出现 `0.0.0.0`；不加入占位替换、
    网络模式、可达性、路径块、请求头块、`Content-Type` / `Accept`、协议步骤等额外文字。
- **测试更新**：`EgmClientPromptTest` 与 `JvmSmokeTest` 精确断言 `Selected` 单 IP / 多 IP 与
  `All(0.0.0.0)` 均包含且仅包含一行 `端口：<port>`，其余输出保持极简。
- **版本与同步**：SDK 升至 `0.5.3`（Rust workspace、AAR/POM 坐标、本地 maven 仅保留 0.5.3、
  README/docs/CHANGELOG/脚本与基线同步）；`egm` skill 对齐 0.5.3 并升 `V1.5.5`（双副本同步，
  `egs-lint` PASS）。
- 版本口径：Rust workspace 全部 crate（`egm-core` / `egm-host` / `egm-jni`）`0.5.3`；
  Android AAR 坐标 `com.elegantgeek.egm:egm:0.5.3`；`EgmServer.Builder.version` 默认 `0.5.3`；
  `egm` skill `V1.5.5`。
- 本地 maven 只保留 `0.5.3`（删除 `0.5.2` 目录并重写 metadata / 校验和），零历史版本残留。

### Docs / skill

- **`egm` skill 升 `V1.6.2`（只改 skill / 文档，不改 SDK 代码）**：
  - 定位为 EGM 两大职责：A. EGM 服务端 SDK 对接；B. 所有 MCP 配置（MCP 接入/连接、客户端/探针配置、端口校验、按项目登记端口档案）；凡涉及配置 MCP 的请求均触发本 skill。
  - 入口门禁：每次使用 skill 第一步必须强制执行 MCP 端口校验与 `~/.egm/mcp-ports.md` 档案核对/修正/更新，不得跳过。
  - EGS 复核修正：坑表端口冲突步骤引用 `步 2` → `步 1` 对齐新流程；description 补明确负向边界「不用于通用 MCP 协议/概念问答」。
  - 端口档案改为 EGM skill 专属 `~/.egm/mcp-ports.md`（**必查必登记**，不再是可选）；首次从旧
    `~/.doubao/mcp-ports.md` 迁移 14 条记录（保留内容、不删旧文件）；记录列：项目/位置 · 端口 ·
    协议 · 地址/模式 · 来源 · 日期；增量合并，不删其它项目记录。
  - 流程新增强制「MCP 端口校验与登记」步骤（冲突证据 → 重选端口 → 改 EGM 配置 → 重新构建/启动 →
    复验实际绑定与 MCP 接入 → 更新档案；`port=0` 启动后按 `server.status()` 实际端口同规处理）与
    「MCP 接入」步骤（`EgmClientPrompt.build(server)` 四段接入词或客户端配置 + 探针验证）；
    未通过端口校验 / 未登记不得开始 MCP 接入。

### 发布资产（0.5.3）

完成 Rust 与 Android 构建后执行 `bash scripts/package-release.sh`，在 `dist/` 生成：

- `EGM-0.5.3.aar`
- `EGM-0.5.3-maven.zip`
- `EGM-0.5.3-src.tar.gz`
- `EGM-CHANGELOG-v0.5.3.md`
- `EGM-SHA256SUMS-v0.5.3.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## 0.5.2 (2026-12-27)

> **修复并发闸口缺口与 0.5.1 只读审查轻微项**：`session.maxConcurrent` 并发许可现在绑定到响应体
> 生命周期，覆盖工具真实执行期（含 SSE 流）；同时修复 status 字段契约、Bearer RFC 解析、token 熵源、
> `bind_addr` 覆盖显式网络配置、JNI 失败/锁中毒路径、Android `start()` 清理与校验、ProGuard keep 及
> 脚本硬编码路径，并补齐对应测试。仍为纯 MCP Server SDK：无 UI / demo / 非 MCP 组件。

### Fixed

- **S1 并发闸口覆盖工具真实执行期**：`egm-core` 的 `concurrency_layer` 改用 `PermitBody` 包装响应体并持有
  `OwnedSemaphorePermit`，许可直到响应体被消费完 / SSE 连接关闭才释放，不再在响应头返回时提前释放；
  `status_json().concurrentRequests` 反映真实在途请求，超限请求返回 503 `UNAVAILABLE`（`max_concurrent_reached`）。
  新增慢工具并发集成测试（`maxConcurrent=1` 时慢工具执行中计数=1、第二请求 503、释放后归 0）。
- **M1 / M2 status 契约统一**：移除未文档化的遗留 `endpoint` 字段；运行态 JSON 同时输出 `status:"running"`
  与 `running:true`，并同步 `docs/CORE-API.md`、`egm-jni/README.md` 与 `egm-core/README.md` 字段口径。
- **M3 Bearer 解析**：认证方案按 RFC 9110 / 6750 大小写不敏感，允许方案与 token 间多个空格 / 制表符；
  补单测与 HTTP 集成断言。
- **M4 Token 随机源**：`TokenVault` 优先 OS `getrandom`、其次 `/dev/urandom`；随机源全部不可用时
  fail-closed panic（`generate()`）或返回 `Err`（新增 `try_generate()`），不再用毫秒时间戳兜底。
- **M5 `bind_addr` 不覆盖显式网络配置**：`EgmServerBuilder` 记录网络配置是否已显式设置；
  `network()` / `listen_all()` / `listen_selected()` / JSON 含 `network` 键后，`bind_addr()` 不再重算网络模式；
  补调用顺序回归测试。
- **M6 JNI 健壮性**：`register_tool_impl` 仅在登记成功后写入 `registered`；`start_impl` 失败时清理 runtime /
  join、关闭已拉起的服务并恢复 builder（可重试），锁中毒/销毁竞态不再泄漏句柄；`create` 在 `LIVE`
  锁中毒时抛异常并返回 0，不返回未登记句柄；`stop` 清理 runtime。
- **M8 ProGuard**：`consumer-rules.pro` 增加 `-keep class com.elegantgeek.egm.EgmClientPrompt { public *; }`，
  重建 AAR 后 `proguard.txt` 同步保留。
- **M9 Android `start()` 异常清理**：`status` 解析移入 `try`，任一步失败立即 `destroy` 并清空 handle /
  callback / status / port / addr / addrs / isRunning。
- **M10 校验口径一致**：`Builder.validate()` 改为 `internal`，`start()` 开头重新执行与 `build()` 相同的完整校验
  （端口 / 路径 / 网络 / 并发 / 超时）；补 build 后改非法字段再 `start()` 被拒绝的单测。
- **M12 去硬编码路径**：`android/build-rust.sh` 通过 `ANDROID_NDK_HOME`/`ANDROID_NDK_ROOT` 或
  `ANDROID_HOME`/`ANDROID_SDK_ROOT` 下 `ndk/<version>` 自动探测 NDK；`scripts/verify.sh` 的已安装 skill
  副本通过 `EGM_USER_SKILL` 或 `$HOME` 推导，不写死 `/home/user/...`。

### Changed / Tests

- **M7 补测**：慢工具并发执行期/超限/释放集成测试、HTTP 层 Origin/Host 与 Bearer 大小写集成断言、
  `status_json` 字段契约测试、`EgmStatus.fromJson` 独立单测、`egm-jni` Rust 侧单测
  （payload 映射 / descriptor 解析）。
- **M11 版本与文档同步**：SDK 升至 `0.5.2`（Rust workspace、AAR/POM 坐标、本地 maven 仅保留 0.5.2、
  README/docs/CHANGELOG/脚本与基线同步）；`egm` skill 对齐 0.5.2 并升 `V1.5.3`（保留 V1.5.2 的
  Android `selectedIps` JSONArray 注意点等修订，双副本同步，`egs-lint` PASS）；`verify.sh` 增加
  README / CHANGELOG skill 版本一致性检查。
- 版本口径：Rust workspace 全部 crate（`egm-core` / `egm-host` / `egm-jni`）`0.5.2`；
  Android AAR 坐标 `com.elegantgeek.egm:egm:0.5.2`；`EgmServer.Builder.version` 默认 `0.5.2`；
  `egm` skill `V1.5.3`。
- 本地 maven 只保留 `0.5.2`（删除 `0.5.1` 目录并重写 metadata / 校验和），零历史版本残留。

### 发布资产（0.5.2）

完成 Rust 与 Android 构建后执行 `bash scripts/package-release.sh`，在 `dist/` 生成：

- `EGM-0.5.2.aar`
- `EGM-0.5.2-maven.zip`
- `EGM-0.5.2-src.tar.gz`
- `EGM-CHANGELOG-v0.5.2.md`
- `EGM-SHA256SUMS-v0.5.2.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## 0.5.1 (2026-12-27)

> **修复 0.5.0 `EgmClientPrompt` 过于啰嗦**：输出极简化为“固定头 + 端点 + Authorization”，
> 端点严格按 `addrs` 集合去重、保序原样输出，不再按网络模式分支、不再过滤 / 替换 `0.0.0.0`、
> 不再生成占位或附加任何解释文字。其余 0.5.0 纯 SDK 网络两模式、地址统一入口与强制鉴权口径不变。
>
> **修复 Android 真机 Selected 模式启动失败**：`EgmServer` 生成 JNI 配置时改用显式
> `org.json.JSONArray` 写入 `selectedIps`，避免 Android `org.json` 将 Kotlin `List`
> 序列化成字符串导致 Rust 报 `network.selectedIps must be an array of IP strings`。

### Changed

- **`EgmClientPrompt` 输出极简化**：
  - 第一行固定 `请帮我配置这个 MCP 服务（Streamable HTTP）：`。
  - 端点严格按 `addrs` 输出（去重、保持顺序）：`Selected` 勾选了哪些 IPv4 就只出现哪些 IP；
    `All` 原样出现 `http://0.0.0.0:<port><path>`，不过滤 `0.0.0.0`、不生成 `<本机局域网 IPv4>`
    占位、不额外出现任何其它 IP。
  - 单个端点写成 `端点：http://<addr>:<port><path>`；多个端点写成 `端点：` 后逐行列出每个 URL。
  - 最后一行仅保留 `Authorization: Bearer <token>`。
  - 删除网络模式说明、可达性说明、替换占位说明、`端口：`、`路径：`、`请求头：` 块、
    `Content-Type`、`Accept`、协议接入步骤（`initialize` / `Mcp-Session-Id`）及任何其它解释文字。
- **`build(server)`**：直接使用实际 `status().addrs`（仅当 `addrs` 为空时由 `addr` / `port` 兜底）。
- **`build(mode, addrs, port, path, token)`**：保留签名兼容，但不再对 `mode` 做特殊分支，只按
  `addrs` 输出端点。
- **修复 Android 真机 `Selected` 模式网络配置序列化**：
  - `EgmServer.buildConfigJson`（改为 `internal` 便于单测）不再把 `normalizedIps` 直接传给
    `JSONObject.put`，改为显式构造 `JSONArray` 并逐个 `put(String)` 写入 `selectedIps`。
  - 原因：Android 系统 `org.json.JSONObject.put(String, Object)` 对 Kotlin / Java `List`
    会按 `List.toString()` 序列化成字符串，而本地 JVM `org.json` 不暴露该差异，导致真机
    Rust 侧报 `network.selectedIps must be an array of IP strings`。
  - `All` 模式仍只写 `mode=all`，不发送 `selectedIps`。
  - 新增 `EgmServerConfigJsonTest` 回归：断言 `Selected` 单 / 多 IP（含去重保序）生成的
    `selectedIps` 为 `JSONArray` 且原始 JSON 为数组形态，`All` 不输出 `selectedIps`。
- 新增 / 更新单测：`EgmClientPromptTest` 与 JvmSmokeTest 精确断言 `All` 输出为
  `端点：http://0.0.0.0:<port>/mcp` + `Authorization`，且 `Selected` 单 / 多地址只出现勾选 IP，
  不出现占位、网络模式、可达性、端口 / 路径 / 请求头 / 协议说明等额外文字。
- 版本口径：Rust workspace 全部 crate（`egm-core` / `egm-host` / `egm-jni`）`0.5.1`；
  Android AAR 坐标 `com.elegantgeek.egm:egm:0.5.1`；`EgmServer.Builder.version` 默认 `0.5.1`；
  `egm` skill `V1.5.1`。
- 本地 maven 只保留 `0.5.1`（删除 `0.5.0` 目录并重写 metadata / 校验和），零历史版本残留。

### 发布资产（0.5.1）

完成 Rust 与 Android 构建后执行 `bash scripts/package-release.sh`，在 `dist/` 生成：

- `EGM-0.5.1.aar`
- `EGM-0.5.1-maven.zip`
- `EGM-0.5.1-src.tar.gz`
- `EGM-CHANGELOG-v0.5.1.md`
- `EGM-SHA256SUMS-v0.5.1.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

## 0.5.0 (2026-12-27)

> **纯 SDK 网络口径收敛**：网络模式只保留 `Selected(ips)` / `All` 两种，彻底移除独立
> `Loopback` 模式；`Selected` 只绑定勾选的 IPv4 地址（去重），不再自动叠加 `127.0.0.1`；
> 默认值为 `Selected(["127.0.0.1"])`。恢复纯 SDK 的 `EgmClientPrompt` 一键 AI 接入提示词 API。
> SDK 仍保持纯 SDK：无任何 UI / Compose，无 demo / 示例工程 / 安装包。

### Added

- **恢复 `EgmClientPrompt`（纯 SDK，无 UI）**：位于 `com.elegantgeek.egm` 公共包，提供
  `build(server)` 与纯函数重载 `build(mode, addrs, port, path, token)`；输出一段通用、可直接
  复制粘贴给 AI 的 Streamable HTTP MCP 接入提示词（含端点 / 地址、路径、Token，以及 `All`
  模式的可达性提示）。不依赖任何网卡枚举 API；仅此一个通用模板，不提供 JSON 配置模板。
- `EgmNetworks.list()` 成为唯一 IPv4 地址枚举入口：包含本机 `127.0.0.1` 普通选项，
  全局按地址去重；枚举异常时至少返回含 `127.0.0.1` 的安全列表。

### Changed / Breaking changes

- **Rust `NetworkMode` 只剩 `Selected` / `All`**：默认 `Selected` + `selected_ips=["127.0.0.1"]`；
  `resolve_listen_ips()` 对 `Selected` 只返回勾选地址（校验、去重，**不再自动加 `127.0.0.1`**），
  空列表或非法 IP 报错；`All` 只返回 `0.0.0.0` 并忽略 / 清空 `selected_ips`。
- **Kotlin `EgmNetworkMode` 只剩 `Selected(ips)` / `All`**：`EgmServer.Builder.networkMode`
  默认 `Selected(listOf("127.0.0.1"))`；`build()` 校验 `Selected` 非空且均为合法 IPv4 字面量；
  `All` 忽略选择列表（宿主可隐藏地址选择行，SDK 不提供 UI）；`status().mode` 只上报
  `selected` / `all`；`EgmServer.Builder.version` 默认 `0.5.0`。
- **配置 JSON**：`network.mode` 只接受 `selected` / `all`；显式 `network.mode="loopback"` 会
  返回明确迁移错误（提示改用 `network.mode="selected"` + `network.selectedIps=["127.0.0.1"]`）。
  `network.mode="selected"` 显式给出空 `selectedIps: []` 直接报错；省略 `selectedIps` 沿用默认
  `["127.0.0.1"]`；`network.mode="all"` 忽略并清空 `selectedIps`。未配置 `network` 时旧
  `bind.address` 兼容推导保留：`127.0.0.1` / `localhost` → `selected["127.0.0.1"]`，
  `0.0.0.0` → `all`，其他 IPv4 → `selected[该地址]`。
- **Host 白名单语义同步**：`Selected` 模式只由实际绑定 IP 推导 Host 白名单，仅当绑定地址含
  `127.0.0.1` 时才允许 `localhost` 别名；`All` 模式沿用关闭 Host 白名单的风险策略（强制
  Bearer token + 可选 Origin 白名单缓解）。
- **`EgmNetworks` 统一入口**：删除 `loopback()` 与 `allAddresses()` 独立入口；`list()` 现在
  包含 `127.0.0.1` 且不重复；`isSelectableAddress()` 允许 IPv4 回环地址；`validateIpLiteral()`
  保留严格 IPv4 校验（接受 `127.0.0.1`，拒绝 IPv6 / 主机名 / `0.0.0.0` / 链路本地 / 组播 / 广播）。
- 版本口径：Rust workspace 全部 crate（`egm-core` / `egm-host` / `egm-jni`）`0.5.0`；
  Android AAR 坐标 `com.elegantgeek.egm:egm:0.5.0`；`egm` skill `V1.5.0`。
- 本地 maven 只保留 `0.5.0`（移除 `0.4.0` 目录并重写 metadata / 校验和），零历史版本残留。

### Migration

- JSON 配置 `{"network":{"mode":"loopback"}}` → 改为
  `{"network":{"mode":"selected","selectedIps":["127.0.0.1"]}}`，或直接省略 `network`
  （默认即 `Selected(["127.0.0.1"])`）。
- Kotlin `EgmNetworkMode.Loopback` → `EgmNetworkMode.Selected(listOf("127.0.0.1"))`（即默认值）。
- Rust `.listen_loopback()` → 不调用（默认即 `Selected(["127.0.0.1"])`）或显式
  `.listen_selected(["127.0.0.1"])`。
- `EgmNetworks.loopback()` / `allAddresses()` → 统一使用 `EgmNetworks.list()` 并按需展平
  `addresses`。

### 发布资产（0.5.0）

完成 Rust 与 Android 构建后执行 `bash scripts/package-release.sh`，在 `dist/` 生成：

- `EGM-0.5.0.aar`
- `EGM-0.5.0-maven.zip`
- `EGM-0.5.0-src.tar.gz`
- `EGM-CHANGELOG-v0.5.0.md`
- `EGM-SHA256SUMS-v0.5.0.txt`

验收命令：`bash scripts/verify.sh`（纯 SDK 全量验收，FAIL=0 为通过）。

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
