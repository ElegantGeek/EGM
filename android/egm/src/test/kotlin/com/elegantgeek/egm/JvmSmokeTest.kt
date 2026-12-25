package com.elegantgeek.egm

import org.junit.Assert.fail
import org.junit.Test
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * JVM 宿主冒烟（SDK 验证证据，不依赖 Android 设备）。
 *
 * 加载 host 编译的 `libegm_jni.so`，经真实 Kotlin [EgmServer] 拉起 egm-core HTTP 服务，
 * 依次走 `initialize` → `tools/list` → `tools/call`（成功 + 宿主异常分支）→ `stop` 端口释放。
 * 完整请求/响应落盘 `docs/evidence/m3/jvm-smoke/`。
 *
 * 运行：`./gradlew :egm:testDebugUnitTest --tests com.elegantgeek.egm.JvmSmokeTest`
 */
class JvmSmokeTest {

    /** 测试持有类：仅验证桥接，不进 SDK 业务工具集。 */
    class TestTools {
        @EgmTool(name = "smoke_echo", title = "回显", description = "原样返回文本，验证字符串往返。", readOnly = true)
        fun echo(@EgmToolParam(description = "待回显文本") text: String): Map<String, Any?> =
            mapOf("echo" to text)

        @EgmTool(name = "smoke_add", title = "加法", description = "两整数求和。", readOnly = true, idempotent = true)
        fun add(
            @EgmToolParam(description = "加数 a") a: Int,
            @EgmToolParam(description = "加数 b") b: Int,
        ): Int = a + b

        @EgmTool(name = "smoke_failing", title = "异常分支", description = "无条件抛异常，验证 L2 INTERNAL 错误信封。")
        fun failing(): Map<String, Any?> = throw IllegalStateException("smoke-boom")
    }

    private val outDir: Path = Paths.get("../../docs/evidence/m3/jvm-smoke")
    private var sessionId: String? = null

    @Test
    fun jvmSmoke() {
        Files.createDirectories(outDir)
        val builder: EgmServer.Builder = EgmServer.Builder()
        builder.name = "egm-jvm-smoke"
        builder.version = "0.3.0"
        builder.instructions = "JVM 冒烟验证"
        builder.token = "dev-token"
        builder.addTool(TestTools())
        val server: EgmServer = builder.build()

        var port = 0
        try {
            server.start()
            port = server.port ?: error("status 无实际端口")
            println("[smoke] server up port=$port mode=${server.networkMode.wireName} addrs=${server.addrs}")

            val st = server.status()
            check(st?.mode == "loopback") { "status.mode 应为 loopback，实际 ${st?.mode}" }
            check(st.addrs.size == 1) { "status.addrs 应仅含单个回环地址: ${st.addrs}" }
            check(st.addrs == listOf("127.0.0.1:$port")) { "status.addrs 应为 127.0.0.1:$port: ${st.addrs}" }
            val prompt = EgmClientPrompt.build(server)
            check(prompt.contains(EgmClientPrompt.HEADER)) { "提示词缺固定头" }
            check(prompt.contains("http://127.0.0.1:$port/mcp")) { "提示词缺回环端点" }
            check(prompt.contains(server.bearerToken)) { "提示词缺 Bearer token" }
            check(!prompt.contains("[::")) { "提示词不应出现 IPv6 方括号地址: $prompt" }
            check(!prompt.contains("::1")) { "提示词不应出现 IPv6 回环 ::1: $prompt" }

            val base = "http://127.0.0.1:$port/mcp"

            // 1) initialize
            val initParams = JSONObject()
                .put("protocolVersion", "2025-11-25")
                .put("capabilities", JSONObject())
                .put("clientInfo", JSONObject().put("name", "egm-jvm-smoke").put("version", "0.1.0"))
            val init = rpc(base, 1, "initialize", initParams, "01-initialize")
            check(init.body.contains("serverInfo")) { "initialize 响应缺 serverInfo: ${init.body}" }

            // 2) tools/list
            val list = rpc(base, 2, "tools/list", JSONObject(), "02-tools-list")
            check(list.body.contains("smoke_echo")) { "tools/list 缺 smoke_echo: ${list.body}" }
            check(list.body.contains("smoke_add")) { "tools/list 缺 smoke_add: ${list.body}" }

            // 3) tools/call 成功：echo
            val echoParams = JSONObject()
                .put("name", "smoke_echo")
                .put("arguments", JSONObject().put("text", "hello-egm"))
            val echo = rpc(base, 3, "tools/call", echoParams, "03-call-echo")
            check(echo.body.contains("hello-egm")) { "echo 回显缺失: ${echo.body}" }

            // 4) tools/call 成功：add
            val addParams = JSONObject()
                .put("name", "smoke_add")
                .put("arguments", JSONObject().put("a", 1).put("b", 2))
            val add = rpc(base, 4, "tools/call", addParams, "04-call-add")
            check(add.body.contains("3")) { "add 结果缺失: ${add.body}" }

            // 5) tools/call 异常分支：必须得到 L2 错误信封，不得 JNI crash
            val failParams = JSONObject().put("name", "smoke_failing").put("arguments", JSONObject())
            val fail = rpc(base, 5, "tools/call", failParams, "05-call-failing")
            check(fail.body.contains("smoke-boom") || fail.body.contains("INTERNAL") || fail.body.contains("\"isError\":true")) {
                "异常分支未返回错误信封: ${fail.body}"
            }
        } finally {
            server.stop()
            server.destroy()
        }

        // 6) 端口已释放
        assertPortReleased(port)
        println("[smoke] PASS: server stopped, port $port released")
    }

    private data class RpcResult(val body: String, val status: Int)

    private fun rpc(base: String, id: Int, method: String, params: JSONObject, tag: String): RpcResult {
        val req = JSONObject().put("jsonrpc", "2.0").put("id", id).put("method", method)
        if (params.length() > 0) req.put("params", params)
        val reqBytes = req.toString().toByteArray(StandardCharsets.UTF_8)
        writeText("$tag.request.json", req.toString(2))

        val conn = (URL(base).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json, text/event-stream")
            setRequestProperty("Authorization", "Bearer dev-token")
            sessionId?.let { setRequestProperty("Mcp-Session-Id", it) }
            doOutput = true
            connectTimeout = 5000
            readTimeout = 10000
        }
        conn.outputStream.use { it.write(reqBytes) }

        val status = conn.responseCode
        val stream = if (status >= 400) conn.errorStream else conn.inputStream
        val body = stream?.bufferedReader()?.readText().orEmpty()
        sessionId = conn.headerFields.entries
            .firstOrNull { it.key?.equals("mcp-session-id", ignoreCase = true) == true }
            ?.value?.firstOrNull() ?: sessionId

        val headers = buildString {
            append("HTTP/1.1 ").append(status).append('\n')
            conn.headerFields.forEach { (k, v) -> append(k ?: "").append(": ").append(v.joinToString(", ")).append('\n') }
        }
        writeText("$tag.response.headers", headers)
        writeText("$tag.response.body", body)
        println("[smoke] $method -> HTTP $status :: ${body.take(200)}")
        return RpcResult(body, status)
    }

    private fun assertPortReleased(port: Int) {
        val socket = Socket()
        try {
            socket.connect(InetSocketAddress("127.0.0.1", port), 1000)
            fail("port $port 仍被占用，stop 未释放端口")
        } catch (_: IOException) {
            // 预期：连接被拒
        } finally {
            socket.close()
        }
    }

    private fun writeText(name: String, content: String) {
        Files.write(outDir.resolve(name), content.toByteArray(StandardCharsets.UTF_8))
    }
}
