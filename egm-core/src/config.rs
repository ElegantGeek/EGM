//! EGM 服务器配置（SPEC §10）。
//!
//! `EgmConfig` 为全量配置；`from_json_str` 解析 SPEC §10 JSON（camelCase 键，
//! 缺省取默认值，未知字段忽略）。为兼容 M1/M2 既有 API，保留旧的
//! [`EgmServerConfig`] 链式构造器与转换路径。
//!
//! 网络模型：绑定一组具体 IPv4 地址（默认 `["127.0.0.1"]`）；通配地址被拒绝。

use serde_json::Value;

pub use egm_host::{
    AuditConfig, ClientAuthMode, JwtAlgorithm, JwtConfig, RateLimitConfig, TlsConfig,
};

/// 传输类型。
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Transport {
    StreamableHttp,
    Stdio,
    Worker,
}

impl Transport {
    pub fn as_str(self) -> &'static str {
        match self {
            Transport::StreamableHttp => "streamable-http",
            Transport::Stdio => "stdio",
            Transport::Worker => "worker",
        }
    }
}

/// 网络接入配置：只绑定一组具体 IPv4 地址（去重、保持顺序；默认 `["127.0.0.1"]`）。
///
/// 不存在通配 / `0.0.0.0` 监听模式；未列出的地址端口不开；空列表合法，表示不监听（服务保持停止）。
#[derive(Debug, Clone)]
pub struct NetworkConfig {
    /// 要绑定的具体 IPv4 字面量（不含方括号）；默认 `["127.0.0.1"]`。
    pub addresses: Vec<String>,
}

impl Default for NetworkConfig {
    fn default() -> Self {
        Self {
            addresses: vec!["127.0.0.1".to_string()],
        }
    }
}

impl NetworkConfig {
    /// 未显式配置 `network` 时由 `bind.address` 推导具体地址列表：
    /// `""`/`127.0.0.1`/`localhost` → `["127.0.0.1"]`；其余具体 IPv4 → `[该地址]`；`0.0.0.0` 报错。
    pub fn from_legacy_address(addr: &str) -> anyhow::Result<Self> {
        let a = addr.trim();
        match a {
            "" | "127.0.0.1" | "localhost" => Ok(Self::default()),
            "0.0.0.0" => anyhow::bail!(
                "bind.address '0.0.0.0' is not allowed; use network.addresses with concrete IPv4 literals \
                 (e.g. [\"127.0.0.1\"] or specific LAN/VPN IPs)"
            ),
            _ => Ok(Self {
                addresses: vec![a.to_string()],
            }),
        }
    }
}

/// 校验并规范化要绑定的具体 IPv4 地址字面量。
///
/// 仅接受 IPv4 字面量（去首尾空白，不剥离方括号，不解析 IPv6 / 主机名）；拒绝：
/// 非 IPv4 字面量、未指定地址（`0.0.0.0`）、链路本地（`169.254.0.0/16`）、
/// 多播（`224.0.0.0/4`）、广播（`255.255.255.255`）。
pub fn validate_bind_address(raw: &str) -> anyhow::Result<std::net::Ipv4Addr> {
    let trimmed = raw.trim();
    let ip: std::net::Ipv4Addr = trimmed
        .parse()
        .map_err(|_| anyhow::anyhow!("invalid bind address '{raw}': expected an IPv4 literal"))?;
    if ip.is_unspecified() {
        anyhow::bail!(
            "bind address '{raw}' is unspecified (0.0.0.0); list concrete IPv4 addresses instead \
             (e.g. [\"127.0.0.1\"] or specific LAN/VPN IPs)"
        );
    }
    if ip.is_multicast() {
        anyhow::bail!("bind address '{raw}' is a multicast address");
    }
    if ip.is_link_local() {
        anyhow::bail!(
            "bind address '{raw}' is link-local (169.254.0.0/16) and cannot be safely bound"
        );
    }
    if ip == std::net::Ipv4Addr::BROADCAST {
        anyhow::bail!("bind address '{raw}' is a broadcast address");
    }
    Ok(ip)
}

/// 校验并规范化地址列表：逐项校验、去重并保持首次出现顺序；空列表合法，原样返回空列表。
pub fn normalize_bind_addresses<S: AsRef<str>>(raw: &[S]) -> anyhow::Result<Vec<String>> {
    let mut out: Vec<String> = Vec::with_capacity(raw.len());
    for item in raw {
        let ip = validate_bind_address(item.as_ref())?.to_string();
        if !out.contains(&ip) {
            out.push(ip);
        }
    }
    Ok(out)
}

/// 鉴权配置。
#[derive(Debug, Clone)]
pub struct AuthConfig {
    pub enabled: bool,
    pub token: Option<String>,
    pub token_ttl_ms: Option<u64>,
    pub grace_period_ms: u64,
    pub allow_anonymous: bool,
}

impl Default for AuthConfig {
    fn default() -> Self {
        Self {
            enabled: true,
            token: None,
            token_ttl_ms: None,
            grace_period_ms: 60_000,
            allow_anonymous: false,
        }
    }
}

/// 访问策略配置。
#[derive(Debug, Clone)]
pub struct AccessConfig {
    pub whitelist_paths: Vec<String>,
    pub allowed_origins: Vec<String>,
}

impl Default for AccessConfig {
    fn default() -> Self {
        Self {
            whitelist_paths: vec!["/mcp".to_string()],
            allowed_origins: Vec::new(),
        }
    }
}

/// 会话配置（仅保留实际生效的并发上限；旧 idleTimeoutMs / shutdownTimeoutMs 已移除）。
#[derive(Debug, Clone)]
pub struct SessionConfig {
    pub max_concurrent: usize,
}

impl Default for SessionConfig {
    fn default() -> Self {
        Self { max_concurrent: 16 }
    }
}

/// 列表分页配置（0.10.0）。
#[derive(Debug, Clone)]
pub struct PaginationConfig {
    /// 每页条目数；`0` 表示不分页（全部一次返回）。
    pub page_size: usize,
}

impl Default for PaginationConfig {
    fn default() -> Self {
        Self { page_size: 50 }
    }
}

/// 结构化日志通知配置（0.10.0）：`notifications/message`，遵守 `logging/setLevel`。
#[derive(Debug, Clone)]
pub struct LoggingConfig {
    pub enabled: bool,
}

impl Default for LoggingConfig {
    fn default() -> Self {
        Self { enabled: true }
    }
}

/// 任务（SEP-2663 tasks 扩展）配置（0.10.0 扩展）。
#[derive(Debug, Clone)]
pub struct TasksConfig {
    pub enabled: bool,
    /// 建议客户端轮询间隔（毫秒）。
    pub poll_interval_ms: u64,
    /// 任务保留时长（毫秒），超时未完成标记 failed。
    pub ttl_ms: u64,
}

impl Default for TasksConfig {
    fn default() -> Self {
        Self {
            enabled: false,
            poll_interval_ms: 1000,
            ttl_ms: 300_000,
        }
    }
}

