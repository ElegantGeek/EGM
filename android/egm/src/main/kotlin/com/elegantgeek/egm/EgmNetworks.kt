package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/**
 * 单个可选 IPv4 地址。
 *
 * @property address 规范化 IPv4 字面量（点分十进制）。
 * @property interfaceName 网卡名（如 `wlan0`、`tun0`、`lo`）。
 * @property displayName 网卡展示名；拿不到时退回 [interfaceName]。
 *
 * `127.0.0.1` 只是地址列表里的普通一项，没有回环专用字段、开关或入口；SDK 不提供 UI。
 */
data class EgmNetworkAddress(
    val address: String,
    val interfaceName: String,
    val displayName: String,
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
 * 本机网卡与可选 IPv4 地址的统一枚举工具：供 `bindAddresses` 多选与 IPv4 字面量校验。
 *
 * 说明：
 * - 唯一地址枚举入口为 [list]：返回全部可选 IPv4 地址（含本机 `127.0.0.1` 选项，按地址去重、不重复）；
 *   `127.0.0.1` 只是普通可选项，没有任何回环专用字段、开关或入口，也不在别处隐式追加回环地址。
 * - SDK 只提供「可选 IPv4 列表 + 选中地址校验/绑定」；宿主自行把 [list] 展平成单一多选列表，
 *   并由宿主实现全选 / 清空等列表操作；网络地址选择 UI 按宿主契约放在二级页面折叠展示
 *   （SDK 无 UI，也不提供单独的 `127.0.0.1` 回环开关或专用 API）。
 * - 枚举基于 [NetworkInterface]，不发起任何 DNS 查询。
 * - 仅枚举 IPv4 地址；跳过未启用、未指定、链路本地、组播、广播地址；保留 `127.0.0.1`
 *   以及 Wi-Fi / 热点 / 蜂窝 / VPN / EasyTier 等 tun 虚拟接口上的 IPv4 地址。
 * - 枚举过程抛异常时至少返回含 `127.0.0.1` 的安全最小列表，不把异常抛给宿主。
 */
object EgmNetworks {

    /**
     * 枚举本机全部可选 IPv4 地址（含本机 `127.0.0.1`，按地址去重）。
     *
     * `127.0.0.1` 是列表里的普通可选地址（与其它地址同构，无回环专用标记/字段）；即使系统未枚举到
     * 回环接口也会补齐该选项，且全局不重复。宿主自行把结果展平成单一多选列表并实现全选 / 清空。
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
                        addresses = listOf(EgmNetworkAddress("127.0.0.1", "lo", "lo")),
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
        val cfg = JSONObject()
            .put("network", JSONObject().put("addresses", JSONArray().put(raw)))
        val normalized = try {
            EgmNative.validateConfig(cfg.toString())
        } catch (t: Throwable) {
            throw EgmException(t.message ?: "builder.bindAddresses 不是合法 IPv4 地址字面量，实际 '$raw'", t)
        }
        return JSONObject(normalized)
            .getJSONObject("network")
            .getJSONArray("addresses")
            .getString(0)
    }

    /**
     * 保存前校验一组待绑定的 IPv4 地址（委托 native `validateConfig` 的唯一规则源）。
     *
     * 规则：逐项具体 IPv4 字面量（拒绝 `0.0.0.0`、IPv6、方括号、主机名、链路本地、组播、广播），
     * 结果去重并保持输入顺序；空列表合法并原样返回 `[]`（清空 = 真正 0 项，不自动回填）。
     *
     * @throws EgmException 任一项非法。
     * @return 规范化后的 IPv4 字面量列表（去重、保序；无地址时为空列表）。
     */
    fun validateBindAddresses(raw: List<String>): List<String> {
        val addresses = JSONArray()
        raw.forEach { addresses.put(it) }
        val cfg = JSONObject().put("network", JSONObject().put("addresses", addresses))
        val normalized = try {
            EgmNative.validateConfig(cfg.toString())
        } catch (t: Throwable) {
            throw EgmException(t.message ?: "builder.bindAddresses 校验失败，实际 $raw", t)
        }
        val arr = JSONObject(normalized).getJSONObject("network").getJSONArray("addresses")
        return List(arr.length()) { i -> arr.getString(i) }
    }

    /**
     * 地址是否可作为绑定目标（internal，供 JVM 单测直接覆盖过滤规则）。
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
        )
    }

    private fun fallbackLoopback(): List<EgmNetworkInterface> = listOf(
        EgmNetworkInterface(
            name = "lo",
            displayName = "lo",
            addresses = listOf(EgmNetworkAddress("127.0.0.1", "lo", "lo")),
        ),
    )
}
