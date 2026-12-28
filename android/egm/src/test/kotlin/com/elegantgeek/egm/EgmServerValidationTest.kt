package com.elegantgeek.egm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** build()/start() 同一校验口径回归：build 之后修改 Builder 字段，start 必须再次拒绝。 */
class EgmServerValidationTest {

    private fun assertStartRejected(mutate: EgmServer.Builder.() -> Unit, keyword: String) {
        val builder = EgmServer.Builder().apply {
            token = "test-token"
        }
        val server = builder.build()
        builder.mutate()
        try {
            server.start()
            fail("start() 应拒绝非法参数（$keyword）")
        } catch (e: EgmException) {
            assertTrue("异常消息应包含 '$keyword'，实际: ${e.message}", e.message.orEmpty().contains(keyword))
        }
        assertFalse("校验失败不应置为运行中", server.isRunning)
        assertEqualsNull(server.status())
        assertEqualsNull(server.port)
        assertEqualsNull(server.addr)
        assertEqualsNull(server.addrs)
    }

    private fun assertEqualsNull(actual: Any?) {
        assertTrue("失败后运行态应清理，实际: $actual", actual == null)
    }

    @Test
    fun startRejectsPortChangedAfterBuild() {
        assertStartRejected({ port = 70000 }, "port")
    }

    @Test
    fun startRejectsBlankOrRelativePathChangedAfterBuild() {
        assertStartRejected({ path = "" }, "path")
        assertStartRejected({ path = "mcp" }, "path")
    }

    @Test
    fun startRejectsInvalidBindAddressesAndConcurrencyChangedAfterBuild() {
        assertStartRejected({ bindAddresses = mutableListOf() }, "bindAddresses")
        assertStartRejected({ bindAddresses = mutableListOf("0.0.0.0") }, "0.0.0.0")
        assertStartRejected({ bindAddresses = mutableListOf("::1") }, "IPv4")
        assertStartRejected({ bindAddresses = mutableListOf("localhost") }, "IPv4")
        assertStartRejected({ maxConcurrent = 0 }, "maxConcurrent")
        assertStartRejected({ shutdownTimeoutMs = 0 }, "shutdownTimeoutMs")
    }
}
