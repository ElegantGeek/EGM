package com.elegantgeek.egm.demo

import com.elegantgeek.egm.EgmTool
import com.elegantgeek.egm.EgmToolParam

/**
 * Demo 示例工具集（仅验证 SDK 桥接，不是 SDK 内置业务工具）。
 * 生产接入时由宿主 App 自行定义持有类与工具方法。
 */
class DemoTools {

    @EgmTool(
        name = "demo_echo",
        title = "回显文本",
        description = "原样返回输入文本，用于验证 JNI 回调链路与字符串往返。",
        readOnly = true,
    )
    fun echo(
        @EgmToolParam(description = "待回显文本") text: String,
    ): Map<String, Any?> = mapOf("echo" to text)

    @EgmTool(
        name = "demo_add",
        title = "整数加法",
        description = "返回两个整数之和，用于验证 integer 入参与数值返回。",
        readOnly = true,
        idempotent = true,
    )
    fun add(
        @EgmToolParam(description = "加数 a") a: Int,
        @EgmToolParam(description = "加数 b") b: Int,
    ): Int = a + b

    @EgmTool(
        name = "demo_failing",
        title = "必抛异常工具",
        description = "无条件抛出异常，用于验证宿主异常被 Rust 捕获为 L2 INTERNAL 错误信封，不发生 JNI crash。",
    )
    fun failing(): Map<String, Any?> {
        throw IllegalStateException("demo_failing: 预期内的工具异常（错误路径验证）")
    }
}
