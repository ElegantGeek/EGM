# egm-jni

EGM 协议内核（`egm-core`）到 Android / host JVM 的 JNI 单桥。跨边界仅交换 UTF-8 JSON 字符串与
不透明 `jlong` 句柄，无 Kotlin / Java 对象跨边界泄漏。

## 导出符号

`Java_com_elegantgeek_egm_EgmNative_{create, registerTool, start, stop, status, destroy}`
（对应 Kotlin `com.elegantgeek.egm.EgmNative`）。

| 符号 | 入参 | 返回 | 语义 |
| --- | --- | --- | --- |
| `create` | `configJson: String`, `callback: EgmToolCallback` | `Long` 句柄（>0）；失败 0 并抛 `RuntimeException` | 解析配置、持有 JVM 全局引用，构造内核 builder。 |
| `registerTool` | `handle: Long`, `descriptorJson: String` | 无 | 登记宿主工具；须在 `start` 前调用。 |
| `start` | `handle: Long` | 无 | 起专用 tokio runtime 线程，阻塞至监听就绪；失败抛异常并清理 runtime / 恢复 builder 以便重试。 |
| `stop` | `handle: Long` | 无 | 优雅关闭、等待线程退出、释放端口。 |
| `status` | `handle: Long` | `String`（JSON） | 运行态 JSON 字段契约：`status:"running"`、`running:true`、`name`、`version`、`transport`、`addr`、`port`、`addrs`、`path`、`tools`、`toolCount`、`concurrentRequests`、`maxConcurrent`、`uptimeMs`、`capabilities`；不含遗留 `endpoint`、不输出 `mode`，不回显 token。未启动/未持有运行句柄时返回 `{"running":false,"registered":[...]}`。 |
| `destroy` | `handle: Long` | 无 | 先 stop，再释放句柄与全局引用；幂等，防 double-destroy。 |

## Kotlin 返回值到 `CallToolResult` 的映射

| Kotlin 返回值 | 映射结果 |
| --- | --- |
| `Map` | `CallToolResult::structured`（content JSON + structuredContent）。 |
| `String` | 文本成功结果。 |
| 其他标量 / 列表 | 文本成功结果。 |
| `Unit` / `null` | 空 content。 |
| Kotlin 异常 | `isError = true` 文本结果。 |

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

## 元数据

crate 同时产出 `cdylib`（`libegm_jni.so`，JNI 加载）与 `rlib`（宿主侧复用）。版本 `0.8.0`，
许可证 Apache-2.0；JVM 单测以 `android/egm` 测试与 `bash scripts/verify.sh` 实测为准。
