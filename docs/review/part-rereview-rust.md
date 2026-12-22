# EGM v0.1.0 第二轮独立复核 · Rust/JNI 复审报告

> 复核时间：2026-12-20（UTC+8）
> 复核方式：只读静态审计 + 离线复跑（`cargo build/test/doc/clippy --workspace --offline`）。未改任何源码/文档/清单，未跑 adb、未触碰手机；构建全程 `--offline`，`export PATH="$HOME/.cargo/bin:$PATH"`。
> 项目根：`/home/user/Doubao/chats/38460822811982338/EGM/`
> 复审重点：第一轮修复是否真正闭环、是否引入新缺陷、是否还有遗漏的阻塞/应修级问题。
> 分级口径：**B 阻塞**（发布前必须处理）/ **M 应修**（本轮应修）/ **S 建议**（可选优化）/ **N 备注**（已核对，非问题）。
> 工具链：cargo 1.100.1 / rustc 1.100.1，edition 2024，resolver 2；workspace = core / middleware / host / jni / demo-server。

---

## 一、复跑结果（离线）

| 命令 | 结果 | 数字 |
| --- | --- | --- |
| `cargo build --workspace --offline` | ✅ 0 error，0 warning | 强制 touch 四个 lib.rs 重编译后 grep `warning\|error` 为空；`Finished dev profile` |
| `cargo test --workspace --offline` | ✅ 全绿，0 failed | 单元测试：**core 8**（上轮 7，新增 `disabled_audit_drops_records`）、**host 14**、**middleware 22**、**jni 0**、**demo-server 0**，合计 **44**；Doc-tests：**core 1 / host 1 / middleware 1 / jni 0**，合计 **3** |
| `cargo doc --workspace --no-deps --offline` | ✅ 0 warning / 0 error | grep `warning\|error` 为空 |
| `cargo clippy --workspace --offline` | ⚠️ **28** 条 lint，0 error | 分布：host 10、middleware 11、core 4、jni 3；全部为风格/可化简类，无正确性告警 |

### Clippy 28 条类型分布

| lint | 条数 | 说明 |
| --- | --- | --- |
| `clippy::collapsible_if` | 21 | 可合并嵌套 if（host 4、mw 9、core 1、jni 3 等） |
| `clippy::question_mark` | 2 | `let...else` 可改 `?`（mw `schema.rs:250/281`） |
| `clippy::len_without_is_empty` | 1 | host `audit.rs:186` |
| `clippy::result_unit_err` | 1 | host `concurrency.rs:23`（`Result<_, ()>`） |
| `clippy::clone_on_copy` | 1 | core `handler.rs:94`（`Option<SocketAddr>` Copy） |
| `clippy::unused_enumerate_index` | 1 | core `registry.rs:118` |
| `clippy::match_like_matches_macro` | 1 | core `registry.rs:119` |

> 上轮 9 条 jni clippy 中 6 条 `missing_safety_doc` 已随 `# Safety` 段补齐消失；jni 现存 3 条均为 `collapsible_if`。

---

## 二、上轮各项闭环判定

