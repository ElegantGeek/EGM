# EGM 真实对端互操作验证报告（INTEROP）

> 工作包：独立验证，只写 `interop/`、本文件与 `docs/evidence/interop/`；
> 未改动 `egm-core / egm-middleware / egm-host / egm-jni / android / examples / 根 Cargo.toml / SPEC.md / README / 其它 evidence 目录`。
> 验证时间：2026-12-20（Asia/Shanghai）。验证人：互操作验证代理。
> 复测轮次：晚轮（F1–F4 修复后），EGM HTTP 全链路补齐。

## 1. 结论先行（TL;DR）

1. **真实对端 200 证据已拿到**：MT 管理器内置 MCP（MT 2.26.12 / MCP 0.2.0，OnePlus PJZ110 / Android 17）经 EasyTier 转发 `http://127.0.0.1:18888/mcp`，`initialize` 返回 **HTTP 200**，`serverInfo={name:"MT MCP", version:"0.2.0"}`；`tools/list` 200，**89 个工具 / 845,283 字节**。证据：`docs/evidence/interop/mt-live/`。
2. **EGM demo server HTTP 全链路复测通过**：修复后进程绑定 `127.0.0.1:7310` 并监听，`initialize` 200（回 `Mcp-Session-Id`）、通知 202、ping 200、`tools/list` 200（6 工具）、工具调用双份信封、401 鉴权、未知方法/工具、畸形 JSON、Accept 拒绝、批量、GET 流订阅均已实测取证。证据：`docs/evidence/interop/egm-client/`。
3. **F1–F4 已修复并复测通过**（§5.1）；F5 为 stdio 层观察项，规则已写入 `CORE-API.md`。本轮新增观察项 N1–N5（§5.2），多为协议模型/部署边界差异，仅 N2（Origin 未校验）建议在公网暴露前补齐。
4. **两套标准客户端均跑通双端**：Python 标准库严格客户端（`interop/mcp_client.py`、`run_compare.py`）对 MT / EGM 各跑 19 个场景；独立 Rust `rmcp 3.16` client（`interop/egm-client/`）对 MT（89 工具 + 调用）与 EGM（6 工具 + `egm_server_status` 调用）均握手成功。

> **前端工具集说明（2026-12-20 复核）**：本文档互操作对照的 6 工具是 **Rust `demo-server` 前端**（`demo_items_list` / `demo_doc_read` / `demo_doc_write` / `demo_confirm_write` + 2 元工具）；真机冒烟 `docs/evidence/m3/device-smoke-run3/` 暴露的 5 工具是 **Android demo 前端**（`demo_add` / `demo_echo` / `demo_failing` + 2 元工具）。两者属不同前端，工具名与数量不可直接对照；元工具 `egm_server_status` / `egm_audit_tail` 两端一致。

### 1.1 兼容性矩阵（19 场景，机器可读见 `comparison.json`）

| # | 场景 | MT 实测（真实对端） | EGM 实测（HTTP） | 判定 |
| --- | --- | --- | --- | --- |
| 1 | `initialize` | 200，`2025-03-26`，无会话头，`Connection: close` | 200，`2025-11-25`，回 `Mcp-Session-Id`，能力位 logging/completions/prompts/resources/tools | 一致（版本协商差异属预期） |
| 2 | `notifications/initialized` | **202** 空 body | **202** 空 body | 一致 |
| 3 | `ping` | 200 `result:{}` | 200 `result:{}` | 一致 |
| 4 | `tools/list` | 200，89 工具 / 845,283B | 200，6 工具 / 1,571B；外形同构（name/description/inputSchema/annotations） | 一致（规模差异属预期） |
| 5 | `tools/call` 状态工具 | 200，双份信封 | 200，`content[0].text` + `structuredContent`，`isError:false`；`toolCount=6` 与清单一致 | 一致（F2 已修复） |
| 6 | `tools/call` 审计读取 | 200 | 200，`audit_tail` 非空（entries=2） | 一致（F3 已修复） |
| 7 | 未知方法 `foo/bar` | 200，`-32601` Method not found | 200，`-32601`，message `foo/bar` | 一致 |
| 8 | 未知工具 | 200，`-32602` Unknown tool | 200，L2 信封 `isError:true` + `structuredContent.error.code=NOT_FOUND` | 预期差异（错误模型不同，F4 已按 L2 信封修复） |
| 9 | 多余参数 | 200，业务宽容 | 200，`ok:true`，多余参数被忽略 | 一致（两端均宽容） |
| 10 | 无 token | **401**，`text/plain` `Unauthorized`，`WWW-Authenticate: Bearer realm="MT MCP"` | **401**，JSON `error.code=10001` / `egmCode=PERMISSION_DENIED` / `reason=token_rejected`，`WWW-Authenticate: Bearer`（无 realm） | 预期差异（信封结构不同） |
| 11 | 错 token | **401**，同上 | **401**，同上 | 预期差异 |
| 12 | `Accept: application/json`（仅 json） | 200 放行 | **406** `Client must accept both application/json and text/event-stream` | 预期差异（EGM 要求双值同时接受，N3） |
| 13 | `Accept` 不含 json | **406** | **406** | 一致 |
| 14 | `resources/list` | 200，`-32601`（仅 tools 侧） | 200，1 条 demo 资源 `resource://demo/hello` | 预期差异 |
| 15 | `prompts/list` | 200，`-32601` | 200，1 条 demo prompt `demo_summarize` | 预期差异 |
| 16 | 批量数组 `[call, notification]` | 200，数组响应，通知条目省略 | **400** `-32600` `unrecognized JSON-RPC message` | 预期差异（EGM HTTP 路径单消息处理，N1） |
| 17 | 畸形 JSON | 400，`-32700` Parse error，`id:null` | 400，`-32700` Parse error（含行列定位） | 一致 |
| 18 | Origin 不允许 | **403** `Origin is not allowed` | **200** 放行（未做 Origin 校验） | 复核项（N2） |
| 19 | GET `/mcp` | **405** `Allow: POST` | 200 `text/event-stream`（GET 打开 SSE 长流）；无会话 400；仅 json Accept 406 | 预期差异（N4，Streamable HTTP 流订阅语义） |