/// RBAC 静态主体配置（0.10.0）：`name` + 明文 `token`（仅用于构造时算摘要，不落盘）+ `scopes`。
#[derive(Debug, Clone)]
pub struct PrincipalConfig {
    pub name: String,
    pub token: String,
    pub scopes: Vec<String>,
}

/// OAuth 受保护资源元数据配置（0.10.0，RFC 9728）。
#[derive(Debug, Clone)]
pub struct ProtectedResourceConfig {
    /// 本资源服务器标识（通常为本服务器 URL，如 `https://mcp.example.com/mcp`）。
    pub resource: String,
    /// 授权服务器 issuer 列表。
    pub authorization_servers: Vec<String>,
    /// 支持的 scope 列表。
    pub scopes_supported: Vec<String>,
}

/// OAuth 配置（0.10.0）。
#[derive(Debug, Clone, Default)]
pub struct OAuthConfig {
    /// 配置后暴露 `GET /.well-known/oauth-protected-resource`。
    pub protected_resource: Option<ProtectedResourceConfig>,
}

/// EGM 全量运行配置。
#[derive(Debug, Clone)]
pub struct EgmConfig {
    pub transport: Transport,
    pub name: String,
    pub version: String,
    pub instructions: Option<String>,
    pub bind_port: u16,
    pub bind_path: String,
    /// 网络接入配置：要绑定的具体 IPv4 地址列表（v0.8.0）。
    pub network: NetworkConfig,
    pub auth: AuthConfig,
    /// RBAC 静态主体列表（0.10.0）；与 `auth.token`（主体 `default`，全权）共同生效。
    pub principals: Vec<PrincipalConfig>,
    /// JWT Bearer 校验配置（0.10.0）。
    pub jwt: JwtConfig,
    /// OAuth 受保护资源元数据配置（0.10.0）。
    pub oauth: OAuthConfig,
    pub access: AccessConfig,
    pub session: SessionConfig,
    pub tasks: TasksConfig,
    pub elicitation_enabled: bool,
    /// 列表分页配置（0.10.0）。
    pub pagination: PaginationConfig,
    /// 日志通知配置（0.10.0）。
    pub logging: LoggingConfig,
    /// 限流配置（0.10.0）。
    pub rate_limit: RateLimitConfig,
    /// 限流是否按主体分桶（`true`，默认）或全局共享桶（`false`）。
    pub rate_limit_per_token: bool,
    /// 审计配置（0.10.0）。
    pub audit: AuditConfig,
    /// TLS / mTLS 配置（0.10.0）。
    pub tls: TlsConfig,
}

impl Default for EgmConfig {
    fn default() -> Self {
        Self {
            transport: Transport::StreamableHttp,
            name: "egm-server".to_string(),
            version: env!("CARGO_PKG_VERSION").to_string(),
            instructions: None,
            bind_port: 0,
            bind_path: "/mcp".to_string(),
            network: NetworkConfig::default(),
            auth: AuthConfig::default(),
            principals: Vec::new(),
            jwt: JwtConfig::default(),
            oauth: OAuthConfig::default(),
            access: AccessConfig::default(),
            session: SessionConfig::default(),
            tasks: TasksConfig::default(),
            elicitation_enabled: true,
            pagination: PaginationConfig::default(),
            logging: LoggingConfig::default(),
            rate_limit: RateLimitConfig::default(),
            rate_limit_per_token: true,
            audit: AuditConfig::default(),
            tls: TlsConfig::default(),
        }
    }
}

fn strict_root_obj<'a>(
    root: &'a Value,
    key: &str,
    path: &str,
) -> anyhow::Result<Option<&'a serde_json::Map<String, Value>>> {
    match root.get(key) {
        None => Ok(None),
        Some(Value::Object(o)) => Ok(Some(o)),
        Some(_) => anyhow::bail!("{path} must be a JSON object"),
    }
}

fn strict_opt_str<'a>(
    obj: &'a serde_json::Map<String, Value>,
    key: &str,
    path: &str,
) -> anyhow::Result<Option<&'a str>> {
    match obj.get(key) {
        None => Ok(None),
        Some(Value::String(s)) => Ok(Some(s.as_str())),
        Some(_) => anyhow::bail!("{path} must be a string"),
    }
}

fn strict_opt_u64(
    obj: &serde_json::Map<String, Value>,
    key: &str,
    path: &str,
) -> anyhow::Result<Option<u64>> {
    match obj.get(key) {
        None => Ok(None),
        Some(v) => v
            .as_u64()
            .map(Some)
            .ok_or_else(|| anyhow::anyhow!("{path} must be a non-negative integer")),
    }
}

fn strict_bool(
    v: &serde_json::Map<String, Value>,
    key: &str,
    path: &str,
) -> anyhow::Result<Option<bool>> {
    match v.get(key) {
        None => Ok(None),
        Some(Value::Bool(b)) => Ok(Some(*b)),
        Some(_) => anyhow::bail!("{path} must be a boolean"),
    }
}

fn strict_str_array(v: &Value, path: &str) -> anyhow::Result<Vec<String>> {
    let arr = v
        .as_array()
        .ok_or_else(|| anyhow::anyhow!("{path} must be an array of strings"))?;
    let mut out = Vec::with_capacity(arr.len());
    for item in arr {
        let s = item
            .as_str()
            .ok_or_else(|| anyhow::anyhow!("{path} entries must be strings"))?;
        out.push(s.to_string());
    }
    Ok(out)
}

const NETWORK_MIGRATION_HINT: &str =
    "use network.addresses=[\"127.0.0.1\", ...] with concrete IPv4 literals";

/// 唯一公开校验入口：解析并校验 EGM JSON 配置（JNI `validateConfig` 与 CLI 共用）。
pub fn validate_config_json(json: &str) -> anyhow::Result<EgmConfig> {
    EgmConfig::from_json_str(json)
}

/// 校验并返回规范化摘要（端口/路径/网络地址/服务名），供 JNI 与 CLI 透传给 Kotlin / egmctl。
pub fn validate_config_summary(json: &str) -> anyhow::Result<Value> {
    let cfg = validate_config_json(json)?;
    Ok(serde_json::json!({
        "valid": true,
        "network": { "addresses": cfg.network.addresses },
        "bind": { "port": cfg.bind_port, "path": cfg.bind_path },
        "server": { "name": cfg.name, "version": cfg.version },
    }))
}

