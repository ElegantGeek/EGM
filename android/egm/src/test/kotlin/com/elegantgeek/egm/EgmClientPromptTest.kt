package com.elegantgeek.egm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmClientPrompt] 纯 JVM 单测：唯一通用 Streamable HTTP 接入提示词模板。 */
class EgmClientPromptTest {

    @Test
    fun selectedPromptIncludesActualEndpointsPathAndToken() {
        val prompt = EgmClientPrompt.build(
            mode = "selected",
            addrs = listOf("127.0.0.1:39293", "192.168.1.5:39293"),
            port = 39293,
            path = "mcp",
            token = "egm_test_token",
        )
        assertTrue(prompt.startsWith(EgmClientPrompt.HEADER))
        assertTrue(prompt.contains("网络模式：selected"))
        assertTrue(prompt.contains("http://127.0.0.1:39293/mcp"))
        assertTrue(prompt.contains("http://192.168.1.5:39293/mcp"))
        assertTrue(prompt.contains("端口：39293"))
        assertTrue(prompt.contains("路径：/mcp"))
        assertTrue(prompt.contains("Authorization: Bearer egm_test_token"))
        assertTrue(prompt.contains("Accept: application/json, text/event-stream"))
        assertFalse(prompt.contains("0.0.0.0"))
    }

    @Test
    fun selectedPromptDoesNotRequireLoopbackAndSupportsSingleCustomIp() {
        val prompt = EgmClientPrompt.build(
            mode = "selected",
            addrs = listOf("192.168.1.5:39293"),
            port = 39293,
            path = "/mcp",
            token = "egm_token",
        )
        assertTrue(prompt.contains("http://192.168.1.5:39293/mcp"))
        assertFalse(prompt.contains("127.0.0.1"))
    }

    @Test
    fun allPromptWithWildcardOnlyUsesReachablePlaceholder() {
        val prompt = EgmClientPrompt.build(
            mode = "all",
            addrs = listOf("0.0.0.0:39293"),
            port = 39293,
            path = "/mcp",
            token = "egm_all_token",
        )
        assertTrue(prompt.startsWith(EgmClientPrompt.HEADER))
        assertTrue(prompt.contains("网络模式：all"))
        assertTrue(prompt.contains("http://<本机局域网 IPv4>:39293/mcp"))
        assertTrue(prompt.contains("可达性"))
        assertTrue(prompt.contains("Authorization: Bearer egm_all_token"))
        assertFalse(prompt.contains("http://0.0.0.0"))
    }

    @Test
    fun allPromptWithConcreteAddressUsesConcreteEndpoint() {
        val prompt = EgmClientPrompt.build(
            mode = "all",
            addrs = listOf("192.168.1.5:39293"),
            port = 39293,
            path = "/mcp",
            token = "egm_all_token",
        )
        assertTrue(prompt.contains("http://192.168.1.5:39293/mcp"))
        assertFalse(prompt.contains("<本机局域网 IPv4>"))
    }

    @Test
    fun buildServerRequiresRunningServer() {
        val server = EgmServer.Builder().apply { token = "egm_test" }.build()
        val ex = assertThrows(EgmException::class.java) { EgmClientPrompt.build(server) }
        assertTrue(ex.message?.contains("未启动") == true)
    }
}