分类汇总：一致 10，预期差异 8，复核 1，阻塞 0。

## 2. 环境与复跑

### 2.1 拓扑

- VM → EasyTier（`--no-tun`）→ 手机 `bin.mt.plus` 内置 MCP 服务；VM 入口 `127.0.0.1:18888`，手机本机端口 8787（**不要直连 8787**）。
- 手机息屏后 ColorOS 冻结 `bin.mt.plus`，连接 ~10s 超时/Reset；点亮：
  `/home/user/android-sdk/platform-tools/adb -s 127.0.0.1:25555 shell input keyevent KEYCODE_WAKEUP`。

### 2.2 脚本（均可复跑）

| 脚本 | 作用 |
| --- | --- |
| `interop/probe_mt.py` | MT 只读冒烟 20 用例，证据落 `mt-live/` |
| `interop/mcp_client.py` | 标准库严格 MCP 客户端；SSE 解包、`Mcp-Session-Id` 捕获/回填、证据落盘/摘要 |
| `interop/run_compare.py` | 同一组 19 场景分别打 MT / EGM；自动拉起 demo server，检测启动即退出 |
| `interop/capture_egm_stdio.py` | EGM stdio handler 样本采集（辅助） |
| `interop/build_comparison.py` | 汇总双端证据生成 `comparison.json` |
| `interop/egm-client/` | 独立 Rust `rmcp 3.16` client（不并入根 workspace） |

复跑命令：

```bash
export PATH="$HOME/.cargo/bin:$PATH"
cd EGM
cargo build -p egm-demo-server --offline          # 最新 demo 产物
cd interop
python3 probe_mt.py                 # MT 全量冒烟
python3 run_compare.py both         # 双端对照（自动拉起 EGM HTTP）
python3 build_comparison.py         # 生成 comparison.json

# Rust 客户端
cd EGM/interop/egm-client
CARGO_TARGET_DIR=$PWD/target cargo build
EGM_MCP_URL=http://127.0.0.1:7310/mcp EGM_MCP_TOKEN=dev-token \
  CARGO_TARGET_DIR=$PWD/target cargo run --quiet -- egm_server_status
```

## 3. MT 真实对端实测明细（证据 `docs/evidence/interop/mt-live/`）

20 个只读用例全部取证，要点：

- **握手**：`initialize` 200；`serverInfo{MT MCP/0.2.0}`；`capabilities{tools:{}}`；**无 `Mcp-Session-Id`**；`Connection: close`。
- **清单**：`tools/list` 200，**89 工具 / 845,283B**，无 cursor/hasMore。
- **通知/ping**：`notifications/initialized` 202 空 body；`ping` 200 `result:{}`。
- **只读调用**：`mt_device_get_info`（设备/内存/存储/ABI/MT 版本）、`mt_file_get_access_policy`（homePath + rules + managedPaths）、`mt_apk_list_installed_apps`（limit 5, user）均 200，双份信封。
- **错误分支**：未知方法 `-32601`；未知工具 `-32602` Unknown tool；缺参业务错误信封定位 `/path`；畸形 JSON 400 `-32700` `id:null`。
- **鉴权**：无/错 token 均 **401**，body `Unauthorized`（12B `text/plain`），`WWW-Authenticate: Bearer realm="MT MCP"`。
- **协议边界**：批量数组 200 数组响应；Accept 不含 json → **406**；Origin 不允许 → **403**；GET → **405** `Allow: POST`。
- **版本协商**：请求 `2025-11-25` 回 `2025-11-25`；请求 `2026-07-28`（不支持）回退 `2025-11-25` 不报错；`MCP-Protocol-Version` 头被接收。

