# EGM M4 独立验收报告

> 当前口径：**EGM 0.3.0**（2026-12-25，Asia/Shanghai, UTC+8），见下文「v0.3.0 验收快照」章节。其后的「v0.2.0 验收快照」「v0.1.0 验收报告」均为历史保留章节，数字、产物哈希与 IPv6 双栈描述均对应历史构建，不作为 0.3.0 结论。

---

## v0.3.0 验收快照（2026-12-25，Asia/Shanghai, UTC+8）

> 本章节为当前版本口径；0.3.0 彻底砍掉 IPv6、仅保留 IPv4（破坏性变更）。历史章节见下文 v0.2.0 / v0.1.0 快照。

| 项 | 值 |
| --- | --- |
| 版本 | Rust workspace / 全部 crate **0.3.0**；Android AAR `com.elegantgeek.egm:egm:0.3.0`；demo versionName `0.3.0` / versionCode `3`；egm skill **V1.3.0** |
| 验收方式 | `scripts/verify.sh`（全量）+ 人工核对产物 / 证据；0.3.0 本轮**未使用 adb、未做真机复测** |
| 环境 | 云端 Linux x86_64；cargo / rustc 1.100.1；离线（`--offline`） |
| 复跑命令 | `bash scripts/verify.sh`（全量，含 Android 产物核对）；`bash scripts/verify.sh --skip-android`（仅 Rust 侧） |
| 汇总 | **PASS=47，FAIL=0，WARN=3**（WARN 为已知发布约束，不计入失败）；`--skip-android`：**PASS=17，FAIL=0，WARN=3** |

### A. Rust 侧结果

| # | 检查项 | 结果 | 数字 / 说明 |
| --- | --- | --- | --- |
| 1 | `cargo build --workspace --offline` | ✅ PASS | 全工作区编译成功，无错误。 |
| 2 | `cargo test --workspace --offline` | ✅ PASS | 单测 **65**：`egm-core` 21 + `egm-host` 22 + `egm-middleware` 22；doctest 3；**0 failed**。 |
| 3 | `cargo doc --workspace --no-deps --offline` | ✅ PASS | 文档生成通过。 |
| 4 | `cargo clippy --workspace --offline` | ✅ PASS | 0 error（warning 与 0.2.0 基线同类，无新增类别）。 |

### B. JVM 单测结果

- **31 例全绿，0 failures / 0 errors**：`JvmSmokeTest` 1、`RegistryReflectionTest` 13、`EgmNetworksTest` 6、`EgmClientPromptTest` 5、`EgmTargetProcessTest` 3、`EgmTokenTest` 3。
- `JvmSmokeTest` 0.3.0 实测：loopback 启动后 `status.mode=="loopback"`、`addrs == ["127.0.0.1:<port>"]` 且 `size==1`（绝无 IPv6 / 方括号）；`EgmClientPrompt.build(server)` 含固定头 `请帮我配置这个 MCP 服务（Streamable HTTP）：`、回环端点 `http://127.0.0.1:<port>/mcp`、Bearer token，且不含 `[::` / `::1`；5 场景 HTTP 200；stop 后端口释放；stdout 不打印 token。
- 证据：`docs/evidence/m3/jvm-smoke/`（`TEST-com.elegantgeek.egm.JvmSmokeTest.xml`、`TEST-com.elegantgeek.egm.RegistryReflectionTest.xml` 已刷新为 0.3.0 新输出，无 token / IPv6 旧输出；15 个请求/响应文件被 0.3.0 覆盖重写，目录 18 文件不变）；无 token 落盘。

### C. 0.3.0 产物（2026-12-25 构建）

| 产物 | 路径 | 大小（B） | sha256 |
| --- | --- | --- | --- |
| Release AAR | `android/egm/build/outputs/aar/egm-release.aar` | 2,702,039 | `c86161d932f0f9b26b3c13aef4e3655998598ecba28d6b0fd688a7bb9cd8ac7f` |
| 本地 maven AAR | `android/maven/com/elegantgeek/egm/egm/0.3.0/egm-0.3.0.aar` | 2,702,039 | 与 release AAR 同摘要（`c86161d9…c7f`） |
| maven POM | `android/maven/.../egm-0.3.0.pom` | 1,087 | `ad805d2ea79f391cdd251f03c5e41d865e8707bf2f3d49f1649ea89baaf2a028` |
| Demo debug APK | `android/demo/build/outputs/apk/debug/demo-debug.apk` | 13,684,918 | `5e08f7f8fed186e3a41b0fbe5a89b4719e63671058042dcf6502a4b7f2492a11` |
| 原生库（AAR `jni/arm64-v8a/` 与 APK `lib/arm64-v8a/`） | `libegm_jni.so` | 9,070,016 | `59c785fddf94aa0cc2da7720dafc6376d0542e2194a33b8e1330e06c3e447271`；ELF64 / AArch64 / DYN，6 个 JNI 符号 |

- AAR 内：`classes.jar` 57,888 B；`proguard.txt` 2,232 B；`jni/arm64-v8a/libegm_jni.so` 9,070,016 B，共 **8 条目**。
- POM：坐标 `com.elegantgeek.egm:egm:0.3.0`，packaging `aar`，Apache-2.0；依赖 `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`（均 api scope）；AAR/POM 的 md5 / sha1 / sha256 / sha512 共 8 个校验和复算一致。
- `maven-metadata.xml`：latest / release = `0.3.0`，versions 含 `0.1.0` + `0.2.0` + `0.3.0`。
- APK：含 `uses-permission INTERNET`；`native-code: 'arm64-v8a'`（仅 arm64）。
- 原生库路径：`android/egm/src/main/jniLibs/arm64-v8a/libegm_jni.so`，9,070,016 B，sha256 `59c785fd…447271`（ELF64 / AArch64 / DYN，6 个 JNI 符号）。

