package com.elegantgeek.egm

/**
 * JNI → Kotlin 回调接口。Rust 工作线程在收到 `tools/call` 时经 JNI 跳板调用。
 *
 * 实现必须线程安全（回调可能在 tokio 工作线程并发触发）；需要切主线程的逻辑由实现自行派发。
 * 抛出的异常由 Rust 侧捕获为 L2 `INTERNAL` 错误信封，不得 JNI crash。
 */
internal interface EgmToolCallback {
    /**
     * @param toolName 已注册工具名。
     * @param argumentsJson 工具入参 JSON 对象字符串。
     * @return 结果载荷 JSON 字符串（任意 JSON 值；空串/非 JSON 文本由 Rust 包装，见 M3-ANDROID.md）。
     */
    fun onToolCall(toolName: String, argumentsJson: String): String
}
