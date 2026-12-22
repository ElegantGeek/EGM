package com.elegantgeek.egm

/**
 * 标记一个 Kotlin/Java 方法为 EGM 宿主工具。
 *
 * 方法会被 [EgmServer.Builder.addTool] 传入的持有类反射扫描，描述 JSON 经 JNI 注册进 egm-core。
 *
 * @property name 工具名；留空则取方法名。需在同一服务器内唯一，建议 `domain_action` 形式。
 * @property title 人类可读标题（可空）。
 * @property description 工具说明，写入 tools/list 的 description。
 * @property readOnly 只读提示（annotations.readOnlyHint）。
 * @property destructive 破坏性提示（annotations.destructiveHint）。
 * @property idempotent 幂等提示（annotations.idempotentHint）。
 * @property openWorld 开放世界提示（annotations.openWorldHint）。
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
