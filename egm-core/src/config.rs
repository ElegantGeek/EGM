//! EGM 服务器配置（SPEC §10）。
//!
//! `EgmConfig` 为全量配置；`from_json_str` 解析 SPEC §10 JSON（camelCase 键，
//! 缺省取默认值，未知字段忽略）。为兼容 M1/M2 既有 API，保留旧的
//! [`EgmServerConfig`] 链式构造器与转换路径。

use serde_json::Value;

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

/// 审计配置。
#[derive(Debug, Clone)]
pub struct AuditConfig {
    pub enabled: bool,
    pub ring_size: usize,
    pub persist_path: Option<std::path::PathBuf>,
}

impl Default for AuditConfig {
    fn default() -> Self {
        Self {
            enabled: true,
            ring_size: 1024,
            persist_path: None,
        }
    }
}

/// 会话配置。
#[derive(Debug, Clone)]
pub struct SessionConfig {
    pub max_concurrent: usize,
    pub idle_timeout_ms: u64,
    pub shutdown_timeout_ms: u64,
}

impl Default for SessionConfig {
    fn default() -> Self {
        Self {
            max_concurrent: 16,
            idle_timeout_ms: 300_000,
            shutdown_timeout_ms: 10_000,
        }
    }
}

/// 中间件配置。
#[derive(Debug, Clone)]
pub struct MiddlewareConfig {
    pub pagination_default_limit: u32,
    pub optimistic_lock: bool,
    pub preview_default: bool,
    pub schema_validation: bool,
}

impl Default for MiddlewareConfig {
    fn default() -> Self {
        Self {
            pagination_default_limit: 50,
            optimistic_lock: true,
            preview_default: true,
            schema_validation: true,
        }
    }
}

/// 配额配置。
#[derive(Debug, Clone)]
pub struct QuotaConfig {
    pub max_issues: usize,
    pub max_issues_codepoints: usize,
}

impl Default for QuotaConfig {
    fn default() -> Self {
        Self {
            max_issues: 32,
            max_issues_codepoints: 16_384,
        }
    }
}

/// 元工具开关。
#[derive(Debug, Clone)]
pub struct MetaToolsConfig {
    pub status_enabled: bool,
    pub audit_tail_enabled: bool,
}

impl Default for MetaToolsConfig {
    fn default() -> Self {
        Self {
            status_enabled: true,
            audit_tail_enabled: true,
        }
    }
}

/// EGM 全量运行配置。
#[derive(Debug, Clone)]
pub struct EgmConfig {
    pub transport: Transport,
    pub name: String,
    pub version: String,
    pub instructions: Option<String>,
    pub bind_address: String,
    pub bind_port: u16,
    pub bind_path: String,
    pub auth: AuthConfig,
    pub access: AccessConfig,
    pub audit: AuditConfig,
    pub session: SessionConfig,
    pub middleware: MiddlewareConfig,
    pub quota: QuotaConfig,
    pub meta_tools: MetaToolsConfig,
    pub tasks_enabled: bool,
    pub elicitation_enabled: bool,
}

impl Default for EgmConfig {
    fn default() -> Self {
        Self {
            transport: Transport::StreamableHttp,
            name: "egm-server".to_string(),
            version: env!("CARGO_PKG_VERSION").to_string(),
            instructions: None,
            bind_address: "127.0.0.1".to_string(),
            bind_port: 0,
            bind_path: "/mcp".to_string(),
            auth: AuthConfig::default(),
            access: AccessConfig::default(),
            audit: AuditConfig::default(),
            session: SessionConfig::default(),
            middleware: MiddlewareConfig::default(),
            quota: QuotaConfig::default(),
            meta_tools: MetaToolsConfig::default(),
            tasks_enabled: false,
            elicitation_enabled: true,
        }
    }
}

fn obj<'a>(v: &'a Value, key: &str) -> Option<&'a serde_json::Map<String, Value>> {
    v.get(key)?.as_object()
}

fn get_str<'a>(v: &'a Value, key: &str) -> Option<&'a str> {
    v.get(key)?.as_str()
}

fn get_bool(v: &serde_json::Map<String, Value>, key: &str) -> Option<bool> {
    v.get(key)?.as_bool()
}

fn get_u64(v: &serde_json::Map<String, Value>, key: &str) -> Option<u64> {
    v.get(key)?.as_u64()
}

