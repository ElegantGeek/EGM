# device-smoke-run3 — 修复后真机复测（5/5 通过）

被测包：修复版 `demo-debug.apk`（21:34 构建，22,655,977 B），
sha256 `d9a7c5eea89474f9f2e770526cb825edd762b62bbef83bbb20f7e32384bf7528`。
含 INTERNET 权限、`fitsSystemWindows` 布局、KParameter 参数名、CheckJNI pending-exception 顺序修复。

设备：一加 13 / Android 17，ABI arm64-v8a，经 EasyTier `127.0.0.1:25555`。

## 用例结果（均 HTTP 200，SSE `text/event-stream`）

| # | 用例 | 结果 | 关键断言 |
| --- | --- | --- | --- |
| 01 | initialize | ✅ 200 | `protocolVersion 2025-11-25`；capabilities `logging/completions/prompts/resources/tools` 全；`serverInfo.name=egm-demo-app`，`version=0.1.0` |
| 02 | tools/list | ✅ 200 | 5 工具：`demo_add / demo_echo / demo_failing / egm_server_status / egm_audit_tail`；`demo_add` properties `a/b`（required `[a,b]`），`demo_echo` `text`；无 `arg0/arg1` |
| 03 | tools/call `demo_echo` | ✅ 200 | `ok:true`，`structuredContent.data.echo="hello-device"`，`isError:false` |
| 04 | tools/call `demo_add` | ✅ 200 | `ok:true`，`structuredContent.data=3`，`isError:false` |
| 05 | tools/call `demo_failing` | ✅ 200 | SSE 正常返回、未断连；`isError:true`，`error.code=INTERNAL`；message 含 `EgmException: tool 'demo_failing' failed: java.lang.IllegalStateException: demo_failing: 预期内的工具异常（错误路径验证）` |

请求/响应（request.json / response.headers / response.body）见本目录 `01`–`05`。
