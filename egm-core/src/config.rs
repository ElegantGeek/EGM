//! EGM 服务器配置（SPEC §10）。
//!
//! `EgmConfig` 为全量配置；`from_json_str` 解析 SPEC §10 JSON（camelCase 键，
//! 缺省取默认值，未知字段忽略）。为兼容 M1/M2 既有 API，保留旧的
//! [`EgmServerConfig`] 链式构造器与转换路径。
//!
//! 0.6.0 起网络模型只有一种：绑定一组具体 IPv4 地址（默认 `["127.0.0.1"]`）。
//! `All` / `0.0.0.0` 模式已彻底移除，出现即报迁移错误。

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

/// 网络接入配置：只绑定一组具体 IPv4 地址（去重、保持顺序；默认 `["127.0.0.1"]`）。
///
/// 不存在通配 / `0.0.0.0` 监听模式；未列出的地址端口不开，空列表非法。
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
    /// 从未显式配置 `network` 时的旧版 `bind.address` 推导具体地址列表：
    /// `""`/`127.0.0.1`/`localhost` → `["127.0.0.1"]`；`0.0.0.0` → 报迁移错误（0.6.0 已移除 All）；
    /// 其余具体 IPv4 → `[该地址]`。
    pub fn from_legacy_address(addr: &str) -> anyhow::Result<Self> {
        let a = addr.trim();
        match a {
            "" | "127.0.0.1" | "localhost" => Ok(Self::default()),
            "0.0.0.0" => anyhow::bail!(
                "bind.address '0.0.0.0' is not allowed since EGM 0.6.0: All / 0.0.0.0 mode was removed; \
                 use network.addresses with concrete IPv4 literals (e.g. [\"127.0.0.1\"] or specific LAN/VPN IPs)"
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
/// 非 IPv4 字面量、未指定地址（`0.0.0.0`，0.6.0 已移除 All 模式）、
/// 链路本地（`169.254.0.0/16`）、多播（`224.0.0.0/4`）、广播（`255.255.255.255`）。
pub fn validate_bind_address(raw: &str) -> anyhow::Result<std::net::Ipv4Addr> {
    let trimmed = raw.trim();
    let ip: std::net::Ipv4Addr = trimmed
        .parse()
        .map_err(|_| anyhow::anyhow!("invalid bind address '{raw}': expected an IPv4 literal"))?;
    if ip.is_unspecified() {
        anyhow::bail!(
            "bind address '{raw}' is unspecified (0.0.0.0): All / 0.0.0.0 mode was removed in EGM 0.6.0, \
             list concrete IPv4 addresses instead (e.g. [\"127.0.0.1\"] or specific LAN/VPN IPs)"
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

/// 校验并规范化地址列表：逐项校验、去重并保持首次出现顺序；空列表报错。
pub fn normalize_bind_addresses<S: AsRef<str>>(raw: &[S]) -> anyhow::Result<Vec<String>> {
    let mut out: Vec<String> = Vec::with_capacity(raw.len());
    for item in raw {
        let ip = validate_bind_address(item.as_ref())?.to_string();
        if !out.contains(&ip) {
            out.push(ip);
        }
    }
    if out.is_empty() {
        anyhow::bail!(
            "network.addresses must not be empty: at least one concrete IPv4 address is required (default [\"127.0.0.1\"])"
        );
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

/// EGM 全量运行配置。
#[derive(Debug, Clone)]
pub struct EgmConfig {
    pub transport: Transport,
    pub name: String,
    pub version: String,
    pub instructions: Option<String>,
    pub bind_port: u16,
    pub bind_path: String,
    /// 网络接入配置：要绑定的具体 IPv4 地址列表（v0.6.0）。
    pub network: NetworkConfig,
    pub auth: AuthConfig,
    pub access: AccessConfig,
    pub session: SessionConfig,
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
            bind_port: 0,
            bind_path: "/mcp".to_string(),
            network: NetworkConfig::default(),
            auth: AuthConfig::default(),
            access: AccessConfig::default(),
            session: SessionConfig::default(),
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

const NETWORK_MIGRATION_HINT: &str = "use network.addresses=[\"127.0.0.1\", ...] with concrete IPv4 literals \
     (All / 0.0.0.0 mode and network.mode / network.selectedIps were removed in EGM 0.6.0)";

impl EgmConfig {
    /// 从 SPEC §10 JSON 配置构造（缺省字段取默认值；未知字段忽略）。
    ///
    /// 键：`server{name,version,instructions}`、`bind{address,port,path}`（`address` 仅作旧版兼容推导：
    /// 缺省 `network` 时按它得到具体地址，`0.0.0.0` 明确报迁移错误）、
    /// `network{addresses}`（具体 IPv4 列表；旧 `mode` / `selectedIps` 明确报 0.6.0 迁移错误）、
    /// `auth{enabled,token,tokenTtlMs,gracePeriodMs,allowAnonymous}`（v0.2.0 起匿名被拒绝，仅用于显式报错）、
    /// `access{whitelistPaths,allowedOrigins}`、
    /// `session{maxConcurrent,idleTimeoutMs,shutdownTimeoutMs}`、
    /// `tasks{enabled}`、
    /// `elicitation{enabled}`、`transport`。
    ///
    /// 未知配置键忽略，不生效。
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

        let mut legacy_address: Option<String> = None;
        if let Some(bind) = obj(&root, "bind") {
            if let Some(a) = bind.get("address").and_then(|v| v.as_str()) {
                legacy_address = Some(a.to_string());
            }
            if let Some(p) = get_u16(bind, "port") {
                cfg.bind_port = p;
            }
            if let Some(p) = bind.get("path").and_then(|v| v.as_str()) {
                cfg.bind_path = p.to_string();
            }
        }

        // 0.6.0：唯一网络配置 `network{addresses}`；旧 `mode` / `selectedIps` 报迁移错误。
        if let Some(net) = obj(&root, "network") {
            if net.contains_key("mode") {
                anyhow::bail!("network.mode was removed in EGM 0.6.0: {NETWORK_MIGRATION_HINT}");
            }
            if net.contains_key("selectedIps") {
                anyhow::bail!(
                    "network.selectedIps was renamed in EGM 0.6.0: {NETWORK_MIGRATION_HINT}"
                );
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

        if let Some(auth) = obj(&root, "auth") {
            cfg.auth.enabled = get_bool(auth, "enabled").unwrap_or(cfg.auth.enabled);
            if let Some(t) = auth.get("token").and_then(|v| v.as_str()) {
                cfg.auth.token = Some(t.to_string());
            }
            cfg.auth.token_ttl_ms = get_u64(auth, "tokenTtlMs");
            cfg.auth.grace_period_ms =
                get_u64(auth, "gracePeriodMs").unwrap_or(cfg.auth.grace_period_ms);
            cfg.auth.allow_anonymous =
                get_bool(auth, "allowAnonymous").unwrap_or(cfg.auth.allow_anonymous);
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

        if let Some(tasks) = obj(&root, "tasks") {
            cfg.tasks_enabled = get_bool(tasks, "enabled").unwrap_or(false);
        }
        if let Some(elic) = obj(&root, "elicitation") {
            cfg.elicitation_enabled = get_bool(elic, "enabled").unwrap_or(true);
        }

        Ok(cfg)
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
    /// 空列表、`0.0.0.0` 或其它非法 IP 直接报错（启动前校验）。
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
            "tasks": { "enabled": true },
            "elicitation": { "enabled": true }
        }"#;
        let cfg = EgmConfig::from_json_str(json).unwrap();
        assert!(cfg.tasks_enabled);
        assert!(cfg.elicitation_enabled);
    }

    #[test]
    fn unknown_config_keys_are_ignored() {
        let json = r#"{
            "audit": { "enabled": true, "ringSize": 16, "persistPath": "/tmp/egm-old.jsonl" },
            "middleware": { "paginationDefaultLimit": 10, "optimisticLock": true, "previewDefault": true, "schemaValidation": true },
            "quota": { "maxIssues": 8, "maxIssuesCodepoints": 256 },
            "metaTools": { "statusEnabled": false, "auditTailEnabled": false }
        }"#;
        let cfg = EgmConfig::from_json_str(json).unwrap();
        // 旧字段作为未知键忽略：不报错、不改变默认会话/任务/ elicitation 值。
        assert_eq!(cfg.session.max_concurrent, 16);
        assert!(!cfg.tasks_enabled);
        assert!(cfg.elicitation_enabled);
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
    fn all_mode_and_legacy_network_keys_are_rejected_with_migration_error() {
        // network.mode（含 all / selected / loopback）整体移除。
        for mode in ["all", "selected", "loopback"] {
            let err = EgmConfig::from_json_str(&format!(r#"{{"network":{{"mode":"{mode}"}}}}"#))
                .unwrap_err()
                .to_string();
            assert!(err.contains("0.6.0"), "err={err}");
            assert!(err.contains("network.addresses"), "err={err}");
        }
        // 旧 network.selectedIps 更名。
        let err = EgmConfig::from_json_str(r#"{"network":{"selectedIps":["127.0.0.1"]}}"#)
            .unwrap_err()
            .to_string();
        assert!(err.contains("0.6.0"), "err={err}");
        assert!(err.contains("network.addresses"), "err={err}");

        // 旧 bind.address=0.0.0.0 明确迁移报错。
        let err = EgmConfig::from_json_str(r#"{"bind":{"address":"0.0.0.0"}}"#)
            .unwrap_err()
            .to_string();
        assert!(err.contains("0.0.0.0"), "err={err}");
        assert!(err.contains("0.6.0"), "err={err}");

        // 空地址列表非法。
        let err = EgmConfig::from_json_str(r#"{"network":{"addresses":[]}}"#)
            .unwrap_err()
            .to_string();
        assert!(err.contains("addresses"), "err={err}");
        assert!(err.contains("empty"), "err={err}");

        // 手工构造空地址列表在解析监听地址时同样被拒绝。
        let mut cfg = EgmConfig::default();
        cfg.network = NetworkConfig {
            addresses: Vec::new(),
        };
        assert!(cfg.resolve_listen_ips().is_err());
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
        // 0.6.0 明确拒绝 0.0.0.0，错误信息指明模式已移除。
        let err = validate_bind_address("0.0.0.0").unwrap_err().to_string();
        assert!(err.contains("0.0.0.0"), "err={err}");
        assert!(err.contains("0.6.0"), "err={err}");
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
}
