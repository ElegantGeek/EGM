package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmServer.buildConfigJson] 核心配置序列化 + advancedConfigJson 深度合并回归测试。 */
class EgmServerConfigJsonTest {

    @Test
    fun defaultConfigSerializesAddressesAsJsonArrayWithoutModeOrSelectedIps() {
        val builder = EgmServer.Builder().apply { token = "test-token" }
        val json = builder.build().buildConfigJson("test-token")
        val network = JSONObject(json).getJSONObject("network")

        assertFalse(network.has("mode"))
        assertFalse(network.has("selectedIps"))
        val addresses = network.get("addresses")
        assertTrue("addresses 必须是 JSONArray，实际 ${addresses.javaClass}: $json", addresses is JSONArray)
        addresses as JSONArray
        assertEquals(1, addresses.length())
        assertEquals("127.0.0.1", addresses.getString(0))
        assertFalse(json.contains("idleTimeoutMs"))
        assertFalse(json.contains("shutdownTimeoutMs"))
        assertFalse(json.contains("\"tasks\""))
    }

    @Test
    fun multipleAddressesKeepArrayShapeAndValidationNormalizes() {
        val builder = EgmServer.Builder().apply {
            bindAddresses = mutableListOf(" 192.168.1.5 ", "127.0.0.1", "192.168.1.5")
            token = "test-token"
        }
        val json = builder.build().buildConfigJson("test-token")
        val addresses = JSONObject(json).getJSONObject("network").get("addresses")
        assertTrue(addresses is JSONArray)
        addresses as JSONArray
        assertEquals(3, addresses.length())
        // 唯一真源校验/规范化在 native：去重保序并 trim。
        assertEquals(listOf("192.168.1.5", "127.0.0.1"), EgmNetworks.validateBindAddresses(builder.bindAddresses))
    }

    @Test
    fun wildcardIsRejectedByNativeAtBuildButEmptyIsAllowed() {
        val zero = try {
            EgmServer.Builder().apply { bindAddresses = mutableListOf("127.0.0.1", "0.0.0.0") }.build()
            null
        } catch (e: EgmException) {
            e
        }
        assertTrue("0.0.0.0 应被拒绝: ${zero?.message}", zero != null && zero.message.orEmpty().contains("0.0.0.0"))

        // 0.12.0：空列表合法（真正 0 项，不自动回填 127.0.0.1），JSON 保持 []。
        val emptyBuilder = EgmServer.Builder().apply { bindAddresses = mutableListOf() }
        emptyBuilder.validate()
        val json = emptyBuilder.build().buildConfigJson("tok")
        val addresses = JSONObject(json).getJSONObject("network").getJSONArray("addresses")
        assertEquals(0, addresses.length())
    }

    @Test
    fun coreBlocksMapToExpectedJsonKeys() {
        val builder = EgmServer.Builder().apply {
            pageSize = 20
            elicitationEnabled = false
            loggingEnabled = false
            allowedOrigins = mutableListOf("https://example.com")
            whitelistPaths = mutableListOf("/mcp")
            maxConcurrent = 8
        }
        val root = JSONObject(builder.build().buildConfigJson("tok"))
        assertEquals(20, root.getJSONObject("pagination").getInt("pageSize"))
        assertFalse(root.getJSONObject("elicitation").getBoolean("enabled"))
        assertFalse(root.getJSONObject("logging").getBoolean("enabled"))
        assertEquals(8, root.getJSONObject("session").getInt("maxConcurrent"))
        assertFalse(root.getJSONObject("session").has("idleTimeoutMs"))
        assertFalse(root.getJSONObject("session").has("shutdownTimeoutMs"))
        val access = root.getJSONObject("access")
        assertEquals(listOf("https://example.com"), access.getJSONArray("allowedOrigins").toPlainList())
        assertEquals(listOf("/mcp"), access.getJSONArray("whitelistPaths").toPlainList())
        assertEquals(true, root.getJSONObject("auth").getBoolean("enabled"))
        assertEquals("tok", root.getJSONObject("auth").getString("token"))
    }

