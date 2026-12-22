package com.elegantgeek.egm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [EgmTargetProcess] 主进程判定与 Holder 单例 / 幂等停止的纯 JVM 单测。 */
class EgmTargetProcessTest {

    @Test
    fun isMainProcessOfMatchesPackageName() {
        assertTrue(EgmTargetProcess.isMainProcessOf("com.target", "com.target"))
        assertFalse(EgmTargetProcess.isMainProcessOf("com.target", "com.target:remote"))
        assertFalse(EgmTargetProcess.isMainProcessOf("com.target", "com.other"))
        assertFalse(EgmTargetProcess.isMainProcessOf("com.target", null))
        assertFalse(EgmTargetProcess.isMainProcessOf("com.target", ""))
        assertFalse(EgmTargetProcess.isMainProcessOf("com.target", "   "))
    }

    @Test
    fun holderNonMainProcessDoesNotBuildOrStart() {
        val holder = EgmTargetProcess.Holder()
        val builder = EgmServer.Builder()
        // 非主进程：返回 null，不 build、不 start（不触发 native 加载），get() 仍为 null。
        assertNull(holder.start("com.target", "com.target:remote", builder))
        assertNull(holder.get())
    }

    @Test
    fun holderStopIsIdempotent() {
        val holder = EgmTargetProcess.Holder()
        holder.stop()
        holder.stop()
        assertNull(holder.get())
    }
}
