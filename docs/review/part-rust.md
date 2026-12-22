# EGM v0.1.0 独立复核 · Rust 四个 crate 代码审计

> 复核日期：2026-12-20。方式：只读静态审计 + 离线复跑（`cargo build/test/doc/clippy --workspace --offline`），未改任何源码/文档/Cargo.toml，未跑 adb、未碰手机。
> 范围：`egm-core/src/*`、`egm-middleware/src/*`、`egm-host/src/*`、`egm-jni/src/lib.rs`、四 crate `Cargo.toml`/`README.md`、根 `Cargo.toml`；参考 `docs/CORE-API.md`、`docs/MIDDLEWARE-HOST.md`、`docs/INTERFACES.md`。
> 分级：**B 阻塞**（发布前必须处理）/ **M 应修**（建议本轮修）/ **S 建议**（可选优化）/ **N 备注**（已核对或观察项）。
> 「可否小改」：指不破坏既有公共签名与证据链路的前提下，局部小补丁是否安全。

## 0. 复跑结果（离线，workspace = core / middleware / host / jni / demo-server）

| 命令 | 结果 |
| --- | --- |
| `cargo build --workspace --offline` | ✅ 0 error，**0 warning**（`Finished dev profile ... in 5.14s`） |
| `cargo test --workspace --offline` | ✅ 全绿：egm-core 7、egm-host 14、egm-middleware 22、egm-jni 0、demo-server 0；Doc-tests：core 1 / host 1 / middleware 1 / jni 0；0 failed |
| `cargo doc --workspace --no-deps --offline` | ✅ 0 warning（强制重编译后 grep `warning|error` 为空） |
| `cargo clippy --workspace --offline` | ⚠️ 34 条 lint：egm-host 10、egm-middleware 11、egm-core 4、egm-jni 9；无 error，全部为风格/可化简类（详见 S-07） |

工具链：cargo 1.100.1 / rustc 1.100.1，edition 2024，resolver 2。

---

## B 阻塞

### B-01 | JNI 句柄表 TOCTOU：并发 destroy 与取句柄之间存在 use-after-free 窗口

- **位置**：`egm-jni/src/lib.rs:43-57`（`inst_from_handle`）对照 `egm-jni/src/lib.rs:446-473`（`destroy`）
- **问题**：存活集合 `LIVE` 仅在「查表」与「移除」两个动作内持锁；`Arc::increment_strong_count` / `Arc::from_raw` 在锁外执行。若线程 A 在 `inst_from_handle` 查到句柄后、`increment_strong_count` 之前被切走，线程 B 进入 `destroy` 移除句柄、`Arc::from_raw` 取回唯一所有权并 drop 释放内存，线程 A 随后对已释放指针做 `increment_strong_count`/`from_raw` → 释放后重用（UB/UAF）。
- **证据**：
  ```rust
  // inst_from_handle (lib.rs:47-56)
  let live = LIVE.lock().map_err(|_| ...)?;
  if !live.contains(&handle) { return Err("unknown handle".into()); }
  let ptr = handle as *const Instance;
  // ← 锁已释放；destroy 可在此期间回收并 drop
  unsafe { Arc::increment_strong_count(ptr) };
  Ok(unsafe { Arc::from_raw(ptr) })
  ```
  ```rust
  // destroy (lib.rs:451-468)
  let mut live = match LIVE.lock() { Ok(l) => l, Err(_) => return };
  if !live.remove(&handle) { return; }
  ...
  let inst = unsafe { Arc::from_raw(ptr) };   // 取回 create 时落入的唯一所有权
  ```
- **建议修法**：句柄表改为全局 `Mutex<HashMap<jlong, Arc<Instance>>>`，查表即在锁内 `Arc::clone()` 出实例并释放锁；`destroy` 在同一锁内 `remove` 并 drop 被移出的 `Arc`。消除「指针裸值 + 计数」模式，强计数与存活集合在同一临界区。
- **可否小改**：可小改（内部实现重构，JNI 导出签名不变）；属 FFI 安全项，建议发布前闭环。

---

## M 应修

### M-01 | JNI 本地引用（local ref）未释放：常驻 daemon 工作线程上引用表单调增长

