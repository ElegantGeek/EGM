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

/** 单个已注册静态资源的反射信息。 */
internal class RegisteredResource(
    val holder: Any,
    val method: Method,
    val uri: String,
    val descriptorJson: String,
)

/** 单个已注册静态提示的反射信息。 */
internal class RegisteredPrompt(
    val holder: Any,
    val method: Method,
    val promptName: String,
    val descriptorJson: String,
)

/** 工具参数规格。 */
internal class ParamSpec(
    val name: String,
    val kClass: Class<*>,
    val required: Boolean,
    val description: String,
)

/**
 * 反射扫描持有类上的 [EgmTool] / [EgmResource] / [EgmPrompt] 方法，生成 descriptor JSON，
 * 并承担 JNI 回调到 Kotlin 工具方法的分发。
 *
 * 生命周期与并发约定：
 * - 扫描（[scan]）只允许在装配期单线程完成；**注册期不可并发回调** [invoke]。
 * - 扫描完成后 [invoke] 可被 tokio 工作线程并发只读调用，工具方法实现需自行保证线程安全；需切主线程由实现自行派发。
 * - 仅支持普通阻塞方法；suspend 函数、vararg 参数在扫描期即报错。
 * - 资源/提示内容在扫描阶段静态求值一次，不存在运行期回调；方法不得依赖工具调用参数或异步状态。
 */
internal class ToolRegistry {
    private val tools = LinkedHashMap<String, RegisteredTool>()
    private val resources = LinkedHashMap<String, RegisteredResource>()
    private val prompts = LinkedHashMap<String, RegisteredPrompt>()

    /** 扫描所有 holder；工具/资源/提示重名抛 [EgmException]。返回自身以链式调用。 */
    fun scan(holders: List<Any>): ToolRegistry {
        for (holder in holders) {
            var cls: Class<*>? = holder.javaClass
            while (cls != null && cls != Any::class.java) {
                for (m in cls.declaredMethods) {
                    when {
                        m.getAnnotation(EgmTool::class.java) != null -> scanTool(holder, m)
                        m.getAnnotation(EgmResource::class.java) != null -> scanResource(holder, m)
                        m.getAnnotation(EgmPrompt::class.java) != null -> scanPrompt(holder, m)
                        else -> continue
                    }
                }
                cls = cls.superclass
            }
        }
        return this
    }

    /** 已注册工具的 descriptor JSON 列表（注册顺序即声明顺序）。 */
    val descriptors: List<String>
        get() = tools.values.map { it.descriptorJson }

    /** 已注册静态资源的 descriptor JSON 列表（注册顺序即声明顺序）。 */
    val resourceDescriptors: List<String>
        get() = resources.values.map { it.descriptorJson }

    /** 已注册静态提示的 descriptor JSON 列表（注册顺序即声明顺序）。 */
    val promptDescriptors: List<String>
        get() = prompts.values.map { it.descriptorJson }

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

    // ------------------------------------------------------------------ 扫描

    private fun scanTool(holder: Any, m: Method) {
        val ann = m.getAnnotation(EgmTool::class.java)
        m.isAccessible = true
        val toolName = ann.name.ifBlank { m.name }
        if (tools.containsKey(toolName)) throw EgmException("duplicate tool: $toolName")
        rejectSuspend(m, toolName)
        val params = buildParamSpecs(m)
        val descriptor = buildToolDescriptor(toolName, ann, params)
        tools[toolName] = RegisteredTool(holder, m, toolName, descriptor, params)
    }

    private fun scanResource(holder: Any, m: Method) {
        val ann = m.getAnnotation(EgmResource::class.java)
        m.isAccessible = true
        val uri = ann.uri.ifBlank { throw EgmException("resource method '${m.name}' 注解 uri 不能为空") }
        if (resources.containsKey(uri)) throw EgmException("duplicate resource: $uri")
        rejectSuspend(m, uri)
        val paramTypes = m.parameterTypes
        if (paramTypes.size > 1) {
            throw EgmException("resource '$uri' 只支持无参或单个可选参数，实际 ${paramTypes.size} 个参数")
        }
        if (paramTypes.size == 1 && paramTypes[0].isPrimitive) {
            throw EgmException("resource '$uri' 唯一参数必须是可空引用类型，不能是原始类型")
        }
        if (m.returnType != String::class.java) {
            throw EgmException("resource '$uri' 返回值必须是 String，实际 ${m.returnType.simpleName}")
        }
        val content = invokeStaticString(holder, m, uri, paramTypes.size == 1)
        val name = ann.name.ifBlank { uri }
        val descriptor = JSONObject()
            .put("uri", uri)
            .put("name", name)
            .put("title", ann.title)
            .put("description", ann.description)
            .put("mimeType", ann.mimeType)
            .put("content", content)
            .toString()
        resources[uri] = RegisteredResource(holder, m, uri, descriptor)
    }

