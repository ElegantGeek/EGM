# 验证用例索引（examples/）

> **定位声明**：本目录及 `android/demo`、`interop/` 下的全部程序都是 **SDK 验证用例**，不是产品主体。EGM SDK 不内置业务工具；下列演示工具仅用于打通协议、中间件、JNI 桥接与对照链路，生产接入时由宿主 App 自行定义工具持有类与方法。
>
> **两套演示前端**：`egm-demo-server`（Rust）前端为 4 个演示工具（`demo_items_list` / `demo_doc_read` / `demo_doc_write` / `demo_confirm_write`）+ 2 元工具；`android/demo`（Kotlin）前端为 3 个演示工具（`demo_echo` / `demo_add` / `demo_failing`）+ 2 元工具。工具名与数量不同，不可直接对照；元工具两端一致。

## `egm-demo-server`（Rust 二进制）

- 路径：[`examples/egm-demo-server/`](egm-demo-server/)
- 用途：在本机演示 `egm-core` 的动态登记与协议 / 中间件能力——4 个演示工具、1 个静态资源、1 个资源模板、1 个提示模板、1 个补全；覆盖分页、乐观锁、preview→apply、MRTR 回填。
- 演示工具：

| 工具 | 演示能力 |
| --- | --- |
| `demo_items_list` | 分页 cursor / `hasMore` / `incomplete` / 限幅（3 条 / 页，上限 50）。 |
| `demo_doc_read` | 读取演示文档与当前 `targetVersion`。 |
| `demo_doc_write` | 乐观锁写入；`mode=preview` 不落盘并出变更计划，`mode=apply` 落盘并递增版本；版本冲突返回 `TARGET_VERSION_MISMATCH`。 |
| `demo_confirm_write` | MRTR 回填：未带 `confirm=true` 返回 input_required，回填后接受写入。 |
- 演示资源 / 模板 / 提示：`resource://demo/hello`、`resource://demo/doc/{name}`、`demo_summarize` 提示模板与其参数补全。

### 一键运行

```bash
export PATH="$HOME/.cargo/bin:$PATH"
cd EGM

# HTTP（默认 127.0.0.1:7310，Bearer token 为 dev-token）
cargo run -p egm-demo-server -- --transport http

# stdio（交 MCP Inspector / 标准客户端拉起）
cargo run -p egm-demo-server -- --transport stdio

# 自定义地址 / token（v0.2.0 起强制 Bearer 鉴权，不允许匿名）
cargo run -p egm-demo-server -- --transport http --addr 127.0.0.1:7310 --token dev-token
cargo run -p egm-demo-server -- --transport http --addr 127.0.0.1:7310   # 不传 --token 由 SDK 自动生成 egm_…

# 从 JSON 配置启动（见 SPEC §10 配置项表）
cargo run -p egm-demo-server -- --config ./config.json
```

> `--no-token` 已移除：传入直接报错（匿名访问被禁止）。CLI 参数：`--transport stdio|http`、`--addr <host:port>`、`--token <token>`、`--name <name>`、`--version <ver>`、`--config <path>`。

### 预期输出

- HTTP 模式：进程前台阻塞，监听 `127.0.0.1:7310`，端点 `/mcp`；带 `Authorization: Bearer dev-token` 握手后可 `tools/list`（含 4 个演示工具 + 2 个元工具）并逐工具调用。不传 `--token` 时由 SDK 自动生成 `egm_…` 高熵 token；0.2.0 起强制 Bearer，不允许匿名。
- stdio 模式：经子进程 stdio 收发 JSON-RPC；响应可能并发乱序，客户端按 `id` 关联。
- 全部演示业务数据在进程内存，不落盘；退出即清空。

### 对应证据

| 链路 | 证据路径 |
| --- | --- |
| M2 内核 e2e 01–34（分页 / 乐观锁 / preview-apply / MRTR / 鉴权 / 并发 / 进度 / 取消 / 审计 / Tasks） | [`docs/evidence/m2-core/`](../docs/evidence/m2-core/) |
| 早期握手 / 鉴权快照 01–12（HTTP + stdio） | [`docs/evidence/egm-proto/`](../docs/evidence/egm-proto/) |
| 中间件 / 宿主层单测产物 | [`docs/evidence/m2-libs/`](../docs/evidence/m2-libs/) |

## 配套验证用例（仓内其他位置）

| 用例 | 路径 | 用途 | 证据 |
| --- | --- | --- | --- |
| Android demo App（Kotlin） | [`android/demo/`](../android/demo/) | 验证 JNI 桥接与门面：`demo_echo` / `demo_add` / `demo_failing`，界面三控件启停服务。 | JVM 冒烟 [`docs/evidence/m3/jvm-smoke/`](../docs/evidence/m3/jvm-smoke/)（15 个请求 / 响应文件已被 0.3.0 覆盖重写）；真机复测 5/5 为 **v0.1.0 历史记录**（最终版 APK `25ec9685…` 证据 `device-smoke-run4/`；旧构建 `d9a7c5ee…` 的 `device-smoke-run3/` 为历史对照；修复前缺陷记录 `device-smoke-run/`、`device-smoke-run2/`）。**0.3.0 未做真机实测**（IPv4-only loopback/selected/all 连通、demo 新 UI、强制 token 真机链路、LSPosed 注入均未在真机验证）。 |
| LSPosed 模块接入模板 | [`examples/lsposed/`](lsposed/) | LSPosed 模块注入目标应用主进程的集成模板（`EgmLsposedEntry.kt`），不随 AAR 编译；进程模型 / 生命周期 / Token 安全见 [`docs/LSPOSED.md`](../docs/LSPOSED.md)。本轮未在真机 LSPosed 环境实测。 | — |
| 互操作对照探针（Python 标准库客户端） | [`interop/mcp_client.py`](../interop/mcp_client.py)、[`interop/run_compare.py`](../interop/run_compare.py)、[`interop/probe_mt.py`](../interop/probe_mt.py) | 零第三方依赖严格客户端，对 MT MCP 与 EGM demo 各跑 19 场景对照。 | [`docs/evidence/interop/`](../docs/evidence/interop/) |
| 独立 Rust rmcp 客户端 | [`interop/egm-client/`](../interop/egm-client/) | rmcp 3.16 标准客户端，双端握手 / 列表 / 调用对照；用法见其目录 README。 | [`docs/evidence/interop/egm-client/`](../docs/evidence/interop/egm-client/) |

## 复跑验收

仓内一键验收（构建 / 测试 / 文档 / 打包清单 / Android 产物核对）：

```bash
bash scripts/verify.sh              # 全量
bash scripts/verify.sh --skip-android   # 仅 Rust 侧
```
