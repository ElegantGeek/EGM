# EGM Skill 开发文档（交接版）

> 用途：把本文全文交给另一个对话，让它为 **EGM（Elegant Geek MCP Server SDK）** 项目开发一个专用 skill（`egm`）。
> 对应项目版本：EGM v0.1.0 最终版（复核 B=0 / M=0，最终版 APK 已真机复测 5/5）。
> 生成日期：2026-12-21。

---

## 0. 一句话任务

按 **EGS V3.4.3** 元规范（`/home/user/.doubao/agent_mode/workspace/.user_skills/egs/SKILL.md`，先完整读原文）新建一个 skill `egm`，专门对接 **EGM — Elegant Geek MCP Server SDK v0.1.0**：指导执行 AI 在 Android App / Rust 项目里接入 EGM、写业务工具、配置服务端、构建、验证与排障。

- 只交付一个 skill 文件（单文件，不建 references/scripts），不要改 EGS，不要碰 EGM 项目源码。
- 如果另一个对话能访问同一台机器的 EGM 目录（`/home/user/Doubao/chats/38460822811982338/EGM/`），开发前先核对本文与项目文档；以下事实均已对照最终版文档/源码。

---

## 1. 落盘与交付要求

| 项 | 要求 |
| --- | --- |
| 目标路径 | `<skill_root>/egm/SKILL.md`（本机 skill_root=`/home/user/.doubao/agent_mode/workspace/.user_skills`，落盘前按 EGS 确认） |
| 形式 | 只写 `SKILL.md` 一个文件；不建 references/scripts、不引用外部文件；机器相关路径用占位或运行时探测，不写死绝对路径 |
| Frontmatter | 只写 Agent Skills 规范字段：`name`（= 目录名 `egm`，小写/数字/单连字符）、`description`（双引号、≤1024 字、以 `V1.0.0 · …` 开头、含 `触发词：…` 与误触边界「仅当…；不用于…」）、`metadata`（全字符串：`version` / `category` / `tags` / `owner`） |
| 读者 | 只有执行 AI（AI-first），不是人类说明文；遵守三律：L1 极简、L2 强逻辑顺序、L3 边界内放权 |
| 正文长度 | EGS 建议尽量 ≤60 行（模板/代码块/表不计；超了要在汇报里写明原因） |
| 试跑 | 按 EGS `TR` 做 2–3 条真实口吻 prompt 的有/无对比（至少 1 条来自用户原话或边界外请求）；未做就如实写「未试跑」 |
| 汇报 | 落盘路径、关键取舍、试跑结论、EGS 自检结果 |

### 建议触发词与边界（可改写，但要覆盖且防误触）

- 应触发：EGM、Elegant Geek MCP Server SDK、`@EgmTool`、`EgmServer`、`egm-core`、`egm-jni`、给 Android App 接 MCP 服务端、用 EGM 写 MCP 工具、EGM AAR / demo 排障。
- 不触发 / 不越界：EGM Client SDK（客户端侧另开项目，只有调研文档）、通用 MCP 协议问答、MT 管理器 MCP 操作（已有 `mmcp` skill）、Android 后台保活（已有 `egk` skill）、旧 `rmcp` skill（已弃用/禁用，不要恢复或引用）。

---

## 2. EGS 硬约束备忘（仍以 SKILL.md 原文为准）

- 读者铁律：唯一读者是执行 AI；能一词代替就一词，每句必须改变一个决定；一句能说清不写两句。
- 三律：`L1 极简即极客` > `L2 强逻辑顺序` > `L3 边界内放权`（只写目标、边界、判据、红线，怎么做放给执行 AI）。
- 键：信息键 `T` 目标 skill / `B` 样板（最相近的 1–2 个 skill，如 `mmcp`、`egk`，可参考风格但不要照抄内容）/ `X` 约束与事实 / `E` 环境；规则键 `FM` / `EDIT` / `OUT` / `SAFE` / `TR`。
- `SAFE`：不编造。未实测不写成实测，未知标「待实测」或问；实测若撑爆上下文交子代理，只带结论回主上下文。
- `OUT`：只写 `<skill_root>/<name>/SKILL.md` 这一个文件；写失败报错因与尝试路径，不伪造成功。
- 自检 1–6 条 EGS 与产出物同过；7–8 条只针对产出物（触发判读、试跑）。

