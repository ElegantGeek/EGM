# EGM v0.1.0 第二轮独立复核 · 验收脚本对抗性 + 文档宣称诚实性复审报告（Part Docs）

> 复核时间：2026-12-20（UTC+8）
> 复核方式：只读审计。除本报告外未改项目内任何文件；未使用 adb、未触碰手机、未重建产物；仅运行允许的 `bash scripts/verify.sh`（只写 `target/`）与只读工具（`sha256sum` / `stat` / `unzip` / `readelf` / `nm` / `openssl` / `grep` / `find` / `cargo clippy` 等）。
> 项目根：`/home/user/Doubao/chats/38460822811982338/EGM/`
> 复审重点：① `scripts/verify.sh` 是否存在「检查写错导致永远 PASS」的缺陷；② 各文档数字/哈希/计数/签名/配置键/限制说明与磁盘现状、源码是否一致；③ 证据抽查（旧构建指向、JVM 用例数、m2-core 是否被改写）；④ 第一轮四份分报告完整性。
> 分级口径：**B 阻塞**（发布前必须处理）/ **M 应修**（本轮应修）/ **S 建议**（可选优化）/ **N 备注**（已核对，非问题）。

---

## 一、verify.sh 对抗审阅结论

### 1.1 自跑结果（实测，非引用文档）

| 命令 | 退出码 | PASS | FAIL | WARN | 实测耗时 | 解析计数 |
| --- | --- | --- | --- | --- | --- | --- |
| `bash scripts/verify.sh`（全量） | **0** | **47** | **0** | **3** | 40.3 s（`real 0m40.347s`） | 单测 44、doctest 3、failed 0 |
| `bash scripts/verify.sh --skip-android` | **0** | **17** | **0** | **3** | 4m44.4s（`real 4m44.429s`；其中 `cargo test` test profile 重建 4m02s，属缓存状态差异） | 单测 44、doctest 3、failed 0 |

- 3 条 WARN 均为 `egm-core` / `egm-jni` / `egm-demo-server` 离线 sibling 未入注册索引、未出 `.crate`（发布期约束，与 ACCEPTANCE §1/§7 口径一致），脚本未将其计入失败，定性正确。
- 全量 47 项硬校验与 REVIEW §6「47 项」口径一致；skip-android 17 项 = build/test/doc ×1 + `package --list` ×5 + 叶子 `.crate` ×2 + 证据分目录 ×6 + 证据总数 ×1。

### 1.2 基线常量与磁盘实测独立复算（不经过脚本）

| 产物 | 磁盘实测大小 | 磁盘实测 sha256 | 脚本基线 | 结论 |
| --- | --- | --- | --- | --- |
| `android/egm/build/outputs/aar/egm-release.aar` | 2,659,758 B | `d4d0d71f707a400d48cbceb921835dde4e2446fe5d8407bc9c67f79588e7ee73` | 2,659,758 / `d4d0d71f…7ee73` | ✅ 一致 |
| `android/maven/.../egm-0.1.0.aar` | 2,659,758 B | `d4d0d71f…7ee73`（与 release AAR 同摘要） | 同上 | ✅ 一致 |
| `android/demo/build/outputs/apk/debug/demo-debug.apk` | 22,661,361 B | `4ce827c998885e3c14b94fe0cfaf27a13897b31339c54fa92a7afe73d3253584` | 22,661,361 / `4ce827c9…3584` | ✅ 一致 |
| 内嵌 `libegm_jni.so`（AAR/maven/APK 各一） | 9,033,616 B | ELF64 / AArch64 / DYN；`nm -D` 导出 6 个 `Java_com_elegantgeek_egm_EgmNative_*` 符号 | 9,033,616 + ELF64/AArch64/DYN + 6 符号 | ✅ 一致 |
| maven 校验和（AAR/POM × md5/sha1/sha256/sha512） | 8 个 sidecar | 逐算法 `openssl dgst` 复算全部一致 | 8 个复算比对 | ✅ 8/8 OK |
| `maven-metadata.xml` + 4 个 sidecar | 存在 | 复算 md5/sha1/sha256/sha512 全部 OK | 脚本未核对 | ⚠️ 见 N-script-1 |

### 1.3 逐项对抗性核查

