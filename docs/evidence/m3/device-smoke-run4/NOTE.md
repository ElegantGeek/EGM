# device-smoke-run4 — 最终版（复核修复后）真机复测（5/5 通过）

被测包：最终版 `demo-debug.apk`（2026-12-20 23:07 重建，22,660,209 B），
sha256 `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd`。
含两轮复核全部修复：句柄表 `HashMap<jlong, Arc<Instance>>`、`with_local_frame`、audit.enabled 接线、
IPv6/裸 IPv6 绑定解析、`audit_tail` limit 钳 200、consumer-rules 回调保留 + `kotlin.Metadata` keep、
Builder 校验、suspend/vararg 拒绝与异常包装、demo 后台线程启动 / 后台销毁 / 生命周期状态位等。

设备：一加 13（PJZ110）/ Android 17，ABI arm64-v8a；经 EasyTier `127.0.0.1:25555` → `adb forward tcp:18777 tcp:39293` 访问。
安装：`adb -s 127.0.0.1:25555 install -r android/demo/build/outputs/apk/debug/demo-debug.apk` → Success。
App 由用户手动打开并点 Start（未重启、未反复拉起）；界面状态：`running: true`，`addr: 127.0.0.1`，`port: 39293`，
`tools: [demo_add, demo_echo, demo_failing, egm_audit_tail, egm_server_status]`（token 仅用于请求头鉴权，不落盘；见用户截图）。
探测脚本：`docs/evidence/m3/device-smoke/probe.py`（只读 5 场景）。

## 用例结果（均 HTTP 200，SSE `text/event-stream`）

| # | 用例 | 结果 | 关键断言 |
| --- | --- | --- | --- |
| 01 | initialize | ✅ 200 | `protocolVersion 2025-11-25`；capabilities `logging/completions/prompts/resources/tools` 全；`serverInfo.name=egm-demo-app`，`version=0.1.0`；`instructions="EGM SDK 桥接验证 demo"`（`EgmServerBuilder::description`→instructions 接线生效）；回 `mcp-session-id` |
| 02 | tools/list | ✅ 200 | 5 工具：`demo_add / demo_echo / demo_failing / egm_server_status / egm_audit_tail`；`demo_add` properties `a/b`（required `["a","b"]`），`demo_echo` property `text`（required `["text"]`）；**无 `arg0/arg1`** |
| 03 | tools/call `demo_echo` | ✅ 200 | `ok:true`，`structuredContent.data.echo="hello-device"`，`isError:false` |
| 04 | tools/call `demo_add` | ✅ 200 | `ok:true`，`structuredContent.data=3`，`isError:false` |
| 05 | tools/call `demo_failing` | ✅ 200 | SSE 正常返回、未断连；`isError:true`，`error.code=INTERNAL`，`severity=fatal`；message 含 `com.elegantgeek.egm.EgmException: tool 'demo_failing' failed: java.lang.IllegalStateException: demo_failing: 预期内的工具异常（错误路径验证）` |

请求/响应（request.json / response.headers / response.body）见本目录 `01`–`05`。

## 与 run3 的差异说明

- run3 被测包为 21:34 旧构建（`d9a7c5ee…`）；本轮 run4 被测包为最终版 `25ec9685…`，五条断言全部复现通过。
- `05-call-failing` 错误 message 文案略有变化：本版为 `jni call_method 失败: Java exception was thrown; pending=Some("com.elegantgeek.egm.EgmException: ...")`，
  仍为 L2 `INTERNAL` 信封、HTTP 200 未断连、`isError:true`，`EgmException` 与预期内异常文本仍在。
- `01-initialize` 新增 `instructions` 字段（`description` 接线结果），run3 无此字段。

## 复测后清理

- 停止服务：`adb -s 127.0.0.1:25555 shell am force-stop com.elegantgeek.egm.demo`（释放 39293 端口与 native 实例）。
- 清理端口转发：`adb forward --remove tcp:18777`。
- 未重启 App、未做题面之外的界面操作。