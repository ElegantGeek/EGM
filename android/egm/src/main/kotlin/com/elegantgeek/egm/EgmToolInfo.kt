package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject

/**
 * 一个已登记工具的描述（对应 MCP `tools/list` 的 Tool 项）。
 *
 * @property name 工具名。
 * @property title 人类可读标题；未设置时为 null。
 * @property description 工具说明。
 * @property inputSchema 由参数类型推导的 JSON Schema（`type: object`，值为 Kotlin Map/List/标量）。
 * @property readOnly 只读提示（annotations.readOnlyHint）。
 * @property destructive 破坏性提示（annotations.destructiveHint）。
 * @property idempotent 幂等提示（annotations.idempotentHint）。
 * @property openWorld 开放世界提示（annotations.openWorldHint）。
 * @property outputSchema 输出 JSON Schema（任意 JSON 对象/数组；未设置时为 null）。
 *   0.10.0 新增，带默认值以保持源码兼容（data class 主构造/copy 描述符随新增字段变化，预编译消费方需随新 AAR 重编译）。
 * @property meta MCP `Tool._meta` 扩展元数据（对象；未设置时为 null）。
 *   0.10.0 新增，带默认值以保持源码兼容（data class 主构造/copy 描述符随新增字段变化，预编译消费方需随新 AAR 重编译）。
 * @property enabled 是否启用（0.13.0 新增，默认 true，放末尾以降低迁移成本）；禁用工具宿主仍可见但协议 `tools/list`
 *   会过滤，`tools/call` 返回 `tool_disabled` 错误结果。
 */
data class EgmToolInfo(
    val name: String,
    val title: String?,
    val description: String,
    val inputSchema: Map<String, Any?>,
    val readOnly: Boolean,
    val destructive: Boolean,
    val idempotent: Boolean,
    val openWorld: Boolean,
    val outputSchema: Map<String, Any?>? = null,
    val meta: Map<String, Any?>? = null,
    val enabled: Boolean = true,
)

/** 解析 native `listTools` 返回的 `ToolInfo` JSON 数组（snake_case 字段，含 `enabled`）。 */
internal fun parseNativeToolInfos(json: String): List<EgmToolInfo> {
    val arr = JSONArray(json)
    return List(arr.length()) { idx ->
        val obj = arr.getJSONObject(idx)
        val annotations = obj.optJSONObject("annotations")
        EgmToolInfo(
            name = obj.optString("name"),
            title = obj.optString("title").ifBlank { null },
            description = obj.optString("description"),
            inputSchema = (obj.optJSONObject("input_schema") ?: JSONObject()).toPlainMap(),
            readOnly = annotations?.optBoolean("readOnlyHint", false) ?: false,
            destructive = annotations?.optBoolean("destructiveHint", false) ?: false,
            idempotent = annotations?.optBoolean("idempotentHint", false) ?: false,
            openWorld = annotations?.optBoolean("openWorldHint", false) ?: false,
            outputSchema = obj.optJSONObject("output_schema")?.toPlainMap(),
            meta = obj.optJSONObject("meta")?.toPlainMap(),
            enabled = obj.optBoolean("enabled", true),
        )
    }.sortedBy { it.name }
}

internal fun JSONObject.toPlainMap(): Map<String, Any?> =
    keys().asSequence().associateWith { key -> plainJsonValue(opt(key)) }

internal fun JSONArray.toPlainList(): List<Any?> =
    List(length()) { i -> plainJsonValue(opt(i)) }

private fun plainJsonValue(value: Any?): Any? = when (value) {
    null, JSONObject.NULL -> null
    is JSONObject -> value.toPlainMap()
    is JSONArray -> value.toPlainList()
    else -> value
}