| 核查点 | 结论 | 说明 |
| --- | --- | --- |
| test result 正则解析是否可能恒真 | ✅ 未发现 | gawk 按 `Doc-tests` 段分隔单测/doctest，累加 passed/failed；实测日志 8+0+14+0+22=44 单测、doctest 1+1+0+1=3，解析值与脚本断言一致；0 用例/全过滤时 passed 低于基线会 FAIL（fail-closed）。 |
| 基线比对变量是否写错 | ✅ 未发现 | `check_baseline` 大小、sha256 分别比对，失败落 `bad`；AAR/maven AAR/APK 三条基线与磁盘实测逐字节吻合。 |
| subshell 变量丢失 | ✅ 未发现 | `PASS/FAIL/WARN` 均为全局自增；`run()` 把退出码落全局 `RC`；证据计数在主 shell 累加。 |
| `set -e` 下失败是否被吞 | ✅ 基本未发现 | 各命令经 `run()` 或 `\|\| RC=$?` 兜底；`grep -c … \|\| true`、`grep -v … \|\| true` 仅吞 grep 无匹配退出码，后续数值/空串断言仍会 FAIL。残留一处 RC 复用问题见 S-script-1。 |
| `|| true` / `|| exit` 吞错 | ✅ 未发现 | 无 `|| true` 包裹硬性断言；`extract_so` 解压失败由后续 `.so` 元信息检查兜底。 |
| `--skip-android` 是否绕过逻辑 | ✅ 符合设计 | Android 段（AAR/maven/POM/校验和/APK/.so）整体跳过；Rust 段与第 7 节证据计数仍执行，skip 运行证据 6 目录 + 总数断言全部在跑。 |
| 临时文件路径冲突 | ✅ 未发现 | `TMP_DIR` 经 `mktemp -d` 唯一化，EXIT trap 清理；无固定路径复用。 |
| POM 断言是否过宽 | ⚠️ 偏宽 | 见 S-script-2：scope 未按依赖逐项绑定。 |
| 校验和复算是否对错文件 | ✅ 未发现 | aar/pom 分支分别绑定 `egm-0.1.0.aar` / `egm-0.1.0.pom`；复算对象与 sidecar 一一对应。 |
| 精确条目匹配 | ✅ 未发现 | `zip_entry_exists` 用 awk 精确匹配第 4 列条目名，未用子串 grep；`classes.jar`、`.so` 条目实测命中。 |
| 证据计数基线 | ✅ 未发现 | 分目录 31/110/7/192/69/179 与总数 588 双比对；实测磁盘同分布。 |

### 1.4 脚本弱点清单（不构成当前误报通过）

| ID | 级别 | 位置 | 问题 | 证据 | 建议修法 |
| --- | --- | --- | --- | --- | --- |
| S-script-1 | S | `scripts/verify.sh:67-68` | `cargo test` 前未重置 `RC`：若步骤 1 `cargo build` 失败使 `RC=1`，而 `cargo test` 成功，`|| RC=$?` 不触发，`RC` 残留 1，L82 会误报「测试退出码非 0」。方向偏严（误 FAIL），非误报通过，但级联场景判读不准。 | L60 `run()` 失败留 `RC=1`；L67 `cargo test … \|\| RC=$?` 成功时不回写；L68 `RC=${RC:-0}` 只补空值。 | L67 前显式 `RC=0;`，再跑测试命令。 |
| S-script-2 | S | `scripts/verify.sh:229-236` | POM 依赖断言过宽：只校验 `kotlin-stdlib`、`kotlin-reflect`、`2.4.20` 存在，且只要出现一个 `<scope>api</scope>` 即通过；未按 dependency 块逐项绑定 scope。若 stdlib 实为 `compile`、reflect 为 `api`，断言仍 PASS。当前 POM 两项均为 `api`，实物无误。 | POM 源文件两项 dependency 均 `api`；脚本未解析 `<dependency>` 块边界。 | 按 `<dependency>` 块切分，分别断言 stdlib/reflect 的 version 与 scope。 |
| N-script-1 | N | `scripts/verify.sh:253-263` | `maven-metadata.xml` 及其 md5/sha1/sha256/sha512 四个 sidecar 存在且复算一致，但脚本未纳入核对（仅核对 AAR/POM 共 8 个）。 | `android/maven/com/elegantgeek/egm/egm/maven-metadata.xml*` 8 文件；本轮手动复算 4/4 OK。 | 可选：把 metadata.xml 一并纳入校验和复算。 |
| N-script-2 | N | `scripts/verify.sh:197-198,215-216,286-287` | 三处内嵌 `.so` 只各自核对大小基线 + ELF 头 + 符号数，未做跨产物 digest 两两比对（AAR ↔ maven AAR ↔ APK）。 | 脚本无 `.so` sha256 相等断言。 | 可选：解包后对三份 `.so` 做 sha256 相等性断言。 |
| N-script-3 | N | `scripts/verify.sh`（证据段） | 未解析 JVM 冒烟 `TEST-*.xml` 的 `tests/failures/errors` 属性；6 用例 0 失败目前只靠证据文件计数（m3 69）覆盖，脚本本身不读 XML 计数。 | 脚本第 7 节仅 `find -type f | wc -l`。 | 可选：解析 `JvmSmokeTest`/`RegistryReflectionTest` XML 的 tests=1/5、failures=0、errors=0。 |
| N-script-4 | N | `scripts/verify.sh:116,126` | `.crate` 文件名版本号硬编码 `0.1.0`；workspace 版本升级后该存在性检查会误 FAIL（方向偏严）。 | `ls target/package/${c}-0.1.0.crate`。 | 版本号取 Cargo.toml 解析值，或放宽为 `*.crate` 存在性匹配。 |
| N-script-5 | N | `scripts/verify.sh:71-85` | gawk 解析在无任何 `test result:` 行时（如测试编译失败），`UNIT_PASSED/DOCTEST_PASSED/TEST_FAILED` 为空，`-eq` 比较抛 bash 整数表达式错误并落 `bad`；fail-closed，但错误信息不友好。 | 空值进入 L83-85 数值比较。 | 解析后对空值补 0 兜底，再做基线比较。 |

---

## 二、文档逐项核对表

