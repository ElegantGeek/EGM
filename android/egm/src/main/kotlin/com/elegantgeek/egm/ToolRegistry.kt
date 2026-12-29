package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject
import java.lang.reflect.Method
import kotlin.reflect.jvm.kotlinFunction

/** 单个已注册工具的反射信息。 */
internal class RegisteredTool(
    val holder: Any,
    val method: Method,
    val toolName: String,
    val descriptorJson: String,
    val params: List<ParamSpec>,
)

/** 工具参数规格。 */
internal class ParamSpec(
    val name: String,
    val kClass: Class<*>,
    val required: Boolean,
    val description: String,
)

/**
 * 反射扫描持有类上的 [EgmTool] 方法，生成 descriptor JSON，并承担 JNI 回调到 Kotlin 方法的分发。
 *
 * 生命周期与并发约定：
 * - 扫描（[scan]）只允许在装配期单线程完成；**注册期不可并发回调** [invoke]。
 * - 扫描完成后 [invoke] 可被 tokio 工作线程并发只读调用，工具方法实现需自行保证线程安全；需切主线程由实现自行派发。
 * - 仅支持普通阻塞方法；suspend 函数、vararg 参数在扫描期即报错。
 */
internal class ToolRegistry {
    private val tools = LinkedHashMap<String, RegisteredTool>()

    /** 扫描所有 holder；重名抛 [EgmException]。返回自身以链式调用。 */
    fun scan(holders: List<Any>): ToolRegistry {
        for (holder in holders) {
            var cls: Class<*>? = holder.javaClass
            while (cls != null && cls != Any::class.java) {
                for (m in cls.declaredMethods) {
                    val ann = m.getAnnotation(EgmTool::class.java) ?: continue
                    m.isAccessible = true
                    val toolName = ann.name.ifBlank { m.name }
                    if (tools.containsKey(toolName)) throw EgmException("duplicate tool: $toolName")
                    if (m.kotlinFunction?.isSuspend == true) {
                        throw EgmException("工具方法 '$toolName' 是 suspend 函数，SDK 不支持；请改为普通阻塞方法")
                    }
                    val params = buildParamSpecs(m)
                    val descriptor = buildDescriptor(toolName, ann, params)
                    tools[toolName] = RegisteredTool(holder, m, toolName, descriptor, params)
                }
                cls = cls.superclass
            }
        }
        return this
    }

    /** 已注册工具的 descriptor JSON 列表（注册顺序即声明顺序）。 */
    val descriptors: List<String>
        get() = tools.values.map { it.descriptorJson }

    /** 已注册工具列表（声明顺序），供宿主展示/校验。 */
    fun toolInfos(): List<EgmToolInfo> = tools.values.map { infoFromDescriptor(it.descriptorJson) }

    /** 回调分发：按工具名找到方法，解析入参，反射调用，序列化返回值。 */
    fun invoke(toolName: String, argumentsJson: String): String {
        val tool = tools[toolName] ?: throw EgmException("unknown tool: $toolName")
        val argsObj = JSONObject(argumentsJson.ifBlank { "{}" })
        val args = tool.params.map { spec ->
            val raw = if (argsObj.has(spec.name) && !argsObj.isNull(spec.name)) argsObj.get(spec.name) else null
            try {
                coerce(raw, spec.kClass)
            } catch (t: Throwable) {
                val actual = raw?.javaClass?.simpleName ?: "null"
                throw EgmException(
                    "tool '${tool.toolName}' param '${spec.name}' expects ${spec.kClass.simpleName} but got $actual",
                    t,
                )
            }
        }.toTypedArray()
        val result = try {
            tool.method.invoke(tool.holder, *args)
        } catch (e: java.lang.reflect.InvocationTargetException) {
            val cause = e.cause ?: e
            cause.printStackTrace()
            throw EgmException("tool '${tool.toolName}' failed: ${cause.javaClass.name}: ${cause.message}", cause)
        }
        return serializeResult(result)
    }

