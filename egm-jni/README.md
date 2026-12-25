# egm-jni

EGM 协议内核（`egm-core`）到 Android / host JVM 的 JNI 单桥。跨边界仅交换 UTF-8 JSON 字符串与不透明 `jlong` 句柄。

## 导出符号

`Java_com_elegantgeek_egm_EgmNative_{create,registerTool,start,stop,status,destroy}`（对应 Kotlin `com.elegantgeek.egm.EgmNative`）。

| 符号 | 入参 | 返回 | 语义 |
| --- | --- | --- | --- |
| `create` | `configJson: String`, `callback: EgmToolCallback` | `Long` 句柄（>0）；失败 0 并抛 `RuntimeException` | 解析配置、持有 JVM 全局引用，构造内核 builder |
| `registerTool` | `handle: Long`, `descriptorJson: String` | 无 | 登记宿主工具；须在 `start` 前调用 |
| `start` | `handle: Long` | 无 | 起专用 tokio runtime 线程，阻塞至监听就绪；失败抛异常 |
| `stop` | `handle: Long` | 无 | 优雅关闭、等待线程退出、释放端口 |
| `status` | `handle: Long` | `String`（JSON） | 实际 addr/port/addrs（仅 IPv4 `ip:port`）/mode/path/running/tools 等；状态 JSON 不回显 token |
| `destroy` | `handle: Long` | 无 | 先 stop，再释放句柄与全局引用；幂等，防 double-destroy |

## 线程与错误规则

- 工具回调在 tokio 工作线程触发；native 线程以 daemon 方式附着 JVM，退出自动 detach。
- Kotlin 侧抛出的异常被捕获（pending exception 清除）转为 `Err(String)`，由内核包装为 L2 `INTERNAL` 信封；不允许 panic / Java 异常跨 FFI 逃逸。
- **CheckJNI 顺序**：拿到 pending 异常后先 `exception_clear()`，再调任何其他 JNI 方法（`call_method`/`GetObjectClass`/`getMessage`）；带 pending 调 JNI 在 debuggable 设备上直接 abort。`exception_describe()` 可在 clear 前调用。
- 所有 FFI 入口 `catch_unwind`；句柄经存活集合校验，野句柄 / 重复 destroy 直接忽略。
- 回调返回：合法 JSON 原样作为 data 载荷；空串 → `null`；非 JSON 文本包装为 `{"text": "..."}`。

## 构建

```bash
# host（JVM 冒烟）
cargo build -p egm-jni

# Android（至少 arm64-v8a；--release 位于 build 之后）
cargo ndk -t arm64-v8a --manifest-path egm-jni/Cargo.toml build --release
# 或一键脚本（host + 交叉编译 + 归档 jniLibs）
../android/build-rust.sh
```

## 元数据

`Cargo.toml` 已声明 `description / keywords / categories / license / readme`；crate 同时产出 `cdylib`（`libegm_jni.so`，JNI 加载）与 `rlib`（宿主侧复用）。版本 `0.3.0`（Apache-2.0，纯 IPv4 网络口径）；上层 JVM 单测 31 全绿（见 `android/egm/README.md`）。
