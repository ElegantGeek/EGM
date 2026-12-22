# EGM v0.1.0 独立复核 · Part-Evidence（verify.sh 复跑 + 证据/哈希/数字核验）

- 复核时间：2026-12-20 21:54（Asia/Shanghai, UTC+8）
- 范围：仅脚本复跑与静态证据/产物核验；**未跑 adb、未碰手机、未改源码与文档**。
- 可写文件仅限本文件；`scripts/verify.sh` 只读。复跑日志：`/tmp/egm-verify-review.log`。
- 基线宣称：`docs/ACCEPTANCE.md` / `README.md` —— PASS=21，FAIL=0，WARN=3；证据合计 588。

---

## 1. 复跑结论表

| 项 | 实测 | 基线宣称 | 结论 |
| --- | --- | --- | --- |
| 退出码 | 0（`EXIT=0`） | 全部硬性通过为 0 | ✅ 一致 |
| PASS / FAIL / WARN | **21 / 0 / 3** | 21 / 0 / 3 | ✅ 一致 |
| 耗时 | 42 s（cargo build 4.18s + test 2.66s + doc 3.41s + package/Android 核对） | 预计 1–3 分钟 | ✅ 一致 |
| 单测计数 | egm-core 7 / egm-host 14 / egm-middleware 22 = **43**；doctest 3（core/host/middleware 各 1）；egm-jni 0、egm-demo-server 0；**0 failed** | 43 单测 + 3 doctest，0 failed | ✅ 一致 |
| 证据总数 | 588（复跑前后均 588，脚本未写 evidence） | 588 | ✅ 一致 |
| WARN 性质 | 3 条均为内部依赖 crate（egm-core / egm-jni / egm-demo-server）离线 sibling 未入注册索引，无法出 `.crate` | 已知发布约束，非代码缺陷 | ✅ 一致 |

### 1.1 逐条 PASS 清单（与日志对应）

| # | 检查项 | 结果 |
| --- | --- | --- |
| 1 | `cargo build --workspace --offline` | ✅ |
| 2 | `cargo test --workspace --offline` | ✅（43 单测 + 3 doctest，0 failed） |
| 3 | `cargo doc --workspace --no-deps --offline` | ✅ |
| 4 | `cargo package --list egm-core` | ✅ |
| 5 | `cargo package --list egm-middleware` | ✅ |
| 6 | `cargo package --list egm-host` | ✅ |
| 7 | `cargo package --list egm-jni` | ✅ |
| 8 | `cargo package --list egm-demo-server` | ✅ |
| 9 | `cargo package egm-middleware` → `target/package/egm-middleware-0.1.0.crate`（11 files, 20.6 KiB compressed） | ✅ |
| 10 | `cargo package egm-host` → `target/package/egm-host-0.1.0.crate`（10 files, 15.0 KiB compressed） | ✅ |
| 11 | release AAR 存在 | ✅ |
| 12 | AAR 含 `classes.jar` | ✅ |
| 13 | AAR 含 `jni/arm64-v8a/libegm_jni.so` | ✅ |
| 14 | AAR 清单合并 `INTERNET` 权限 | ✅ |
| 15 | maven AAR 存在 | ✅ |
| 16 | maven AAR 含 arm64-v8a `.so` | ✅ |
| 17 | maven AAR 与 release AAR 摘要一致 | ✅ |
| 18 | maven POM 存在 | ✅ |
| 19 | demo APK 存在 | ✅ |
| 20 | APK 含 `lib/arm64-v8a/libegm_jni.so` | ✅ |
| 21 | APK 无多余 ABI / 原生库 | ✅ |

WARN×3：`egm-core` / `egm-jni` / `egm-demo-server` 离线未出 `.crate`（日志 L205–212、L218–225、L231–238，错误均为 `no matching package named \`egm-*\' found … rsproxy-sparse index`）。

---

## 2. 产物哈希 / 大小 / 条目核验（独立复算，非脚本输出）

### 2.1 哈希与大小

