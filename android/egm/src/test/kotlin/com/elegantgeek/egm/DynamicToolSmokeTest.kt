package com.elegantgeek.egm

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** 0.13.0 动态工具 JNI + HTTP 协议级冒烟测试（加载 host 编译的 `libegm_jni.so`）。 */
class DynamicToolSmokeTest {

    class StaticTools {
        @EgmTool(name = "static_echo", description = "static echo", readOnly = true)
        fun staticEcho(): String = "static-ok"
    }

    private var sessionId: String? = null
    private val token = "dynamic-smoke-token"

    private fun rpc(base: String, id: Int, method: String, params: JSONObject): JSONObject {
        val req = JSONObject().put("jsonrpc", "2.0").put("id", id).put("method", method)
        if (params.length() > 0) req.put("params", params)
        val bytes = req.toString().toByteArray(StandardCharsets.UTF_8)
        val conn = (URL(base).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json, text/event-stream")
            setRequestProperty("Authorization", "Bearer $token")
            sessionId?.let { setRequestProperty("Mcp-Session-Id", it) }
            doOutput = true
            connectTimeout = 5000
            readTimeout = 10000
        }
        conn.outputStream.use { it.write(bytes) }
        val status = conn.responseCode
        val stream = if (status >= 400) conn.errorStream else conn.inputStream
        val body = stream?.bufferedReader()?.readText().orEmpty()
        sessionId = conn.headerFields.entries
            .firstOrNull { it.key?.equals("mcp-session-id", ignoreCase = true) == true }
            ?.value?.firstOrNull() ?: sessionId
        check(status == 200) { "$method HTTP $status :: $body" }
        val jsonText = if (body.contains("data: ")) {
            body.lines().filter { it.startsWith("data: ") }.joinToString("\n") { it.removePrefix("data: ") }
        } else body
        return JSONObject(jsonText)
    }

    private fun initialize(base: String) {
        sessionId = null
        val resp = rpc(
            base, 1, "initialize",
            JSONObject()
                .put("protocolVersion", "2025-11-25")
                .put("capabilities", JSONObject())
                .put("clientInfo", JSONObject().put("name", "dyn-smoke").put("version", "0")),
        )
        check(resp.has("result")) { "initialize 失败: $resp" }
    }

    private fun toolNames(base: String, id: Int): List<String> {
        val resp = rpc(base, id, "tools/list", JSONObject())
        val arr = resp.getJSONObject("result").optJSONArray("tools") ?: return emptyList()
        return List(arr.length()) { arr.getJSONObject(it).getString("name") }
    }

    private fun call(base: String, id: Int, name: String, args: JSONObject = JSONObject()): JSONObject {
        val resp = rpc(base, id, "tools/call", JSONObject().put("name", name).put("arguments", args))
        return resp.getJSONObject("result")
    }

    private fun errorText(result: JSONObject): String {
        val content = result.optJSONArray("content") ?: return ""
        return (0 until content.length()).joinToString(" ") { content.getJSONObject(it).optString("text") }
    }