fn get_u16(v: &serde_json::Map<String, Value>, key: &str) -> Option<u16> {
    v.get(key)?.as_u64().and_then(|n| u16::try_from(n).ok())
}

impl EgmConfig {
    /// 从 SPEC §10 JSON 配置构造（缺省字段取默认值；未知字段忽略）。
    ///
    /// 键：`server{name,version,instructions}`、`bind{address,port,path}`、
    /// `auth{enabled,token,tokenTtlMs,gracePeriodMs,allowAnonymous}`、
    /// `access{whitelistPaths,allowedOrigins}`、
    /// `audit{enabled,ringSize,persistPath}`、
    /// `session{maxConcurrent,idleTimeoutMs,shutdownTimeoutMs}`、
    /// `middleware{paginationDefaultLimit,optimisticLock,previewDefault,schemaValidation}`、
    /// `quota{maxIssues,maxIssuesCodepoints}`、
    /// `metaTools{statusEnabled,auditTailEnabled}`、`tasks{enabled}`、
    /// `elicitation{enabled}`、`transport`。
    pub fn from_json_str(json: &str) -> anyhow::Result<Self> {
        let root: Value = serde_json::from_str(json)?;
        let mut cfg = EgmConfig::default();

        if let Some(t) = get_str(&root, "transport") {
            cfg.transport = match t {
                "stdio" => Transport::Stdio,
                "worker" => Transport::Worker,
                _ => Transport::StreamableHttp,
            };
        }

        if let Some(server) = obj(&root, "server") {
            if let Some(name) = server.get("name").and_then(|v| v.as_str()) {
                cfg.name = name.to_string();
            }
            if let Some(version) = server.get("version").and_then(|v| v.as_str()) {
                cfg.version = version.to_string();
            }
            if let Some(inst) = server.get("instructions").and_then(|v| v.as_str()) {
                cfg.instructions = Some(inst.to_string());
            }
        }

        if let Some(bind) = obj(&root, "bind") {
            if let Some(a) = bind.get("address").and_then(|v| v.as_str()) {
                cfg.bind_address = a.to_string();
            }
            if let Some(p) = get_u16(bind, "port") {
                cfg.bind_port = p;
            }
            if let Some(p) = bind.get("path").and_then(|v| v.as_str()) {
                cfg.bind_path = p.to_string();
            }
        }

        if let Some(auth) = obj(&root, "auth") {
            cfg.auth.enabled = get_bool(auth, "enabled").unwrap_or(cfg.auth.enabled);
            if let Some(t) = auth.get("token").and_then(|v| v.as_str()) {
                cfg.auth.token = Some(t.to_string());
            }
            cfg.auth.token_ttl_ms = get_u64(auth, "tokenTtlMs");
            cfg.auth.grace_period_ms = get_u64(auth, "gracePeriodMs").unwrap_or(cfg.auth.grace_period_ms);
            cfg.auth.allow_anonymous = get_bool(auth, "allowAnonymous").unwrap_or(cfg.auth.allow_anonymous);
        }

        if let Some(access) = obj(&root, "access") {
            if let Some(paths) = access.get("whitelistPaths").and_then(|v| v.as_array()) {
                cfg.access.whitelist_paths = paths
                    .iter()
                    .filter_map(|p| p.as_str().map(|s| s.to_string()))
                    .collect();
            }
            if let Some(origins) = access.get("allowedOrigins").and_then(|v| v.as_array()) {
                cfg.access.allowed_origins = origins
                    .iter()
                    .filter_map(|o| o.as_str().map(|s| s.to_string()))
                    .collect();
            }
        }

        if let Some(audit) = obj(&root, "audit") {
            cfg.audit.enabled = get_bool(audit, "enabled").unwrap_or(cfg.audit.enabled);
            if let Some(ring) = audit.get("ringSize").and_then(|v| v.as_u64()) {
                cfg.audit.ring_size = ring as usize;
            }
            if let Some(path) = audit.get("persistPath").and_then(|v| v.as_str()) {
                cfg.audit.persist_path = Some(std::path::PathBuf::from(path));
            }
        }

        if let Some(session) = obj(&root, "session") {
            if let Some(n) = session.get("maxConcurrent").and_then(|v| v.as_u64()) {
                cfg.session.max_concurrent = n as usize;
            }
            if let Some(n) = session.get("idleTimeoutMs").and_then(|v| v.as_u64()) {
                cfg.session.idle_timeout_ms = n;
            }
            if let Some(n) = session.get("shutdownTimeoutMs").and_then(|v| v.as_u64()) {
                cfg.session.shutdown_timeout_ms = n;
            }
        }

        if let Some(mw) = obj(&root, "middleware") {
            if let Some(n) = mw.get("paginationDefaultLimit").and_then(|v| v.as_u64()) {
                cfg.middleware.pagination_default_limit = n as u32;
            }
            cfg.middleware.optimistic_lock = get_bool(mw, "optimisticLock").unwrap_or(cfg.middleware.optimistic_lock);
            cfg.middleware.preview_default = get_bool(mw, "previewDefault").unwrap_or(cfg.middleware.preview_default);
            cfg.middleware.schema_validation = get_bool(mw, "schemaValidation").unwrap_or(cfg.middleware.schema_validation);
        }

        if let Some(quota) = obj(&root, "quota") {
            if let Some(n) = quota.get("maxIssues").and_then(|v| v.as_u64()) {
                cfg.quota.max_issues = n as usize;
            }
            if let Some(n) = quota.get("maxIssuesCodepoints").and_then(|v| v.as_u64()) {
                cfg.quota.max_issues_codepoints = n as usize;
            }
        }

        if let Some(meta) = obj(&root, "metaTools") {
            cfg.meta_tools.status_enabled = get_bool(meta, "statusEnabled").unwrap_or(cfg.meta_tools.status_enabled);
            cfg.meta_tools.audit_tail_enabled = get_bool(meta, "auditTailEnabled").unwrap_or(cfg.meta_tools.audit_tail_enabled);
        }

        if let Some(tasks) = obj(&root, "tasks") {
            cfg.tasks_enabled = get_bool(tasks, "enabled").unwrap_or(false);
        }
        if let Some(elic) = obj(&root, "elicitation") {
            cfg.elicitation_enabled = get_bool(elic, "enabled").unwrap_or(true);
        }

        Ok(cfg)
    }