| 文档 | 核对范围 | 结论 | 实测/证据 |
| --- | --- | --- | --- |
| `README.md` | 44 单测 + 3 doctest、6 JVM 用例、5/5 真机、产物哈希、接口面、限制清单 | ⚠️ 基本一致，2 处小偏差（S-D5、S-D6） | L220 计数 8+14+22=44、3 doctest 与复跑一致；L226 JVM 6（1+5）与 XML 一致；L229 旧包 `d9a7c5ee…` / 新包 `4ce827c9…` 限定明确；限制 1–19 与 SPEC/CORE-API 口径对齐。 |
| `docs/ACCEPTANCE.md` | 产物大小/哈希、测试计数、crate 文件数、证据分布、修复记录、限制清单 | ⚠️ 基本一致，2 处偏差（S-D1、S-D7） | L16 单测 8/14/22、doctest 3 与复跑一致；L19 叶子 `.crate` 11 files/20.6 KiB、10 files/15.0 KiB 与 `target/package/` 实测（21,125 B / 15,343 B）吻合；L43-45 哈希与磁盘一致；L49 旧包 22,655,977 B / `d9a7c5ee…` 与 run3 NOTE 一致；L83 m3 69、JVM 6 用例一致；L85 合计 588 一致。 |
| `docs/SPEC.md` | §0 状态矩阵、§7.1 字段、§10 预留键、§15 能力矩阵、§16 里程碑 | ⚠️ 2 处问题（M-D2、S-D3） | §0 22/14/6 计数一致；§7.1 TokenRecord 无 `lastIp` ✓；§10 六个 quota + `auth.storage`/`audit.level`/`idleTimeoutMs`/`shutdownTimeoutMs` 均标「预留未生效」✓；§15 订阅/更新通知/elicitation/roots/sampling ☐、logging ◐ 与 CORE-API §8 对齐；唯 `tools/list_changed` 行标 ✅ 推送与源码矛盾（M-D2）。 |
| `docs/M3-ANDROID.md` | 产物哈希、JNI 契约、Builder 属性、真机明细、run1/run2/run3 口径、限制清单 | ⚠️ 1 处口径冲突（M-D1），其余一致 | L196-198 哈希/大小与磁盘一致；L200 `.so` 9,033,616 B/6 符号 ✓；Builder 属性与 `EgmServer.kt:145-180` 字段逐一对应；L180/202 旧包标注明确；L190 run2 描述与 NOTE 冲突（M-D1）。 |
| `docs/REVIEW.md` | B/M/S 状态是否与源码/文档相符、基线数字、环境版本 | ✅ 抽查一致，1 处占位待回填（N-D1） | B-01 句柄表 `Mutex<HashMap<jlong, Arc<Instance>>>`（`egm-jni/src/lib.rs:26`）✓；B-02 consumer 规则含 `EgmToolCallback/RegistryCallback/ToolRegistry` ✓；M-01 `with_local_frame(8,…)`（`:128`）✓；M-03 `AuditLog::with_enabled` + `disabled_audit_drops_records` 测试 ✓；M-06 core 已删 base64/sha2/subtle/uuid、jni 已删 anyhow ✓；S-01 三个非 JNI crate `#![forbid(unsafe_code)]` ✓；S-08 四属性 `@Volatile` ✓；M-13 `abiFilters arm64-v8a` ✓；M-14 POM stdlib+reflect ✓；§6 clippy 32 warning/0 error、无 `missing_safety_doc`（本轮复跑一致）；§7 环境版本与 gradle/NDK 实测一致。 |
| `docs/CORE-API.md` | §8 能力矩阵、§10 预留/缺口、公共 API | ✅ 一致 | §8 订阅/更新通知/message/elicitation/roots/sampling 均「未实现」；§10.1-10.6 限制与 README/HOST 文档对齐；未发现漂移签名或过期计数。 |
| `docs/MIDDLEWARE-HOST.md` | 单测计数、API 摘要、测试结果段 | ✅ 一致 | L451 middleware 22、L453 host 14 与源码 `#[test]`/`#[tokio::test]` 计数一致；L455 doctest 2（仅 middleware+host 两 crate 口径）与 `m2-libs/test-output.txt`（host 1 + middleware 1）一致，非过期数字。 |
| `docs/INTERFACES.md` | 跨 crate/JNI 签名契约 | ⚠️ 1 处断链 + 1 处属性/方法措辞（S-D4） | `ErrorObject::new/with_issues`、`version_mismatch_envelope(current, Option<&str>, tool)` 三参、`AuditStore::tail/len/capacity/flush/redact_json`、`TokenVault` 全方法、`RunningServer::{addr,port,status_json,shutdown,wait}` 均与源码逐一吻合；Issue 确无 `new` 构造器 ✓。 |
| `docs/ENV-REPORT.md` | 环境事实 vs 早期快照旧结论 | ⚠️ 正文留旧数字，头部免责声明兜底（S-D2） | L14-15 cargo/rustc 1.100.1 与实测一致；L23 NDK r27c 路径一致；L8 已加「早期快照、结论以 ACCEPTANCE/SPEC §0 为准」免责；L54「2 passed」与 §6 三条旧结论未在正文刷新。 |
| `docs/INTEROP.md` | 19 场景、89 MT 工具、6 EGM 工具、双前端差异 | ✅ 一致 | `comparison.json` rows=19 ✓；mt-live 110 文件、egm-client 81 文件 + comparison.json = 192 ✓；L15 双前端工具集差异注记在位；§6 未测项（大清单、MRTR 回填、2026-07-28 discover）如实标注。 |
| `examples/README.md` | 用例索引、双前端说明、验收命令 | ⚠️ 1 处限定缺失（S-D6） | L5 双前端 4+2 / 3+2 工具集说明在位；L51-53 证据索引与 m2-core/egm-proto/m2-libs 对应；L59 真机 5/5 未随附旧构建限定。 |
| `android/egm/README.md` | 引用方式、类型推导、线程约定、限制 | ✅ 一致 | 基线 minSdk 24/compileSdk 35/JVM 17/arm64；阻塞调用禁主线程、suspend/vararg 扫描期报错、仅 arm64 等限制与源码、M3-ANDROID 对齐。 |
| `egm-core/README.md` / `egm-middleware/README.md` / `egm-host/README.md` / `egm-jni/README.md` / `interop/egm-client/README.md` | API 摘要、配置键、限制、工具数 | ✅ 一致 | 配置键表与 SPEC §10 对齐；core 限制段（setLevel、tasks/list、预留键、审计缺口、竞态、乱序）与 CORE-API §10 一致；egm-client README 6 工具 / 89 工具 / `toolCount=6` 与 INTEROP 一致。 |

