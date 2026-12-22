# EGM v0.1.0 文档与宣称一致性（SAFE）复核 — Part Docs

- 复核时间：2026-12-20（UTC+8）
- 方式：只读审计；未改任何文件、未跑 adb、未碰手机、未执行写操作。
- 范围：`README.md`、`docs/SPEC.md`、`docs/ACCEPTANCE.md`、`docs/M3-ANDROID.md`、`docs/INTEROP.md`、`docs/CORE-API.md`、`docs/MIDDLEWARE-HOST.md`、`docs/INTERFACES.md`、`docs/ENV-REPORT.md`、`docs/INTERFACES.md`、`examples/README.md`、`docs/evidence/**/NOTE.md`/摘要 JSON，对照 Rust/Kotlin 源码与落盘证据。
- 结论：**B 阻塞 0**；未发现把未实测写成已通过、未发现产物哈希/计数造假；以下 M/S 项为口径漂移、契约签名滞后与证据留痕缺口。

---

## B 阻塞（无）

已核对：所有「✅/已实测」结论均有落盘证据支撑，证据内容与结论一致；未发现旧轮次通过结论被当作最新结论（旧轮次 `device-smoke-run/`、`device-smoke-run2/` 已在 NOTE.md 与 ACCEPTANCE §3 明确标注「修复前/中间轮次，非通过结论」）。

---

## M 应修

| ID | 位置(file:line) | 问题 | 证据 | 建议修法 |
| --- | --- | --- | --- | --- |
| M1 | `docs/ENV-REPORT.md:6,23,52,93,95,96` | 早期探测快照的旧结论未标注「已被后续轮次取代」，与当前验收口径冲突：①「Android NDK 交叉编译验证未执行/未做 .so 产出」；②「resources/prompts/logging/completions/分页/progress/取消/elicitation/MRTR 端到端链路未验证」；③「审计日志未持久化」；④单测「2 passed」。这些均已被后续证据覆盖：arm64 `.so`/AAR/APK 已出包并哈希登记（ACCEPTANCE §2）；m2-core 04–09/13–16/21/26–27 覆盖上述链路；`m2-core/30-audit-persist.response.json` + `audit.jsonl`（14 行）证明持久化；当前单测 43 + doctest 3（ACCEPTANCE §1）。 | `docs/evidence/m2-core/30-audit-persist.response.json`（entries=14, token_redacted=true, persistPath 落盘）；`docs/evidence/m2-core/audit.jsonl`（14 行）；`docs/ACCEPTANCE.md:16,26–44`；源码 `egm-host/src/audit.rs:94` `new(ring_size, persist_path)` 回载逻辑 | 在 ENV-REPORT 头部加「早期环境快照，链路/产物结论以 `ACCEPTANCE.md` 与 SPEC §0 为准」标注，或刷新 §6 四条与 §4.2 测试数 |
| M2 | `docs/SPEC.md:544,549,557–564,569–570` | SPEC §10 配置表列出但代码未接线/未解析的键：配额 6 个 `maxRequestBodyBytes`/`maxBatchResponseBytes`/`maxJsonDepth`/`maxArrayItems`/`maxJsonValues`/`maxNumberChars`；`auth.storage`；`audit.level`；`android.foregroundService`/`android.notificationChannel`。`EgmConfig::from_json_str` 只解析 `maxIssues`/`maxIssuesCodepoints`，未知字段被忽略（CORE-API §4 亦注明「未知字段忽略」）。 | `egm-core/src/config.rs:103–121`（QuotaConfig 仅 `max_issues,max_issues_codepoints`）、`config.rs:29–49`（AuthConfig 无 storage）、`config.rs:67–82`（AuditConfig 无 level）；全仓 grep 上述 6 个配额键名 0 命中 | 在 SPEC §10 表中标注「未接线/预留」，或从可配置键中移除；CORE-API §3.6/§4 现状与代码一致，无需改 |
| M3 | `docs/SPEC.md:981,982,987,988,990,992,993` | §15 能力矩阵把代码未实现的能力标为 ✅，与 CORE-API §8 实现状态矩阵冲突：资源订阅（subscribe/listen）、资源更新通知、日志级别接收设置、日志通知 `notifications/message`、Elicitation `elicitation/create`、Roots `roots/list`、Sampling `sampling/createMessage`。CORE-API §8 对应行均标「未实现」。 | `docs/CORE-API.md:314,315,319,320,323,333,334`；源码 `egm-core/src/handler.rs` 仅见 `list_resources/list_templates/list_prompts`，无 roots/sampling/elicitation/subscribe 分支 | 矩阵与 CORE-API §8 对齐：上述行改 ◐/☐ 或备注「能力位声明、流程未接线」；日志级别行与 §0 ◐、限制②一致 |
| M4 | `docs/INTERFACES.md:325–329` | §3 `RunningServer` 契约签名与实现不符：契约写 `addr() -> std::net::SocketAddr`、`shutdown(self) -> anyhow::Result<()>`；实现为 `addr() -> String`、`shutdown(&mut self) -> ()`，且实现另有契约未列的 `wait(self)`。 | `egm-core/src/server.rs:248`（`addr(&self) -> String`）、`:253`（`port(&self) -> u16`）、`:263`（`shutdown(&mut self)`）、`:273`（`wait(self)`）；CORE-API §3.3 记的是实现现状（String / `&mut self` / wait） | 按实现更新 INTERFACES §3 签名，并补 `wait`；或在契约偏差说明（§四）登记该偏离 |