| 上轮编号 | 上轮问题 | 本轮判定 | 证据 / 复核说明 |
| --- | --- | --- | --- |
| B-01 | 句柄表 TOCTOU：裸指针 + 锁外 `increment_strong_count`/`from_raw`，destroy 与查表存在 UAF 窗口 | ✅ **已闭环** | `LIVE` 现为 `LazyLock<Mutex<HashMap<jlong, Arc<Instance>>>>`（`egm-jni/src/lib.rs:26-27`）；`inst_from_handle` 在锁内 `live.get(&handle).cloned()` 出 `Arc` 再放锁（`lib.rs:48-56`）；`destroy` 在锁内 `remove` 取出 `Arc`、锁外 drop（`lib.rs:481-494`）。强计数与存活集合在同一临界区，无裸指针、无锁外计数操作。 |
| M-01 | 常驻 daemon 工作线程上 local ref 单调增长 | ✅ **已闭环** | 回调体包 `env.with_local_frame(8, …)`（`lib.rs:127-156`）。逐 ref 清点：`name_j`、`args_j`、`call_method` 内部 `GetObjectClass` 瞬态 `JClass`、返回对象 `ret_obj`，峰值 **4** 个 local ref ≤ 帧容量 8；帧退出由 JVM 统一释放。返回串已先拷成 Rust `String` 再随帧回收（`lib.rs:154`）。 |
| M-02 | `create` 先取 GlobalRef 后解析配置，失败路径泄漏全局引用 | ✅ **已闭环** | `create_impl` 顺序：读串 → JSON 预检 → `get_java_vm` → `from_config_json` 构造 builder → **最后** `new_global_ref`（`lib.rs:166-172`）。配置非法在 GlobalRef 取得前 `Err` 返回，无残留全局引用。 |
| M-03a | `audit.enabled` 解析后无消费点，开关不生效 | ✅ **已闭环** | `from_config_inner` 经 `AuditLog::with_enabled(ring_size, persist_path, config.audit.enabled)` 接线（`server.rs:129-133`）；`record` 在 `!enabled` 时直接返回，不触达 ring 与 persist（`audit.rs:57-63`）；新增单测 `disabled_audit_drops_records`（`audit.rs:120-124`，core 测试由 7 增至 8）。 |
| M-03b | `idle_timeout_ms` / `shutdown_timeout_ms` 未接线 | 🟡 **保留为文档标注** | 配置仍只解析进 `SessionConfig`（`config.rs:304-309`），未传入会话管理器/优雅关闭流程；文档 `CORE-API.md:389` 已明确标注「本版本未接入……后续版本生效」，与实现一致，未夸大。 |
| M-03c | `Transport::Worker` 可解析但无 serve 路径 | 🟡 **保留为文档标注** | 枚举与 `as_str()` 保留（`config.rs:14/22/236`），无独立 Worker 传输分支；文档 `CORE-API.md:390` 已标注「可解析为枚举，但本版本无独立 Worker 传输分支」，与实现一致。 |
| M-04 | 401/403 拒绝不落审计；`Auth/Policy/ServerStart/Shutdown` 生产路径零发射 | 🟡 **实现仍开放，文档已如实标注** | 拒绝分支仍无审计句柄（`layers.rs:57-63` auth、`layers.rs:73-79` policy）；生产 `record` 调用点仅 `ToolCall / Protocol / Other`（`handler.rs:281/315/331/501/513/581`）。文档 `CORE-API.md:394` 已写「拒绝路径不落审计」，未声称已覆盖；枚举预留值未被删除。**建议后续版本在 layers 注入审计句柄补 `Auth/Policy`，或收缩枚举到已用变体。** |
| M-05 | 文档与源码签名/语义漂移（addr/shutdown/wait、version_mismatch、Issue 构造、AuditStore::tail、Origin 策略） | ✅ **已闭环** | 逐项核对一致：`addr() -> String`、`shutdown(&mut self)`、`wait(self)`、`start_http(self)`（`INTERFACES.md:325-336` ↔ `server.rs:257/272/282/196`）；`version_mismatch_envelope(current, expected, tool)` 三参、severity=`fatal`（`MIDDLEWARE-HOST.md:216-219`、`CORE-API.md:171` ↔ `optimistic.rs:38-57`）；`tail(limit) -> Vec<AuditEntry>`（`INTERFACES.md:243`、`MIDDLEWARE-HOST.md:346` ↔ `audit.rs:180`）；Origin `None` 放行（`INTERFACES.md:208-210`、`MIDDLEWARE-HOST.md:312-313` ↔ `policy.rs:60-63`）；`Issue::new` / `with_diagnostics` 不存在项已从文档删除（`CORE-API.md:155-160`）。 |
| M-06 | core 直挂未用依赖；jni 挂未用 anyhow | ✅ **已闭环** | `egm-core/Cargo.toml` 仅留 rmcp/serde/serde_json/tokio/anyhow/axum + 两个 path 依赖，无 base64/sha2/subtle/uuid；`egm-jni/Cargo.toml` 无 anyhow；grep 源码确认 core/jni 无这些 crate 引用。base64/sha2/subtle/uuid/chrono 仍由 host 自持、base64/sha2 由 middleware 自持，使用点真实存在。 |
| M-07a | `bind_addr` 裸 IPv6 解析失败回落误判 | ✅ **已闭环** | 先 `addr.parse::<SocketAddr>()` 完整解析，失败再 `rsplit_once(':')` 兜底（`server.rs:59-72`）。`"[::1]:8080"` → `::1`/8080；`"127.0.0.1:0"` → `127.0.0.1`/0；非法端口 `unwrap_or(0)`。边界残留见 R-S5。 |
| M-07b | persist 路径预检 / 落盘错误吞没 | 🟡 **保留为文档标注** | 每条 `record` 仍 `self.persist(&entry).ok()` 吞错（`host/audit.rs:175`）；路径在启动期未做越界/可写性预检。文档 `CORE-API.md:396` 已如实标注「落盘失败忽略……不抛出、不计数告警」。 |
| S-01 | 非 JNI crate 未声明 `#![forbid(unsafe_code)]` | ✅ **已闭环** | `egm-core/src/lib.rs:47`、`egm-middleware/src/lib.rs:21`、`egm-host/src/lib.rs:23` 均已加；全仓 grep `unsafe` 除 jni 导出符号与 `JavaVM::from_raw` 外无其它命中。 |
| S-05 | `EgmServerBuilder::new` 静默丢弃 `description` | ✅ **已闭环** | `description` 写入 `config.instructions`（`server.rs:38-49`）；`get_info` 经 `with_instructions` 透出（`handler.rs:208-211`）。无测试/证据语义冲突（demo-server 传入的描述串进入 instructions 属预期）。 |
| S-09 | 端口递增在 u16 饱和回绕 | ✅ **已闭环** | 改 `preferred_port.checked_add(i)`，溢出即 `break`（`port.rs:40`）；无溢出路径后 `last_err` 兜底 `AddrInUse`（`port.rs:49-51`）。探测-释放的 TOCTOU 端口复用竞态仍为固有极小窗口，文档/代码未夸大为已消除。 |
| S-02 / S-03 / S-04 / S-06 / S-08 / S-10 | 见下「遗留项」 | 🟡 本轮未改动，文档标注与实现一致 | 逐项复核见第三节 R 清单与第四节。 |