impl EgmConfig {
    /// 从 SPEC §10 JSON 配置构造（缺省字段取默认值；未知字段忽略）。
    ///
    /// 键：`server{name,version,instructions}`、`bind{address,port,path}`（`address` 仅作缺省网络时的推导：
    /// 按它得到具体地址，`0.0.0.0` 报错）、`network{addresses}`（具体 IPv4 列表；非法键报错）、
    /// `auth{enabled,token,tokenTtlMs,gracePeriodMs,allowAnonymous,principals,jwt}`、
    /// `oauth{protectedResource{resource,authorizationServers,scopesSupported}}`、
    /// `access{whitelistPaths,allowedOrigins}`、
    /// `session{maxConcurrent}`（旧 idleTimeoutMs / shutdownTimeoutMs 已删除并明确报错）、
    /// `tasks{enabled,pollIntervalMs,ttlMs}`、`elicitation{enabled}`、
    /// `pagination{pageSize}`、`logging{enabled}`、
    /// `rateLimit{enabled,requestsPerSecond,burst,perToken}`、
    /// `audit{enabled,capacity,persistPath}`、
    /// `tls{enabled,certPath,keyPath,clientCaPath,clientAuth}`、`transport`。
    ///
    /// 未知配置键忽略，不生效；已知键类型/取值非法时返回 Err。
    pub fn from_json_str(json: &str) -> anyhow::Result<Self> {
        let root: Value = serde_json::from_str(json)?;
        if !root.is_object() {
            anyhow::bail!("config root must be a JSON object");
        }
        let mut cfg = EgmConfig::default();

        let transport = match root.get("transport") {
            None => None,
            Some(Value::String(t)) => Some(t.as_str()),
            Some(_) => anyhow::bail!("transport must be a string"),
        };
        if let Some(t) = transport {
            cfg.transport = match t {
                "stdio" => Transport::Stdio,
                "worker" => Transport::Worker,
                _ => Transport::StreamableHttp,
            };
        }

        if let Some(server) = strict_root_obj(&root, "server", "server")? {
            if let Some(name) = strict_opt_str(server, "name", "server.name")? {
                cfg.name = name.to_string();
            }
            if let Some(version) = strict_opt_str(server, "version", "server.version")? {
                cfg.version = version.to_string();
            }
            if let Some(inst) = strict_opt_str(server, "instructions", "server.instructions")? {
                cfg.instructions = Some(inst.to_string());
            }
        }

        let mut legacy_address: Option<String> = None;
        if let Some(bind) = strict_root_obj(&root, "bind", "bind")? {
            if let Some(a) = strict_opt_str(bind, "address", "bind.address")? {
                legacy_address = Some(a.to_string());
            }
            if let Some(v) = bind.get("port") {
                let n = v
                    .as_u64()
                    .ok_or_else(|| anyhow::anyhow!("bind.port must be an integer in 0..=65535"))?;
                cfg.bind_port = u16::try_from(n)
                    .map_err(|_| anyhow::anyhow!("bind.port must be in 0..=65535"))?;
            }
            if let Some(p) = strict_opt_str(bind, "path", "bind.path")? {
                cfg.bind_path = p.to_string();
            }
        }

        // 网络配置只接受 `network.addresses`；其它网络键明确报错。
        if let Some(net) = strict_root_obj(&root, "network", "network")? {
            if net.contains_key("mode") {
                anyhow::bail!("network.mode is not supported: {NETWORK_MIGRATION_HINT}");
            }
            if net.contains_key("selectedIps") {
                anyhow::bail!("network.selectedIps is not supported: {NETWORK_MIGRATION_HINT}");
            }
            match net.get("addresses") {
                Some(v) => {
                    let arr = v.as_array().ok_or_else(|| {
                        anyhow::anyhow!("network.addresses must be an array of IPv4 strings")
                    })?;
                    let mut raw: Vec<String> = Vec::with_capacity(arr.len());
                    for item in arr {
                        let s = item.as_str().ok_or_else(|| {
                            anyhow::anyhow!("network.addresses entries must be strings")
                        })?;
                        raw.push(s.to_string());
                    }
                    cfg.network.addresses = normalize_bind_addresses(&raw)?;
                }
                None => {
                    // 提供 network 对象但未给 addresses：沿用安全默认 ["127.0.0.1"]。
                    cfg.network.addresses = normalize_bind_addresses(&cfg.network.addresses)?;
                }
            }
        } else if let Some(addr) = legacy_address {
            let network = NetworkConfig::from_legacy_address(&addr)?;
            cfg.network.addresses = normalize_bind_addresses(&network.addresses)?;
        } else {
            cfg.network.addresses = normalize_bind_addresses(&cfg.network.addresses)?;
        }

        if let Some(auth) = strict_root_obj(&root, "auth", "auth")? {
            cfg.auth.enabled =
                strict_bool(auth, "enabled", "auth.enabled")?.unwrap_or(cfg.auth.enabled);
            if let Some(t) = strict_opt_str(auth, "token", "auth.token")? {
                cfg.auth.token = Some(t.to_string());
            }
            cfg.auth.token_ttl_ms = strict_opt_u64(auth, "tokenTtlMs", "auth.tokenTtlMs")?;
            if let Some(ms) = strict_opt_u64(auth, "gracePeriodMs", "auth.gracePeriodMs")? {
                cfg.auth.grace_period_ms = ms;
            }
            cfg.auth.allow_anonymous = strict_bool(auth, "allowAnonymous", "auth.allowAnonymous")?
                .unwrap_or(cfg.auth.allow_anonymous);
        }

        if let Some(access) = strict_root_obj(&root, "access", "access")? {
            if let Some(v) = access.get("whitelistPaths") {
                cfg.access.whitelist_paths = strict_str_array(v, "access.whitelistPaths")?;
            }
            if let Some(v) = access.get("allowedOrigins") {
                cfg.access.allowed_origins = strict_str_array(v, "access.allowedOrigins")?;
            }
        }

        if let Some(session) = strict_root_obj(&root, "session", "session")? {
            if session.contains_key("idleTimeoutMs") || session.contains_key("shutdownTimeoutMs") {
                anyhow::bail!(
                    "session.idleTimeoutMs and session.shutdownTimeoutMs were removed in 0.11.0 (dead config); delete these keys"
                );
            }
            if let Some(v) = session.get("maxConcurrent") {
                let n = v.as_u64().ok_or_else(|| {
                    anyhow::anyhow!("session.maxConcurrent must be a positive integer")
                })?;
                if n == 0 {
                    anyhow::bail!("session.maxConcurrent must be >= 1");
                }
                cfg.session.max_concurrent = usize::try_from(n)
                    .map_err(|_| anyhow::anyhow!("session.maxConcurrent is too large"))?;
            }
        }

        if let Some(tasks) = strict_root_obj(&root, "tasks", "tasks")? {
            cfg.tasks.enabled = strict_bool(tasks, "enabled", "tasks.enabled")?.unwrap_or(false);
            if let Some(v) = tasks.get("pollIntervalMs") {
                let n = v.as_u64().ok_or_else(|| {
                    anyhow::anyhow!("tasks.pollIntervalMs must be an integer >= 1")
                })?;
                if n == 0 {
                    anyhow::bail!("tasks.pollIntervalMs must be >= 1");
                }
                cfg.tasks.poll_interval_ms = n;
            }
            if let Some(v) = tasks.get("ttlMs") {
                let n = v
                    .as_u64()
                    .ok_or_else(|| anyhow::anyhow!("tasks.ttlMs must be an integer >= 1"))?;
                if n == 0 {
                    anyhow::bail!("tasks.ttlMs must be >= 1");
                }
                cfg.tasks.ttl_ms = n;
            }
        }
        if let Some(elic) = strict_root_obj(&root, "elicitation", "elicitation")? {
            cfg.elicitation_enabled =
                strict_bool(elic, "enabled", "elicitation.enabled")?.unwrap_or(true);
        }

        // ---- 0.10.0 新增配置 ----
        if let Some(pagination) = strict_root_obj(&root, "pagination", "pagination")? {
            match pagination.get("pageSize") {
                Some(v) => {
                    let n = v.as_u64().ok_or_else(|| {
                        anyhow::anyhow!("pagination.pageSize must be a non-negative integer")
                    })?;
                    cfg.pagination.page_size = usize::try_from(n)
                        .map_err(|_| anyhow::anyhow!("pagination.pageSize is too large"))?;
                }
                None => {}
            }
        }
        if let Some(logging) = strict_root_obj(&root, "logging", "logging")? {
            cfg.logging.enabled =
                strict_bool(logging, "enabled", "logging.enabled")?.unwrap_or(true);
        }
        if let Some(rl) = strict_root_obj(&root, "rateLimit", "rateLimit")? {
            cfg.rate_limit.enabled =
                strict_bool(rl, "enabled", "rateLimit.enabled")?.unwrap_or(false);
            if let Some(v) = rl.get("requestsPerSecond") {
                let rps = v.as_f64().ok_or_else(|| {
                    anyhow::anyhow!("rateLimit.requestsPerSecond must be a finite number")
                })?;
                if !rps.is_finite() || rps < 0.0 {
                    anyhow::bail!("rateLimit.requestsPerSecond must be a finite number >= 0");
                }
                cfg.rate_limit.requests_per_second = rps;
            }
            if let Some(v) = rl.get("burst") {
                let burst = v.as_u64().ok_or_else(|| {
                    anyhow::anyhow!("rateLimit.burst must be a non-negative integer")
                })?;
                cfg.rate_limit.burst = u32::try_from(burst)
                    .map_err(|_| anyhow::anyhow!("rateLimit.burst is too large"))?;
            }
            cfg.rate_limit_per_token =
                strict_bool(rl, "perToken", "rateLimit.perToken")?.unwrap_or(true);
        }
        if let Some(audit) = strict_root_obj(&root, "audit", "audit")? {
            cfg.audit.enabled = strict_bool(audit, "enabled", "audit.enabled")?.unwrap_or(false);
            if let Some(v) = audit.get("capacity") {
                let n = v.as_u64().ok_or_else(|| {
                    anyhow::anyhow!("audit.capacity must be a non-negative integer")
                })?;
                if n == 0 {
                    anyhow::bail!("audit.capacity must be >= 1");
                }
                cfg.audit.capacity = usize::try_from(n)
                    .map_err(|_| anyhow::anyhow!("audit.capacity is too large"))?;
            }
            if let Some(p) = strict_opt_str(audit, "persistPath", "audit.persistPath")? {
                cfg.audit.persist_path = if p.trim().is_empty() {
                    None
                } else {
                    Some(p.to_string())
                };
            }
        }
        if let Some(auth_obj) = strict_root_obj(&root, "auth", "auth")? {
            if let Some(jwt_val) = auth_obj.get("jwt") {
                let jwt = jwt_val
                    .as_object()
                    .ok_or_else(|| anyhow::anyhow!("auth.jwt must be a JSON object"))?;
                cfg.jwt.enabled = strict_bool(jwt, "enabled", "auth.jwt.enabled")?.unwrap_or(false);
                if let Some(alg) = strict_opt_str(jwt, "algorithm", "auth.jwt.algorithm")? {
                    cfg.jwt.algorithm = JwtAlgorithm::parse(alg)
                        .ok_or_else(|| anyhow::anyhow!("invalid auth.jwt.algorithm '{alg}'"))?;
                }
                if let Some(s) = strict_opt_str(jwt, "secret", "auth.jwt.secret")? {
                    cfg.jwt.secret = Some(s.to_string());
                }
                if let Some(p) = strict_opt_str(jwt, "publicKeyPem", "auth.jwt.publicKeyPem")? {
                    cfg.jwt.public_key_pem = Some(p.to_string());
                }
                if let Some(s) = strict_opt_str(jwt, "issuer", "auth.jwt.issuer")? {
                    cfg.jwt.issuer = Some(s.to_string());
                }
                if let Some(s) = strict_opt_str(jwt, "audience", "auth.jwt.audience")? {
                    cfg.jwt.audience = Some(s.to_string());
                }
                if let Some(n) = strict_opt_u64(jwt, "leewaySecs", "auth.jwt.leewaySecs")? {
                    cfg.jwt.leeway_secs = n;
                }
                if let Some(s) = strict_opt_str(jwt, "scopeClaim", "auth.jwt.scopeClaim")? {
                    cfg.jwt.scope_claim = s.to_string();
                }
            }
        }
        if let Some(auth_obj) = strict_root_obj(&root, "auth", "auth")? {
            if let Some(pr_val) = auth_obj.get("principals") {
                let principals = pr_val.as_array().ok_or_else(|| {
                    anyhow::anyhow!("auth.principals must be an array of objects")
                })?;
                for item in principals {
                    let o = item.as_object().ok_or_else(|| {
                        anyhow::anyhow!("auth.principals entries must be objects")
                    })?;
                    let name = strict_opt_str(o, "name", "auth.principals[].name")?
                        .filter(|s| !s.trim().is_empty())
                        .ok_or_else(|| anyhow::anyhow!("auth.principals[].name is required"))?;
                    let token = strict_opt_str(o, "token", "auth.principals[].token")?
                        .filter(|s| !s.trim().is_empty())
                        .ok_or_else(|| anyhow::anyhow!("auth.principals[].token is required"))?;
                    if cfg.principals.iter().any(|p| p.name == name) {
                        anyhow::bail!("duplicate auth.principals name: {name}");
                    }
                    let scopes = match o.get("scopes") {
                        Some(Value::Array(arr)) => {
                            let mut out = Vec::with_capacity(arr.len());
                            for s in arr {
                                let s = s.as_str().ok_or_else(|| {
                                    anyhow::anyhow!(
                                        "auth.principals[].scopes entries must be strings"
                                    )
                                })?;
                                out.push(s.to_string());
                            }
                            out
                        }
                        Some(_) => {
                            anyhow::bail!("auth.principals[].scopes must be an array of strings")
                        }
                        // 安全默认：缺省 scopes 为空（默认拒绝）；需要全权必须显式 ["*"]。
                        None => Vec::new(),
                    };
                    cfg.principals.push(PrincipalConfig {
                        name: name.to_string(),
                        token: token.to_string(),
                        scopes,
                    });
                }
            }
        }
        if let Some(oauth) = strict_root_obj(&root, "oauth", "oauth")? {
            let pr_opt = match oauth.get("protectedResource") {
                None => None,
                Some(Value::Object(o)) => Some(o),
                Some(_) => anyhow::bail!("oauth.protectedResource must be a JSON object"),
            };
            if let Some(pr) = pr_opt {
                let resource = strict_opt_str(pr, "resource", "oauth.protectedResource.resource")?
                    .filter(|s| !s.trim().is_empty())
                    .ok_or_else(|| anyhow::anyhow!("oauth.protectedResource.resource is required"))?
                    .to_string();
                let authorization_servers = match pr.get("authorizationServers") {
                    Some(v) => strict_str_array(v, "oauth.protectedResource.authorizationServers")?,
                    None => Vec::new(),
                };
                if authorization_servers.is_empty() {
                    anyhow::bail!("oauth.protectedResource.authorizationServers must not be empty");
                }
                let scopes_supported = match pr.get("scopesSupported") {
                    Some(v) => strict_str_array(v, "oauth.protectedResource.scopesSupported")?,
                    None => Vec::new(),
                };
                cfg.oauth.protected_resource = Some(ProtectedResourceConfig {
                    resource,
                    authorization_servers,
                    scopes_supported,
                });
            }
        }
        if let Some(tls) = strict_root_obj(&root, "tls", "tls")? {
            cfg.tls.enabled = strict_bool(tls, "enabled", "tls.enabled")?.unwrap_or(false);
            cfg.tls.cert_path =
                strict_opt_str(tls, "certPath", "tls.certPath")?.map(str::to_string);
            cfg.tls.key_path = strict_opt_str(tls, "keyPath", "tls.keyPath")?.map(str::to_string);
            cfg.tls.client_ca_path =
                strict_opt_str(tls, "clientCaPath", "tls.clientCaPath")?.map(str::to_string);
            if let Some(mode) = strict_opt_str(tls, "clientAuth", "tls.clientAuth")? {
                cfg.tls.client_auth = ClientAuthMode::parse(mode).ok_or_else(|| {
                    anyhow::anyhow!(
                        "invalid tls.clientAuth '{mode}' (expected none|optional|require)"
                    )
                })?;
            }
        }

        cfg.validate()?;
        Ok(cfg)
    }

