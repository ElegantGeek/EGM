# EGM Server SDK 规格（SPEC）

| 项 | 值 |
| --- | --- |
| 版本 | 0.8.0（2026-12-29） |
| 定位 | 纯粹、通用的 Android / JVM / Rust **MCP Server SDK**（Streamable HTTP + stdio），无任何 UI |
| 协议基线 | MCP 规范 2026-07-28，兼容 2025-11-25；JSON-RPC 2.0 |
| 内核底座 | 官方 Rust SDK `rmcp` 3.x（server 侧），不自研协议 / Schema / 传输栈 |
| 许可证 | Apache-2.0 |

> 边界声明：SDK **只做 MCP 协议与服务自身能力**，不内置任何业务工具，也不提供任何 UI /
> Compose 组件；业务工具、界面与业务约定由宿主注册实现。

## 1. 提供的能力

- **登记**：工具（tools）、静态资源（resources）、资源模板（resource templates）、
  提示（prompts）、补全（completions），运行期线程安全登记，工具重名拒绝。
- **协议**：初始化与协议能力协商、`server/discover`、工具 / 资源 / 提示 / 补全调用与列表、
  任务协议通用方法（get / update / cancel）、MRTR（多轮回填）参数合并、日志等级。
- **传输**：Streamable HTTP 单端点（主路径）、stdio（桌面 / 测试）。
- **宿主基础件**：强制 Bearer 鉴权、具体 IPv4 地址列表绑定（纯 IPv4，多选、去重保序）与访问策略
  （Host / 路径 / Origin）、并发在途上限、优雅关闭、空闲端口探测与回读。
- **宿主控制与提示**：`start()` / `stop()` / `isRunning` / `status()` 启停与状态 API；
  Kotlin `EgmClientPrompt` 极简 AI 接入提示词（纯文本，无 UI）：固定头 + 端点 + 单独一行
  `端口：<port>` + Authorization，端口行全局恰好一次（端点 URL 内端口保留），端点严格按实际
  绑定的具体 IPv4 地址输出（绝不出现 `0.0.0.0`），无额外说明文字。
- **交付形态**：Rust crate（`egm-core` / `egm-host` / `egm-jni`）、JNI 单桥、Kotlin AAR；对外发布集为纯 SDK。

## 2. 不提供的能力

- 任何业务工具实现（文件管理、设备操作、领域数据等）。
- 任何 UI / Compose 组件、页面、开关控件、保存按钮或空选错误弹窗；启停开关与地址选择界面由宿主自行
  实现。SDK 不提供单独的 `127.0.0.1` 回环开关或专用 API；宿主自行把 `EgmNetworks.list()` 展平成
  单一多选列表并实现全选 / 清空。
- LLM 对话管理、agent 循环、模型调用后端。
- 业务级封装或领域协议（错误码体系、列表批量协议、并发写入控制、两阶段提交等均由宿主自行设计）。
- 进程判定、单例持有、保活与部署场景相关能力；这些由宿主应用自行实现。
- fork rmcp 或重写 JSON-RPC / Schema / 传输栈。

## 3. 工具结果模型

工具 handler 返回原生 `rmcp::model::CallToolResult`（`egm-core` 重导出 `CallToolResult`、
`ContentBlock`）。`ToolFuture` 类型为：

```text
Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>
```

结果约定：

- `Ok(result)`：原样返回给客户端，SDK 不做额外包装或附加字段。
- `Err(msg)`：自动转为 `CallToolResult::error(vec![ContentBlock::text(msg)])`，`isError = true`。
- 未知工具：返回 `CallToolResult::error`，文本为 `tool_not_found: <name>`。
- 宿主在需要结构化结果时，直接构造带 `structuredContent` 的 `CallToolResult`；SDK 不做额外 Schema 校验。

## 4. 网络与鉴权概览

- 纯 IPv4；只绑定一组勾选的具体 IPv4 地址，默认 `["127.0.0.1"]`。
  - 地址列表多选、去重、保持顺序，**不自动叠加 `127.0.0.1`**；`127.0.0.1` 是可选列表中的
    普通选项（与其它地址同构，无回环专用字段 / 开关 / 入口）；空列表、`0.0.0.0`、IPv6、主机名、
    链路本地 / 组播 / 广播等非法项均报错。
  - 可选地址由 `EgmNetworks.list()` 枚举：按网卡 `EgmNetworkInterface` 分组，含 `lo` 的
    `127.0.0.1`，全局按地址去重；枚举异常时回退为仅含 `127.0.0.1` 的安全列表。
  - 保存前校验：宿主在保存配置前调用 `EgmNetworks.validateBindAddresses(raw: List<String>):
    List<String>` 逐项校验（复用 `validateIpLiteral`），返回去重、保序的规范化 IPv4 列表；空列表抛
    `EgmException`，文案与 Builder 一致：`builder.bindAddresses 不能为空：至少需要一个具体 IPv4
    地址，实际 [...]`；`0.0.0.0` / IPv6 / 方括号 / 主机名 / 链路本地 / 组播 / 广播 / 非法 IPv4 等
    非法项透传 `validateIpLiteral` 的明确错误。`EgmServer.Builder.validate()` / `buildConfigJson()`
    与 `build()` / `start()` 统一复用该方法，报错文案与行为一致。
  - 宿主接入契约（SDK 不提供 UI）：默认 `["127.0.0.1"]` 仅是初始 / 未配置默认，不是清空后的回填值；
    清空 = 0 项（真正的空列表），不得伪清空或自动补回 `127.0.0.1`；空列表保存必须失败。宿主提供保存
    按钮（未保存不生效）与空选保存错误弹窗（阻止保存 / 重启）；全选 / 清空是宿主对同一列表的操作。
    SDK 只提供 `list()` + `validateBindAddresses(...)` 做选择与保存前校验，不提供任何 UI / 保存按钮 / 弹窗。
  - 未列出的地址端口不开；0.6.0 已彻底移除 `0.0.0.0` 通配监听。
