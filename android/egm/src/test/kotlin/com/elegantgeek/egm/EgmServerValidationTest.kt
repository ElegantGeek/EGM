package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket

/**
 * 校验单一真源回归：Builder.build()/EgmServer.start() 均调用 JNI `validateConfig`（Rust schema+validate），
 * build 后修改 Builder 字段，start 必须再次拒绝；Kotlin 不再维护重复规则。
 */
class EgmServerValidationTest {

    private fun assertStartRejected(mutate: EgmServer.Builder.() -> Unit, keyword: String) {
        val builder = EgmServer.Builder().apply { token = "test-token" }
        val server = builder.build()
        builder.mutate()
        try {
            server.start()
            fail("start() 应拒绝非法参数（$keyword）")
        } catch (e: EgmException) {
            assertTrue("异常消息应包含 '$keyword'，实际: ${e.message}", e.message.orEmpty().contains(keyword, ignoreCase = true))
        }
        assertFalse("校验失败不应置为运行中", server.isRunning)
        assertEquals(null, server.status())
        assertEquals(null, server.port)
        assertEquals(null, server.addr)
        assertEquals(null, server.addrs)
    }

    @Test
    fun startRejectsPortChangedAfterBuild() = assertStartRejected({ port = 70000 }, "port")

    @Test
    fun startRejectsBlankOrRelativePathChangedAfterBuild() {
        assertStartRejected({ path = "" }, "path")
        assertStartRejected({ path = "mcp" }, "path")
    }

    @Test
    fun startRejectsInvalidBindAddressesAndConcurrency() {
        assertStartRejected({ bindAddresses = mutableListOf("0.0.0.0") }, "0.0.0.0")
        assertStartRejected({ bindAddresses = mutableListOf("::1") }, "IPv4")
        assertStartRejected({ bindAddresses = mutableListOf("localhost") }, "IPv4")
        assertStartRejected({ maxConcurrent = 0 }, "maxConcurrent")
    }

    @Test
    fun emptyBindAddressesValidateAndStartStaysStoppedWithoutError() {
        val builder = EgmServer.Builder().apply {
            token = "test-token"
            bindAddresses = mutableListOf()
        }
        // validate / build 合法（空列表 = 0 项，不自动回填）。
        builder.validate()
        val server = builder.build()
        assertEquals(emptyList<String>(), server.bindAddresses)
        // 空列表 start 不监听、不抛异常、保持停止。
        server.start()
        assertFalse("空 bindAddresses 启动后必须保持停止", server.isRunning)
        assertEquals(null, server.status())
        assertEquals(null, server.port)
        assertEquals(null, server.addr)
        assertEquals(null, server.addrs)
        // 停止态调用 stop/destroy 幂等安全；工具列表仍可读取。
        server.stop()
        server.destroy()
        assertFalse(server.isRunning)
    }

    @Test
    fun advancedConfigEmptyAddressesAlsoStaysStopped() {
        val builder = EgmServer.Builder().apply {
            token = "test-token"
            advancedConfigJson = """{"network":{"addresses":[]}}"""
        }
        val server = builder.build()
        server.start()
        assertFalse("advancedConfigJson 覆盖为空地址列表也必须保持停止", server.isRunning)
        assertEquals(null, server.status())
        server.destroy()
    }

