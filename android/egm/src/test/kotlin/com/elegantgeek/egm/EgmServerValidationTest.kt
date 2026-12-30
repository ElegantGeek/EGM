package com.elegantgeek.egm

import org.junit.Assert.assertEquals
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

    // ---- 0.10.0 新增校验 ----

    @Test
    fun startRejectsNegativePageSize() {
        assertStartRejected({ pageSize = -1 }, "pageSize")
    }

    @Test
    fun startRejectsNegativeRateLimitBurst() {
        assertStartRejected({ rateLimitBurst = -1 }, "rateLimitBurst")
    }

    @Test
    fun startRejectsNegativeAndNanRateLimitRps() {
        assertStartRejected({ rateLimitRps = -1.0 }, "rateLimitRps")
        assertStartRejected({ rateLimitRps = Double.NaN }, "rateLimitRps")
    }

    @Test
    fun startRejectsZeroAuditCapacity() {
        assertStartRejected({ auditCapacity = 0 }, "auditCapacity")
    }

    @Test
    fun startRejectsZeroTaskPollIntervalAndTtl() {
        assertStartRejected({ taskPollIntervalMs = 0 }, "taskPollIntervalMs")
        assertStartRejected({ taskTtlMs = 0 }, "taskTtlMs")
    }

    @Test
    fun startRejectsInvalidTlsClientAuth() {
        assertStartRejected({ tlsClientAuth = "unknown" }, "tlsClientAuth")
    }

    @Test
    fun startRejectsTlsEnabledWithoutCertAndKeyPaths() {
        assertStartRejected({ tlsEnabled = true }, "tlsCertPath")
        assertStartRejected({ tlsEnabled = true; tlsCertPath = "/certs/cert.pem" }, "tlsKeyPath")
    }

    @Test
    fun startRejectsInvalidJwtAlgorithm() {
        assertStartRejected({ jwtAlgorithm = "NOPE" }, "jwtAlgorithm")
    }

    // ---- 0.10.1 对齐 Rust 校验 ----

    @Test
    fun startRejectsRateLimitEnabledWithoutPositiveRps() {
        assertStartRejected({ rateLimitEnabled = true; rateLimitRps = 0.0 }, "rateLimitRps")
    }

    @Test
    fun startRejectsJwtHs256WithoutSecret() {
        assertStartRejected({ jwtEnabled = true; jwtAlgorithm = "HS256" }, "jwtSecret")
    }

    @Test
    fun startRejectsJwtAsymmetricWithoutPublicKey() {
        assertStartRejected(
            { jwtEnabled = true; jwtAlgorithm = "RS256"; jwtPublicKeyPem = null },
            "jwtPublicKeyPem",
        )
    }

    @Test
    fun startRejectsTlsClientAuthWithoutClientCa() {
        assertStartRejected(
            {
                tlsEnabled = true
                tlsCertPath = "/certs/cert.pem"
                tlsKeyPath = "/certs/key.pem"
                tlsClientAuth = "require"
                tlsClientCaPath = null
            },
            "tlsClientCaPath",
        )
    }

    @Test
    fun startRejectsOauthProtectedResourceWithoutAuthorizationServers() {
        assertStartRejected(
            { oauthProtectedResource = EgmOAuthProtectedResource("https://r", emptyList()) },
            "authorizationServers",
        )
    }

    @Test
    fun startRejectsBlankPrincipalNameAndToken() {
        assertStartRejected(
            { principals = mutableListOf(EgmPrincipal("  ", "tok-a")) },
            "name",
        )
        assertStartRejected(
            { principals = mutableListOf(EgmPrincipal("alice", "  ")) },
            "token",
        )
    }

    @Test
    fun startRejectsDuplicatePrincipalNameAndToken() {
        assertStartRejected(
            {
                principals = mutableListOf(
                    EgmPrincipal("alice", "tok-a"),
                    EgmPrincipal("alice", "tok-b"),
                )
            },
            "name",
        )
        assertStartRejected(
            {
                principals = mutableListOf(
                    EgmPrincipal("alice", "tok-a"),
                    EgmPrincipal("bob", "tok-a"),
                )
            },
            "token",
        )
    }

    @Test
    fun auditTailReturnsEmptyBeforeStart() {
        val server = EgmServer.Builder().build()
        assertEquals(emptyList<Map<String, Any?>>(), server.auditTail(50))
    }
}