### D. 证据计数（0.3.0 不变）

| 证据目录 | 文件数 | 覆盖范围 |
| --- | --- | --- |
| `docs/evidence/egm-proto/` | 31 | 早期握手 / discover / 鉴权 / stdio 快照（01–12）。 |
| `docs/evidence/m2-core/` | 110 | M2 内核 e2e 场景 01–34 + 审计 / 配置 / 探针脚本。 |
| `docs/evidence/m2-libs/` | 7 | 中间件 / 宿主层单测产物。 |
| `docs/evidence/interop/` | 192 | MT MCP vs EGM 19 场景对照。 |
| `docs/evidence/m3/` | 85 | JVM 冒烟 + 历史真机证据轮次（见历史口径）。 |
| `docs/evidence/mt-mcp/` | 179 | MT MCP 只读解剖与 live 探针快照（对照基线，非 EGM 产物）。 |
| **合计** | **604** | 与 v0.1.0 / v0.2.0 快照计数一致。 |

### E. 已实测项 / 未实测项

**已实测（本轮自动化核对覆盖）**：

- Rust 工作区编译 / 单测 / doctest / 文档 / clippy（0.3.0 纯 IPv4 三模式、强制 token、Host 防护、绑定回滚等改动经 Rust 单测覆盖）。
- JVM 31 例单测全绿；JVM 冒烟 5 场景 HTTP 200 + stop 端口释放 + mode/addrs/prompt 纯 IPv4 断言。
- AAR / APK / `.so` 打包、ELF / AArch64 / 6 JNI 符号、INTERNET 权限、ABI 收敛、POM 双依赖 + 坐标 + license、maven 8 校验和、metadata 版本。

**未实测（如实标注，不宣称通过）**：

- **0.3.0 未真机实测**（未用 adb）：IPv4-only loopback / selected / all 真机连通性、demo 新 UI（无地址族文案）、强制 token 真机行为、LSPosed 注入目标应用主进程，均待新 APK 装机后另行复测。

### F. 历史口径（v0.2.0 / v0.1.0 快照，保留未重生成）

- `docs/evidence/m2-core/22-no-token` / `23-bad-token` / `24-bad-origin` / `25-concurrency-0` 等旧鉴权 / Origin / 并发场景为 **v0.1.0 历史快照**，未随后续版本重生成；0.2.0 起即拒绝 `allowAnonymous` 配置（匿名启动直接报错）。
- `docs/evidence/m3/device-smoke-run4/` 5/5 HTTP 200 证据对应 **v0.1.0** 最终版 APK；更早轮次 `device-smoke-run/`、`device-smoke-run2/`、`device-smoke-run3/` 一并保留为历史对照。
- 历史产物：v0.2.0 AAR 2,710,430 B（sha256 `1d199762…`）、APK 13,708,246 B（`671c224e…`）、`.so` 9,076,960 B（`b32b7783…`）、JVM 30 例、Rust 65 单测；v0.1.0 AAR 2,662,674 B（`c6dc0ee2…`）、APK 22,660,209 B（`25ec9685…`）、`.so` 9,032,464 B（`9766ec06…`）、真机 run4 5/5。详见下文 v0.2.0 / v0.1.0 章节。

---

## v0.2.0 验收快照（历史保留，2026-12-22，Asia/Shanghai, UTC+8）

> **历史章节**：以下数字、产物哈希与 IPv6 双栈（`::1` / `[::]`）描述均对应 v0.2.0 构建，不作为 0.3.0 结论；0.3.0 口径见上文 v0.3.0 验收快照。

> 本章节对应 0.2.0 历史构建；其后的「v0.1.0 验收报告」章节同样为历史快照，数字与产物哈希均对应 v0.1.0，不作为当前 0.3.0 结论。

| 项 | 值 |
| --- | --- |
| 版本 | Rust workspace **0.2.0**；Android AAR `com.elegantgeek.egm:egm:0.2.0`；demo versionName `0.2.0` / versionCode `2`；egm skill **V1.1.0** |
| 验收方式 | `scripts/verify.sh`（全量）+ 人工核对产物 / 证据；0.2.0 本轮**未使用 adb、未做真机复测** |
| 环境 | 云端 Linux x86_64；cargo / rustc 1.100.1；离线（`--offline`） |
| 复跑命令 | `bash scripts/verify.sh`（全量，含 Android 产物核对）；`bash scripts/verify.sh --skip-android`（仅 Rust 侧） |
| 汇总 | **PASS=47，FAIL=0，WARN=3**（WARN 为已知发布约束，不计入失败）；`--skip-android`：**PASS=17，FAIL=0，WARN=3** |

### A. Rust 侧结果

| # | 检查项 | 结果 | 数字 / 说明 |
| --- | --- | --- | --- |
| 1 | `cargo build --workspace --offline` | ✅ PASS | 全工作区编译成功，无错误。 |
| 2 | `cargo test --workspace --offline` | ✅ PASS | 单测 **65**：`egm-core` 22 + `egm-host` 21 + `egm-middleware` 22；doctest 3；**0 failed**。 |
| 3 | `cargo doc --workspace --no-deps --offline` | ✅ PASS | 文档生成通过。 |
| 4 | `cargo clippy --workspace --offline` | ✅ PASS | 0 error（仅既有风格类 lint 警告，保留不 churn）。 |

### B. JVM 单测结果

