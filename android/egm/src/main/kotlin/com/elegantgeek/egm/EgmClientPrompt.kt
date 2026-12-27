package com.elegantgeek.egm

/**
 * 生成给 AI 客户端的一键接入提示词（Streamable HTTP MCP）。
 *
 * 纯 SDK 文本模板，不依赖任何 UI；宿主只需调用 [build] 或纯函数重载，即可把返回文本
 * 直接复制粘贴给 AI。仅提供这一种通用提示词模板。
 */
object EgmClientPrompt {

    /** 提示词固定头（第一行）。 */
    const val HEADER = "请帮我配置这个 MCP 服务（Streamable HTTP）："

    /**
     * 基于运行中的服务器生成接入提示词。
     *
     * 端点按实际 `status()` 的 `addrs` 生成；`All` 模式若状态中只有通配绑定 `0.0.0.0`，
     * 输出可替换的本机局域网 IPv4 占位端点并提示网络可达性。
     *
     * @throws EgmException 服务器未启动或状态快照为空。
     */
    @JvmStatic
    fun build(server: EgmServer): String {
        if (!server.isRunning) {
            throw EgmException("EgmServer 未启动，无法生成 AI 接入提示词")
        }
        val st = server.status() ?: throw EgmException("EgmServer 状态为空，无法生成 AI 接入提示词")
        val mode = st.mode ?: server.networkMode.wireName
        val port = st.port ?: server.port ?: 0
        val path = st.path ?: server.path
        val addrs = st.addrs.ifEmpty {
            listOfNotNull(
                st.addr?.let { addr -> if (port > 0) "$addr:$port" else addr },
            )
        }
        return build(mode, addrs, port, path, server.bearerToken)
    }

    /**
     * 纯函数版本，按实际模式与监听地址生成同一份通用提示词。
     *
     * @param mode `selected` / `all`。
     * @param addrs 实际绑定的 socket 地址串（IPv4 `host:port`）；`all` 模式可含具体可达 IPv4，
     *   仅含 `0.0.0.0:port` 时输出本机局域网 IPv4 占位端点。
     * @param port 实际监听端口。
     * @param path MCP 端点路径。
     * @param token Bearer token。
     */
    @JvmStatic
    fun build(
        mode: String,
        addrs: List<String>,
        port: Int,
        path: String,
        token: String,
    ): String {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val normalizedMode = mode.trim().lowercase()
        val lines = mutableListOf<String>()
        lines.add(HEADER)

        val endpoints = LinkedHashSet<String>()
        when (normalizedMode) {
            "all" -> {
                lines.add("网络模式：all（仅绑定 0.0.0.0，即监听本机所有 IPv4 网卡）。")
                val reachable = addrs.map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("0.0.0.0") }
                reachable.forEach { endpoints.add(endpointFor(it, port, normalizedPath)) }
                if (endpoints.isEmpty()) {
                    endpoints.add("http://<本机局域网 IPv4>:$port$normalizedPath")
                    lines.add("请把 <本机局域网 IPv4> 替换为运行本服务设备的实际 IPv4 地址（Wi-Fi / 热点 / 有线等与客户端互通的网卡地址）。")
                }
                lines.add("可达性：所有 IPv4 网卡均已监听；客户端设备需与运行设备网络互通，且使用本机某个可达 IPv4 地址访问（不能直接用 0.0.0.0 作为客户端目标）。")
            }
            "selected" -> {
                lines.add("网络模式：selected（只监听已勾选的 IPv4 地址，其他地址不可达）。")
                addrs.map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { endpoints.add(endpointFor(it, port, normalizedPath)) }
            }
            else -> {
                lines.add("网络模式：$mode。")
                addrs.map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { endpoints.add(endpointFor(it, port, normalizedPath)) }
            }
        }

        if (endpoints.isNotEmpty()) {
            lines.add("端点：")
            endpoints.forEach { lines.add(it) }
        }
        lines.add("端口：$port")
        lines.add("路径：$normalizedPath")
        lines.add("请求头：")
        lines.add("Authorization: Bearer $token")
        lines.add("Content-Type: application/json")
        lines.add("Accept: application/json, text/event-stream")
        lines.add("请按 Streamable HTTP MCP 协议接入（initialize 后携带 Mcp-Session-Id 继续调用）。")
        return lines.joinToString("\n")
    }

    private fun endpointFor(raw: String, port: Int, normalizedPath: String): String {
        val authority = if (raw.count { it == ':' } == 1) raw else "$raw:$port"
        return "http://$authority$normalizedPath"
    }
}