- **位置**：`egm-jni/src/lib.rs:126-127`（`name_j`/`args_j`）、`egm-jni/src/lib.rs:149-156`（`ret_obj`/`ret_str`）
- **问题**：`call_kotlin` 在 tokio 常驻工作线程上 `attach_current_thread_as_daemon()`，每次回调新建 2 个入参 `JString` + 1 个返回对象本地引用；jni 0.21 的 `JString`/`JObject` 析构不删 local ref，线程不 detach，引用表会随回调次数累积，长服务存在 local ref 表溢出风险。
- **证据**：`env.new_string(name)` / `env.new_string(args_str)` / `ret.l()` 所得引用在函数返回后无 `delete_local_ref`；线程为 daemon 附着、跨多次回调复用。
- **建议修法**：回调体包一层 `env.with_local_frame(8, ...)`，或在作用域结束前对三个引用显式 `delete_local_ref`；返回串先拷成 Rust `String` 再释放引用。
- **可否小改**：可小改（`call_kotlin` 内部，不改导出契约）。

### M-02 | JNI `create` 失败路径泄漏全局引用

- **位置**：`egm-jni/src/lib.rs:164-185`（`create_impl`）
- **问题**：先 `new_global_ref(&callback)` 拿到 `cb`，之后 `EgmServerBuilder::from_config_json` 失败时直接 `Err` 返回；`cb` 没有任何 drop 路径（`InstanceInner` 未构造，无人释放该 GlobalRef），每次配置非法都会泄漏一个全局引用。
- **证据**：`let cb = env.new_global_ref(&callback)?;`（169）→ `let builder = EgmServerBuilder::from_config_json(&config_str)?;`（170），`?` 提前返回时 `cb` 离作用域但 GlobalRef 不自动释放。
- **建议修法**：先构造 builder 成功再 `new_global_ref`；或在 `Err` 路径显式 `env.delete_global_ref(&cb)`。
- **可否小改**：可小改（调整语句顺序 + 错误分支清理）。

### M-03 | 配置字段已解析但未接线：`audit.enabled`、`idle_timeout_ms`、`shutdown_timeout_ms`、`Transport::Worker`

- **位置**：`egm-core/src/config.rs:76-99`、`egm-core/src/config.rs:290-310`、`egm-core/src/config.rs:233-239`；消费侧 `egm-core/src/server.rs:124-129`、`egm-core/src/handler.rs`
- **问题**：
  1. `audit.enabled` 解析后无任何读取点——审计无论开关都照常记录；
  2. `session.idle_timeout_ms` / `shutdown_timeout_ms` 解析后未传给 `LocalSessionManager` / 优雅关闭逻辑；
  3. `Transport::Worker` 可被 JSON 解析、`as_str()` 可输出，但没有任何 serve 路径使用它（实际只接 stdio / HTTP）。
- **证据**：`grep audit.enabled|idle_timeout|shutdown_timeout` 在 `egm-core/src`、`egm-host/src` 除 `config.rs` 定义外无消费点；`Transport::Worker` 仅出现在 `config.rs:14/22/236`。
- **建议修法**：要么在装配侧接线（开关审计写入、把超时传入会话管理器/关闭流程、补 worker 传输或暂从配置/文档摘除），要么在 SPEC/文档中标注「本版本未生效」。
- **可否小改**：部分可小改；未生效项先改文档标注，接线属中等改动。

### M-04 | 鉴权/策略拒绝不落审计；`AuditEventKind::Policy/Auth/ServerStart/Shutdown` 生产路径零发射

- **位置**：`egm-core/src/layers.rs:41-64`（auth）、`egm-core/src/layers.rs:67-81`（policy）；枚举 `egm-host/src/audit.rs:43-59`
- **问题**：401/403 拒绝路径只回响应、不写审计；`AuditEventKind::Policy`、`Auth`、`ServerStart`、`Shutdown` 在生产代码中没有 `record(...)` 调用点（仅测试与 `as_str` 匹配出现）。被拒请求无追溯记录，枚举值形同预留。
- **证据**：`grep "AuditEventKind::" egm-core/src egm-host/src` 生产调用仅 `ToolCall / Protocol / Other / Auth(测试)`；layers 两个拒绝分支内无 `audit.record`。
- **建议修法**：在 auth/policy 拒绝分支挂审计句柄（记录 `Auth`/`Policy`，脱敏后入 detail）；服务启动/关闭补 `ServerStart`/`Shutdown` 记录，或收缩枚举到已用变体。
- **可否小改**：可小改（layers 注入审计句柄，不改协议信封）。

