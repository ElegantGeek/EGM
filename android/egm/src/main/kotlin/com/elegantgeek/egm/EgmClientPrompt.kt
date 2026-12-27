package com.elegantgeek.egm

/**
 * 生成给 AI 客户端的一键接入提示词（Streamable HTTP MCP）。
 *
 * 纯 SDK 文本模板，不依赖任何 UI；输出仅包含固定头、端点、单独一行端口与 Authorization
 * 四部分，可直接复制粘贴给 AI。整个提示词只出现一次 `端口：<port>` 行（单/多端点、Selected/All）
 * 均输出。仅提供这一种极简提示词模板。
 */
object EgmClientPrompt {

    /** 提示词固定头（第一行）。 */
    const val HEADER = "请帮我配置这个 MCP 服务（Streamable HTTP）："

    /**
     * 基于运行中的服务器生成接入提示词。
     *
     * 端点直接使用实际 `status().addrs`（仅当 `addrs` 为空时由 `addr` / `port` 兜底）；
     * `Selected` 只输出勾选地址，`All` 原样输出 `0.0.0.0`，不做占位替换或过滤。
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
     * 纯函数版本：保留签名兼容，但不按 [mode] 做任何分支，仅严格按 [addrs] 集合输出端点
     * （去重、保持顺序，原样保留 `0.0.0.0` 等地址）。
     *
     * @param mode 保留参数以兼容旧调用；不参与输出。
     * @param addrs 实际绑定的 socket 地址串（IPv4 `host:port`）。
     * @param port 地址串未带端口时用于拼接的端口；同时决定单独的 `端口：<port>` 行。
     * @param path MCP 端点路径。
     * @param token Bearer token。
     */
    @JvmStatic
    @Suppress("UNUSED_PARAMETER")
    fun build(
        mode: String,
        addrs: List<String>,
        port: Int,
        path: String,
        token: String,
    ): String {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val endpoints = LinkedHashSet<String>()
        addrs.map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { endpoints.add(endpointFor(it, port, normalizedPath)) }

        val lines = mutableListOf<String>()
        lines.add(HEADER)
        when (endpoints.size) {
            0 -> Unit
            1 -> lines.add("端点：${endpoints.first()}")
            else -> {
                lines.add("端点：")
                endpoints.forEach { lines.add(it) }
            }
        }
        // 单独强调一次端口（全局仅此行）；端点 URL 内仍保留端口。
        lines.add("端口：$port")
        lines.add("Authorization: Bearer $token")
        return lines.joinToString("\n")
    }

    private fun endpointFor(raw: String, port: Int, normalizedPath: String): String {
        val authority = if (raw.count { it == ':' } == 1) raw else "$raw:$port"
        return "http://$authority$normalizedPath"
    }
}