> 注：解剖文档曾静态推断 Accept 拒绝为 400，实测纠正为 **406**。

## 4. EGM 端实测明细（证据 `docs/evidence/interop/egm-client/`）

### 4.1 HTTP 握手与会话

- `initialize`（请求 `2025-11-25`）：200，`content-type: text/event-stream`，回 `mcp-session-id`；响应 `protocolVersion 2025-11-25`，`capabilities{logging,completions,prompts,resources,tools}`，`serverInfo{egm-demo-server/0.1.0}`。
- 后续请求必须回填 `Mcp-Session-Id`：缺会话 → 400 `Bad Request: Session ID is required`（证据 `19-get-method.variants.txt`）。
- `notifications/initialized`：**202** `content-length: 0`；`ping`：200 `result:{}`。

### 4.2 工具与业务信封

- `tools/list`：200，6 工具 — `demo_confirm_write`、`demo_doc_read`、`demo_doc_write`、`demo_items_list`、`egm_server_status`、`egm_audit_tail`。
- `egm_server_status`：200，双份信封；`data.toolCount=6`，`data.tools` 与清单一一对应；`audit.entries` 随调用增长；`status=running`，`transport=streamable-http`。
- `egm_audit_tail`：200，返回最近审计条目（本轮 count=2）；元工具/失败调用均入审计。
- `resources/list`：1 条 `resource://demo/hello`；`prompts/list`：1 条 `demo_summarize`。

### 4.3 错误与鉴权分支

| 分支 | EGM 实测 | 证据 |
| --- | --- | --- |
| 无 token | 401，JSON `error.code=10001`、`data.egmCode=PERMISSION_DENIED`、`reason=token_rejected`；`WWW-Authenticate: Bearer`（无 realm）；`connection: close` | `10-no-token.*` |
| 错 token | 401，同上 | `11-bad-token.*` |
| 未知方法 | 200，`-32601` message `foo/bar` | `07-unknown-method.*` |
| 未知工具 | 200，`isError:true`，`structuredContent.error.code=NOT_FOUND`，message `tool_not_found: <name>`，severity `fatal` | `08-unknown-tool.*` |
| 畸形 JSON | 400，`-32700` Parse error（含行列定位） | `17-malformed-json.*` |
| Accept 仅 json | 406 `Client must accept both application/json and text/event-stream` | `12-accept-json-only.*` |
| Accept 不含 json | 406 同上 | `13-accept-no-json.*` |
| 批量数组 | 400 `-32600` `Invalid request: unrecognized JSON-RPC message` | `16-batch.*` |
| Origin 不允许 | **200 放行**（未校验 Origin） | `18-origin-disallowed.*` |
| GET + 会话 + SSE Accept | 200 `text/event-stream`，连接保持为 SSE 长流（5s 超时快照） | `19-get-method.*` |
| GET 无会话 | 400 `Session ID is required` | `19-get-method.variants.txt` |
| GET 仅 json Accept | 406 `Client must accept text/event-stream` | `19-get-method.variants.txt` |

### 4.4 标准客户端互操作

- **Python**：`run_compare.py` 19 场景对双端取证；SSE 帧自动解包，会话头自动捕获回填。
- **Rust rmcp 3.16**：`serve_client` 握手 → `list_tools`（6 工具）→ `call_tool(egm_server_status)` 退出码 0，`isError:false`，双份信封与 `toolCount=6`；证据 `rust-client-egm-run.json` / `.stderr`；对 MT 的记录见 `rust-client-mt-run.json`（89 工具）。

## 5. EGM 问题清单与复测状态

### 5.1 F1–F4：已修复并复测通过

| 编号 | 原问题 | 修复 | 本轮复测结果 | 证据 |
| --- | --- | --- | --- | --- |
| F1 | axum `route_layer` 加在任何路由之前 → 启动 panic（退出码 101），7310 不监听 | 横切层改为整树 `.layer(...)` | 进程绑定 7310 并监听，`initialize` 200，无 panic | `egm-client/01-initialize.*`；旧 panic 记录归档 `egm-client/history/00-http-startup-panic.txt` |
| F2 | `egm_server_status` 报 `toolCount=0 / tools=[]`，与清单不符 | 状态快照并入内置元工具 | `toolCount=6`，`tools` 含 4 宿主工具 + 2 元工具，与 `tools/list` 一致 | `05-call-status-tool.response.body` |
| F3 | 元工具/兜底调用不写审计环形缓冲 | 元工具路径同样 `audit.record(...)` | `audit_tail` 非空；`status.audit.entries` 增长；失败的未知工具调用也入审计 | `06-call-second-tool.response.body`、`05-call-status-tool.response.body` |
| F4 | 未知工具复用 `-32601`（方法未找到） | 改回 L2 工具级信封 | 未知工具 200 + `isError:true` + `structuredContent.error.code=NOT_FOUND`；未知方法仍 `-32601` | `08-unknown-tool.response.body`、`07-unknown-method.response.body` |