    private fun scanPrompt(holder: Any, m: Method) {
        val ann = m.getAnnotation(EgmPrompt::class.java)
        m.isAccessible = true
        val promptName = ann.name.ifBlank { m.name }
        if (prompts.containsKey(promptName)) throw EgmException("duplicate prompt: $promptName")
        rejectSuspend(m, promptName)
        val params = buildParamSpecs(m)
        params.forEach { spec ->
            if (spec.kClass != String::class.java && spec.kClass != java.lang.String::class.java) {
                throw EgmException("prompt '$promptName' 参数 '${spec.name}' 必须是 String，实际 ${spec.kClass.simpleName}")
            }
        }
        if (m.returnType != String::class.java) {
            throw EgmException("prompt '$promptName' 返回值必须是 String，实际 ${m.returnType.simpleName}")
        }
        // 无参提示：扫描期静态求值，返回文本作为一条 user 消息；带参提示消息列表留空。
        val messages = if (params.isEmpty()) {
            val text = invokeStaticString(holder, m, promptName, false)
            JSONArray().put(JSONObject().put("role", "user").put("text", text))
        } else {
            JSONArray()
        }
        val arguments = JSONArray()
        params.forEach { spec ->
            val arg = JSONObject().put("name", spec.name).put("required", spec.required)
            if (spec.description.isNotBlank()) arg.put("description", spec.description)
            arguments.put(arg)
        }
        val descriptor = JSONObject()
            .put("name", promptName)
            .put("title", ann.title)
            .put("description", ann.description)
            .put("arguments", arguments)
            .put("messages", messages)
            .toString()
        prompts[promptName] = RegisteredPrompt(holder, m, promptName, descriptor)
    }

    private fun rejectSuspend(m: Method, label: String) {
        if (m.kotlinFunction?.isSuspend == true) {
            throw EgmException("'$label' 是 suspend 函数，SDK 不支持；请改为普通阻塞方法")
        }
    }

    /** 静态求值无参/单可选参方法，返回 String；调用包装为 [EgmException]。 */
    private fun invokeStaticString(
        holder: Any,
        m: Method,
        label: String,
        passNull: Boolean,
    ): String {
        val result = try {
            if (passNull) m.invoke(holder, null) else m.invoke(holder)
        } catch (e: java.lang.reflect.InvocationTargetException) {
            val cause = e.cause ?: e
            cause.printStackTrace()
            throw EgmException("'$label' 静态求值失败: ${cause.javaClass.name}: ${cause.message}", cause)
        } catch (e: ReflectiveOperationException) {
            throw EgmException("'$label' 静态求值失败: ${e.javaClass.name}: ${e.message}", e)
        }
        return result as? String
            ?: throw EgmException("'$label' 返回值必须是 String，实际 ${result?.javaClass?.simpleName ?: "null"}")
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
            outputSchema = obj.optJSONObject("outputSchema")?.toPlainMap(),
            meta = obj.optJSONObject("meta")?.toPlainMap(),
        )
    }

    private fun buildToolDescriptor(name: String, ann: EgmTool, params: List<ParamSpec>): String {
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
        val outputSchema = parseJsonAnnotation(ann.outputSchema, "outputSchema")
        val meta = parseMetaAnnotation(ann.meta)
        return JSONObject()
            .put("name", name)
            .put("title", ann.title)
            .put("description", ann.description)
            .put("inputSchema", inputSchema)
            .put("outputSchema", outputSchema)
            .put("annotations", annotations)
            .put("meta", meta)
            .toString()
    }

    /** 解析注解上的 JSON 字符串；留空返回 [JSONObject.NULL]。outputSchema 允许任意 JSON。 */
    private fun parseJsonAnnotation(raw: String, field: String): Any? {
        val t = raw.trim()
        if (t.isEmpty()) return JSONObject.NULL
        return try {
            JSONObject(t)
        } catch (_: Throwable) {
            try {
                JSONArray(t)
            } catch (_: Throwable) {
                when (t) {
                    "true" -> true
                    "false" -> false
                    "null" -> JSONObject.NULL
                    else -> t.toDoubleOrNull() ?: t.toLongOrNull() ?: throw EgmException(
                        "工具注解 $field 不是合法 JSON: $raw",
                    )
                }
            }
        }
    }

    /** 解析 meta 注解 JSON：必须是对象；留空返回 [JSONObject.NULL]。 */
    private fun parseMetaAnnotation(raw: String): Any? {
        val t = raw.trim()
        if (t.isEmpty()) return JSONObject.NULL
        val parsed = try {
            JSONObject(t)
        } catch (e: Throwable) {
            throw EgmException("工具注解 meta 必须是 JSON 对象: $raw", e)
        }
        return parsed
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
            List::class.java -> (raw as JSONArray).toPlainList()
            Map::class.java -> (raw as JSONObject).toPlainMap()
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
}
