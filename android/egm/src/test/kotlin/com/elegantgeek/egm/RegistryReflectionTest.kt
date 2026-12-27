package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue

/** 纯 JVM 反射分发验证：不经 JNI，直接驱动 ToolRegistry，定位问题在注册表还是 JNI 绑定。 */
class RegistryReflectionTest {

    class Tools {
        @EgmTool(name = "smoke_echo", title = "回显", description = "原样返回文本。", readOnly = true)
        fun echo(@EgmToolParam(description = "待回显文本") text: String): Map<String, Any?> =
            mapOf("echo" to text)

        @EgmTool(name = "smoke_add", title = "加法", description = "两整数求和。", readOnly = true, idempotent = true)
        fun add(
            @EgmToolParam(description = "加数 a") a: Int,
            @EgmToolParam(description = "加数 b") b: Int,
        ): Int = a + b
    }

    @Test
    fun scanAndInvoke() {
        val registry = ToolRegistry().scan(listOf(Tools()))
        assertEquals(2, registry.descriptors.size)

        // 参数名必须来自 Kotlin 元数据（text/a/b），不得退化为 arg0/arg1。
        val byName = registry.descriptors.associate {
            val d = JSONObject(it)
            d.getString("name") to d
        }
        val echoSchema = byName.getValue("smoke_echo").getJSONObject("inputSchema")
        assertEquals("text", echoSchema.getJSONArray("required").getString(0))
        assertFalse(echoSchema.getJSONObject("properties").has("arg0"))

        val addSchema = byName.getValue("smoke_add").getJSONObject("inputSchema")
        val addRequired = (0 until addSchema.getJSONArray("required").length())
            .map { addSchema.getJSONArray("required").getString(it) }
            .toSet()
        assertEquals(setOf("a", "b"), addRequired)
        val addProps = addSchema.getJSONObject("properties")
        assertFalse(addProps.has("arg0"))
        assertFalse(addProps.has("arg1"))

        // 0.4.0：descriptor 不再携带 middleware 字段。
        assertFalse(byName.getValue("smoke_echo").has("middleware"))
        assertFalse(byName.getValue("smoke_add").has("middleware"))

        val echo = registry.invoke("smoke_echo", """{"text":"hello-egm"}""")
        println("echo -> $echo")
        assert(echo.contains("hello-egm")) { "echo 回显缺失: $echo" }

        val add = registry.invoke("smoke_add", """{"a":1,"b":2}""")
        println("add -> $add")
        assert(add.contains("3")) { "add 结果缺失: $add" }
    }

    class SuspendTools {
        @EgmTool(name = "suspend_tool")
        suspend fun doThing(text: String): Map<String, Any?> = mapOf("x" to text)
    }

    @Test
    fun rejectSuspendFunction() {
        val ex = assertThrows(EgmException::class.java) { ToolRegistry().scan(listOf(SuspendTools())) }
        assert(ex.message?.contains("suspend") == true) { "未识别 suspend 函数: ${ex.message}" }
    }

    class VarargTools {
        @EgmTool(name = "vararg_tool")
        fun join(vararg xs: String): String = xs.joinToString()
    }

    @Test
    fun rejectVarargParameter() {
        val ex = assertThrows(EgmException::class.java) { ToolRegistry().scan(listOf(VarargTools())) }
        assert(ex.message?.contains("vararg") == true) { "未识别 vararg 参数: ${ex.message}" }
    }

    @Test
    fun typeMismatchIsWrappedAsEgmException() {
        val registry = ToolRegistry().scan(listOf(Tools()))
        val ex = assertThrows(EgmException::class.java) {
            registry.invoke("smoke_add", """{"a":"not-a-number","b":2}""")
        }
        assert(ex.message?.contains("param 'a'") == true) { "缺参数名: ${ex.message}" }
        assert(ex.message?.contains("int", ignoreCase = true) == true) { "缺期望类型: ${ex.message}" }
        assert(ex.cause != null) { "类型不匹配 cause 未透传" }
    }

    class MixedTools {
        @EgmTool(name = "opt_tool")
        fun optional(
            text: String?,
            n: Int = 0,
            @EgmToolParam req: String,
        ): Map<String, Any?> = mapOf("ok" to true)

        @EgmTool(name = "bool_tool")
        fun flip(flag: Boolean): Boolean = !flag

        @EgmTool(name = "list_tool")
        fun join(xs: List<String>): String = xs.joinToString()

        @EgmTool(name = "map_tool")
        fun size(m: Map<String, Any?>): Int = m.size
    }

    class DupA {
        @EgmTool(name = "dup_tool")
        fun a(): String = "a"
    }

    class DupB {
        @EgmTool(name = "dup_tool")
        fun b(): String = "b"
    }

