package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [EgmServer.buildConfigJson] 网络配置序列化回归测试。
 *
 * Android 系统 `org.json` 的 `JSONObject.put(String, Object)` 对 Kotlin/Java List 会调用
 * `List.toString()`，把 `selectedIps` 变成字符串而非数组；本地 JVM 的 `org.json` 不暴露该差异，
 * 因此这里同时断言解析后的 JSON 类型为 [JSONArray] 与原始 JSON 文本中的数组形态。
 */
class EgmServerConfigJsonTest {

    @Test
    fun selectedSingleIpSerializesSelectedIpsAsJsonArray() {
        val builder = EgmServer.Builder().apply {
            networkMode = EgmNetworkMode.Selected(listOf("127.0.0.1"))
            token = "test-token"
        }
        val json = builder.build().buildConfigJson("test-token")
        val network = JSONObject(json).getJSONObject("network")

        assertEquals("selected", network.getString("mode"))
        val selected = network.get("selectedIps")
        assertTrue("selectedIps 必须是 JSONArray，实际 ${selected.javaClass}: $json", selected is JSONArray)
        selected as JSONArray
        assertEquals(1, selected.length())
        assertTrue(selected.get(0) is String)
        assertEquals("127.0.0.1", selected.getString(0))
        assertTrue(json.contains("\"selectedIps\":[\"127.0.0.1\"]"))
        assertFalse(json.contains("\"selectedIps\":\"["))
    }

    @Test
    fun selectedMultipleIpsAreDeduplicatedAndKeepArrayShape() {
        val builder = EgmServer.Builder().apply {
            networkMode = EgmNetworkMode.Selected(
                listOf("192.168.1.5", "127.0.0.1", "192.168.1.5"),
            )
            token = "test-token"
        }
        val json = builder.build().buildConfigJson("test-token")
        val selected = JSONObject(json).getJSONObject("network").get("selectedIps")

        assertTrue("selectedIps 必须是 JSONArray，实际 ${selected.javaClass}: $json", selected is JSONArray)
        selected as JSONArray
        assertEquals(2, selected.length())
        assertEquals("192.168.1.5", selected.getString(0))
        assertEquals("127.0.0.1", selected.getString(1))
        assertTrue(json.contains("\"selectedIps\":[\"192.168.1.5\",\"127.0.0.1\"]"))
        assertFalse(json.contains("\"selectedIps\":\"["))
    }

    @Test
    fun allModeDoesNotEmitSelectedIps() {
        val builder = EgmServer.Builder().apply {
            networkMode = EgmNetworkMode.All
            token = "test-token"
        }
        val json = builder.build().buildConfigJson("test-token")
        val network = JSONObject(json).getJSONObject("network")

        assertEquals("all", network.getString("mode"))
        assertFalse("All 模式不应发送 selectedIps: $json", network.has("selectedIps"))
        assertFalse("All 模式原始 JSON 不应出现 selectedIps: $json", json.contains("selectedIps"))
    }
}
