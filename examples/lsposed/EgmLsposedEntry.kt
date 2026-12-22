// LSPosed 模块接入 EGM SDK 的集成模板（非 SDK 编译单元；复制到你的 LSPosed 模块工程中，按注释调整）。
//
// 关键规则（详见 docs/LSPOSED.md）：
// 1. 只在目标应用的主进程（processName == targetPackage）里创建并持有 EgmServer；
//    绝不在 LSPosed 模块自身进程、也不要目标应用的 :remote / :push 等子进程里启动。
// 2. 在目标应用 Application.attach(Context) 之后初始化（此时目标应用 Context 可用），
//    EgmServer.start() 是阻塞调用，必须放到后台线程执行。
// 3. 用 EgmTargetProcess.Holder 保证单次启动（重复 hook/重复回调不会重复拉起服务）。
// 4. 目标应用进程被系统回收时，EgmServer 的 socket/线程/JNI 句柄随进程一起消失；
//    需要提前停止时调用 holder.stop()。
// 5. token 由模块 UI 用 EgmToken.generate() 生成并保存到模块私有配置，经 XSharedPreferences
//    传入目标进程；不要硬编码、不要写 logcat、不要写全局可读文件。
//
// 模块工程依赖：
//   implementation("com.elegantgeek.egm:egm:0.2.0")  // 或 implementation(files("libs/EGM-0.2.0.aar"))
//   compileOnly("de.robv.android.xposed:api:82")
// AndroidManifest.xml：
//   <meta-data android:name="xposedmodule" android:value="true" />
//   <meta-data android:name="xposeddescription" android:value="EGM MCP server in target app process" />
//   <meta-data android:name="xposedminversion" android:value="93" />
// assets/xposed_init：一行，写本类全限定名。

package com.example.egm.lsposed

import android.app.Application
import android.content.Context
import com.elegantgeek.egm.EgmException
import com.elegantgeek.egm.EgmNetworkMode
import com.elegantgeek.egm.EgmServer
import com.elegantgeek.egm.EgmTargetProcess
import com.elegantgeek.egm.EgmTool
import com.elegantgeek.egm.EgmToolParam
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class EgmLsposedEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        // 1) 只处理目标应用；其它应用与模块自身进程直接返回（模块自身进程没有目标应用环境）。
        if (lpparam.packageName != TARGET_PACKAGE) return
        // 2) 只在目标应用主进程启动；子进程（:remote / :push 等）跳过，避免重复服务与错误环境。
        if (!EgmTargetProcess.isMainProcessOf(TARGET_PACKAGE, lpparam.processName)) return

        // 3) 目标应用 Application 附加 Context 后初始化（此时能拿到目标应用 Context）。
        XposedHelpers.findAndHookMethod(
            Application::class.java,
            "attach",
            Context::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val app = param.thisObject as? Application ?: return
                    val appContext = app.applicationContext ?: app
                    // 4) start() 阻塞，必须走后台线程；Holder 内部幂等，重复 attach 不会重复启动。
                    val worker = Thread {
                        try {
                            holder.start(TARGET_PACKAGE, lpparam.processName, buildBuilder(appContext))
                        } catch (e: EgmException) {
                            // 不要打印 token；只记录错误摘要。
                            XposedBridge.log("EGM start failed: ${e.message}")
                        } catch (t: Throwable) {
                            XposedBridge.log("EGM start failed: ${t.javaClass.simpleName}")
                        }
                    }
                    worker.name = "egm-lsposed-start"
                    worker.start()
                }
            },
        )
    }

    private fun buildBuilder(context: Context): EgmServer.Builder = EgmServer.Builder().apply {
        name = "target-app-mcp"
        version = "1.0.0"
        instructions = "EGM MCP server injected into ${TARGET_PACKAGE} main process via LSPosed"
        // 默认仅回环；需要局域网时让用户在模块 UI 勾选后把 IP 列表写进模块配置，再构造 Selected。
        val selectedIps = prefs().getString("selected_ips", "").orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        networkMode = if (selectedIps.isEmpty()) {
            EgmNetworkMode.Loopback
        } else {
            EgmNetworkMode.Selected(selectedIps)
        }
        // 固定端口方便模块 UI 侧生成提示词；0 = 系统分配（端口只在目标进程内可知）。
        port = prefs().getString("port", "39293")?.toIntOrNull() ?: 0
        path = "/mcp"
        // 由模块 UI 用 EgmToken.generate() 生成并保存；留空则由 SDK 自动生成（但模块 UI 无法得知）。
        token = prefs().getString("token", null)?.takeIf { it.isNotBlank() }
        // 工具持有类注入目标应用 Context —— 工具运行在目标应用进程内，才能访问目标应用环境。
        addTool(TargetAppTools(context))
    }

    private fun prefs(): XSharedPreferences =
        XSharedPreferences(PREFS_NAME, PREFS_FILE).also { it.reload() }

    /** 示例：目标应用进程内可用的工具（持有目标应用 Context）。 */
    class TargetAppTools(private val context: Context) {
        @EgmTool(
            name = "target_app_info",
            title = "目标应用信息",
            description = "返回被注入目标应用的包名与版本（证明工具运行在目标应用进程内）。",
            readOnly = true,
        )
        fun appInfo(): Map<String, Any?> {
            val pm = context.packageManager
            val pkg = context.packageName
            val info = pm.getPackageInfo(pkg, 0)
            @Suppress("DEPRECATION")
            val versionName = info.versionName ?: ""
            return mapOf(
                "package" to pkg,
                "versionName" to versionName,
                "processUid" to android.os.Process.myUid(),
            )
        }

        @EgmTool(
            name = "target_echo",
            title = "回显",
            description = "原样返回输入文本。",
            readOnly = true,
        )
        fun echo(@EgmToolParam(description = "待回显文本") text: String): Map<String, Any?> =
            mapOf("echo" to text)
    }

    companion object {
        private const val TARGET_PACKAGE = "com.example.targetapp"
        private const val PREFS_NAME = "egm_lsposed"
        private const val PREFS_FILE = "egm_config"

        // 进程内单例：保证目标应用主进程里只有一个 EgmServer。
        private val holder = EgmTargetProcess.Holder()
    }
}

// ── 模块 UI 侧（运行在模块自己的 App 进程）生成 AI 配置提示词示例 ──
//
// 目标进程用固定 port + 用户已配置的 token 时，模块 UI 无需连接目标进程即可用 SDK 的
// 纯函数重载生成提示词（固定模板与 URL 拼接全部在 EgmClientPrompt 内）：
//
//   val token = EgmToken.generate()                 // 生成后写入模块配置（XSharedPreferences）
//   val ips = EgmNetworks.list()                    // UI 里让用户勾选，写回 selected_ips
//   val endpoints = ips.flatMap { it.addresses }.map { it.address }
//   val prompt = EgmClientPrompt.build(
//       mode = "selected",
//       addrs = endpoints.map { "$it:39293" },      // 统一端口：与 builder.port 一致
//       port = 39293,
//       path = "/mcp",
//       token = token,
//   )
//   // 把 prompt 复制到剪贴板（用户主动操作）