- **30 例全绿，0 failures / 0 errors**：`JvmSmokeTest` 1、`RegistryReflectionTest` 13、`EgmNetworksTest` 5、`EgmClientPromptTest` 5、`EgmTargetProcessTest` 3、`EgmTokenTest` 3。
- `JvmSmokeTest` 实测：loopback 启动后 `status.mode=="loopback"`、`addrs` 含 `127.0.0.1:<port>`；`EgmClientPrompt.build(server)` 含固定头 `请帮我配置这个 MCP 服务（Streamable HTTP）：`、回环端点 `http://127.0.0.1:<port>/mcp`、Bearer token；5 场景 HTTP 200；stop 后端口释放。
- 证据：`docs/evidence/m3/jvm-smoke/`（`TEST-*.xml` + 15 个请求/响应文件被 0.2.0 覆盖重写，文件集合与计数不变）；无 token 落盘（STDOUT 不再打印 token，证据负载不含 token）。

### C. 0.2.0 产物（2026-12-22 构建）

| 产物 | 路径 | 大小（B） | sha256 |
| --- | --- | --- | --- |
| Release AAR | `android/egm/build/outputs/aar/egm-release.aar` | 2,710,430 | `1d199762588d5fe7db9c5f50da0ec6924e62b0dcb7131d07ecb07956443b59f5` |
| 本地 maven AAR | `android/maven/com/elegantgeek/egm/egm/0.2.0/egm-0.2.0.aar` | 2,710,430 | 与 release AAR 同摘要（`1d199762…`） |
| maven POM | `android/maven/.../egm-0.2.0.pom` | 1,087 | `2e3deeb6522799d22a0f2902097d94edee7a00769a30be69d620ed23bea14fda` |
| Demo debug APK | `android/demo/build/outputs/apk/debug/demo-debug.apk` | 13,708,246 | `671c224ed4f804454ebe3bec0040d11b0cc1d10b9ff057f495c25c838c42a9ac` |
| 原生库（AAR `jni/arm64-v8a/` 与 APK `lib/arm64-v8a/`） | `libegm_jni.so` | 9,076,960 | `b32b778397b09f5fa54ad12cbfbdf8716cf522c5f930c98eaa17d3a46a5cf406`；ELF64 / AArch64 / DYN，6 个 JNI 符号 |

- AAR 内：`classes.jar` 61,479 B；`proguard.txt` 2,283 B；`jni/arm64-v8a/libegm_jni.so` 9,076,960 B。
- POM：坐标 `com.elegantgeek.egm:egm:0.2.0`，packaging `aar`，Apache-2.0；依赖 `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`（均 api scope）；AAR/POM 的 md5 / sha1 / sha256 / sha512 共 8 个校验和复算一致。
- `maven-metadata.xml`：latest / release = `0.2.0`，versions 含 `0.1.0` + `0.2.0`。
- APK：含 `uses-permission INTERNET`；`native-code: 'arm64-v8a'`（仅 arm64）。

### D. 证据计数（0.2.0 不变）

| 证据目录 | 文件数 | 覆盖范围 |
| --- | --- | --- |
| `docs/evidence/egm-proto/` | 31 | 早期握手 / discover / 鉴权 / stdio 快照（01–12）。 |
| `docs/evidence/m2-core/` | 110 | M2 内核 e2e 场景 01–34 + 审计 / 配置 / 探针脚本。 |
| `docs/evidence/m2-libs/` | 7 | 中间件 / 宿主层单测产物。 |
| `docs/evidence/interop/` | 192 | MT MCP vs EGM 19 场景对照。 |
| `docs/evidence/m3/` | 85 | JVM 冒烟 + 历史真机证据轮次（见 §F 历史口径）。 |
| `docs/evidence/mt-mcp/` | 179 | MT MCP 只读解剖与 live 探针快照（对照基线，非 EGM 产物）。 |
| **合计** | **604** | 与 v0.1.0 快照计数一致。 |

### E. 已实测项 / 未实测项

**已实测（本轮自动化核对覆盖）**：

- Rust 工作区编译 / 单测 / doctest / 文档 / clippy（0.2.0 网络模式、强制 token、Host 防护、绑定回滚等改动经 Rust 单测覆盖）。
- JVM 30 例单测全绿；JVM 冒烟 5 场景 HTTP 200 + stop 端口释放 + mode/addrs/prompt 断言。
- AAR / APK / `.so` 打包、ELF / AArch64 / 6 JNI 符号、INTERNET 权限、ABI 收敛、POM 双依赖 + 坐标 + license、maven 8 校验和、metadata 版本。

**未实测（如实标注，不宣称通过）**：

- 0.2.0 真机安装 / UI / HTTP 探测：本轮未用 adb；selected / all 模式真机网络可达性、demo 新 UI 装机表现、LSPosed 注入目标应用主进程、强制 token 真机行为均待新 APK 装机后另行复测。

### F. 历史口径（v0.1.0 快照，保留未重生成）

- `docs/evidence/m2-core/22-no-token` / `23-bad-token` / `24-bad-origin` / `25-concurrency-0` 等旧鉴权 / Origin / 并发场景为 **v0.1.0 历史快照**，未随 0.2.0 重生成；0.2.0 会拒绝 `allowAnonymous` 配置（匿名启动直接报错）。
- `docs/evidence/m3/device-smoke-run4/` 5/5 HTTP 200 证据对应 **v0.1.0** 最终版 APK `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd`（22,660,209 B）；更早轮次 `device-smoke-run/`、`device-smoke-run2/`、`device-smoke-run3/` 一并保留为历史对照。
- 历史 v0.1.0 产物：AAR 2,662,674 B（sha256 `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369`）；内嵌 `.so` 9,032,464 B（sha256 `9766ec0643ddb757b38ee10d6dce4b85e5a1222bb461e761499eb36d7c4b4f9a`）。