---

## 三、本轮新发现问题清单

> 本轮未发现新的 **B（阻塞）** 级问题；未发现修复引入的新 UAF / 泄漏 / 死锁 / 锁内 drop 阻塞 / panic 跨 FFI / 局部引用容量不足。下列为 S（建议）与 N（备注）级。

### R-S1 | S | 文档：`AuditLog::with_enabled` 未列入公共 API 面

- **位置**：`docs/CORE-API.md:197`（AuditLog 方法清单）↔ `egm-core/src/audit.rs:40-49`
- **问题**：`AuditLog` 新增公开构造器 `with_enabled(capacity, persist_path, enabled)`，但 CORE-API 的 AuditLog 行仍只列 `new / with_persist / record / tail / len / is_empty / store`，漏掉 `with_enabled`。
- **证据**：`audit.rs:40` `pub fn with_enabled(...)`；`server.rs:129` 生产装配走该构造器。
- **建议修法**：CORE-API AuditLog 行补 `with_enabled`；属纯文档补齐。

### R-S2 | S | 文档措辞：`addr()` 注释写「host:port 字符串」，实际只回 host

- **位置**：`docs/INTERFACES.md:325` ↔ `egm-core/src/handler.rs:111`、`server.rs:257-259`
- **问题**：`RunningServer::addr()` 取的是 `status_json()["addr"]`，而该字段只填 `host`（`handler.rs:111 "addr": host`），端口在独立 `port` 字段；`INTERFACES.md:325` 注释「实际监听地址（host:port 字符串）」与返回值不符。
- **证据**：`server.rs:258` `self.handler.status_json()["addr"].as_str()...`；`handler.rs:111-112` `addr`/`port` 分字段。
- **建议修法**：注释改为「实际监听主机（回读值）；端口见 `port()`」，或在 `addr()` 内拼 `host:port`。二选一，避免接入方按 `host:port` 解析。