### 旧哈希 / 过期表述全仓排查

- `2f813a40…d0cdb`（旧 AAR 2,659,449 B）、`d9a7c5ee…bf7528`（旧 APK 22,655,977 B）：仅出现在 REVIEW 基线/新旧对照、M3-ANDROID/ACCEPTANCE/README 的旧包说明、run3 NOTE、第一轮四份分报告语境中，**未被当作当前产物哈希**；当前产物快照表均为 `d4d0d71f…` / `4ce827c9…`。✅ 区分正确。
- 过期表述：`43 单测` / `core 7` / `2 tests` / `21 项` 仅存在于 REVIEW §0/§6 修复前基线与第一轮分报告（历史对照，允许）；当前口径文档中未发现残留「待重建 / TBD / 43 单测 / 2 tests」作为现状结论。ENV-REPORT 正文「2 passed」见 S-D2。

---

## 三、证据抽查结论（任务 C）

| 抽查项 | 结论 | 证据 / 实测 |
| --- | --- | --- |
| 证据总数与分布 | ✅ 一致 | 磁盘实测 egm-proto 31 / m2-core 110 / m2-libs 7 / interop 192 / m3 69 / mt-mcp 179，合计 **588**，与脚本基线、ACCEPTANCE §4 一致。 |
| run3 旧构建指向 | ✅ 一致 | `device-smoke-run3/NOTE.md` 明确被测包为 21:34 旧构建 22,655,977 B、sha `d9a7c5eea89474f9f2e770526cb825edd762bbef83bbb20f7e32384bf7528`；03 echo=`hello-device`、04 add=3、05 failing=`INTERNAL` 未断连，与 NOTE 断言一致。 |
| run2 NOTE 修订口径 | ✅ 与 NOTE 一致（文档侧见 M-D1） | run2 五个 `.body` 均 0 字节，响应头均 `HTTP/1.1 -1` / `RemoteDisconnected`；NOTE 写明「参数名本轮不可验证，不构成 02–04 通过结论」。 |
| run1 缺陷证据 | ✅ 完好 | run1 NOTE 记录 arg0/arg1 退化与 CheckJNI abort（IncompleteRead），body/headers 未被改写。 |
| JVM 冒烟用例数 | ✅ 一致 | `JvmSmokeTest.xml` tests=1、`RegistryReflectionTest.xml` tests=5，failures=0 / errors=0，合计 6；5 个反射用例名与 M3-ANDROID §6.3、SMOKE-RESULT.md 一致。 |
| m2-core 既有证据未被本轮改写 | ✅ 未改写 | 110 文件 mtime 集中在 20:43–20:53（晚轮重建 22:30 之前）；`audit.jsonl` 14 行；`30-audit-persist.response.json` entries=14、token_redacted=true；场景 01–34 编号齐全，含 `probe.py` / `evidence-config.json`。 |
| 其他证据目录未被污染 | ✅ 正常 | egm-proto 18:40–18:53、m2-libs 19:53–19:54、interop 20:04–20:15、mt-mcp 18:30–18:34 均为旧轮 mtime；m3 内 jvm-smoke 18 文件 22:28 晚轮刷新（与 ACCEPTANCE「随晚轮重建刷新」一致），真机 run1/run2/run3 与 device-smoke 旧证据未动。 |

---

## 四、第一轮分报告完整性（任务 D）

| 分报告 | 行数 | mtime | 完整性 |
| --- | --- | --- | --- |
| `docs/review/part-android.md` | 144 | 2026-12-20 22:01 | ✅ 头部/尾部齐全，未被截断或改写 |
| `docs/review/part-docs.md` | 60 | 2026-12-20 22:00 | ✅ 齐全 |
| `docs/review/part-evidence.md` | 239 | 2026-12-20 22:00 | ✅ 齐全 |
| `docs/review/part-rust.md` | 217 | 2026-12-20 22:05 | ✅ 齐全 |

四份报告内容保留修复前基线（2f813a40 / d9a7c5ee / 43 单测 / 2 tests）属历史记录，与 REVIEW §0/§6 对照口径一致，不视为过期残留。

---

## 五、问题清单