- 强制 Bearer 鉴权：匿名、`auth.enabled=false`、`allowAnonymous=true` 均被拒绝；
  token 留空自动生成 `egm_` + base64url(32B)；状态 JSON 与日志不回显明文 token。
- Host / 路径 / Origin 白名单；Host 校验在鉴权层之前（防 DNS rebinding）。Host 白名单始终
  由实际绑定的具体 IP 推导（绑定含 `127.0.0.1` 时才额外允许 `localhost`），不存在关闭
  白名单的特例。
- 请求体上限由 rmcp 默认值决定（4 MiB，超限 413）。
- 多地址绑定为同一整组，任一地址失败回滚已绑监听。

细节见 [`NETWORK-ACCESS.md`](NETWORK-ACCESS.md)。

## 5. 配置模型

配置以 JSON 传入（Rust `EgmConfig::from_json_str` / Kotlin Builder 映射）。缺省字段取默认值，
**未知键忽略**。配置只承载服务名 / 版本 / 说明、绑定地址端口路径、具体 IPv4 地址列表、
鉴权 token、访问白名单、并发与关闭超时、任务与回填开关。

- 唯一网络配置为 `network.addresses`（具体 IPv4 字符串数组）；旧 `network.mode`
  （含 `selected` / `all` / `loopback`）与 `network.selectedIps` 明确报 0.6.0 迁移错误，
  错误信息含 `network.addresses` 迁移提示；`{"network":{}}` 沿用安全默认 `["127.0.0.1"]`。
- 未配置 `network` 时旧 `bind.address` 兼容推导：`""` / `127.0.0.1` / `localhost` →
  `["127.0.0.1"]`；`0.0.0.0` → 明确迁移报错；其他具体 IPv4 → `[该地址]`。
- 具体键值见 [`CORE-API.md`](CORE-API.md)。

## 6. 线程与并发

- 所有公共类型可跨线程使用；工具回调在 Core 工作线程触发，宿主实现 MUST 线程安全。
- 回调返回的 `ToolFuture` 为 `Send`，异步闭包内不得持有阻塞锁。
- `session.maxConcurrent` 并发许可绑定到响应体生命周期：覆盖工具真实执行期（含 SSE 流），响应体消费完成 / 连接关闭才释放；超限请求返回 503 `UNAVAILABLE`（`max_concurrent_reached`）。`status_json()` 的 `concurrentRequests` 与 `maxConcurrent` 反映实际在途与上限。
- Kotlin 侧 `start()` / `stop()` / `destroy()` 为阻塞调用，必须在后台线程发起，不得在 Android
  主线程调用。

## 7. 已知边界

- Tasks 无 `tasks/list` 入口；任务状态存进程内存，退出清空。
- `logging/setLevel` 会记录等级，但当前不产生客户端可见的日志输出。
- HTTP 请求不接受批量 JSON-RPC 数组；stdio 响应可能并发乱序，客户端 MUST 按 JSON-RPC `id` 关联。
- 工具方法描述变更需重启服务生效（无 `tools/list_changed` 推送）。
- ABI 仅出 `arm64-v8a`；其他架构需在构建脚本追加交叉编译。
- SDK 不提供 UI；地址选择、启停开关等界面由宿主自行实现。

## 8. 验收与状态

- 验收以 `bash scripts/verify.sh` 实测为准（FAIL=0 为通过）；测试计数、产物大小与校验和
  以脚本输出为准，不写死在文档中。协议互操作验证并入 Rust 集成测试与 Android JVM 测试。
- 发布集由 `bash scripts/package-release.sh` 生成到 `dist/`：`EGM-0.8.0.aar`、
  `EGM-0.8.0-maven.zip`、`EGM-0.8.0-src.tar.gz`、`EGM-CHANGELOG-v0.8.0.md`、
  `EGM-SHA256SUMS-v0.8.0.txt`。
- 真机连通与强制 token 真机链路以实测为准。