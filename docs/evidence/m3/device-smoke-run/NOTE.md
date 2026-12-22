# device-smoke-run — 修复前首轮真机运行（已作废，仅留缺陷证据）

被测包：修复前 `demo-debug.apk`（21:28 前后构建）。

## 暴露的两个 M3 边界缺陷

- **Bug ① 参数名退化**：`02-tools-list` 的 `demo_echo` 参数为 `arg0`、`demo_add` 为 `arg0/arg1`；
  `03-call-echo` / `04-call-add` 返回 `INVALID_ARGUMENT`，issues 路径 `/arg0`、`/arg1`（required field missing）。
  根因：参数名取 Java 反射 `p.name`，未开 `-java-parameters`。
- **Bug ② CheckJNI abort 断连**：`05-call-failing` 响应体 0 字节，headers `HTTP/1.1 -1`，
  `error: IncompleteRead(28 bytes read)`。根因：pending 异常未 clear 即调 JNI 方法，debuggable 设备 CheckJNI 直接 abort 杀进程。

修复后复测见 `../device-smoke-run3/`（5/5 通过）。
