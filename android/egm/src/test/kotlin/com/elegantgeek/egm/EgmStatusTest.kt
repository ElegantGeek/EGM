package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmStatus.fromJson] 字段契约独立单测（含 running/status 双口径、addrs 回退；0.6.0 无 mode）。 */
class EgmStatusTest {

    @Test
    fun runningStatusParsesCoreFields() {
        val raw = """{"status":"running","running":true,"name":"t","version":"0.6.0","transport":"streamable-http","addr":"127.0.0.1","port":39293,"addrs":["127.0.0.1:39293","192.168.1.5:39293"],"path":"/mcp","tools":["echo"],"concurrentRequests":0}"""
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
