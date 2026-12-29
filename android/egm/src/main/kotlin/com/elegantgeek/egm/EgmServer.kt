package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject

/**
 * EGM 宿主服务器门面。Builder 装配配置与工具持有类，start() 经 JNI 桥拉起 egm-core HTTP 服务。
 *
 * - 线程安全：start/stop/status/destroy 由内部锁串行化；start/stop 幂等。
 * - **阻塞调用**：[start]/[stop]/[destroy] 均会阻塞当前线程等待就绪/关闭/释放，**不得在 Android 主线程调用**，
 *   应放在后台线程 / 协程（IO 调度器）执行，结果回主线程刷新 UI，避免 ANR。
 * - 资源：实现 [Closeable]，close() 等价 stop()；进程退出前建议调用 [destroy] 释放 native 句柄与全局引用。
 * - 鉴权：强制 Bearer token；未显式配置时启动自动生成高熵随机 token（[bearerToken] 可读），不允许匿名访问。
 * - 工具结果：工具方法返回值由 Rust 侧映射为原生 MCP `CallToolResult`（Map → structuredContent；
 *   String / 标量 / 列表 → text；Kotlin 异常 → `isError=true` 的原生错误结果），SDK 不额外封装结果载荷。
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

    /** 实际使用的 Bearer token（显式配置或启动自动生成）；启动后必非空。 */
    @Volatile
    var bearerToken: String = ""
        private set

    /** 实际监听端口（端口回读，不等于配置端口）；未启动为 null。 */
    @Volatile
    var port: Int? = null
        private set

    /** 实际监听主地址；未启动为 null。 */
    @Volatile
    var addr: String? = null
        private set

    /** 实际绑定的全部 socket 地址串（IPv4 `host:port`）；未启动为 null。 */
    @Volatile
    var addrs: List<String>? = null
        private set

    /** 配置的 MCP 端点路径。 */
    val path: String get() = builder.path

    /** 配置的绑定地址列表原始输入（具体 IPv4；默认 `["127.0.0.1"]`）；不去重，去重与校验在 `build()`/`start()`/配置序列化阶段进行。 */
    val bindAddresses: List<String> get() = builder.bindAddresses.toList()

    /** 最近一次状态快照；未启动为 null。 */
    fun status(): EgmStatus? = synchronized(lock) { status }

    /**
     * 返回已登记工具的完整列表（按声明顺序，含 name/title/description/inputSchema/annotations）。
     * 只扫描 Builder 的工具持有类，不启动服务、不发起网络请求；可随时调用（未启动也可用）。
     */
    fun listTools(): List<EgmToolInfo> = ToolRegistry().scan(builder.toolHolders()).toolInfos()

    /**
     * 扫描工具、创建 native 实例、注册工具并启动监听。
     * 重复调用不重复启动；启动失败会销毁已创建的 native 句柄并抛 [EgmException]。
     */
    fun start() {
        synchronized(lock) {
            if (isRunning) return
            // build() 后 Builder 字段仍可变：启动前重新执行与 build() 相同的完整校验（端口/路径/网络/并发/超时）。
            builder.validate()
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
                val parsed = EgmStatus.fromJson(EgmNative.status(h))
                status = parsed
                port = parsed.port
                addr = parsed.addr
                addrs = parsed.addrs.ifEmpty { null }
            } catch (t: Throwable) {
                // status 解析失败同样视为启动失败：立即销毁 native 句柄并清空全部运行态。
                runCatching { EgmNative.destroy(h) }
                handle = 0L
                callback = null
                status = null
                port = null
                addr = null
                addrs = null
                isRunning = false
                throw EgmException("egm server start failed: ${t.message}", t)
            }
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
            addrs = null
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

    private fun resolveToken(): String {
        val explicit = builder.token?.takeIf { it.isNotBlank() }
        if (explicit != null) {
            bearerToken = explicit
            return explicit
        }
        val generated = EgmToken.generate()
        bearerToken = generated
        return generated
    }

    internal fun buildConfigJson(token: String): String {
        val server = JSONObject().put("name", builder.name).put("version", builder.version)
        builder.instructions?.let { server.put("instructions", it) }
        val bind = JSONObject()
            .put("port", builder.port)
            .put("path", builder.path)
        // 0.9.0：唯一网络配置 network.addresses（具体 IPv4 列表，统一走 EgmNetworks.validateBindAddresses
        // 校验、去重保序，不自动叠加 127.0.0.1；127.0.0.1 只是普通一项；空列表报错）。
        val normalizedIps = EgmNetworks.validateBindAddresses(builder.bindAddresses)
        // Android 的 org.json.JSONObject.put(String, Object) 遇到 Kotlin/Java List 会直接
        // 调用 List.toString()，序列化成字符串 "[\"127.0.0.1\"]" 而不是 JSON 数组；JVM 版
        // org.json 不会暴露该差异。这里必须显式构造 JSONArray 并逐个 put 字符串。
        val addressesJson = JSONArray()
        normalizedIps.forEach { addressesJson.put(it) }
        val network = JSONObject().put("addresses", addressesJson)
        val auth = JSONObject()
            .put("enabled", true)
            .put("token", token)
        val session = JSONObject()
            .put("maxConcurrent", builder.maxConcurrent)
            .put("shutdownTimeoutMs", builder.shutdownTimeoutMs)
        return JSONObject()
            .put("server", server)
            .put("bind", bind)
            .put("network", network)
            .put("auth", auth)
            .put("session", session)
            .put("tasks", JSONObject().put("enabled", builder.taskEnabled))
            .toString()
    }

    /** 服务器装配器。属性可直接赋值，[addTool] 链式追加工具持有类。 */
    class Builder {
        /** MCP 实现名称（initialize 响应 `serverInfo.name`）。 */
        var name: String = "egm-android"

        /** MCP 实现版本（`serverInfo.version`）。 */
        var version: String = "0.9.0"

        /** 发给客户端的使用说明；可空。 */
        var instructions: String? = null

        /**
         * 静态 Bearer token；留空则启动时自动生成 `egm_` + Base64Url(32B 随机)。
         * SDK 强制 token，不允许匿名访问。
         */
        var token: String? = null

        /**
         * 要绑定的具体 IPv4 地址列表（多选、去重、保持顺序），默认 `["127.0.0.1"]`（仅本机，安全默认）。
         * 只绑定列出的地址，不自动叠加 `127.0.0.1`，未列出的地址端口不开；空列表报错。
         * 校验拒绝 `0.0.0.0`、IPv6、方括号、主机名、链路本地、组播、广播与非法 IPv4。
         */
        var bindAddresses: MutableList<String> = mutableListOf("127.0.0.1")

        /** 绑定端口；`0` = 系统分配空闲端口（实际端口回读见 [EgmServer.port]）。 */
        var port: Int = 0

        /** MCP 端点路径，默认 `/mcp`。 */
        var path: String = "/mcp"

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

        /** 返回当前已添加工具的完整列表（按添加/声明顺序；不启动服务）。 */
        fun listTools(): List<EgmToolInfo> = ToolRegistry().scan(tools).toolInfos()

        /** 装配 [EgmServer]；尚未启动，调用 [EgmServer.start] 后监听。 */
        fun build(): EgmServer {
            validate()
            return EgmServer(this)
        }

        /** 装配/启动期参数校验；失败抛 [EgmException]，消息明确指出字段与取值范围。 */
        internal fun validate() {
            if (port !in 0..65535) throw EgmException("builder.port 必须在 0..65535 之间，实际 $port")
            if (path.isBlank()) throw EgmException("builder.path 不能为空")
            if (!path.startsWith("/")) throw EgmException("builder.path 必须以 '/' 开头，实际 '$path'")
            // 与 buildConfigJson / 宿主保存前校验统一复用 EgmNetworks.validateBindAddresses（空列表与非法项报错一致）。
            EgmNetworks.validateBindAddresses(bindAddresses)
            if (maxConcurrent <= 0) throw EgmException("builder.maxConcurrent 必须为正整数，实际 $maxConcurrent")
            if (shutdownTimeoutMs <= 0) throw EgmException("builder.shutdownTimeoutMs 必须为正整数（毫秒），实际 $shutdownTimeoutMs")
        }
    }
}
