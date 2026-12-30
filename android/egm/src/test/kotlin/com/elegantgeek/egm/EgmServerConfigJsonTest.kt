package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [EgmServer.buildConfigJson] 网络配置序列化回归测试（`network.addresses` 具体 IPv4 列表）。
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

    @Test
    fun new0100ConfigBlocksMapToExpectedJsonKeys() {
        val builder = EgmServer.Builder().apply {
            pageSize = 20
            elicitationEnabled = false
            loggingEnabled = false
            idleTimeoutMs = 120_000
            allowedOrigins = mutableListOf("https://example.com")
            whitelistPaths = mutableListOf("/mcp")
            rateLimitEnabled = true
            rateLimitRps = 2.5
            rateLimitBurst = 6
            rateLimitPerToken = false
            auditEnabled = true
            auditCapacity = 32
            auditPersistPath = "/tmp/egm-audit.jsonl"
            taskPollIntervalMs = 250
            taskTtlMs = 60_000
            tlsEnabled = true
            tlsCertPath = "/certs/cert.pem"
            tlsKeyPath = "/certs/key.pem"
            tlsClientCaPath = "/certs/ca.pem"
            tlsClientAuth = "require"
            jwtEnabled = true
            jwtAlgorithm = "RS256"
            jwtPublicKeyPem = "PEM"
            jwtIssuer = "iss"
            jwtAudience = "aud"
            jwtScopeClaim = "roles"
            jwtLeewaySecs = 60
            principals = mutableListOf(EgmPrincipal("alice", "tok-alice", listOf("tools:*")))
            oauthProtectedResource = EgmOAuthProtectedResource(
                resource = "https://r",
                authorizationServers = listOf("https://auth"),
                scopesSupported = listOf("openid"),
            )
        }
        val root = JSONObject(builder.build().buildConfigJson("tok"))

        assertEquals(20, root.getJSONObject("pagination").getInt("pageSize"))
        assertFalse(root.getJSONObject("elicitation").getBoolean("enabled"))
        assertFalse(root.getJSONObject("logging").getBoolean("enabled"))
        assertEquals(120_000, root.getJSONObject("session").getInt("idleTimeoutMs"))

        val access = root.getJSONObject("access")
        assertEquals(
            listOf("https://example.com"),
            access.getJSONArray("allowedOrigins").toPlainList(),
        )
        assertEquals(listOf("/mcp"), access.getJSONArray("whitelistPaths").toPlainList())

        val rl = root.getJSONObject("rateLimit")
        assertTrue(rl.getBoolean("enabled"))
        assertEquals(2.5, rl.getDouble("requestsPerSecond"), 1e-9)
        assertEquals(6, rl.getInt("burst"))
        assertFalse(rl.getBoolean("perToken"))

        val audit = root.getJSONObject("audit")
        assertTrue(audit.getBoolean("enabled"))
        assertEquals(32, audit.getInt("capacity"))
        assertEquals("/tmp/egm-audit.jsonl", audit.getString("persistPath"))

        val tasks = root.getJSONObject("tasks")
        assertEquals(250, tasks.getInt("pollIntervalMs"))
        assertEquals(60_000, tasks.getInt("ttlMs"))

        val tls = root.getJSONObject("tls")
        assertTrue(tls.getBoolean("enabled"))
        assertEquals("/certs/cert.pem", tls.getString("certPath"))
        assertEquals("/certs/key.pem", tls.getString("keyPath"))
        assertEquals("/certs/ca.pem", tls.getString("clientCaPath"))
        assertEquals("require", tls.getString("clientAuth"))

        val jwt = root.getJSONObject("auth").getJSONObject("jwt")
        assertTrue(jwt.getBoolean("enabled"))
        assertEquals("RS256", jwt.getString("algorithm"))
        assertEquals("PEM", jwt.getString("publicKeyPem"))
        assertEquals("iss", jwt.getString("issuer"))
        assertEquals("aud", jwt.getString("audience"))
        assertEquals("roles", jwt.getString("scopeClaim"))
        assertEquals(60, jwt.getLong("leewaySecs"))

        val principals = root.getJSONObject("auth").getJSONArray("principals")
        assertEquals(1, principals.length())
        val p0 = principals.getJSONObject(0)
        assertEquals("alice", p0.getString("name"))
        assertEquals("tok-alice", p0.getString("token"))
        assertEquals(listOf("tools:*"), p0.getJSONArray("scopes").toPlainList())

        val pr = root.getJSONObject("oauth").getJSONObject("protectedResource")
        assertEquals("https://r", pr.getString("resource"))
        assertEquals(listOf("https://auth"), pr.getJSONArray("authorizationServers").toPlainList())
        assertEquals(listOf("openid"), pr.getJSONArray("scopesSupported").toPlainList())
    }

    @Test
    fun auditPersistPathOmittedWhenBlankOrNull() {
        val nullPath = EgmServer.Builder().apply {
            auditEnabled = true
            auditPersistPath = null
        }.build().buildConfigJson("tok")
        val auditNull = JSONObject(nullPath).getJSONObject("audit")
        assertFalse(auditNull.has("persistPath"))

        val blankPath = EgmServer.Builder().apply {
            auditEnabled = true
            auditPersistPath = "   "
        }.build().buildConfigJson("tok")
        val auditBlank = JSONObject(blankPath).getJSONObject("audit")
        assertFalse(auditBlank.has("persistPath"))
    }

    @Test
    fun defaultConfigOmitsNewOptionalBlocks() {
        val root = JSONObject(EgmServer.Builder().build().buildConfigJson("tok"))
        assertFalse(root.has("pagination"))
        assertFalse(root.has("elicitation"))
        assertFalse(root.has("logging"))
        assertFalse(root.has("access"))
        assertFalse(root.has("rateLimit"))
        assertFalse(root.has("audit"))
        assertFalse(root.has("tls"))
        assertFalse(root.has("oauth"))
        assertFalse(root.getJSONObject("auth").has("jwt"))
        assertFalse(root.getJSONObject("auth").has("principals"))
        // 既有键不回归
        assertTrue(root.has("server"))
        assertTrue(root.has("bind"))
        assertTrue(root.has("network"))
        assertTrue(root.has("auth"))
        assertTrue(root.has("session"))
        assertTrue(root.has("tasks"))
    }
}
