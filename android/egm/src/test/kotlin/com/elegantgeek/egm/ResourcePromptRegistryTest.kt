package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.json.JSONObject
import org.junit.Test

/** 静态资源 / 提示注解扫描、descriptor 输出与反射约束的纯 JVM 单测（不触 native）。 */
class ResourcePromptRegistryTest {

    class Holder {
        @EgmResource(
            uri = "resource://note/readme",
            name = "readme",
            title = "说明",
            description = "静态说明文本",
            mimeType = "text/markdown",
        )
        fun readme(): String = "# Hello"

        @EgmResource(uri = "resource://note/inline")
        fun inlineResource(@Suppress("UNUSED_PARAMETER") optional: String?): String = "inline"

        @EgmPrompt(name = "greet", title = "问候", description = "生成问候语")
        fun greet(@EgmToolParam(description = "用户名") name: String): String = "你好，{name}"

        @EgmPrompt(name = "plain")
        fun plain(): String = "无参提示"
    }

    @Test
    fun resourceDescriptorsCarryStaticContentAndFields() {
        val registry = ToolRegistry().scan(listOf(Holder()))
        assertEquals(2, registry.resourceDescriptors.size)
        val byUri = registry.resourceDescriptors.associateBy { JSONObject(it).getString("uri") }

        val full = byUri.getValue("resource://note/readme")
        val fullObj = JSONObject(full)
        assertEquals("readme", fullObj.getString("name"))
        assertEquals("说明", fullObj.getString("title"))
        assertEquals("静态说明文本", fullObj.getString("description"))
        assertEquals("text/markdown", fullObj.getString("mimeType"))
        assertEquals("# Hello", fullObj.getString("content"))

        val inlineObj = JSONObject(byUri.getValue("resource://note/inline"))
        // name 留空时回退 uri
        assertEquals("resource://note/inline", inlineObj.getString("name"))
        assertEquals("inline", inlineObj.getString("content"))
        assertEquals("text/plain", inlineObj.getString("mimeType"))
    }

    @Test
    fun promptDescriptorsDeriveArgumentsAndMessages() {
        val registry = ToolRegistry().scan(listOf(Holder()))
        assertEquals(2, registry.promptDescriptors.size)
        val byName = registry.promptDescriptors.associateBy { JSONObject(it).getString("name") }

        val greet = JSONObject(byName.getValue("greet"))
        assertEquals("问候", greet.getString("title"))
        assertEquals("生成问候语", greet.getString("description"))
        val args = greet.getJSONArray("arguments")
        assertEquals(1, args.length())
        val arg0 = args.getJSONObject(0)
        assertEquals("name", arg0.getString("name"))
        assertEquals("用户名", arg0.getString("description"))
        assertTrue(arg0.getBoolean("required"))
        // 带参提示无法静态求值，消息列表留空
        assertEquals(0, greet.getJSONArray("messages").length())

        val plain = JSONObject(byName.getValue("plain"))
        val messages = plain.getJSONArray("messages")
        assertEquals(1, messages.length())
        val msg0 = messages.getJSONObject(0)
        assertEquals("user", msg0.getString("role"))
        assertEquals("无参提示", msg0.getString("text"))
        assertEquals(0, plain.getJSONArray("arguments").length())
    }

    @Test
    fun resourceWithNonStringOutputRejected() {
        assertThrows(EgmException::class.java) {
            ToolRegistry().scan(listOf(BadResourceType()))
        }
    }

    @Test
    fun resourceWithTwoParamsRejected() {
        assertThrows(EgmException::class.java) {
            ToolRegistry().scan(listOf(BadResourceArity()))
        }
    }

    @Test
    fun promptWithNonStringParamRejected() {
        assertThrows(EgmException::class.java) {
            ToolRegistry().scan(listOf(BadPromptParam()))
        }
    }

    @Test
    fun duplicateResourceUriRejected() {
        val ex = assertThrows(EgmException::class.java) {
            ToolRegistry().scan(listOf(DuplicateResource()))
        }
        assertTrue(ex.message.orEmpty().contains("duplicate resource"))
    }

    @Test
    fun duplicatePromptNameRejected() {
        val ex = assertThrows(EgmException::class.java) {
            ToolRegistry().scan(listOf(DuplicatePrompt()))
        }
        assertTrue(ex.message.orEmpty().contains("duplicate prompt"))
    }

    class BadResourceType {
        @EgmResource(uri = "resource://bad/type")
        fun bad(): Int = 1
    }

    class BadResourceArity {
        @EgmResource(uri = "resource://bad/arity")
        fun bad(a: String, b: String): String = ""
    }

    class BadPromptParam {
        @EgmPrompt(name = "bad_prompt")
        fun bad(n: Int): String = ""
    }

    class DuplicateResource {
        @EgmResource(uri = "resource://dup")
        fun first(): String = "1"

        @EgmResource(uri = "resource://dup")
        fun second(): String = "2"
    }

    class DuplicatePrompt {
        @EgmPrompt(name = "dup_prompt")
        fun first(): String = "1"

        @EgmPrompt(name = "dup_prompt")
        fun second(): String = "2"
    }
}