### M-05 | 文档与源码签名/语义漂移（INTERFACES / MIDDLEWARE-HOST / CORE-API / README）

- **位置与证据**：
  1. `docs/INTERFACES.md:325-328`：`RunningServer::addr() -> SocketAddr`、`shutdown(self) -> Result<()>`；`docs/INTERFACES.md:332`：`EgmServer::start_http(&self)`。**源码**：`egm-core/src/server.rs:248-255` `addr() -> String`、`server.rs:263` `shutdown(&mut self)`、`server.rs:187` `start_http(self)`。三处签名不一致。
  2. `docs/INTERFACES.md:140-143`、`docs/MIDDLEWARE-HOST.md:216-219`、`egm-middleware/README.md`：`version_mismatch_envelope(current, expected)` 两参、severity=`warning`。**源码**：`egm-middleware/src/optimistic.rs:38-42` 三参 `(current, _expected, tool)`、`optimistic.rs:57` `Severity::Fatal`；demo 调用 `examples/egm-demo-server/src/main.rs:85` 已是三参。文档滞后于代码。
  3. `docs/CORE-API.md:156` 列 `Issue::new(path, code, message)`、`CORE-API.md:155` 列 `ErrorObject::with_diagnostics(...)`，源码均无此构造方法（`egm-middleware/src/envelope.rs:43-132`）。
  4. `docs/CORE-API.md:187` 写 `AuditStore::tail(limit) -> Vec<Value>`；**源码** `egm-host/src/audit.rs:180` 返回 `Vec<AuditEntry>`（`Vec<Value>` 的是 core 兼容壳 `egm-core/src/audit.rs:48`）。
  5. `docs/INTERFACES.md:208`、`docs/MIDDLEWARE-HOST.md:309-310`：Origin 缺失即拒绝；**源码** `egm-host/src/policy.rs:63` `None => Ok(())`（非浏览器客户端无 Origin 放行），与文档相反。
- **建议修法**：以源码为准回改三处文档/README；契约漂移项在 INTERFACES「偏差」节登记，避免接入方按旧签名编码。
- **可否小改**：可小改（纯文档修正）。

### M-06 | 依赖冗余：egm-core 直挂 4 个未使用依赖；egm-jni 挂未使用的 anyhow

- **位置**：`egm-core/Cargo.toml:22-25`（`base64 / sha2 / subtle / uuid`）、`egm-jni/Cargo.toml:20`（`anyhow`）
- **问题**：
  - `egm-core/src/**` 无 `base64 / sha2 / subtle / uuid` 任何引用（grep 0 命中）；这些能力实际由 `egm-host`/`egm-middleware` 自持，core 仅做 re-export，不需要直挂。
  - `egm-jni/src/lib.rs` 未引用 `anyhow`（错误一律 `String`）。
- **证据**：`grep -nE "^use (base64|sha2|subtle|uuid)" egm-core/src/` 空；`grep anyhow egm-jni/src/lib.rs` 空。
- **建议修法**：从 core/jni 清单移除未用直挂依赖；保持 host/middleware 现有依赖不变。
- **可否小改**：可小改（删依赖行，构建离线可复核）。

### M-07 | 配置/路径侧缺少边界校验：绑定地址、持久化路径、IPv6 解析

- **位置**：`egm-core/src/config.rs:413-416`（`into_egm_config`）、`egm-core/src/config.rs:295-297`（persistPath）、`egm-host/src/audit.rs:248-263`、`egm-host/src/token.rs:190-199`
- **问题**：
  1. `bind_addr.rsplit_once(':')` 对裸 IPv6（无方括号）会把整串当 host、端口解析失败回落 0；
  2. `persistPath`/token `save` 路径直接落盘，未做父目录越界/可写性预检（当前信任本地配置，风险有限，但服务一旦被远程配置驱动即成为路径写入面）；
  3. 审计持久化每条记录 `OpenOptions::open(...append)` 一次，无缓冲/批量落盘，高频写入下 syscall 开销大；`persist(...).ok()` 吞掉所有 IO 错误，落盘失败无感知。
