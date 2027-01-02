# EGM — Elegant Geek MCP Server SDK

EGM 是一个纯粹、通用的 **MCP Server SDK**（Streamable HTTP + stdio），面向 Android，兼顾桌面与测试。
SDK 只提供标准 MCP 服务端能力与基础宿主件，**不内置任何业务工具，也不提供任何 UI**；
业务工具、界面与生命周期编排由宿主 App / 上层集成方自行注册与实现。

- 协议底座：官方 Rust SDK [`rmcp`](https://github.com/modelcontextprotocol/rust-sdk) 3.16（server 侧），
  不自研 JSON-RPC / Schema / 传输，不 fork rmcp。
- 形态：Rust workspace（`egm-core` / `egm-host` / `egm-jni`）+ Kotlin AAR（`com.elegantgeek.egm:egm`）。
- 许可证：Apache-2.0；当前版本 `0.13.0`（Rust crate / Android AAR 同版本；`egm` skill `V5.2.0`，配套 `skills/egm/egmctl.py` CLI）。
- 网络口径：纯 IPv4；只绑定一组具体 IPv4 地址（`EgmServer.Builder.bindAddresses`，默认 `["127.0.0.1"]`，多选 / 全选 / 清空；去重保序；**空列表合法 = 真正 0 项，不自动回填**；拒绝 `0.0.0.0`、IPv6、主机名、链路本地/组播/广播）；强制 Bearer 鉴权。SDK 只提供 `EgmNetworks.list()` 与 `validateBindAddresses([])` 返回 `[]`，保存与启停交互由宿主实现；空列表启动不监听、保持停止且不报错。

## 仓库结构

```
EGM/
├── egm-core/        # MCP 服务端内核：协议适配、注册表、构造器与启动（Rust）
├── egm-host/        # 宿主基础件：IPv4 绑定、访问策略、Token 保险库、并发闸门 + 可选限流/审计/RBAC/JWT/TLS（Rust）
├── egm-jni/         # 内核到 JVM 的 JNI 单桥（cdylib / rlib）
├── android/
│   └── egm/         # Kotlin AAR 门面（com.elegantgeek.egm:egm）
├── docs/            # 规格、API 参考与接入说明
├── scripts/         # 验收脚本与发布打包脚本
└── skills/          # 执行 AI 使用的 egm skill
```

## 安装

### Rust（Cargo）

```toml
[dependencies]
egm-core = { path = "egm-core", version = "0.13.0" }
```

### Android（本地 maven / Maven 坐标）

```kotlin
// 模块依赖（发布坐标）
dependencies {
    implementation("com.elegantgeek.egm:egm:0.13.0")
}

// 或直接引用本地 AAR
dependencies {
    implementation(files("libs/egm-0.13.0.aar"))
}
```

运行时依赖 `kotlin-stdlib` 与 `kotlin-reflect`（POM 声明为 `api` scope，随 AAR 传递引入）。
AAR 清单已合并 `<uses-permission android:name="android.permission.INTERNET" />`，宿主无需重复声明。

## 最小接入示例

### Rust

工具 handler 返回原生 `rmcp::model::CallToolResult`（`egm-core` 重导出 `CallToolResult`、
`ContentBlock`）。`Ok(result)` 原样返回；`Err(msg)` 自动转为 `isError = true` 的错误结果；
未知工具返回文本为 `tool_not_found: <name>` 的错误结果。SDK 原样透传结果，不做额外包装。

```rust,ignore
use std::sync::Arc;
use egm_core::{CallToolResult, EgmServerBuilder, ToolFuture, ToolRegistration};
use serde_json::Value;

#[tokio::main]
async fn main() -> anyhow::Result<()> {
    let handler: egm_core::ToolHandler = Arc::new(|args: Value| -> ToolFuture {
        Box::pin(async move {
            Ok(CallToolResult::structured(serde_json::json!({ "echo": args })))
        })
    });

    // 推荐链式构造器 ToolRegistration::new(...)，再补 title / output_schema / annotations / meta。
    let reg = ToolRegistration::new(
        "echo",
        "echo the caller arguments",
        serde_json::json!({ "type": "object" }),
        handler,
    )
    .with_title("Echo")
    .with_output_schema(serde_json::json!({ "type": "object" }))
    .with_meta(serde_json::json!({ "egm/taskSupport": "optional" }));

    let mut builder = EgmServerBuilder::new("egm-embed", "0.13.0", "embedded MCP server")
        .bind_addr("127.0.0.1:0") // 兼容推导为 ["127.0.0.1"]
        .bearer_token("egm_local_token");
    builder.register_tool(reg)?;

    let server = builder.build();
    server.serve_http().await // 或 server.serve_stdio().await
}
```

需要进度通知、取消、日志、elicitation、sampling、roots 或 MRTR 回填的工具，用
`ToolRegistration::with_context(name, description, input_schema, context_handler)` 注册；
上下文能力通过回调拿到的 `ToolContext` 访问。详见 [`docs/CORE-API.md`](docs/CORE-API.md)。

### Android（Kotlin）

```kotlin
class MyTools {
    @EgmTool(
        name = "note_add",
        description = "写一条备忘",
        readOnly = false,
        outputSchema = """{"type":"object"}""",
        meta = """{"egm/taskSupport":"optional"}""",
    )
    fun addNote(
        @EgmToolParam(description = "备忘文本") text: String,
    ): Map<String, Any?> = mapOf("saved" to text)

    @EgmResource(uri = "note://latest", description = "最近一条备忘")
    fun latestNote(): String = "..."

    @EgmPrompt(name = "note_draft", description = "起草备忘")
    fun draft(topic: String): String = "..."
}

val server = EgmServer.Builder().apply {
    name = "my-app-mcp"
    version = "1.0.0"
    // 默认 ["127.0.0.1"]；只绑定列出的具体 IPv4；清空 = 0 项合法（不监听、保持停止）
    bindAddresses = mutableListOf("127.0.0.1")
    token = "egm_local_token"               // 留空则启动自动生成 egm_… 高熵 token；强制 Bearer
    addTool(MyTools())
}.build()

server.start()                   // 阻塞至监听就绪（勿在主线程调用）
println("${server.addrs}  token=${server.bearerToken}")

// 一键生成极简接入提示词：固定头 + 端点 + 单独一行 端口：<port> + Authorization；端点只含实际绑定的具体 IPv4
val prompt = EgmClientPrompt.build(server)

// 读取已登记工具列表：
// - 运行中读取 native 注册表（静态 + 动态，含禁用项，enabled 准确，按 name 升序）；
// - 未运行扫描 Builder 静态持有类（enabled 恒为 true）。
// 字段：name / title / description / inputSchema / annotations / outputSchema / meta / enabled
val tools = server.listTools() // 或 builder.listTools()

// 运行期动态工具（0.13.0）：同名替换保留既有 enabled 状态；stop/destroy 后不持久化，需重新注册
server.upsertTool(
    EgmDynamicTool(
        name = "com.example.echo",
        title = "Echo",
        description = "echo arguments",
        inputSchemaJson = """{"type":"object","properties":{"text":{"type":"string"}}}""",
        handler = EgmToolHandler { argsJson ->
            org.json.JSONObject().put("echo", org.json.JSONObject(argsJson).optString("text")).toString()
        },
    ),
)
server.setToolEnabled("com.example.echo", false) // tools/list 隐藏；tools/call 返回 isError=true 文本 tool_disabled: <name>
println(server.status()?.disabledTools)          // ["com.example.echo"]；tools 仅启用工具
server.unregisterTool("com.example.echo")         // true=已移除；false=不存在

// 退出前：server.destroy()
```

JNI 结果映射：Kotlin 工具返回 `Map` → `CallToolResult::structured`（content JSON +
structuredContent）；`String` → 文本成功结果；其他标量 / 列表 → 文本成功结果；`Unit` / `null`
→ 空 content；Kotlin 异常 → `isError = true` 文本结果。动态工具走独立 `EgmToolHandler` 回调
（JNI 持有独立 `GlobalRef`，不按名二次查表），在途调用始终使用进入时的 handler 快照。

## 构建、打包与验收

```bash
# 1) Rust
cargo build --workspace --offline
cargo test --workspace --offline
cargo doc --workspace --no-deps --offline
cargo clippy --workspace --offline --all-targets

# 2) Android（JDK 17 + Android SDK；先交叉编译 .so 归位到 jniLibs，再出 release AAR 与本地 maven）
cd android && ./build-rust.sh
./gradlew :egm:testDebugUnitTest :egm:assembleRelease :egm:publishReleasePublicationToMavenRepository
cd ..

# 3) 生成纯 SDK 发布集（dist/），再执行全量验收（FAIL=0 为通过）
bash scripts/package-release.sh
bash scripts/verify.sh
bash scripts/verify.sh --skip-android   # 仅 Rust 侧
```

> 测试计数、产物大小与校验和以 `bash scripts/verify.sh` 实测输出为准，本文件不写死。
> 真机连通与强制 token 真机链路以实测为准。

## 版本与发布

- 当前版本：SDK `0.13.0`（Rust workspace `egm-core` / `egm-host` / `egm-jni`、Android AAR `com.elegantgeek.egm:egm:0.13.0`）；`egm` skill `V5.2.0`（`skills/egm/SKILL.md`，配套 `skills/egm/egmctl.py` CLI；安装副本 `~/.local/bin/egmctl` 软链）。
- 仓库：<https://github.com/ElegantGeek/EGM>（main）
- 已发布最新：[v0.13.0 · EGM 0.13.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.13.0)（纯 MCP Server SDK；去冗余收口：协议复用 rmcp、配置校验单一真源、企业模块可选 feature、API 收敛；资产 `EGM-0.13.0.aar`、`EGM-0.13.0-maven.zip`、`EGM-0.13.0-src.tar.gz`、`EGM-CHANGELOG-v0.13.0.md`、`EGM-SHA256SUMS-v0.13.0.txt`）。
- 历史发布：[v0.10.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.10.0)、[v0.9.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.9.0)、[v0.8.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.8.0)、[v0.7.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.7.0)、[v0.6.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.6.0)、[v0.5.3](https://github.com/ElegantGeek/EGM/releases/tag/v0.5.3)、[v0.5.2](https://github.com/ElegantGeek/EGM/releases/tag/v0.5.2)、[v0.5.1](https://github.com/ElegantGeek/EGM/releases/tag/v0.5.1)、[v0.5.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.5.0)、[v0.4.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.4.0)、[v0.3.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.3.0)、[v0.2.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.2.0)、[v0.1.0](https://github.com/ElegantGeek/EGM/releases/tag/v0.1.0)。

## 发布资产（0.13.0）

发布集为纯 SDK，不含应用安装包、示例工程或 UI；完成构建后执行 `bash scripts/package-release.sh`，在 `dist/` 生成：

| 资产 | 说明 |
| --- | --- |
| `EGM-0.13.0.aar` | Android SDK AAR |
| `EGM-0.13.0-maven.zip` | 本地 maven 0.13.0 仓库产物（AAR + POM + 校验和 + metadata） |
| `EGM-0.13.0-src.tar.gz` | 源码包（单一根 `EGM/`） |
| `EGM-CHANGELOG-v0.13.0.md` | 本版发布说明 |
| `EGM-SHA256SUMS-v0.13.0.txt` | 校验单（覆盖上列除自身外 4 件） |

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [`CHANGELOG.md`](CHANGELOG.md) | 各版本变更记录与发布资产列表。 |
| [`docs/SPEC.md`](docs/SPEC.md) | 协议 / 能力 / 边界规格。 |
| [`docs/CORE-API.md`](docs/CORE-API.md) | `egm-core` Rust 公共 API 参考。 |
| [`docs/AUDIT-ARCHITECTURE.md`](docs/AUDIT-ARCHITECTURE.md) | EGM vs rmcp/axum/tower 重叠审计、feature 模块化与校验单一真源边界。 |
| [`docs/ANDROID.md`](docs/ANDROID.md) | Android 层（AAR）公共 API、引用方式、JNI 契约与宿主嵌入。 |
| [`docs/NETWORK-ACCESS.md`](docs/NETWORK-ACCESS.md) | 网络地址列表绑定、鉴权、Host / Origin 加固与配置规则。 |
| [`egm-core/README.md`](egm-core/README.md) | `egm-core` crate 说明。 |
| [`egm-host/README.md`](egm-host/README.md) | `egm-host` crate 说明。 |
| [`egm-jni/README.md`](egm-jni/README.md) | `egm-jni` crate 说明。 |
| [`android/egm/README.md`](android/egm/README.md) | Kotlin AAR 使用说明。 |

## SDK 边界

- **提供**：标准 MCP 服务端骨架（tools / resources / resource templates / prompts /
  completions、`tools/list` 等协议列表接口、初始化与协议能力协商、任务协议通用方法、MRTR 参数合并、日志等级）；
  列表游标分页（`tools/list` / `resources/list` / `resources/templates/list` / `prompts/list`）；
  带上下文的工具执行（`ToolContext`：进度通知 / 取消 / 日志 / elicitation / sampling / roots / MRTR 回填）；
  列表变更与资源更新通知；任务扩展（`tasks/get|update|cancel`，客户端声明 tasks 能力时 `tools/call` 物化为任务）；
  宿主侧工具列表 API（Kotlin `EgmServer.listTools()` / `Builder.listTools()` 返回 `EgmToolInfo`；
  Rust `EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` / `SharedRegistry::list_tools()` 返回 `ToolInfo`；
  `ToolInfo.enabled` 恒输出；运行中 `EgmServer.listTools()` 读 native 完整注册表含禁用项，未运行扫描 Builder）；
  动态工具（0.13.0）：运行期 `upsertTool` / `unregisterTool` / `setToolEnabled`（Kotlin `EgmDynamicTool` / `EgmToolHandler`，
  Rust `SharedRegistry::{upsert_tool,unregister_tool,set_tool_enabled,tool_enabled,list_enabled_tools}` 与
  `RunningServer` 同名便捷入口）；工具名规则 `[A-Za-z0-9_.-]`（1–64，首字符字母/数字）；禁用工具不出现在 `tools/list`，
  调用返回 `tool_disabled: <name>`；有效变更广播 `notifications/tools/list_changed`；动态工具不持久化；
  `status_json()` 新增 `disabledTools` / `registeredToolCount`，`tools`/`toolCount` 为启用口径；
  核心 Bearer 鉴权、具体 IPv4 地址列表绑定与访问策略、并发上限、基础状态、优雅关闭；可选企业模块
  （Cargo feature，默认 `enterprise`）：RBAC 静态主体与 scope 判定、JWT Bearer 校验（HS256 / RS256 / ES256）、
  OAuth 受保护资源元数据、TLS / mTLS、令牌桶限流、访问审计、运行指标快照、Tasks；
  地址枚举与保存前校验（`EgmNetworks.list()` / `validateBindAddresses(...)`）、
  Kotlin 极简 AI 接入提示词（`EgmClientPrompt`，固定头 + 端点 + 单独一次端口行 + Authorization）。
- **宿主 UI 指导（SDK 无 UI，但宿主接入必须遵守）**：网络地址选择放在二级页面折叠展示；工具栏折叠在二级页面；
  MCP 工具列表折叠在二级页面；地址列表保存后才生效，若保存后为空则自动停止 EGM（释放监听与运行态，
  `isRunning=false`，不弹窗报错、不阻止保存）；空列表 `start()` 不监听、保持停止、不抛异常。
- **不提供**：业务工具、业务封装、领域协议、任何 UI / Compose 组件、保存按钮或弹窗，
  以及超出标准 MCP 的额外服务端约定；这些由宿主自行实现。
- **宿主嵌入**：由宿主应用在自身进程装配并启动服务；多进程应用只在需要暴露 MCP 服务的进程启动一次。
  SDK 不绑定特定部署场景，也不提供进程判定、单例持有或保活辅助类型。`start()` / `stop()` / `isRunning` /
  `status()` 仅供宿主控制启停与读取状态，界面由宿主自行实现。