---

## v0.1.0 验收报告（历史保留，2026-12-20）

> **历史章节**：以下 §1–§7 为 v0.1.0 验收快照，数字、产物哈希与真机结论均对应 0.1.0 构建，仅作历史追溯；当前 0.3.0 口径见上文 v0.3.0 验收快照。

| 项 | 值 |
| --- | --- |
| 验收日期 | 2026-12-20 23:07 第二轮重建（Asia/Shanghai, UTC+8）；**23:53 真机复测 `device-smoke-run4`（被测包即本快照最终版 APK `25ec9685…`，5/5 HTTP 200）**；21:34 旧构建留作 `device-smoke-run3` 历史真机证据，第一轮重建包已被取代（见 §3 历史关系） |
| 验收方式 | `scripts/verify.sh`（全量）+ 人工核对产物 / 证据；真机复测 run4 由本代理经 EasyTier adb（`127.0.0.1:25555`）执行（用户明确同意；run3 为更早由用户 / 主代理代跑） |
| 环境 | 云端 Linux x86_64；cargo 1.100.1 / rustc 1.100.1；离线（`--offline`） |
| 复跑命令 | `bash scripts/verify.sh`（全量，含 Android 产物核对）；`bash scripts/verify.sh --skip-android`（仅 Rust 侧） |
| 汇总 | **PASS=47，FAIL=0，WARN=3**（WARN 为已知发布约束，不计入失败）；全量复跑耗时数十秒（视缓存 / 机器） |

## 1. Rust 侧结果

| # | 检查项 | 结果 | 数字 / 说明 |
| --- | --- | --- | --- |
| 1 | `cargo build --workspace --offline` | ✅ PASS | 全工作区编译成功，无错误。 |
| 2 | `cargo test --workspace --offline` | ✅ PASS | 单测：`egm-core` 12、`egm-host` 14、`egm-middleware` 22，合计 **48**；doctest 3（core / host / middleware 各 1）；`egm-jni` 0、`egm-demo-server` 0；**0 failed**。 |
| 3 | `cargo doc --workspace --no-deps --offline` | ✅ PASS | 文档生成无警告。 |
| 4 | `cargo package --list`（5 crate） | ✅ PASS ×5 | `egm-core` / `egm-middleware` / `egm-host` / `egm-jni` / `egm-demo-server` 清单均无多余文件（不含 `target/`、`docs/evidence/`、构建中间产物）。 |
| 5 | `cargo package` 出 `.crate`（叶子 crate） | ✅ PASS ×2 | `target/package/egm-middleware-0.1.0.crate`（11 files，20.6 KiB compressed）、`target/package/egm-host-0.1.0.crate`（10 files，15.0 KiB compressed）。 |
| 6 | `cargo package` 出 `.crate`（内部依赖 crate） | ⚠️ WARN ×3 | `egm-core`、`egm-jni`、`egm-demo-server` 离线未出 `.crate`。**原因**：打包时 path 依赖被剥离为版本依赖，sibling crate 未在本地注册索引（`rsproxy-sparse`）可解析；属 monorepo 发布期约束（先发布中间 / 叶子 crate 到注册索引后再打包本 crate），非代码缺陷。`cargo package --list` 清单核对均通过。 |

## 2. Android 产物结果

| # | 检查项 | 结果 | 摘要 / 说明 |
| --- | --- | --- | --- |
| 7 | release AAR 存在 | ✅ PASS | `android/egm/build/outputs/aar/egm-release.aar`，2,662,674 B。 |
| 8 | AAR 内含 `classes.jar` | ✅ PASS | 编译产物类包在包。 |
| 9 | AAR 内含 `jni/arm64-v8a/libegm_jni.so` | ✅ PASS | 9,032,464 B，ELF64 / AArch64 / DYN，6 个 JNI 符号导出。 |
| 10 | AAR 清单合并 `INTERNET` 权限 | ✅ PASS | `AndroidManifest.xml` 含 `<uses-permission android:name="android.permission.INTERNET"/>`；宿主无需重复声明。缺该权限真机 `bind` 报 `Operation not permitted (os error 1)`。 |
| 11 | 本地 maven AAR 存在 | ✅ PASS | `android/maven/com/elegantgeek/egm/egm/0.1.0/egm-0.1.0.aar`，2,662,674 B。 |
| 12 | maven AAR 内含 `classes.jar` 与 arm64-v8a `.so` | ✅ PASS | 两类条目均在包。 |
| 13 | maven AAR 与 release AAR 摘要一致 | ✅ PASS | 两者 sha256 相同。 |
| 14 | maven POM 存在 | ✅ PASS | `android/maven/.../egm-0.1.0.pom`；坐标 `com.elegantgeek.egm:egm:0.1.0`，依赖 `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`（均 api scope），license Apache-2.0。 |
| 15 | demo APK 存在 | ✅ PASS | `android/demo/build/outputs/apk/debug/demo-debug.apk`，22,660,209 B。 |
| 16 | APK 内含 `lib/arm64-v8a/libegm_jni.so` | ✅ PASS | 9,032,464 B（Stored 方式打包）。 |
| 17 | APK 无多余 ABI / 原生库 | ✅ PASS | `lib/` 下仅 `arm64-v8a`，无其他 ABI 或多余 `.so`。 |
| 18 | maven 校验和复算 | ✅ PASS | AAR / POM 的 md5 / sha1 / sha256 / sha512 共 8 个校验和文件复算一致。 |

### 产物 sha256（验收快照，第二轮重建，2026-12-20 23:07）

