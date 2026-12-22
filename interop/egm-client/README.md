# egm-interop-client（独立 Rust MCP 客户端）

互操作验证用的标准 MCP 客户端，基于 `rmcp 3.16`（`client` +
`transport-streamable-http-client-reqwest`）。**独立工程**：目录内空 `[workspace]`
表使其不并入 EGM 根 workspace；构建产物 target 落在本目录，不污染根 `target/`。

## 构建

```bash
export PATH="$HOME/.cargo/bin:$PATH"
cd EGM/interop/egm-client
CARGO_TARGET_DIR=$PWD/target cargo build
```

## 运行

```bash
EGM_MCP_URL=http://127.0.0.1:7310/mcp \
EGM_MCP_TOKEN=dev-token \
CARGO_TARGET_DIR=$PWD/target cargo run --quiet -- egm_server_status
```

- 不带工具名：只跑握手 + `tools/list`；带工具名：再 `tools/call` 该工具。
- `EGM_MCP_TOKEN` 传**原始 token**（rmcp 内部经 `bearer_auth()` 补 `Bearer ` 前缀，
  不要再手写 `Bearer xxx`）。

## 当前状态（2026-12-20 晚复测）

- ✅ 编译通过（rustc 1.100.1 / edition 2024，rmcp 3.16）。
- ✅ 对真实对端 **MT MCP 0.2.0** 跑通握手 → `tools/list`（89 工具）→ `tools/call
  mt_device_get_info`，证据：`rust-client-mt-run.json`。
- ✅ 对 **EGM demo server**（Streamable HTTP + Bearer）跑通握手 → `tools/list`（6 工具）
  → `tools/call egm_server_status`（双份信封，`toolCount=6`，`isError:false`），
  证据：`rust-client-egm-run.json` / `.stderr`。

## 备选：Python 标准库客户端

若 Rust 工具链/依赖不可用，同目录上一级的 `../mcp_client.py` + `../run_compare.py`
是零第三方依赖的严格 MCP HTTP 客户端，请求头含 `Content-Type` / `Accept` /
`Authorization` / `MCP-Protocol-Version` 等，可作为兜底。