| 产物 | 实测大小（B） | 期望大小（B） | 实测 sha256 | 期望 sha256 | 结论 |
| --- | --- | --- | --- | --- | --- |
| `android/egm/build/outputs/aar/egm-release.aar` | 2,659,449 | 2,659,449 | `2f813a40d83e32ac038d072dc71a3e6ae1f0786733b98ec409bf3919785d0cdb` | 同左 | ✅ 一致 |
| `android/maven/com/elegantgeek/egm/egm/0.1.0/egm-0.1.0.aar` | 2,659,449 | 2,659,449 | `2f813a40d83e32ac038d072dc71a3e6ae1f0786733b98ec409bf3919785d0cdb` | 同左 | ✅ 一致（双 AAR 摘要相同） |
| `android/demo/build/outputs/apk/debug/demo-debug.apk` | 22,655,977 | 22,655,977 | `d9a7c5eea89474f9f2e770526cb825edd762b62bbef83bbb20f7e32384bf7528` | 同左 | ✅ 一致 |

### 2.2 AAR / APK 内条目

| 核验项 | 实测 | 期望 | 结论 |
| --- | --- | --- | --- |
| release AAR 条目 | `R.txt`、`AndroidManifest.xml`（443 B 明文 XML）、`classes.jar`（28,942 B）、`proguard.txt`、`META-INF/…/aar-metadata.properties`、`jni/arm64-v8a/libegm_jni.so` | 含 classes.jar 与 arm64 `.so` | ✅ |
| maven AAR 条目 | 同上 8 条目，含 `classes.jar`（28,942 B）与 `.so` | 含 arm64 `.so` | ✅（脚本 L134 未查 maven AAR 的 classes.jar） |
| `.so` 大小（AAR / maven AAR / APK） | 均 **9,028,232 B** | 9,028,232 B | ✅ |
| `.so` ELF 头 | `7f 45 4c 46 02 01 …` = ELF64；e_machine `0xb7` = AArch64；e_type `03` = DYN（共享库） | ELF64 / AArch64 / DYN | ✅ |
| JNI 导出符号 | 6 个：`Java_com_elegantgeek_egm_EgmNative_create / destroy / registerTool / start / status / stop` | 6 个 JNI 符号导出 | ✅ |
| AAR 清单权限 | 含 `android.permission.INTERNET` | 合并 INTERNET | ✅ |
| APK 清单权限 | AXML 字符串池含 `android.permission.INTERNET`；另合并声明 `android.permission.DUMP`（来自 `androidx.profileinstaller.ProfileInstallReceiver`，系统签名级 receiver 权限，非应用获权） | 含 INTERNET | ✅（DUMP 见 N3） |
| APK 原生库 ABI | `lib/` 下仅 `lib/arm64-v8a/libegm_jni.so` 一个 `.so`，无其他 ABI / 多余 `.so` | 仅 arm64-v8a | ✅ |

### 2.3 maven 校验和文件与 POM

- 目录：`android/maven/com/elegantgeek/egm/egm/0.1.0/`，含 `egm-0.1.0.aar`、`.pom` 及各自 `.md5 / .sha1 / .sha256 / .sha512`。
- 逐算法复算（`openssl dgst`）：AAR 与 POM 的 md5 / sha1 / sha256 / sha512 **全部与校验和文件一致**（8/8 OK）。
- POM 内容实测：
  - 坐标：`groupId=com.elegantgeek.egm`，`artifactId=egm`，`version=0.1.0`，`packaging=aar` ✅
  - 依赖：`org.jetbrains.kotlin:kotlin-reflect:2.4.20`，`<scope>api</scope>` ✅
  - license：Apache-2.0 ✅
  - 无 Gradle Module Metadata（`.module`），与 ACCEPTANCE §7 遗留说明一致。

---

## 3. 证据目录审计

### 3.1 文件计数（`find … -type f | wc -l`）

| 证据目录 | 实测 | ACCEPTANCE 宣称 | 结论 |
| --- | --- | --- | --- |
| `docs/evidence/egm-proto/` | 31 | 31 | ✅ |
| `docs/evidence/m2-core/` | 110 | 110 | ✅ |
| `docs/evidence/m2-libs/` | 7 | 7 | ✅ |
| `docs/evidence/interop/` | 192（`comparison.json` 1 + `egm-client/` 81 + `mt-live/` 110） | 192 | ✅ |
| `docs/evidence/m3/` | 69（`device-smoke/` 3 + `device-smoke-run/` 16 + `device-smoke-run2/` 16 + `device-smoke-run3/` 16 + `jvm-smoke/` 18） | 69 | ✅ |
| `docs/evidence/mt-mcp/` | 179（`jadx-mcp-src/` 95 + `live/` 80 + 根目录 4：`jadx.log` / `manifest-tree.txt` / `mt2.26.12.apk` / `tool-names.txt`） | 179 | ✅ |
| **合计** | **588** | **588** | ✅ |