> 最终版 APK `25ec9685…` 已于 23:53 通过 `device-smoke-run4/` 真机复测（5/5 HTTP 200）；`device-smoke-run3/` 为 21:34 旧构建 APK（sha `d9a7c5ee…`）的历史真机证据；第一轮重建 AAR `d4d0d71f…` / APK `4ce827c9…` 未真机复测且已被取代，见 §3 历史关系。

| 产物 | 大小（B） | sha256 |
| --- | --- | --- |
| `android/egm/build/outputs/aar/egm-release.aar` | 2,662,674 | `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369` |
| `android/maven/com/elegantgeek/egm/egm/0.1.0/egm-0.1.0.aar` | 2,662,674 | `c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369`（与 release AAR 一致） |
| `android/demo/build/outputs/apk/debug/demo-debug.apk` | 22,660,209 | `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd` |
| `jni/arm64-v8a/libegm_jni.so`（AAR / APK 内） | 9,032,464 | `9766ec0643ddb757b38ee10d6dce4b85e5a1222bb461e761499eb36d7c4b4f9a` |

## 3. 真机冒烟结果（最终版复测 run4，5/5 通过）

**被测包说明（run4）**：`device-smoke-run4/` 5/5 证据对应**最终版** `demo-debug.apk`（2026-12-20 23:07 第二轮重建，22,660,209 B，sha256 `25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd`）。安装：`adb -s 127.0.0.1:25555 install -r …/demo-debug.apk` → Success；App 由用户手动打开并点 Start（未重启、未反复拉起），界面 `running: true`、`addr: 127.0.0.1`、`port: 39293`、5 工具；经 `adb forward tcp:18777 tcp:39293` 用 `probe.py` 跑 5 场景。设备：一加 13（PJZ110）/ Android 17，ABI arm64-v8a，经 EasyTier `127.0.0.1:25555`。复测后已 `am force-stop` 停服并移除 forward。证据：[`docs/evidence/m3/device-smoke-run4/`](../docs/evidence/m3/device-smoke-run4/)（01–05 请求 / 响应头 / 响应体 + `NOTE.md`）。

**构建关系**：① 21:34 旧包（`d9a7c5ee…`，22,655,977 B）= `device-smoke-run3/` 历史真机证据被测包；② 第一轮重建（APK `4ce827c9…` 22,661,361 B；AAR `d4d0d71f…` 2,659,758 B）未真机复测，已被取代；③ 第二轮重建（最终版，APK `25ec9685…` 22,660,209 B；AAR `c6dc0ee2…` 2,662,674 B）= **run4 真机证据被测包，5/5 通过**；本机 JVM 冒烟 12 用例与 Rust 单测 48 同版覆盖。

> **前端工具集说明（2026-12-20 复核）**：真机冒烟 5 工具属 **Android demo 前端**（`demo_add` / `demo_echo` / `demo_failing` + 2 元工具）；互操作对照 `docs/evidence/interop/` 的 6 工具属 **Rust `demo-server` 前端**（`demo_items_list` / `demo_doc_read` / `demo_doc_write` / `demo_confirm_write` + 2 元工具）。两套前端工具名与数量不同，不可直接对照；元工具 `egm_server_status` / `egm_audit_tail` 两端一致。

| # | 用例 | run4 结果（最终版 `25ec9685…`） | 关键断言 |
| --- | --- | --- | --- |
| 01 | `initialize` | ✅ HTTP 200 | `protocolVersion 2025-11-25`；capabilities `logging/completions/prompts/resources/tools` 全；`serverInfo.name=egm-demo-app`，`version=0.1.0`；`instructions="EGM SDK 桥接验证 demo"`（`description` 接线生效）；回 `mcp-session-id`。 |
| 02 | `tools/list` | ✅ HTTP 200 | 5 工具：`demo_add / demo_echo / demo_failing / egm_server_status / egm_audit_tail`；`demo_add` properties `a/b`（required `[a,b]`），`demo_echo` `text`；无 `arg0/arg1`。 |
| 03 | `tools/call demo_echo` | ✅ HTTP 200 | `ok:true`，`structuredContent.data.echo="hello-device"`，`isError:false`。 |
| 04 | `tools/call demo_add` | ✅ HTTP 200 | `ok:true`，`structuredContent.data=3`，`isError:false`。 |
| 05 | `tools/call demo_failing` | ✅ HTTP 200 | SSE 正常返回、未断连；`isError:true`，`error.code=INTERNAL`，`severity=fatal`；message 含 `com.elegantgeek.egm.EgmException: tool 'demo_failing' failed: java.lang.IllegalStateException: demo_failing: 预期内的工具异常（错误路径验证）`（外层前缀 `jni call_method 失败: Java exception was thrown; pending=Some(...)`）。 |

> `run3`（旧构建 `d9a7c5ee…`，21:34）5/5 断言与 run4 一致，留作历史对照（`docs/evidence/m3/device-smoke-run3/NOTE.md`）；run4 相对 run3 的差异：`initialize` 新增 `instructions` 字段，`05` 错误 message 外层前缀变化，断言均仍成立。

### 修复前记录（保留为缺陷证据，非通过结论）

| 目录 | 性质 | 记录的缺陷 |
| --- | --- | --- |
| `docs/evidence/m3/device-smoke-run/` | 修复前首轮 | `tools/list` 参数名退化为 `arg0/arg1`；`demo_failing` 触发 CheckJNI abort，连接中断（HTTP -1 / IncompleteRead）。 |
| `docs/evidence/m3/device-smoke-run2/` | 中间调试轮次 | 5 个请求全部早期中断：响应头均 `HTTP/1.1 -1`、响应体均 0 字节（RemoteDisconnected）；参数名是否已修本轮不可验证，不构成「02–04 通过」结论。 |

