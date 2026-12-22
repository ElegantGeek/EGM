package com.elegantgeek.egm

/**
 * EGM SDK 运行时异常：native 创建/启动失败、句柄无效、配置非法、工具重名等。
 *
 * @param message 错误描述，可直接展示给接入方。
 * @param cause 触发本次异常的底层原因（native 异常或 Kotlin 原始异常），可空。
 */
class EgmException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
