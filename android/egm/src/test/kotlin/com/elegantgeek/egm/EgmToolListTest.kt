package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class EgmToolListTest {
    class Tools {
        @EgmTool(title = "写备忘", description = "写一条备忘", destructive = true, idempotent = true, openWorld = true)
        fun note_add(@EgmToolParam(description = "文本") text: String): String = text

        @EgmTool(name = "alpha_ping", description = "ping", readOnly = true)
        fun ping(): String = "pong"
    }

    @Test
    fun builderAndServerListToolsReturnMetadataSortedByName() {
        val holder = Tools()
        val builder = EgmServer.Builder().apply { addTool(holder) }
        val fromBuilder = builder.listTools()
        // 按工具名升序稳定排序：alpha_ping 在前，与声明顺序无关。
        assertEquals(listOf("alpha_ping", "note_add"), fromBuilder.map { it.name })

        val ping = fromBuilder[0]
        assertNull(ping.title)
        assertEquals("ping", ping.description)
        assertTrue(ping.readOnly)
        assertFalse(ping.destructive)

        val note = fromBuilder[1]
        assertEquals("写备忘", note.title)
        assertEquals("写一条备忘", note.description)
        assertTrue(note.destructive)
        assertTrue(note.idempotent)
        assertTrue(note.openWorld)
        assertFalse(note.readOnly)
        val props = note.inputSchema["properties"] as Map<*, *>
        assertEquals("string", (props["text"] as Map<*, *>)["type"])
        val required = note.inputSchema["required"] as List<*>
        assertTrue(required.contains("text"))

        val server = builder.build()
        assertEquals(fromBuilder, server.listTools())
    }

    @Test
    fun toolWithNonObjectOutputSchemaFailsScan() {
        val scalar = EgmServer.Builder().addTool(ScalarOutputSchemaHolder())
        try {
            scalar.listTools()
            fail("标量 outputSchema 扫描应抛 EgmException")
        } catch (e: EgmException) {
            assertTrue(e.message.orEmpty().contains("outputSchema"))
        }
        val array = EgmServer.Builder().addTool(ArrayOutputSchemaHolder())
        try {
            array.listTools()
            fail("数组 outputSchema 扫描应抛 EgmException")
        } catch (e: EgmException) {
            assertTrue(e.message.orEmpty().contains("outputSchema"))
        }
    }

    class ScalarOutputSchemaHolder {
        @EgmTool(name = "scalar_schema", outputSchema = "\"true\"")
        fun scalar(): String = "ok"
    }

    class ArrayOutputSchemaHolder {
        @EgmTool(name = "array_schema", outputSchema = "[1]")
        fun array(): String = "ok"
    }

    @Test
    fun listToolsIsEmptyWithoutTools() {
        assertTrue(EgmServer.Builder().listTools().isEmpty())
        assertTrue(EgmServer.Builder().build().listTools().isEmpty())
    }

    @Test
    fun toolInfoCarriesOutputSchemaAndMetaWhenPresentAndNullOtherwise() {
        val holder = SchemaHolder()
        val tools = EgmServer.Builder().addTool(holder).listTools()

        val withSchema = tools.first { it.name == "schema_tool" }
        assertEquals(mapOf("type" to "string"), withSchema.outputSchema)
        assertEquals(mapOf("egm/taskSupport" to "optional"), withSchema.meta)

        val plain = tools.first { it.name == "plain_tool" }
        assertNull(plain.outputSchema)
        assertNull(plain.meta)
    }

    class SchemaHolder {
        @EgmTool(
            name = "schema_tool",
            outputSchema = """{"type":"string"}""",
            meta = """{"egm/taskSupport":"optional"}""",
        )
        fun schemaTool(): String = "ok"

        @EgmTool(name = "plain_tool")
        fun plainTool(): String = "ok"
    }
}