### R-S3 | S | 审计关闭时 `AuditStore::new` 仍回载已有 JSONL 文件

- **位置**：`egm-core/src/audit.rs:46`（`with_enabled` 构造）↔ `egm-host/src/audit.rs:100-117`
- **问题**：`enabled=false` 时 `record` 虽不写 ring/不 persist，但 `AuditStore::new` 构造阶段仍 `read_to_string` 回载已有 JSONL 并回填环形缓冲；禁用审计场景下做了一次无意义的启动期文件 I/O。
- **证据**：`host/audit.rs:100` `if let Some(path) = &persist_path` 无条件回载；`audit.rs:46` 透传 `persist_path`。
- **建议修法**：`AuditLog::with_enabled` 在 `enabled=false` 时传 `persist_path: None`，或 `AuditStore::new` 增开关跳过回载；可选优化。

### R-S4 | S | `egm_audit_tail` 的 `limit` 未按描述符上限 200 钳制

- **位置**：`egm-core/src/handler.rs:591-601`
- **问题**：元工具描述符声明 `limit` 最大 200（`handler.rs:180`），但执行路径只 `as_u64 → usize`，未钳到 200；虽有 `tail(limit).min(ring_len)` 兜底不会越界，但描述符契约未被强制，超大 `limit` 会一次性拷出全量 ring。
- **证据**：`handler.rs:592-598` 无 `min(200)` 或 `clamp`。
- **建议修法**：`limit.min(200)`（或取配置上限）；可选优化。

### R-S5 | S | `bind_addr` 兜底解析对裸 IPv6 / 带括号无端口仍会误拆

- **位置**：`egm-core/src/server.rs:65-70`
- **问题**：`SocketAddr` 解析失败后 `rsplit_once(':')` 对无括号裸 IPv6（如 `::1`）会把最后一段当端口：`::1` → host `::1`、port `1`；`"[::1]"` → host `[::1`、port `0`。标准 `host:port` 写法本就要求 IPv6 带方括号，属边缘输入；当前兜底不会 panic，但解析结果语义错误。
- **证据**：`server.rs:66` `addr.rsplit_once(':')`。
- **建议修法**：兜底前先判 `:` 出现次数 / 方括号配对，无法解析时保留 host 原值、port=0 并在状态日志标注；可选优化。

### R-N1 | N | `create` 在 `LIVE` 锁中毒分支返回非零句柄（防御性观察）

- **位置**：`egm-jni/src/lib.rs:368-372`
- **问题**：`if let Ok(mut live) = LIVE.lock() { live.insert(...) }` 若锁中毒，`inst` 在本地 drop，但仍向调用方返回非零 `handle`；后续查表必为 `unknown handle`。当前代码所有 `LIVE` 持有者均 `map_err`/`match` 不取毒，中毒路径不可达，属防御性观察。
- **证据**：`lib.rs:369-372`。
- **建议修法**：锁失败时按 `Err` 处理（返回 0 + 抛异常），与正常失败路径对齐；可选。

### R-N2 | N | `create` panic 兜底返回 0 但未抛 Java 异常（与契约文案的边界）