| ID | 级别 | 位置 | 问题 | 证据 | 建议修法 |
| --- | --- | --- | --- | --- | --- |
| M-D1 | M | `docs/M3-ANDROID.md:190` | run2 口径与证据 NOTE 冲突：文档写「参数名已修，05 仍 RemoteDisconnected」，但 `device-smoke-run2/NOTE.md` 与 ACCEPTANCE.md:66 均为「5 条全部早期中断、0 字节、参数名本轮不可验证，不构成 02–04 通过」。属把不可验证项写成已修。 | run2 五个 body 0 字节、headers `HTTP/1.1 -1` RemoteDisconnected；NOTE 原文「参数名缺陷在本轮是否已修复，本轮不可验证」。 | 改为：「中间调试轮次：5 条全部 RemoteDisconnected / 0 字节；参数名是否已修本轮不可验证，结论以 run3 为准」。 |
| M-D2 | M | `docs/SPEC.md:979` | 能力矩阵把 `notifications/tools/list_changed` 标为「✅ 推送」，但源码无任何 list_changed 推送实现；README 限制 10、`M3-ANDROID.md:237` 均写明「无 tools/list_changed 推送」，CORE-API §8 亦无该行。矩阵与源码/他文档矛盾。 | `grep -rn 'list_changed\|listChanged' egm-*/src` 无命中；README.md:242「工具描述变更需重启服务生效（无 tools/list_changed 推送）」。 | 该行 EGM Server 列降为 ☐ 未实现（或 ◐ 能力位声明、推送未接线），与 CORE-API §8 对齐。 |
| S-D1 | S | `docs/ACCEPTANCE.md:39` | 快照标题「21:34 构建」与表内 22:30 重建产物（`d4d0d71f…` / `4ce827c9…`）轮次不符；21:34 是旧包 `d9a7c5ee…` 的构建时点。 | 表内 AAR/APK mtime 2026-12-20 22:30:05 / 22:30:22；旧包说明在 §3 L49。Android 复审 N-3 已记同一问题。 | 标题改为「晚轮重建（22:30）」，或注明「表内为晚轮重建，21:34 旧包见 §3」。 |
| S-D2 | S | `docs/ENV-REPORT.md:54,95-98` | 正文表格仍留「2 passed / 0 failed」，§6 三条旧结论（未做 Android 交叉编译、resources/prompts/… 链路未验证、审计未持久化）未刷新；仅靠 L8 头部免责声明兜底，单看正文易误读为当前状态。 | L54「通过（2 passed / 0 failed）」；L8 免责声明已列上述旧结论被取代。 | 正文旧数字/结论旁补「（历史快照，已被取代）」标注，或刷新为当前 44 单测 / 3 doctest 口径；工具链版本事实保留。 |
| S-D3 | S | `docs/SPEC.md:46,47,1027` | 真机两行与 M3 里程碑未标注「5/5 证据对应旧构建 `d9a7c5ee…`，晚轮新包 `4ce827c9…` 尚未真机复测」；README/ACCEPTANCE/M3-ANDROID 已有同一限定，SPEC 缺。 | §0 L46-47、§16.2 L1027 真机 ✅ 行仅链 `device-smoke-run3/`；REVIEW L-17 已记新构建未复测。 | 在 SPEC 真机行补「旧构建证据；新构建待真机复测」限定语。 |
| S-D4 | S | `docs/INTERFACES.md:362` | 引用断链：指向 `android/README.md`（不存在），实际接入方文档为 `android/egm/README.md`；同句把 `port` 列为 `EgmServer` 方法，实为只读属性。 | `ls android/*.md` 为空；`EgmServer.kt` 中 `port` 为 `@Volatile var port: Int?` 属性。 | 链接改为 `android/egm/README.md`；`port` 改为属性表述。 |
| S-D5 | S | `README.md:114` | 运行时依赖只写 `kotlin-reflect:2.4.20`，POM 另显式声明 `kotlin-stdlib:2.4.20`（api）；依赖清单不完整。 | POM `kotlin-stdlib` + `kotlin-reflect` 两项 api；`build.gradle.kts:43-44` 两项 api。 | 补全为 `kotlin-stdlib` + `kotlin-reflect` 2.4.20（均 api）。 |
| S-D6 | S | `examples/README.md:59` | 「真机复测 5/5 通过」未随附旧构建/新构建未复测限定；索引页读者看不到 run3 NOTE 内的旧包说明。 | 该行证据链 `device-smoke-run3/`；NOTE 已标旧包 `d9a7c5ee…`。 | 补「证据对应旧构建，新包未真机复测」限定，或链 README 对应说明。 |
| S-D7 | S | `docs/ACCEPTANCE.md:9` | 记「全量复跑耗时约 29s」，本轮实测全量 40.3s；耗时受缓存/机器抖动影响，固定约数易漂移。 | 本轮 `time bash scripts/verify.sh` = 0m40.347s。 | 改为区间/约数（如「数十秒」），或删除固定耗时值。 |
| S-script-1 | S | `scripts/verify.sh:67-68` | 详见 §1.4：`cargo test` 前未重置 `RC`，build 失败残留 RC=1 时测试成功会误报 FAIL。 | 见 §1.4 S-script-1。 | L67 前补 `RC=0`。 |
| S-script-2 | S | `scripts/verify.sh:229-236` | POM scope 断言未按依赖逐项绑定，存在理论上的宽放通过。 | 见 §1.4 S-script-2。 | 按 `<dependency>` 块分别断言 stdlib/reflect 的 version 与 scope。 |
| N-script-1 | N | `scripts/verify.sh:253-263` | `maven-metadata.xml` 及 4 个 sidecar 未纳入脚本核对（手动复算 4/4 OK）。 | 见 §1.4 N-script-1。 | 可选纳入。 |
| N-script-2 | N | `scripts/verify.sh` | 三份内嵌 `.so` 未做跨产物 digest 两两比对。 | 见 §1.4 N-script-2。 | 可选补 sha256 相等断言。 |
| N-script-3 | N | `scripts/verify.sh` 证据段 | 未解析 JVM `TEST-*.xml` 计数/失败属性。 | 见 §1.4 N-script-3。 | 可选补 XML 断言。 |
| N-script-4 | N | `scripts/verify.sh:116,126` | `.crate` 版本号硬编码 0.1.0，升级后误 FAIL（方向偏严）。 | 见 §1.4 N-script-4。 | 版本号动态解析。 |
| N-script-5 | N | `scripts/verify.sh:71-85` | 解析空值未兜底 0，极端情况 bash 整数比较报错（fail-closed）。 | 见 §1.4 N-script-5。 | 空值补 0 后再比较。 |
| N-D1 | N | `docs/REVIEW.md:174` | §8 仍为占位「三份复审报告落盘后回填」；rust/android 复审报告已在 `docs/review/`，docs 份即本报告，待齐套后回填链接。 | 目录现有 `part-rereview-rust.md` / `part-rereview-android.md` / 本文件。 | 三份齐套后把 §8 占位替换为三份报告链接。 |
| N-D2 | N | 全仓旧哈希 | `2f813a40` / `d9a7c5ee` 全部处于历史基线/旧包说明语境，未被当作当前产物，区分正确。 | 见 §二「旧哈希排查」。 | 无需修改。 |
| N-D3 | N | 证据分布 | 31/110/7/192/69/179=588 与磁盘一致；m2-core 未被改写，jvm-smoke 晚轮刷新符合记录。 | 见 §三。 | 无需修改。 |
| N-D4 | N | 第一轮分报告 | 四份 part-*.md 完好未破坏，历史基线数字属对照记录。 | 见 §四。 | 无需修改。 |
| N-D5 | N | 环境与计数复算 | rustc/cargo 1.100.1、Kotlin 2.4.20、AGP 8.13.1、compileSdk 35/minSdk 24、JVM 17、NDK r27c；单测 8/14/22=44、doctest 3、JVM 6（1+5）。clippy：28 条 lint（collapsible_if 21、let-else→? 2、result_unit_err/len_without_is_empty/unused_enumerate_index/match_like_matches_macro/clone_on_copy 各 1）+ 4 条 crate 汇总行 = 32 条 `warning:` 行；0 error、无 `missing_safety_doc`，与 REVIEW §6 口径一致。 | 本轮独立复跑/复算。 | 无需修改。 |