---

## 3. 项目事实底座（EGM v0.1.0 最终版）

### 3.1 定位与边界

- **EGM = Elegant Geek MCP Server SDK**：面向 Android（兼顾桌面 / 测试）的通用 **MCP 服务端 SDK**。
- 只做 MCP 协议/服务自身能力 + 中间件 + 宿主层基础件，**不内置任何业务工具**；业务工具由宿主 App / 上层集成方注册。
- 协议底座：官方 Rust SDK **rmcp 3.16**（server 侧），不自研 JSON-RPC / schema / 传输，不 fork rmcp。
- 版本 `0.1.0`，许可证 Apache-2.0。
- 范围外：前台保活 / 通知渠道（宿主或专门项目负责，SDK 不内置 `EgmForegroundService`）；Client SDK 另开项目（文档：`/home/user/Doubao/chats/38460822811982338/EGM-Client-SDK-调研与开发文档.md`）。

### 3.2 形态与最终产物

- 4 个 Rust crate（`egm-core` / `egm-middleware` / `egm-host` / `egm-jni`）+ 1 个 Kotlin AAR（`com.elegantgeek.egm:egm:0.1.0`）+ 验证用例（Rust `examples/egm-demo-server`、Android `android/demo`）。
- 最终产物（2026-12-20 23:07 重建，已复核 + 真机复测）：

| 产物 | 路径（相对 EGM 根） | 大小 | sha256 |
| --- | --- | --- | --- |
| Release AAR / 本地 maven AAR | `android/egm/build/outputs/aar/egm-release.aar`；`android/maven/com/elegantgeek/egm/egm/0.1.0/egm-0.1.0.aar` | 2,662,674 B | `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369` |
| Demo debug APK | `android/demo/build/outputs/apk/debug/demo-debug.apk` | 22,660,209 B | `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd` |
| `libegm_jni.so`（AAR `jni/arm64-v8a/` 与 APK `lib/arm64-v8a/`） | — | 9,032,464 B | `9766ec0643ddb757b38ee10d6dce4b85e5a1222bb461e761499eb36d7c4b4f9a` |

- POM：`com.elegantgeek.egm:egm:0.1.0`，packaging `aar`，Apache-2.0；依赖 `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`（均 `api` scope）；无 Gradle `.module`。
- AAR 内 `proguard.txt`（consumer rules）保留 `EgmToolCallback` / 其实现类成员 / `RegistryCallback` / `ToolRegistry` / `kotlin.Metadata`；Manifest 含 `android.permission.INTERNET`。

### 3.3 分层架构

```
Android App（宿主）
  ├─ 业务工具持有类：@EgmTool 方法
  └─ com.elegantgeek.egm：EgmServer / EgmStatus / EgmException / @EgmTool / @EgmToolParam
        │ JNI 单桥（JSON 字符串 + jlong 句柄，6 个导出符号）
        ▼
  libegm_jni.so（egm-jni）
        ▼
  egm-core（EgmServerBuilder / EgmServer / RunningServer / EgmHandler / 登记模型）
    ├─ egm-middleware（信封 / 分页 / 乐观锁 / preview / nextActions / schema 校验）
    ├─ egm-host（端口 / 访问策略 / 审计 / TokenVault / 并发闸门）
    └─ rmcp 3.16（JSON-RPC 2.0 / stdio / Streamable HTTP）
```

### 3.4 Android / Kotlin 接入（skill 重点）

**坐标与引用**
- 本地 maven 仓库 `EGM/android/maven`，坐标 `com.elegantgeek.egm:egm:0.1.0`；Gradle：`maven { url = uri("…/maven") }` + `implementation("com.elegantgeek.egm:egm:0.1.0")`。或直接 `implementation(files("libs/egm-0.1.0.aar"))`。
- 基线：**minSdk 24 / compileSdk 35 / JVM 17**；ABI **仅 `arm64-v8a`**（其他 ABI 需在 `android/build-rust.sh` 的 `ABIS` 追加并交叉编译，宿主 `abiFilters` 同步）。
- 权限：AAR 清单已合并 `INTERNET`；缺权限真机 bind 报 `Operation not permitted (os error 1)`。

**最小接入示例**

