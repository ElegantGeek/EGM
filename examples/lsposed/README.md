# EGM LSPosed 接入示例（模板）

> 完整进程模型、生命周期、Token 安全与限制说明见 [`docs/LSPOSED.md`](../../docs/LSPOSED.md)。
> 本目录是**模块工程模板**，不参与 EGM SDK 自身编译；复制 `EgmLsposedEntry.kt` 到你的 LSPosed 模块工程后按注释调整。

## 结论先看

- **普通应用**：直接把 EGM SDK 嵌入应用自身进程（`EgmServer.Builder().build().start()`），不需要本目录。
- **LSPosed 模块**：`EgmServer` 必须在**目标应用的主进程**（`processName == targetPackage`）里创建并持有。
  LSPosed 模块自己的进程没有目标应用的 `Context` / 生命周期 / 运行时环境，**禁止**在模块自身进程启动 EGM；
  也不要目标应用的 `:remote` / `:push` 等子进程里启动。

## 模块工程最小配置

`app/build.gradle.kts`：

```kotlin
dependencies {
    implementation("com.elegantgeek.egm:egm:0.2.0") // 或 implementation(files("libs/EGM-0.2.0.aar"))
    compileOnly("de.robv.android.xposed:api:82")     // 仅编译期依赖，运行时由 LSPosed 注入
}
android {
    defaultConfig { minSdk = 24 }
}
```

`AndroidManifest.xml`（`<application>` 内）：

```xml
<meta-data android:name="xposedmodule" android:value="true" />
<meta-data android:name="xposeddescription" android:value="EGM MCP server in target app process" />
<meta-data android:name="xposedminversion" android:value="93" />
```

`app/src/main/assets/xposed_init`（一行）：

```text
com.example.egm.lsposed.EgmLsposedEntry
```

在 LSPosed 管理器中启用模块，并**只勾选目标应用**作为作用域。

## 模板包含

- `EgmLsposedEntry.kt`
  - `handleLoadPackage`：按目标包名 + `EgmTargetProcess.isMainProcessOf` 做进程作用域过滤；
  - hook `Application.attach(Context)`：在目标应用主进程启动后台线程调用
    `EgmTargetProcess.Holder.start(...)`（内部防重复启动，随目标进程死亡回收）；
  - `TargetAppTools`：持有目标应用 `Context` 的工具示例（证明工具运行在目标应用进程内）；
  - 模块 UI 侧用 `EgmClientPrompt.build(mode, addrs, port, path, token)` 纯函数生成 AI 配置提示词（固定模板全在 SDK 内）。

## 注意

- 模板不随 AAR 发布，需在你的模块工程内用 Xposed API 编译；**本轮未在真机 LSPosed 环境实测**，按实际目标应用验证。
- token 由模块 UI 用 `EgmToken.generate()` 生成并写入模块私有配置（`XSharedPreferences`）传入目标进程；不要硬编码、不要写 logcat。
- 默认 `EgmNetworkMode.Loopback`（仅本机回环）；需要局域网时在模块 UI 勾选 IP 后使用 `Selected`，`All` 必须显式开启并提示风险。