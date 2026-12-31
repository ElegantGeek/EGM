package com.elegantgeek.egm

import org.json.JSONObject

/**
 * EGM 宿主服务器门面。Builder 只收集核心配置并序列化为 JSON，validate/start 均经 JNI 调用
 * Rust `EgmConfig::from_json_str` 唯一校验入口；Kotlin 侧不复制校验规则。
 *
 * - 线程安全：start/stop/status/destroy 由内部锁串行化；start/stop 幂等。
 * - **阻塞调用**：[start]/[stop]/[destroy] 均会阻塞当前线程等待就绪/关闭/释放，**不得在 Android 主线程调用**，
 *   应放在后台线程 / 协程（IO 调度器）执行，结果回主线程刷新 UI，避免 ANR。
 * - 资源：实现 [Closeable]，close() 等价 stop()；进程退出前建议调用 [destroy] 释放 native 句柄与全局引用。
 * - 鉴权：强制 Bearer token；未显式配置时启动自动生成高熵随机 token（[bearerToken] 可读），不允许匿名访问。
 * - 企业可选模块（TLS/JWT/RBAC/限流/审计/Tasks/OAuth）不占用 Kotlin 公开 API：通过
 *   [Builder.advancedConfigJson] 透传对应 JSON 配置段（键名与 egm-core 配置一致），由 native 统一校验。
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

    /** 配置的绑定地址列表原始输入（具体 IPv4；默认 `["127.0.0.1"]`）。 */
    val bindAddresses: List<String> get() = builder.bindAddresses.toList()

    /** 最近一次状态快照；未启动为 null。 */
    fun status(): EgmStatus? = synchronized(lock) { status }

    /**
     * 返回已登记工具的完整列表（按工具名升序稳定排序，含 name/title/description/inputSchema/annotations/outputSchema/meta）。
     * 只扫描 Builder 的工具持有类，不启动服务、不发起网络请求；可随时调用（未启动也可用）。
     */
    fun listTools(): List<EgmToolInfo> = ToolRegistry().scan(builder.toolHolders()).toolInfos()

    /**
     * 校验当前配置（唯一真源：native `validateConfig` → Rust schema + validate）。
     * 非法时抛 [EgmException]，消息为 Rust 侧明确规则错误。
     */
    fun validate() {
        builder.validate()
    }

    /**
     * 扫描工具、资源、提示，创建 native 实例、登记工具/资源/提示并启动监听。
     * 重复调用不重复启动；启动失败会销毁已创建的 native 句柄并抛 [EgmException]。
     * 若保存后的 `bindAddresses` 为空（合法）：不监听、保持停止（[isRunning] 为 false、[status] 为 null），
     * 不抛异常、不自动回填 `127.0.0.1`。
     */
    fun start() {
        synchronized(lock) {
            if (isRunning) return
            // 启动前经 native 唯一入口校验（端口/路径/网络/并发/可选企业配置）。
            builder.validate()
            val registry = ToolRegistry().scan(builder.toolHolders())
            val token = resolveToken()
            val cfg = buildConfigJson(token)
            val cb = RegistryCallback(registry)
            val h = try {
                EgmNative.create(cfg, cb)
            } catch (t: Throwable) {
                throw EgmException("egm server create failed: ${t.message}", t)
            }
            if (h == 0L) throw EgmException("native create failed")
            handle = h
            callback = cb
            try {
                for (desc in registry.descriptors) EgmNative.registerTool(h, desc)
                for (desc in registry.resourceDescriptors) EgmNative.registerResource(h, desc)
                for (desc in registry.promptDescriptors) EgmNative.registerPrompt(h, desc)
                EgmNative.start(h)
                val parsed = EgmStatus.fromJson(EgmNative.status(h))
                if (!parsed.running) {
                    // 0.12.0：空 bindAddresses 合法——不监听、保持停止（不抛异常、不自动回填/绑定）。
                    runCatching { EgmNative.destroy(h) }
                    handle = 0L
                    callback = null
                    status = null
                    port = null
                    addr = null
                    addrs = null
                    isRunning = false
                    return
                }
                status = parsed
                port = parsed.port
                addr = parsed.addr
                addrs = parsed.addrs.ifEmpty { null }
            } catch (t: Throwable) {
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

    /**
     * 停止服务并释放端口，随后释放 native 句柄与 JNI 全局回调引用；未启动时静默返回。
     * 线程安全、幂等：重复调用安全；[start] 在 stop 后可重新创建新句柄，旧句柄不泄漏。
     */
    fun stop() {
        synchronized(lock) {
            if (handle != 0L) {
                if (isRunning) runCatching { EgmNative.stop(handle) }
                runCatching { EgmNative.destroy(handle) }
                handle = 0L
                callback = null
            }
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
    fun destroy() = stop()

    /**
     * 运行期广播某资源已更新（`notifications/resources/updated`）。
     * 未运行（handle==0 / isRunning=false）时抛 [EgmException]；native 侧异常包装为 [EgmException]。
     */
    fun notifyResourceUpdated(uri: String) {
        synchronized(lock) {
            if (!isRunning || handle == 0L) {
                throw EgmException("egm server 未运行，无法通知资源更新: $uri")
            }
            try {
                EgmNative.notifyResourceUpdated(handle, uri)
            } catch (t: Throwable) {
                throw EgmException("notifyResourceUpdated 失败: ${t.message}", t)
            }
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

    /** 序列化核心配置 + 可选 [Builder.advancedConfigJson]（深度合并，企业模块由 native 统一校验）。 */
    internal fun buildConfigJson(token: String): String {
        val server = JSONObject().put("name", builder.name).put("version", builder.version)
        builder.instructions?.let { server.put("instructions", it) }
        val bind = JSONObject().put("port", builder.port).put("path", builder.path)
        val addressesJson = org.json.JSONArray()
        builder.bindAddresses.forEach { addressesJson.put(it) }
        val network = JSONObject().put("addresses", addressesJson)
        val auth = JSONObject().put("enabled", true).put("token", token)
        val session = JSONObject().put("maxConcurrent", builder.maxConcurrent)
        val root = JSONObject()
            .put("server", server)
            .put("bind", bind)
            .put("network", network)
            .put("auth", auth)
            .put("session", session)

        if (builder.pageSize != 50) root.put("pagination", JSONObject().put("pageSize", builder.pageSize))
        if (!builder.elicitationEnabled) root.put("elicitation", JSONObject().put("enabled", false))
        if (!builder.loggingEnabled) root.put("logging", JSONObject().put("enabled", false))
        if (builder.allowedOrigins.isNotEmpty() || builder.whitelistPaths.isNotEmpty()) {
            val access = JSONObject()
            if (builder.allowedOrigins.isNotEmpty()) access.put("allowedOrigins", org.json.JSONArray(builder.allowedOrigins))
            if (builder.whitelistPaths.isNotEmpty()) access.put("whitelistPaths", org.json.JSONArray(builder.whitelistPaths))
            root.put("access", access)
        }
        val advanced = builder.advancedConfigJson?.trim().orEmpty()
        if (advanced.isNotEmpty()) {
            val override = try {
                JSONObject(advanced)
            } catch (t: Throwable) {
                throw EgmException("builder.advancedConfigJson 不是合法 JSON 对象: ${t.message}", t)
            }
            deepMerge(root, override)
            // 强制鉴权协议：核心层仍以 token 为准（JWT/principals 等附加键保留）。
            val mergedAuth = root.optJSONObject("auth") ?: JSONObject()
            mergedAuth.put("enabled", true).put("token", token)
            root.put("auth", mergedAuth)
        }
        return root.toString()
    }

    private fun deepMerge(target: JSONObject, source: JSONObject) {
        val keys = source.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = source.opt(key)
            val existing = target.opt(key)
            if (value is JSONObject && existing is JSONObject) {
                deepMerge(existing, value)
            } else {
                target.put(key, value)
            }
        }
    }

    /** 服务器装配器。属性可直接赋值，[addTool] 链式追加工具持有类。 */
    class Builder {
        /** MCP 实现名称（initialize 响应 `serverInfo.name`）。 */
        var name: String = "egm-android"

        /** MCP 实现版本（`serverInfo.version`）。 */
        var version: String = "0.12.0"

        /** 发给客户端的使用说明；可空。 */
        var instructions: String? = null

        /** 静态 Bearer token；留空则启动时自动生成 `egm_` + Base64Url(32B 随机)。 */
        var token: String? = null

        /**
         * 要绑定的具体 IPv4 地址列表（多选/全选/清空；去重、保持顺序），默认 `["127.0.0.1"]`。
         * 空列表合法 = 0 项（不监听，`start()` 保持停止且不报错），不自动回填。
         * 规则由 native 统一校验（拒绝 0.0.0.0、IPv6、方括号、主机名、链路本地、组播、广播与非法 IPv4）。
         */
        var bindAddresses: MutableList<String> = mutableListOf("127.0.0.1")

        /** 绑定端口；`0` = 系统分配空闲端口（实际端口回读见 [EgmServer.port]）。 */
        var port: Int = 0

        /** MCP 端点路径，默认 `/mcp`。 */
        var path: String = "/mcp"

        /** 并发在途请求上限。 */
        var maxConcurrent: Int = 16

        /** 列表分页大小；`0` = 不分页；默认 50。 */
        var pageSize: Int = 50

        /** 是否启用 elicitation（默认启用）。 */
        var elicitationEnabled: Boolean = true

        /** 是否启用结构化日志通知（默认启用）。 */
        var loggingEnabled: Boolean = true

        /** CORS 允许来源列表（默认空 = 不附加 Origin 白名单）。 */
        var allowedOrigins: MutableList<String> = mutableListOf()

        /** 路径白名单（默认空 = 取 core 默认 `/mcp`）。 */
        var whitelistPaths: MutableList<String> = mutableListOf()

        /**
         * 可选企业模块配置 JSON（对象字符串，深度合并进最终配置根）：
         * `tls` / `auth.jwt` / `auth.principals` / `rateLimit` / `audit` / `tasks` / `oauth` 等键
         * 与 egm-core 配置一致；规则校验完全由 native 唯一入口执行。默认 null。
         */
        var advancedConfigJson: String? = null

        private val tools = mutableListOf<Any>()

        /** 已登记的工具持有类（只读视图，供装配期反射扫描）。 */
        internal fun toolHolders(): List<Any> = tools

        /** 追加工具持有类（任意含 [EgmTool] / [EgmResource] / [EgmPrompt] 方法的对象）。 */
        fun addTool(vararg holders: Any): Builder {
            tools.addAll(holders)
            return this
        }

        /** 批量追加工具持有类。 */
        fun addTools(holders: List<Any>): Builder {
            tools.addAll(holders)
            return this
        }

        /** 返回当前已添加工具的完整列表（按工具名升序稳定排序；不启动服务）。 */
        fun listTools(): List<EgmToolInfo> = ToolRegistry().scan(tools).toolInfos()

        /** 装配 [EgmServer]（经 native 唯一校验入口校验）；尚未启动，调用 [EgmServer.start] 后监听。 */
        fun build(): EgmServer {
            validate()
            return EgmServer(this)
        }

        /** 校验当前配置：调用 JNI `validateConfig`（Rust schema + validate 唯一真源）。 */
        fun validate() {
            val server = EgmServer(this)
            val validationToken = token?.takeIf { it.isNotBlank() }
                ?: "egm_validation_placeholder_00000000000000000000000000000000"
            val cfg = server.buildConfigJson(validationToken)
            try {
                EgmNative.validateConfig(cfg)
            } catch (t: Throwable) {
                throw EgmException(t.message ?: "egm config validation failed", t)
            }
        }
    }
}
