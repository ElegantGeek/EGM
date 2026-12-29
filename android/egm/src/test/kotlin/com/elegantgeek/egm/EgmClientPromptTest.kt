package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmClientPrompt] 纯 JVM 单测：固定头 + 端点 + 单独一次端口行 + Authorization 的极简提示词；绝不出现 0.0.0.0。 */
class EgmClientPromptTest {

    private val forbiddenExtraText = listOf(
        "网络模式",
        "可达",
        "占位",
        "<本机局域网 IPv4>",
        "替换",
        "路径：",
        "请求头：",
        "Content-Type",
        "Accept",
        "Streamable HTTP MCP 协议接入",
        "initialize",
        "Mcp-Session-Id",
    )

    @Test
    fun multiIpPromptIncludesOnlyConcreteEndpointsDeduplicated() {
        val prompt = EgmClientPrompt.build(
            addrs = listOf("127.0.0.1:39293", "192.168.1.5:39293", "127.0.0.1:39293"),
            port = 39293,
            path = "mcp",
            token = "egm_test_token",
        )
        assertEquals(
            """
            请帮我配置这个 MCP 服务（Streamable HTTP）：
            端点：
            http://127.0.0.1:39293/mcp
            http://192.168.1.5:39293/mcp
            端口：39293
            Authorization: Bearer egm_test_token
            """.trimIndent(),
            prompt,
        )
        assertFalse(prompt.contains("0.0.0.0"))
        assertEquals(1, Regex("(?m)^端口：39293$").findAll(prompt).count())
        assertEquals(1, Regex("端口：").findAll(prompt).count())
        forbiddenExtraText.forEach { assertFalse("不应包含 '$it': $prompt", prompt.contains(it)) }
    }

    @Test
    fun singleCustomIpHasMinimalExactOutput() {
        val prompt = EgmClientPrompt.build(
            addrs = listOf("192.168.1.5:39293"),
            port = 39293,
            path = "/mcp",
            token = "egm_token",
        )
        assertEquals(
            """
            请帮我配置这个 MCP 服务（Streamable HTTP）：
            端点：http://192.168.1.5:39293/mcp
            端口：39293
            Authorization: Bearer egm_token
            """.trimIndent(),
            prompt,
        )
        assertFalse(prompt.contains("127.0.0.1"))
        assertFalse(prompt.contains("0.0.0.0"))
        assertEquals(1, Regex("(?m)^端口：39293$").findAll(prompt).count())
        assertEquals(1, Regex("端口：").findAll(prompt).count())
        forbiddenExtraText.forEach { assertFalse("不应包含 '$it': $prompt", prompt.contains(it)) }
    }

    @Test
    fun wildcardAddressIsNeverEmitted() {
        // 0.0.0.0 已彻底移除：即使调用方传入也会被防御性过滤，绝不进入提示词。
        val prompt = EgmClientPrompt.build(
            addrs = listOf("0.0.0.0:41227", "127.0.0.1:41227", "0.0.0.0:41227"),
            port = 41227,
            path = "/mcp",
            token = "egm_token",
        )
        assertFalse(prompt.contains("0.0.0.0"))
        assertTrue(prompt.contains("端点：http://127.0.0.1:41227/mcp"))
        assertTrue(prompt.contains("端口：41227"))
        assertEquals(1, Regex("端口：").findAll(prompt).count())

        val onlyWildcard = EgmClientPrompt.build(
            addrs = listOf("0.0.0.0:41227"),
            port = 41227,
            path = "/mcp",
            token = "egm_token",
        )
        assertFalse(onlyWildcard.contains("0.0.0.0"))
        assertFalse(onlyWildcard.contains("端点："))
        assertTrue(onlyWildcard.contains("端口：41227"))
        assertTrue(onlyWildcard.contains("Authorization: Bearer egm_token"))
        assertEquals(1, Regex("端口：").findAll(onlyWildcard).count())
        forbiddenExtraText.forEach { assertFalse("不应包含 '$it': $onlyWildcard", onlyWildcard.contains(it)) }
    }

    @Test
    fun httpsSchemeEmitsHttpsEndpoints() {
        val prompt = EgmClientPrompt.build(
            addrs = listOf("192.168.1.5:39293"),
            port = 39293,
            path = "/mcp",
            token = "egm_token",
            scheme = "https",
        )
        assertTrue(prompt.contains("端点：https://192.168.1.5:39293/mcp"))
        assertFalse(prompt.contains("http://"))
    }

    @Test
    fun buildServerRequiresRunningServer() {
        val server = EgmServer.Builder().apply { token = "egm_test" }.build()
        val ex = assertThrows(EgmException::class.java) { EgmClientPrompt.build(server) }
        assertTrue(ex.message?.contains("未启动") == true)
    }
}
