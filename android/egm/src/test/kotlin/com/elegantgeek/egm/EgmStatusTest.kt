package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmStatus.fromJson] 字段契约独立单测（含 running/status 双口径、addrs 回退；无 mode）。 */
class EgmStatusTest {

    @Test
    fun runningStatusParsesCoreFields() {
        val raw = """{"status":"running","running":true,"name":"t","version":"0.9.0","transport":"streamable-http","addr":"127.0.0.1","port":39293,"addrs":["127.0.0.1:39293","192.168.1.5:39293"],"path":"/mcp","tools":["echo"],"concurrentRequests":0}"""
        val st = EgmStatus.fromJson(raw)
        assertTrue(st.running)
        assertEquals("127.0.0.1", st.addr)
        assertEquals(39293, st.port)
        assertEquals(listOf("127.0.0.1:39293", "192.168.1.5:39293"), st.addrs)
        assertEquals("/mcp", st.path)
        assertEquals(listOf("echo"), st.tools)
        assertEquals(raw, st.raw)
        assertFalse(st.addrs.any { it.contains("0.0.0.0") })
    }

    @Test
    fun unrunJniStatusUsesRunningFalseAndEmptyDefaults() {
        val st = EgmStatus.fromJson("""{"running":false,"registered":["echo"]}""")
        assertFalse(st.running)
        assertEquals(null, st.addr)
        assertEquals(null, st.port)
        assertTrue(st.addrs.isEmpty())
        assertEquals(null, st.path)
        assertTrue(st.tools.isEmpty())
        // 0.10.0 新字段在旧 JSON 上向后兼容：null / false / null
        assertEquals(null, st.scheme)
        assertFalse(st.tls)
        assertEquals(null, st.capabilities)
        assertEquals(null, st.metrics)
        assertEquals(null, st.audit)
        assertEquals(null, st.security)
    }

    @Test
    fun parses0100SchemeTlsAndNestedMaps() {
        val raw = """{"status":"running","running":true,"scheme":"https","tls":true,
            "capabilities":{"tools":true,"logging":true},
            "metrics":{"requests":3,"errors":0},
            "audit":{"enabled":true,"size":2},
            "security":{"jwt":{"algorithm":"RS256"}},
            "addr":"10.0.0.2","port":4000,"addrs":["10.0.0.2:4000"],"path":"/mcp","tools":["t"]}"""
        val st = EgmStatus.fromJson(raw)
        assertEquals("https", st.scheme)
        assertTrue(st.tls)
        assertEquals(mapOf("tools" to true, "logging" to true), st.capabilities)
        assertEquals(mapOf("requests" to 3, "errors" to 0), st.metrics)
        assertEquals(mapOf("enabled" to true, "size" to 2), st.audit)
        assertEquals(mapOf("jwt" to mapOf("algorithm" to "RS256")), st.security)
    }

    @Test
    fun httpsSchemeImpliesTlsEvenWithoutTlsFlag() {
        val st = EgmStatus.fromJson("""{"status":"running","scheme":"https","addr":"10.0.0.2","port":4000}""")
        assertEquals("https", st.scheme)
        assertTrue(st.tls)
    }

    @Test
    fun plainHttpSchemeKeepsTlsFalse() {
        val st = EgmStatus.fromJson("""{"status":"running","scheme":"http","addr":"10.0.0.2","port":4000}""")
        assertEquals("http", st.scheme)
        assertFalse(st.tls)
    }

    @Test
    fun addrsFallsBackToAddrAndPortWhenMissing() {
        val st = EgmStatus.fromJson("""{"status":"running","addr":"127.0.0.2","port":7310}""")
        assertTrue(st.running)
        assertEquals(listOf("127.0.0.2:7310"), st.addrs)
        assertTrue(EgmStatus.fromJson("""{"status":"running","addr":"127.0.0.2"}""").addrs.isEmpty())
    }

    @Test
    fun blankStringsAndStoppedStatusNormalizeToNullAndFalse() {
        val st = EgmStatus.fromJson("""{"status":"stopped","addr":"","port":null,"path":"","tools":["a",""]}""")
        assertFalse(st.running)
        assertEquals(null, st.addr)
        assertEquals(null, st.port)
        assertEquals(null, st.path)
        assertEquals(listOf("a", ""), st.tools)
    }

    @Test
    fun legacyModeFieldIsIgnored() {
        // 旧状态若仍带 mode 字段：忽略，不进入 EgmStatus（数据类已无 mode 属性）。
        val st = EgmStatus.fromJson("""{"status":"running","addr":"127.0.0.1","port":7310,"addrs":["127.0.0.1:7310"],"mode":"all"}""")
        assertTrue(st.running)
        assertEquals(listOf("127.0.0.1:7310"), st.addrs)
        assertTrue(
            "EgmStatus 不应再暴露 mode 属性",
            EgmStatus::class.java.methods.none { it.name == "getMode" },
        )
    }
}
