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
 * - 动态工具（0.13.0）：运行中通过 [upsertTool] / [unregisterTool] / [setToolEnabled] 管理，
 *   [listTools] 运行中读取 native 完整注册表（含禁用项），[status] 实时刷新；动态工具不持久化，
 *   stop/destroy 后丢失，重新 start 只恢复 Builder 静态工具。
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

    /**
     * 返回最近一次状态快照；未启动（或空地址保持停止）为 null。
     * 运行中每次调用都会实时读取 native 状态并刷新缓存（`tools` / `disabledTools` 与注册表现状一致）。
     * native 状态读取/解析失败抛 [EgmException]。
     */
    fun status(): EgmStatus? = synchronized(lock) {
        if (!isRunning || handle == 0L) return null
        refreshStatusCacheLocked()
    }

    /**
     * 查询工具列表：
     * - 运行中：读取 native 注册表（静态 + 动态，含禁用项，按工具名升序，`enabled` 准确）；
     * - 未运行：扫描 Builder 静态持有类，`enabled` 恒为 true。
     *
     * 返回完整元数据（name/title/description/inputSchema/annotations/outputSchema/meta/enabled），
     * 不发起网络请求。native 调用或 JSON 解析失败抛 [EgmException]。
     */
    fun listTools(): List<EgmToolInfo> = synchronized(lock) {
        if (isRunning && handle != 0L) {
            val raw = try {
                EgmNative.listTools(handle)
            } catch (t: Throwable) {
                throw EgmException("listTools 失败: ${t.message}", t)
            }
            try {
                parseNativeToolInfos(raw)
            } catch (t: EgmException) {
                throw t
            } catch (t: Throwable) {
                throw EgmException("native listTools JSON 解析失败: ${t.message}", t)
            }
        } else {
            ToolRegistry().scan(builder.toolHolders()).toolInfos()
        }
    }

    /**
     * 校验当前配置（唯一真源：native `validateConfig` → Rust schema + validate）。
     * 非法时抛 [EgmException]，消息为 Rust 侧明确规则错误。
     */
    fun validate() {
        builder.validate()
    }

    /**
     * 扫描工具、资源、提示，创建 native 实例、登记工具/资源/提示并启动监听。
     * 重复调用不重复启动；启动失败会销毁已创建的 native 句柄并抛 [EgmException]（清理失败不静默）。
     * 若保存后的 `bindAddresses` 为空（合法）：不监听、保持停止（[isRunning] 为 false、[status] 为 null），
     * 不抛异常、不自动回填 `127.0.0.1`；若调用时服务正在运行，则先自动停服并释放旧监听与 native 句柄，
     * 清理失败抛 [EgmException]（不静默吞掉）。
     */
    fun start() {
        synchronized(lock) {
            if (isRunning) {
                if (effectiveAddressesEmpty()) {
                    // 运行中保存空 bindAddresses（含 advancedConfigJson 覆盖生效配置）：自动停服并释放旧监听/句柄（严格清理，失败抛异常）。
                    stopLocked()
                    return
                }
                return
            }
            if (handle != 0L) stopLocked()
            // 启动前经 native 唯一入口校验（端口/路径/网络/并发/可选企业配置）。
            builder.validate()
            val registry = ToolRegistry().scan(builder.toolHolders())
            val token = resolveToken()
            val cfg = buildConfigJson(token)
            val effectiveEmpty = addressesEmptyInConfig(cfg)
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
                val rawStatus = EgmNative.status(h)
                val statusObj = try {
                    JSONObject(rawStatus)
                } catch (t: Throwable) {
                    throw EgmException("native status 不是合法 JSON: ${t.message}", t)
                }
                val nativeError = statusObj.optString("error").trim()
                if (nativeError.isNotEmpty()) {
                    throw EgmException("native server start error: $nativeError")
                }
                val parsed = EgmStatus.fromJson(rawStatus)
                if (!parsed.running) {
                    if (!effectiveEmpty) {
                        throw EgmException(
                            "native server stopped unexpectedly while effective network.addresses is non-empty: $rawStatus",
                        )
                    }
                    // 0.13.0：空 bindAddresses 合法且为预期停止——不监听、保持停止（不抛异常、不自动回填/绑定）。
                    var cleanup: Throwable? = null
                    try {
                        EgmNative.destroy(h)
                    } catch (t: Throwable) {
                        cleanup = t
                    }
                    clearHandleLocked()
                    if (cleanup != null) {
                        throw EgmException("egm server 空地址停止清理失败: ${cleanup.message}", cleanup)
                    }
                    return
                }
                cacheStatusLocked(parsed)
            } catch (t: Throwable) {
                var cleanup: Throwable? = null
                if (handle != 0L) {
                    try {
                        EgmNative.destroy(h)
                    } catch (e: Throwable) {
                        cleanup = e
                    }
                    clearHandleLocked()
                }
                if (cleanup != null) {
                    throw EgmException(
                        "egm server start failed: ${t.message}; native cleanup failed: ${cleanup.message}",
                        t,
                    )
                }
                if (t is EgmException) throw t
                throw EgmException("egm server start failed: ${t.message}", t)
            }
            isRunning = true
        }
    }

    /**
     * 停止服务并释放端口，随后释放 native 句柄与 JNI 全局回调引用；未启动时静默返回。
     * 线程安全、幂等：重复调用安全；[start] 在 stop 后可重新创建新句柄，旧句柄不泄漏。
     *
     * 清理（stop/destroy）失败不会静默：本方法仍清空本地句柄与状态，随后抛 [EgmException] 报告失败。
     */
    fun stop() {
        synchronized(lock) {
            stopLocked()
        }
    }

    /** 必须在持有 [lock] 时调用；始终释放并清空本地句柄；native 清理失败在清空后抛出。 */
    private fun stopLocked() {
        var failure: Throwable? = null
        val h = handle
        if (h != 0L) {
            try {
                EgmNative.stop(h)
            } catch (t: Throwable) {
                failure = t
            }
            try {
                EgmNative.destroy(h)
            } catch (t: Throwable) {
                if (failure == null) failure = t
            }
        }
        clearHandleLocked()
        if (failure != null) {
            throw EgmException("egm server stop failed: ${failure.message}", failure)
        }
    }

    /** 清空本地句柄、回调与全部运行态缓存（不触碰 native）。 */
    private fun clearHandleLocked() {
        handle = 0L
        callback = null
        isRunning = false
        status = null
        port = null
        addr = null
        addrs = null
    }

    private fun cacheStatusLocked(parsed: EgmStatus) {
        status = parsed
        port = parsed.port
        addr = parsed.addr
        addrs = parsed.addrs.ifEmpty { null }
    }

    /** 实时读取 native 状态并刷新本地缓存；读写失败抛 [EgmException]。 */
    private fun refreshStatusCacheLocked(): EgmStatus {
        val raw = try {
            EgmNative.status(handle)
        } catch (t: Throwable) {
            throw EgmException("status 读取失败: ${t.message}", t)
        }
        val parsed = try {
            EgmStatus.fromJson(raw)
        } catch (t: Throwable) {
            throw EgmException("status JSON 解析失败: ${t.message}", t)
        }
        cacheStatusLocked(parsed)
        return parsed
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

    /**
     * 运行期插入或替换动态工具（同名替换，保留既有 enabled 状态）；新工具恒为启用。
     * 名称/结构校验由 native `egm-core` 单点执行；失败包装为 [EgmException]。
     * 仅当服务运行中可用，未运行抛 [EgmException]。
     */
    fun upsertTool(tool: EgmDynamicTool) {
        synchronized(lock) {
            val h = requireRunningHandle("upsertTool")
            val descriptor = tool.descriptorJson()
            try {
                EgmNative.upsertTool(h, descriptor, tool.handler)
            } catch (t: Throwable) {
                throw EgmException("upsertTool 失败: ${t.message}", t)
            }
            refreshStatusCacheLocked()
        }
    }

    /**
     * 运行期卸载工具；`true`=已移除，`false`=不存在。
     * 运行中可用；未运行或 native 调用失败抛 [EgmException]。
     */
    fun unregisterTool(name: String): Boolean {
        synchronized(lock) {
            val h = requireRunningHandle("unregisterTool")
            val removed = try {
                EgmNative.unregisterTool(h, name)
            } catch (t: Throwable) {
                throw EgmException("unregisterTool 失败: ${t.message}", t)
            }
            refreshStatusCacheLocked()
            return removed
        }
    }

    /**
     * 运行期设置工具启用状态；`true`=工具存在且状态已设置，`false`=不存在。
     * 禁用后协议 `tools/list` 隐藏该工具、`tools/call` 返回 `tool_disabled` 错误结果。
     * 运行中可用；未运行或 native 调用失败抛 [EgmException]。
     */
    fun setToolEnabled(name: String, enabled: Boolean): Boolean {
        synchronized(lock) {
            val h = requireRunningHandle("setToolEnabled")
            val updated = try {
                EgmNative.setToolEnabled(h, name, enabled)
            } catch (t: Throwable) {
                throw EgmException("setToolEnabled 失败: ${t.message}", t)
            }
            refreshStatusCacheLocked()
            return updated
        }
    }

    /** 生效配置（含 advancedConfigJson 深度合并后）的 network.addresses 是否为空。 */
    private fun effectiveAddressesEmpty(): Boolean {
        val probeToken = bearerToken.ifBlank { "egm_effective_addresses_probe_00000000000000000000" }
        return addressesEmptyInConfig(buildConfigJson(probeToken))
    }

    private fun addressesEmptyInConfig(configJson: String): Boolean {
        val root = JSONObject(configJson)
        val addresses = root.optJSONObject("network")?.optJSONArray("addresses")
        return addresses == null || addresses.length() == 0
    }

    private fun requireRunningHandle(op: String): Long {
        if (!isRunning || handle == 0L) {
            throw EgmException("egm server 未运行，无法$op")
        }
        return handle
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
        var version: String = "0.13.0"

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