---

## S 建议

| ID | 位置(file:line) | 问题 | 证据 | 建议修法 |
| --- | --- | --- | --- | --- |
| S1 | `README.md:48` | `EgmServer` 条目误列 `addr`/`port` 方法；代码中二者在 `RunningServer` 上，`EgmServer` 无 `addr()`/`port()`（仅 `status_json` 等）。CORE-API §3.2/§3.3 归类正确。 | `egm-core/src/server.rs:121–187`（EgmServer 无 addr/port）、`:248,253`（RunningServer::addr/port） | 将 `addr`/`port` 从 README `EgmServer` 条目移到 `RunningServer` 条目 |
| S2 | `docs/SPEC.md:37,44` | §0 限制编号交叉引用错位：Schema 行标「限制⑨」应为⑧（README/ACCEPTANCE 限制⑧=Schema 子集）；host x86_64 `.so` 行标「限制⑩」应为⑨（限制⑨=ABI 覆盖）。 | `README.md:240,241`（⑧ Schema、⑨ ABI）；`docs/ACCEPTANCE.md:100`（⑨ host x86_64 仅供单测） | 两处括号编号改为⑧/⑨ |
| S3 | `docs/CORE-API.md:380` | 严格头拒绝状态写「400/401」，README 限制⑥、ACCEPTANCE ⑥ 均写「400」；状态码口径不统一。 | `README.md:238`；`docs/ACCEPTANCE.md:97` | 统一为 400（或注明 401 仅鉴权分支），避免接入方误判 |
| S4 | `docs/evidence/m2-libs/test-output.txt`；对照 `docs/ACCEPTANCE.md:16`、`README.md:220` | doctest 宣称 3（core/host/middleware 各 1），但落盘的 `test-output.txt` 仅留存 host、middleware 各 1 个 doctest（共 2）；core  doctest 输出未留痕。core `lib.rs` 确有 ` ```no_run ` 示例块，代码侧存在第 3 个 doctest。 | `docs/evidence/m2-libs/test-output.txt`（Doc-tests egm_host 1、egm_middleware 1）；`egm-core/src/lib.rs:13–29`（no_run 示例块） | 补 core doctest 运行输出入证据，或在 ACCEPTANCE 注明 core doctest 未单独留痕 |
| S5 | `docs/SPEC.md:299` | §7.1 称 TokenVault 记录「clientName / createdAt / lastUsedAt / lastIp」，但 `TokenRecord` 结构无 `last_ip` 字段。 | `egm-host/src/token.rs`（TokenRecord：credential_id/client_name/digest/created_at/last_used_at/expires_at）；`docs/INTERFACES.md:256–263` 同 | 删去 `lastIp` 表述，或在结构中补该字段 |

---

## N 备注（已核对一致 / 非问题）

| ID | 位置 | 核对结论 |
| --- | --- | --- |
| N1 | 产物 `android/egm/build/outputs/aar/egm-release.aar` | 实测 2,659,449 B，sha256 `2f813a40d83e32ac038d072dc71a3e6ae1f0786733b98ec409bf3919785d0cdb`，与 ACCEPTANCE §2 表、M3-ANDROID §6.2 一致 ✓ |
| N2 | 产物 `android/maven/.../egm-0.1.0.aar` | 实测 2,659,449 B，sha256 同上，与 release AAR 一致 ✓ |
| N3 | 产物 `android/demo/build/outputs/apk/debug/demo-debug.apk` | 实测 22,655,977 B，sha256 `d9a7c5eea89474f9f2e770526cb825edd762b62bbef83bbb20f7e32384bf7528`，与 ACCEPTANCE §2、M3-ANDROID §6.2、run3 NOTE 一致 ✓ |
| N4 | 证据文件计数 | 实测 egm-proto 31 / m2-core 110 / m2-libs 7 / interop 192 / m3 69 / mt-mcp 179，合计 588，与 ACCEPTANCE §4 表逐项一致 ✓ |
| N5 | 单测数 | core 7（`#[test]` 计数 3+1+3）、host 14、middleware 22，与 README 验证表、ACCEPTANCE §1 一致；`test-output.txt` 中 host 14 + middleware 22 全 ok、0 failed ✓ |
| N6 | JVM 冒烟 | `TEST-*.xml` 两套件各 tests=1、failures=0、errors=0，与 README/M3-ANDROID/ACCEPTANCE「2 tests, failures=0」一致 ✓ |
| N7 | 互操作 19 场景 | `comparison.json` 19 行：consistent 10 / expected-diff 8 / review 1，无 blocked；与 INTEROP §1.1 汇总（一致 10 / 预期差异 8 / 复核 1 / 阻塞 0）一致 ✓；MT 89 工具/845,283B、EGM 6 工具/1,571B 与 summary.json 一致 ✓ |
| N8 | m2-core 场景编号 | 01–34 编号齐全（21/25 含变体），与 README「34 组场景」、ACCEPTANCE §4 一致 ✓ |
| N9 | Rust 公共 API 名 | README §46–61、CORE-API §3、MIDDLEWARE-HOST 所列类型/函数在 `egm-core/src/lib.rs`、middleware/host 导出清单中均可 grep 到；未发现写错名/漏列关键 API（除 S1 归类问题）✓ |
| N10 | Kotlin 公共 API | `EgmServer`/`Builder`/`EgmStatus`/`EgmException`/`@EgmTool`/`@EgmToolParam` 及属性、方法与 `android/egm/src/main/kotlin/com/elegantgeek/egm/` 源码一致；6 个 JNI 符号 `Java_com_elegantgeek_egm_EgmNative_{create,registerTool,start,stop,status,destroy}` 在 `egm-jni/src/lib.rs:351–441` 与 Kotlin `EgmNative.kt` 一一对应 ✓ |
| N11 | CLI 参数 | `--transport/--addr/--token/--no-token/--name/--version/--config` 7 个参数在 `examples/egm-demo-server/src/main.rs:211–236` 全部解析；README §200、examples/README 命令与参数一致 ✓ |
| N12 | demo 工具/资源/提示/补全 | 代码登记 4 演示工具（`demo_items_list/demo_doc_read/demo_doc_write/demo_confirm_write`）+ 1 静态资源 + 1 模板 + 1 提示 + 1 补全，与 examples README §用途、INTEROP §4.2 六工具清单（4 demo + 2 元工具）一致 ✓ |
| N13 | 文档相对链接 | 全部 Markdown 相对链接（含 `../docs/evidence/...`、`../interop/...`、`egm-demo-server/`）目标文件均存在，无失效链接 ✓ |
| N14 | 已修复问题口径 | F1–F4（route_layer panic / toolCount=0 / 元工具不入审计 / 未知工具复用 -32601）、F5（stdio 乱序）、arg0/arg1、CheckJNI pending-exception 顺序、INTERNET 权限、`fitsSystemWindows`：README/ACCEPTANCE/M3-ANDROID/INTEROP 口径一致；旧缺陷仅保留在 `device-smoke-run/`、`device-smoke-run2/` NOTE 作为缺陷证据，未当作通过结论 ✓ |
| N15 | 已知限制完整性 | README 限制 1–10、ACCEPTANCE §6 与代码行为核对一致：无 `tasks/list`、`logging/setLevel` 未派发、批量 400 `-32600`、Origin 默认不校验、Accept 双值否则 406、严格头可能拒、stdio 乱序、schema 手写子集、仅 arm64-v8a、结构化入参受限；前台保活/通知渠道范围外、无 `.module`（ACCEPTANCE §7）均已如实标注 ✓ |
| N16 | 构建/依赖基线 | POM `kotlin-reflect:2.4.20` api scope ✓；minSdk 24 / compileSdk 35 / JVM 17 / Kotlin 2.4.20 / AGP 8.13.1 ✓；AAR 与 demo Manifest 均含 INTERNET 权限；demo 布局 `fitsSystemWindows="true"` ✓ |
| N17 | 错误码分流 | 未知方法 `-32601`、未知工具 L2 `NOT_FOUND`、鉴权 401 `10001`、策略拒绝 403 `10002`、并发 503 `10003`，与 m2-core/interop 证据体一致 ✓ |
| N18 | 未复核项 | ACCEPTANCE §1 叶子 crate `.crate` 文件数（11/10）与 KiB 大小、`cargo package` 实际产物，属打包写操作，本次只读审计未复跑；证据目录 `mt-mcp/jadx-mcp-src/` 为反编译基线，不计入 EGM 产物 ✓ |