    @Test
    fun savingEmptyBindAddressesWhileRunningAutoStopsAndReleasesPort() {
        val builder = EgmServer.Builder().apply { token = "test-token" }
        val server = builder.build()
        server.start()
        assertTrue("初始配置应启动", server.isRunning)
        val oldPort = server.port ?: error("expected running port")
        val oldAddr = server.addr
        assertTrue(server.listTools().isEmpty())

        // 运行中保存空 bindAddresses 再 start：自动停服、清理旧监听与 native 句柄，不抛异常、不自动回填。
        builder.bindAddresses = mutableListOf()
        server.start()
        assertFalse("空列表保存后必须停止", server.isRunning)
        assertEquals(null, server.status())
        assertEquals(null, server.port)
        assertEquals(null, server.addr)
        assertEquals(null, server.addrs)
        assertEquals(emptyList<String>(), server.bindAddresses)
        try {
            server.setToolEnabled("anything", false)
            fail("停服后动态 API 应抛 EgmException")
        } catch (e: EgmException) {
            assertTrue(e.message.orEmpty().contains("未运行"))
        }
        val socket = Socket()
        try {
            socket.connect(InetSocketAddress(oldAddr ?: "127.0.0.1", oldPort), 1000)
            fail("自动停服后旧端口 $oldPort 仍被占用")
        } catch (_: IOException) {
            // 预期：旧监听已释放
        } finally {
            socket.close()
        }
        // 仍为空地址时再次 start 保持停止且不报错。
        server.start()
        assertFalse(server.isRunning)
        server.destroy()
    }

    @Test
    fun startRejectsNegativePageSize() = assertStartRejected({ pageSize = -1 }, "pageSize")

    @Test
    fun startRejectsAdvancedEnterpriseConfigViolations() {
        assertStartRejected({ advancedConfigJson = """{"rateLimit":{"enabled":true,"requestsPerSecond":0}}""" }, "requestsPerSecond")
        assertStartRejected({ advancedConfigJson = """{"rateLimit":{"enabled":true,"requestsPerSecond":1,"burst":-1}}""" }, "burst")
        assertStartRejected({ advancedConfigJson = """{"audit":{"enabled":true,"capacity":0}}""" }, "capacity")
        assertStartRejected({ advancedConfigJson = """{"tasks":{"enabled":true,"pollIntervalMs":0}}""" }, "pollIntervalMs")
        assertStartRejected({ advancedConfigJson = """{"tls":{"enabled":true,"clientAuth":"unknown"}}""" }, "clientAuth")
        assertStartRejected({ advancedConfigJson = """{"tls":{"enabled":true}}""" }, "certPath")
        assertStartRejected({ advancedConfigJson = """{"tls":{"enabled":true,"certPath":"/c","keyPath":"/k","clientAuth":"require"}}""" }, "clientCaPath")
        assertStartRejected({ advancedConfigJson = """{"auth":{"jwt":{"enabled":true,"algorithm":"NOPE"}}}""" }, "algorithm")
        assertStartRejected({ advancedConfigJson = """{"auth":{"jwt":{"enabled":true,"algorithm":"HS256"}}}""" }, "secret")
        assertStartRejected({ advancedConfigJson = """{"auth":{"jwt":{"enabled":true,"algorithm":"RS256"}}}""" }, "publicKeyPem")
        assertStartRejected({ advancedConfigJson = """{"oauth":{"protectedResource":{"resource":"https://r","authorizationServers":[]}}}""" }, "authorizationServers")
        assertStartRejected({ advancedConfigJson = """{"auth":{"principals":[{"name":"  ","token":"t"}]}}""" }, "name")
        assertStartRejected({ advancedConfigJson = """{"auth":{"principals":[{"name":"a","token":"  "}]}}""" }, "token")
        assertStartRejected({ advancedConfigJson = """{"auth":{"principals":[{"name":"a","token":"t1"},{"name":"a","token":"t2"}]}}""" }, "duplicate")
        assertStartRejected({ advancedConfigJson = """{"auth":{"principals":[{"name":"a","token":"t1"},{"name":"b","token":"t1"}]}}""" }, "duplicate")
    }

    @Test
    fun startRejectsRemovedDeadSessionKeys() {
        assertStartRejected({ advancedConfigJson = """{"session":{"idleTimeoutMs":120000}}""" }, "idleTimeoutMs")
        assertStartRejected({ advancedConfigJson = """{"session":{"shutdownTimeoutMs":10000}}""" }, "shutdownTimeoutMs")
    }
}
