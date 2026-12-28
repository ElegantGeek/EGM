package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [EgmServer.buildConfigJson] 网络配置序列化回归测试（0.6.0：`network.addresses` 具体 IPv4 列表）。
 *
 * Android 系统 `org.json` 的 `JSONObject.put(String, Object)` 对 Kotlin/Java List 会调用
 * `List.toString()`，把数组变成字符串而非 JSON 数组；本地 JVM 的 `org.json` 不暴露该差异，
 * 因此这里同时断言解析后的 JSON 类型为 [JSONArray] 与原始 JSON 文本中的数组形态。
 */
class EgmServerConfigJsonTest {

    @Test
    fun defaultConfigSerializesAddressesAsJsonArrayWithoutModeOrSelectedIps() {
        val builder = EgmServer.Builder().apply { token = "test-token" }
        val json = builder.build().buildConfigJson("test-token")
        val network = JSONObject(json).getJSONObject("network")

        assertFalse("不应再输出 network.mode: $json", network.has("mode"))
        assertFalse("不应再输出 network.selectedIps: $json", network.has("selectedIps"))
        val addresses = network.get("addresses")
        assertTrue("addresses 必须是 JSONArray，实际 ${addresses.javaClass}: $json", addresses is JSONArray)
        addresses as JSONArray
        assertEquals(1, addresses.length())
        assertTrue(addresses.get(0) is String)
        assertEquals("127.0.0.1", addresses.getString(0))
        assertTrue(json.contains("\"addresses\":[\"127.0.0.1\"]"))
        assertFalse(json.contains("\"addresses\":\"["))
        assertFalse(json.contains("0.0.0.0"))
        assertFalse(json.contains("\"mode\""))
    }

    @Test
    fun multipleAddressesAreDeduplicatedOrderedAndKeepArrayShape() {
        val builder = EgmServer.Builder().apply {
            bindAddresses = mutableListOf("192.168.1.5", "127.0.0.1", "192.168.1.5")
            token = "test-token"
        }
        val json = builder.build().buildConfigJson("test-token")
        val addresses = JSONObject(json).getJSONObject("network").get("addresses")

        assertTrue("addresses 必须是 JSONArray，实际 ${addresses.javaClass}: $json", addresses is JSONArray)
        addresses as JSONArray
        assertEquals(2, addresses.length())
        assertEquals("192.168.1.5", addresses.getString(0))
        assertEquals("127.0.0.1", addresses.getString(1))
        assertTrue(json.contains("\"addresses\":[\"192.168.1.5\",\"127.0.0.1\"]"))
        assertFalse(json.contains("\"addresses\":\"["))
    }

    @Test
    fun wildcardAndEmptyAddressesAreRejectedAtBuild() {
        val zero = try {
            EgmServer.Builder().apply { bindAddresses = mutableListOf("127.0.0.1", "0.0.0.0") }.build()
            null
        } catch (e: EgmException) {
            e
        }
        assertTrue("0.0.0.0 应被拒绝", zero != null && zero.message.orEmpty().contains("0.0.0.0"))
        val empty = try {
            EgmServer.Builder().apply { bindAddresses = mutableListOf() }.build()
            null
        } catch (e: EgmException) {
            e
        }
        assertTrue("空列表应被拒绝", empty != null && empty.message.orEmpty().contains("不能为空"))
    }
}