- **建议修法**：绑定地址解析走 `SocketAddr::from_str` 兜底；路径在启动期做规范化与目录创建校验；持久化加行缓冲或 `flush` 周期，并把落盘错误回传/计数告警。
- **可否小改**：解析部分可小改；缓冲/错误上报属中等改动。

---

## S 建议

### S-01 | 非 JNI crate 未声明 `#![forbid(unsafe_code)]`

- **位置**：`egm-core/src/lib.rs`、`egm-middleware/src/lib.rs`、`egm-host/src/lib.rs`
- **问题**：全仓 grep 确认 unsafe 仅出现在 `egm-jni`，但三个库 crate 未加 `#![forbid(unsafe_code)]` 兜底，后续改动易把 unsafe 引入纯库侧。
- **证据**：grep `unsafe` 命中除 jni 导出符号外无其它；jni 侧用 `#[unsafe(no_mangle)]` + `unsafe extern "system"`。
- **建议修法**：core/mw/host 根模块加 `#![forbid(unsafe_code)]`；jni 保持开放。
- **可否小改**：可小改（一行属性）。

### S-02 | 公共 rustdoc 覆盖不全，未开 `missing_docs` 告警

- **位置**：`egm-core/src/registry.rs:109-213`（`new / tool_names / get_tool / tools_snapshot / register_*` 等多个 pub 方法无文档）；`egm-middleware/src/`、`egm-host/src/` 部分 pub 方法仅行内注释
- **问题**：未设置 `#![warn(missing_docs)]`；注册表多数 pub 方法、若干公共类型方法缺 rustdoc，`cargo doc` 不报错但接入方无参照。
- **建议修法**：对对外稳定面补一句话文档；或在 CI 开 `missing_docs`（先把内部/兼容项 `#[doc(hidden)]` 归类）。
- **可否小改**：可小改。

### S-03 | 请求体/参数大小未在 SDK 层设限

- **位置**：`egm-core/src/server.rs:217-221`（router 装配）、`egm-core/src/layers.rs`
- **问题**：未见应用层请求体/参数 JSON 大小上限（rmcp/axum 默认值未显式收紧）；超大 arguments 可直接进入 schema 校验与回调。
- **建议修法**：在 HTTP 层加 body 大小上限中间件或配置项，超限回 413/`INVALID_ARGUMENT`。
- **可否小改**：可小改（加一层 + 配置默认值）。

### S-04 | 脱敏为键名子串匹配，值级密钥与误伤面并存

- **位置**：`egm-host/src/audit.rs:218-246`（`redact_json`）
- **问题**：
  - 键名含 `token/secret/password/authorization/bearer` 即打码；`tokenizer`、`secretary` 等无关键会被误伤；
  - 明文密钥出现在字符串值内（如 `{"note": "Bearer abc..."}`）不会被脱敏；
  - 超长串截断到 256 码点 + 省略号，未对二进制/控制字符做清理。
- **建议修法**：键名匹配改为词边界/精确集合；文档明确「值内密钥不入审计」的约束；必要时增加值级敏感模式扫描。
- **可否小改**：可小改。

### S-05 | `EgmServerBuilder::new` 静默丢弃 `description` 入参

- **位置**：`egm-core/src/server.rs:38-48`
- **问题**：`description` 形参 `let _ = description;` 直接丢弃，调用方传了服务描述却不进入配置/元信息，API 有误导性。
- **证据**：`server.rs:39 let _ = description;`。
- **建议修法**：把 `description` 写入 `config.instructions`（或显式标注该参数已废弃并保留兼容）。
- **可否小改**：可小改。

### S-06 | 处理器内嵌演示专用分支 `demo_confirm_write`

- **位置**：`egm-core/src/handler.rs:302-321`
- **问题**：SDK 内核硬编码工具名 `demo_confirm_write` 的 MRTR 确认分支；属演示逻辑混入协议内核，产品态应可配置或下沉到 demo-server。
- **建议修法**：把该分支移到 demo 回调内，或经注册表元数据声明「需确认工具」清单。
- **可否小改**：中等（涉及回调约定）。

