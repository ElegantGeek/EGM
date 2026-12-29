# EGM Server SDK 规格（SPEC）

| 项 | 值 |
| --- | --- |
| 版本 | 0.9.0（2026-12-30） |
| 定位 | 纯粹、通用的 Android / JVM / Rust **MCP Server SDK**（Streamable HTTP + stdio），无任何 UI |
| 协议基线 | MCP 规范 2026-07-28，兼容 2025-11-25；JSON-RPC 2.0 |
| 内核底座 | 官方 Rust SDK `rmcp` 3.x（server 侧），不自研协议 / Schema / 传输栈 |
| 许可证 | Apache-2.0 |

> 边界声明：SDK **只做 MCP 协议与服务自身能力**，不内置任何业务工具，也不提供任何 UI /
> Compose 组件；业务工具、界面与业务约定由宿主注册实现。

## 1. 提供的能力

- **登记**：工具（tools）、静态资源（resources）、资源模板（resource templates）、
  提示（prompts）、补全（completions）；工具重名拒绝。
- **协议**：初始化与协议能力协商、`server/discover`、`tools/list` 等工具 / 资源 / 提示 / 补全的
  列表与调用、任务协议通用方法（get / update / cancel）、MRTR（多轮回填）参数合并、日志等级。
- **工具列表 API**：除 MCP 协议 `tools/list` 外，宿主可在进程内直接读取完整工具描述列表：
  Kotlin `EgmServer.listTools()` / `EgmServer.Builder.listTools()` → `List<EgmToolInfo>`；
  Rust `EgmServer::list_tools()` / `EgmServerBuilder::list_tools()` / `SharedRegistry::list_tools()`
  → `Vec<ToolInfo>`（字段：name / title / description / input_schema / output_schema / annotations，不含回调）。
- **传输**：Streamable HTTP 单端点（主路径）、stdio（桌面 / 测试）。
- **宿主基础件**：强制 Bearer 鉴权、具体 IPv4 地址列表绑定（纯 IPv4，多选、去重保序）与访问策略
  （Host / 路径 / Origin）、并发在途上限、优雅关闭、空闲端口探测与回读。
- **宿主控制与提示**：`start()` / `stop()` / `isRunning` / `status()` 启停与状态 API；
  Kotlin `EgmClientPrompt` 极简 AI 接入提示词（纯文本，无 UI）：固定头 + 端点 + 单独一行
  `端口：<port>` + Authorization，端口行全局恰好一次（端点 URL 内端口保留），端点严格按实际
  绑定的具体 IPv4 地址输出，无额外说明文字。
- **交付形态**：Rust crate（`egm-core` / `egm-host` / `egm-jni`）、JNI 单桥、Kotlin AAR；对外发布集为纯 SDK。

## 2. 不提供的能力

- 任何业务工具实现（文件管理、设备操作、领域数据等）。
- 任何 UI / Compose 组件、页面、开关控件、保存按钮或错误弹窗；启停开关与地址选择界面由宿主自行实现。
- LLM 对话管理、agent 循环、模型调用后端。
- 业务级封装或领域协议（错误码体系、批量协议、并发写入控制、两阶段提交等均由宿主自行设计）。
- 进程判定、单例持有、保活与部署场景相关能力；这些由宿主应用自行实现。
- fork rmcp 或重写 JSON-RPC / Schema / 传输栈。

## 3. 工具结果模型

工具 handler 返回原生 `rmcp::model::CallToolResult`（`egm-core` 重导出 `CallToolResult`、
`ContentBlock`）。`ToolFuture` 类型为：

```text
Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>
```

- `Ok(result)`：原样返回给客户端，SDK 不做额外包装或附加字段。
- `Err(msg)`：自动转为 `CallToolResult::error(vec![ContentBlock::text(msg)])`，`isError = true`。
- 未知工具：返回 `CallToolResult::error`，文本为 `tool_not_found: <name>`。
- 宿主在需要结构化结果时，直接构造带 `structuredContent` 的 `CallToolResult`；SDK 不做额外 Schema 校验。

## 4. 网络与鉴权概览