注：`docs/review/` 不在 `docs/evidence/` 内，不计入。复跑前后总数均 588，verify.sh 未改动 evidence。

### 3.2 JSON / SSE 有效性批量校验

- 扫描范围：`.json` / `.request.json` / `.response.body`（SSE 文件逐行解析 `data:` 后 JSON）；共校验 **287** 个 JSON / SSE data 负载（其中 SSE 文件 53 个）。
- 解析失败 19 个，逐条复核后**全部为预期内，非损坏**：
  - 纯文本错误体 13 个：401 `Unauthorized`（mt-live 10/11/12 等）、406 `Not Acceptable: Client must accept both application/json and text/event-stream`（egm-client 12/13、mt-live 13/14/15/18/19）、405 MT 浏览器提示页（mt-live 16）；
  - 故意构造的畸形 JSON 请求 3 个：`egm-client/17-malformed-json.request.json`、`mt-live/17-…`、`mt-mcp/live/21-…`（内容 `{bad json`，用于 -32700 解析错误取证）；
  - JSONL 多对象 2 个：`egm-client/rust-client-egm-run.json`、`rust-client-mt-run.json`（每行一个 JSON 对象，逐行解析全部 OK；整文件 strict JSON 报 `Extra data`，属格式约定，非损坏）；
  - 其余 1 个为上述同类文本体。
- m2-libs 6 个 `.json` 全部解析 OK。

### 3.3 `docs/evidence/m3/device-smoke-run3/` 逐条断言核对

5 组请求 / 响应头 / 响应体齐全；**5 个 headers 均为 `HTTP/1.1 200`**（`content-type: text/event-stream`）。

| # | 用例 | 实测断言 | 期望 | 结论 |
| --- | --- | --- | --- | --- |
| 01 | `initialize` | `protocolVersion=2025-11-25`；capabilities `logging / completions / prompts / resources / tools` 全；`serverInfo.name=egm-demo-app`，`version=0.1.0`；回 `mcp-session-id` | 同左 | ✅ |
| 02 | `tools/list` | 5 工具：`demo_add / demo_echo / demo_failing / egm_server_status / egm_audit_tail`；`demo_add` properties `a/b`，required `["a","b"]`；`demo_echo` property `text`，required `["text"]`；**不含 `arg0/arg1`** | 同左 | ✅ |
| 03 | `tools/call demo_echo` | `ok:true`；`structuredContent.data.echo="hello-device"`；`isError:false` | 同左 | ✅ |
| 04 | `tools/call demo_add` | `ok:true`；`structuredContent.data=3`；`isError:false` | 同左 | ✅ |
| 05 | `tools/call demo_failing` | HTTP 200 SSE 正常返回、未断连；`isError:true`；`error.code=INTERNAL`；message 含 `EgmException: tool 'demo_failing' failed: java.lang.IllegalStateException: demo_failing: 预期内的工具异常（错误路径验证）` | 同左 | ✅ |

`NOTE.md` 与上述内容一致（被测包 21:34 构建、22,655,977 B、sha `d9a7c5ee…bf7528`）。

### 3.4 `docs/evidence/m3/device-smoke-run/` 与 `run2/` NOTE 一致性

- **run（修复前首轮）**：NOTE 称 05 响应体 0 字节、headers `HTTP/1.1 -1`、`IncompleteRead`；实测 05 body 0 B、headers `HTTP/1.1 -1` ✅；02 体实测参数名退化为 `arg0 / arg1` ✅。NOTE 与证据相符。
- **run2（中间调试轮次）**：NOTE 称「参数名问题已修复，但 `05-call-failing` 仍断连（RemoteDisconnected）」。**实测与 NOTE 表述不完全相符**：run2 全部 5 个 headers 均为 `HTTP/1.1 -1`，5 个 body 全 0 字节——即 01–04 并未成功拿到响应，连接在早期即被中断，并非仅 05 失败。证据本身是失败轮次（与 ACCEPTANCE §3 修复前记录定性一致），但 NOTE 措辞偏乐观，见 M1。

