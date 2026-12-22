package com.elegantgeek.egm

import org.json.JSONObject
import java.security.SecureRandom

/**
 * EGM 宿主服务器门面。Builder 装配配置与工具持有类，start() 经 JNI 桥拉起 egm-core HTTP 服务。
 *
 * - 线程安全：start/stop/status/destroy 由内部锁串行化；start/stop 幂等。
 * - **阻塞调用**：[start]/[stop]/[destroy] 均会阻塞当前线程等待就绪/关闭/释放，**不得在 Android 主线程调用**，
 *   应放在后台线程 / 协程（IO 调度器）执行，结果回主线程刷新 UI，避免 ANR。
 * - 资源：实现 [Closeable]，close() 等价 stop()；进程退出前建议调用 [destroy] 释放 native 句柄与全局引用。
 * - 鉴权：未显式配置 token 且未允许匿名时，启动时自动生成高熵随机 token（[bearerToken] 可读）。
 */
class EgmServer private constructor(private val builder: Builder) : AutoCloseable {

    private val lock = Any()
    private var handle: Long = 0L
    private var callback: RegistryCallback? = null
    private var status: EgmStatus? = null

    /** 当前是否在运行。 */
    @Volatile
    var isRunning: Boolean = false
        private set

    /** 实际使用的 Bearer token（自动生成或显式配置）；匿名模式为 null。 */
    @Volatile
    var bearerToken: String? = null
        private set

    /** 实际监听端口（端口回读，不等于配置端口）；未启动为 null。 */
    @Volatile
    var port: Int? = null
        private set

    /** 实际监听地址；未启动为 null。 */
    @Volatile
    var addr: String? = null
        private set

    /** 最近一次状态快照；未启动为 null。 */
    fun status(): EgmStatus? = synchronized(lock) { status }

    /**
     * 扫描工具、创建 native 实例、注册工具并启动监听。
     * 重复调用不重复启动；启动失败会销毁已创建的 native 句柄并抛 [EgmException]。
     */
    fun start() {
        synchronized(lock) {
        if (isRunning) return
        val registry = ToolRegistry().scan(builder.toolHolders())
        val token = resolveToken()
        val cfg = buildConfigJson(token)
        val cb = RegistryCallback(registry)
        val h = EgmNative.create(cfg, cb)
        if (h == 0L) throw EgmException("native create failed")
        handle = h
        callback = cb
        try {
            for (desc in registry.descriptors) EgmNative.registerTool(h, desc)
            EgmNative.start(h)
        } catch (t: Throwable) {
            runCatching { EgmNative.destroy(h) }
            handle = 0L
            callback = null
            throw EgmException("egm server start failed: ${t.message}", t)
        }
        status = EgmStatus.fromJson(EgmNative.status(h))
        port = status?.port
        addr = status?.addr
        isRunning = true
        }
    }

    /** 停止服务并释放端口；未启动时静默返回。线程安全、幂等。 */
    fun stop() {
        synchronized(lock) {
        if (!isRunning) return
        if (handle != 0L) runCatching { EgmNative.stop(handle) }
        isRunning = false
        status = null
        port = null
        addr = null
        }
    }

    /** 等价 [stop]（实现 [AutoCloseable]，便于 use 块管理）。 */
    override fun close() = stop()

    /** 停止并释放 native 句柄/JNI 全局引用。幂等；进程退出前建议调用。 */
    fun destroy() = synchronized(lock) {
        stop()
        if (handle != 0L) {
            runCatching { EgmNative.destroy(handle) }
            handle = 0L
            callback = null
        }
    }

    private fun resolveToken(): String? {
        val explicit = builder.token?.takeIf { it.isNotBlank() }
        if (explicit != null) {
            bearerToken = explicit
            return explicit
        }
        if (builder.allowAnonymous) {
            bearerToken = null
            return null
        }
        val generated = "egm_" + Base64Url.encode(ByteArray(32).also { SecureRandom().nextBytes(it) })
        bearerToken = generated
        return generated
    }