    /// 校验跨字段约束（启动前调用；`from_json_str` 尾部也会调用）。
    pub fn validate(&self) -> anyhow::Result<()> {
        if self.bind_path.trim().is_empty() || !self.bind_path.starts_with('/') {
            anyhow::bail!("bind.path must be non-empty and start with '/'");
        }
        if self.session.max_concurrent == 0 {
            anyhow::bail!("session.maxConcurrent must be >= 1");
        }
        if self.name.trim().is_empty() {
            anyhow::bail!("server.name must not be empty");
        }
        if self.version.trim().is_empty() {
            anyhow::bail!("server.version must not be empty");
        }
        #[cfg(not(feature = "tls"))]
        if self.tls.enabled {
            anyhow::bail!("tls.enabled requires egm-core feature `tls`");
        }
        #[cfg(not(feature = "jwt"))]
        if self.jwt.enabled {
            anyhow::bail!("auth.jwt.enabled requires egm-core feature `jwt`");
        }
        #[cfg(not(feature = "rbac"))]
        if !self.principals.is_empty() {
            anyhow::bail!("auth.principals requires egm-core feature `rbac`");
        }
        #[cfg(not(feature = "oauth"))]
        if self.oauth.protected_resource.is_some() {
            anyhow::bail!("oauth.protectedResource requires egm-core feature `oauth`");
        }
        #[cfg(not(feature = "rate-limit"))]
        if self.rate_limit.enabled {
            anyhow::bail!("rateLimit.enabled requires egm-core feature `rate-limit`");
        }
        #[cfg(not(feature = "audit"))]
        if self.audit.enabled || self.audit.persist_path.is_some() {
            anyhow::bail!("audit requires egm-core feature `audit`");
        }
        #[cfg(not(feature = "tasks"))]
        if self.tasks.enabled {
            anyhow::bail!("tasks.enabled requires egm-core feature `tasks`");
        }
        if self.rate_limit.enabled
            && (!self.rate_limit.requests_per_second.is_finite()
                || self.rate_limit.requests_per_second <= 0.0)
        {
            anyhow::bail!(
                "rateLimit.requestsPerSecond must be a finite number > 0 when rateLimit.enabled is true"
            );
        }
        if self.audit.capacity == 0 {
            anyhow::bail!("audit.capacity must be >= 1");
        }
        let mut seen_names = std::collections::HashSet::new();
        let mut seen_tokens = std::collections::HashSet::new();
        for p in &self.principals {
            if !seen_names.insert(p.name.as_str()) {
                anyhow::bail!("duplicate auth.principals name: {}", p.name);
            }
            if !seen_tokens.insert(p.token.as_str()) {
                anyhow::bail!("duplicate auth.principals token for name: {}", p.name);
            }
            if p.token.trim().is_empty() {
                anyhow::bail!("auth.principals[].token must not be empty: {}", p.name);
            }
        }
        if let Some(default_token) = self.auth.token.as_deref() {
            if seen_tokens.contains(default_token) {
                anyhow::bail!("auth.principals[].token must not duplicate auth.token");
            }
        }
        if self.jwt.enabled {
            match self.jwt.algorithm {
                JwtAlgorithm::Hs256 => {
                    let secret = self
                        .jwt
                        .secret
                        .as_deref()
                        .filter(|s| !s.is_empty())
                        .ok_or_else(|| anyhow::anyhow!("auth.jwt.secret is required for HS256"))?;
                    if secret.len() < 32 {
                        anyhow::bail!("auth.jwt.secret must be at least 32 bytes for HS256");
                    }
                }
                _ => {
                    if self
                        .jwt
                        .public_key_pem
                        .as_deref()
                        .map(str::is_empty)
                        .unwrap_or(true)
                    {
                        anyhow::bail!(
                            "auth.jwt.publicKeyPem is required for {}",
                            self.jwt.algorithm.as_str()
                        );
                    }
                }
            }
        }
        if self.tls.enabled {
            if self
                .tls
                .cert_path
                .as_deref()
                .map(str::is_empty)
                .unwrap_or(true)
                || self
                    .tls
                    .key_path
                    .as_deref()
                    .map(str::is_empty)
                    .unwrap_or(true)
            {
                anyhow::bail!("tls.certPath and tls.keyPath are required when tls.enabled is true");
            }
            if self.tls.client_auth != ClientAuthMode::None
                && self
                    .tls
                    .client_ca_path
                    .as_deref()
                    .map(str::is_empty)
                    .unwrap_or(true)
            {
                anyhow::bail!("tls.clientCaPath is required when tls.clientAuth is not none");
            }
        }
        Ok(())
    }