### 3.5 `docs/evidence/m2-core/` 场景与敏感信息

- 场景前缀 `01`–`34` **齐全**（01 initialize … 34 tasks-get-unknown）；31–34 tasks 证据存在且自洽：
  - 31 `tasks/get` → `resultType=complete`，`status=input_required`；
  - 32 `tasks/update` → `complete`；
  - 33 `tasks/cancel` → `complete`；
  - 34 `tasks/get` 未知 task → `-32602` `task_not_found: no-such-task`。
- 鉴权 / Origin / 并发 / 进度 / 取消证据存在：
  - 401：22-no-token、23-bad-token（2 条，`error.code=10001 / egmCode=PERMISSION_DENIED / reason=token_rejected`）；
  - 403：24-bad-origin（`10002 / reason=origin is not allowed`）；
  - 503：25-concurrency-0（`10003 / egmCode=UNAVAILABLE / reason=max_concurrent_reached`）；25-concurrency-1 → 200；
  - 进度：26-progress-notification；取消：27-cancelled-notification；
  - 另：10-logging-set-level → 404 `-32601`；11-unknown-method → 404 `-32601`；16-bad-cursor；20-doc-write-conflict；21-MRTR confirm/resolve；29-audit-tail；30-audit-persist。
- `audit.jsonl`：14 行；grep `Bearer / mtmcp_ / token / secret / authorization` **无命中**，无 token 明文落盘。
- `evidence-config.json`：内含测试 token `"dev-token"`（配置证据，非审计落盘文件；与审计条目区分，可接受，见 N2）。

### 3.6 `docs/evidence/m3/jvm-smoke/` 测试计数

| TEST-*.xml | tests | failures | errors | skipped |
| --- | --- | --- | --- | --- |
| `TEST-com.elegantgeek.egm.JvmSmokeTest.xml` | 1 | 0 | 0 | 0 |
| `TEST-com.elegantgeek.egm.RegistryReflectionTest.xml` | 1 | 0 | 0 | 0 |

与 ACCEPTANCE §5「2 tests failures=0」、`SMOKE-RESULT.md` 宣称一致 ✅。

### 3.7 `docs/evidence/interop/comparison.json` 汇总

- 19 场景；分类实测：**consistent 10 / expected-diff 8 / review 1 / blocked 0**，与 `docs/INTEROP.md` L39「一致 10 / 预期差异 8 / 复核 1 / 阻塞 0」一致 ✅。
- 逐行抽查与矩阵相符：1 initialize（版本协商差异属预期）、2 notifications 202、3 ping、4 tools-list（MT 89 工具 / 845,283 B；EGM 6 工具 / 1,571 B）、5/6 调用、7 未知方法 `-32601`、8 未知工具（预期差异）、9 多余参数宽容、10/11 401（信封结构预期差异）、12 仅 json Accept（预期差异）、13 不含 json 406、14 resources（预期差异）、15 prompts（预期差异）、16 批量（预期差异）、17 畸形 JSON `-32700`、18 Origin（**复核项**：MT 403 / EGM 200 放行）、19 GET（预期差异，MT 405 / EGM 200 SSE）。
- MT 真实对端 200 证据存在（`mt-live/01-initialize.response.body`：`serverInfo={name:"MT MCP", version:"0.2.0"}`，protocolVersion `2025-03-26`；`02-tools-list.response.body` 845,283 B、89 工具）✅。

### 3.8 `docs/evidence/egm-proto/` 齐全性

`01`–`12` 前缀齐全（31 文件）：01 initialize、02 tools/list、03 call-status、04 call-audit-tail、05 无鉴权、06 错 token、07–09 stdio initialize/tools-list/call-status、10 discover-2026、11 discover 缺方法头、12 tools-list-2026。07–09 stdio JSON 全部解析 OK；05/06 401 体为 `10001 PERMISSION_DENIED / token_rejected`。

---

## 4. verify.sh 覆盖评估（任务 5）

### 4.1 已覆盖

- cargo build / test / doc 退出码；`cargo package --list` 5 crate 清单；叶子 crate 出 `.crate`；
- AAR / maven AAR / APK 存在性；AAR `classes.jar` 与 arm64 `.so`；AAR INTERNET；maven AAR `.so`；双 AAR 摘要一致；POM 存在；APK `.so`；APK 无多余 ABI；证据总数打印。

