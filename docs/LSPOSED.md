# EGM 接入两种场景：普通应用 vs LSPosed 模块

> 适用版本：EGM SDK **0.3.0**（Kotlin AAR `com.elegantgeek.egm:egm:0.3.0` + Rust crates 0.3.0）。0.3.0 为纯 IPv4 口径：loopback 仅 `127.0.0.1`，无 IPv6 监听。
> 相关文档：[`M3-ANDROID.md`](M3-ANDROID.md)（Android API）、[`SPEC.md`](SPEC.md)（协议与配置）、[`NETWORK-ACCESS.md`](NETWORK-ACCESS.md)（网络模式与 rmcp 调研）。

## 0. 一句话区分

| 场景 | EGM 运行在哪里 | 初始化入口 | 何时用 |
|---|---|---|---|
| **A. 普通应用直接接入** | 应用自己的进程（默认主进程，或你显式选择的单进程） | 应用的 `Application.onCreate` / `Service.onCreate` / `Activity` 后台线程 | 你自己写/改这个 App，能直接加依赖与代码 |
| **B. LSPosed 模块注入** | **目标应用的主进程**（`processName == targetPackage`） | 模块 `IXposedHookLoadPackage` → hook `Application.attach(Context)` 后，在目标进程后台线程调用 EGM | 你不能改目标应用，只能通过 LSPosed hook 把 MCP 服务注入进去 |

两条红线：

1. **LSPosed 模块的 EGM 绝不能运行在模块自身进程里**：模块进程没有目标应用的 `Context`、生命周期与运行时能力，工具代码拿不到目标应用环境（包信息、数据、SDK 单例、Activity 等），即使能启动也毫无意义。
2. **端口、token、URL、提示词模板、网络模式校验等固定逻辑由 SDK 生成**：宿主（普通应用或 LSPosed 模板）只调用 `EgmServer.Builder`、`EgmNetworks`、`EgmToken`、`EgmClientPrompt`、`EgmTargetProcess`，不要自己拼字符串或写死模板。

---

## 1. 场景 A：普通应用直接接入（推荐默认）

### 1.1 进程模型

```
┌──────────────────────── 你的 App 进程（默认唯一进程）────────────────────────┐
│ Application.onCreate() / Service.onCreate()                                 │
│   └─ EgmServer.Builder().apply { networkMode / addTool(...) }.build()       │
│        └─ 后台线程 start()  →  EgmServer（tokio 运行时 + HTTP 监听 + JNI）   │
│   └─ 工具持有类直接持有 Application / Context，回调在 tokio 工作线程执行     │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 1.2 生命周期

- **启动**：`start()` 阻塞，必须放后台线程 / 协程 `Dispatchers.IO`，完成后回主线程刷新 UI。
- **停止**：`stop()` 释放端口；`destroy()` 额外释放 native 句柄与 JNI 全局引用（进程退出前建议调用）。
- **随进程回收**：App 进程被系统杀死后 socket、线程、JNI 句柄随进程消失，无需额外清理。
- **进程拆分注意**：若 App 配置了多进程（`:remote`、`:push` 等），只在你要暴露 MCP 的那个进程启动一次；不要把同一个端口/服务在每个子进程都拉起。需要判断主进程可复用 `EgmTargetProcess.isMainProcessOf(packageName, processName)`（SDK 提供的纯判断，不依赖 Xposed）。

### 1.3 最小接入

```kotlin
val server = EgmServer.Builder().apply {
    name = "my-app-mcp"; version = "1.0.0"
    networkMode = EgmNetworkMode.Loopback          // 默认：仅 127.0.0.1（纯 IPv4）
    // token 留空 → SDK 启动时自动生成 egm_…；也支持显式 token
    addTool(MyTools(applicationContext))
}.build()

