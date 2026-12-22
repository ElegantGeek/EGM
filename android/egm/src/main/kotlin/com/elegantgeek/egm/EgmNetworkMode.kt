package com.elegantgeek.egm

/**
 * EGM 服务监听的网卡范围模式，对应配置 JSON 的 `network.mode` 字段。
 *
 * - [Loopback]：仅本机回环，外部网络不可达，默认模式。
 * - [Selected]：仅监听勾选的 IP 字面量，叠加本机回环。
 * - [All]：监听当前所有可用网卡地址，需在可信网络下显式开启。
 */
sealed class EgmNetworkMode {

    /** 与 Rust 侧配置 JSON 对齐的 wire 名称（`loopback` / `selected` / `all`）。 */
    abstract val wireName: String

    /** 仅监听本机回环（loopback），外部网络不可达。 */
    object Loopback : EgmNetworkMode() {
        override val wireName: String = "loopback"
    }

    /**
     * 仅监听勾选的 IP 字面量（[ips]）与本机回环。
     *
     * @property ips 规范化 IPv4/IPv6 字面量列表；空列表退化为仅回环。
     */
    data class Selected(val ips: List<String>) : EgmNetworkMode() {
        override val wireName: String = "selected"
    }

    /**
     * 监听当前所有可用网卡地址。
     *
     * **风险提示**：此模式仅在可信网络下显式开启；同网络内可达设备均可尝试连接，
     * 但鉴权仍强制要求携带有效的 Bearer token（SDK 不允许匿名访问）。
     */
    object All : EgmNetworkMode() {
        override val wireName: String = "all"
    }
}