    @Test
    fun dynamicToolLifecycleOverJniAndHttp() {
        val builder = EgmServer.Builder().apply {
            name = "dyn-smoke"
            token = this@DynamicToolSmokeTest.token
            addTool(StaticTools())
        }
        val server = builder.build()

        // 未启动：动态 API 抛 EgmException；listTools 仍扫描 Builder 静态工具。
        try {
            server.upsertTool(EgmDynamicTool("com.example.echo", "echo", handler = EgmToolHandler { "{}" }))
            fail("未启动 upsertTool 应抛 EgmException")
        } catch (e: EgmException) {
            assertTrue(e.message.orEmpty().contains("未运行"))
        }
        try {
            server.setToolEnabled("static_echo", false)
            fail("未启动 setToolEnabled 应抛 EgmException")
        } catch (e: EgmException) {
            assertTrue(e.message.orEmpty().contains("未运行"))
        }
        try {
            server.unregisterTool("static_echo")
            fail("未启动 unregisterTool 应抛 EgmException")
        } catch (e: EgmException) {
            assertTrue(e.message.orEmpty().contains("未运行"))
        }
        val before = server.listTools()
        assertEquals(listOf("static_echo"), before.map { it.name })
        assertTrue(before.single().enabled)

        try {
            server.start()
            val port = server.port ?: error("no port")
            val base = "http://127.0.0.1:$port/mcp"
            initialize(base)

            // 1) upsert 带 `.` 名称动态工具 → listTools 可见且 enabled=true；HTTP tools/list / tools/call 正常。
            val echo = EgmDynamicTool(
                name = "com.example.echo",
                title = "Echo",
                description = "echo arguments",
                inputSchemaJson = """{"type":"object","properties":{"text":{"type":"string"}}}""",
                metaJson = """{"egm/taskSupport":"optional"}""",
                handler = EgmToolHandler { args ->
                    val text = JSONObject(args).optString("text")
                    JSONObject().put("echo", text).toString()
                },
            )
            server.upsertTool(echo)
            val listed = server.listTools()
            assertEquals(listOf("com.example.echo", "static_echo"), listed.map { it.name })
            val dynInfo = listed.first { it.name == "com.example.echo" }
            assertEquals("Echo", dynInfo.title)
            assertTrue(dynInfo.enabled)
            assertEquals("optional", dynInfo.meta?.get("egm/taskSupport"))
            val st1 = server.status() ?: error("no status")
            assertEquals(listOf("com.example.echo", "static_echo"), st1.tools)
            assertTrue(st1.disabledTools.isEmpty())

            assertEquals(listOf("com.example.echo", "static_echo"), toolNames(base, 2))
            val echoResult = call(base, 3, "com.example.echo", JSONObject().put("text", "hi"))
            assertFalse(echoResult.optBoolean("isError", false))
            assertEquals("hi", echoResult.getJSONObject("structuredContent").getString("echo"))

            // 2) handler 抛异常 → isError=true 原生结果，不崩溃 JVM。
            server.upsertTool(
                EgmDynamicTool(
                    name = "com.example.fail",
                    description = "fail",
                    handler = EgmToolHandler { throw IllegalStateException("dyn-boom") },
                ),
            )
            val failRes = call(base, 4, "com.example.fail")
            assertTrue(failRes.getBoolean("isError"))
            assertTrue(errorText(failRes).contains("dyn-boom"))

            // 3) 禁用：listTools 仍含且 enabled=false；tools/list 不返回；tools/call 返回 tool_disabled。
            assertTrue(server.setToolEnabled("com.example.echo", false))
            assertFalse(server.listTools().first { it.name == "com.example.echo" }.enabled)
            val afterDisableNames = toolNames(base, 5)
            assertFalse(afterDisableNames.contains("com.example.echo"))
            assertTrue(afterDisableNames.contains("static_echo"))
            val disabledRes = call(base, 6, "com.example.echo", JSONObject().put("text", "x"))
            assertTrue(disabledRes.getBoolean("isError"))
            assertTrue(errorText(disabledRes).contains("tool_disabled: com.example.echo"))
            val st2 = server.status() ?: error("no status")
            assertEquals(listOf("com.example.fail", "static_echo"), st2.tools)
            assertEquals(listOf("com.example.echo"), st2.disabledTools)

            // 4) 重新启用恢复。
            assertTrue(server.setToolEnabled("com.example.echo", true))
            assertTrue(toolNames(base, 7).contains("com.example.echo"))
            val enabledRes = call(base, 8, "com.example.echo", JSONObject().put("text", "back"))
            assertEquals("back", enabledRes.getJSONObject("structuredContent").getString("echo"))
            assertFalse(server.setToolEnabled("no_such", false))

            // 5) 禁用态同名替换保留 disabled；启用后命中新 handler。
            assertTrue(server.setToolEnabled("com.example.echo", false))
            server.upsertTool(
                EgmDynamicTool(
                    name = "com.example.echo",
                    description = "echo v2",
                    handler = EgmToolHandler { args -> JSONObject().put("v2", JSONObject(args).optString("text")).toString() },
                ),
            )
            assertFalse(server.listTools().first { it.name == "com.example.echo" }.enabled)
            assertTrue(errorText(call(base, 9, "com.example.echo")).contains("tool_disabled"))
            assertTrue(server.setToolEnabled("com.example.echo", true))
            val v2 = call(base, 10, "com.example.echo", JSONObject().put("text", "new"))
            assertEquals("new", v2.getJSONObject("structuredContent").getString("v2"))

            // 启用态同名替换后直接命中新 handler。
            server.upsertTool(
                EgmDynamicTool(
                    name = "com.example.echo",
                    description = "echo v3",
                    handler = EgmToolHandler { JSONObject().put("v3", true).toString() },
                ),
            )
            assertEquals(true, call(base, 11, "com.example.echo").getJSONObject("structuredContent").getBoolean("v3"))

            // 6) 卸载：true/false，listTools 不含，调用 tool_not_found。
            assertTrue(server.unregisterTool("com.example.echo"))
            assertFalse(server.unregisterTool("com.example.echo"))
            assertTrue(server.listTools().none { it.name == "com.example.echo" })
            assertFalse(toolNames(base, 12).contains("com.example.echo"))
            assertTrue(errorText(call(base, 13, "com.example.echo")).contains("tool_not_found: com.example.echo"))

            // 7) 静态工具同样可禁用/恢复。
            assertTrue(server.setToolEnabled("static_echo", false))
            assertFalse(toolNames(base, 14).contains("static_echo"))
            assertTrue(errorText(call(base, 15, "static_echo")).contains("tool_disabled: static_echo"))
            assertTrue(server.setToolEnabled("static_echo", true))
            assertTrue(toolNames(base, 16).contains("static_echo"))

            // 8) 在途调用：旧 handler 阻塞期间替换并卸载，旧调用仍用旧 handler 完成。
            val started = CountDownLatch(1)
            val release = CountDownLatch(1)
            server.upsertTool(
                EgmDynamicTool(
                    name = "com.example.slow",
                    description = "slow old",
                    handler = EgmToolHandler {
                        started.countDown()
                        release.await(5, TimeUnit.SECONDS)
                        JSONObject().put("handler", "old").toString()
                    },
                ),
            )
            val pool = Executors.newSingleThreadExecutor()
            val callFuture = pool.submit<JSONObject> { call(base, 17, "com.example.slow") }
            assertTrue("旧 handler 未开始执行", started.await(3, TimeUnit.SECONDS))
            server.upsertTool(
                EgmDynamicTool(
                    name = "com.example.slow",
                    description = "slow new",
                    handler = EgmToolHandler { JSONObject().put("handler", "new").toString() },
                ),
            )
            assertTrue(server.unregisterTool("com.example.slow"))
            release.countDown()
            val oldResult = callFuture.get(5, TimeUnit.SECONDS)
            assertEquals("old", oldResult.getJSONObject("structuredContent").getString("handler"))
            pool.shutdownNow()
            assertTrue(errorText(call(base, 18, "com.example.slow")).contains("tool_not_found"))

            // 9) 非法描述符/名称由 native 单点拒绝并包装为 EgmException。
            try {
                server.upsertTool(EgmDynamicTool("bad name", "bad", handler = EgmToolHandler { "" }))
                fail("非法工具名应被 native 拒绝")
            } catch (e: EgmException) {
                assertTrue(e.message.orEmpty().contains("bad name") || e.message.orEmpty().contains("name"))
            }
        } finally {
            server.stop()
            server.destroy()
        }

        // 10) stop 后重新 start：动态工具清空，静态 @EgmTool 仍在。
        try {
            server.start()
            val port = server.port ?: error("no port after restart")
            val base = "http://127.0.0.1:$port/mcp"
            initialize(base)
            val afterRestart = server.listTools()
            assertEquals(listOf("static_echo"), afterRestart.map { it.name })
            assertTrue(afterRestart.single().enabled)
            assertEquals(listOf("static_echo"), toolNames(base, 20))
        } finally {
            server.stop()
            server.destroy()
        }
    }
}