```kotlin
class MyTools {
    @EgmTool(name = "note_add", description = "写一条备忘", readOnly = false)
    fun addNote(@EgmToolParam(description = "备忘文本") text: String): Map<String, Any?> =
        mapOf("saved" to text)
}

val server = EgmServer.Builder().apply {
    name = "my-app-mcp"; version = "1.0.0"
    token = "dev-token"            // 留空且非匿名 → 自动生成 egm_… 高熵 token
    addTool(MyTools())
}.build()

Thread {                          // start/stop/destroy 阻塞，禁主线程
    server.start()
    runOnUiThread { /* ${server.addr}:${server.port} token=${server.bearerToken} */ }
}.start()
// 退出前后台线程调用 server.destroy()
```

**`@EgmTool`**（方法级）：`name`（留空取方法名，同一服务器内唯一，建议 `domain_action`）、`title`、`description`、`readOnly` / `destructive` / `idempotent` / `openWorld` → 工具 annotations。
**`@EgmToolParam`**（参数级）：`description`、`required`（默认 true；可空类型或带默认值自动可选，可显式覆盖）。

**`EgmServer.Builder` 属性与默认值**

| 属性 | 默认 | 说明 |
| --- | --- | --- |
| `name` / `version` | `"egm-android"` / `"0.1.0"` | `serverInfo.name/version` |
| `instructions` | `null` | 给客户端的说明 |
| `token` | `null` | 静态 Bearer；留空且非匿名启动自动生成 `egm_<base64url>` |
| `host` / `port` / `path` | `"127.0.0.1"` / `0` / `"/mcp"` | `port=0` 系统分配，实际端口回读 `server.port`；不默认绑 `0.0.0.0` |
| `auditRingSize` / `auditPersistPath` | `1024` / `null` | 审计环形缓冲 + 可选 JSONL 落盘 |
| `allowAnonymous` / `taskEnabled` | `false` / `false` | 匿名仅本机调试；Tasks 默认关 |
| `maxConcurrent` / `shutdownTimeoutMs` | `16` / `10000` | 并发在途上限 / 优雅关闭超时（ms） |

方法：`addTool(vararg Any)`、`addTools(List<Any>)`、`build()`。
`build()` 校验（非法抛 `EgmException`）：`host` 非空；`port ∈ 0..65535`；`path` 非空且以 `/` 开头；`token` 与 `allowAnonymous` 互斥；`maxConcurrent` / `shutdownTimeoutMs` / `auditRingSize` 为正。

**`EgmServer`**：`start()`（阻塞至就绪，幂等，失败释放句柄）、`stop()`（释放端口，幂等）、`destroy()`（stop + 释放 native 句柄/全局引用）、`close()`（= stop）、`status(): EgmStatus?`；只读属性 `isRunning`、`bearerToken`、`port`、`addr`。线程安全但 **start/stop/destroy 阻塞，禁 Android 主线程**。

**`EgmStatus`**：`addr / port / running / tools / raw`；`EgmStatus.fromJson(String)`。
**`EgmException`**：`message / cause`；native 创建/启动失败、句柄无效、配置非法、工具重名、类型不匹配等。

**工具扫描 / Schema 推导**
- 支持形参类型：`String`→string；`Int`/`Long`（含包装）→integer；`Double`/`Float`/`Number`→number；`Boolean`→boolean；`List<*>`→array（`items: {}`）；`Map<*, *>`→object；其他→无 type（透传）。
- **不支持 `suspend` 函数与 `vararg` 参数（扫描期报错）**；`ArrayList`/`LinkedList`/`Array` 等其他集合实现类按透传处理，不推导结构化 schema。
- `required`：Kotlin 非空且无默认值；可空/有默认值自动可选。
- 参数名取 Kotlin 元数据 `KParameter.name`，无需 `-java-parameters`。
- 返回值序列化：`Map`/`List`→对象/数组；`String`/`Number`/`Boolean`→JSON 标量；`Unit`/`null`→null；其余→`toString()` 字符串载荷（Throwable 也按字符串载荷，错误路径请抛异常）。
- 工具回调在 tokio 工作线程触发：**实现必须线程安全**；切主线程自行派发；工具描述/集合变更需重启服务生效（无 `tools/list_changed` 推送）。
- 内部类型 `EgmNative` / `EgmToolCallback` / `RegistryCallback` / `ToolRegistry` / `Base64Url` 不对外。