- **位置**：`egm-jni/src/lib.rs:380`、`README.md`（失败 0 并抛 `RuntimeException`）
- **问题**：`catch_unwind(...).unwrap_or(0)` 在 panic 分支直接返回 0，未走 `throw_new`；正常 `Err` 路径会抛异常。panic 仅在 JNI 实现自身 panic 时触发，当前路径均经 `Result` 传递，不可达；属契约文案与边缘行为的细微差异。
- **证据**：`lib.rs:365-380`。
- **建议修法**：panic 分支补一次 `throw_new(&mut env, "internal panic")`；可选。

### R-N3 | N | 旧版 `EgmServerConfig.description` 在 `into_egm_config` 被丢弃

- **位置**：`egm-core/src/config.rs:422-434`
- **问题**：M1/M2 兼容转换只带 `instructions`，`description` 字段未映射到 `instructions`（与新 `EgmServerBuilder::new` 行为不一致）。旧链式构造器路径专用，证据链路未依赖该字段。
- **证据**：`config.rs:425 instructions: self.instructions`，`description` 未使用。
- **建议修法**：兼容期可在 `instructions` 为 `None` 时回退 `description`；可选。

### R-N4 | N | 锁中毒在请求路径仍以 `expect/unwrap` 二次 panic（沿用上轮 N-08）

- **位置**：`handler.rs:89/94/304/492/525/552/567/623`、`registry.rs:128-204`、`host/audit.rs:162/181/187/199`、`host/token.rs:107/116/133/168/178`
- **问题**：各 `Mutex` 取锁后 `expect("...poisoned")` / `unwrap`；锁中毒仅在持锁线程 panic 后发生，当前回调错误均经 `Result` 传递、请求路径无预期 panic，但中毒后会在请求线程二次 panic。本轮未改动，维持上轮 N-08 判定。
- **建议修法**：如需硬约束，中毒后取快照/降级返回错误；非本轮阻塞项。

---

## 四、静默扫描结论（panic / 切片 / UTF-8 / 溢出 / 竞态 / 错误吞没）

| 扫描面 | 结论 | 证据 |
| --- | --- | --- |
| 请求路径 `unwrap/expect/panic!` | 除锁中毒 `expect/unwrap`（R-N4）外，生产代码无其它裸 `unwrap`；测试内 `unwrap/expect` 不计入 | `grep unwrap\|expect\|panic!` 结果：handler/registry/audit/token 均为锁取锁；envelope/pagination/next_action 内裸 `unwrap` 全在 `#[cfg(test)]` |
| 切片越界 | 无越界风险 | `pagination.rs:169-171` 先 `start = offset.min(len)`、`end = (start+limit).min(len)` 再切片；`envelope.rs:250/258` 下标在测试内 |
| UTF-8 边界 | 无边界 panic | JNI 侧 `String::from` 拷贝 UTF-8 串；JSON 解析失败回退包装（`parse_payload` `lib.rs:94-103`）；`redact_json` 按 `chars()` 截断（`host/audit.rs:237-239`） |
| 整数溢出 | 无溢出路径 | 端口 `checked_add`（`port.rs:40`）；`offset/limit` 经 `min(len)` 收口；`u64→usize/u32/u16` 截断仅在 32 位目标有理论影响，下游有 `max(1)`/`min` 兜底（`config.rs:293/302/314/323/326`、`host/audit.rs:95`、`concurrency.rs:15`） |
| 并发竞态 | 未发现新竞态 | 句柄表/注册表/审计/令牌均互斥；并发闸口许可跨 `next.run(request).await` 持有、返回后释放（`layers.rs:94-95`）；工具回调持 `Arc` 共享，弱引用升级失败返回 `instance destroyed`（`lib.rs:227-229`） |
| 错误吞没 | 已知项，已文档标注 | 审计 persist `persist(...).ok()`（`host/audit.rs:175`，`CORE-API.md:396`）；回调/配置错误均经 `Result` 上抛，未发现新增吞错点 |
| `unsafe` 范围 | 收敛于 jni | core/mw/host `#![forbid(unsafe_code)]`；jni 内 `unsafe` 仅 `JavaVM::from_raw`（`lib.rs:111`）与 6 个 `unsafe extern "system"` 导出，`# Safety` 段齐备 |

