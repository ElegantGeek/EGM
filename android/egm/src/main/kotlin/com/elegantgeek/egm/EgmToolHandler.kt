package com.elegantgeek.egm

/**
 * 动态工具处理函数（0.13.0 新增）。
 *
 * 入参为工具 `arguments` JSON 对象字符串；返回值遵循 EGM 工具结果载荷约定
 * （合法 JSON 值或文本；空值合法）。可能在 tokio 工作线程并发调用，实现必须线程安全；
 * 需要切主线程的逻辑由实现自行派发。
 *
 * 抛出的异常由 Rust 侧转为 `isError=true` 的原生 `CallToolResult` 错误结果，不会导致 JNI/JVM 崩溃。
 */
fun interface EgmToolHandler {
    /**
     * @param argumentsJson 工具入参 JSON 对象字符串（无参时为 `{}`）。
     * @return 结果载荷（JSON 值或文本）。
     */
    fun call(argumentsJson: String): String
}
