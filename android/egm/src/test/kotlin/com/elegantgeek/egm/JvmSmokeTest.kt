package com.elegantgeek.egm

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * JVM 宿主冒烟测试（不依赖 Android 设备）。
 *
 * 加载 host 编译的 `libegm_jni.so`，经真实 Kotlin [EgmServer] 拉起 egm-core HTTP 服务，
 * 依次走 `initialize` → `tools/list` → `tools/call`（成功 / 工具异常 / 未知工具）→ `stop` 端口释放。
 * 响应按原生 MCP `CallToolResult` 契约断言：成功结果携带 structuredContent / text，
 * 工具异常与未知工具返回 `isError=true` 的原生错误结果，不额外封装信封。
 *
 * 运行：`./gradlew :egm:testDebugUnitTest --tests com.elegantgeek.egm.JvmSmokeTest`
 * （需 Rust 侧新 `.so` 已编译；本工程不保存请求/响应落盘证据。）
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

        @EgmTool(name = "smoke_failing", title = "异常分支", description = "无条件抛异常，验证原生错误结果。")
        fun failing(): Map<String, Any?> = throw IllegalStateException("smoke-boom")
    }

    private var sessionId: String? = null

    @Test
    fun jvmSmoke() {
        sessionId = null
        val builder: EgmServer.Builder = EgmServer.Builder()
        builder.name = "egm-jvm-smoke"
        builder.version = "0.9.0"
        builder.instructions = "JVM 冒烟验证"
        builder.token = "dev-token"
        builder.addTool(TestTools())
        val server: EgmServer = builder.build()

        // 未启动调用 notifyResourceUpdated 应抛 EgmException。
        try {
            server.notifyResourceUpdated("egm://smoke/updated")
            fail("未启动 server 调 notifyResourceUpdated 应抛 EgmException")
        } catch (e: EgmException) {
            assertTrue(e.message.orEmpty().contains("未运行"))
        }

        var port = 0
        try {
            server.start()
            port = server.port ?: error("status 无实际端口")
            println("[smoke] server up port=$port bindAddresses=${server.bindAddresses} addrs=${server.addrs}")

            // 运行期通知资源更新；native 侧暂未实现时由 SDK 包装异常，这里只验证入口不抛未运行错误。
            server.notifyResourceUpdated("egm://smoke/updated")

            val st = server.status() ?: error("status 为空")
            check(server.bindAddresses == listOf("127.0.0.1")) {
                "默认绑定地址应为 [127.0.0.1]，实际 ${server.bindAddresses}"
            }
            check(!st.raw.contains("\"mode\"")) { "status 不应再输出 mode: ${st.raw}" }
            check(!st.raw.contains("0.0.0.0")) { "status 不应出现 0.0.0.0: ${st.raw}" }
            check(st.addrs.size == 1) { "status.addrs 应仅含单个已绑定地址: ${st.addrs}" }
            check(st.addrs == listOf("127.0.0.1:$port")) { "status.addrs 应为 127.0.0.1:$port: ${st.addrs}" }

            val prompt = EgmClientPrompt.build(server)
            val expectedPrompt = """
                请帮我配置这个 MCP 服务（Streamable HTTP）：
                端点：http://127.0.0.1:$port/mcp
                端口：$port
                Authorization: Bearer dev-token
            """.trimIndent()
            check(prompt == expectedPrompt) { "默认提示词应恰为固定头+端点+端口+Authorization: $prompt" }
            check(Regex("(?m)^端口：$port$").findAll(prompt).count() == 1) { "应恰有一行 端口：$port: $prompt" }
            check(Regex("端口：").findAll(prompt).count() == 1) { "端口行应全局唯一: $prompt" }
            listOf(
                "0.0.0.0",
                "网络模式",
                "可达",
                "占位",
                "<本机局域网 IPv4>",
                "路径：",
                "请求头：",
                "Content-Type",
                "Accept",
                "Streamable HTTP MCP 协议接入",
                "initialize",
                "Mcp-Session-Id",
            ).forEach { forbidden ->
                check(!prompt.contains(forbidden)) { "提示词不应包含 '$forbidden': $prompt" }
            }

            // 0.0.0.0 已彻底移除：即使误传入也被防御性过滤，绝不进入提示词。
            val wildcardPrompt = EgmClientPrompt.build(
                addrs = listOf("0.0.0.0:41227", "127.0.0.1:41227"),
                port = 41227,
                path = "/mcp",
                token = "tok",
            )
            check(!wildcardPrompt.contains("0.0.0.0")) { "提示词绝不应出现 0.0.0.0: $wildcardPrompt" }
            check(wildcardPrompt.contains("端点：http://127.0.0.1:41227/mcp")) { "应保留具体 IP 端点: $wildcardPrompt" }
            check(Regex("端口：").findAll(wildcardPrompt).count() == 1) { "端口行应全局唯一: $wildcardPrompt" }

            val multiPrompt = EgmClientPrompt.build(
                addrs = listOf("127.0.0.1:39293", "192.168.1.5:39293", "127.0.0.1:39293"),
                port = 39293,
                path = "/mcp",
                token = "multi-token",
            )
            val expectedMultiPrompt = """
                请帮我配置这个 MCP 服务（Streamable HTTP）：
                端点：
                http://127.0.0.1:39293/mcp
                http://192.168.1.5:39293/mcp
                端口：39293
                Authorization: Bearer multi-token
            """.trimIndent()
            check(multiPrompt == expectedMultiPrompt) { "多 IP 提示词应恰为固定头+多端点+端口+Authorization: $multiPrompt" }
            check(Regex("(?m)^端口：39293$").findAll(multiPrompt).count() == 1) { "多 IP 应恰有一行 端口：39293: $multiPrompt" }
            check(Regex("端口：").findAll(multiPrompt).count() == 1) { "多 IP 端口行应全局唯一: $multiPrompt" }
            check(!multiPrompt.contains("0.0.0.0")) { "多 IP 不应出现 0.0.0.0: $multiPrompt" }

            val base = "http://127.0.0.1:$port/mcp"

            // 1) initialize：响应含 serverInfo
            val initParams = JSONObject()
                .put("protocolVersion", "2025-11-25")
                .put("capabilities", JSONObject())
                .put("clientInfo", JSONObject().put("name", "egm-jvm-smoke").put("version", "0.1.0"))
            val init = rpc(base, 1, "initialize", initParams)
            check(init.body.contains("serverInfo")) { "initialize 响应缺 serverInfo: ${init.body}" }

            // 2) tools/list：含宿主工具，不含内置元工具 / 审计工具
            val list = rpc(base, 2, "tools/list", JSONObject())
            check(list.body.contains("smoke_echo")) { "tools/list 缺 smoke_echo: ${list.body}" }
            check(list.body.contains("smoke_add")) { "tools/list 缺 smoke_add: ${list.body}" }
            check(!list.body.contains("egm_server_status")) { "tools/list 不应含内置状态工具: ${list.body}" }
            check(!list.body.contains("egm_audit_tail")) { "tools/list 不应含审计工具: ${list.body}" }

            // 3) tools/call 成功：echo（Map → structuredContent）
            val echoParams = JSONObject()
                .put("name", "smoke_echo")
                .put("arguments", JSONObject().put("text", "hello-egm"))
            val echo = rpc(base, 3, "tools/call", echoParams)
            check(echo.body.contains("structuredContent")) { "echo 响应缺 structuredContent: ${echo.body}" }
            check(echo.body.contains("hello-egm")) { "echo 回显缺失: ${echo.body}" }
            check(!echo.body.contains("nextActions")) { "echo 响应不应含 nextActions: ${echo.body}" }
            check(!echo.body.contains("envelope")) { "echo 响应不应封装信封: ${echo.body}" }

            // 4) tools/call 成功：add（标量 → text / structuredContent）
            val addParams = JSONObject()
                .put("name", "smoke_add")
                .put("arguments", JSONObject().put("a", 1).put("b", 2))
            val add = rpc(base, 4, "tools/call", addParams)
            check(add.body.contains("3")) { "add 结果缺失: ${add.body}" }

            // 5) tools/call 工具异常：原生 isError=true 错误结果，不含旧信封码 INTERNAL
            val failParams = JSONObject().put("name", "smoke_failing").put("arguments", JSONObject())
            val fail = rpc(base, 5, "tools/call", failParams)
            check(fail.body.contains("\"isError\":true")) { "异常分支未返回 isError=true: ${fail.body}" }
            check(fail.body.contains("smoke-boom")) { "异常分支缺异常信息: ${fail.body}" }
            check(!fail.body.contains("INTERNAL")) { "异常分支不应含旧信封码 INTERNAL: ${fail.body}" }

            // 6) tools/call 未知工具：原生 isError=true 错误结果，不报 JNI crash、不兜底状态工具
            val unknownParams = JSONObject().put("name", "no_such_tool").put("arguments", JSONObject())
            val unknown = rpc(base, 6, "tools/call", unknownParams)
            check(unknown.body.contains("\"isError\":true")) { "未知工具未返回 isError=true: ${unknown.body}" }
            check(unknown.body.contains("tool_not_found")) { "未知工具缺 tool_not_found: ${unknown.body}" }
        } finally {
            server.stop()
            server.destroy()
        }

        // 7) 端口已释放
        assertPortReleased(port)

        // 8) 多选具体 IPv4（127.0.0.1 + 127.0.0.2）：同端口双监听、status 无 mode/无 0.0.0.0、提示词两行端点。
        sessionId = null
        val multiBuilder = EgmServer.Builder()
        multiBuilder.name = "egm-jvm-smoke-multi"
        multiBuilder.version = "0.9.0"
        multiBuilder.token = "dev-token"
        multiBuilder.bindAddresses = mutableListOf("127.0.0.1", "127.0.0.2", "127.0.0.1")
        val multiServer = multiBuilder.build()
        var multiPort = 0
        try {
            multiServer.start()
            multiPort = multiServer.port ?: error("多地址 status 无实际端口")
            val mst = multiServer.status() ?: error("多地址 status 为空")
            check(
                mst.addrs == listOf("127.0.0.1:$multiPort", "127.0.0.2:$multiPort"),
            ) { "多地址 status.addrs 应为去重后的两个具体地址: ${mst.addrs}" }
            check(mst.addr == "127.0.0.1") { "多地址 addr 应为首个绑定地址: ${mst.addr}" }
            check(!mst.raw.contains("\"mode\"")) { "多地址 status 不应输出 mode: ${mst.raw}" }
            check(!mst.raw.contains("0.0.0.0")) { "多地址 status 不应出现 0.0.0.0: ${mst.raw}" }
            val mp = EgmClientPrompt.build(multiServer)
            val expectedMp = """
                请帮我配置这个 MCP 服务（Streamable HTTP）：
                端点：
                http://127.0.0.1:$multiPort/mcp
                http://127.0.0.2:$multiPort/mcp
                端口：$multiPort
                Authorization: Bearer dev-token
            """.trimIndent()
            check(mp == expectedMp) { "多地址提示词不符: $mp" }
            check(!mp.contains("0.0.0.0")) { "多地址提示词不应出现 0.0.0.0: $mp" }
            check(Regex("端口：").findAll(mp).count() == 1) { "多地址端口行应全局唯一: $mp" }
            // 两个绑定地址均真实可访问。
            val initParams2 = JSONObject()
                .put("protocolVersion", "2025-11-25")
                .put("capabilities", JSONObject())
                .put("clientInfo", JSONObject().put("name", "egm-jvm-smoke").put("version", "0.1.0"))
            for (ip in listOf("127.0.0.1", "127.0.0.2")) {
                sessionId = null
                val init2 = rpc("http://$ip:$multiPort/mcp", 10, "initialize", initParams2)
                check(init2.body.contains("serverInfo")) { "$ip 多地址 initialize 失败: ${init2.body}" }
            }
        } finally {
            multiServer.stop()
            multiServer.destroy()
        }
        assertPortReleased(multiPort)
        println("[smoke] PASS: server stopped, ports $port / $multiPort released, multi-address ok")
    }

    private data class RpcResult(val body: String, val status: Int)

    private fun rpc(base: String, id: Int, method: String, params: JSONObject): RpcResult {
        val req = JSONObject().put("jsonrpc", "2.0").put("id", id).put("method", method)
        if (params.length() > 0) req.put("params", params)
        val reqBytes = req.toString().toByteArray(StandardCharsets.UTF_8)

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
}
