package com.elegantgeek.egm

/** JNI 回调 → 注册表分发。异常不在这里吞掉：透传给 Rust，由其转为 `isError=true` 的原生 CallToolResult 错误结果。 */
internal class RegistryCallback(private val registry: ToolRegistry) : EgmToolCallback {
    override fun onToolCall(toolName: String, argumentsJson: String): String =
        registry.invoke(toolName, argumentsJson)
}
