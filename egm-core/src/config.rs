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

/// 网络接入模式：`Selected` / `All` 二选一互斥（仅 IPv4）。
///
/// - [`NetworkMode::Selected`]（默认）：只监听被勾选的 IPv4 地址（去重），不自动叠加
///   `127.0.0.1`；默认勾选 `["127.0.0.1"]`，即仅本机可达。空列表非法。
/// - [`NetworkMode::All`]：监听 `0.0.0.0`，覆盖全部 IPv4 网卡与回环；忽略勾选列表，
///   必须由使用方显式开启。
#[derive(Debug, Clone, Copy, PartialEq, Eq, Default)]
pub enum NetworkMode {
    #[default]
    Selected,
    All,
}

impl NetworkMode {
    /// 配置 JSON / 状态 JSON 使用的模式名（只有 `selected` / `all`）。
    pub fn as_str(self) -> &'static str {
        match self {
            NetworkMode::Selected => "selected",
            NetworkMode::All => "all",
        }
    }

    /// 解析模式名（仅 `selected` / `all`；历史 `loopback` 不再属于模式，由配置解析报迁移错误）。
    pub fn parse(s: &str) -> Option<Self> {
        match s.trim() {
            "selected" => Some(NetworkMode::Selected),
            "all" => Some(NetworkMode::All),
            _ => None,
        }
    }
}

/// 网络接入配置：模式 + `selected` 模式下的勾选 IP 列表。
#[derive(Debug, Clone)]
pub struct NetworkConfig {
    /// 当前网络模式。
    pub mode: NetworkMode,
    /// `selected` 模式勾选的 IPv4 字面量（不含方括号）；`all` 模式忽略并清空。
    pub selected_ips: Vec<String>,
}

impl Default for NetworkConfig {
    fn default() -> Self {
        Self {
            mode: NetworkMode::Selected,
            selected_ips: vec!["127.0.0.1".to_string()],
        }
    }
}

impl NetworkConfig {
    /// 从未显式配置 `network` 时的旧版 `bind.address` 推导网络模式：
    /// `""`/`127.0.0.1`/`localhost` → `selected` + `["127.0.0.1"]`；`0.0.0.0` → `all`；
    /// 其余具体 IPv4 → `selected` + `[该地址]`。
    pub fn from_legacy_address(addr: &str) -> Self {
        let a = addr.trim();
        match a {
            "" | "127.0.0.1" | "localhost" => Self {
                mode: NetworkMode::Selected,
                selected_ips: vec!["127.0.0.1".to_string()],
            },
            "0.0.0.0" => Self {
                mode: NetworkMode::All,
                selected_ips: Vec::new(),
            },
            _ => Self {
                mode: NetworkMode::Selected,
                selected_ips: vec![a.to_string()],
            },
        }
    }
}

