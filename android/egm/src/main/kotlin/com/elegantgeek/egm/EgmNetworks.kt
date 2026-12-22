package com.elegantgeek.egm

import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/** IP 地址族。 */
enum class EgmIpFamily(val label: String) {
    /** IPv4。 */
    IPV4("IPv4"),

    /** IPv6。 */
    IPV6("IPv6"),
}

/**
 * 单个可选网卡地址。
 *
 * @property address 规范化 IP 字面量（去掉 `%scope`，IPv6 不带方括号）。
 * @property family 地址族。
 * @property interfaceName 网卡名（如 `wlan0`、`tun0`）。
 * @property displayName 网卡展示名；拿不到时退回 [interfaceName]。
 * @property isLoopback 是否为本机回环地址。
 */
data class EgmNetworkAddress(
    val address: String,
    val family: EgmIpFamily,
    val interfaceName: String,
    val displayName: String,
    val isLoopback: Boolean,
) {
    /** URL 主机部分：IPv6 按 RFC 3986 加方括号，IPv4 原样。 */
    val urlHost: String
        get() = if (family == EgmIpFamily.IPV6) "[$address]" else address

    /**
     * 拼接可访问端点 URL（由 SDK 统一拼接，demo / 宿主不手拼）。
     *
     * @param port 实际监听端口。
     * @param path MCP 端点路径（如 `/mcp`）。
     */
    fun endpoint(port: Int, path: String): String {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        return "http://$urlHost:$port$normalizedPath"
    }
}

/**
 * 一张网卡及其可选地址列表。
 *
 * @property name 网卡名。
 * @property displayName 展示名。
 * @property addresses 该网卡上可选的地址（IPv4 在前）。
 */
data class EgmNetworkInterface(
    val name: String,
    val displayName: String,
    val addresses: List<EgmNetworkAddress>,
)

/**
 * 本机网卡与地址枚举工具：供 `selected` 模式勾选、`all` 模式枚举当前 IP、以及 IP 字面量校验。
 *
 * 说明：
 * - 枚举基于 [NetworkInterface]，不发起任何 DNS 查询。
 * - 跳过未启用、回环、未指定、链路本地、组播、广播地址；保留 Wi-Fi / 热点 / 蜂窝 / VPN /
 *   EasyTier 等 tun 虚拟接口上的 IPv4 与 IPv6 地址。
 * - 枚举过程抛异常时返回空列表，不把异常抛给宿主。
 */
object EgmNetworks {

