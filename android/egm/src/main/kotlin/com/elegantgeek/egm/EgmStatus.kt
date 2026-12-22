package com.elegantgeek.egm

import org.json.JSONObject

/**
 * 服务器运行状态快照（对应 `status()` 返回的 JSON 解析结果）。
 *
 * @property addr 实际监听主地址；未启动为 null。
 * @property port 实际监听端口（端口回读，不等于配置端口）；未启动为 null。
 * @property addrs 实际绑定的全部 socket 地址串（`host:port` 或 `[::1]:port`）；缺省时由 [addr] + [port] 回退单元素。
 * @property mode 监听网卡模式（`loopback` / `selected` / `all`）；未上报为 null。
 * @property path MCP 端点路径；未上报为 null。
 * @property running 是否在运行。
 * @property tools 已注册工具名列表（含宿主工具 + Core 元工具，以 native 返回为准）。
 * @property raw 原始状态 JSON 字符串，便于取未建模字段。
 */
data class EgmStatus(
    val addr: String?,
    val port: Int?,
    val addrs: List<String>,
    val mode: String?,
    val path: String?,
    val running: Boolean,
    val tools: List<String>,
    val raw: String,
) {
    companion object {
        /** 从 native 返回的状态 JSON 串解析为 [EgmStatus]。 */
        fun fromJson(json: String): EgmStatus {
            val obj = JSONObject(json)
            val tools = obj.optJSONArray("tools")?.let { arr ->
                List(arr.length()) { arr.optString(it) }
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
            val mode = obj.optString("mode").ifBlank { null }
            val path = obj.optString("path").ifBlank { null }
            return EgmStatus(
                addr = addr,
                port = port,
                addrs = addrs,
                mode = mode,
                path = path,
                running = running,
                tools = tools,
                raw = json,
            )
        }
    }
}