    private fun buildParamSpecs(m: Method): List<ParamSpec> {
        val kps = m.kotlinFunction?.parameters?.drop(1)
        return m.parameters.mapIndexed { i, p ->
            val kp = kps?.getOrNull(i)
            if (kp?.isVararg == true) {
                throw EgmException("工具参数 '${kp?.name ?: p.name}' 为 vararg，SDK 不支持；请改为普通数组/集合参数")
            }
            val paramAnn = p.getAnnotation(EgmToolParam::class.java)
            val reflectOptional = kp?.let { it.isOptional || it.type.isMarkedNullable } ?: false
            val required = if (paramAnn != null) paramAnn.required else !reflectOptional
            ParamSpec(
                // 优先取 Kotlin 元数据里的参数名（KParameter.name，无需 -java-parameters）；
                // Java 反射名 p.name 仅作兜底，未开 -parameters 时会退化为 arg0/arg1。
                name = kp?.name ?: p.name,
                kClass = p.type,
                required = required,
                description = paramAnn?.description ?: "",
            )
        }
    }

    private fun infoFromDescriptor(descriptorJson: String): EgmToolInfo {
        val obj = JSONObject(descriptorJson)
        val annotations = obj.optJSONObject("annotations")
        return EgmToolInfo(
            name = obj.optString("name"),
            title = obj.optString("title").ifBlank { null },
            description = obj.optString("description"),
            inputSchema = (obj.optJSONObject("inputSchema") ?: JSONObject()).toPlainMap(),
            readOnly = annotations?.optBoolean("readOnlyHint", false) ?: false,
            destructive = annotations?.optBoolean("destructiveHint", false) ?: false,
            idempotent = annotations?.optBoolean("idempotentHint", false) ?: false,
            openWorld = annotations?.optBoolean("openWorldHint", false) ?: false,
        )
    }

    private fun buildDescriptor(name: String, ann: EgmTool, params: List<ParamSpec>): String {
        val props = JSONObject()
        val required = JSONArray()
        for (p in params) {
            props.put(p.name, schemaFor(p.kClass))
            if (p.required) required.put(p.name)
        }
        val inputSchema = JSONObject().put("type", "object").put("properties", props)
        if (required.length() > 0) inputSchema.put("required", required)
        val annotations = JSONObject()
            .put("readOnlyHint", ann.readOnly)
            .put("destructiveHint", ann.destructive)
            .put("idempotentHint", ann.idempotent)
            .put("openWorldHint", ann.openWorld)
        return JSONObject()
            .put("name", name)
            .put("title", ann.title)
            .put("description", ann.description)
            .put("inputSchema", inputSchema)
            .put("outputSchema", JSONObject.NULL)
            .put("annotations", annotations)
            .toString()
    }

    private fun schemaFor(type: Class<*>): JSONObject = when (type) {
        String::class.java, java.lang.String::class.java -> JSONObject().put("type", "string")
        Int::class.java, Integer::class.java, Long::class.java, java.lang.Long::class.java ->
            JSONObject().put("type", "integer")
        Double::class.java, java.lang.Double::class.java,
        Float::class.java, java.lang.Float::class.java, Number::class.java ->
            JSONObject().put("type", "number")
        Boolean::class.java, java.lang.Boolean::class.java -> JSONObject().put("type", "boolean")
        List::class.java -> JSONObject().put("type", "array").put("items", JSONObject())
        Map::class.java -> JSONObject().put("type", "object")
        else -> JSONObject()
    }

    private fun coerce(raw: Any?, type: Class<*>): Any? {
        if (raw == null) return null
        return when (type) {
            String::class.java, java.lang.String::class.java -> raw.toString()
            Int::class.java, Integer::class.java -> (raw as Number).toInt()
            Long::class.java, java.lang.Long::class.java -> (raw as Number).toLong()
            Double::class.java, java.lang.Double::class.java -> (raw as Number).toDouble()
            Float::class.java, java.lang.Float::class.java -> (raw as Number).toFloat()
            Boolean::class.java, java.lang.Boolean::class.java ->
                if (raw is Boolean) raw
                else throw ClassCastException("expected Boolean, got ${raw.javaClass.simpleName}")
            List::class.java -> (raw as JSONArray).toList()
            Map::class.java -> (raw as JSONObject).toMap()
            else -> raw
        }
    }

    private fun serializeResult(value: Any?): String = when (value) {
        null -> "null"
        Unit -> "null"
        is String -> JSONObject.quote(value)
        is Boolean -> value.toString()
        is Number -> value.toString()
        is Map<*, *> -> JSONObject(value.toMap()).toString()
        is List<*> -> JSONArray(value).toString()
        is JSONObject -> value.toString()
        is JSONArray -> value.toString()
        else -> JSONObject.quote(value.toString())
    }

    private fun JSONArray.toList(): List<Any?> = List(length()) { opt(it) }

    private fun JSONObject.toMap(): Map<String, Any?> =
        keys().asSequence().associateWith { opt(it) }
}
