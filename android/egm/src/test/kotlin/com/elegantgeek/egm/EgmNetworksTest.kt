package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Inet4Address
import java.net.InetAddress

/** [EgmNetworks] 字面量校验、过滤规则与网卡枚举的纯 JVM 单测（纯 IPv4）。 */
class EgmNetworksTest {

    @Test
    fun validateIpLiteralAcceptsV4() {
        assertEquals("192.168.1.5", EgmNetworks.validateIpLiteral("192.168.1.5"))
        assertEquals("10.0.0.1", EgmNetworks.validateIpLiteral(" 10.0.0.1 "))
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
            assertTrue("消息缺字段名: ${ex.message}", ex.message?.contains("networkMode.ips") == true)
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
            assertTrue("消息缺字段名: ${ex.message}", ex.message?.contains("networkMode.ips") == true)
            assertTrue("消息缺原值: ${ex.message}", ex.message?.contains(raw) == true)
        }
    }

    @Test
    fun selectableAddressFilterRules() {
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("127.0.0.1")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("169.254.1.1")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("0.0.0.0")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("224.0.0.1")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("255.255.255.255")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("::1")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("2001:db8::1")))
        assertTrue(EgmNetworks.isSelectableAddress(InetAddress.getByName("192.168.1.5")))
    }

    @Test
    fun listDoesNotExposeLoopbackOrLinkLocal() {
        val interfaces = EgmNetworks.list()
        val addresses = interfaces.flatMap { it.addresses }
        addresses.forEach { addr ->
            val raw = InetAddress.getByName(addr.address)
            assertTrue("应仅为 IPv4: ${addr.address}", raw is Inet4Address)
            assertFalse("回环地址不应出现: ${addr.address}", raw.isLoopbackAddress)
            assertFalse("链路本地地址不应出现: ${addr.address}", raw.isLinkLocalAddress)
            assertFalse("组播地址不应出现: ${addr.address}", raw.isMulticastAddress)
        }
    }

    @Test
    fun allAddressesContainsLoopbackAndIsV4() {
        val all = EgmNetworks.allAddresses()
        assertTrue(all.any { it.address == "127.0.0.1" })
        all.forEach { addr ->
            assertTrue("应仅为 IPv4: ${addr.address}", InetAddress.getByName(addr.address) is Inet4Address)
            assertFalse("不应出现 IPv6 回环: ${addr.address}", addr.address == "::1")
        }
    }
}