### 3.5 Rust 接入

- 依赖：path 依赖 `egm-core` / `egm-middleware` / `egm-host`（版本 0.1.0）；发布期需 sibling 先入注册索引（`verify.sh` 3 条 WARN 即此，非缺陷）。
- `egm_core`：`EgmServerBuilder`（`new(name, version, description)`——`description` 写入 `instructions`；`from_config_json` / `bearer_token` / `bind_addr` / `instructions` / `register_tool` / `register_resource` / `register_template` / `register_prompt` / `register_completion` / `build`）、`EgmServer`（`handler` / `registry` / `status_json` / `serve_stdio` / `serve_http` / `start_http`）、`RunningServer`（`addr()`（主机，不含端口）/ `port()` / `status_json()` / `wait(self)` / `shutdown(&mut self)`）、`EgmHandler`。
- 登记模型：`ToolRegistration { name, title, description, input_schema, output_schema, annotations, middleware, handler }`、`ResourceRegistration`、`ResourceTemplateRegistration`、`PromptRegistration`、`CompletionRegistration`、`ToolEntry`、`SharedRegistry`、`ToolHandler = Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>`、`ToolFuture`。
- 配置：`EgmConfig`、`EgmServerConfig`、`AuthConfig`、`AccessConfig`、`AuditConfig`、`MiddlewareConfig`、`MetaToolsConfig`、`QuotaConfig`、`SessionConfig`、`Transport`。
- 可编译示例：`egm-core/examples/rust-embed.rs`；demo server：`cargo build -p egm-demo-server --offline` 后 `./target/debug/egm-demo-server --transport http`（默认 `127.0.0.1:7310` / token `dev-token`）或 `--transport stdio`；CLI：`--transport stdio|http`、`--addr`、`--token`、`--no-token`、`--name`、`--version`、`--config`。

### 3.6 中间件与宿主能力（skill 中按需引用 API 名）

- `egm-middleware`：`Envelope` / `ErrorObject` / `Issue` / `IssueCode` / `Severity` / `Diagnostics` / `to_call_tool_result` / `invalid_argument_envelope`；`PaginationRequest` / `PaginateResult` / `PageInfo` / `encode_cursor` / `decode_cursor` / `paginate` / `query_fingerprint`；`check_target_version` / `new_target_version` / `version_mismatch_envelope`；`ChangeItem` / `PreviewMode` / `PreviewPlan`；`NextAction` / `NextActionPurpose`；`validate_args` / `cap_issues`。
- `egm-host`：`AccessPolicy` / `AccessConfig`（path / Origin 白名单）、`AuditStore` / `AuditEntry` / `AuditEventKind`、`TokenVault` / `TokenRecord`、`ConcurrencyGate`、`bind_http_listener` / `pick_free_port` / `now_ms`。
- 内置元工具（可选）：`egm_server_status`、`egm_audit_tail`（demo 默认有）。

### 3.7 协议与客户端接入要点

- 传输：Streamable HTTP（单端点，默认 `/mcp`，响应为 SSE 流）与 stdio 双传输；JSON-RPC 2.0；JSON Schema 2020-12 手写子集校验。
- 握手：`initialize` 协商回退 **2025-11-25**；2026-07-28 走无状态 `server/discover`（头 `MCP-Protocol-Version: 2026-07-28` + `Mcp-Method: server/discover`）。
- 客户端 HTTP 要求：`Content-Type: application/json`；`Accept` **必须同时含** `application/json` 与 `text/event-stream`（否则 406）；`Authorization: Bearer <token>`；`Mcp-Session-Id` 由 initialize 响应回传、后续请求携带；缺 `_meta` / `Mcp-Name` / `Mcp-Session-Id` 等头的严格客户端可能被拒 400。
- stdio：响应可能并发乱序，客户端 MUST 按 JSON-RPC `id` 关联。
- 错误三层：L1 协议级 JSON-RPC `error`；L2 工具级 `isError=true` + EGM 错误信封（如 `INTERNAL`）；L3 内部细节不外泄。
- 成功信封：`Envelope { ok: true, data }`。
- 鉴权失败 401 / 403 / 503；审计环形缓冲 + JSONL 落盘 + 键名子串脱敏（`token/secret/password/authorization/bearer`）。
- 能力：tools / resources / resource templates / prompts / completions；分页 cursor + 查询指纹；乐观锁 `targetVersion`（`TARGET_VERSION_MISMATCH`）；`dryRun` preview→apply；nextActions；MRTR elicitation；Tasks（get / update / cancel）；进度/取消；logging。

