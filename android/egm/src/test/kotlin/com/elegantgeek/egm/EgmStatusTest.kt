package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmStatus.fromJson] 字段契约独立单测（含 running/status 双口径与 addrs 回退）。 */
class EgmStatusTest {

    @Test
    fun runningStatusParsesCoreFields() {
        val raw = """{"status":"running","running":true,"name":"t","version":"0.5.2","transport":"streamable-http","mode":"selected","addr":"127.0.0.1","port":39293,"addrs":["127.0.0.1:39293"],"path":"/mcp","tools":["echo"],"concurrentRequests":0}"""
        val st = EgmStatus.fromJson(raw)
        assertTrue(st.running)
        assertEquals("127.0.0.1", st.addr)
        assertEquals(39293, st.port)
        assertEquals(listOf("127.0.0.1:39293"), st.addrs)
        assertEquals("selected", st.mode)
        assertEquals("/mcp", st.path)
        assertEquals(listOf("echo"), st.tools)
        assertEquals(raw, st.raw)
    }

    @Test
    fun unrunJniStatusUsesRunningFalseAndEmptyDefaults() {
        val st = EgmStatus.fromJson("""{"running":false,"registered":["echo"]}""")
        assertFalse(st.running)
        assertEquals(null, st.addr)
        assertEquals(null, st.port)
        assertTrue(st.addrs.isEmpty())
        assertEquals(null, st.mode)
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
        val st = EgmStatus.fromJson("""{"status":"stopped","addr":"","port":null,"mode":"","path":"","tools":["a",""]}""")
        assertFalse(st.running)
        assertEquals(null, st.addr)
        assertEquals(null, st.port)
        assertEquals(null, st.mode)
        assertEquals(null, st.path)
        assertEquals(listOf("a", ""), st.tools)
    }
}
