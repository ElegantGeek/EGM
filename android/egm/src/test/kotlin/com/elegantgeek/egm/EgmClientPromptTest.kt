package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmClientPrompt] 三种模式输出与固定头 / 请求头的纯 JVM 单测（纯 IPv4）。 */
class EgmClientPromptTest {

    private fun addr(address: String, interfaceName: String = "wlan0") =
        EgmNetworkAddress(
            address = address,
            interfaceName = interfaceName,
            displayName = interfaceName,
            isLoopback = address == "127.0.0.1",
        )

    @Test
    fun headerIsExactAndNoAgentPrefix() {
        val out = EgmClientPrompt.build("loopback", listOf("127.0.0.1:39293"), 39293, "/mcp", "egm_test")
        val firstLine = out.lineSequence().first()
        assertEquals(EgmClientPrompt.HEADER, firstLine)
        assertFalse(firstLine.startsWith("agent", ignoreCase = true))
        assertFalse(out.contains("agent", ignoreCase = true))
    }

    @Test
    fun loopbackOutputsEndpointPortAndHeaders() {
        val out = EgmClientPrompt.build(
            mode = "loopback",
            addrs = listOf("127.0.0.1:39293"),
            port = 39293,
            path = "/mcp",
            token = "egm_test",
        )
        assertTrue(out.contains("http://127.0.0.1:39293/mcp"))
        assertTrue(out.contains("端口：39293"))
        assertTrue(out.contains("Authorization: Bearer egm_test"))
        assertTrue(out.contains("Accept: application/json, text/event-stream"))
        assertTrue(out.contains("仅本机回环（loopback）"))
    }

    @Test
    fun selectedOutputsBoundEndpointsWithoutBrackets() {
        val out = EgmClientPrompt.build(
            mode = "selected",
            addrs = listOf("192.168.1.5:39293", "10.0.0.8:39293"),
            port = 39293,
            path = "/mcp",
            token = "egm_test",
        )
        assertTrue(out.contains("http://192.168.1.5:39293/mcp"))
        assertTrue(out.contains("http://10.0.0.8:39293/mcp"))
        assertFalse(out.contains("["))
        assertFalse(out.contains("]"))
        assertTrue(out.contains("按网卡勾选（selected）"))
        assertTrue(out.contains("端口：39293"))
        assertTrue(out.contains("Authorization: Bearer egm_test"))
        assertTrue(out.contains("Accept: application/json, text/event-stream"))
    }

    @Test
    fun allModeListsCurrentIpsAndReachabilityNote() {
        val currentIps = listOf(
            addr("192.168.1.5"),
            addr("10.0.0.8"),
            addr("127.0.0.1", "lo"),
        )
        val out = EgmClientPrompt.build(
            mode = "all",
            addrs = emptyList(),
            port = 39293,
            path = "/mcp",
            token = "egm_test",
            currentIps = currentIps,
        )
        assertTrue(out.contains("已开启允许所有网卡接入"))
        assertTrue(out.contains("任一地址只要网络可达即可连接"))
        assertTrue(out.contains("http://192.168.1.5:39293/mcp"))
        assertTrue(out.contains("http://10.0.0.8:39293/mcp"))
        assertTrue(out.contains("http://127.0.0.1:39293/mcp"))
        assertFalse(out.contains("::"))
        assertFalse(out.contains("["))
        assertTrue(out.contains("端口：39293"))
        assertTrue(out.contains("Authorization: Bearer egm_test"))
        assertTrue(out.contains("Accept: application/json, text/event-stream"))
    }

    @Test
    fun buildFromServerThrowsWhenNotStarted() {
        val server = EgmServer.Builder().build()
        val ex = assertThrows(EgmException::class.java) { EgmClientPrompt.build(server) }
        assertTrue(ex.message?.contains("未启动") == true)
    }
}
