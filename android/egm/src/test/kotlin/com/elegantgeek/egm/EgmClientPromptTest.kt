package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmClientPrompt] 三种模式输出与固定头 / 请求头的纯 JVM 单测。 */
class EgmClientPromptTest {

    private fun addr(address: String, family: EgmIpFamily, interfaceName: String = "wlan0") =
        EgmNetworkAddress(
            address = address,
            family = family,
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
    fun selectedOutputsBoundEndpointsWithIpv6Brackets() {
        val out = EgmClientPrompt.build(
            mode = "selected",
            addrs = listOf("192.168.1.5:39293", "[::1]:39293"),
            port = 39293,
            path = "/mcp",
            token = "egm_test",
        )
        assertTrue(out.contains("http://192.168.1.5:39293/mcp"))
        assertTrue(out.contains("http://[::1]:39293/mcp"))
        assertTrue(out.contains("按网卡勾选（selected）"))
        assertTrue(out.contains("端口：39293"))
        assertTrue(out.contains("Authorization: Bearer egm_test"))
        assertTrue(out.contains("Accept: application/json, text/event-stream"))
    }

    @Test
    fun allModeListsCurrentIpsAndReachabilityNote() {
        val currentIps = listOf(
            addr("192.168.1.5", EgmIpFamily.IPV4),
            addr("2001:db8::1", EgmIpFamily.IPV6),
            addr("127.0.0.1", EgmIpFamily.IPV4, "lo"),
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
        assertTrue(out.contains("http://[2001:db8::1]:39293/mcp"))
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
