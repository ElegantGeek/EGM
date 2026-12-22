package com.elegantgeek.egm

import java.security.SecureRandom

/** Bearer token 生成与展示脱敏（固定格式由 SDK 统一维护：`egm_` + base64url(32B) 无 padding）。 */
object EgmToken {
    private const val PREFIX = "egm_"

    /** 生成高熵 Bearer token：`egm_` + Base64Url(32B 随机)，无 padding。 */
    @JvmStatic
    fun generate(): String {
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return PREFIX + Base64Url.encode(bytes)
    }

    /**
     * 展示用脱敏：保留前缀 `egm_` 与首尾少量字符（例如 `egm_AbCd…wXyZ`），不泄露完整 token。
     * null / 空白返回占位符；短串只做截断省略。
     */
    @JvmStatic
    fun mask(token: String?): String {
        if (token.isNullOrBlank()) return "(空)"
        if (token.length <= 10) return token.take(3) + "…"
        return token.take(6) + "…" + token.takeLast(4)
    }
}