- 纯 IPv4，只绑定 `network.addresses` 列出的具体 IPv4 地址（Kotlin `bindAddresses`），默认
  `["127.0.0.1"]`；多选、去重、保持顺序，不自动叠加地址；空列表与非法项报错。校验拒绝通配地址、
  IPv6、方括号、主机名、链路本地、组播、广播与非法 IPv4。
- 地址枚举：`EgmNetworks.list()` 返回按网卡分组的可选 IPv4（含 `127.0.0.1`、全局去重、异常回退含 `127.0.0.1`）。
- 保存前校验：`EgmNetworks.validateBindAddresses(raw)` 逐项校验并去重保序；空列表抛 `EgmException`，
  与 Builder 报错一致；`Builder.validate()` / `buildConfigJson()` 统一复用。
- 宿主契约（SDK 不提供 UI）：单一多选 IPv4 列表；清空即 0 项；宿主提供保存按钮（未保存不生效），
  空列表保存必须先调用 `validateBindAddresses` 并弹窗报错、阻止保存 / 重启。SDK 只提供枚举与校验 API。
- 强制 Bearer 鉴权：匿名配置被拒绝；token 留空自动生成 `egm_` + base64url(32B)；状态 JSON 与日志
  不回显明文 token。Host / 路径 / Origin 白名单；Host 白名单由实际绑定 IP 推导，仅绑定含
  `127.0.0.1` 时额外允许 `localhost`。请求体上限 4 MiB（413）；多地址绑定任一失败则整组回滚。

细节见 [`NETWORK-ACCESS.md`](NETWORK-ACCESS.md)。

## 5. 配置模型

配置以 JSON 传入（Rust `EgmConfig::from_json_str` / Kotlin Builder 映射）。缺省字段取默认值，
未知键忽略。配置承载服务名 / 版本 / 说明、端口路径、绑定地址列表、鉴权 token、访问白名单、
并发与关闭超时、任务与回填开关。

- 网络配置唯一键：`network.addresses`（具体 IPv4 字符串数组，非空；`{"network":{}}` 用默认 `["127.0.0.1"]`）。
- 缺省 `network` 时支持 `bind.address` 推导：`""` / `127.0.0.1` / `localhost` → `["127.0.0.1"]`，
  其他具体 IPv4 → `[该地址]`，非法项报错。
- 具体键值见 [`CORE-API.md`](CORE-API.md)。

## 6. 线程与并发

- 所有公共类型可跨线程使用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
- `ToolFuture` 为 `Send`，异步闭包内不得持有阻塞锁。
- `session.maxConcurrent` 并发许可绑定到响应体生命周期：覆盖工具真实执行期（含 SSE 流），超限请求
  返回 503 `UNAVAILABLE`（`max_concurrent_reached`）。`status_json()` 的 `concurrentRequests` /
  `maxConcurrent` 反映实际在途与上限。
- Kotlin 侧 `start()` / `stop()` / `destroy()` 为阻塞调用，必须在后台线程发起，不得在 Android 主线程调用。

## 7. 已知边界

- Tasks 无 `tasks/list` 入口；任务状态存进程内存，退出清空。
- `logging/setLevel` 会记录等级，但当前不产生客户端可见的日志输出。
- HTTP 请求不接受批量 JSON-RPC 数组；stdio 响应可能并发乱序，客户端 MUST 按 JSON-RPC `id` 关联。
- 工具方法描述变更需重启服务生效（无 `tools/list_changed` 推送）。
- ABI 仅出 `arm64-v8a`；其他架构需在构建脚本追加交叉编译。
- SDK 不提供 UI；地址选择、启停开关等界面由宿主自行实现。

## 8. 验收与状态

- 验收以 `bash scripts/verify.sh` 实测为准（FAIL=0 为通过）；测试计数、产物大小与校验和以脚本输出为准。
- 发布集由 `bash scripts/package-release.sh` 生成到 `dist/`：`EGM-0.9.0.aar`、
  `EGM-0.9.0-maven.zip`、`EGM-0.9.0-src.tar.gz`、`EGM-CHANGELOG-v0.9.0.md`、
  `EGM-SHA256SUMS-v0.9.0.txt`。
- 真机连通与强制 token 真机链路以实测为准。
