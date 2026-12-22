package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmToken] 生成格式 / 唯一性与脱敏安全性的纯 JVM 单测。 */
class EgmTokenTest {

    @Test
    fun generateHasFixedPrefixLengthAndIsUnique() {
        val t1 = EgmToken.generate()
        val t2 = EgmToken.generate()
        assertTrue(t1.startsWith("egm_"))
        // egm_ + Base64Url(32B) 无 padding = 4 + 43 = 47 字符
        assertEquals(47, t1.length)
        assertEquals(47, t2.length)
        assertNotEquals(t1, t2)
    }

    @Test
    fun maskDoesNotLeakFullToken() {
        val token = EgmToken.generate()
        val masked = EgmToken.mask(token)
        assertFalse(masked.contains(token))
        assertTrue(masked.startsWith("egm_"))
    }

    @Test
    fun maskHandlesBlankAndShortStrings() {
        assertEquals("(空)", EgmToken.mask(null))
        assertEquals("(空)", EgmToken.mask(""))
        assertEquals("(空)", EgmToken.mask("   "))
        assertTrue(EgmToken.mask("abc").endsWith("…"))
        assertTrue(EgmToken.mask("abc123xyz").endsWith("…"))
    }
}
