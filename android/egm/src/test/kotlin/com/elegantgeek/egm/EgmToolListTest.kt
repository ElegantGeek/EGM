package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EgmToolListTest {
    class Tools {
        @EgmTool(title = "写备忘", description = "写一条备忘", destructive = true, idempotent = true, openWorld = true)
        fun note_add(@EgmToolParam(description = "文本") text: String): String = text

        @EgmTool(name = "alpha_ping", description = "ping", readOnly = true)
        fun ping(): String = "pong"
    }

    @Test
    fun builderAndServerListToolsReturnMetadataInDeclarationOrder() {
        val holder = Tools()
        val builder = EgmServer.Builder().apply { addTool(holder) }
        val fromBuilder = builder.listTools()
        assertEquals(listOf("note_add", "alpha_ping"), fromBuilder.map { it.name })

        val note = fromBuilder[0]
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

        val ping = fromBuilder[1]
        assertNull(ping.title)
        assertEquals("ping", ping.description)
        assertTrue(ping.readOnly)
        assertFalse(ping.destructive)

        val server = builder.build()
        assertEquals(fromBuilder, server.listTools())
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