### 本轮修复的四项真机问题

1. **INTERNET 权限**：`android/egm` AAR 清单默认合并 `<uses-permission android:name="android.permission.INTERNET"/>`，宿主无需重复声明；demo 亦显式声明。缺少它真机 `bind` 报 `Operation not permitted (os error 1)`。
2. **布局适配**：`activity_main.xml` 根布局 `android:fitsSystemWindows="true"`，避免 Android 15 edge-to-edge 把 Start 按钮盖到 ActionBar 下。
3. **Kotlin 参数名**：`ToolRegistry` 优先取 kotlin-reflect `KParameter.name`（`kp?.name ?: p.name`），不再依赖 `-java-parameters`；`RegistryReflectionTest` 断言 required 为 `text` / `[a,b]`，不含 `arg0/arg1`；demo 模块另加 `javaParameters = true` 双保险。
4. **CheckJNI abort**：`egm-jni` 取到 pending 异常后顺序改为 `exception_describe()` → `exception_clear()` → 再 `describe_throwable()`；原实现在异常 pending 时 `call_method`，Android CheckJNI 直接 abort 杀进程（host JVM 未开 CheckJNI 测不出）。顺序约束已记入 `egm-jni/README.md` 与 `docs/M3-ANDROID.md`。

## 4. 证据索引

| 证据目录 | 文件数 | 覆盖范围 |
| --- | --- | --- |
| `docs/evidence/egm-proto/` | 31 | 早期握手 / discover / 鉴权 / stdio 快照（01–12）。 |
| `docs/evidence/m2-core/` | 110 | M2 内核 e2e 场景 01–34（工具 / 资源 / 提示 / 补全 / 分页 / 乐观锁 / preview-apply / MRTR / 鉴权 / Origin / 并发 / 进度 / 取消 / 状态 / 审计 / Tasks）+ `audit.jsonl` + `evidence-config.json` + `probe.py`。 |
| `docs/evidence/m2-libs/` | 7 | 中间件 / 宿主层单测产物（信封 / 分页 / 版本冲突 / 令牌 / 审计条目）。 |
| `docs/evidence/interop/` | 192 | MT MCP vs EGM 19 场景对照（Python 探针 + 独立 Rust rmcp 客户端），`comparison.json` / `summary.json`。 |
| `docs/evidence/m3/` | 85 | JVM 冒烟 `jvm-smoke/`（12 tests：`JvmSmokeTest` 1 + `RegistryReflectionTest` 11，failures=0 / errors=0）；真机 `device-smoke-run/`（修复前首轮）、`device-smoke-run2/`（中间轮）、`device-smoke-run3/`（旧构建 `d9a7c5ee…` 5/5 历史对照）、**`device-smoke-run4/`（最终版 `25ec9685…` 5/5 通过）**；UI dump 与探针 `device-smoke/`。 |
| `docs/evidence/mt-mcp/` | 179 | MT MCP 只读解剖与 live 探针快照（对照基线，非 EGM 产物）。 |
| **合计** | **604** | — |

## 5. 历史实测结论（沿用，未改写）

- M2 本机链路：`initialize`（协商回 `2025-11-25`）、2026-07-28 无状态 `server/discover`、`tools/list` / `tools/call`（HTTP + stdio）、Bearer 401 应用码 `10001 PERMISSION_DENIED`，证据 `docs/evidence/egm-proto/01–12`。
- 互操作：Python 严格客户端与独立 Rust rmcp 客户端对 MT MCP（0.2.0，89 工具）与 EGM demo（6 工具）双端握手 / 列表 / 调用跑通，证据 `docs/evidence/interop/`，矩阵见 `docs/INTEROP.md`。
- M3 JVM 冒烟：initialize / tools/list / echo / add / failing 异常分支 / stop 端口释放，12 tests（`JvmSmokeTest` 1 + `RegistryReflectionTest` 11）failures=0 / errors=0，证据 `docs/evidence/m3/jvm-smoke/`（随第二轮重建刷新）。

## 6. 已知限制（如实标注，未实测项不宣称通过）

1. 无 `tasks/list`；任务存进程内存，退出清空。
2. `logging/setLevel` 在 rmcp 3.16 现代协议版本未派发（-32601 / 404）；级别启动配置固定。
3. HTTP 批量 JSON-RPC 数组不支持（400 `-32600`）。
4. `Origin` 默认不校验；`AccessPolicy` 可配 `allowed_origins`，demo 默认未启。
5. HTTP `Accept` 必须同时含 `application/json` 与 `text/event-stream`，否则 406。
6. 缺 `_meta` / `Mcp-Name` / `Mcp-Session-Id` 等头的严格客户端可能被拒 400。
7. stdio 响应可能并发乱序，客户端 MUST 按 `id` 关联。
8. Schema 校验为手写子集，`pattern` 等非完整 JSON Schema 2020-12 校验器。
9. JNI host x86_64 `.so` 仅供 JVM 单测；真机出包仅 `arm64-v8a`，其余 ABI 需追加 `ABIS` 后交叉编译。
10. 数据类 / 自定义对象入参出参未做结构化 Schema 映射，暂用 `Map` / `List` / 原始类型；工具描述变更需重启服务生效（无 `tools/list_changed` 推送）。
11. **Kotlin 形参边界**：不支持 `suspend` 函数与 `vararg` 参数；类型不匹配由 `EgmException` 包装上抛（带工具名 / 参数名 / 期望类型 / 实际类型）。
12. **返回值序列化**：Throwable 按 `toString()` 字符串载荷返回；自定义对象 / 枚举 / JavaBean 无结构化 Schema 映射，错误路径请走抛异常而非返回错误对象。
13. **Builder 装配校验**：`build()` / `start()` 集中校验端口 ∈ [0,65535]、host 非空、token 与 `allowAnonymous` 不可同时生效、并发 / 超时 / 环形缓冲为正整数；非法装配抛 `EgmException`。
14. **生命周期方法阻塞**：`start()` / `stop()` / `destroy()` 为同步阻塞调用（就绪轮询 / 优雅关闭等待），须在后台线程发起，勿在 Android 主线程 / UI 线程直接调用。