Thread {
    server.start()                                  // 阻塞，禁主线程
    runOnUiThread {
        // 展示：EgmToken.mask(server.bearerToken)（脱敏）；复制按钮写入剪贴板
        // 提示词：EgmClientPrompt.build(server)（固定模板全部由 SDK 生成）
    }
}.start()
```

### 1.4 用户拿配置的方式

- 状态栏只展示脱敏 token（`EgmToken.mask(...)`），提供「复制 Token」「复制 AI 配置提示词」两个用户主动操作。
- `EgmClientPrompt.build(server)` 会按当前模式（loopback / selected / all）生成纯文本提示词：
  - 固定头：`请帮我配置这个 MCP 服务（Streamable HTTP）：`
  - `Authorization: Bearer <token>`、`Accept: application/json, text/event-stream`
  - selected 列出每个实际绑定地址；all 先说明「已开启允许所有网卡接入」并列出当前所有本机 IP。
- 不要自行拼接 URL/端口/token/header 模板；如需脱离运行中 `EgmServer` 生成（例如设置页），用纯函数重载 `EgmClientPrompt.build(mode, addrs, port, path, token, currentIps)`。

---

## 2. 场景 B：LSPosed 模块注入目标应用主进程

### 2.1 进程模型

```
┌─ 模块自身进程（模块 App）──────────┐        ┌─ 目标应用主进程（processName == targetPackage）─┐
│ 模块设置 UI                        │ 配置   │ LSPosed 加载模块 dex，调用 handleLoadPackage    │
│  EgmToken.generate() ──────────────┼───────▶│   ├─ packageName 过滤                          │
│  EgmNetworks.list() / 勾选 IP      │ XShared│   ├─ processName 必须是主进程                  │
│  EgmClientPrompt.build(纯函数)     │ Prefs  │   ├─ hook Application.attach(Context)           │
│  ✗ 不在这里启动 EgmServer          │        │   │    └─ 后台线程 holder.start(...)           │
└────────────────────────────────────┘        │   └─ EgmServer 持有目标 App Context 的工具      │
                                               │ 目标进程死亡 → socket/线程/JNI 随进程回收        │
                                               └─────────────────────────────────────────────────┘
```

要点：

- LSPosed 会把模块代码**注入到目标应用进程**里执行；`handleLoadPackage` 在目标进程内被调用。
- 判断进程作用域：`lpparam.packageName == 目标包名` 且 `EgmTargetProcess.isMainProcessOf(targetPackage, lpparam.processName)`。
  - 主进程名默认等于包名（如 `com.example.targetapp`）；`:remote`、`:push`、`:webview` 等子进程跳过。
  - 每个进程 `handleLoadPackage` 都可能触发一次；子进程也启动会导致重复服务/端口冲突/拿错环境。
- 模块自身进程（模块 UI/设置页）**不要**启动 `EgmServer`：它没有目标应用的 Context、Application 生命周期与运行时能力。

### 2.2 初始化位置

推荐 hook `android.app.Application#attach(Context)` 的 `afterHookedMethod`：

- 此时目标应用 `Application` 已创建、`applicationContext` 可用，早于绝大多数 Activity/Service 逻辑；
- 在回调里取 `app.applicationContext`，交给 `EgmTargetProcess.Holder.start(targetPackage, lpparam.processName, builder)`；
- `start()` 会阻塞（绑定端口 + 启动 tokio 运行时），**必须放到后台线程**（模板中为 `egm-lsposed-start` 线程）；
- 工具持有类构造时注入目标应用 `Context`/`Application`，工具回调即运行在目标应用进程内，可访问目标应用环境。

完整可复制模板见 [`examples/lsposed/EgmLsposedEntry.kt`](../examples/lsposed/EgmLsposedEntry.kt) 与 [`examples/lsposed/README.md`](../examples/lsposed/README.md)。

```kotlin
if (lpparam.packageName != TARGET_PACKAGE) return
if (!EgmTargetProcess.isMainProcessOf(TARGET_PACKAGE, lpparam.processName)) return
XposedHelpers.findAndHookMethod(Application::class.java, "attach", Context::class.java,
    object : XC_MethodHook() {
        override fun afterHookedMethod(param: MethodHookParam) {
            val app = param.thisObject as? Application ?: return
            val ctx = app.applicationContext ?: app
            Thread {
                runCatching { holder.start(TARGET_PACKAGE, lpparam.processName, buildBuilder(ctx)) }
            }.start()
        }
    })
```

### 2.3 生命周期与防重复

- **防重复启动**：`EgmTargetProcess.Holder` 内部单例 + `@Synchronized`，重复 hook/重复回调返回已有实例，不会重复绑端口。
- **进程死亡回收**：Android 杀目标进程后，`EgmServer` 的 listener、tokio 线程、JNI 句柄随进程销毁；不要依赖 `Application.onTerminate`（真机不会调用）。
- **主动停止**：模块配置切换、用户关闭开关或 hook 卸载时调用 `holder.stop()`（内部 `destroy()`，幂等）；需在后台线程调用。
- **目标应用后台冻结/被杀**：EGM 不提供保活；目标应用被系统冻结或回收时服务随之不可用，重新拉起目标应用后由 hook 再次启动。
- **不要重复初始化**：同一目标主进程只调用一次 `holder.start`；`holder.get()` 可查询当前实例。

