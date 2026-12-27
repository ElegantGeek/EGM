package com.elegantgeek.egm

import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/**
 * 单个可选 IPv4 地址。
 *
 * @property address 规范化 IPv4 字面量（点分十进制）。
 * @property interfaceName 网卡名（如 `wlan0`、`tun0`、`lo`）。
 * @property displayName 网卡展示名；拿不到时退回 [interfaceName]。
 * @property isLoopback 是否为本机回环地址（仅作展示标记，`127.0.0.1` 仍是普通可选地址）。
 */
data class EgmNetworkAddress(
    val address: String,
    val interfaceName: String,
    val displayName: String,
    val isLoopback: Boolean,
) {
    /**
     * 拼接可访问端点 URL（由 SDK 统一拼接，宿主不手拼）。
     *
     * @param port 实际监听端口。
     * @param path MCP 端点路径（如 `/mcp`）。
     */
    fun endpoint(port: Int, path: String): String {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        return "http://$address:$port$normalizedPath"
    }
}

/**
 * 一张网卡及其可选 IPv4 地址列表。
 *
 * @property name 网卡名。
 * @property displayName 展示名。
 * @property addresses 该网卡上可选的 IPv4 地址。
 */
data class EgmNetworkInterface(
    val name: String,
    val displayName: String,
    val addresses: List<EgmNetworkAddress>,
)

/**
 * 本机网卡与可选 IPv4 地址的统一枚举工具：供 `Selected` 模式勾选与 IPv4 字面量校验。
 *
 * 说明：
 * - 唯一地址枚举入口为 [list]：返回全部可选 IPv4 地址（含本机 `127.0.0.1` 选项，按地址去重、不重复）；
 *   不再提供独立的回环枚举入口，也不在别处隐式追加回环地址。
 * - 枚举基于 [NetworkInterface]，不发起任何 DNS 查询。
 * - 仅枚举 IPv4 地址；跳过未启用、未指定、链路本地、组播、广播地址；保留 `127.0.0.1`
 *   以及 Wi-Fi / 热点 / 蜂窝 / VPN / EasyTier 等 tun 虚拟接口上的 IPv4 地址。
 * - 枚举过程抛异常时至少返回含 `127.0.0.1` 的安全最小列表，不把异常抛给宿主。
 */
object EgmNetworks {

    /**
     * 枚举本机全部可选 IPv4 地址（含本机 `127.0.0.1`，按地址去重）。
     *
     * `127.0.0.1` 是普通可选地址；即使系统未枚举到回环接口也会补齐该选项，且全局不重复。
     *
     * @return 按网卡名排序的接口列表；接口内地址按字符串排序。枚举异常时返回仅含 `127.0.0.1` 的列表。
     */
    fun list(): List<EgmNetworkInterface> {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.let { enumeration ->
                val items = mutableListOf<NetworkInterface>()
                val iterator = enumeration.asIterator()
                while (iterator.hasNext()) items.add(iterator.next())
                items.filter { it.isUp }.sortedBy { it.name }
            } ?: emptyList()

            val seenAddresses = mutableSetOf<String>()
            val result = mutableListOf<EgmNetworkInterface>()
            for (ni in interfaces) {
                val addresses = ni.inetAddresses.asSequence()
                    .filter { isSelectableAddress(it) }
                    .map { it.toEgmAddress(ni) }
                    .sortedBy { it.address }
                    .filter { seenAddresses.add(it.address) }
                    .toList()
                if (addresses.isNotEmpty()) {
                    result.add(EgmNetworkInterface(ni.name, ni.displayName ?: ni.name, addresses))
                }
            }
            if ("127.0.0.1" !in seenAddresses) {
                result.add(
                    EgmNetworkInterface(
                        name = "lo",
                        displayName = "lo",
                        addresses = listOf(EgmNetworkAddress("127.0.0.1", "lo", "lo", isLoopback = true)),
                    ),
                )
            }
            result.sortedBy { it.name }
        } catch (_: Throwable) {
            fallbackLoopback()
        }
    }

    /**
     * 严格校验 IPv4 字面量（禁止 DNS 查询、禁止主机名、禁止 IPv6 字面量）。
     *
     * 仅接受点分十进制 IPv4（含 `127.0.0.1` 等本机回环地址）：去除首尾空白后，拒绝未指定地址
     * （`0.0.0.0`）、链路本地（`169.254.0.0/16`）、组播（`224.0.0.0/4`）、广播
     * （`255.255.255.255`）；同时拒绝主机名、IPv6 字面量（如 `::1`、`[::1]`、`2001:db8::1`、
     * `fe80::1`）。非法值抛 [EgmException]，消息含字段名与原值。
     *
     * @return 规范化后的 IPv4 字面量。
     */
    fun validateIpLiteral(raw: String): String {
        if (raw.isBlank()) {
            throw EgmException("builder.networkMode.ips 不能为空，仅支持 IPv4 地址字面量，实际 '$raw'")
        }
        val trimmed = raw.trim()
        val v4 = normalizeV4(trimmed) ?: throw EgmException(
            "builder.networkMode.ips 不是合法 IPv4 地址字面量（禁止主机名 / DNS 解析 / IPv6），实际 '$raw'",
        )
        rejectV4Special(v4, raw)
        return v4
    }

    /**
     * 地址是否可作为 `Selected` 监听目标（internal，供 JVM 单测直接覆盖过滤规则）。
     *
     * 非 IPv4 地址一律不可选；排除未指定、链路本地、组播、广播地址；允许本机回环地址
     * （`127.0.0.1` 作为普通可选选项）。
     */
    internal fun isSelectableAddress(addr: InetAddress): Boolean {
        if (addr !is Inet4Address) return false
        if (addr.isAnyLocalAddress) return false
        if (addr.isLinkLocalAddress) return false
        if (addr.isMulticastAddress) return false
        if (addr.hostAddress == "255.255.255.255") return false
        return true
    }

    private fun InetAddress.toEgmAddress(ni: NetworkInterface): EgmNetworkAddress {
        val raw = hostAddress?.substringBefore('%').orEmpty()
        return EgmNetworkAddress(
            address = raw,
            interfaceName = ni.name,
            displayName = ni.displayName ?: ni.name,
            isLoopback = isLoopbackAddress,
        )
    }

    private fun fallbackLoopback(): List<EgmNetworkInterface> = listOf(
        EgmNetworkInterface(
            name = "lo",
            displayName = "lo",
            addresses = listOf(EgmNetworkAddress("127.0.0.1", "lo", "lo", isLoopback = true)),
        ),
    )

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
}