### 3.8 已知限制（skill 里要如实写，不要承诺未实现能力）

1. 无 `tasks/list`；Tasks 存进程内存，退出清空；`taskEnabled` 默认关。
2. `logging/setLevel` 未派发；HTTP 批量 JSON-RPC 数组不支持（400）。
3. `Origin` 默认不校验；Schema 校验为手写子集。
4. 仅 `arm64-v8a` 出包；数据类/自定义对象无结构化 Schema 映射；`suspend`/vararg 不支持；其他集合实现类透传；无 `tools/list_changed` 推送。
5. 401/403 拒绝不落审计；审计落盘失败静默；脱敏只按键名子串；无请求体大小上限。
6. 预留未生效：`Transport::Worker`、`auth.storage`、`audit.level`、`session.idleTimeoutMs` / `shutdownTimeoutMs`、`quota.maxRequestBodyBytes` 等多数 quota 键。
7. `pick_free_port` 有探测-绑定竞态（Kotlin 用 `port = 0` 直绑临时端口即可规避）。
8. `start/stop/destroy` 同步阻塞，禁主线程；Builder 只校验端口/host/path/token 互斥/数值正数，不校验 name/version/persistPath/host 格式。
9. 找不到 `kotlin-stdlib` / `kotlin-reflect` → POM 已声明 api；无 `.module`；后台保活不在 SDK 范围。
10. 宿主 release 开 R8 的端到端效果未实测（规则已入 AAR `proguard.txt` 并静态核对）。

### 3.9 验证数字 / 命令 / 证据

- 验收脚本（EGM 根）：`bash scripts/verify.sh` → **PASS=47 / FAIL=0 / WARN=3**（退出 0；WARN 是 `egm-core` / `egm-jni` / `egm-demo-server` 离线打 `.crate` 受 sibling 注册索引约束，非缺陷）；`--skip-android` 17/0/3。
- Rust：`cargo build --workspace --offline` 0 error/0 warning；`cargo test --workspace --offline` 单测 **48**（core 12 + host 14 + middleware 22）+ doctest 3，0 失败；`cargo doc --workspace --no-deps --offline` 无警告；clippy 28 条纯风格 lint / 0 error。
- JVM：12 用例（`JvmSmokeTest` 1 + `RegistryReflectionTest` 11），failures=0 / errors=0。
- 真机：**device-smoke-run4**（最终版 APK `25ec9685…`）5/5 HTTP 200：initialize（`protocolVersion 2025-11-25`，`instructions="EGM SDK 桥接验证 demo"`）、tools/list（5 工具：`demo_add / demo_echo / demo_failing / egm_audit_tail / egm_server_status`；`demo_add` 参数名 `a/b`）、`demo_echo`（`echo=hello-device`）、`demo_add`（`data=3`）、`demo_failing`（`isError:true`、`code=INTERNAL`）。
- 证据目录：`EGM/docs/evidence/`（共 604 文件；m3 85；真机证据 `m3/device-smoke-run4/`；`m3/jvm-smoke/`）。
- 构建命令：Rust `cargo build -p egm-jni` / `cargo ndk -t arm64-v8a --release build -p egm-jni` / `cd android && ./build-rust.sh`（`ABIS` 可覆盖）；Gradle `:egm:assembleRelease`、`:demo:assembleDebug`、`:egm:testDebugUnitTest`、`:egm:publishReleasePublicationToMavenRepository`（需 JDK 17、Android SDK、NDK r27c；本机 JDK17 在 `/home/user/.toolchain/jdk-17`、SDK `/home/user/android-sdk`）。

### 3.10 常见坑 → 根因 → 修法

