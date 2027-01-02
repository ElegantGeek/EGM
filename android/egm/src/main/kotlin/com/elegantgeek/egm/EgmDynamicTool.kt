package com.elegantgeek.egm

import org.json.JSONObject

/**
 * 运行期动态工具定义（0.13.0 新增）。
 *
 * SDK 只在内存保存，不持久化；服务 `stop()` / `destroy()` 后动态工具丢失，下一次 `start()`
 * 只恢复 Builder 静态工具，宿主需重新调用 [EgmServer.upsertTool] 注册并恢复启用状态。
 *
 * Kotlin 只负责把 JSON 字符串组装为 descriptor JSON（字段名与 JNI 约定一致：`inputSchema` /
 * `outputSchema` / `annotations` / `meta`）；名称、对象结构等语义校验由 native `egm-core`
 * 单点执行，Kotlin 不复制规则。可选 JSON 字段传 `null` 表示不声明；非 null 时必须是合法 JSON 对象字符串。
 *
 * @property name 工具名；由 native 校验（1–64 字符，`[A-Za-z0-9_.-]`，首字符为 ASCII 字母或数字）。
 * @property description 工具说明（写入 `tools/list` 的 description）。
 * @property inputSchemaJson 入参 JSON Schema 对象字符串，默认 `{"type":"object"}`。
 * @property handler 工具处理函数（JNI 直接持有其全局引用）。
 * @property title 人类可读标题；可空。
 * @property outputSchemaJson 输出 JSON Schema 对象字符串；可空。
 * @property annotationsJson MCP Tool annotations 对象字符串（如 `{"readOnlyHint":true}`）；可空，SDK 不解释业务字段。
 * @property metaJson MCP `Tool._meta` 扩展元数据对象字符串，原样透传；可空。
 */
data class EgmDynamicTool(
    val name: String,
    val description: String,
    val inputSchemaJson: String = """{"type":"object"}""",
    val handler: EgmToolHandler,
    val title: String? = null,
    val outputSchemaJson: String? = null,
    val annotationsJson: String? = null,
    val metaJson: String? = null,
) {
    /** 组装 JNI `upsertTool` 使用的 descriptor JSON；可选 JSON 字段解析失败抛 [EgmException]。 */
    internal fun descriptorJson(): String {
        val root = JSONObject()
            .put("name", name)
            .put("description", description)
            .put("inputSchema", parseObject("inputSchemaJson", inputSchemaJson))
        if (title != null) root.put("title", title)
        outputSchemaJson?.let { root.put("outputSchema", parseObject("outputSchemaJson", it)) }
        annotationsJson?.let { root.put("annotations", parseObject("annotationsJson", it)) }
        metaJson?.let { root.put("meta", parseObject("metaJson", it)) }
        return root.toString()
    }

    private fun parseObject(field: String, raw: String): JSONObject {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) {
            throw EgmException("EgmDynamicTool.$field 必须是 JSON 对象字符串")
        }
        return try {
            JSONObject(trimmed)
        } catch (t: Throwable) {
            throw EgmException("EgmDynamicTool.$field 不是合法 JSON 对象: ${t.message}", t)
        }
    }
}
