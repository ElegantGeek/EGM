package com.elegantgeek.egm

/**
 * LSPosed / 多进程宿主辅助：把「是否在目标应用主进程启动、避免重复启动、随进程退出停止」的固定逻辑收进 SDK。
 * 普通应用直接嵌入 [EgmServer] 即可，无需本类；仅 LSPosed 模块 hook 到目标应用进程时使用。
 */
object EgmTargetProcess {

    /**
     * 当前进程是否为目标包的主进程（Android 主进程名默认等于包名）。
     *
     * @param targetPackage 目标应用包名。
     * @param processName 当前进程名；null / 空白视为未知进程。
     */
    @JvmStatic
    fun isMainProcessOf(targetPackage: String, processName: String?): Boolean {
        if (targetPackage.isBlank() || processName.isNullOrBlank()) return false
        return processName == targetPackage
    }

    /**
     * 目标主进程内单例持有 [EgmServer]；start 阻塞（调用方放后台线程），重复调用返回已有实例。
     */
    class Holder {
        @Volatile
        private var server: EgmServer? = null

        /** 当前持有的服务器实例；未启动或非目标主进程为 null。 */
        @Synchronized
        fun get(): EgmServer? = server

        /**
         * 非目标主进程返回 null（不 build、不 start，不触发 native 加载）；
         * 已启动返回已有实例；否则 build + start 并持有。
         */
        @Synchronized
        fun start(
            targetPackage: String,
            processName: String?,
            builder: EgmServer.Builder,
        ): EgmServer? {
            if (!isMainProcessOf(targetPackage, processName)) return null
            server?.let { return it }
            val srv = builder.build()
            srv.start()
            server = srv
            return srv
        }

        /** 停止并释放持有的实例；幂等。 */
        @Synchronized
        fun stop() {
            server?.destroy()
            server = null
        }
    }
}