### 遗留项（本轮未修，文档标注与实现现状一致、未夸大）

- **S-03 请求体上限**：HTTP 层未设应用层 body/参数大小上限（`layers.rs`/`server.rs` 无 body 限制）；`CORE-API.md:401` 已标注由前置网关/回调约束。
- **S-04 脱敏口径**：键名子串匹配（`token/secret/password/authorization/bearer`），值内夹带密钥不识别、`tokenizer` 类无关键有误伤；`CORE-API.md:397` 已如实标注。
- **S-06 演示分支混入内核**：`demo_confirm_write` 的 MRTR 确认分支仍硬编码在 `handler.rs:302-321`，未下沉到 demo-server/注册表元数据声明。
- **S-08 依赖版本双写**：workspace 依赖与 crate 直挂版本号混用、path+version 双写；约定不统一，不影响正确性。
- **S-10 熵源兜底**：`/dev/urandom` 读取失败退化为系统时间 + SHA-256（`token.rs:81-93`），`MIDDLEWARE-HOST.md:390-391` 已注明；弱随机仅在 urandom 不可用时出现。
- **S-02 公共 rustdoc 覆盖**：部分 pub 方法仍缺文档，未开 `missing_docs`。

---

## 五、总结

- **B 阻塞：0；M 应修：0（本轮新增）。**
- 第一轮 B-01（句柄表 TOCTOU/UAF）、M-01（local ref 增长）、M-02（GlobalRef 泄漏）、M-03a（audit 开关）、M-05（文档签名漂移）、M-06（未用依赖）、M-07a（bind_addr 解析）、S-01（forbid unsafe_code）、S-05（description 丢弃）、S-09（端口饱和回绕）**均已闭环并复核通过**。
- M-03b/c、M-04、M-07b 属「实现保留 + 文档如实标注」，本轮复核确认标注与代码一致、未夸大；其中 **M-04（401/403 与 Auth/Policy/ServerStart/Shutdown 审计未发射）** 仍是最值得下一轮接线的应修项。
- 本轮新发现 5 条 S（R-S1～R-S5）、4 条 N（R-N1～R-N4），均不构成发布阻塞。
- 复跑：build 0 error / 0 warning；test 44 单元 + 3 doctest 全绿；doc 0 warning；clippy 28 条纯风格告警、0 error。
- **结论：当前不存在阻塞级或新增应修级 Rust/JNI bug；可进入发布评审，建议优先处理遗留 M-04 审计接线与 R-S1/R-S2 文档补齐。**

---

## 复签（第三轮）

> 复签时间：2026-12-20（UTC+8）。只读复核，未改源码/清单；复跑 `--offline`，`export PATH="$HOME/.cargo/bin:$PATH"`。对象：第二轮 R-S1～R-S5 修复是否闭环、新代码是否引入新缺陷。

### 1. R-S1～R-S5 逐项闭环判定

