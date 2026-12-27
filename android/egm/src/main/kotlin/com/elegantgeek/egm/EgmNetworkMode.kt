package com.elegantgeek.egm

/**
 * EGM 服务监听的网卡范围模式，对应配置 JSON 的 `network.mode` 字段。
 *
 * 仅两种模式（纯 IPv4，无独立回环模式）：
 * - [Selected]：只监听勾选的 IPv4 地址（去重），不自动叠加 `127.0.0.1`；
 *   默认值为 `Selected(listOf("127.0.0.1"))`，即仅本机可达；空列表非法。
 * - [All]：监听 `0.0.0.0`（所有 IPv4 网卡），忽略勾选列表；需在可信网络下显式开启。
 */
sealed class EgmNetworkMode {

    /** 与 Rust 侧配置 JSON 对齐的 wire 名称（`selected` / `all`）。 */
    abstract val wireName: String

    /**
     * 只监听勾选的 IPv4 地址（[ips]，绑定前去重），不自动叠加 `127.0.0.1`。
     *
     * `127.0.0.1` 是可选地址列表中的一个普通 IPv4 选项：只选它即仅本机可达。
     *
     * @property ips IPv4 字面量列表；必须非空，由 Builder 校验并去重。
     */
    data class Selected(val ips: List<String>) : EgmNetworkMode() {
        override val wireName: String = "selected"
    }

    /**
     * 监听 `0.0.0.0`（所有 IPv4 网卡），忽略并清空勾选列表。
     *
     * **风险提示**：此模式仅在可信网络下显式开启；同网络内可达设备均可尝试连接，
     * 但鉴权仍强制要求携带有效的 Bearer token（SDK 不允许匿名访问）。
     * 宿主可在 UI 中隐藏地址选择列表；SDK 不提供任何 UI。
     */
    object All : EgmNetworkMode() {
        override val wireName: String = "all"
    }
}