> 范围外说明：后台保活 / 前台服务 / 通知渠道由宿主 App 或专门项目负责，本 SDK 不内置 `EgmForegroundService`，不计入待办。

## v0.1.0 复核修复记录（2026-12-20 晚轮）

### 文档 / 验收侧（本轮已修，owner：文档代理）

| 复核项 | 修复内容 |
| --- | --- |
| M1 · run2 NOTE 措辞偏乐观 | 改写为全 5 项 `HTTP/1.1 -1`、0 字节、RemoteDisconnected；参数名是否已修本轮不可验证，不构成「02–04 通过」结论。 |
| M2 · 基线哈希 / 大小仅打印不比对 | `scripts/verify.sh` 内置 AAR / APK / `.so` 大小 + sha256 基线硬比对，漂移即 FAIL。 |
| M3 · 不解析 `test result:` 计数 | 解析各 target 结果行，断言 failed=0、单测 ≥ 48、doctest ≥ 3；0 用例 / 全过滤不再恒真 PASS。 |
| S1 · POM 仅查存在 | 断言坐标 `com.elegantgeek.egm:egm:0.1.0`、`kotlin-stdlib` + `kotlin-reflect` 2.4.20 api scope、Apache-2.0。 |
| S2 · maven 校验和未复算 | AAR / POM 的 md5 / sha1 / sha256 / sha512 共 8 个校验和逐算法复算比对。 |
| S3 · APK 权限 / `.so` 元信息未校验 | aapt2 断言 `INTERNET`；`.so` 大小 + ELF64 / AArch64 / DYN + 6 JNI 符号基线核对。 |
| S4 · 证据计数只打印 | 分目录 31 / 110 / 7 / 192 / 69 / 179 与总数 588 基线比对，缺文件即 FAIL。 |
| S5 · 条目子串匹配 | `check_zip_contains` 改精确条目比较；maven AAR 补 `classes.jar` 检查。 |
| S1 · README API 归类 | `addr` / `port` 从 `EgmServer` 条目移至 `RunningServer`（EgmServer 无这两个方法）。 |
| S5 · SPEC §7.1 字段漂移 | 删除 `lastIp`（`TokenRecord` 无该字段）。 |
| S2 · SPEC §0 编号错位 | Schema 行限制⑨→⑧、host x86_64 行限制⑩→⑨。 |
| M2 · SPEC §10 未接线键 | 6 个 quota、`auth.storage`、`audit.level`、`android.*` 等逐项标注「预留未生效」并加注脚。 |
| M3 · SPEC §15 能力矩阵 | 资源订阅 / 资源更新通知 / `logging/setLevel` / `notifications/message` / `elicitation/create` / `roots/list` / `sampling/createMessage` 降级为 ◐/☐，与 CORE-API §8 对齐。 |
| N1 · 双前端工具集差异 | INTEROP / ACCEPTANCE / examples README 注明 Android demo 5 工具与 Rust demo-server 6 工具属不同前端，不可直接对照。 |

### 代码侧（Core / Android 代理修复，验收口径同步）

| 复核项 | 落地情况 |
| --- | --- |
| B-01 · JNI 句柄表 TOCTOU/UAF | `egm-jni` 句柄表改为 `Mutex<HashMap<jlong, Arc<Instance>>>`：查表锁内 `clone` Arc、`destroy` 锁内 `remove` 锁外 drop，消除裸指针计数窗口。 |
| B1 · 回调接口 / 方法未进 consumer 保留规则 | `consumer-rules.pro` 已保留 `EgmToolCallback` / `RegistryCallback` / `ToolRegistry` 及其成员，AAR `proguard.txt` 核对一致，规避 release R8 混淆后回调断裂（宿主 R8 实测待用户集成验证）。 |
| M5 · JNI 回调局部引用泄漏 | `call_kotlin` 整个回调体包 `with_local_frame(8, …)`，退出帧统一释放 local ref。 |
| 配置 / 依赖清理 | `create_impl` 先解析 config 再建 GlobalRef（失败不泄漏）；`audit.enabled` 经 `AuditLog::with_enabled` 接线；绑定地址先 `SocketAddr` 解析兼容 IPv6；`EgmServerBuilder::new` 的 `description` 写入 `instructions`；`core` 删 `base64/sha2/subtle/uuid`、`jni` 删 `anyhow` 5 个未用依赖；core/middleware/host 加 `#![forbid(unsafe_code)]`；`pick_free_port` 改 `checked_add`；6 个 JNI 导出补 `# Safety`。 |
| M1 · Builder 装配参数缺校验 | 端口范围 / host 非空 / path 前缀 / token 与匿名互斥 / 正整数集中校验，非法装配抛带字段与取值的 `EgmException`。 |
| M2 · 反射边界与异常包装 | `suspend` / `vararg` 扫描期拒绝；`coerce` 类型不匹配包装 `EgmException`（含工具名/参数名/期望/实际类型，cause 透传）；新增对应 JVM 用例。 |
| M3 · 主线程阻塞启动 | demo 改后台线程启动 + `runOnUiThread` 刷新；`start/stop/destroy` KDoc 与 README 标注阻塞禁主线程。 |
| M4 · ABI 未收敛 | `ndk { abiFilters += "arm64-v8a" }`；出包仅归档 `arm64-v8a`，无其他 ABI / 多余 `.so`。 |
| M6 · POM 缺 stdlib | POM 显式声明 `kotlin-stdlib:2.4.20` api，与 `kotlin-reflect` 并列。 |
| S1 · 可变属性可见性 | `bearerToken` / `port` / `addr` 补 `@Volatile`。 |
| 测试增量（第一轮） | core 新增 `disabled_audit_drops_records`（7→8 单测）；JVM 冒烟 2→6 用例（1 + 5），failures=0 / errors=0。 |