    private fun buildConfigJson(token: String?): String {
        val server = JSONObject().put("name", builder.name).put("version", builder.version)
        builder.instructions?.let { server.put("instructions", it) }
        val bind = JSONObject()
            .put("address", builder.host)
            .put("port", builder.port)
            .put("path", builder.path)
        val auth = JSONObject()
            .put("enabled", token != null)
            .put("allowAnonymous", builder.allowAnonymous)
        if (token != null) auth.put("token", token)
        val audit = JSONObject().put("enabled", true).put("ringSize", builder.auditRingSize)
        builder.auditPersistPath?.let { audit.put("persistPath", it) }
        val session = JSONObject()
            .put("maxConcurrent", builder.maxConcurrent)
            .put("shutdownTimeoutMs", builder.shutdownTimeoutMs)
        return JSONObject()
            .put("server", server)
            .put("bind", bind)
            .put("auth", auth)
            .put("audit", audit)
            .put("session", session)
            .put("tasks", JSONObject().put("enabled", builder.taskEnabled))
            .toString()
    }

    /** 服务器装配器。属性可直接赋值，[addTool] 链式追加工具持有类。 */
    class Builder {
        /** MCP 实现名称（initialize 响应 `serverInfo.name`）。 */
        var name: String = "egm-android"

        /** MCP 实现版本（`serverInfo.version`）。 */
        var version: String = "0.1.0"

        /** 发给客户端的使用说明；可空。 */
        var instructions: String? = null

        /** 静态 Bearer token；留空且非匿名时启动自动生成高熵随机 token。 */
        var token: String? = null

        /** 绑定地址，默认回环 `127.0.0.1`；不默认绑 `0.0.0.0`。 */
        var host: String = "127.0.0.1"

        /** 绑定端口；`0` = 系统分配空闲端口（实际端口回读见 [EgmServer.port]）。 */
        var port: Int = 0

        /** MCP 端点路径，默认 `/mcp`。 */
        var path: String = "/mcp"

        /** 审计环形缓冲容量（条数）。 */
        var auditRingSize: Int = 1024

        /** 审计持久化文件路径；null = 仅内存环形缓冲。 */
        var auditPersistPath: String? = null

        /** 是否允许匿名访问；仅建议本机调试显式开启。 */
        var allowAnonymous: Boolean = false

        /** 是否启用 Tasks 扩展（默认关闭）。 */
        var taskEnabled: Boolean = false

        /** 并发在途请求上限。 */
        var maxConcurrent: Int = 16

        /** 优雅关闭等待在途请求的超时（毫秒）。 */
        var shutdownTimeoutMs: Int = 10000

        private val tools = mutableListOf<Any>()

        /** 已登记的工具持有类（只读视图，供装配期反射扫描）。 */
        internal fun toolHolders(): List<Any> = tools

        /** 追加工具持有类（任意含 [EgmTool] 方法的对象）。 */
        fun addTool(vararg holders: Any): Builder {
            tools.addAll(holders)
            return this
        }

        /** 批量追加工具持有类。 */
        fun addTools(holders: List<Any>): Builder {
            tools.addAll(holders)
            return this
        }

        /** 装配 [EgmServer]；尚未启动，调用 [EgmServer.start] 后监听。 */
        fun build(): EgmServer {
            validate()
            return EgmServer(this)
        }

        /** 装配期参数校验；失败抛 [EgmException]，消息明确指出字段与取值范围。 */
        private fun validate() {
            if (host.isBlank()) throw EgmException("builder.host 不能为空")
            if (port !in 0..65535) throw EgmException("builder.port 必须在 0..65535 之间，实际 $port")
            if (path.isBlank()) throw EgmException("builder.path 不能为空")
            if (!path.startsWith("/")) throw EgmException("builder.path 必须以 '/' 开头，实际 '$path'")
            if (!token.isNullOrBlank() && allowAnonymous) {
                throw EgmException("builder.token 与 builder.allowAnonymous 不可同时配置：二者只能选其一（显式 token 或匿名访问）")
            }
            if (maxConcurrent <= 0) throw EgmException("builder.maxConcurrent 必须为正整数，实际 $maxConcurrent")
            if (shutdownTimeoutMs <= 0) throw EgmException("builder.shutdownTimeoutMs 必须为正整数（毫秒），实际 $shutdownTimeoutMs")
            if (auditRingSize <= 0) throw EgmException("builder.auditRingSize 必须为正整数，实际 $auditRingSize")
        }
    }
}
