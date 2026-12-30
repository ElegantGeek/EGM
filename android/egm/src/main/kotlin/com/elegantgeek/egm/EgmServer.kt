package com.elegantgeek.egm

import org.json.JSONArray
import org.json.JSONObject

/**
 * RBAC 静态主体（0.10.0）：构造时参与 token 摘要校验，明文不落盘。
 *
 * @property name 主体名（同一服务器内唯一）。
 * @property token 明文 Bearer token（仅用于构造时算摘要）。
 * @property scopes 作用域列表；空列表/省略表示无 scope（默认拒绝，不再默认全权 `*`；
 *   显式传入 `*` 才表示全权）。
 */
data class EgmPrincipal(
    val name: String,
    val token: String,
    val scopes: List<String> = emptyList(),
)

/**
 * OAuth 受保护资源元数据（0.10.0，RFC 9728）。
 *
 * @property resource 本资源服务器标识（通常为本服务器 URL）。
 * @property authorizationServers 授权服务器 issuer 列表（非空）。
 * @property scopesSupported 支持的 scope 列表。
 */
data class EgmOAuthProtectedResource(
    val resource: String,
    val authorizationServers: List<String>,
    val scopesSupported: List<String> = emptyList(),
)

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
     * 返回已登记工具的完整列表（按工具名升序稳定排序，含 name/title/description/inputSchema/annotations/outputSchema/meta）。
     * 只扫描 Builder 的工具持有类，不启动服务、不发起网络请求；可随时调用（未启动也可用）。
     */
    fun listTools(): List<EgmToolInfo> = ToolRegistry().scan(builder.toolHolders()).toolInfos()

    /**
     * 扫描工具、资源、提示，创建 native 实例、登记工具/资源/提示并启动监听。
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
            val h = try {
                EgmNative.create(cfg, cb)
            } catch (t: Throwable) {
                // native create 抛原始异常：统一包装为 EgmException，不向上泄漏 RuntimeException。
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

    /**
     * 最近 [limit] 条审计记录（按时间正序，旧→新）；未启动或读取失败返回空列表。
     * 记录字段以 native 返回的审计条目 JSON 为准（seq/tsMs/kind/outcome/...）。
     */
    fun auditTail(limit: Int = 50): List<Map<String, Any?>> {
        if (!isRunning || handle == 0L) return emptyList()
        return try {
            val raw = EgmNative.auditTail(handle, limit)
            val arr = JSONArray(raw)
            List(arr.length()) { i -> arr.optJSONObject(i)?.toPlainMap() ?: emptyMap() }
        } catch (_: Throwable) {
            emptyList()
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
        // org.json 不会暴露该差异。这里必须显式构造 JSONArray 逐个 put 字符串。
        val addressesJson = JSONArray()
        normalizedIps.forEach { addressesJson.put(it) }
        val network = JSONObject().put("addresses", addressesJson)
        val auth = JSONObject()
            .put("enabled", true)
            .put("token", token)
        if (builder.principals.isNotEmpty()) {
            val principals = JSONArray()
            builder.principals.forEach { p ->
                val obj = JSONObject().put("name", p.name).put("token", p.token)
                if (p.scopes.isNotEmpty()) obj.put("scopes", JSONArray(p.scopes))
                principals.put(obj)
            }
            auth.put("principals", principals)
        }
        if (builder.jwtEnabled) {
            val jwt = JSONObject()
                .put("enabled", true)
                .put("algorithm", builder.jwtAlgorithm)
                .put("scopeClaim", builder.jwtScopeClaim)
                .put("leewaySecs", builder.jwtLeewaySecs)
            builder.jwtSecret?.takeIf { it.isNotBlank() }?.let { jwt.put("secret", it) }
            builder.jwtPublicKeyPem?.takeIf { it.isNotBlank() }?.let { jwt.put("publicKeyPem", it) }
            builder.jwtIssuer?.takeIf { it.isNotBlank() }?.let { jwt.put("issuer", it) }
            builder.jwtAudience?.takeIf { it.isNotBlank() }?.let { jwt.put("audience", it) }
            auth.put("jwt", jwt)
        }
        val session = JSONObject()
            .put("maxConcurrent", builder.maxConcurrent)
            .put("shutdownTimeoutMs", builder.shutdownTimeoutMs)
        builder.idleTimeoutMs?.let { session.put("idleTimeoutMs", it) }
        val tasks = JSONObject().put("enabled", builder.taskEnabled)
            .put("pollIntervalMs", builder.taskPollIntervalMs)
            .put("ttlMs", builder.taskTtlMs)

        val root = JSONObject()
            .put("server", server)
            .put("bind", bind)
            .put("network", network)
            .put("auth", auth)
            .put("session", session)
            .put("tasks", tasks)

        // ---- 0.10.0 新增配置：仅在启用 / 非默认时输出对应键，避免无谓差异 ----
        if (builder.pageSize != 50) {
            root.put("pagination", JSONObject().put("pageSize", builder.pageSize))
        }
        if (!builder.elicitationEnabled) {
            root.put("elicitation", JSONObject().put("enabled", false))
        }
        if (!builder.loggingEnabled) {
            root.put("logging", JSONObject().put("enabled", false))
        }
        if (builder.allowedOrigins.isNotEmpty() || builder.whitelistPaths.isNotEmpty()) {
            val access = JSONObject()
            if (builder.allowedOrigins.isNotEmpty()) {
                access.put("allowedOrigins", JSONArray(builder.allowedOrigins))
            }
            if (builder.whitelistPaths.isNotEmpty()) {
                access.put("whitelistPaths", JSONArray(builder.whitelistPaths))
            }
            root.put("access", access)
        }
        if (builder.rateLimitEnabled) {
            val rateLimit = JSONObject()
                .put("enabled", true)
                .put("requestsPerSecond", builder.rateLimitRps)
                .put("burst", builder.rateLimitBurst)
                .put("perToken", builder.rateLimitPerToken)
            root.put("rateLimit", rateLimit)
        }
        if (builder.auditEnabled) {
            val audit = JSONObject().put("enabled", true).put("capacity", builder.auditCapacity)
            builder.auditPersistPath?.takeIf { it.isNotBlank() }?.let { audit.put("persistPath", it) }
            root.put("audit", audit)
        }
        if (builder.tlsEnabled) {
            val tls = JSONObject().put("enabled", true).put("clientAuth", builder.tlsClientAuth)
            builder.tlsCertPath?.takeIf { it.isNotBlank() }?.let { tls.put("certPath", it) }
            builder.tlsKeyPath?.takeIf { it.isNotBlank() }?.let { tls.put("keyPath", it) }
            builder.tlsClientCaPath?.takeIf { it.isNotBlank() }?.let { tls.put("clientCaPath", it) }
            root.put("tls", tls)
        }
        builder.oauthProtectedResource?.let { pr ->
            val resource = JSONObject()
                .put("resource", pr.resource)
                .put("authorizationServers", JSONArray(pr.authorizationServers))
            if (pr.scopesSupported.isNotEmpty()) {
                resource.put("scopesSupported", JSONArray(pr.scopesSupported))
            }
            root.put("oauth", JSONObject().put("protectedResource", resource))
        }
        return root.toString()
    }

    /** 服务器装配器。属性可直接赋值，[addTool] 链式追加工具持有类。 */
    class Builder {
        /** MCP 实现名称（initialize 响应 `serverInfo.name`）。 */
        var name: String = "egm-android"

        /** MCP 实现版本（`serverInfo.version`）。 */
        var version: String = "0.10.1"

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

        // ---- 0.10.0 新增配置（键名与 egm-core config.rs 解析一致） ----

        /** 列表分页大小；`0` = 不分页；默认 50。 */
        var pageSize: Int = 50

        /** 是否启用 elicitation（默认启用）。 */
        var elicitationEnabled: Boolean = true

        /** 是否启用结构化日志通知（默认启用）。 */
        var loggingEnabled: Boolean = true

        /**
         * 会话空闲超时（毫秒）；**预留字段，当前内核不生效**。字段保留以维持 0.10.0 源码兼容，
         * 请勿依赖该配置改变行为。
         */
        @Deprecated("预留字段，当前内核不生效")
        var idleTimeoutMs: Int? = null

        /** CORS 允许来源列表（默认空 = 不附加 Origin 白名单）。 */
        var allowedOrigins: MutableList<String> = mutableListOf()

        /** 路径白名单（默认空 = 取 core 默认 `/mcp`）。 */
        var whitelistPaths: MutableList<String> = mutableListOf()

        /** 限流：是否启用（默认关闭）。 */
        var rateLimitEnabled: Boolean = false

        /** 限流：每秒补充令牌数（有限非负）。 */
        var rateLimitRps: Double = 0.0

        /** 限流：桶容量（突发上限）；`0` 由 core 按 rps 回退。 */
        var rateLimitBurst: Int = 0

        /** 限流：是否按主体分桶（默认 true；false 为全局共享桶）。 */
        var rateLimitPerToken: Boolean = true

        /** 审计：是否启用（默认关闭）。 */
        var auditEnabled: Boolean = false

        /** 审计环形队列容量（>= 1）；默认 256。 */
        var auditCapacity: Int = 256

        /** 审计落盘文件路径；null/空白 = 不落盘。仅 [auditEnabled] 为 true 且非空时写入 `persistPath`。 */
        var auditPersistPath: String? = null

        /** Tasks：建议客户端轮询间隔（毫秒，> 0）。 */
        var taskPollIntervalMs: Int = 1000

        /** Tasks：任务保留时长（毫秒，> 0）。 */
        var taskTtlMs: Int = 300000

        /** TLS：是否启用（默认关闭）。 */
        var tlsEnabled: Boolean = false

        /** TLS：证书链 PEM 文件路径（启用 TLS 时必填）。 */
        var tlsCertPath: String? = null

        /** TLS：私钥 PEM 文件路径（启用 TLS 时必填）。 */
        var tlsKeyPath: String? = null

        /** TLS：客户端 CA 证书 PEM 文件路径（clientAuth 非 none 时必填）。 */
        var tlsClientCaPath: String? = null

        /** TLS：客户端证书认证模式（`none` / `optional` / `require`）。 */
        var tlsClientAuth: String = "none"

        /** JWT：是否启用（默认关闭）。 */
        var jwtEnabled: Boolean = false

        /** JWT：签名算法（`HS256` / `RS256` / `ES256`，大小写不敏感）。 */
        var jwtAlgorithm: String = "HS256"

        /** JWT：HS256 对称密钥。 */
        var jwtSecret: String? = null

        /** JWT：RS256 / ES256 公钥 SPKI PEM。 */
        var jwtPublicKeyPem: String? = null

        /** JWT：期望 iss（可空）。 */
        var jwtIssuer: String? = null

        /** JWT：期望 aud（可空）。 */
        var jwtAudience: String? = null

        /** JWT：携带作用域列表的 claim 名。 */
        var jwtScopeClaim: String = "scope"

        /** JWT：时间宽限（秒）。 */
        var jwtLeewaySecs: Long = 30

        /** RBAC 静态主体列表。 */
        var principals: MutableList<EgmPrincipal> = mutableListOf()

        /** OAuth 受保护资源元数据；null = 不暴露 well-known 元数据端点。 */
        var oauthProtectedResource: EgmOAuthProtectedResource? = null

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

            if (pageSize < 0) throw EgmException("builder.pageSize 必须 >= 0，实际 $pageSize")
            if (rateLimitBurst < 0) throw EgmException("builder.rateLimitBurst 必须 >= 0，实际 $rateLimitBurst")
            if (!rateLimitRps.isFinite() || rateLimitRps < 0.0) {
                throw EgmException("builder.rateLimitRps 必须是有限非负数，实际 $rateLimitRps")
            }
            if (rateLimitEnabled && rateLimitRps <= 0.0) {
                throw EgmException("builder.rateLimitEnabled 为 true 时 rateLimitRps 必须是有限正数，实际 $rateLimitRps")
            }
            if (auditCapacity < 1) throw EgmException("builder.auditCapacity 必须 >= 1，实际 $auditCapacity")
            if (taskPollIntervalMs <= 0) throw EgmException("builder.taskPollIntervalMs 必须为正整数（毫秒），实际 $taskPollIntervalMs")
            if (taskTtlMs <= 0) throw EgmException("builder.taskTtlMs 必须为正整数（毫秒），实际 $taskTtlMs")

            val allowedClientAuth = setOf("none", "optional", "require")
            if (tlsClientAuth.lowercase() !in allowedClientAuth) {
                throw EgmException("builder.tlsClientAuth 必须是 none/optional/require，实际 '$tlsClientAuth'")
            }
            if (tlsEnabled) {
                if (tlsCertPath.isNullOrBlank()) {
                    throw EgmException("builder.tlsEnabled 为 true 时必须提供 tlsCertPath")
                }
                if (tlsKeyPath.isNullOrBlank()) {
                    throw EgmException("builder.tlsEnabled 为 true 时必须提供 tlsKeyPath")
                }
                if (tlsClientAuth.lowercase() != "none" && tlsClientCaPath.isNullOrBlank()) {
                    throw EgmException("builder.tlsClientAuth 为 '$tlsClientAuth' 时必须提供 tlsClientCaPath")
                }
            }
            val allowedAlg = setOf("HS256", "RS256", "ES256")
            if (jwtAlgorithm.uppercase() !in allowedAlg) {
                throw EgmException("builder.jwtAlgorithm 必须是 HS256/RS256/ES256，实际 '$jwtAlgorithm'")
            }
            if (jwtEnabled) {
                if (jwtAlgorithm.uppercase() == "HS256") {
                    if (jwtSecret.isNullOrBlank()) {
                        throw EgmException("builder.jwtEnabled 为 true 且 HS256 时必须提供 jwtSecret")
                    }
                } else if (jwtPublicKeyPem.isNullOrBlank()) {
                    throw EgmException("builder.jwtEnabled 为 true 且 ${jwtAlgorithm.uppercase()} 时必须提供 jwtPublicKeyPem")
                }
            }

            oauthProtectedResource?.let { pr ->
                if (pr.resource.isBlank()) {
                    throw EgmException("builder.oauthProtectedResource.resource 不能为空")
                }
                if (pr.authorizationServers.isEmpty()) {
                    throw EgmException("builder.oauthProtectedResource 非空时 authorizationServers 必须非空")
                }
            }

            val seenNames = mutableSetOf<String>()
            val seenTokens = mutableSetOf<String>()
            principals.forEach { p ->
                if (p.name.isBlank()) throw EgmException("builder.principals 条目 name 不能为空")
                if (p.token.isBlank()) throw EgmException("builder.principals 主体 '${p.name}' token 不能为空")
                if (!seenNames.add(p.name)) throw EgmException("builder.principals 主体 name 重复: ${p.name}")
                if (!seenTokens.add(p.token)) throw EgmException("builder.principals 主体 token 重复: ${p.name}")
            }
        }
    }
}