### S-07 | Clippy 34 条风格告警（可批量 `clippy --fix`）

- **位置**：汇总（`cargo clippy --workspace --offline`）
- **证据**：
  - egm-host 10：`audit.rs:100/208/252` 可合并 if、`audit.rs:186` 有 `len` 无 `is_empty`、`concurrency.rs:23` `Result<_, ()>`、`token.rs:135/137/146/151/193` 可合并 if；
  - egm-middleware 11：`schema.rs:88/146/155/164/175/176/186/187/411` 可合并 if、`schema.rs:250/281` `let...else` 可改 `?`；
  - egm-core 4：`handler.rs:94` `Option<SocketAddr>` 误用 clone（Copy）、`handler.rs:264` 可合并 if、`registry.rs:118` enumerate 丢弃下标、`registry.rs:119` 可改 `matches!`；
  - egm-jni 9：`lib.rs:308/313/414` 可合并 if；**6 个 unsafe 导出函数缺 `# Safety` 段**（`lib.rs:351/376/390/408/423/441`，`clippy::missing_safety_doc`）。
- **建议修法**：跑 `cargo clippy --fix --workspace --offline` 处理可自动项；6 个 JNI 导出函数补 `# Safety` 段（句柄有效性、全局引用、attach 线程契约）。
- **可否小改**：可小改。

### S-08 | 依赖版本/路径双写约定不统一

- **位置**：根 `Cargo.toml:16-21`（workspace 依赖）vs 各 crate 清单
- **问题**：`rmcp/serde/serde_json/tokio/anyhow` 走 `workspace = true`；`axum/base64/sha2/subtle/uuid/chrono/jni` 直接写版本号；core 内 path 依赖又同时写 `path = ..., version = "0.1.0"`（`egm-core/Cargo.toml:28-29`）。约定混用。
- **建议修法**：把跨 crate 共用依赖上提 workspace 依赖统一 pin；path+version 双写保留其一即可。
- **可否小改**：可小改。

### S-09 | 端口探测递增在 u16 上饱和回绕

- **位置**：`egm-host/src/port.rs:39-48`
- **问题**：`preferred_port.saturating_add(i)` 在接近 65535 时饱和到 65535，后续尝试同端口；`pick_free_port` 探测后释放存在极小竞态（TOCTOU 端口复用）。
- **建议修法**：递增前判断上界，超界即返回 `AddrInUse`；文档说明探测-绑定竞态。
- **可否小改**：可小改。

### S-10 | `TokenVault::generate()` 熵源兜底偏弱

- **位置**：`egm-host/src/token.rs:81-93`
- **问题**：`/dev/urandom` 读取失败时退化为「系统时间 + SHA-256」兜底，熵不可预测性不足；文档 `MIDDLEWARE-HOST.md:387-388` 已注明该退化。
- **建议修法**：兜底失败应返回错误或显 panic（启动期可接受），不要静默产出弱随机令牌；Android 侧可对接 `SecureRandom`。
- **可否小改**：中等（改 `generate` 返回 `Result` 涉及签名）。

---

## N 备注 / 已核对项