**F5（观察项，未改代码）**：stdio 响应可能乱序到达，接入方 MUST 按 JSON-RPC `id` 关联，不能按行序对应。规则已写入 `docs/CORE-API.md` §7 线程规则；HTTP 路径下请求/响应由会话 + id 关联，本轮未观察到乱序。

### 5.2 本轮新增观察项（N1–N5，非阻塞）

- **N1 批量数组未支持**：EGM Streamable HTTP 路径收到 JSON-RPC 数组 → 400 `-32600`。MT 支持批量。若 SPEC 要求批量，需在 handler 层解包数组逐条处理；若明确不支持，应在 SPEC/错误码注释中写明。
- **N2 Origin 未校验**：带 `Origin: http://evil.example` 仍 200。MT 有白名单回 403。本机/内网部署可接受；**公网暴露前建议补 Origin 校验或明确同源/反代边界**。
- **N3 Accept 必须双值**：EGM 要求 `Accept` 同时含 `application/json` 与 `text/event-stream`；仅 json → 406。MT 放行仅 json。属较严格的策略，建议在接入文档注明最小 Accept 值。
- **N4 GET 为 SSE 长流**：EGM 对 GET + 会话 + SSE Accept 打开持续 SSE 流（Streamable HTTP 流订阅语义）；MT 对 GET 直接 405。两端模型不同，客户端需注意 GET 不返回一次性响应。
- **N5 资源/提示为 demo 占位**：EGM 各注册 1 条 demo 资源/提示；MT 完全不支持（`-32601`）。属能力预留差异，非缺陷。

## 6. 未测 / 边界说明

1. **>800KB `tools/list` 未在 EGM 侧复现**：demo 仅 6 工具（约 1.5KB）。客户端上限：Python urllib 全量读取无显式上限；rmcp/reqwest 默认 `max_json_response_size=16 MiB`、`max_error_response_size=64 KiB`（`rmcp-3.16.0/src/transport/streamable_http_client.rs`）。MT 845KB 清单在两客户端均未触发上限。大清单场景需后续注册足够工具后复测。
2. **MRTR / 回填（`inputResponses`）流程未在本轮端到端演练**：`demo_confirm_write` 提供首次 `input_required` → 回填 confirm 的演示路径，本轮只做只读探测，未触发回填分支。
3. **2026-07-28 无状态 discover**：本轮未复测该协商路径；历史本机证据见 `evidence/egm-proto/`。
4. **内部重构待观察**：Core 后续将把 egm-core 对 egm-middleware/egm-host 的依赖落地，协议行为不变；若复测时构建短暂失败，等待 1–2 分钟重跑 `cargo build -p egm-demo-server --offline`。

## 7. 产物与证据索引

```
EGM/
├── interop/
│   ├── probe_mt.py                      # MT 只读冒烟脚本（可复跑）
│   ├── mcp_client.py                    # 标准库 MCP 客户端（SSE 解包 + 会话回填）
│   ├── run_compare.py                   # 双端对照 runner（19 场景）
│   ├── capture_egm_stdio.py             # EGM stdio 采集（辅助）
│   ├── build_comparison.py              # 对照矩阵生成器
│   └── egm-client/                      # 独立 Rust rmcp 3.16 client（不并入根 workspace）
│       ├── Cargo.toml  Cargo.lock  src/main.rs  README.md
│       └── target/                      # 构建产物，cargo build 可再生，未随包留存
└── docs/
    ├── INTEROP.md                       # 本报告
    └── evidence/interop/
        ├── comparison.json              # 19 场景双端对照矩阵（机器可读）
        ├── mt-live/                     # MT 20 用例请求/响应/头 + summary.json
        └── egm-client/
            ├── 01..19-*                 # EGM HTTP 19 场景请求/响应/头
            ├── 19-get-method.variants.txt # GET 变体（400/406/200 流）
            ├── rust-client-mt-run.json  # Rust 客户端 × MT（89 工具 + 调用）
            ├── rust-client-egm-run.json # Rust 客户端 × EGM（6 工具 + status 调用）
            ├── rust-client-egm-run.stderr
            ├── stdio/                   # stdio handler 历史样本（辅助）
            └── history/                 # 上一轮 F1 panic / 阻塞归档
```
