package com.elegantgeek.egm

/**
 * 标记一个 Kotlin/Java 方法为 EGM 宿主工具。
 *
 * 方法会被 [EgmServer.Builder.addTool] 传入的持有类反射扫描，描述 JSON 经 JNI 注册进 egm-core。
 *
 * @property name 工具名；留空则取方法名。需在同一服务器内唯一；规则由 native 单点校验：
 *   长度 1–64，字符仅 `[A-Za-z0-9_.-]`，首字符须为 ASCII 字母或数字（允许 `domain.action`、`a-b.c` 等）。
 * @property title 人类可读标题（可空）。
 * @property description 工具说明，写入 tools/list 的 description。
 * @property readOnly 只读提示（annotations.readOnlyHint）。
 * @property destructive 破坏性提示（annotations.destructiveHint）。
 * @property idempotent 幂等提示（annotations.idempotentHint）。
 * @property openWorld 开放世界提示（annotations.openWorldHint）。
 * @property outputSchema 输出 JSON Schema 的 JSON 对象字符串（如 `{"type":"string"}`）；留空表示不声明。
 *   必须是 JSON 对象；扫描期解析为非对象（标量 / 数组 / 字符串）抛 [EgmException]。0.10.0 新增。
 * @property meta 工具扩展元数据的 JSON 对象字符串（如 `{"egm/taskSupport":"optional"}`）；留空表示不声明。
 *   必须是 JSON 对象；扫描期解析失败抛 [EgmException]。0.10.0 新增。
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class EgmTool(
    val name: String = "",
    val title: String = "",
    val description: String = "",
    val readOnly: Boolean = false,
    val destructive: Boolean = false,
    val idempotent: Boolean = false,
    val openWorld: Boolean = false,
    val outputSchema: String = "",
    val meta: String = "",
)

/**
 * 标记一个 Kotlin/Java 方法为 EGM 静态资源。
 *
 * 方法在装配/启动扫描阶段被**静态求值**一次：返回值作为资源 content 写入描述符注册；
 * 不存在运行期资源回调，方法内不得依赖工具调用参数或异步状态。
 *
 * 方法约束：
 * - 无参，或仅有一个可选（可空）参数；
 * - 返回值类型必须是 [String]；
 * - 方法抛异常或返回非 String 时，扫描期抛 [EgmException]。
 *
 * @property uri 资源 URI（必填，同一服务器内唯一）。
 * @property name 资源名；留空取 [uri]。
 * @property title 人类可读标题（可空）。
 * @property description 资源说明（可空）。
 * @property mimeType 资源 MIME 类型，默认 `text/plain`。
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class EgmResource(
    val uri: String,
    val name: String = "",
    val title: String = "",
    val description: String = "",
    val mimeType: String = "text/plain",
)

/**
 * 标记一个 Kotlin/Java 方法为 EGM 静态提示模板。
 *
 * 方法约束：
 * - 无参，或全部参数均为 [String]；参数名/必填性由反射推导为提示 arguments；
 * - 返回值类型必须是 [String]；无参方法在扫描阶段静态求值，返回文本作为一条 `user` 消息；
 *   带参方法的消息列表留空（模板由客户端按 arguments 填充）。
 *
 * @property name 提示名；留空取方法名。同一服务器内唯一。
 * @property title 人类可读标题（可空）。
 * @property description 提示说明（可空）。
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class EgmPrompt(
    val name: String = "",
    val title: String = "",
    val description: String = "",
)

/**
 * 工具参数补充元数据。参数名优先取 Kotlin 元数据 `KParameter.name`（无需 `-java-parameters`），
 * Java 反射名 `MethodParameters` 仅作兜底。
 *
 * @property description 参数说明。
 * @property required 是否必填；默认必填。可空类型（`String?` 等）由 schema 推导为可选，可在此显式覆盖。
 */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class EgmToolParam(
    val description: String = "",
    val required: Boolean = true,
)
