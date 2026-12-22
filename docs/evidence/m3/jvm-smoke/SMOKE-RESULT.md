# M3 JVM 宿主冒烟 — 实测结果（2026-12-20）

## 结论：通过

- `JvmSmokeTest#jvmSmoke`：tests=1，failures=0，errors=0（见 `TEST-com.elegantgeek.egm.JvmSmokeTest.xml`）。
- `RegistryReflectionTest`：纯 JVM 反射分发回归，tests=11，failures=0，errors=0（见 `TEST-com.elegantgeek.egm.RegistryReflectionTest.xml`）。11 个用例：`scanAndInvoke`（参数名 `text/a/b` 非 `arg0/arg1` + echo/add 往返）、`rejectSuspendFunction`、`rejectVarargParameter`、`typeMismatchIsWrappedAsEgmException`、`builderValidationRejectsInvalidConfig`、`duplicateToolNameRejected`（重名工具拒绝）、`nullableAndOptionalParamsNotRequired`（可空/默认值参数不进 required）、`unknownToolThrowsEgmException`（未知工具名分支）、`booleanMismatchIsWrapped`、`listMismatchIsWrapped`、`mapMismatchIsWrapped`（Boolean/List/Map 类型不匹配包装，cause 透传）。

## 覆盖用例与证据

| # | 用例 | 请求/响应证据 | 断言结果 |
| --- | --- | --- | --- |
| 01 | `initialize`（`protocolVersion 2025-11-25`） | `01-initialize.request.json` / `01-initialize.response.{body,headers}` | 响应含 `serverInfo.name=egm-jvm-smoke`，回传 `mcp-session-id` |
| 02 | `tools/list` | `02-tools-list.*` | 列出 `smoke_echo / smoke_add / smoke_failing`，inputSchema 推导正确 |
| 03 | `tools/call smoke_echo`（`text=hello-egm`） | `03-call-echo.*` | `structuredContent.data.echo=hello-egm`，`isError=false` |
| 04 | `tools/call smoke_add`（`a=1,b=2`） | `04-call-add.*` | `data=3`，`isError=false` |
| 05 | `tools/call smoke_failing`（抛 `IllegalStateException("smoke-boom")`） | `05-call-failing.*` | L2 `INTERNAL` 信封，消息含 `smoke-boom`，`isError=true`；JNI 未 crash |
| 06 | `stop()` 后端口释放 | 测试内 `assertPortReleased` | 端口连接被拒（无独立落盘文件） |

## 联调过程中修复的问题（均在 M3 Android/JNI 边界内）

- JNI `exception_occurred()` 无异常时返回 null 引用，未判空被误判为挂起异常，导致成功回调被包装成 `kotlin tool exception`；已加 null 检查。
- 测试客户端 `Accept` 头需同时含 `application/json, text/event-stream`；`mcp-session-id` 头需大小写不敏感回传。
- Kotlin 反射分发捕获 `InvocationTargetException`，把宿主异常 cause 透传到 L2 信封。

## 运行命令

```bash
cd android
./gradlew :egm:testDebugUnitTest --tests com.elegantgeek.egm.JvmSmokeTest
```

host cdylib 由 `cargo build -p egm-jni` 产出至 `EGM/target/debug/libegm_jni.so`，单测经 `java.library.path` 加载。