| 现象 | 根因 | 修法 |
| --- | --- | --- |
| `start failed: … Operation not permitted (os error 1)` | 缺 `INTERNET` 权限 | 确认合并清单含 `android.permission.INTERNET`（AAR 已合并，直接集成 AAR 时核对 merged manifest） |
| 点 Start/Stop 卡死或 ANR | 在主线程调用阻塞 `start/stop/destroy` | 后台线程 / 协程 IO 调度器调用，结果回主线程刷 UI |
| 其他机型 `UnsatisfiedLinkError` | 仅内置 `arm64-v8a` `.so` | 追加 ABI 交叉编译（`build-rust.sh` `ABIS` + 宿主 `abiFilters`） |
| HTTP 406 | `Accept` 少了 `application/json` 或 `text/event-stream` | 两者都带 |
| HTTP 401 / 403 / 503 | token 缺失/错误；策略拒绝；未就绪 | `Authorization: Bearer <token>`；token 用 `server.bearerToken` 或显式配置 |
| 严格客户端 400 | 缺 `_meta` / `Mcp-Name` / `Mcp-Session-Id` 等头 | 按客户端要求补头；initialize 后带 `Mcp-Session-Id` |
| 工具注册报错 / 调用报类型错 | 重名；`suspend`/`vararg`；形参类型不支持；类型不匹配 | 唯一 `domain_action` 名；改普通阻塞方法；用支持类型；异常信息含工具/参数/期望/实际类型 |
| 参数名成了 `arg0` | 旧版本依赖 Java 反射名（已修） | 最终版取 `KParameter.name`，无需 `-java-parameters`；若见 `arg0` 核对用的是否旧 AAR |
| release 混淆后工具调用全 `INTERNAL` | 宿主 R8 裁掉 `EgmToolCallback.onToolCall`（consumer 规则已修） | 保留 AAR 自带 `proguard.txt` 的 keep 规则；勿手动剔除 |
| 工具描述/新增工具没生效 | 无 `tools/list_changed` 推送 | 重启服务（stop/destroy → 重新 build/start） |
| 后台一段时间后连接断 | ColorOS 后台冻结（SDK 范围外） | 前台保活交给宿主或专门项目（egk skill），不要写进 EGM SDK 能力 |
| Android 15 界面按钮被遮挡/缺失 | edge-to-edge | demo 布局用 `fitsSystemWindows`；宿主自己的 UI 自行适配 |

### 3.11 用户红线（真机 / 开发协作）

- 真机操作克制：ADB 只做必要动作（装包、端口转发、清理）；**禁止反复 `am start` 拉起 App、禁止 uiautomator 乱摸界面**；需要点屏幕时先告知步骤或让用户手动操作。
- 不虚报：未实测写未实测；结论以源码 / 落盘证据 / 复跑输出为准。
- 改 EGM 源码前先跑 `scripts/verify.sh` 拿基线；改后全量复跑并核对产物 sha256。
- Skill 里不要写死本机绝对路径（EGM_ROOT、skill_root、设备地址、token 都用占位/变量或运行时探测）。

---

## 4. 新 skill `egm` 必须覆盖的任务场景

1. **Android 接入**：给宿主 App 加 Gradle 依赖（本地 maven / AAR）、核对 minSdk/compileSdk/JDK/ABI、声明/核对权限、写 `@EgmTool` 工具类、`EgmServer.Builder` 配置、后台线程启动/停止/销毁、读取 `addr/port/bearerToken/status`。
2. **写业务工具**：注解字段、参数类型与 `required` 推导、返回值序列化规则、错误走抛异常、线程安全要求、命名规范与重名限制。
3. **Rust 侧开发/测试**：`EgmServerBuilder` / 登记模型 / `serve_http` / `serve_stdio` / `RunningServer`；示例与 demo server 的构建运行命令；中间件（信封、分页、乐观锁、preview、nextActions、schema 校验）与宿主层 API 指引。
4. **配置与安全**：token / 匿名模式 / 端口与路径 / 审计环与持久化 / 并发与超时 / Tasks 开关 / 访问策略 / 默认只绑回环。
5. **构建与打包**：Rust workspace、`cargo ndk` / `build-rust.sh`、Gradle AAR/APK/JVM 单测/本地 maven 发布命令；产物路径与核对方式。
6. **验证与探测**：`verify.sh` 验收口径；HTTP 客户端头要求；用 curl / 探针跑 initialize → tools/list → 工具调用 → 失败分支（`isError` + `INTERNAL`）；按 JSON-RPC `id` 关联 stdio；真机复测流程（需用户同意，遵守红线）。
7. **排障**：第 3.10 节表格的「现象 → 根因 → 修法」至少覆盖高频项。
8. **边界路由**：Client SDK / 后台保活 / MT 管理器 MCP / 通用 MCP 协议问题 → 明确指向对应项目或 skill，不越界乱答。