    @Test
    fun duplicateToolNameRejected() {
        val ex = assertThrows(EgmException::class.java) {
            ToolRegistry().scan(listOf(DupA(), DupB()))
        }
        assert(ex.message?.contains("dup_tool") == true) { "未识别重名工具: ${ex.message}" }
    }

    @Test
    fun nullableAndOptionalParamsNotRequired() {
        val registry = ToolRegistry().scan(listOf(MixedTools()))
        val byName = registry.descriptors.associate {
            val d = JSONObject(it)
            d.getString("name") to d
        }
        val schema = byName.getValue("opt_tool").getJSONObject("inputSchema")
        val required = (0 until schema.getJSONArray("required").length())
            .map { schema.getJSONArray("required").getString(it) }
            .toSet()
        assertEquals(setOf("req"), required)
    }

    @Test
    fun unknownToolThrowsEgmException() {
        val registry = ToolRegistry().scan(listOf(Tools()))
        val ex = assertThrows(EgmException::class.java) {
            registry.invoke("no_such_tool", "{}")
        }
        assert(ex.message?.contains("no_such_tool") == true) { "未知工具未抛 EgmException: ${ex.message}" }
    }

    @Test
    fun booleanMismatchIsWrapped() {
        val registry = ToolRegistry().scan(listOf(MixedTools()))
        val ex = assertThrows(EgmException::class.java) {
            registry.invoke("bool_tool", """{"flag":"yes"}""")
        }
        assert(ex.message?.contains("param 'flag'") == true) { "缺参数名: ${ex.message}" }
        assert(ex.message?.contains("boolean", ignoreCase = true) == true) { "缺期望类型: ${ex.message}" }
        assert(ex.cause != null) { "类型不匹配 cause 未透传" }
    }

    @Test
    fun listMismatchIsWrapped() {
        val registry = ToolRegistry().scan(listOf(MixedTools()))
        val ex = assertThrows(EgmException::class.java) {
            registry.invoke("list_tool", """{"xs":"not-a-list"}""")
        }
        assert(ex.message?.contains("param 'xs'") == true) { "缺参数名: ${ex.message}" }
        assert(ex.cause != null) { "类型不匹配 cause 未透传" }
    }

    @Test
    fun mapMismatchIsWrapped() {
        val registry = ToolRegistry().scan(listOf(MixedTools()))
        val ex = assertThrows(EgmException::class.java) {
            registry.invoke("map_tool", """{"m":[1,2,3]}""")
        }
        assert(ex.message?.contains("param 'm'") == true) { "缺参数名: ${ex.message}" }
        assert(ex.cause != null) { "类型不匹配 cause 未透传" }
    }

    @Test
    fun builderValidationRejectsInvalidConfig() {
        assertThrows(EgmException::class.java) { EgmServer.Builder().apply { port = 70000 }.build() }
        assertThrows(EgmException::class.java) { EgmServer.Builder().apply { path = "mcp" }.build() }
        assertThrows(EgmException::class.java) { EgmServer.Builder().apply { maxConcurrent = 0 }.build() }
        assertThrows(EgmException::class.java) { EgmServer.Builder().apply { shutdownTimeoutMs = -1 }.build() }
    }

    @Test
    fun builderDefaultNetworkModeIsSelectedLoopback() {
        val builder = EgmServer.Builder()
        assertEquals(EgmNetworkMode.Selected(listOf("127.0.0.1")), builder.networkMode)
        builder.build()
    }

    @Test
    fun selectedModeRejectsInvalidIpsAndEmptyList() {
        assertThrows(EgmException::class.java) {
            EgmServer.Builder().apply { networkMode = EgmNetworkMode.Selected(listOf("0.0.0.0")) }.build()
        }
        assertThrows(EgmException::class.java) {
            EgmServer.Builder().apply { networkMode = EgmNetworkMode.Selected(listOf("::1")) }.build()
        }
        assertThrows(EgmException::class.java) {
            EgmServer.Builder().apply { networkMode = EgmNetworkMode.Selected(listOf("2001:db8::1")) }.build()
        }
        assertThrows(EgmException::class.java) {
            EgmServer.Builder().apply { networkMode = EgmNetworkMode.Selected(listOf("not-an-ip")) }.build()
        }
        val emptyErr = assertThrows(EgmException::class.java) {
            EgmServer.Builder().apply { networkMode = EgmNetworkMode.Selected(emptyList()) }.build()
        }
        assertTrue("空列表报错信息不清: ${emptyErr.message}", emptyErr.message?.contains("不能为空") == true)
    }

    @Test
    fun allModeBuildsWithoutSelectionListAndBlankTokenStillBuilds() {
        EgmServer.Builder().apply {
            networkMode = EgmNetworkMode.All
            token = "   "
        }.build()
        EgmServer.Builder().apply {
            networkMode = EgmNetworkMode.Selected(listOf("127.0.0.1", "127.0.0.1"))
            token = "   "
        }.build()
    }
}