- **N-01 构建与测试**：`cargo build/test/doc --workspace --offline` 全绿，0 error 0 warning；测试计数与 `docs/MIDDLEWARE-HOST.md:448-451` 自述（middleware 22 / host 14）一致；core 7、jni 0、demo 0。
- **N-02 unsafe 范围**：除 `egm-jni` 6 个 `unsafe extern "system"` 导出 + 句柄表 3 处裸指针操作（`lib.rs:55-56/112/468`）外，core/mw/host 源码无 `unsafe`。
- **N-03 JNI 句柄防护已具备的部分**：句柄 0/未知句柄返回错误（`lib.rs:44-50`）；double-destroy 由 `LIVE.remove` 幂等拦截（`lib.rs:455-457`）；pending 异常顺序正确——`exception_describe` 在 clear 前、`exception_clear` 后再 `call_method` 取 toString（`lib.rs:78-92`）；回调返回 null 已判空（`lib.rs:150-152`）；线程以 daemon 附着、退出自动 detach（`lib.rs:114-116`）；导出符号名与 `INTERFACES.md §4` 一致（create/registerTool/start/stop/status/destroy）。
- **N-04 鉴权与默认值**：默认绑定 `127.0.0.1`（`config.rs:181`）；`allow_anonymous` 默认 `false`（`config.rs:44`）；令牌只存 SHA-256 摘要、`verify` 走 `subtle::ConstantTimeEq::ct_eq` 常量时间比对（`token.rs:126-159`）；静态令牌明文同样走 `ct_eq`（`token.rs:127-129`）。
- **N-05 中间件/宿主薄转发**：`egm-core/src/host.rs:9` 与 `egm-core/src/middleware.rs:9` 确为 `pub use egm_host::*` / `pub use egm_middleware::*` 纯转发，未残留重复实现；core 顶层显式 re-export 清单与 glob 之间未见同名冲突（host 导出 `TokenRecord/AuditEntry/bind_http_listener/now_ms/pick_free_port` 未上提顶层，仅经 `egm_core::host::` 可达，内部辅助函数随公共模块外泄）。
- **N-06 并发闸口生效**：`ConcurrencyGate` 基于 `tokio::Semaphore`，`try_acquire` 超限回 503/`10003`（`concurrency.rs:23-28`、`layers.rs:89-105`）；许可跨 `next.run(request).await` 持有，返回后释放。
- **N-07 路径/Origin 策略默认**：路径白名单默认 `["/mcp"]`（`policy.rs:15`）；Origin 白名单默认空 = 不校验（`policy.rs:64`），与本地回环绑定搭配属宽松但可接受；HTTP 层同时把 `allowed_origins` 传给 `StreamableHttpServerConfig::with_allowed_origins`（`server.rs:198`）。
- **N-08 锁中毒**：core/host 各 `Mutex::lock()` 以 `expect("...poisoned")` 或 `.unwrap()` 收尾（如 `handler.rs:89/94/304/492/525/552/567/623`、`registry.rs` 全量、`audit.rs:162/181/187/199`、`token.rs:107/116/133/168/178`）。Rust 锁中毒仅在持锁线程 panic 后发生；当前回调错误均经 `Result` 传递，请求路径无 panic 预期，但中毒后会在请求线程二次 panic——如需硬约束可改为中毒后取快照/降级返回错误。
- **N-09 索引切片**：生产代码未见越界切片；`items[start..end]`（`pagination.rs:171`）已先 `start = offset.min(len)`、`end = (start+limit).min(len)`，边界安全；测试内 `tail[0]/tail[2]` 等下标在断言上下文。
- **N-10 时间运算**：`now_ms()`/`now_iso()` 均对 `SystemTime` 回退做了 `unwrap_or(0)` 兜底（`token.rs:46-51`、`port.rs:8-13`、`audit.rs:88-90`）；`Duration` 仅用于 JNI 就绪轮询 250×20ms（`lib.rs:285-293`），无溢出风险。
- **N-11 文档示例可运行**：core/mw/host 三 crate 的 lib.rs doctest 全部通过（`cargo test` Doc-tests 3 passed）；core `lib.rs:9` 示例标 `no_run`；`examples/rust-embed.rs` 可编译，与 README 指引一致。
- **N-12 工作区边界**：`interop/egm-client` 显式空 `[workspace]` 不并入根 workspace（其 `Cargo.toml` 注明）；根 workspace members 为 core/mw/host/jni/demo-server，与根 `Cargo.toml:3-9` 一致。
- **N-13 配置解析健壮性**：`from_json_str` 未知字段忽略、数值越界回落（`get_u16` try_from 失败丢弃、`ringSize/limit` 等 u64→usize/u32 截断）；JSON 非法由 `serde_json::from_str` 报错返回 `anyhow::Result`，无 panic。
- **N-14 未覆盖项说明**：本次未跑 Android 交叉编译（`cargo ndk`）、未做运行期 JNI 压测/线程并发注入；B-01 的竞态判定基于静态代码路径，建议补一个「并发 destroy + 回调/状态查询」的 host 侧测试再定稿。