    @Test
    fun advancedConfigJsonDeepMergesEnterpriseBlocksAndKeepsBearer() {
        val advanced = """
            {
              "session": {"maxConcurrent": 32},
              "rateLimit": {"enabled": true, "requestsPerSecond": 2.5, "burst": 6, "perToken": false},
              "audit": {"enabled": true, "capacity": 32, "persistPath": "/tmp/egm-audit.jsonl"},
              "tasks": {"enabled": true, "pollIntervalMs": 250, "ttlMs": 60000},
              "tls": {"enabled": true, "certPath": "/certs/cert.pem", "keyPath": "/certs/key.pem", "clientCaPath": "/certs/ca.pem", "clientAuth": "require"},
              "auth": {"jwt": {"enabled": true, "algorithm": "RS256", "publicKeyPem": "PEM", "issuer": "iss", "audience": "aud", "scopeClaim": "roles", "leewaySecs": 60},
                       "principals": [{"name": "alice", "token": "tok-alice", "scopes": ["tools:*"]}]},
              "oauth": {"protectedResource": {"resource": "https://r", "authorizationServers": ["https://auth"], "scopesSupported": ["openid"]}}
            }
        """.trimIndent()
        val builder = EgmServer.Builder().apply {
            token = "tok"
            advancedConfigJson = advanced
        }
        val root = JSONObject(builder.build().buildConfigJson("tok"))
        val auth = root.getJSONObject("auth")
        assertEquals(true, auth.getBoolean("enabled"))
        assertEquals("tok", auth.getString("token"))
        assertEquals(32, root.getJSONObject("session").getInt("maxConcurrent"))

        val rl = root.getJSONObject("rateLimit")
        assertTrue(rl.getBoolean("enabled"))
        assertEquals(2.5, rl.getDouble("requestsPerSecond"), 1e-9)
        assertEquals(6, rl.getInt("burst"))
        assertFalse(rl.getBoolean("perToken"))
        val audit = root.getJSONObject("audit")
        assertEquals(32, audit.getInt("capacity"))
        assertEquals("/tmp/egm-audit.jsonl", audit.getString("persistPath"))
        val tasks = root.getJSONObject("tasks")
        assertEquals(250, tasks.getInt("pollIntervalMs"))
        val tls = root.getJSONObject("tls")
        assertEquals("require", tls.getString("clientAuth"))
        val jwt = auth.getJSONObject("jwt")
        assertEquals("RS256", jwt.getString("algorithm"))
        assertEquals("roles", jwt.getString("scopeClaim"))
        val principals = auth.getJSONArray("principals")
        assertEquals(1, principals.length())
        assertEquals("alice", principals.getJSONObject(0).getString("name"))
        val pr = root.getJSONObject("oauth").getJSONObject("protectedResource")
        assertEquals(listOf("https://auth"), pr.getJSONArray("authorizationServers").toPlainList())
        // 合法高级配置应通过 native 唯一校验入口。
        builder.validate()
    }

    @Test
    fun defaultConfigOmitsOptionalBlocks() {
        val root = JSONObject(EgmServer.Builder().build().buildConfigJson("tok"))
        assertFalse(root.has("pagination"))
        assertFalse(root.has("elicitation"))
        assertFalse(root.has("logging"))
        assertFalse(root.has("access"))
        assertFalse(root.has("rateLimit"))
        assertFalse(root.has("audit"))
        assertFalse(root.has("tls"))
        assertFalse(root.has("oauth"))
        assertFalse(root.has("tasks"))
        assertFalse(root.getJSONObject("auth").has("jwt"))
        assertFalse(root.getJSONObject("auth").has("principals"))
        assertTrue(root.has("server"))
        assertTrue(root.has("bind"))
        assertTrue(root.has("network"))
        assertTrue(root.has("auth"))
        assertTrue(root.has("session"))
    }
}
