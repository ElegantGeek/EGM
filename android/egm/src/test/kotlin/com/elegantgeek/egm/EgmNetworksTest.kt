package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

/** [EgmNetworks] 字面量校验、过滤规则与网卡枚举的纯 JVM 单测。 */
class EgmNetworksTest {

    @Test
    fun validateIpLiteralAcceptsV4AndV6() {
        assertEquals("192.168.1.5", EgmNetworks.validateIpLiteral("192.168.1.5"))
        assertEquals("10.0.0.1", EgmNetworks.validateIpLiteral(" 10.0.0.1 "))
        assertEquals("2001:db8:0:0:0:0:0:1", EgmNetworks.validateIpLiteral("2001:db8::1"))
        assertEquals("0:0:0:0:0:0:0:1", EgmNetworks.validateIpLiteral("[::1]"))
    }

    @Test
    fun validateIpLiteralRejectsSpecialAndHostname() {
        val rejected = listOf(
            "0.0.0.0",
            "::",
            "fe80::1",
            "169.254.1.1",
            "224.0.0.1",
            "255.255.255.255",
            "example.com",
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
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("fe80::1")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("169.254.1.1")))
        assertFalse(EgmNetworks.isSelectableAddress(InetAddress.getByName("0.0.0.0")))
        assertTrue(EgmNetworks.isSelectableAddress(InetAddress.getByName("192.168.1.5")))
        assertTrue(EgmNetworks.isSelectableAddress(InetAddress.getByName("2001:db8::1")))
    }

    @Test
    fun listDoesNotExposeLoopbackOrLinkLocal() {
        val interfaces = EgmNetworks.list()
        val addresses = interfaces.flatMap { it.addresses }
        addresses.forEach { addr ->
            val raw = InetAddress.getByName(addr.address)
            assertFalse("回环地址不应出现: ${addr.address}", raw.isLoopbackAddress)
            assertFalse("链路本地地址不应出现: ${addr.address}", raw.isLinkLocalAddress)
            assertFalse("组播地址不应出现: ${addr.address}", raw.isMulticastAddress)
        }
    }

    @Test
    fun allAddressesContainsLoopback() {
        val all = EgmNetworks.allAddresses()
        assertTrue(all.any { it.address == "127.0.0.1" })
    }
}