---

## 六、总结论

- **阻塞级（B）问题：0。** 未发现验收脚本「检查写错导致永远 PASS」类缺陷；基线比对、测试计数、校验和复算、证据计数均为 fail-closed；当前产物大小/哈希/`.so` 元信息与文档快照逐项吻合；证据未被篡改或意外改写；第一轮四份分报告完好。
- **应修级（M）：2**，均为文档口径问题：M-D1（M3-ANDROID run2 参数名「已修」与 NOTE 冲突）、M-D2（SPEC 矩阵 `tools/list_changed` ✅ 推送与源码矛盾）。不影响当前产物正确性，但属对外宣称一致性，本轮应修。
- **建议级（S）：9**（S-D1～D7 文档 7 项 + S-script-1/2 脚本 2 项）。
- **备注（N）：10**（脚本观察 5 项 + 文档/证据核对 5 项）。
- **复跑数字**：全量 `verify.sh` → exit 0，**PASS=47 / FAIL=0 / WARN=3**，40.3s；`--skip-android` → exit 0，**PASS=17 / FAIL=0 / WARN=3**，4m44.4s；单测 **44**（core 8 / host 14 / middleware 22）、doctest **3**、failed 0；JVM 冒烟 **6**（1+5）failures=0/errors=0；证据 **588**（31/110/7/192/69/179）；clippy **28 lint / 32 warning 行 / 0 error**（collapsible_if 21，无 `missing_safety_doc`）。
- **遗留风险（沿用既有标注，非本轮新增）**：晚轮新构建 APK（`4ce827c9…`）未经真机复测；宿主 release R8 混淆端到端效果未实测；内部依赖 crate 离线 `.crate` 打包受 sibling 注册索引约束。

---

## 复签（第三轮）

> 复签时间：2026-12-20（UTC+8）；只读复签，未改项目文件（除本报告追加章节），未跑 adb、未碰手机、未重建产物。复跑 `verify.sh` 仅写 `target/`。
> 复签对象：第二轮 M-D1/M-D2、S-D1～S-D7、S-script-1/2 修复闭环；新最终数字（单测 48 / JVM 12 / 新 AAR·APK·`.so` 哈希 / 证据 588）全仓一致性；`docs/REVIEW.md` 当前版本错漏。

### 1. 第二轮问题闭环核验