    /// 首个绑定地址 + 端口（用于日志/状态展示）。
    pub fn bind_socket(&self) -> String {
        let first = self
            .network
            .addresses
            .first()
            .map(String::as_str)
            .unwrap_or("127.0.0.1");
        format!("{first}:{}", self.bind_port)
    }

    /// 解析本次启动实际要绑定的具体 IPv4 列表（逐项校验、去重、保持顺序）。
    ///
    /// 只绑定列出的具体 IPv4 地址，**不自动叠加 `127.0.0.1`**；
    /// 空列表合法并返回空集合（表示不监听、服务保持停止）；`0.0.0.0` 或其它非法 IP 报错。
    pub fn resolve_listen_ips(&self) -> anyhow::Result<Vec<std::net::Ipv4Addr>> {
        use std::net::Ipv4Addr;
        let normalized = normalize_bind_addresses(&self.network.addresses)?;
        Ok(normalized
            .iter()
            .map(|s| {
                s.parse::<Ipv4Addr>()
                    .expect("normalize_bind_addresses returned a validated IPv4 literal")
            })
            .collect())
    }
}

// ---------------------------------------------------------------------------
// 向后兼容：M1/M2 旧配置（链式构造），转换为 EgmConfig。
// ---------------------------------------------------------------------------

/// 旧版服务器配置（兼容既有演示与既有证据链路）。
#[derive(Debug, Clone)]
pub struct EgmServerConfig {
    pub name: String,
    pub version: String,
    pub description: String,
    pub instructions: Option<String>,
    pub bearer_token: Option<String>,
    pub bind_addr: String,
}

