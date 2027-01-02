package com.elegantgeek.egm

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** 0.13.0 动态工具纯逻辑单测：descriptor 组装、native ToolInfo/status 解析、enabled 默认值。 */
class EgmDynamicToolTest {

    @Test
    fun descriptorJsonCarriesCamelCaseFieldsAndOptionalMetadata() {
        val tool = EgmDynamicTool(
            name = "com.example.echo",
            description = "echo args",
            title = "Echo",
            inputSchemaJson = """{"type":"object","properties":{"text":{"type":"string"}}}""",
            outputSchemaJson = """{"type":"object"}""",
            annotationsJson = """{"readOnlyHint":true}""",
            metaJson = """{"egm/taskSupport":"optional","host":{"k":1}}""",
            handler = EgmToolHandler { it },
        )
        val obj = JSONObject(tool.descriptorJson())
        assertEquals("com.example.echo", obj.getString("name"))
        assertEquals("Echo", obj.getString("title"))
        assertEquals("echo args", obj.getString("description"))
        assertEquals("object", obj.getJSONObject("inputSchema").getString("type"))
        assertEquals("object", obj.getJSONObject("outputSchema").getString("type"))
        assertTrue(obj.getJSONObject("annotations").getBoolean("readOnlyHint"))
        assertEquals("optional", obj.getJSONObject("meta").getString("egm/taskSupport"))
        assertFalse(obj.has("enabled"))
        assertFalse(obj.has("handler"))
    }

    @Test
    fun descriptorJsonOmitsOptionalNullsAndDefaultsInputSchema() {
        val tool = EgmDynamicTool(
            name = "plain",
            description = "plain tool",
            handler = EgmToolHandler { "ok" },
        )
        val obj = JSONObject(tool.descriptorJson())
        assertEquals("plain", obj.getString("name"))
        assertEquals("""{"type":"object"}""", obj.getJSONObject("inputSchema").toString())
        assertFalse(obj.has("title"))
        assertFalse(obj.has("outputSchema"))
        assertFalse(obj.has("annotations"))
        assertFalse(obj.has("meta"))
    }

    @Test
    fun descriptorJsonRejectsInvalidJsonOrNonObjectOptionalFields() {
        fun assertInvalid(build: () -> EgmDynamicTool) {
            try {
                build().descriptorJson()
                fail("应抛 EgmException")
            } catch (e: EgmException) {
                assertTrue(e.message.orEmpty().contains("JSON 对象"))
            }
        }
        assertInvalid { EgmDynamicTool("x", "d", inputSchemaJson = "[]", handler = EgmToolHandler { "" }) }
        assertInvalid { EgmDynamicTool("x", "d", inputSchemaJson = "{bad", handler = EgmToolHandler { "" }) }
        assertInvalid { EgmDynamicTool("x", "d", outputSchemaJson = "\"str\"", handler = EgmToolHandler { "" }) }
        assertInvalid { EgmDynamicTool("x", "d", annotationsJson = "null", handler = EgmToolHandler { "" }) }
        assertInvalid { EgmDynamicTool("x", "d", metaJson = "[1,2]", handler = EgmToolHandler { "" }) }
    }

    @Test
    fun nameAndDescriptionArePassedThroughForNativeValidation() {
        // Kotlin 不复制名称规则：非法名（空格/超长）原样交给 native core 校验，不在 Kotlin 预判。
        val tool = EgmDynamicTool(
            name = "bad name",
            description = "desc",
            handler = EgmToolHandler { "ok" },
        )
        assertEquals("bad name", JSONObject(tool.descriptorJson()).getString("name"))
    }

    @Test
    fun parseNativeToolInfosReadsSnakeCaseFieldsAndEnabled() {
        val raw = """[
            {"name":"zeta","description":"z","input_schema":{"type":"object"},"enabled":false},
            {"name":"alpha","title":"Alpha","description":"a",
             "input_schema":{"type":"object","properties":{"x":{"type":"string"}}},
             "output_schema":{"type":"object"},
             "annotations":{"readOnlyHint":true,"destructiveHint":true,"idempotentHint":true,"openWorldHint":true},
             "meta":{"egm/taskSupport":"optional","nested":{"k":"v"}},
             "has_context":false,"enabled":true}
        ]"""
        val tools = parseNativeToolInfos(raw)
        assertEquals(listOf("alpha", "zeta"), tools.map { it.name })
        val alpha = tools[0]
        assertEquals("Alpha", alpha.title)
        assertTrue(alpha.readOnly)
        assertTrue(alpha.destructive)
        assertTrue(alpha.idempotent)
        assertTrue(alpha.openWorld)
        assertEquals(mapOf("type" to "object"), alpha.outputSchema)
        assertEquals("optional", alpha.meta?.get("egm/taskSupport"))
        @Suppress("UNCHECKED_CAST")
        val nested = alpha.meta?.get("nested") as Map<String, Any?>
        assertEquals("v", nested["k"])
        assertTrue(alpha.enabled)
        assertFalse(tools[1].enabled)
        assertNull(tools[1].title)
        assertNull(tools[1].outputSchema)
        assertNull(tools[1].meta)
    }

    @Test
    fun legacyNativeToolInfoWithoutEnabledDefaultsToTrue() {
        val tools = parseNativeToolInfos("""[{"name":"old","description":"","input_schema":{"type":"object"}}]""")
        assertTrue(tools.single().enabled)
    }

    @Test
    fun toolInfoEnabledDefaultsTrueAndStatusParsesDisabledTools() {
        assertTrue(EgmToolInfo("t", null, "", emptyMap(), false, false, false, false).enabled)
        val st = EgmStatus.fromJson(
            """{"status":"running","running":true,"addr":"127.0.0.1","port":1234,"addrs":["127.0.0.1:1234"],
                "tools":["a"],"disabledTools":["b","c"],"registeredToolCount":3}""",
        )
        assertTrue(st.running)
        assertEquals(listOf("a"), st.tools)
        assertEquals(listOf("b", "c"), st.disabledTools)

        val unrun = EgmStatus.fromJson("""{"status":"stopped","running":false,"registered":["a"]}""")
        assertFalse(unrun.running)
        assertTrue(unrun.tools.isEmpty())
        assertTrue(unrun.disabledTools.isEmpty())
    }
}
