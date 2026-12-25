package com.elegantgeek.egm

/**
 * JNI → Kotlin 回调接口。Rust 工作线程在收到 `tools/call` 时经 JNI 跳板调用。
 *
 * 实现必须线程安全（回调可能在 tokio 工作线程并发触发）；需要切主线程的逻辑由实现自行派发。
 * 抛出的异常由 Rust 侧转为 `isError=true` 的原生 `CallToolResult` 错误结果，不得 JNI crash。
 */
internal interface EgmToolCallback {
    /**
     * @param toolName 已注册工具名。
     * @param argumentsJson 工具入参 JSON 对象字符串。
     * @return 结果载荷（任意 JSON 值；返回值由 Rust 侧映射为原生 `CallToolResult`，空值/非 JSON 文本按原生规则处理）。
     */
    fun onToolCall(toolName: String, argumentsJson: String): String
}