| R2 编号 | 级别 | 修复落点 | 复签结论 | 证据 / 实测 |
| --- | --- | --- | --- | --- |
| M-D1（RR-1） | M | `docs/M3-ANDROID.md:190` run2 口径 | ✅ **闭环** | 现文「5 条全部 `RemoteDisconnected` / 0 字节，参数名是否已修本轮不可验证，结论以 run3 为准」，与 `device-smoke-run2/NOTE.md`、ACCEPTANCE §3 一致；run2 五个 body 实测均 0 字节、headers `HTTP/1.1 -1`。 |
| M-D2（RR-2） | M | `docs/SPEC.md:979` 能力矩阵 | ✅ **闭环** | `tools/list_changed` 已降「☐ 未实现」；源码 `grep list_changed/listChanged` 无命中；CORE-API §8 无该行；README 限制 10、M3-ANDROID:237 均写「无推送」。 |
| S-D1 | S | `docs/ACCEPTANCE.md:5` 快照标题 | ✅ **闭环** | 标题改为「2026-12-20 23:07 第二轮重建」，旧包 `d9a7c5ee…` 在 §3 单独说明。 |
| S-D2 | S | `docs/ENV-REPORT.md:54` 旧「2 passed」 | ✅ **闭环** | 正文已标「历史快照：2 passed / 0 failed；当前口径见 ACCEPTANCE」；头部免责声明保留。 |
| S-D3 | S | `docs/SPEC.md:46,47` 真机行限定 | ✅ **闭环** | 安装/启动行标「旧构建取证；晚轮新包未重复装机」；HTTP 行补「5/5 对应 21:34 旧构建 `d9a7c5ee…`；第二轮重建 `25ec9685…` 尚未真机复测」。 |
| S-D4 | S | `docs/INTERFACES.md:362` 断链 / `port` 措辞 | ✅ **闭环** | 链接改 `android/egm/README.md`（相对路径 `../android/egm/README.md`）；`port`/`addr`/`bearerToken` 标为只读属性。 |
| S-D5 | S | `README.md:114` 依赖清单 | ✅ **闭环** | 已补 `kotlin-stdlib:2.4.20` 与 `kotlin-reflect:2.4.20`，均 api scope；与 POM 一致。 |
| S-D6 | S | `examples/README.md:59` 真机限定 | ✅ **闭环** | 已注「证据对应 21:34 旧构建 APK；第二轮重建新包 `25ec9685…` 尚未真机复测」。 |
| S-D7 | S | `docs/ACCEPTANCE.md:9` 固定耗时 | ✅ **闭环** | 「约 29s」已删，改「数十秒（视缓存 / 机器）」。 |
| S-script-1 | S | `scripts/verify.sh:78` RC 重置 | ✅ **闭环** | `cargo test` 前显式 `RC=0`，级联残留误 FAIL 路径消除。 |
| S-script-2 | S | `scripts/verify.sh:49-58,240-255` POM 依赖断言 | ✅ **闭环** | 新增 `dep_block()` 按 `<dependency>` 块提取文本，stdlib/reflect 分别断言 `2.4.20` + `<scope>api</scope>`；复跑 POM 依赖项 PASS。 |

### 2. 第三轮复跑实测

| 命令 | 退出码 | PASS | FAIL | WARN | 实测耗时 | 解析计数 |
| --- | --- | --- | --- | --- | --- | --- |
| `bash scripts/verify.sh`（全量） | **0** | **47** | **0** | **3** | 58.0s | 单测 **48**、doctest **3**、failed **0** |
| `bash scripts/verify.sh --skip-android` | **0** | **17** | **0** | **3** | 27.0s | 单测 **48**、doctest **3**、failed **0** |

- 3 条 WARN 仍为 `egm-core` / `egm-jni` / `egm-demo-server` 离线 sibling 未入注册索引（发布期约束，非代码缺陷），不计失败。
- 全量日志 47 项 PASS 逐项核对：AAR/maven AAR/APK 基线大小+sha256、`.so` 元信息（ELF64/AArch64/DYN/6 符号）、POM 坐标+双依赖+license、8 个 maven 校验和、APK INTERNET（aapt2）、仅 arm64、证据 6 目录 + 总数 588，全部通过；无 ❌ FAIL 行。

### 3. 新最终数字全仓一致性复核（独立复算，非引用脚本）

| 项 | 文档/基线值 | 磁盘实测 | 结论 |
| --- | --- | --- | --- |
| 单测 | core 12 + host 14 + middleware 22 = **48**，failed 0 | 源码 `#[test]`/`#[tokio::test]`：core 12（audit 5/config 1/registry 3/server 3）、host 14、middleware 22；复跑解析 48 | ✅ 一致 |
| doctest | 3（core/host/middleware 各 1） | 复跑解析 3 | ✅ 一致 |
| JVM 冒烟 | **12**（JvmSmokeTest 1 + RegistryReflectionTest 11），failures=0/errors=0 | XML：`JvmSmokeTest tests=1`、`RegistryReflectionTest tests=11`；Kotlin 源 `@Test` 1/11；11 用例名（`scanAndInvoke`/`rejectSuspendFunction`/`rejectVarargParameter`/`typeMismatchIsWrappedAsEgmException`/`builderValidationRejectsInvalidConfig`/`duplicateToolNameRejected`/`nullableAndOptionalParamsNotRequired`/`unknownToolThrowsEgmException`/`booleanMismatchIsWrapped`/`listMismatchIsWrapped`/`mapMismatchIsWrapped`）与 RR-11 记录一致 | ✅ 一致 |
| Release/maven AAR | 2,662,674 B / `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369` | 两份 AAR 同大小同摘要（复算一致） | ✅ 一致 |
| Demo APK | 22,660,209 B / `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd` | 复算一致；aapt2 `uses-permission INTERNET`；`lib/` 仅 arm64-v8a | ✅ 一致 |
| 内嵌 `.so` | 9,032,464 B / `9766ec0643ddb757b38ee10d6dce4b85e5a1222bb461e761499eb36d7c4b4f9a`，ELF64/AArch64/DYN/6 符号 | 复算大小一致；`readelf` Class ELF64 / Machine AArch64 / Type DYN；`nm -D` 6 个 `Java_com_elegantgeek_egm_EgmNative_*` | ✅ 一致 |
| maven 校验和 | AAR/POM × md5/sha1/sha256/sha512 共 8 个 | 8/8 复算 OK；`maven-metadata.xml` 4 个 sidecar 亦 4/4 OK（脚本未纳入，见 N-script-1） | ✅ 一致 |
| 证据 | 31/110/7/192/69/179 = **588** | 磁盘实测同分布；m2-core 110 文件 mtime 20:43–20:53 未被本轮改写；m3 内 jvm-smoke 18 文件 23:04–23:05 刷新，真机 run1/run2/run3 旧证据未动 | ✅ 一致 |
| 旧哈希语境 | `2f813a40`/`d9a7c5ee`/`d4d0d71f`/`4ce827c9` 仅见于历史基线/三轮构建关系/对照表 | 未被当作当前产物哈希 | ✅ 区分正确 |