### 4.2 缺少 / 偏弱的检查（建议项）

| # | 脚本位置 | 缺口 | 建议 |
| --- | --- | --- | --- |
| G1 | L46 / L52 / L58 | 只判命令退出码，**不解析 `test result: N passed / M failed`**；测试被过滤 / 0 用例也返回 0，PASS 可能恒真 | 汇总各 target `test result:` 行，断言 failed=0 且 passed ≥ 基线（43 单测 + 3 doctest） |
| G2 | L126–127 / L136 / L156–157 | sha256 与 size **仅 echo，不与期望值比对**；产物被替换 / 重编后哈希漂移仍 PASS，不验证新鲜度 | 内置基线表（大小 + sha256）硬比对，不符即 FAIL |
| G3 | L146 | POM 仅查存在；不校验坐标 `com.elegantgeek.egm:egm:0.1.0`、`kotlin-reflect:2.4.20` api、license | 解析 POM 断言 coordinates / dependency / scope / license |
| G4 | （未实现） | maven 校验和文件（`.md5/.sha1/.sha256/.sha512`）与实际摘要一致性未核验 | 复算并比对 8 个校验和文件 |
| G5 | L148–160 | APK 不校验 INTERNET 权限（仅 AAR 清单查了）；APK badging 未做 | 解 AXML 字符串池断言 `android.permission.INTERNET` |
| G6 | L116–119 / L134–135 / L150–151 | `.so` 大小（9,028,232 B）、ELF 类型、JNI 导出符号数未校验 | 校验 `.so` 大小与 ELF64/AArch64/DYN，符号数基线 |
| G7 | L166–171 | 证据计数**只打印不比对**；缺文件 / 增减不会 FAIL | 与基线（588 及分目录 31/110/7/192/69/179）比对 |
| G8 | （未实现） | 不校验证据 JSON 有效性、m3 smoke 断言内容、interop 分类汇总、m2-core 场景齐全性 | 纳入批量 JSON 解析与关键断言抽查 |
| G9 | L110–112 | `check_zip_contains` 用 `grep -q "$2"` **子串匹配**，可能误命中嵌套路径；且依赖 `unzip -l` 列位 | 改精确条目匹配（`unzip -l … | awk '$4==entry'`）；maven AAR 补 `classes.jar` 检查 |
| G10 | L64 | CRATES 列表与 workspace members 一致（已核对：core/middleware/host/jni/examples/egm-demo-server）；无问题，备注 | — |

### 4.3 脚本行为与安全性确认

- 写文件范围：仅 `target/`（L77 `rm -rf target/package`，cargo 构建产物落 `target/`）；**不写 `docs/evidence/`，不重编 / 覆盖 APK / AAR**。本次复核复跑前后证据均 588 文件，未触碰手机与 adb。
- `set -euo pipefail`（L9）下，`run()`（L32–36）以 `|| RC=$?` 兜底，命令失败不会中断脚本；退出码由 L178 `[ "$FAIL" -eq 0 ] && exit 0 || exit 1` 决定，WARN 不计失败——符合 L8 设计说明。未发现「失败仍退出 0」的路径；但 G1/G2 属「检查强度不足」而非吞错。
- `--skip-android`（L19 / L99–101）：跳过第 6 节全部 Android 核对，证据计数仍执行；行为与用法注释一致。

---

## 5. 问题清单（B 阻塞 / M 应修 / S 建议 / N 备注）

### B 阻塞

无。复跑全绿；产物哈希 / 大小 / 权限 / ABI / 证据计数与文档宣称全部相符。

### M 应修

- **M1 · `docs/evidence/m3/device-smoke-run2/NOTE.md` 措辞与证据不符**
  - 位置：`docs/evidence/m3/device-smoke-run2/NOTE.md`（L3–L5 区域）。
  - 实测：run2 全部 5 个响应头均为 `HTTP/1.1 -1`、5 个 body 全 0 字节（RemoteDisconnected）；NOTE 却表述为「参数名问题已修复，但 05-call-failing 仍断连」，暗示 01–04 已成功。
  - 期望：NOTE 如实描述「连接在早期即中断，01–05 均未拿到有效响应」；参数名是否已修在本轮证据中不可验证。
  - 建议：改写 NOTE 定性；避免复核方据 NOTE 误判 01–04 通过。

