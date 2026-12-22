package com.elegantgeek.egm

/**
 * 生成给 AI 客户端的 MCP 服务配置提示词（Streamable HTTP）。
 *
 * demo / 宿主只调 [build]，不手拼端点、请求头或模板字符串。
 */
object EgmClientPrompt {

    /** 提示词固定头（第一行，精确匹配）。 */
    const val HEADER = "请帮我配置这个 MCP 服务（Streamable HTTP）："

    /**
     * 基于运行中的服务器生成提示词。
     *
     * @throws EgmException 服务器未启动或状态快照为空。
     */
    fun build(server: EgmServer): String {
        if (!server.isRunning) {
            throw EgmException("EgmServer 未启动，无法生成 AI 配置提示词")
        }
        val st = server.status() ?: throw EgmException("EgmServer 状态为空，无法生成 AI 配置提示词")
        val mode = st.mode ?: server.networkMode.wireName
        val addrs = st.addrs.ifEmpty {
            listOfNotNull(
                st.addr?.let { addr -> st.port?.let { port -> "$addr:$port" } },
            )
        }
        val port = st.port ?: server.port ?: 0
        val path = st.path ?: server.path
        return build(mode, addrs, port, path, server.bearerToken, EgmNetworks.allAddresses())
    }

    /**
     * 纯函数版本，便于 JVM 单测覆盖三种模式。
     *
     * @param mode `loopback` / `selected` / `all`。
     * @param addrs 实际绑定的 socket 地址串（`host:port` 或 `[::1]:port`）。
     * @param port 实际监听端口。
     * @param path MCP 端点路径。
     * @param token Bearer token。
     * @param currentIps `all` 模式下枚举到的本机地址；默认取 [EgmNetworks.allAddresses]。
     */
    fun build(
        mode: String,
        addrs: List<String>,
        port: Int,
        path: String,
        token: String,
        currentIps: List<EgmNetworkAddress> = EgmNetworks.allAddresses(),
    ): String {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val endpoints = LinkedHashSet<String>()
        val lines = mutableListOf<String>()
        lines.add(HEADER)

        when (mode) {
            "loopback" -> {
                lines.add("仅本机回环（loopback），外部网络不可达。")
                addrs.forEach { endpoints.add("http://$it$normalizedPath") }
            }
            "selected" -> {
                lines.add("按网卡勾选（selected），仅监听已勾选地址与本机回环。")
                addrs.forEach { endpoints.add("http://$it$normalizedPath") }
            }
            "all" -> {
                lines.add("已开启允许所有网卡接入。")
                currentIps
                    .filter { it.address != "0.0.0.0" && it.address != "::" }
                    .forEach { endpoints.add(it.endpoint(port, normalizedPath)) }
                lines.add("任一地址只要网络可达即可连接。")
            }
            else -> addrs.forEach { endpoints.add("http://$it$normalizedPath") }
        }

        if (endpoints.isNotEmpty()) {
            lines.add("端点：")
            endpoints.forEach { lines.add(it) }
        }
        lines.add("端口：$port")
        lines.add("请求头：")
        lines.add("Authorization: Bearer $token")
        lines.add("Accept: application/json, text/event-stream")
        return lines.joinToString("\n")
    }
}