impl Default for EgmServerConfig {
    fn default() -> Self {
        Self {
            name: "egm-core".to_string(),
            version: env!("CARGO_PKG_VERSION").to_string(),
            description: "EGM (Elegant Geek MCP) protocol kernel".to_string(),
            instructions: None,
            bearer_token: None,
            bind_addr: "127.0.0.1:7310".to_string(),
        }
    }
}

impl EgmServerConfig {
    pub fn new(
        name: impl Into<String>,
        version: impl Into<String>,
        description: impl Into<String>,
    ) -> Self {
        Self {
            name: name.into(),
            version: version.into(),
            description: description.into(),
            ..Default::default()
        }
    }

    pub fn with_bearer_token(mut self, token: impl Into<String>) -> Self {
        self.bearer_token = Some(token.into());
        self
    }

    pub fn with_bind_addr(mut self, addr: impl Into<String>) -> Self {
        self.bind_addr = addr.into();
        self
    }

    pub fn with_instructions(mut self, instructions: impl Into<String>) -> Self {
        self.instructions = Some(instructions.into());
        self
    }

    /// 解析旧 `bind_addr`（`host:port`）并转换为全量配置。
    ///
    /// `0.0.0.0` 等非法/未指定地址保留原值（不回退默认 `["127.0.0.1"]`），由启动校验
    /// （`resolve_listen_ips` / [`validate_bind_address`]）明确报错。
    pub fn into_egm_config(self) -> EgmConfig {
        let (address, port) = match self.bind_addr.rsplit_once(':') {
            Some((h, p)) => (h.to_string(), p.parse::<u16>().unwrap_or(0)),
            None => (self.bind_addr.clone(), 0),
        };
        let network = match NetworkConfig::from_legacy_address(&address) {
            Ok(n) => n,
            // 旧兼容路径保留原地址，让启动校验（resolve_listen_ips）给出明确报错。
            Err(_) => NetworkConfig {
                addresses: vec![address.clone()],
            },
        };
        // v0.2.0：鉴权恒启用；token 留空由启动流程自动生成 `egm_…`，不允许匿名。
        let auth = AuthConfig {
            enabled: true,
            token: self.bearer_token,
            ..AuthConfig::default()
        };
        EgmConfig {
            name: self.name,
            version: self.version,
            instructions: self.instructions,
            bind_port: port,
            network,
            auth,
            ..EgmConfig::default()
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_tasks_and_elicitation_enabled() {
        let json = r#"{
            "tasks": { "enabled": true, "pollIntervalMs": 250, "ttlMs": 60000 },
            "elicitation": { "enabled": true }
        }"#;
        let cfg = EgmConfig::from_json_str(json).unwrap();
        assert!(cfg.tasks.enabled);
        assert_eq!(cfg.tasks.poll_interval_ms, 250);
        assert_eq!(cfg.tasks.ttl_ms, 60_000);
        assert!(cfg.elicitation_enabled);
    }

    #[test]
    fn unknown_config_keys_are_ignored() {
        let json = r#"{
            "observer": { "enabled": true, "ringSize": 16 },
            "middleware": { "optimisticLock": true, "previewDefault": true, "schemaValidation": true },
            "quota": { "maxIssues": 8, "maxIssuesCodepoints": 256 },
            "metaTools": { "statusEnabled": false }
        }"#;
        let cfg = EgmConfig::from_json_str(json).unwrap();
        // 旧字段作为未知键忽略：不报错、不改变默认会话/任务/elicitation 值。
        assert_eq!(cfg.session.max_concurrent, 16);
        assert!(!cfg.tasks.enabled);
        assert!(cfg.elicitation_enabled);
        assert!(!cfg.audit.enabled);
    }

