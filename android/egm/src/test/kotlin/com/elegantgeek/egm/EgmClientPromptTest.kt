package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmClientPrompt] 纯 JVM 单测：固定头 + 端点 + 单独一次端口行 + Authorization 的极简提示词。 */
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
    fun selectedPromptIncludesOnlySelectedEndpointsDeduplicated() {
        val prompt = EgmClientPrompt.build(
            mode = "selected",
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
        assertFalse(prompt.contains("10.0.0.1"))
        assertEquals(1, Regex("(?m)^端口：39293$").findAll(prompt).count())
        assertEquals(1, Regex("端口：").findAll(prompt).count())
        forbiddenExtraText.forEach { assertFalse("不应包含 '$it': $prompt", prompt.contains(it)) }
    }

    @Test
    fun selectedPromptSingleCustomIpHasMinimalExactOutput() {
        val prompt = EgmClientPrompt.build(
            mode = "selected",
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
    fun allPromptWildcardHasMinimalExactOutput() {
        val prompt = EgmClientPrompt.build(
            mode = "all",
            addrs = listOf("0.0.0.0:41227"),
            port = 41227,
            path = "/mcp",
            token = "egm_all_token",
        )
        assertEquals(
            """
            请帮我配置这个 MCP 服务（Streamable HTTP）：
            端点：http://0.0.0.0:41227/mcp
            端口：41227
            Authorization: Bearer egm_all_token
            """.trimIndent(),
            prompt,
        )
        assertFalse(prompt.contains("127.0.0.1"))
        assertFalse(prompt.contains("192.168."))
        assertTrue(prompt.contains("http://0.0.0.0:41227/mcp"))
        assertEquals(1, Regex("(?m)^端口：41227$").findAll(prompt).count())
        assertEquals(1, Regex("端口：").findAll(prompt).count())
        forbiddenExtraText.forEach { assertFalse("不应包含 '$it': $prompt", prompt.contains(it)) }
    }

    @Test
    fun pureOverloadIgnoresModeAndUsesAddrsOnly() {
        val allModeWithConcreteAddr = EgmClientPrompt.build(
            mode = "all",
            addrs = listOf("192.168.1.5:39293"),
            port = 39293,
            path = "/mcp",
            token = "egm_token",
        )
        assertTrue(allModeWithConcreteAddr.contains("端点：http://192.168.1.5:39293/mcp"))
        assertTrue(allModeWithConcreteAddr.contains("端口：39293"))
        assertEquals(1, Regex("端口：").findAll(allModeWithConcreteAddr).count())
        assertFalse(allModeWithConcreteAddr.contains("0.0.0.0"))
        assertFalse(allModeWithConcreteAddr.contains("网络模式"))

        val selectedModeWithWildcard = EgmClientPrompt.build(
            mode = "selected",
            addrs = listOf("0.0.0.0:41227"),
            port = 41227,
            path = "/mcp",
            token = "egm_token",
        )
        assertTrue(selectedModeWithWildcard.contains("端点：http://0.0.0.0:41227/mcp"))
        assertTrue(selectedModeWithWildcard.contains("端口：41227"))
        assertEquals(1, Regex("端口：").findAll(selectedModeWithWildcard).count())
        assertFalse(selectedModeWithWildcard.contains("127.0.0.1"))
        assertFalse(selectedModeWithWildcard.contains("<本机局域网 IPv4>"))
        assertFalse(selectedModeWithWildcard.contains("网络模式"))
    }

    @Test
    fun buildServerRequiresRunningServer() {
        val server = EgmServer.Builder().apply { token = "egm_test" }.build()
        val ex = assertThrows(EgmException::class.java) { EgmClientPrompt.build(server) }
        assertTrue(ex.message?.contains("未启动") == true)
    }
}