> Skill 必须**单文件自洽**：EGM 文档很长，不要把整份 README/SPEC 抄进去；把接入所必需的最小事实（API 名、参数、默认值、限制、坑、验证命令）压进 SKILL.md，余下靠执行时查阅项目文档（可在正文给可选路径占位，但不得依赖外部文件才能跑）。

---

## 5. Skill 红线（建议写进 SKILL.md）

- 只对接 EGM SDK（服务端），不承诺/不编造 SDK 未实现能力（见 3.8 限制清单）。
- 不把业务工具写进 SDK；业务工具由宿主注册。
- 生命周期 `start/stop/destroy` 禁止在 Android 主线程调用。
- 真机测试：未获用户同意不碰手机；禁止反复拉起 App / 乱摸界面；ADB 仅必要操作。
- 不写死机器路径 / token / 设备地址；不虚报未实测项。
- 版本事实以 EGM v0.1.0 最终版为准；产物哈希/验收数字若引用，须写明来源文档。

---

## 6. 参考文档索引（EGM 根 `/home/user/Doubao/chats/38460822811982338/EGM/`）

| 文档 | 用途 |
| --- | --- |
| `README.md` | 总览、API 面、快速开始、限制、实测表、文档索引 |
| `docs/CORE-API.md` | `egm-core` Rust 公共 API 参考（含限制 §10） |
| `docs/MIDDLEWARE-HOST.md` | `egm-middleware` / `egm-host` API 参考 |
| `docs/M3-ANDROID.md` | Android 层 API、引用方式、JNI 契约、构建/真机结果、限制 |
| `docs/SPEC.md` | 协议/中间件/宿主规格、能力矩阵、验收与里程碑（含实现状态） |
| `docs/INTERFACES.md` | 跨 crate / JNI 内部契约 |
| `docs/INTEROP.md` | MT MCP vs EGM 19 场景互操作对照 |
| `docs/REVIEW.md` | 独立复核报告：问题 → 方案 → 状态；最终产物哈希；真机 run4 |
| `docs/ACCEPTANCE.md` | 验收结果、证据索引、未实测项 |
| `docs/evidence/` | 落盘证据（604 文件；`m3/device-smoke-run4/` 为最终版真机 5/5） |
| `examples/README.md` | 验证用例（Rust demo server / Android demo / interop） |
| `scripts/verify.sh` | 一键验收（47 项硬校验） |
| `android/egm/README.md`、`android/egm/consumer-rules.pro` | AAR 集成说明与混淆规则 |
| `egm-jni/README.md` | JNI 符号 / 线程 / 错误规则 |

其他相关：EGS 元规范 `/home/user/.doubao/agent_mode/workspace/.user_skills/egs/SKILL.md`；同类 skill 参考 `mmcp`（MT 管理器 MCP，仅参考风格，勿抄内容）、`egk`（后台保活，仅边界路由）；旧 `rmcp` skill 已弃用/禁用。

---

## 7. 另一个对话的交付验收清单（DoD）

- [ ] 完整读过 EGS 原文并按其流程执行；落盘 `<skill_root>/egm/SKILL.md`。
- [ ] Frontmatter 合规：`name: egm`；`description` 以 `V1.0.0 ·` 开头、含触发词 + 「不用于」边界、≤1024 字；`metadata` 全字符串且 `version: "1.0.0"`。
- [ ] 单文件、无外部 references/scripts 依赖；无悬空键；正文 ≤60 行或注明超行原因。
- [ ] 覆盖第 4 节 8 类场景；所有 API 名 / 默认值 / 限制与本文及 EGM 文档一致（抽查 5 个关键事实核对）。
- [ ] 红线齐全（不越界、不虚报、禁主线程、真机克制、不写死路径）。
- [ ] 触发判读：3 条应触发 + 3 条近似负样本（含 Client SDK / 保活 / MT MCP）不误触、不漏触。
- [ ] 试跑记录（或如实写「未试跑」+ 原因）。
- [ ] 汇报：路径、取舍、试跑结论、自检。