    #[test]
    fn parses_protocol_security_and_ops_config() {
        let json = r#"{
            "pagination": { "pageSize": 10 },
            "logging": { "enabled": false },
            "rateLimit": { "enabled": true, "requestsPerSecond": 2.5, "burst": 6, "perToken": false },
            "audit": { "enabled": true, "capacity": 32, "persistPath": "/tmp/egm-audit.jsonl" },
            "auth": {
                "principals": [
                    { "name": "reader", "token": "egm_reader", "scopes": ["tools:list", "tools:*"] },
                    { "name": "admin", "token": "egm_admin" }
                ],
                "jwt": {
                    "enabled": true,
                    "algorithm": "HS256",
                    "secret": "0123456789abcdef0123456789abcdef",
                    "issuer": "https://issuer.example",
                    "audience": "egm",
                    "leewaySecs": 5,
                    "scopeClaim": "scp"
                }
            },
            "oauth": {
                "protectedResource": {
                    "resource": "https://mcp.example.com/mcp",
                    "authorizationServers": ["https://auth.example.com"],
                    "scopesSupported": ["tools:call", "tools:list"]
                }
            },
            "tls": {
                "enabled": true,
                "certPath": "/etc/egm/cert.pem",
                "keyPath": "/etc/egm/key.pem",
                "clientCaPath": "/etc/egm/ca.pem",
                "clientAuth": "require"
            }
        }"#;
        let cfg = EgmConfig::from_json_str(json).unwrap();
        assert_eq!(cfg.pagination.page_size, 10);
        assert!(!cfg.logging.enabled);
        assert!(cfg.rate_limit.enabled);
        assert_eq!(cfg.rate_limit.requests_per_second, 2.5);
        assert_eq!(cfg.rate_limit.burst, 6);
        assert!(!cfg.rate_limit_per_token);
        assert!(cfg.audit.enabled);
        assert_eq!(cfg.audit.capacity, 32);
        assert_eq!(
            cfg.audit.persist_path.as_deref(),
            Some("/tmp/egm-audit.jsonl")
        );
        assert_eq!(cfg.principals.len(), 2);
        assert_eq!(cfg.principals[0].name, "reader");
        assert!(cfg.principals[1].scopes.is_empty());
        assert!(cfg.jwt.enabled);
        assert_eq!(cfg.jwt.algorithm, JwtAlgorithm::Hs256);
        assert_eq!(
            cfg.jwt.secret.as_deref(),
            Some("0123456789abcdef0123456789abcdef")
        );
        assert_eq!(cfg.jwt.leeway_secs, 5);
        assert_eq!(cfg.jwt.scope_claim, "scp");
        let pr = cfg
            .oauth
            .protected_resource
            .as_ref()
            .expect("protected resource");
        assert_eq!(pr.resource, "https://mcp.example.com/mcp");
        assert_eq!(pr.authorization_servers, vec!["https://auth.example.com"]);
        assert!(cfg.tls.enabled);
        assert_eq!(cfg.tls.client_auth, ClientAuthMode::Require);
    }

    #[test]
    fn new_config_validation_rejects_invalid_values() {
        let bad = [
            r#"{"rateLimit":{"enabled":true,"requestsPerSecond":0}}"#,
            r#"{"rateLimit":{"enabled":true,"requestsPerSecond":-1}}"#,
            r#"{"audit":{"enabled":true,"capacity":0}}"#,
            r#"{"auth":{"jwt":{"enabled":true,"algorithm":"HS256"}}}"#,
            r#"{"auth":{"jwt":{"enabled":true,"algorithm":"RS256","publicKeyPem":""}}}"#,
            r#"{"auth":{"jwt":{"enabled":true,"algorithm":"NOPE","secret":"x"}}}"#,
            r#"{"tls":{"enabled":true}}"#,
            r#"{"tls":{"enabled":true,"certPath":"a","keyPath":"b","clientAuth":"require"}}"#,
            r#"{"tls":{"enabled":true,"certPath":"a","keyPath":"b","clientAuth":"unknown"}}"#,
            r#"{"oauth":{"protectedResource":{"authorizationServers":["https://a"]}}}"#,
            r#"{"oauth":{"protectedResource":{"resource":"https://r","authorizationServers":[]}}}"#,
            r#"{"auth":{"principals":[{"name":"a","token":"t"},{"name":"a","token":"u"}]}}"#,
            r#"{"auth":{"principals":[{"name":"a"}]}}"#,
            r#"{"tasks":{"enabled":true,"pollIntervalMs":0}}"#,
            r#"[]"#,
            r#""oops""#,
            r#"42"#,
            r#"null"#,
            r#"{"pagination":{"pageSize":-1}}"#,
            r#"{"pagination":{"pageSize":"50"}}"#,
            r#"{"auth":{"jwt":"bad"}}"#,
            r#"{"auth":{"jwt":{"enabled":true,"algorithm":"HS256","secret":"short"}}}"#,
            r#"{"auth":{"principals":"bad"}}"#,
            r#"{"auth":{"principals":[{"name":"a","token":"t","scopes":["ok",1]}]}}"#,
            r#"{"auth":{"principals":[{"name":"a","token":"t1"},{"name":"b","token":"t1"}]}}"#,
        ];
        for json in bad {
            assert!(
                EgmConfig::from_json_str(json).is_err(),
                "should reject invalid config: {json}"
            );
        }
    }

    #[test]
    fn default_and_single_and_multi_bind_addresses() {
        let cfg = EgmConfig::from_json_str("{}").unwrap();
        assert_eq!(cfg.network.addresses, vec!["127.0.0.1".to_string()]);
        assert_eq!(
            cfg.resolve_listen_ips().unwrap(),
            vec![std::net::Ipv4Addr::LOCALHOST]
        );

        let cfg = EgmConfig::from_json_str(r#"{"bind":{"address":"127.0.0.1"}}"#).unwrap();
        assert_eq!(cfg.network.addresses, vec!["127.0.0.1".to_string()]);

        let cfg = EgmConfig::from_json_str(r#"{"bind":{"address":"localhost"}}"#).unwrap();
        assert_eq!(cfg.network.addresses, vec!["127.0.0.1".to_string()]);

        let cfg = EgmConfig::from_json_str(r#"{"bind":{"address":"192.168.1.5"}}"#).unwrap();
        assert_eq!(cfg.network.addresses, vec!["192.168.1.5".to_string()]);

        let cfg =
            EgmConfig::from_json_str(r#"{"network":{"addresses":["127.0.0.1","192.168.1.5"]}}"#)
                .unwrap();
        assert_eq!(
            cfg.resolve_listen_ips().unwrap(),
            vec![
                std::net::Ipv4Addr::LOCALHOST,
                std::net::Ipv4Addr::new(192, 168, 1, 5)
            ]
        );

        // 去重并保持顺序；127.0.0.1 只是普通可选地址（不自动叠加）。
        let cfg = EgmConfig::from_json_str(
            r#"{"network":{"addresses":["127.0.0.2","192.168.1.5","127.0.0.2"]}}"#,
        )
        .unwrap();
        assert_eq!(
            cfg.resolve_listen_ips().unwrap(),
            vec![
                std::net::Ipv4Addr::new(127, 0, 0, 2),
                std::net::Ipv4Addr::new(192, 168, 1, 5)
            ]
        );

        // 提供 network 但未给 addresses：沿用安全默认 127.0.0.1。
        let cfg = EgmConfig::from_json_str(r#"{"network":{}}"#).unwrap();
        assert_eq!(cfg.network.addresses, vec!["127.0.0.1".to_string()]);
    }

    #[test]
    fn invalid_network_keys_are_rejected() {
        for mode in ["all", "selected", "loopback"] {
            let err = EgmConfig::from_json_str(&format!(r#"{{"network":{{"mode":"{mode}"}}}}"#))
                .unwrap_err()
                .to_string();
            assert!(err.contains("network.addresses"), "err={err}");
        }
        let err = EgmConfig::from_json_str(r#"{"network":{"selectedIps":["127.0.0.1"]}}"#)
            .unwrap_err()
            .to_string();
        assert!(err.contains("network.addresses"), "err={err}");

        let err = EgmConfig::from_json_str(r#"{"bind":{"address":"0.0.0.0"}}"#)
            .unwrap_err()
            .to_string();
        assert!(err.contains("0.0.0.0"), "err={err}");

        // 空地址列表合法：表示不监听（服务保持停止）。
        let cfg = EgmConfig::from_json_str(r#"{"network":{"addresses":[]}}"#).unwrap();
        assert!(cfg.network.addresses.is_empty());
        assert!(cfg.resolve_listen_ips().unwrap().is_empty());

        // 手工构造空地址列表同样可解析为空监听集合。
        let mut cfg = EgmConfig::default();
        cfg.network = NetworkConfig {
            addresses: Vec::new(),
        };
        assert!(cfg.resolve_listen_ips().unwrap().is_empty());
    }

    #[test]
    fn network_rejects_unspecified_v4_and_risky_addresses() {
        for bad in [
            "not-an-ip",
            "0.0.0.0",
            "::",
            "::1",
            "fe80::1",
            "2001:db8::1",
            "[::1]",
            "169.254.1.1",
            "224.0.0.1",
            "255.255.255.255",
        ] {
            assert!(validate_bind_address(bad).is_err(), "应拒绝 {bad}");
        }
        let err = validate_bind_address("0.0.0.0").unwrap_err().to_string();
        assert!(err.contains("0.0.0.0"), "err={err}");
        assert!(err.contains("concrete IPv4"), "err={err}");

        // JSON 地址列表中的 0.0.0.0 同样拒绝。
        let err = EgmConfig::from_json_str(r#"{"network":{"addresses":["127.0.0.1","0.0.0.0"]}}"#)
            .unwrap_err()
            .to_string();
        assert!(err.contains("0.0.0.0"), "err={err}");

        // 旧地址推导：IPv6 / 方括号写法必须报错。
        assert!(EgmConfig::from_json_str(r#"{"bind":{"address":"::1"}}"#).is_err());
        assert!(EgmConfig::from_json_str(r#"{"bind":{"address":"::"}}"#).is_err());
        assert_eq!(
            validate_bind_address(" 192.168.1.5 ").unwrap().to_string(),
            "192.168.1.5"
        );
        assert_eq!(
            validate_bind_address("127.0.0.1").unwrap().to_string(),
            "127.0.0.1"
        );
    }

    #[test]
    fn strict_types_and_ranges_are_rejected() {
        for (json, key) in [
            (r#"{"bind":{"port":70000}}"#, "port"),
            (r#"{"bind":{"port":"7000"}}"#, "port"),
            (r#"{"bind":{"path":""}}"#, "path"),
            (r#"{"bind":{"path":"mcp"}}"#, "path"),
            (r#"{"session":{"maxConcurrent":0}}"#, "maxConcurrent"),
            (r#"{"session":{"maxConcurrent":-1}}"#, "maxConcurrent"),
            (r#"{"pagination":{"pageSize":-1}}"#, "pageSize"),
            (r#"{"rateLimit":{"enabled":true,"burst":-1}}"#, "burst"),
            (r#"{"audit":{"enabled":true,"capacity":0}}"#, "capacity"),
            (
                r#"{"tasks":{"enabled":true,"pollIntervalMs":0}}"#,
                "pollIntervalMs",
            ),
            (r#"{"auth":{"enabled":"yes"}}"#, "auth.enabled"),
            (r#"{"access":{"whitelistPaths":"/mcp"}}"#, "whitelistPaths"),
            (r#"{"auth":{"token":123}}"#, "auth.token"),
            (r#"{"auth":{"tokenTtlMs":"1000"}}"#, "auth.tokenTtlMs"),
            (r#"{"auth":{"gracePeriodMs":false}}"#, "auth.gracePeriodMs"),
            (r#"{"auth":[]}"#, "auth"),
            (r#"{"auth":{"jwt":"x"}}"#, "auth.jwt"),
            (
                r#"{"auth":{"jwt":{"algorithm":123}}}"#,
                "auth.jwt.algorithm",
            ),
            (
                r#"{"auth":{"jwt":{"leewaySecs":"1"}}}"#,
                "auth.jwt.leewaySecs",
            ),
            (r#"{"network":[]}"#, "network"),
            (r#"{"network":"127.0.0.1"}"#, "network"),
            (r#"{"server":[]}"#, "server"),
            (r#"{"server":{"name":123}}"#, "server.name"),
            (r#"{"server":{"version":false}}"#, "server.version"),
            (r#"{"server":{"instructions":[]}}"#, "server.instructions"),
            (r#"{"bind":[]}"#, "bind"),
            (r#"{"bind":{"address":123}}"#, "bind.address"),
            (r#"{"bind":{"path":123}}"#, "bind.path"),
            (r#"{"transport":123}"#, "transport"),
            (r#"{"tls":{"certPath":123}}"#, "tls.certPath"),
            (r#"{"tls":{"clientAuth":123}}"#, "tls.clientAuth"),
            (r#"{"oauth":[]}"#, "oauth"),
            (
                r#"{"oauth":{"protectedResource":[]}}"#,
                "oauth.protectedResource",
            ),
            (
                r#"{"oauth":{"protectedResource":{"resource":"r","authorizationServers":"x"}}}"#,
                "authorizationServers",
            ),
            (
                r#"{"oauth":{"protectedResource":{"resource":"r","authorizationServers":["a"],"scopesSupported":"x"}}}"#,
                "scopesSupported",
            ),
            (r#"{"audit":{"persistPath":123}}"#, "audit.persistPath"),
            (r#"{"audit":{"enabled":"yes"}}"#, "audit.enabled"),
            (r#"{"tasks":{"enabled":"yes"}}"#, "tasks.enabled"),
            (r#"{"logging":{"enabled":1}}"#, "logging.enabled"),
        ] {
            let err = EgmConfig::from_json_str(json).unwrap_err().to_string();
            assert!(err.contains(key), "json={json} err={err}");
        }
        // 合法字段类型仍应通过（回归保护）。
        assert!(EgmConfig::from_json_str(
            r#"{"server":{"name":"n"},"auth":{"token":"t","tokenTtlMs":1000},"network":{"addresses":[]},"transport":"stdio"}"#
        )
        .is_ok());
    }

    #[test]
    fn removed_dead_session_keys_are_rejected() {
        for key in ["idleTimeoutMs", "shutdownTimeoutMs"] {
            let err = EgmConfig::from_json_str(&format!(r#"{{"session":{{"{key}":1000}}}}"#))
                .unwrap_err()
                .to_string();
            assert!(err.contains(key), "err={err}");
        }
    }

    #[test]
    fn validate_config_summary_is_shared_entry() {
        let summary = validate_config_summary(
            r#"{"bind":{"port":7331,"path":"/mcp"},"network":{"addresses":[" 127.0.0.1 ","127.0.0.1"]}}"#,
        )
        .unwrap();
        assert_eq!(summary["valid"], serde_json::json!(true));
        assert_eq!(summary["bind"]["port"], serde_json::json!(7331));
        assert_eq!(
            summary["network"]["addresses"],
            serde_json::json!(["127.0.0.1"])
        );
        assert!(validate_config_summary(r#"{"bind":{"port":70000}}"#).is_err());

        let empty = validate_config_summary(r#"{"network":{"addresses":[]}}"#).unwrap();
        assert_eq!(empty["valid"], serde_json::json!(true));
        assert_eq!(empty["network"]["addresses"], serde_json::json!([]));
    }
}