    /// 绑定地址 + 端口（用于日志/状态展示）。
    pub fn bind_socket(&self) -> String {
        format!("{}:{}", self.bind_address, self.bind_port)
    }
}

// ---------------------------------------------------------------------------
// 向后兼容：M1/M2 旧配置（链式构造），转换为 EgmConfig。
// ---------------------------------------------------------------------------

/// 旧版服务器配置（兼容既有演示与 M1/M2 证据链路）。
#[derive(Debug, Clone)]
pub struct EgmServerConfig {
    pub name: String,
    pub version: String,
    pub description: String,
    pub instructions: Option<String>,
    pub bearer_token: Option<String>,
    pub bind_addr: String,
    pub audit_capacity: usize,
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
            audit_capacity: 1024,
        }
    }
}

impl EgmServerConfig {
    pub fn new(name: impl Into<String>, version: impl Into<String>, description: impl Into<String>) -> Self {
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

    pub fn with_audit_capacity(mut self, capacity: usize) -> Self {
        self.audit_capacity = capacity;
        self
    }

    /// 解析旧 `bind_addr`（`host:port`）并转换为全量配置。
    pub fn into_egm_config(self) -> EgmConfig {
        let (address, port) = match self.bind_addr.rsplit_once(':') {
            Some((h, p)) => (h.to_string(), p.parse::<u16>().unwrap_or(0)),
            None => (self.bind_addr.clone(), 0),
        };
        let auth = AuthConfig {
            enabled: self.bearer_token.is_some(),
            token: self.bearer_token,
            ..AuthConfig::default()
        };
        EgmConfig {
            name: self.name,
            version: self.version,
            instructions: self.instructions,
            bind_address: address,
            bind_port: port,
            auth,
            audit: AuditConfig {
                ring_size: self.audit_capacity,
                ..AuditConfig::default()
            },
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
            "tasks": { "enabled": true },
            "elicitation": { "enabled": true }
        }"#;
        let cfg = EgmConfig::from_json_str(json).unwrap();
        assert!(cfg.tasks_enabled);
        assert!(cfg.elicitation_enabled);
    }
}