- **M2 · verify.sh 不比对产物基线哈希 / 大小，哈希漂移仍 PASS**
  - 位置：`scripts/verify.sh` L126–127、L136、L156–157。
  - 实测：sha256 / size 仅 `echo` 输出，无期望值常量与比对分支；AAR/APK 被替换或重编后只要条目存在即 PASS。
  - 期望：内置基线表（AAR 2,659,449 B / `2f813a40…d0cdb`；APK 22,655,977 B / `d9a7c5ee…bf7528`），不符判 FAIL。
  - 建议：按 G2 实现基线硬比对；本次实测三件产物哈希与基线一致，无现存偏差。

- **M3 · verify.sh 不解析 cargo test 计数，0 用例 / 全过滤也 PASS**
  - 位置：`scripts/verify.sh` L52–53（build/doc 同类，L46–47、L58–59）。
  - 实测：仅看退出码；日志中 `test result: ok. 7/14/22 passed` 未被脚本读取断言。
  - 期望：汇总 passed/failed，断言 failed=0、passed ≥ 基线（43 单测 + 3 doctest）。
  - 建议：按 G1 增加测试数字解析与基线断言。

### S 建议

- **S1 · POM 内容校验缺失**（`scripts/verify.sh` L146）：建议断言坐标 `com.elegantgeek.egm:egm:0.1.0`、`kotlin-reflect:2.4.20` api scope、Apache-2.0 license（本次人工复核均相符）。
- **S2 · maven 校验和文件未复算**（脚本未实现）：建议对 `.md5/.sha1/.sha256/.sha512` 逐算法复算比对（本次人工复核 8/8 一致）。
- **S3 · APK 权限 / `.so` 元信息未校验**（`scripts/verify.sh` L148–160）：建议补 APK INTERNET 权限断言、`.so` 大小 9,028,232 B 与 ELF64/AArch64/DYN 校验、JNI 符号数基线（本次人工复核均相符）。
- **S4 · 证据计数与 JSON 有效性未纳入脚本**（`scripts/verify.sh` L166–171）：建议与基线 588 / 分目录计数比对，并批量解析证据 JSON / SSE data 负载（本次复核 287 负载，19 个失败均为预期内文本体 / 畸形请求 / JSONL）。
- **S5 · 条目匹配偏宽松**（`scripts/verify.sh` L110–112）：`grep -q` 子串匹配建议改精确条目比较；maven AAR 建议补 `classes.jar` 存在性检查。

### N 备注

- **N1 · 两套 demo 工具集不同**：设备冒烟 run3 工具名单为 5 个（`demo_add / demo_echo / demo_failing` + 2 meta，Android demo 前端）；interop EGM 快照为 6 个（`demo_confirm_write / demo_doc_read / demo_doc_write / demo_items_list` + 2 meta，Rust demo 前端，见 `examples/egm-demo-server/src/main.rs` L140）。二者属不同前端构建，证据未标注该差异；建议在 `INTEROP.md` / `ACCEPTANCE.md` 注明工具集来源，避免对照时误判数量矛盾。
- **N2 · 测试 token 落盘位置**：`m2-core/evidence-config.json` 含 `"dev-token"`（配置证据）；审计落盘 `audit.jsonl` 已脱敏，无 Bearer / mtmcp_ / token 明文。复核时已区分两类文件。
- **N3 · APK 合并声明 `android.permission.DUMP`**：来自 `androidx.profileinstaller.ProfileInstallReceiver`（系统签名级 receiver 权限），非应用普通获权；随依赖合并，可接受。
- **N4 · 脚本写入边界**：verify.sh 仅写 `target/`（L77 清理 `target/package`），不改 `docs/evidence` 与 Android 产物；本次复核未使用 adb、未连接手机。
- **N5 · WARN×3 定性**：`egm-core / egm-jni / egm-demo-server` 离线未出 `.crate`，根因为 sibling crate 未入本地注册索引（rsproxy-sparse），属 monorepo 发布期约束，与 ACCEPTANCE §1 / §7 记录一致，非代码缺陷。
- **N6 · 证据快照时间**：Android 产物 mtime 2026-12-20 21:34（AAR 21:34:25 / APK 21:34:43 +0800）；jvm-smoke XML 时间戳 13:33 UTC；run3 证据 13:47 UTC。脚本不复核 mtime 新鲜度。