### 4. 第三轮新发现 / 残留问题

| ID | 级别 | 位置 | 问题 | 证据 | 建议修法 |
| --- | --- | --- | --- | --- | --- |
| S-D8 | S | `README.md:242`（限制 10）、`README.md:247`（限制 17） | RR-11 方案点名在 README 补「仅 `List<*>`/`Map<*,*>` 推导 schema，`ArrayList`/`LinkedList`/`Array` 等其他集合实现类按透传处理」边界；`android/egm/README.md:78` 与 `M3-ANDROID.md:251` 已写，根 README 两处限制仍缺该集合实现类口径，三处文档略不齐。 | 根 README 限制 10/17 无 `ArrayList/LinkedList/Array` 字样；android 侧两份文档已有同句。 | 在根 README 限制 10（或 17）补一句其他集合实现类透传边界，与 android 侧对齐。 |
| N-D6 | N | `docs/REVIEW.md:212` | 「`verify.sh` 见 §9 最终复跑」交叉指向 §9（未做 / 待用户配合），复跑结果实际在 §6 与本复签章节；指引错位。 | §9 标题「未做 / 待用户配合」；§6 标题「修复后验收复跑」。 | 引用改为 §6（或第三轮复签节）。 |
| N-D7 | N | `docs/REVIEW.md:216` | 「第三轮确认结果见 §8.1」为占位，§8.1 小节尚未建立；待三位复审者复签齐套后回填链接与结论。 | 本节（docs 份）即第三轮复签之一；rust/android 份见 `part-rereview-rust.md` / `part-rereview-android.md`。 | 齐套后回填 §8.1 与三份报告链接。 |
| N-script-1 | N | `scripts/verify.sh` | 沿用 R2：`maven-metadata.xml` 及 4 个 sidecar 未入脚本核对（本轮手动复算 4/4 OK）。 | 同 R2 N-script-1。 | 可选纳入。 |
| N-script-2 | N | `scripts/verify.sh` | 沿用 R2：三处内嵌 `.so` 未做跨产物 digest 两两比对（仅大小+ELF+符号）。 | 同 R2 N-script-2。 | 可选补 sha256 相等断言。 |
| N-script-3 | N | `scripts/verify.sh` | 沿用 R2：未解析 JVM `TEST-*.xml` 的 tests/failures/errors 属性。 | 本轮 XML 1+11 经人工核对。 | 可选补 XML 断言。 |
| N-script-4 | N | `scripts/verify.sh:127,137` | 沿用 R2：`.crate` 版本号硬编码 `0.1.0`，版本升级后误 FAIL（方向偏严）。 | 同 R2 N-script-4。 | 版本号动态解析。 |
| N-script-5 | N | `scripts/verify.sh:82-96` | 沿用 R2：解析空值未兜底 0，极端情况整数比较报错（fail-closed，报错不友好）。 | 同 R2 N-script-5。 | 空值补 0 后再比较。 |

### 5. 第三轮判定

- **阻塞级（B）：0。** 第二轮两个 B（JNI 句柄表 UAF、回调保留规则缺失）闭环状态在 R2 已确认，本轮未发现回退；无新 UAF/泄漏/越权/校验恒真 PASS。
- **应修级（M）：0。** 第二轮 2 条 M（M-D1 run2 口径、M-D2 `list_changed` 矩阵）均已闭环，源码与文档口径一致；本轮未发现新的应修级问题。
- **建议级（S）：1**（S-D8 根 README 集合实现类透传边界未补齐；其余 R2 S 项已闭环）。
- **备注（N）：8**（N-D6 交叉引用错位、N-D7 §8.1 占位待回填；N-script-1～5 脚本观察项沿用 R2，未变）。
- **复签复跑**：全量 **47/0/3**（exit 0，58.0s）；`--skip-android` **17/0/3**（exit 0，27.0s）；单测 **48**、doctest **3**、JVM **12**、证据 **588**，新 AAR/APK/`.so` 大小与 sha256 全部与磁盘实测吻合。
- **沿用遗留风险（非本轮新增）**：第二轮重建 APK（`25ec9685…`）尚未真机复测；宿主 release R8 混淆端到端效果未实测；内部依赖 crate 离线 `.crate` 受 sibling 注册索引约束。

**最终判定：B=0 / M=0，可进入发布评审；仅余 1 条 S 级文档补齐与若干 N 级观察项。**