/// 校验并规范化 `selected` 模式下的 IPv4 字面量。
///
/// 仅接受 IPv4 字面量（去首尾空白，不剥离方括号，不解析 IPv6 / 主机名）；拒绝：
/// 非 IPv4 字面量、未指定地址（`0.0.0.0`，避免误开全部网卡）、
/// 链路本地（`169.254.0.0/16`）、多播（`224.0.0.0/4`）、广播（`255.255.255.255`）。
pub fn validate_selected_ip(raw: &str) -> anyhow::Result<std::net::Ipv4Addr> {
    let trimmed = raw.trim();
    let ip: std::net::Ipv4Addr = trimmed
        .parse()
        .map_err(|_| anyhow::anyhow!("invalid selected IP '{raw}': expected an IPv4 literal"))?;
    if ip.is_unspecified() {
        anyhow::bail!(
            "selected IP '{raw}' is unspecified (use network.mode=all explicitly to listen on all interfaces)"
        );
    }
    if ip.is_multicast() {
        anyhow::bail!("selected IP '{raw}' is a multicast address");
    }
    if ip.is_link_local() {
        anyhow::bail!(
            "selected IP '{raw}' is link-local (169.254.0.0/16) and cannot be safely bound"
        );
    }
    if ip == std::net::Ipv4Addr::BROADCAST {
        anyhow::bail!("selected IP '{raw}' is a broadcast address");
    }
    Ok(ip)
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
    pub bind_address: String,
    pub bind_port: u16,
    pub bind_path: String,
    /// 网络接入模式与勾选 IP（v0.2.0）。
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
            bind_address: "127.0.0.1".to_string(),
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

impl EgmConfig {
    /// 从 SPEC §10 JSON 配置构造（缺省字段取默认值；未知字段忽略）。
    ///
    /// 键：`server{name,version,instructions}`、`bind{address,port,path}`、
    /// `network{mode,selectedIps}`（仅 `selected`|`all`，缺省由 `bind.address` 推导；
    /// 历史 `loopback` 明确报迁移错误）、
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

        // 0.5.0 网络接入模式：`network{mode,selectedIps}`，仅 selected | all；
        // 缺省时由旧 `bind.address` 推导；历史 `loopback` 配置明确报迁移错误。
        if let Some(net) = obj(&root, "network") {
            let mode = match net.get("mode") {
                Some(v) => {
                    let m = v
                        .as_str()
                        .ok_or_else(|| anyhow::anyhow!("network.mode must be a string"))?;
                    if m.trim() == "loopback" {
                        anyhow::bail!(
                            "network.mode 'loopback' was removed in EGM 0.5.0: use network.mode='selected' with network.selectedIps=['127.0.0.1'] (or omit network to use the default selected 127.0.0.1)"
                        );
                    }
                    NetworkMode::parse(m).ok_or_else(|| {
                        anyhow::anyhow!("unknown network.mode '{m}' (expected selected|all)")
                    })?
                }
                None => cfg.network.mode,
            };
            cfg.network.mode = mode;
            if mode == NetworkMode::All {
                // All 模式忽略并清空勾选列表。
                cfg.network.selected_ips.clear();
            } else {
                match net.get("selectedIps") {
                    Some(v) => {
                        let arr = v.as_array().ok_or_else(|| {
                            anyhow::anyhow!("network.selectedIps must be an array of IP strings")
                        })?;
                        let mut out = Vec::with_capacity(arr.len());
                        for item in arr {
                            let s = item.as_str().ok_or_else(|| {
                                anyhow::anyhow!("network.selectedIps entries must be strings")
                            })?;
                            let ip = validate_selected_ip(s)?.to_string();
                            if !out.contains(&ip) {
                                out.push(ip);
                            }
                        }
                        if out.is_empty() {
                            anyhow::bail!(
                                "network.selectedIps must not be empty when network.mode=selected (use network.mode='all' to listen on 0.0.0.0)"
                            );
                        }
                        cfg.network.selected_ips = out;
                    }
                    None => {
                        // 未提供 selectedIps：保留默认 selected 的 127.0.0.1；若调用方覆盖为空则校验报错。
                        let mut out: Vec<String> = Vec::new();
                        for raw in &cfg.network.selected_ips {
                            let ip = validate_selected_ip(raw)?.to_string();
                            if !out.contains(&ip) {
                                out.push(ip);
                            }
                        }
                        if out.is_empty() {
                            anyhow::bail!(
                                "network.selectedIps must not be empty when network.mode=selected (use network.mode='all' to listen on 0.0.0.0)"
                            );
                        }
                        cfg.network.selected_ips = out;
                    }
                }
            }
        } else {
            let network = NetworkConfig::from_legacy_address(&cfg.bind_address);
            if network.mode == NetworkMode::Selected {
                for raw in &network.selected_ips {
                    validate_selected_ip(raw)?;
                }
            }
            cfg.network = network;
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

    /// 绑定地址 + 端口（用于日志/状态展示）。
    pub fn bind_socket(&self) -> String {
        format!("{}:{}", self.bind_address, self.bind_port)
    }

    /// 解析本次启动实际要绑定的候选 IPv4 列表（去重、保持稳定顺序）。
    ///
    /// - `selected`：只绑定被勾选的 IPv4（去重），**不自动叠加 `127.0.0.1`**；
    ///   空列表或非法 IP 直接报错（启动前校验）。
    /// - `all`：只绑定 `0.0.0.0`，忽略勾选列表。
    pub fn resolve_listen_ips(&self) -> anyhow::Result<Vec<std::net::Ipv4Addr>> {
        use std::net::Ipv4Addr;
        match self.network.mode {
            NetworkMode::All => Ok(vec![Ipv4Addr::UNSPECIFIED]),
            NetworkMode::Selected => {
                let mut ips = Vec::new();
                for raw in &self.network.selected_ips {
                    let ip = validate_selected_ip(raw)?;
                    if !ips.contains(&ip) {
                        ips.push(ip);
                    }
                }
                if ips.is_empty() {
                    anyhow::bail!(
                        "network.selectedIps must not be empty when network.mode=selected (use network.mode='all' to listen on 0.0.0.0)"
                    );
                }
                Ok(ips)
            }
        }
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
    pub fn into_egm_config(self) -> EgmConfig {
        let (address, port) = match self.bind_addr.rsplit_once(':') {
            Some((h, p)) => (h.to_string(), p.parse::<u16>().unwrap_or(0)),
            None => (self.bind_addr.clone(), 0),
        };
        let network = NetworkConfig::from_legacy_address(&address);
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
            bind_address: address,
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
    fn network_modes_parse_and_legacy_address_derives() {
        let cfg = EgmConfig::from_json_str("{}").unwrap();
        assert_eq!(cfg.network.mode, NetworkMode::Selected);
        assert_eq!(cfg.network.selected_ips, vec!["127.0.0.1".to_string()]);
        assert_eq!(
            cfg.resolve_listen_ips().unwrap(),
            vec![std::net::Ipv4Addr::LOCALHOST]
        );

        let cfg = EgmConfig::from_json_str(r#"{"bind":{"address":"0.0.0.0"}}"#).unwrap();
        assert_eq!(cfg.network.mode, NetworkMode::All);
        assert!(cfg.network.selected_ips.is_empty());

        let cfg = EgmConfig::from_json_str(r#"{"bind":{"address":"127.0.0.1"}}"#).unwrap();
        assert_eq!(cfg.network.mode, NetworkMode::Selected);
        assert_eq!(cfg.network.selected_ips, vec!["127.0.0.1".to_string()]);

        let cfg = EgmConfig::from_json_str(r#"{"bind":{"address":"localhost"}}"#).unwrap();
        assert_eq!(cfg.network.mode, NetworkMode::Selected);
        assert_eq!(cfg.network.selected_ips, vec!["127.0.0.1".to_string()]);

        let cfg = EgmConfig::from_json_str(r#"{"bind":{"address":"192.168.1.5"}}"#).unwrap();
        assert_eq!(cfg.network.mode, NetworkMode::Selected);
        assert_eq!(cfg.network.selected_ips, vec!["192.168.1.5".to_string()]);

        let cfg = EgmConfig::from_json_str(
            r#"{"network":{"mode":"selected","selectedIps":["127.0.0.2"]}}"#,
        )
        .unwrap();
        assert_eq!(cfg.network.mode, NetworkMode::Selected);
        assert_eq!(cfg.network.selected_ips, vec!["127.0.0.2".to_string()]);
        // Selected 只绑定勾选地址，不再自动叠加 127.0.0.1。
        let ips = cfg.resolve_listen_ips().unwrap();
        assert_eq!(ips, vec![std::net::Ipv4Addr::new(127, 0, 0, 2)]);

        // 去重并保持顺序；127.0.0.1 只是普通可选地址。
        let cfg = EgmConfig::from_json_str(
            r#"{"network":{"mode":"selected","selectedIps":["127.0.0.2","127.0.0.1","127.0.0.2"]}}"#,
        )
        .unwrap();
        assert_eq!(
            cfg.resolve_listen_ips().unwrap(),
            vec![
                std::net::Ipv4Addr::new(127, 0, 0, 2),
                std::net::Ipv4Addr::LOCALHOST
            ]
        );
    }

    #[test]
    fn network_rejects_legacy_loopback_and_empty_selected() {
        let err = EgmConfig::from_json_str(r#"{"network":{"mode":"loopback"}}"#)
            .unwrap_err()
            .to_string();
        assert!(err.contains("removed"), "err={err}");
        assert!(err.contains("selected"), "err={err}");

        let err = EgmConfig::from_json_str(r#"{"network":{"mode":"selected","selectedIps":[]}}"#)
            .unwrap_err()
            .to_string();
        assert!(err.contains("selectedIps"), "err={err}");

        // 未显式提供 selectedIps 时沿用安全默认 127.0.0.1。
        let cfg = EgmConfig::from_json_str(r#"{"network":{"mode":"selected"}}"#).unwrap();
        assert_eq!(cfg.network.mode, NetworkMode::Selected);
        assert_eq!(cfg.network.selected_ips, vec!["127.0.0.1".to_string()]);

        // 手工构造的 Selected 空列表同样在解析监听地址时被拒绝。
        let mut cfg = EgmConfig::default();
        cfg.network = NetworkConfig {
            mode: NetworkMode::Selected,
            selected_ips: Vec::new(),
        };
        assert!(cfg.resolve_listen_ips().is_err());
    }

    #[test]
    fn network_rejects_invalid_mode_and_risky_selected_ips() {
        assert!(EgmConfig::from_json_str(r#"{"network":{"mode":"bogus"}}"#).is_err());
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
            assert!(validate_selected_ip(bad).is_err(), "应拒绝 {bad}");
        }
        // 旧地址推导为 Selected 时，IPv6 / 方括号写法必须报错。
        assert!(EgmConfig::from_json_str(r#"{"bind":{"address":"::1"}}"#).is_err());
        assert!(EgmConfig::from_json_str(r#"{"bind":{"address":"::"}}"#).is_err());
        assert_eq!(
            validate_selected_ip(" 192.168.1.5 ").unwrap().to_string(),
            "192.168.1.5"
        );
        assert_eq!(
            validate_selected_ip("127.0.0.1").unwrap().to_string(),
            "127.0.0.1"
        );
    }

    #[test]
    fn all_mode_resolves_unspecified_v4_and_ignores_selected_ips() {
        let cfg = EgmConfig::from_json_str(r#"{"network":{"mode":"all"}}"#).unwrap();
        assert_eq!(cfg.network.mode, NetworkMode::All);
        assert!(cfg.network.selected_ips.is_empty());
        let ips = cfg.resolve_listen_ips().unwrap();
        assert_eq!(ips.len(), 1);
        assert_eq!(ips[0].to_string(), "0.0.0.0");

        // All 模式忽略并清空调用方带来的 selectedIps。
        let cfg =
            EgmConfig::from_json_str(r#"{"network":{"mode":"all","selectedIps":["127.0.0.2"]}}"#)
                .unwrap();
        assert_eq!(cfg.network.mode, NetworkMode::All);
        assert!(cfg.network.selected_ips.is_empty());
        assert_eq!(
            cfg.resolve_listen_ips().unwrap(),
            vec![std::net::Ipv4Addr::UNSPECIFIED]
        );
    }
}
