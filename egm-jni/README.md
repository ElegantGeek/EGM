# egm-jni

EGM 协议内核（`egm-core`）到 Android / host JVM 的 JNI 单桥。跨边界仅交换 UTF-8 JSON 字符串与
不透明 `jlong` 句柄，无 Kotlin / Java 对象跨边界泄漏。

## 导出符号（10 个）

`Java_com_elegantgeek_egm_EgmNative_{create, registerTool, registerResource, registerPrompt, notifyResourceUpdated, validateConfig, start, stop, status, destroy}`
（对应 Kotlin `com.elegantgeek.egm.EgmNative`）。

| 符号 | 入参 | 返回 | 语义 |
| --- | --- | --- | --- |
| `create` | `configJson: String`, `callback: EgmToolCallback` | `Long` 句柄（>0）；失败 0 | 解析配置、持有 JVM 全局引用，构造内核 builder。 |
| `registerTool` | `handle: Long`, `descriptorJson: String` | 无 | 登记宿主工具；须在 `start` 前调用。 |
| `registerResource` | `handle: Long`, `descriptorJson: String` | 无 | 登记静态资源；须在 `start` 前调用。 |
| `registerPrompt` | `handle: Long`, `descriptorJson: String` | 无 | 登记静态提示；须在 `start` 前调用。 |
| `notifyResourceUpdated` | `handle: Long`, `uri: String` | 无 | 运行期广播某资源已更新（`notifications/resources/updated`）；未运行 / stop 后 registry 已清空则抛异常。 |
| `validateConfig` | `configJson: String` | `String`（规范化摘要 JSON） | 唯一配置校验入口（Rust `EgmConfig::from_json_str` schema+validate）；非法抛 Java 异常，合法返回 `valid/network.addresses/bind/server` 摘要，供 Kotlin Builder/`EgmNetworks` 复用。 |
| `start` | `handle: Long` | 无 | 起专用 tokio runtime 线程，阻塞至监听就绪；空 `network.addresses` 合法：不监听、保持停止（`status().running=false`），不抛异常；失败抛异常并清理 runtime / 恢复 builder 以便重试。 |
| `stop` | `handle: Long` | 无 | 优雅关闭、等待线程退出、释放端口；清空注册表，销毁 native 句柄，stop 后可重新 start。 |
| `status` | `handle: Long` | `String`（JSON） | 运行态 JSON；含 `status:"running"`、`running:true`、`name`、`version`、`transport`、`scheme`、`addr`、`port`、`addrs`、`path`、`tools`、`toolCount`、`concurrentRequests`、`maxConcurrent`、`uptimeMs`、核心字段 + 可选扩展字段（`tasks`/`audit`/`metrics` 仅对应 feature 启用时出现）；不回显 token。未启动 / 未持有运行句柄时返回 `{"running":false,"registered":[...]}`。 |
| `destroy` | `handle: Long` | 无 | 先 stop，再释放句柄与全局引用；幂等，防 double-destroy。 |

## 描述符 JSON 格式

### 工具（`registerTool`）

```json
{
  "name": "note_add",
  "title": "写备忘",
  "description": "写一条备忘",
  "inputSchema": { "type": "object", "properties": { "text": { "type": "string" } }, "required": ["text"] },
  "outputSchema": { "type": "object" },
  "annotations": { "readOnlyHint": false, "destructiveHint": false, "idempotentHint": false, "openWorldHint": false },
  "meta": { "egm/taskSupport": "optional" }
}
```

`title` / `outputSchema` / `annotations` / `meta` 可缺省或为 `null`（缺省）；`outputSchema` 与 `meta` 非空时必须是 JSON 对象。

### 资源（`registerResource`）

```json
{
  "uri": "note://latest",
  "name": "latest",
  "title": "最近备忘",
  "description": "最近一条备忘",
  "mimeType": "text/plain",
  "content": "..."
}
```

`name` 缺省取 `uri`；`title` / `description` / `mimeType` 可缺省；`content` 为静态文本内容。

### 提示（`registerPrompt`）

```json
{
  "name": "note_draft",
  "title": "起草备忘",
  "description": "起草一条备忘",
  "arguments": [ { "name": "topic", "description": "主题", "required": true } ],
  "messages": [ { "role": "user", "text": "..." } ]
}
```

`arguments` / `messages` 可空（带参模板消息列表留空）。

## Kotlin 返回值到 `CallToolResult` 的映射

| Kotlin 返回值 | 映射结果 |
| --- | --- |
| `Map` | `CallToolResult::structured`（content JSON + structuredContent）。 |
| `String` | 文本成功结果。 |
| 其他标量 / 列表 | 文本成功结果。 |
| `Unit` / `null` | 空 content。 |
| Kotlin 异常 | `isError = true` 文本结果。 |

回调对象 `onToolCall(toolName, argsJson) -> String`：合法 JSON 透传；空串 → Null；非 JSON 文本 → `{text:...}`；对象 → structured；字符串 → 文本块；数组 / 数字 / 布尔 → 文本 JSON；null → 空 content。

## 线程与错误规则

- 工具回调在 tokio 工作线程触发；native 线程以 daemon 方式附着 JVM，退出自动 detach。
- Kotlin 侧抛出的异常被捕获（pending exception 清除）后转为错误结果，不允许 panic / Java 异常
  跨 FFI 逃逸。
- 所有 FFI 入口 `catch_unwind`；句柄经存活集合校验，野句柄 / 重复 destroy 直接忽略。

## 构建

```bash
# host（JVM 冒烟）
cargo build -p egm-jni

# Android（至少 arm64-v8a）
cargo ndk -t arm64-v8a --manifest-path egm-jni/Cargo.toml build --release

# 一键脚本（host + 交叉编译 + 归档 jniLibs）
../android/build-rust.sh
```

## Cargo features

默认 `enterprise`（含 `tls/jwt/rbac/rate-limit/audit/metrics/tasks/oauth`）；`--no-default-features` 可构建纯核心 JNI。
各 feature 透传给 `egm-core`。JNI 符号数量不随 feature 变化（始终 10 个）。

## 元数据

crate 同时产出 `cdylib`（`libegm_jni.so`，JNI 加载）与 `rlib`（宿主侧复用）。版本 `0.12.0`，
许可证 Apache-2.0；JVM 单测以 `android/egm` 测试与 `bash scripts/verify.sh` 实测为准。
