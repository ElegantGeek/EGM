package com.elegantgeek.egm

import org.json.JSONObject

/**
 * 服务器运行状态快照（对应 `status()` 返回的 JSON 解析结果）。
 *
 * @property addr 实际监听主地址；未启动为 null。
 * @property port 实际监听端口（端口回读，不等于配置端口）；未启动为 null。
 * @property addrs 实际绑定的全部 socket 地址串（具体 IPv4 `host:port`，绝不出现 `0.0.0.0`）；
 *   缺省时由 [addr] + [port] 回退单元素。
 * @property path MCP 端点路径；未上报为 null。
 * @property running 是否在运行。
 * @property tools 启用工具名列表（协议 `tools/list` 可见口径；以 native 返回为准；未运行状态为空列表）。
 * @property disabledTools 已注册但被禁用的工具名列表（0.13.0 新增，按 native 返回为准；未运行时为空列表）。
 * @property scheme 协议方案（`http` / `https`）；缺失为 null。
 * @property tls 是否启用 TLS；缺失为 false。
 * @property raw 原始状态 JSON 字符串，企业字段（capabilities/metrics/audit/security 等）从 raw 解析。
 */
data class EgmStatus(
    val addr: String?,
    val port: Int?,
    val addrs: List<String>,
    val path: String?,
    val running: Boolean,
    val tools: List<String>,
    val scheme: String? = null,
    val tls: Boolean = false,
    val raw: String,
    val disabledTools: List<String> = emptyList(),
) {
    companion object {
        /** 从 native 返回的状态 JSON 串解析为 [EgmStatus]。 */
        fun fromJson(json: String): EgmStatus {
            val obj = JSONObject(json)
            val tools = obj.optJSONArray("tools")?.let { arr ->
                List(arr.length()) { arr.optString(it) }
            } ?: emptyList()
            val disabledTools = obj.optJSONArray("disabledTools")?.let { arr ->
                List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
            } ?: emptyList()
            val running = when {
                obj.has("status") -> obj.optString("status") == "running"
                else -> obj.optBoolean("running", false)
            }
            val addr = obj.optString("addr").ifBlank { null }
            val port = if (obj.has("port") && !obj.isNull("port")) obj.optInt("port") else null
            val addrs = obj.optJSONArray("addrs")?.let { arr ->
                List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
            } ?: addr?.let { a -> listOfNotNull(port?.let { "$a:$it" }) } ?: emptyList()
            val path = obj.optString("path").ifBlank { null }
            val scheme = obj.optString("scheme").ifBlank { null }
            // 顶层 tls 键可能缺失：scheme 为 https 时同样视为启用 TLS。
            val tls = obj.optBoolean("tls", false) || scheme == "https"
            return EgmStatus(
                addr = addr,
                port = port,
                addrs = addrs,
                path = path,
                running = running,
                tools = tools,
                scheme = scheme,
                tls = tls,
                raw = json,
                disabledTools = disabledTools,
            )
        }
    }
}
