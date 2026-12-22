package com.elegantgeek.egm

import org.json.JSONObject

/**
 * 服务器运行状态快照（对应 `status()` 返回的 JSON 解析结果）。
 *
 * @property addr 实际监听地址；未启动为 null。
 * @property port 实际监听端口（端口回读，不等于配置端口）；未启动为 null。
 * @property running 是否在运行。
 * @property tools 已注册工具名列表（含宿主工具 + Core 元工具，以 native 返回为准）。
 * @property raw 原始状态 JSON 字符串，便于取未建模字段。
 */
data class EgmStatus(
    val addr: String?,
    val port: Int?,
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
            return EgmStatus(
                addr = obj.optString("addr").ifBlank { null },
                port = if (obj.has("port") && !obj.isNull("port")) obj.optInt("port") else null,
                running = running,
                tools = tools,
                raw = json,
            )
        }
    }
}
