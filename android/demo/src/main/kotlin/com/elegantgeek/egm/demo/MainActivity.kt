package com.elegantgeek.egm.demo

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.elegantgeek.egm.EgmServer

/**
 * EGM SDK 验证用例：拉起本地 MCP 服务并展示监听地址 / 端口 / Token。
 * 界面仅用于真机联调，非产品主体。
 *
 * 注意：[EgmServer.start]/[EgmServer.stop]/[EgmServer.destroy] 为阻塞调用，
 * 一律放后台线程执行，结果回主线程刷新 UI，避免主线程 ANR。
 *
 * 线程与销毁约定：
 * - [server] 由后台启动线程写、主线程读，字段与状态位均为 [Volatile]。
 * - [destroyed] 置位后：后台线程不得再回写 [server]、不得再触碰 UI；
 *   启动线程若在 start() 返回后发现已销毁，立即 destroy 刚创建的实例。
 * - 停止与销毁路径互斥：onDestroy 捕获本地引用后清空字段，避免重复 destroy。
 */
class MainActivity : AppCompatActivity() {

    @Volatile private var server: EgmServer? = null
    @Volatile private var destroyed = false
    @Volatile private var starting = false

    private lateinit var statusView: TextView
    private lateinit var startBtn: Button
    private lateinit var stopBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        statusView = findViewById(R.id.status_view)
        startBtn = findViewById(R.id.start_btn)
        stopBtn = findViewById(R.id.stop_btn)

        startBtn.setOnClickListener { startServer() }
        stopBtn.setOnClickListener { stopServer() }
    }

    private fun startServer() {
        if (destroyed || starting) return
        if (server != null) return
        starting = true
        startBtn.isEnabled = false
        statusView.text = "starting…"
        // start() 阻塞当前线程，放后台执行；结果回主线程更新状态。
        Thread {
            var built: EgmServer? = null
            var message: String? = null
            try {
                val srv = EgmServer.Builder().apply {
                    name = "egm-demo-app"
                    version = "0.1.0"
                    instructions = "EGM SDK 桥接验证 demo"
                    addTool(DemoTools())
                }.build()
                srv.start()
                built = srv
                // 启动期间 Activity 已销毁：立即释放刚创建的实例，不回写字段、不刷 UI。
                if (destroyed) {
                    srv.destroy()
                    built = null
                    return@Thread
                }
                server = srv
                val st = srv.status()
                message = buildString {
                    append("running: true\n")
                    append("addr: ").append(srv.addr).append('\n')
                    append("port: ").append(srv.port).append('\n')
                    append("token: ").append(srv.bearerToken).append('\n')
                    append("tools: ").append(st?.tools)
                }
            } catch (t: Throwable) {
                // 启动失败兜底：已创建但未挂到字段的实例需释放。
                built?.destroy()
                message = "start failed: ${t.message}"
            } finally {
                starting = false
            }
            runOnUiThread {
                if (destroyed) return@runOnUiThread
                startBtn.isEnabled = true
                message?.let { statusView.text = it }
            }
        }.start()
    }

    private fun stopServer() {
        if (destroyed) return
        val srv = server ?: return
        server = null
        // destroy() 阻塞：stop 释放端口，并释放 native 句柄与 JNI 全局引用。
        Thread {
            srv.destroy()
            runOnUiThread {
                if (destroyed) return@runOnUiThread
                statusView.text = "running: false"
            }
        }.start()
    }

    override fun onDestroy() {
        destroyed = true
        val srv = server
        server = null
        // destroy() 阻塞：放后台线程释放 native 句柄，不在主线程等待，避免 ANR。
        if (srv != null) Thread { srv.destroy() }.start()
        super.onDestroy()
    }
}