### 2.4 Token 与提示词（跨进程）

LSPosed 场景下，服务跑在目标应用主进程，模块 UI 在自己的进程，需要把「用户已知的 token + 固定端口 + 勾选 IP」约定好：

1. **推荐：用户配置固定 token + 固定端口**
   - 模块 UI 调 `EgmToken.generate()` 生成 `egm_…`，展示脱敏值并提供「复制 Token」；写入模块私有配置（`XSharedPreferences`），目标进程 `EgmServer.Builder.token = ...` 读取同一个值。
   - 端口设固定值（如 `39293`；`port=0` 时实际端口只有目标进程知道）；`selected_ips` 也从模块配置读取。
   - 模块 UI 无需连接目标进程，直接用纯函数 `EgmClientPrompt.build(mode, addrs, port, path, token)` 生成提示词并复制（模板与 URL 拼接都在 SDK 内）。
2. **不推荐：token 留空自动生成**。SDK 会在目标进程启动时生成 `egm_…`，但模块 UI 拿不到（除非目标进程写模块私有文件回传，属于宿主自建通道，SDK 不内置）。
3. **禁止**：把 token 硬编码进模块源码、打印到 logcat/XposedBridge 日志、写入全局可读文件或证据文件；提示词只在用户点击复制时写入剪贴板。

### 2.5 网络模式与安全

- 默认 `EgmNetworkMode.Loopback`（仅本机回环 `127.0.0.1`，纯 IPv4，最安全）。目标应用内可通过 `adb forward tcp:<本地端口> tcp:39293` 后从电脑访问 `127.0.0.1`。
- 需要局域网接入时用 `EgmNetworkMode.Selected(ips)`（模块 UI 用 `EgmNetworks.list()` 枚举并让用户勾选 IPv4，只监听勾选 IPv4 + 回环）。
- `EgmNetworkMode.All` 必须显式开启（仅绑 `0.0.0.0`，纯 IPv4），并在模块 UI/文档明确风险提示；服务端仍强制 Bearer token。
- Host/Origin：`loopback`/`selected` 模式的 Host 白名单由实际绑定 IP 推导（DNS-rebinding 防护，在鉴权前生效）；`all` 模式显式关闭 Host 白名单，建议同时配置 Origin 白名单并仅信可信网络。
- LSPosed 与加固/反调试应用可能冲突，属宿主环境限制，不在 SDK 能力范围。

### 2.6 限制与未实测声明

- 本轮（0.3.0）**未在真机 LSPosed 环境执行注入实测**；`EgmTargetProcess` 的进程判断与防重复逻辑有 JVM 单测覆盖，模板需在你的模块工程内按实际目标应用验证。0.3.0 IPv4-only loopback / selected / all 真机连通性同样未在真机复测。
- `examples/lsposed/EgmLsposedEntry.kt` 依赖 Xposed API（`compileOnly("de.robv.android.xposed:api:82")`），不随 AAR 编译发布，仅作模板参考。
- 目标应用被注入后其自身稳定性、风控与合规风险由使用者自行评估。

---

## 3. 选择判断速查

| 问题 | 答案 |
|---|---|
| 我能改目标 App 源码/依赖吗？ | 能 → 场景 A；不能，但可用 LSPosed → 场景 B |
| 我是普通 App，只想给 AI 客户端提供 MCP 工具？ | 场景 A，直接在应用内 `EgmServer` + `@EgmTool` |
| 我是 LSPosed 模块，hook 目标应用？ | 场景 B，`handleLoadPackage` → 主进程过滤 → `Application.attach` hook → 后台线程 `EgmTargetProcess.Holder.start` |
| 模块自己的 UI 要显示 token / 复制提示词？ | 用 `EgmToken.generate()/mask()` + `EgmClientPrompt.build(...)` 纯函数；不要在模块进程启动 server |
| 想让手机局域网别的设备连？ | `Selected` 勾选网卡 IP（推荐）或显式 `All`（风险提示）；始终强制 Bearer token |