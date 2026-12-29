package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Inet4Address
import java.net.InetAddress

/** [EgmNetworks] 字面量校验、统一 IPv4 枚举的纯 JVM 单测。 */
class EgmNetworksTest {

    @Test
    fun validateIpLiteralAcceptsV4IncludingLoopbackValue() {
        assertEquals("192.168.1.5", EgmNetworks.validateIpLiteral("192.168.1.5"))
        assertEquals("10.0.0.1", EgmNetworks.validateIpLiteral(" 10.0.0.1 "))
        assertEquals("127.0.0.1", EgmNetworks.validateIpLiteral("127.0.0.1"))
        assertEquals("127.0.0.2", EgmNetworks.validateIpLiteral("127.0.0.2"))
    }

    @Test
    fun validateIpLiteralRejectsSpecialV4AndHostname() {
        val rejected = listOf(
            "0.0.0.0",
            "169.254.1.1",
            "224.0.0.1",
            "255.255.255.255",
            "example.com",
            "not-an-ip",
        )
        rejected.forEach { raw ->
            val ex = assertThrows(EgmException::class.java) { EgmNetworks.validateIpLiteral(raw) }
            assertTrue("消息缺字段名: ${ex.message}", ex.message?.contains("bindAddresses") == true)
            assertTrue("消息缺原值: ${ex.message}", ex.message?.contains(raw) == true)
        }
    }

    @Test
    fun validateIpLiteralRejectsV6Literals() {
        val rejected = listOf(
            "::",
            "::1",
            "fe80::1",
            "2001:db8::1",
            "[::1]",
        )
        rejected.forEach { raw ->
            val ex = assertThrows(EgmException::class.java) { EgmNetworks.validateIpLiteral(raw) }
            assertTrue("消息缺字段名: ${ex.message}", ex.message?.contains("bindAddresses") == true)
            assertTrue("消息缺原值: ${ex.message}", ex.message?.contains(raw) == true)
        }
    }

    @Test
    fun selectableAddressFilterRulesKeepLoopbackAsPlainOption() {
        assertTrue(EgmNetworks.isSelectableAddress(InetAddress.getByName("127.0.0.1")))
        assertTrue(EgmNetworks.isSelectableAddress(InetAddress.getByName("127.0.0.2")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("169.254.1.1")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("0.0.0.0")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("224.0.0.1")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("255.255.255.255")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("::1")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("2001:db8::1")))
        assertTrue(EgmNetworks.isSelectableAddress(InetAddress.getByName("192.168.1.5")))
    }

    @Test
    fun listIsUnifiedSelectableV4ContainsLoopbackAsPlainOption() {
        val interfaces = EgmNetworks.list()
        val addresses = interfaces.flatMap { it.addresses }
        assertTrue("统一列表必须包含 127.0.0.1", addresses.any { it.address == "127.0.0.1" })
        assertEquals(
            "地址去重后不应重复",
            addresses.size,
            addresses.map { it.address }.distinct().size,
        )
        assertEquals(
            "127.0.0.1 只应出现一次",
            1,
            addresses.count { it.address == "127.0.0.1" },
        )
        // 127.0.0.1 只是普通地址项：与其它项同构（仅 address/interfaceName/displayName，无回环专用字段）。
        val loopback = addresses.first { it.address == "127.0.0.1" }
        assertEquals("127.0.0.1", loopback.address)
        assertTrue(loopback.displayName.isNotEmpty())
        assertEquals(
            "EgmNetworkAddress 不应有 isLoopback 等回环专用字段",
            emptyList<String>(),
            EgmNetworkAddress::class.java.declaredFields.map { it.name }.filter { it.contains("loopback", ignoreCase = true) },
        )
        assertEquals(
            "127.0.0.1 项应与普通三项构造完全等价",
            EgmNetworkAddress("127.0.0.1", loopback.interfaceName, loopback.displayName),
            loopback,
        )
        assertTrue("统一列表不得出现 0.0.0.0", addresses.none { it.address == "0.0.0.0" })
        addresses.forEach { addr ->
            val raw = InetAddress.getByName(addr.address)
            assertTrue("应仅为 IPv4: ${addr.address}", raw is Inet4Address)
            assertTrue("应为可选地址: ${addr.address}", EgmNetworks.isSelectableAddress(raw))
            assertFalse("不应出现未指定地址: ${addr.address}", raw.isAnyLocalAddress)
            assertFalse("不应出现链路本地地址: ${addr.address}", raw.isLinkLocalAddress)
            assertFalse("不应出现组播地址: ${addr.address}", raw.isMulticastAddress)
        }
    }

    @Test
    fun validateBindAddressesAcceptsMultiIpsDedupesPreservingOrder() {
        assertEquals(
            listOf("127.0.0.1", "192.168.1.5", "10.0.0.2"),
            EgmNetworks.validateBindAddresses(
                listOf("127.0.0.1", " 192.168.1.5 ", "127.0.0.1", "10.0.0.2", "192.168.1.5"),
            ),
        )
        assertEquals(listOf("127.0.0.1"), EgmNetworks.validateBindAddresses(listOf("127.0.0.1")))
    }

    @Test
    fun validateBindAddressesRejectsEmptyListWithBuilderMessage() {
        val ex = assertThrows(EgmException::class.java) { EgmNetworks.validateBindAddresses(emptyList()) }
        val msg = ex.message.orEmpty()
        assertTrue("消息缺字段名: $msg", msg.contains("builder.bindAddresses"))
        assertTrue("消息缺提示: $msg", msg.contains("不能为空") && msg.contains("至少需要一个具体 IPv4 地址"))
        assertTrue("消息缺实际列表: $msg", msg.contains("实际 []"))
    }

    @Test
    fun validateBindAddressesRejectsUnspecifiedAndInvalidEntries() {
        val cases = mapOf(
            listOf("0.0.0.0") to "0.0.0.0",
            listOf("127.0.0.1", "0.0.0.0") to "0.0.0.0",
            listOf("::1") to "::1",
            listOf("[127.0.0.1]") to "[127.0.0.1]",
            listOf("localhost") to "localhost",
            listOf("192.168.1.5", "169.254.1.1") to "169.254.1.1",
        )
        cases.forEach { (input, bad) ->
            val ex = assertThrows(EgmException::class.java) { EgmNetworks.validateBindAddresses(input) }
            val msg = ex.message.orEmpty()
            assertTrue("消息缺字段名: $msg", msg.contains("bindAddresses"))
            assertTrue("消息缺非法项 $bad: $msg", msg.contains(bad))
        }
    }

    @Test
    fun builderEmptyListErrorMatchesValidateBindAddresses() {
        val fromApi = assertThrows(EgmException::class.java) { EgmNetworks.validateBindAddresses(emptyList()) }.message
        val fromBuilder = assertThrows(EgmException::class.java) {
            EgmServer.Builder().apply { bindAddresses = mutableListOf() }.build()
        }.message
        assertEquals("Builder 与 validateBindAddresses 空列表报错文案应一致", fromApi, fromBuilder)
    }

    @Test
    fun networkAddressEndpointFormatsIpv4Url() {
        val addr = EgmNetworkAddress("192.168.1.5", "wlan0", "wlan0")
        assertEquals("http://192.168.1.5:39293/mcp", addr.endpoint(39293, "/mcp"))
        assertEquals("http://192.168.1.5:39293/mcp", addr.endpoint(39293, "mcp"))
    }
}