# M3 JVM 宿主冒烟 — 实测结果（2026-12-25，EGM 0.3.0）

## 结论：通过

- **JVM 全量单测 31 例全绿，0 failures / 0 errors**（`./gradlew :egm:testDebugUnitTest`）。
- 用例分布：

| 测试类 | 例数 | 说明 |
| --- | --- | --- |
| `JvmSmokeTest` | 1 | 真实 Kotlin `EgmServer` 拉起 egm-core HTTP 服务，5 场景 HTTP 探测 + 端口释放 |
| `RegistryReflectionTest` | 13 | 反射扫描 / 分发 / 校验回归（参数名、suspend/vararg 拒绝、类型不匹配包装、重名拒绝、可空/可选、未知工具、Boolean/List/Map 包装等） |
| `EgmNetworksTest` | 6 | 网卡枚举（仅 IPv4）/ 回环地址 / IPv4 字面量校验 / 非 IPv4 地址过滤 |
| `EgmClientPromptTest` | 5 | 提示词固定头 / 端点 / Bearer / 纯函数重载 / 纯 IPv4 端点 |
| `EgmTargetProcessTest` | 3 | 主进程判断 / Holder 防重复启动 |
| `EgmTokenTest` | 3 | token 生成前缀 / 脱敏 |
| **合计** | **31** | failures=0，errors=0 |

> 本目录归档的 TEST XML：`TEST-com.elegantgeek.egm.JvmSmokeTest.xml`（tests=1，failures=0/errors=0）、`TEST-com.elegantgeek.egm.RegistryReflectionTest.xml`（tests=13，failures=0/errors=0），均已刷新为 0.3.0 新输出；其余 4 个测试类的计数以上述 `:egm:testDebugUnitTest` 全量结果为准。XML 内不含 token，也不含 IPv6 旧输出。

## JvmSmokeTest 断言（0.3.0）

`JvmSmokeTest#jvmSmoke` 启动 loopback 模式服务后断言：

- `status.mode == "loopback"`；
- `status.addrs` 恒等为 `["127.0.0.1:<port>"]`，`size == 1`（绝无 IPv6 条目、绝无方括号形式）；
- `EgmClientPrompt.build(server)` 含固定头 `请帮我配置这个 MCP 服务（Streamable HTTP）：`、回环端点 `http://127.0.0.1:<port>/mcp`、Bearer token；
- 提示词与状态串中**不含** `[::`、`::1` 等任何 IPv6 形式；
- 5 个场景均 HTTP 200；`stop()` 后端口释放（连接被拒）；
- JVM smoke stdout 不打印 token。

## 覆盖用例与证据

| # | 用例 | 请求/响应证据 | 断言结果 |
| --- | --- | --- | --- |
| 01 | `initialize`（`protocolVersion 2025-11-25`） | `01-initialize.request.json` / `01-initialize.response.{body,headers}` | 响应含 `serverInfo.name=egm-jvm-smoke`、`version=0.3.0`，回传 `mcp-session-id` |
| 02 | `tools/list` | `02-tools-list.*` | 列出 `smoke_echo / smoke_add / smoke_failing` + 2 元工具，inputSchema 推导正确 |
| 03 | `tools/call smoke_echo`（`text=hello-egm`） | `03-call-echo.*` | `structuredContent.data.echo=hello-egm`，`isError=false` |
| 04 | `tools/call smoke_add`（`a=1,b=2`） | `04-call-add.*` | `data=3`，`isError=false` |
| 05 | `tools/call smoke_failing`（抛 `IllegalStateException("smoke-boom")`） | `05-call-failing.*` | L2 `INTERNAL` 信封，消息含 `smoke-boom` / `INTERNAL` / `isError:true`；JNI 未 crash |
| 06 | `stop()` 后端口释放 | 测试内 `assertPortReleased` | 端口连接被拒（无独立落盘文件） |

证据共 **15 个请求/响应文件**（01–05 各 3 个：request.json + response.body + response.headers），0.3.0 覆盖重写后文件集合与计数不变；目录 18 文件不变；m3 证据仍 85 文件、总证据仍 604。

## 0.3.0 口径说明

- token 不落盘：status JSON 不含 token；JVM smoke stdout 不打印 token；本目录证据负载中不含凭据。demo / UI 侧仅展示 `EgmToken.mask(...)` 脱敏值，完整值由用户主动复制。
- 测试使用显式 `dev-token`；不显式配置时 SDK 启动自动生成 `egm_` + base64url(32B) 高熵 token。
- 0.3.0 为纯 IPv4 口径：loopback 仅绑 `127.0.0.1`，状态 `addrs` 仅 IPv4 `ip:port`，端点无方括号；selected / all 模式的真机连通性不在本 JVM 冒烟覆盖范围内（见 §未实测）。

## 运行命令

```bash
cd android
./gradlew :egm:testDebugUnitTest
# 单跑冒烟：./gradlew :egm:testDebugUnitTest --tests com.elegantgeek.egm.JvmSmokeTest
```

host cdylib 由 `cargo build -p egm-jni` 产出至 `EGM/target/debug/libegm_jni.so`，单测经 `java.library.path` 加载。

## 历史记录（v0.2.0 / v0.1.0，保留）

### v0.2.0（2026-12-22，历史快照）

- JVM 全量 **30** 例全绿：`JvmSmokeTest` 1、`RegistryReflectionTest` 13、`EgmNetworksTest` 5、`EgmClientPromptTest` 5、`EgmTargetProcessTest` 3、`EgmTokenTest` 3。
- 当时 `loopback` 状态 `addrs` 可含 `127.0.0.1:<port>` 与可用的 `::1:<port>`；该 IPv6 双栈口径在 0.3.0 已被彻底移除，不再作为当前行为。
- 15 个请求/响应文件曾于 0.2.0 覆盖重写；0.3.0 已再次覆盖重写为纯 IPv4 输出。

### v0.1.0（2026-12-20，历史联调记录）

- JNI `exception_occurred()` 无异常时返回 null 引用，未判空被误判为挂起异常，导致成功回调被包装成 `kotlin tool exception`；已加 null 检查。
- 测试客户端 `Accept` 头需同时含 `application/json, text/event-stream`；`mcp-session-id` 头需大小写不敏感回传。
- Kotlin 反射分发捕获 `InvocationTargetException`，把宿主异常 cause 透传到 L2 信封。
- 当时 JVM 冒烟 12 例（`JvmSmokeTest` 1 + `RegistryReflectionTest` 11），对应 v0.1.0 构建。