> 保留为已知限制（未改行为，仅文档标注）：401/403 拒绝不落审计与 `Auth/Policy/ServerStart/Shutdown` 预留变体；`idleTimeoutMs` / `shutdownTimeoutMs` / `Transport::Worker` 预留未生效；无请求体上限；脱敏键名子串匹配；`persist(...).ok()` 吞 IO 错误；`handler.rs` 内嵌 `demo_confirm_write`；`/dev/urandom` 失败弱随机兜底。详见 `docs/REVIEW.md` §5。

## v0.1.0 第二轮复审修复记录（2026-12-20 23:07）

### Rust 侧（Core / middleware / host 代理修复，验收口径同步）

| 复核项 | 落地情况 |
| --- | --- |
| R-S3 · 关闭审计回载 JSONL | `audit.enabled=false` 时审计条目丢弃，不回载 / 不写持久化 JSONL。 |
| R-S4 · `audit_tail` limit 未钳制 | `audit_tail` 入参 limit 钳制 200 上限，越界按上限处理。 |
| R-S5 · 裸 IPv6 / 无端口方括号误拆 | 绑定地址解析路径改用 `SocketAddr` 解析，裸 IPv6 与无端口场景不再被方括号误拆。 |
| R-S1 / R-S2 · 文档口径同步 | SPEC / CORE-API 相关描述按本轮实现对齐（方法归属、预留键、错误边界）。 |

### Android / JNI 侧（egm-jni / demo 代理修复，验收口径同步）

| 复核项 | 落地情况 |
| --- | --- |
| M-1 · `onDestroy` 主线程销毁阻塞 | `onDestroy` 销毁动作改后台线程执行，避免阻塞 Android 主线程 / UI 线程。 |
| M-2 · 启动 / 销毁竞态 | 启动 / 销毁路径以状态位串行化，消除并发竞态与重复销毁窗口。 |
| S-1 · 非法 `<parameters>` 规则 | 移除 ProGuard / consumer 规则中非法的 `<parameters>` 元素。 |
| S-2 · 保留 `kotlin.Metadata` | 规则补 keep `kotlin.Metadata`，避免反射元数据被 R8 剥离。 |
| S-4 · 异常类型不统一 | 未知工具名分支与 Boolean 类型不匹配统一包装为 `EgmException`（cause 透传）。 |
| S-5 · README 集合透传说明 | README 补集合（List / Map）入参出参透传口径。 |
| S-6 · 反射用例增量 | 反射回归用例 5→11（`RegistryReflectionTest` 11），与 `JvmSmokeTest` 1 合计 12，failures=0 / errors=0。 |

### 文档 / 验收侧（文档代理已修）

| 复核项 | 修复内容 |
| --- | --- |
| M-D2 · 能力矩阵误标推送 | SPEC §15 `notifications/tools/list_changed` 由「✅ 推送」降为 `☐ 未实现 / ☐ 接收`，与 CORE-API §8 对齐。 |
| S-D1 · 快照标题口径 | ACCEPTANCE 快照标题由「21:34 构建」改为晚轮重建并注明旧包见 §3。 |
| S-D2 · ENV-REPORT 旧结论 | 正文「2 passed」与 §6 三条早期结论标注历史快照、已被取代，当前口径指回 ACCEPTANCE。 |
| S-D3 · 真机行限定语 | SPEC §0 真机两行与 §16.2 M3 里程碑行补「5/5 证据对应旧构建 `d9a7c5ee…`，新包未真机复测」。 |
| S-D4 · 断链 / 属性表述 | INTERFACES 断链 `android/README.md` 改为 `android/egm/README.md`；`port` 归为只读属性。 |
| S-D5 · 运行时依赖缺失 | README 运行时依赖补 `kotlin-stdlib:2.4.20` 与 `kotlin-reflect:2.4.20`（均 api）。 |
| S-D6 · 示例真机限定 | examples README「真机 5/5」补证据对应旧构建、新包未复测。 |
| S-D7 · 固定耗时秒数 | ACCEPTANCE 去掉「约 29s」固定表述，改「数十秒（视缓存 / 机器）」。 |
| S-script-1 · RC 残留级联 | `cargo test` 前补 `RC=0` 重置，防 build 失败残留退出码导致级联误 FAIL。 |
| S-script-2 · POM 断言绑定 | 新增 `dep_block()` 按 `<dependency>` 块逐项绑定 stdlib / reflect 的 `version=2.4.20` 与 `scope=api`，不再全局 grep 松绑定。 |

## 7. 遗留问题 / 后续

- 内部依赖 crate（`egm-core` / `egm-jni` / `egm-demo-server`）的离线 `.crate` 出包需 sibling 先入注册索引；发布期步骤，当前 `--list` 清单与叶子 crate 打包已验证。
- 本地 maven 仅发布 AAR + POM（含 `kotlin-stdlib:2.4.20` + `kotlin-reflect:2.4.20`，均 api scope），未生成 Gradle Module Metadata（`.module`）；接入方以 POM 解析。