| 编号 | 修复内容 | 判定 | 证据 / 边界复核 |
| --- | --- | --- | --- |
| R-S1 | CORE-API 补 `with_enabled` | ✅ 闭环 | `docs/CORE-API.md:197` 已列 `with_enabled(capacity, persist_path, enabled)` 并注明 `enabled=false` 丢弃记录且不回载 JSONL，与 `audit.rs:41-51` 一致。 |
| R-S2 | `addr()` 注释改「实际监听主机（不含端口），端口见 `port()`」 | ✅ 闭环 | `docs/CORE-API.md:76`、`docs/INTERFACES.md:326` 均改为不含端口口径；与 `handler.rs:111-112`（`addr`/`port` 分字段）、`server.rs:257-263` 一致。 |
| R-S3 | `with_enabled(false)` 置 `persist_path=None` + 单测 `disabled_audit_does_not_reload_persist` | ✅ 闭环 | `audit.rs:46` `let store_path = if enabled { persist_path } else { None };`；新测试 `audit.rs:128-149` 先以 enabled=true 落盘 seed，再以 enabled=false 指同一路径，断言 `len()==0` 且不回载。装配侧仅 `server.rs:129` 一处生产调用，开关关闭时不回载旧 JSONL 与「禁用即空审计视图」语义一致；host 直连 `AuditStore` 的落盘回载测试（`host/audit.rs:311-339`）不受影响，无证据语义冲突。 |
| R-S4 | `egm_audit_tail` limit `.min(200)` | ✅ 闭环 | `handler.rs:592-599` 解析后 `.min(200)` 封顶；默认 50 不变，`tail(limit).min(ring_len)` 仍兜底内存；limit=0 返回空列表，无越界。 |
| R-S5 | `server.rs` 新增 `split_host_port`：先 SocketAddr，再方括号/冒号数，无法解析保留 host、port=0 + 3 单测 | ✅ 闭环 | `server.rs:37-59`、`85-97`。边界复核：`[::1]:8080` → `::1`/8080；`[::1]` → `::1`/0；裸 `::1`（多冒号）→ 不拆，整串留 host、port 0；`bad:port:80` → 整串 host、0；`127.0.0.1:abc` → host 保留、0；`]` 不在首位直接 `None`。字节切片只在 ASCII `[`/`]` 边界，无 UTF-8 越界。3 个新测试 `server.rs:320-351` 覆盖上述四类。 |

### 2. 新代码缺陷扫描

- **unsafe / 并发 / 锁**：新代码无 `unsafe`、无新锁、无新线程；`split_host_port` 为纯字符串函数，无竞态。
- **整数溢出 / 切片越界**：端口仍 `parse().unwrap_or(0)`；无算术溢出；切片下标均在 ASCII 括号边界内。
- **装配兼容性**：`with_enabled(false)` 仅去掉回载/落盘路径，不改 `record`/`tail`/`len` 签名；旧构造器 `new`/`with_persist` 行为不变。
- **Clippy**：core 仍 4 条，`split_host_port` 未引入新 lint；全仓 clippy 分布与第二轮一致（host 10 / mw 11 / core 4 / jni 3）。
- 未发现 R-S1～R-S5 修复引入的新 B/M/S 缺陷。第二轮遗留 N 项（R-N1～R-N4）与文档标注项（S-02/03/04/06/08/10、M-03b/c、M-04、M-07b）维持原判，本轮未改动。

### 3. 第三轮复跑结果（离线）

| 命令 | 结果 | 数字 |
| --- | --- | --- |
| `cargo build --workspace --offline` | ✅ 0 error / 0 warning | 强制重编译后 grep `warning\|error` 为 0 |
| `cargo test --workspace --offline` | ✅ 全绿，0 failed | 单元 **core 12 / host 14 / middleware 22 / jni 0 / demo-server 0**，合计 **48**；Doc-tests **core 1 / host 1 / middleware 1 / jni 0**，合计 **3** |
| `cargo doc --workspace --no-deps --offline` | ✅ 0 warning / 0 error | grep 为空 |
| `cargo clippy --workspace --offline` | ⚠️ 28 条纯风格告警，0 error | host 10 / mw 11 / core 4 / jni 3，与第二轮一致 |

### 4. 第三轮判定

**B = 0，M = 0（新增）。** R-S1～R-S5 全部闭环，新代码未引入新缺陷；当前不存在阻塞级或应修级 Rust/JNI bug。唯一建议后续跟进项仍是遗留 M-04（401/403 与 Auth/Policy/ServerStart/Shutdown 审计接线），属已文档标注的增强项，非发布阻塞。