    /**
     * 枚举本机可用网卡（不含回环）。
     *
     * @return 按网卡名排序的接口列表；接口内 IPv4 在前。枚举异常时返回空列表。
     */
    fun list(): List<EgmNetworkInterface> {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            val result = mutableListOf<EgmNetworkInterface>()
            val iterator = interfaces.asIterator()
            while (iterator.hasNext()) {
                val ni = iterator.next()
                if (!ni.isUp) continue
                if (ni.isLoopback) continue
                val addresses = ni.inetAddresses.asSequence()
                    .filter { isSelectableAddress(it) }
                    .map { it.toEgmAddress(ni, isLoopback = false) }
                    .sortedWith(compareBy({ it.family == EgmIpFamily.IPV6 }, { it.address }))
                    .toList()
                if (addresses.isNotEmpty()) {
                    result.add(EgmNetworkInterface(ni.name, ni.displayName ?: ni.name, addresses))
                }
            }
            result.sortedBy { it.name }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /**
     * 本机回环地址。
     *
     * 优先只读枚举回环接口上的真实地址；若当前环境枚举不到回环接口，固定返回 `127.0.0.1`，
     * 不猜测 `::1` 是否可用（需要 IPv6 回环时由宿主在真机环境复核）。
     */
    fun loopback(): List<EgmNetworkAddress> {
        val enumerated = try {
            NetworkInterface.getNetworkInterfaces()?.asSequence()
                ?.filter { it.isLoopback }
                ?.flatMap { ni ->
                    ni.inetAddresses.asSequence().map { it.toEgmAddress(ni, isLoopback = true) }
                }
                ?.filter { it.isLoopback }
                ?.toList()
        } catch (_: Throwable) {
            null
        }
        if (!enumerated.isNullOrEmpty()) return enumerated.distinctBy { it.address }
        return listOf(
            EgmNetworkAddress("127.0.0.1", EgmIpFamily.IPV4, "lo", "lo", isLoopback = true),
        )
    }

    /** 所有可用地址（[list] 展平 + 回环），按地址去重。 */
    fun allAddresses(): List<EgmNetworkAddress> {
        val merged = list().flatMap { it.addresses } + loopback()
        return merged.distinctBy { it.address }
    }

    /**
     * 严格校验 IPv4 / IPv6 字面量（禁止 DNS 查询、禁止主机名）。
     *
     * 去除首尾空白与外层方括号后，拒绝：未指定地址（`0.0.0.0` / `::`）、链路本地
     * （`fe80::/10`、`169.254.0.0/16`）、组播（`224.0.0.0/4`、`ff00::/8`）、广播
     * （`255.255.255.255`）。非法值抛 [EgmException]，消息含字段名与原值。
     *
     * @return 规范化后的 IP 字面量。
     */
    fun validateIpLiteral(raw: String): String {
        if (raw.isBlank()) {
            throw EgmException("builder.networkMode.ips 不能为空，实际 '$raw'")
        }
        val trimmed = raw.trim().removeSurrounding("[", "]")
        normalizeV4(trimmed)?.let { v4 ->
            rejectV4Special(v4, raw)
            return v4
        }
        normalizeV6(trimmed)?.let { v6 ->
            rejectV6Special(v6, raw)
            return v6
        }
        throw EgmException("builder.networkMode.ips 不是合法 IP 字面量（禁止主机名 / DNS 解析），实际 '$raw'")
    }

    /**
     * 地址是否可作为 `selected` 监听目标（internal，供 JVM 单测直接覆盖过滤规则）。
     */
    internal fun isSelectableAddress(addr: InetAddress): Boolean {
        if (addr.isLoopbackAddress) return false
        if (addr.isAnyLocalAddress) return false
        if (addr.isLinkLocalAddress) return false
        if (addr.isMulticastAddress) return false
        if (addr is Inet4Address && addr.hostAddress == "255.255.255.255") return false
        return true
    }

    private fun InetAddress.toEgmAddress(ni: NetworkInterface, isLoopback: Boolean): EgmNetworkAddress {
        val raw = hostAddress?.substringBefore('%').orEmpty()
        val family = if (this is Inet4Address) EgmIpFamily.IPV4 else EgmIpFamily.IPV6
        return EgmNetworkAddress(raw, family, ni.name, ni.displayName ?: ni.name, isLoopback)
    }

    private fun rejectV4Special(v4: String, raw: String) {
        if (v4 == "0.0.0.0") {
            throw EgmException("builder.networkMode.ips 不允许未指定地址（0.0.0.0），实际 '$raw'")
        }
        if (v4 == "255.255.255.255") {
            throw EgmException("builder.networkMode.ips 不允许广播地址（255.255.255.255），实际 '$raw'")
        }
        val parts = v4.split('.').map { it.toInt() }
        if (parts[0] == 169 && parts[1] == 254) {
            throw EgmException("builder.networkMode.ips 不允许链路本地地址（169.254.0.0/16），实际 '$raw'")
        }
        if (parts[0] in 224..239) {
            throw EgmException("builder.networkMode.ips 不允许组播地址（224.0.0.0/4），实际 '$raw'")
        }
    }

    private fun rejectV6Special(v6: String, raw: String) {
        val groups = v6.split(':')
        if (groups.all { it == "0" }) {
            throw EgmException("builder.networkMode.ips 不允许未指定地址（::），实际 '$raw'")
        }
        val first = groups[0].toInt(16)
        if (first in 0xfe80..0xfebf) {
            throw EgmException("builder.networkMode.ips 不允许链路本地地址（fe80::/10），实际 '$raw'")
        }
        if (first in 0xff00..0xffff) {
            throw EgmException("builder.networkMode.ips 不允许组播地址（ff00::/8），实际 '$raw'")
        }
    }

    private fun normalizeV4(s: String): String? {
        if (!s.contains('.')) return null
        val parts = s.split('.')
        if (parts.size != 4) return null
        val nums = parts.map { p ->
            if (!p.matches(Regex("^(0|[1-9][0-9]{0,2})$"))) return null
            p.toInt()
        }
        if (nums.any { it > 255 }) return null
        return nums.joinToString(".")
    }

    private fun normalizeV6(s: String): String? {
        if (!s.contains(':')) return null
        if (s.startsWith(":") && !s.startsWith("::")) return null
        if (s.endsWith(":") && !s.endsWith("::")) return null
        val doubleColonCount = s.windowed(2).count { it == "::" }
        if (doubleColonCount > 1) return null

        val groups: List<String> = when {
            s == "::" -> List(8) { "0" }
            s.contains("::") -> {
                val (left, right) = s.split("::")
                val leftGroups = left.ifEmpty { "" }.split(':').filter { it.isNotEmpty() }
                val rightGroups = right.ifEmpty { "" }.split(':').filter { it.isNotEmpty() }
                val missing = 8 - leftGroups.size - rightGroups.size
                if (missing < 0) return null
                leftGroups + List(missing) { "0" } + rightGroups
            }
            else -> s.split(':')
        }
        if (groups.size != 8) return null

        val normalized = groups.mapIndexed { idx, g ->
            if (idx == 7 && g.contains('.')) {
                val v4 = normalizeV4(g) ?: return null
                val bytes = v4.split('.').map { it.toInt() }
                listOf(
                    String.format("%02x%02x", bytes[0], bytes[1]),
                    String.format("%02x%02x", bytes[2], bytes[3]),
                )
            } else {
                if (!g.matches(Regex("^[0-9a-fA-F]{1,4}$"))) return null
                listOf(g.lowercase())
            }
        }.flatten()
        if (normalized.size != 8) return null
        return normalized.joinToString(":")
    }
}
