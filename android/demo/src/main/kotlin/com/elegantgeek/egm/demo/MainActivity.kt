package com.elegantgeek.egm.demo

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.elegantgeek.egm.EgmClientPrompt
import com.elegantgeek.egm.EgmNetworkAddress
import com.elegantgeek.egm.EgmNetworkMode
import com.elegantgeek.egm.EgmNetworks
import com.elegantgeek.egm.EgmServer
import com.elegantgeek.egm.EgmToken

/**
 * EGM SDK 验证用例：拉起本地 MCP 服务并展示监听地址 / 端口 / 脱敏 Token。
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
    private lateinit var copyPromptBtn: Button
    private lateinit var copyTokenBtn: Button
    private lateinit var modeGroup: RadioGroup
    private lateinit var checkboxContainer: LinearLayout
    private lateinit var riskNote: TextView

    private val checkboxes = mutableListOf<CheckBox>()
    private var networkAddresses: List<EgmNetworkAddress> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusView = findViewById(R.id.status_view)
        startBtn = findViewById(R.id.start_btn)
        stopBtn = findViewById(R.id.stop_btn)
        copyPromptBtn = findViewById(R.id.copy_prompt_btn)
        copyTokenBtn = findViewById(R.id.copy_token_btn)
        modeGroup = findViewById(R.id.mode_group)
        checkboxContainer = findViewById(R.id.checkbox_container)
        riskNote = findViewById(R.id.risk_note)

        networkAddresses = EgmNetworks.list().flatMap { it.addresses }
        buildCheckboxes()

        modeGroup.setOnCheckedChangeListener { _, _ -> refreshModeUi() }
        refreshModeUi()

        startBtn.setOnClickListener { startServer() }
        stopBtn.setOnClickListener { stopServer() }
        copyPromptBtn.setOnClickListener { copyPrompt() }
        copyTokenBtn.setOnClickListener { copyToken() }
    }

    private fun buildCheckboxes() {
        checkboxContainer.removeAllViews()
        checkboxes.clear()
        networkAddresses.forEach { addr ->
            val cb = CheckBox(this).apply {
                text = "${addr.interfaceName} · ${addr.address} (${addr.family.label})"
                tag = addr.address
            }
            checkboxes.add(cb)
            checkboxContainer.addView(cb)
        }
    }

    private fun currentMode(): EgmNetworkMode = when (modeGroup.checkedRadioButtonId) {
        R.id.rb_selected -> EgmNetworkMode.Selected(
            checkboxes.filter { it.isChecked }.map { it.tag as String },
        )
        R.id.rb_all -> EgmNetworkMode.All
        else -> EgmNetworkMode.Loopback
    }

    private fun refreshModeUi() {
        val selected = modeGroup.checkedRadioButtonId == R.id.rb_selected
        val all = modeGroup.checkedRadioButtonId == R.id.rb_all
        checkboxes.forEach { it.isEnabled = selected }
        checkboxContainer.alpha = if (selected) 1f else 0.4f
        riskNote.visibility = if (all) View.VISIBLE else View.GONE
    }

    private fun startServer() {
        if (destroyed || starting) return
        if (server != null) return
        starting = true
        startBtn.isEnabled = false
        stopBtn.isEnabled = false
        copyPromptBtn.isEnabled = false
        copyTokenBtn.isEnabled = false
        statusView.text = "starting…"
        val mode = currentMode()
        // start() 阻塞当前线程，放后台执行；结果回主线程更新状态。
        Thread {
            var built: EgmServer? = null
            var message: String? = null
            try {
                val srv = EgmServer.Builder().apply {
                    name = "egm-demo-app"
                    version = "0.2.0"
                    instructions = "EGM SDK 桥接验证 demo"
                    networkMode = mode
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
                message = renderStatus(srv)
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
                stopBtn.isEnabled = server != null
                copyPromptBtn.isEnabled = server != null
                copyTokenBtn.isEnabled = server != null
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
                stopBtn.isEnabled = false
                copyPromptBtn.isEnabled = false
                copyTokenBtn.isEnabled = false
            }
        }.start()
    }

    private fun copyPrompt() {
        val srv = server ?: return
        // 只调 SDK API，不在 demo 拼字符串 / 模板。
        val prompt = EgmClientPrompt.build(srv)
        copyToClipboard("EGM MCP 配置", prompt)
        Toast.makeText(this, "已复制 AI 配置提示词", Toast.LENGTH_SHORT).show()
    }

    private fun copyToken() {
        val srv = server ?: return
        copyToClipboard("EGM Token", srv.bearerToken)
        Toast.makeText(this, "已复制 Token", Toast.LENGTH_SHORT).show()
    }

    private fun copyToClipboard(label: String, text: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun renderStatus(srv: EgmServer): String {
        val st = srv.status()
        val addrs = srv.addrs ?: st?.addrs.orEmpty()
        return buildString {
            append("running: true\n")
            append("mode: ").append(srv.networkMode.wireName).append('\n')
            append("addrs: ").append(addrs).append('\n')
            append("port: ").append(srv.port).append('\n')
            append("token: ").append(EgmToken.mask(srv.bearerToken))
            append("（已脱敏，复制 Token 获取完整值）\n")
            append("tools: ").append(st?.tools)
        }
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
