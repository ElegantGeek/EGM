//! EGM 服务器装配：构造器、动态登记、HTTP/stdio 启动与运行句柄。
//!
//! 公共生命周期（SPEC §14）：
//! 1. 构造器登记工具/资源/提示/补全；
//! 2. `start_http` 或 `serve_stdio` 装配传输；
//! 3. 运行期回调线程安全；
//! 4. `shutdown` 优雅关闭并释放端口。

use std::net::SocketAddrV4;
use std::sync::Arc;
#[cfg(feature = "tls")]
use std::time::Duration;

use axum::Router;
use axum::middleware;
use rmcp::ServiceExt;
use rmcp::transport::StreamableHttpService;
use rmcp::transport::streamable_http_server::StreamableHttpServerConfig;
use rmcp::transport::streamable_http_server::session::local::LocalSessionManager;
use serde_json::Value;

#[cfg(feature = "audit")]
use crate::config::AuditConfig;
#[cfg(feature = "jwt")]
use crate::config::JwtConfig;
#[cfg(feature = "rbac")]
use crate::config::PrincipalConfig;
#[cfg(feature = "oauth")]
use crate::config::ProtectedResourceConfig;
#[cfg(feature = "rate-limit")]
use crate::config::RateLimitConfig;
#[cfg(feature = "tasks")]
use crate::config::TasksConfig;
#[cfg(feature = "tls")]
use crate::config::TlsConfig;
use crate::config::{AccessConfig, EgmConfig, EgmServerConfig, NetworkConfig};
use crate::handler::EgmHandler;
#[cfg(feature = "audit")]
use crate::host::AuditLog;
#[cfg(feature = "rbac")]
use crate::host::PrincipalStore;
#[cfg(feature = "rate-limit")]
use crate::host::RateLimiter;
#[cfg(feature = "metrics")]
use crate::host::ServerMetrics;
#[cfg(feature = "tls")]
use crate::host::build_tls_acceptor;
use crate::host::{
    AccessPolicy, AccessPolicyConfig, ConcurrencyGate, TokenVault, bind_http_listeners,
};
#[cfg(feature = "audit")]
use crate::layers::audit_layer;
#[cfg(feature = "rbac")]
use crate::layers::rbac_layer;
use crate::layers::{AuthState, ObservabilityState, auth_layer, concurrency_layer, policy_layer};
#[cfg(feature = "oauth")]
use crate::layers::{OAuthMetadataState, oauth_protected_resource};
#[cfg(feature = "rate-limit")]
use crate::layers::{RateLimitState, rate_limit_layer};
use crate::registry::{
    CompletionRegistration, PromptRegistration, ResourceRegistration, ResourceTemplateRegistration,
    SharedRegistry, ToolRegistration, ToolUpsertOutcome,
};
#[cfg(any(feature = "oauth", feature = "audit"))]
use axum::routing::get;

/// EGM 服务器构造器。
#[derive(Clone, Default)]
pub struct EgmServerBuilder {
    config: EgmConfig,
    registry: SharedRegistry,
    /// 是否已显式设置过网络配置（`network` / `bind_addresses` / JSON `network`）；
    /// 显式设置后，后续 `bind_addr` 只更新端口，不覆盖已设置的绑定地址列表。
    network_explicit: bool,
}

/// 将 `host:port` 拆成 `(host, port)`；仅当恰好一个冒号时拆分，否则返回 `None`。
/// 多冒号写法（裸 IPv6 / 带方括号 IPv6）不拆，保持原文交由后续 IPv4 校验拒绝。
fn split_host_port(addr: &str) -> Option<(String, String)> {
    let addr = addr.trim();
    if addr.matches(':').count() == 1 {
        let (host, port) = addr.rsplit_once(':')?;
        Some((host.to_string(), port.to_string()))
    } else {
        None
    }
}

impl EgmServerBuilder {
    /// 以名称/版本/说明起步；`description` 写入服务说明（`instructions`）。
    pub fn new(
        name: impl Into<String>,
        version: impl Into<String>,
        description: impl Into<String>,
    ) -> Self {
        let description = description.into();
        Self {
            config: EgmConfig {
                name: name.into(),
                version: version.into(),
                instructions: Some(description),
                ..EgmConfig::default()
            },
            registry: SharedRegistry::new(),
            network_explicit: false,
        }
    }

    /// 设置 Bearer token（启用 HTTP 鉴权；v0.2.0 起鉴权恒开启，留空由启动流程自动生成 `egm_…`）。
    pub fn bearer_token(mut self, token: impl Into<String>) -> Self {
        self.config.auth.token = Some(token.into());
        self.config.auth.enabled = true;
        self
    }

    /// 设置 HTTP 绑定地址（`host:port`，仅 IPv4；支持 `localhost:7310` 与 `127.0.0.1:7310`）。
    /// 无法解析时保留 host 原值、port=0；IPv6 字面量（裸写或带方括号）不解析为绑定地址。
    /// 仅当尚未显式设置网络配置时，按 `addr` 推导具体地址列表：`127.0.0.1`/`localhost` →
    /// `["127.0.0.1"]`，其余 host → `[该 host]`；非法地址在 `start_http` 校验阶段报错。已调用
    /// `network` / `bind_addresses` 或 JSON 已含 `network` 时，绑定地址列表不被覆盖。
    pub fn bind_addr(mut self, addr: impl Into<String>) -> Self {
        let addr = addr.into();
        let host = if let Some((host, port)) = split_host_port(&addr) {
            self.config.bind_port = port.parse().unwrap_or(0);
            host
        } else {
            self.config.bind_port = 0;
            addr
        };
        if !self.network_explicit {
            self.config.network = match NetworkConfig::from_legacy_address(&host) {
                Ok(n) => n,
                // 保留原值（如 0.0.0.0），由 start_http 的地址校验给出明确报错。
                Err(_) => NetworkConfig {
                    addresses: vec![host],
                },
            };
        }
        self
    }

    /// 设置网络接入配置（只绑定 `network.addresses` 列出的具体 IPv4 地址）。
    pub fn network(mut self, network: NetworkConfig) -> Self {
        self.config.network = network;
        self.network_explicit = true;
        self
    }

    /// 设置要绑定的具体 IPv4 地址列表（多选、去重、保持顺序；默认 `["127.0.0.1"]`）。
    /// 空列表合法：不监听、启动保持停止；`0.0.0.0`、IPv6、方括号、主机名、链路本地、多播、
    /// 广播在配置/启动校验时报错；未列出的 IP 端口不开，不自动叠加 `127.0.0.1`。
    pub fn bind_addresses<I, S>(mut self, ips: I) -> Self
    where
        I: IntoIterator<Item = S>,
        S: Into<String>,
    {
        self.config.network = NetworkConfig {
            addresses: ips.into_iter().map(Into::into).collect(),
        };
        self.network_explicit = true;
        self
    }

    /// 设置使用说明。
    pub fn instructions(mut self, instructions: impl Into<String>) -> Self {
        self.config.instructions = Some(instructions.into());
        self
    }

    /// 从 SPEC §10 JSON 配置构造构造器。
    pub fn from_config_json(json: &str) -> anyhow::Result<Self> {
        let config = EgmConfig::from_json_str(json)?;
        let root: Value = serde_json::from_str(json)?;
        let network_explicit = root.get("network").is_some();
        Ok(Self {
            config,
            registry: SharedRegistry::new(),
            network_explicit,
        })
    }

    /// 动态登记一个工具。
    pub fn register_tool(&mut self, reg: ToolRegistration) -> anyhow::Result<()> {
        self.registry.register_tool(reg)
    }

    /// 当前已登记工具列表（不含回调；按工具名排序，供宿主展示/校验）。
    pub fn list_tools(&self) -> Vec<crate::registry::ToolInfo> {
        self.registry.list_tools()
    }

    /// 登记一个静态资源。
    pub fn register_resource(&mut self, reg: ResourceRegistration) {
        self.registry.register_resource(reg);
    }

    /// 登记一个资源模板。
    pub fn register_template(&mut self, reg: ResourceTemplateRegistration) {
        self.registry.register_template(reg);
    }

    /// 登记一个提示。
    pub fn register_prompt(&mut self, reg: PromptRegistration) {
        self.registry.register_prompt(reg);
    }

    /// 登记一组补全建议。
    pub fn register_completion(&mut self, reg: CompletionRegistration) {
        self.registry.register_completion(reg);
    }

    /// 列表分页大小（`0` = 不分页；默认 50；0.10.0）。
    pub fn page_size(mut self, page_size: usize) -> Self {
        self.config.pagination.page_size = page_size;
        self
    }

    /// 任务扩展配置（0.10.0；需 `tasks` feature）。
    #[cfg(feature = "tasks")]
    pub fn tasks(mut self, tasks: TasksConfig) -> Self {
        self.config.tasks = tasks;
        self
    }

    /// 限流配置（0.10.0；需 `rate-limit` feature）。
    #[cfg(feature = "rate-limit")]
    pub fn rate_limit(mut self, rate_limit: RateLimitConfig) -> Self {
        self.config.rate_limit = rate_limit;
        self
    }

    /// 审计配置（0.10.0；需 `audit` feature）。
    #[cfg(feature = "audit")]
    pub fn audit(mut self, audit: AuditConfig) -> Self {
        self.config.audit = audit;
        self
    }

    /// JWT Bearer 校验配置（0.10.0；需 `jwt` feature）。
    #[cfg(feature = "jwt")]
    pub fn jwt(mut self, jwt: JwtConfig) -> Self {
        self.config.jwt = jwt;
        self
    }

    /// TLS / mTLS 配置（0.10.0；需 `tls` feature）。
    #[cfg(feature = "tls")]
    pub fn tls(mut self, tls: TlsConfig) -> Self {
        self.config.tls = tls;
        self
    }

    /// 结构化日志通知开关（0.10.0）。
    pub fn logging_enabled(mut self, enabled: bool) -> Self {
        self.config.logging.enabled = enabled;
        self
    }

    /// 服务端 elicitation 开关（0.10.0）。
    pub fn elicitation_enabled(mut self, enabled: bool) -> Self {
        self.config.elicitation_enabled = enabled;
        self
    }

    /// RBAC 静态主体列表（0.10.1；需 `rbac` feature；等价的 JSON 路径为 `auth.principals`）。
    #[cfg(feature = "rbac")]
    pub fn principals(mut self, principals: impl IntoIterator<Item = PrincipalConfig>) -> Self {
        self.config.principals = principals.into_iter().collect();
        self
    }

    /// OAuth 受保护资源元数据（RFC 9728，0.10.1；需 `oauth` feature；等价的 JSON 路径为 `oauth.protectedResource`）。
    #[cfg(feature = "oauth")]
    pub fn oauth_protected_resource(mut self, protected_resource: ProtectedResourceConfig) -> Self {
        self.config.oauth.protected_resource = Some(protected_resource);
        self
    }

    /// 访问策略配置（路径/Origin 白名单，0.10.1；Host 白名单仍由实际绑定 IP 推导）。
    pub fn access(mut self, access: AccessConfig) -> Self {
        self.config.access = access;
        self
    }

    /// 装配 [`EgmServer`]。
    pub fn build(self) -> EgmServer {
        EgmServer::from_config_inner(self.config, self.registry)
    }
}

/// 已装配的 EGM 服务器。
pub struct EgmServer {
    config: Arc<EgmConfig>,
    registry: Arc<SharedRegistry>,
    vault: Arc<TokenVault>,
    gate: Arc<ConcurrencyGate>,
    #[cfg(feature = "metrics")]
    metrics: Arc<ServerMetrics>,
    #[cfg(feature = "audit")]
    audit: Arc<AuditLog>,
    handler: Arc<EgmHandler>,
    /// 实际生效的 Bearer token：显式配置，或留空时启动前自动生成 `egm_…`。
    token: String,
}

impl EgmServer {
    /// 从全量配置构造服务器（内部使用）。
    ///
    /// v0.2.0 强制鉴权：`auth.token` 缺省/空白时自动生成 `egm_…` 高熵 token；
    /// 匿名（`auth.enabled=false` 或 `allowAnonymous=true`）由 [`EgmServer::start_http`] 直接拒绝。
    fn from_config_inner(config: EgmConfig, registry: SharedRegistry) -> Self {
        let token = config
            .auth
            .token
            .as_deref()
            .map(str::trim)
            .filter(|t| !t.is_empty())
            .map(str::to_string)
            .unwrap_or_else(TokenVault::generate);
        let vault = TokenVault::from_static(token.clone());
        let gate = Arc::new(ConcurrencyGate::new(config.session.max_concurrent));
        #[cfg(feature = "metrics")]
        let metrics = Arc::new(ServerMetrics::new());
        #[cfg(feature = "audit")]
        let audit = Arc::new(AuditLog::new(config.audit.clone()));
        let registry = Arc::new(registry);
        let handler = Arc::new(EgmHandler::new(
            Arc::new(config.clone()),
            registry.clone(),
            gate.clone(),
            #[cfg(feature = "metrics")]
            metrics.clone(),
            #[cfg(feature = "audit")]
            audit.clone(),
        ));
        Self {
            config: Arc::new(config),
            registry,
            vault: Arc::new(vault),
            gate,
            #[cfg(feature = "metrics")]
            metrics,
            #[cfg(feature = "audit")]
            audit,
            handler,
            token,
        }
    }

    /// 当前生效的 Bearer token（显式配置或自动生成；不在 status JSON 中回显）。
    pub fn token(&self) -> &str {
        &self.token
    }

    /// 从旧版配置构造（兼容 M1/M2 调用）。
    pub fn from_config(config: EgmServerConfig) -> Self {
        Self::from_config_inner(config.into_egm_config(), SharedRegistry::new())
    }

    /// 从 SPEC §10 JSON 构造服务器。
    pub fn from_config_json(json: &str) -> anyhow::Result<Self> {
        let config = EgmConfig::from_json_str(json)?;
        Ok(Self::from_config_inner(config, SharedRegistry::new()))
    }

    /// 处理器句柄（供 JNI / 测试读取状态）。
    pub fn handler(&self) -> Arc<EgmHandler> {
        self.handler.clone()
    }

    /// 注册表句柄（运行期动态登记）。
    pub fn registry(&self) -> Arc<SharedRegistry> {
        self.registry.clone()
    }

    /// 当前已登记工具列表（不含回调；含禁用项并带 `enabled`；按工具名排序，供宿主展示/校验）。
    pub fn list_tools(&self) -> Vec<crate::registry::ToolInfo> {
        self.registry.list_tools()
    }

    /// 当前启用工具列表（协议可见视图；按工具名排序）。
    pub fn list_enabled_tools(&self) -> Vec<crate::registry::ToolInfo> {
        self.registry.list_enabled_tools()
    }

    /// 状态快照 JSON（addr/port 为实际回读值）。
    pub fn status_json(&self) -> Value {
        self.handler.status_json()
    }

    /// 运行指标 JSON（与 `status_json()["metrics"]` 同源；需 `metrics` feature）。
    #[cfg(feature = "metrics")]
    pub fn metrics_json(&self) -> Value {
        self.handler.metrics_json()
    }

    /// 最近 `limit` 条审计记录（按时间正序，旧→新；未启用审计时为空；需 `audit` feature）。
    #[cfg(feature = "audit")]
    pub fn audit_tail(&self, limit: usize) -> Vec<crate::host::AuditEntry> {
        self.audit.tail(limit)
    }

    /// 以 stdio 传输运行，直到关闭。
    pub async fn serve_stdio(self) -> anyhow::Result<()> {
        // 后台通知任务：注册表变更/资源更新 → 已登记旧协议会话的 notifications。
        let notify_handler = self.handler.clone();
        let _notify_task = tokio::spawn(async move { notify_handler.run_notifier().await });
        let serve_handler = self.handler.clone();
        let peer = serve_handler.serve(rmcp::transport::stdio()).await?;
        peer.waiting().await?;
        self.handler.shutdown();
        Ok(())
    }

    /// 兼容旧版：以 HTTP 传输运行，直到关闭。
    pub async fn serve_http(self) -> anyhow::Result<()> {
        let running = self.start_http().await?;
        running.wait().await;
        Ok(())
    }

    /// 启动 HTTP 服务并返回运行句柄（端口 `0` 由系统分配并回读）。
    ///
    /// - 强制 Bearer 鉴权：`auth.enabled=false` 或 `auth.allowAnonymous=true` 直接报错，不允许匿名启动。
    /// - 一次性绑定 `network.addresses` 列出的全部具体 IPv4 地址到统一端口（去重、不自动叠加回环；
    ///   `0.0.0.0` 等非法地址明确报错）；任一地址失败即回滚已绑监听并返回带 `ip:port` 的错误。
    /// - 空地址列表合法：不创建监听、不启动后台任务，返回处于停止态的运行句柄
    ///   （`status_json()["running"] == false`、`addrs` 为空、`port == 0`）。
    /// - Host 白名单始终由实际绑定 IP 推导（防 DNS rebinding；仅当绑定含 `127.0.0.1`
    ///   时允许 `localhost`），不存在关闭白名单的特例。
    pub async fn start_http(self) -> anyhow::Result<RunningServer> {
        if !self.config.auth.enabled || self.config.auth.allow_anonymous {
            anyhow::bail!(
                "anonymous access is not allowed since EGM 0.2.0: auth.enabled must be true and auth.allowAnonymous must be false (omit auth.token to auto-generate one)"
            );
        }
        self.config.validate()?;
        let ips = self.config.resolve_listen_ips()?;
        if ips.is_empty() {
            // 空列表合法：不监听、保持停止，不分配端口、不启动后台任务，也不加载 TLS 证书。
            self.handler.set_actual_addrs(Vec::new());
            return Ok(RunningServer {
                handler: self.handler.clone(),
                token: self.token.clone(),
                shutdown_tx: None,
                tasks: Vec::new(),
                notify_task: None,
            });
        }
        #[cfg(feature = "tls")]
        let tls_acceptor = if self.config.tls.enabled {
            Some(build_tls_acceptor(&self.config.tls)?)
        } else {
            None
        };
        #[cfg(not(feature = "tls"))]
        let tls_acceptor = {
            let _ = &self.config.tls;
            None::<()>
        };
        let bound = bind_http_listeners(&ips, self.config.bind_port, 5).await?;

        let mut addrs: Vec<SocketAddrV4> = Vec::with_capacity(bound.listeners.len());
        for (ip, listener) in &bound.listeners {
            let local = listener.local_addr()?;
            addrs.push(SocketAddrV4::new(*ip, local.port()));
        }
        if let Some(first) = addrs.first() {
            if addrs.iter().any(|a| a.port() != first.port()) {
                anyhow::bail!("internal bind error: listeners got inconsistent ports");
            }
        }
        self.handler.set_actual_addrs(addrs.clone());

        // Host 白名单：始终由实际绑定的具体 IP 推导（防 DNS rebinding）；仅当绑定含 127.0.0.1
        // 时允许 localhost 别名。
        let allowed_hosts: Vec<String> = {
            let mut hosts: Vec<String> = addrs.iter().map(|a| a.ip().to_string()).collect();
            if addrs
                .iter()
                .any(|a| *a.ip() == std::net::Ipv4Addr::LOCALHOST)
            {
                hosts.push("localhost".to_string());
            }
            hosts.sort();
            hosts.dedup();
            hosts
        };
        let session_manager = Arc::new(LocalSessionManager::default());
        let rmcp_config = StreamableHttpServerConfig::default()
            .with_allowed_origins(self.config.access.allowed_origins.clone())
            .with_allowed_hosts(allowed_hosts.clone());
        let handler = self.handler.clone();
        let service =
            StreamableHttpService::new(move || Ok(handler.clone()), session_manager, rmcp_config);

        let observability = ObservabilityState {
            #[cfg(feature = "metrics")]
            metrics: self.metrics.clone(),
            #[cfg(feature = "audit")]
            audit: self.audit.clone(),
        };

        // RBAC 静态主体（只存摘要；`auth.token` 由 TokenVault 校验并视为主体 default 全权）。
        #[cfg(feature = "rbac")]
        let mut principals = PrincipalStore::new();
        #[cfg(feature = "rbac")]
        for p in &self.config.principals {
            principals.add_token(&p.name, &p.token, p.scopes.clone());
        }
        let resource_metadata_path = self
            .config
            .oauth
            .protected_resource
            .as_ref()
            .map(|_| "/.well-known/oauth-protected-resource".to_string());
        let auth_state = AuthState {
            vault: self.vault.clone(),
            enabled: true,
            // 服务器装配路径永不开启匿名；字段保留仅为内部鉴权层单测。
            allow_anonymous: false,
            #[cfg(feature = "rbac")]
            principals: Arc::new(principals),
            jwt: self.config.jwt.clone(),
            resource_metadata_path,
            observability: observability.clone(),
        };
        // 路径白名单始终包含配置的 MCP 端点与 OAuth 元数据端点（默认 /mcp 也自动适配自定义 path）。
        let mut whitelist_paths = self.config.access.whitelist_paths.clone();
        if !whitelist_paths.iter().any(|p| p == &self.config.bind_path) {
            whitelist_paths.push(self.config.bind_path.clone());
        }
        const OAUTH_METADATA_PATH: &str = "/.well-known/oauth-protected-resource";
        let has_oauth_metadata = self.config.oauth.protected_resource.is_some();
        if has_oauth_metadata && !whitelist_paths.iter().any(|p| p == OAUTH_METADATA_PATH) {
            whitelist_paths.push(OAUTH_METADATA_PATH.to_string());
        }
        let policy_state = AccessPolicy::new(AccessPolicyConfig {
            whitelist_paths,
            allowed_origins: self.config.access.allowed_origins.clone(),
            allowed_hosts,
        });
        let gate_state = self.gate.as_ref().clone();
        #[cfg(feature = "rate-limit")]
        let rate_limit_state = RateLimitState {
            limiter: RateLimiter::new(self.config.rate_limit.clone()),
            per_token: self.config.rate_limit_per_token,
            config: self.config.rate_limit.clone(),
            observability: observability.clone(),
        };

        // 层序（外 → 内）：[审计] → 访问策略（Host/路径/Origin）→ 鉴权 → [RBAC] → [限流] → 并发闸口 → rmcp 服务。
        // 可选治理层按 feature 启用；Host/Origin/路径校验先于鉴权，未通过者不消耗鉴权与并发配额。
        let mut app =
            Router::new()
                .fallback_service(service)
                .layer(middleware::from_fn_with_state(
                    gate_state,
                    concurrency_layer,
                ));
        #[cfg(feature = "rate-limit")]
        {
            app = app.layer(middleware::from_fn_with_state(
                rate_limit_state,
                rate_limit_layer,
            ));
        }
        #[cfg(feature = "rbac")]
        {
            app = app.layer(middleware::from_fn_with_state(
                observability.clone(),
                rbac_layer,
            ));
        }
        app = app
            .layer(middleware::from_fn_with_state(auth_state, auth_layer))
            .layer(middleware::from_fn_with_state(
                policy_state.clone(),
                policy_layer,
            ));
        #[cfg(feature = "audit")]
        {
            app = app.layer(middleware::from_fn_with_state(observability, audit_layer));
        }
        #[cfg(not(feature = "audit"))]
        let _ = observability;
        #[cfg(not(feature = "oauth"))]
        let _ = OAUTH_METADATA_PATH;
        // OAuth 受保护资源元数据（RFC 9728）：经过策略（Host/路径/Origin）与审计层，
        // 不经过鉴权 / RBAC / 限流 / 并发层。
        #[cfg(feature = "oauth")]
        let app = match &self.config.oauth.protected_resource {
            Some(pr) => {
                let metadata = Router::new()
                    .route(
                        OAUTH_METADATA_PATH,
                        get(oauth_protected_resource).with_state(OAuthMetadataState {
                            resource: pr.resource.clone(),
                            authorization_servers: pr.authorization_servers.clone(),
                            scopes_supported: pr.scopes_supported.clone(),
                        }),
                    )
                    .layer(middleware::from_fn_with_state(policy_state, policy_layer))
                    .layer(middleware::from_fn_with_state(
                        ObservabilityState {
                            #[cfg(feature = "metrics")]
                            metrics: self.metrics.clone(),
                            #[cfg(feature = "audit")]
                            audit: self.audit.clone(),
                        },
                        audit_layer,
                    ));
                app.merge(metadata)
            }
            None => app,
        };

        // 后台通知任务：注册表变更/资源更新 → 旧协议会话的 notifications。
        let notify_handler = self.handler.clone();
        let notify_task = tokio::spawn(async move { notify_handler.run_notifier().await });

        let (shutdown_tx, shutdown_rx) = tokio::sync::watch::channel(false);
        let mut tasks = Vec::with_capacity(bound.listeners.len());
        for (_, listener) in bound.listeners {
            let app = app.clone();
            let mut rx = shutdown_rx.clone();
            let tls = tls_acceptor.clone();
            #[cfg(feature = "tls")]
            let task = tokio::spawn(async move {
                let shutdown = async move {
                    while !*rx.borrow() {
                        if rx.changed().await.is_err() {
                            break;
                        }
                    }
                };
                match tls {
                    Some(acceptor) => {
                        let tls_listener = TlsListener::new(listener, acceptor);
                        let _ = axum::serve(tls_listener, app)
                            .with_graceful_shutdown(shutdown)
                            .await;
                    }
                    None => {
                        let _ = axum::serve(listener, app)
                            .with_graceful_shutdown(shutdown)
                            .await;
                    }
                }
            });
            #[cfg(not(feature = "tls"))]
            let task = tokio::spawn(async move {
                let _ = &tls;
                let shutdown = async move {
                    while !*rx.borrow() {
                        if rx.changed().await.is_err() {
                            break;
                        }
                    }
                };
                let _ = axum::serve(listener, app)
                    .with_graceful_shutdown(shutdown)
                    .await;
            });
            tasks.push(task);
        }

        self.handler.set_active(true);
        Ok(RunningServer {
            handler: self.handler.clone(),
            token: self.token.clone(),
            shutdown_tx: Some(shutdown_tx),
            tasks,
            notify_task: Some(notify_task),
        })
    }
}

/// 单个 TLS 连接握手超时；超时后丢弃该连接，避免慢握手长期占用额度。
#[cfg(feature = "tls")]
const TLS_HANDSHAKE_TIMEOUT: Duration = Duration::from_secs(10);
/// 每个 listener 同时在途的 TLS 握手上限；达到上限后暂缓 accept TCP（由内核 backlog 排队）。
#[cfg(feature = "tls")]
const MAX_PENDING_TLS_HANDSHAKES: usize = 64;

#[cfg(feature = "tls")]
type TlsReady = Result<
    (
        tokio_rustls::server::TlsStream<tokio::net::TcpStream>,
        std::net::SocketAddr,
    ),
    (),
>;

/// 基于 tokio-rustls 的 axum `Listener`：TCP 连接由独立任务并发完成 TLS 握手并带超时，
/// 握手失败（含客户端证书校验失败/超时）仅丢弃该连接；单连接慢握手不会阻塞 accept 循环。
#[cfg(feature = "tls")]
struct TlsListener {
    inner: tokio::net::TcpListener,
    acceptor: tokio_rustls::TlsAcceptor,
    ready_rx: tokio::sync::mpsc::Receiver<TlsReady>,
    ready_tx: tokio::sync::mpsc::Sender<TlsReady>,
    active: usize,
}

#[cfg(feature = "tls")]
impl TlsListener {
    fn new(inner: tokio::net::TcpListener, acceptor: tokio_rustls::TlsAcceptor) -> Self {
        let (ready_tx, ready_rx) =
            tokio::sync::mpsc::channel::<TlsReady>(MAX_PENDING_TLS_HANDSHAKES);
        Self {
            inner,
            acceptor,
            ready_rx,
            ready_tx,
            active: 0,
        }
    }
}

#[cfg(feature = "tls")]
impl axum::serve::Listener for TlsListener {
    type Io = tokio_rustls::server::TlsStream<tokio::net::TcpStream>;
    type Addr = std::net::SocketAddr;

    async fn accept(&mut self) -> (Self::Io, Self::Addr) {
        let TlsListener {
            inner,
            acceptor,
            ready_rx,
            ready_tx,
            active,
        } = self;
        loop {
            if *active < MAX_PENDING_TLS_HANDSHAKES {
                tokio::select! {
                    biased;
                    ready = ready_rx.recv() => {
                        if let Some(result) = ready {
                            *active = active.saturating_sub(1);
                            if let Ok((tls, addr)) = result {
                                return (tls, addr);
                            }
                        }
                        continue;
                    }
                    conn = tokio::net::TcpListener::accept(inner) => {
                        match conn {
                            Ok((stream, addr)) => {
                                *active += 1;
                                let acceptor = acceptor.clone();
                                let tx = ready_tx.clone();
                                tokio::spawn(async move {
                                    let result = match tokio::time::timeout(
                                        TLS_HANDSHAKE_TIMEOUT,
                                        acceptor.accept(stream),
                                    )
                                    .await
                                    {
                                        Ok(Ok(tls)) => Ok((tls, addr)),
                                        _ => Err(()),
                                    };
                                    // 通道容量与 active 上限一致，send 不会阻塞。
                                    let _ = tx.send(result).await;
                                });
                            }
                            Err(_) => continue,
                        }
                    }
                }
            } else {
                match ready_rx.recv().await {
                    Some(result) => {
                        *active = active.saturating_sub(1);
                        if let Ok((tls, addr)) = result {
                            return (tls, addr);
                        }
                    }
                    None => continue,
                }
            }
        }
    }

    fn local_addr(&self) -> std::io::Result<Self::Addr> {
        self.inner.local_addr()
    }
}

/// 运行中的 HTTP 服务句柄（支持多 listener 统一端口；仅 IPv4）。
pub struct RunningServer {
    handler: Arc<EgmHandler>,
    token: String,
    shutdown_tx: Option<tokio::sync::watch::Sender<bool>>,
    tasks: Vec<tokio::task::JoinHandle<()>>,
    notify_task: Option<tokio::task::JoinHandle<()>>,
}

impl RunningServer {
    /// 主监听地址（第一个绑定 IPv4，`host` 字符串）。
    pub fn addr(&self) -> String {
        self.handler.status_json()["addr"]
            .as_str()
            .unwrap_or_default()
            .to_string()
    }

    /// 统一实际监听端口（回读值）。
    pub fn port(&self) -> u16 {
        self.handler.status_json()["port"].as_u64().unwrap_or(0) as u16
    }

    /// 实际绑定的全部监听地址（`ip:port`，IPv4）。
    pub fn addrs(&self) -> Vec<String> {
        self.handler.status_json()["addrs"]
            .as_array()
            .map(|arr| {
                arr.iter()
                    .filter_map(|v| v.as_str().map(str::to_string))
                    .collect()
            })
            .unwrap_or_default()
    }

    /// 实际生效的 Bearer token（显式配置或自动生成；不写入 status JSON）。
    pub fn token(&self) -> &str {
        &self.token
    }

    /// 运行期共享注册表（动态工具管理入口）。
    pub fn registry(&self) -> Arc<SharedRegistry> {
        self.handler.registry()
    }

    /// 便捷入口：运行期插入或替换工具（保留旧 enabled；成功广播 Tools）。
    pub fn upsert_tool(&self, reg: ToolRegistration) -> anyhow::Result<ToolUpsertOutcome> {
        self.registry().upsert_tool(reg)
    }

    /// 便捷入口：卸载工具；返回是否确实移除。
    pub fn unregister_tool(&self, name: &str) -> bool {
        self.registry().unregister_tool(name)
    }

    /// 便捷入口：设置工具启用状态；返回工具是否存在。
    pub fn set_tool_enabled(&self, name: &str, enabled: bool) -> bool {
        self.registry().set_tool_enabled(name, enabled)
    }

    /// 状态快照 JSON。
    pub fn status_json(&self) -> Value {
        self.handler.status_json()
    }

    /// 运行指标 JSON（与 `status_json()["metrics"]` 同源；需 `metrics` feature）。
    #[cfg(feature = "metrics")]
    pub fn metrics_json(&self) -> Value {
        self.handler.metrics_json()
    }

    /// 最近 `limit` 条审计记录（按时间正序，旧→新；未启用审计时为空；需 `audit` feature）。
    #[cfg(feature = "audit")]
    pub fn audit_tail(&self, limit: usize) -> Vec<crate::host::AuditEntry> {
        self.handler.audit_tail(limit)
    }

    /// 手动广播资源更新事件（触发订阅者的 `notifications/resources/updated`）。
    pub fn notify_resource_updated(&self, uri: impl Into<String>) {
        self.handler.notify_resource_updated(uri);
    }

    /// 优雅关闭：通知全部 listener 停止接收、关闭任务管理器并等待端口释放。
    pub async fn shutdown(&mut self) {
        if let Some(tx) = self.shutdown_tx.take() {
            let _ = tx.send(true);
        }
        if let Some(task) = self.notify_task.take() {
            task.abort();
        }
        self.handler.set_active(false);
        self.handler.shutdown();
        for task in self.tasks.drain(..) {
            let _ = task.await;
        }
    }

    /// 阻塞等待服务结束（旧版 `serve_http` 内部使用）。
    pub async fn wait(self) {
        let RunningServer {
            mut tasks,
            shutdown_tx,
            handler,
            notify_task,
            ..
        } = self;
        // 丢弃 watch 发送端 → 所有 listener 的 graceful shutdown 触发。
        drop(shutdown_tx);
        if let Some(task) = notify_task {
            task.abort();
        }
        handler.set_active(false);
        handler.shutdown();
        for task in tasks.drain(..) {
            let _ = task.await;
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn bind_addr_parses_host_port_and_rejects_ipv6() {
        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addr("127.0.0.1:0");
        assert_eq!(b.config.bind_port, 0);
        assert_eq!(b.config.network.addresses, vec!["127.0.0.1".to_string()]);

        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addr("localhost:7310");
        assert_eq!(b.config.bind_port, 7310);
        assert_eq!(b.config.network.addresses, vec!["127.0.0.1".to_string()]);

        // 方括号 / 裸 IPv6 不得解析成有效绑定：保留原值、port=0，启动校验拒绝。
        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addr("[::1]:8080");
        assert_eq!(b.config.bind_port, 0);
        assert_eq!(b.config.network.addresses, vec!["[::1]:8080".to_string()]);
        assert!(b.build().config.resolve_listen_ips().is_err());
        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addr("::1");
        assert_eq!(b.config.bind_port, 0);
        assert_eq!(b.config.network.addresses, vec!["::1".to_string()]);
        assert!(b.build().config.resolve_listen_ips().is_err());
    }

    #[test]
    fn bind_addr_invalid_keeps_host_port_zero() {
        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addr("bad:port:80");
        assert_eq!(b.config.bind_port, 0);

        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addr("127.0.0.1:abc");
        assert_eq!(b.config.bind_port, 0);
        assert_eq!(b.config.network.addresses, vec!["127.0.0.1".to_string()]);
    }

    #[test]
    fn bind_addr_derives_address_list_and_wildcard_is_rejected() {
        // 默认 = 仅 127.0.0.1（不存在 All 模式）。
        let b = EgmServerBuilder::new("t", "0.9.0", "d");
        assert_eq!(b.config.network.addresses, vec!["127.0.0.1".to_string()]);

        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addr("192.168.1.5:7310");
        assert_eq!(b.config.network.addresses, vec!["192.168.1.5".to_string()]);
        assert_eq!(b.config.bind_port, 7310);

        // bind_addr("0.0.0.0") 在启动校验阶段报错。
        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addr("0.0.0.0:7310");
        assert_eq!(b.config.network.addresses, vec!["0.0.0.0".to_string()]);
        let err = b
            .build()
            .config
            .resolve_listen_ips()
            .unwrap_err()
            .to_string();
        assert!(err.contains("0.0.0.0"), "err={err}");
        assert!(err.contains("0.0.0.0") || err.contains("bind"), "err={err}");
    }

    #[test]
    fn bind_addresses_supports_multiple_dedup_and_rejects_invalid() {
        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addresses([
            "127.0.0.1",
            "192.168.1.5",
            "127.0.0.1",
        ]);
        assert_eq!(
            b.config.resolve_listen_ips().unwrap(),
            vec![
                std::net::Ipv4Addr::LOCALHOST,
                std::net::Ipv4Addr::new(192, 168, 1, 5)
            ]
        );
        for bad in [
            "0.0.0.0",
            "::1",
            "[::1]",
            "localhost",
            "169.254.1.1",
            "224.0.0.1",
            "255.255.255.255",
        ] {
            let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addresses([bad]);
            assert!(b.config.resolve_listen_ips().is_err(), "应拒绝 {bad}");
        }
        let b = EgmServerBuilder::new("t", "0.9.0", "d").bind_addresses(Vec::<String>::new());
        assert!(b.config.resolve_listen_ips().unwrap().is_empty());
        assert!(b.config.validate().is_ok());
        assert!(b.build().status_json()["running"] == false);
    }

    /// 最小 HTTP/1.1 POST 探针（仅测试用）：返回完整响应文本。
    fn http_post(connect: &str, host: &str, path: &str, token: Option<&str>) -> String {
        use std::io::{Read, Write};
        let body = r#"{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"t","version":"0"}}}"#;
        let mut req = format!(
            "POST {path} HTTP/1.1\r\nHost: {host}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nConnection: close\r\n"
        );
        if let Some(t) = token {
            req.push_str(&format!("Authorization: Bearer {t}\r\n"));
        }
        req.push_str(&format!("Content-Length: {}\r\n\r\n{}", body.len(), body));
        let mut stream = std::net::TcpStream::connect(connect).expect("connect");
        stream
            .set_read_timeout(Some(std::time::Duration::from_secs(5)))
            .unwrap();
        stream.write_all(req.as_bytes()).unwrap();
        let mut resp = String::new();
        let _ = stream.read_to_string(&mut resp);
        resp
    }

    fn status_line(resp: &str) -> &str {
        resp.lines().next().unwrap_or_default()
    }

    fn header_value(resp: &str, name: &str) -> Option<String> {
        let head = resp.split("\r\n\r\n").next().unwrap_or(resp);
        head.lines().skip(1).find_map(|line| {
            let (k, v) = line.split_once(':')?;
            if k.trim().eq_ignore_ascii_case(name) {
                Some(v.trim().to_string())
            } else {
                None
            }
        })
    }

    /// 原生 HTTP/1.1 交换（测试用）：支持自定义附加头，读取完整响应（SSE 到 EOF）。
    fn http_exchange(
        connect: &str,
        host: &str,
        path: &str,
        token: Option<&str>,
        extra_headers: &[(&str, &str)],
        body: &str,
    ) -> String {
        use std::io::{Read, Write};
        let mut req = format!(
            "POST {path} HTTP/1.1\r\nHost: {host}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nConnection: close\r\n"
        );
        if let Some(t) = token {
            req.push_str(&format!("Authorization: Bearer {t}\r\n"));
        }
        for (k, v) in extra_headers {
            req.push_str(&format!("{k}: {v}\r\n"));
        }
        req.push_str(&format!("Content-Length: {}\r\n\r\n{}", body.len(), body));
        let mut stream = std::net::TcpStream::connect(connect).expect("connect");
        stream
            .set_read_timeout(Some(std::time::Duration::from_secs(8)))
            .unwrap();
        stream.write_all(req.as_bytes()).unwrap();
        let mut resp = String::new();
        let _ = stream.read_to_string(&mut resp);
        resp
    }

    #[tokio::test(flavor = "multi_thread", worker_threads = 2)]
    async fn start_http_default_binds_only_loopback_and_enforces_token_and_host() {
        let server = EgmServerBuilder::new("t", "0.9.0", "d")
            .bearer_token("test-token")
            .build();
        let mut running = server.start_http().await.unwrap();
        let port = running.port();
        assert_ne!(port, 0);
        assert_eq!(running.addr(), "127.0.0.1");
        let addrs = running.addrs();
        assert_eq!(addrs, vec![format!("127.0.0.1:{port}")], "addrs={addrs:?}");
        assert!(
            addrs
                .iter()
                .all(|a| !a.contains('[') && !a.contains("::") && !a.contains("0.0.0.0")),
            "addrs={addrs:?}"
        );
        let status = running.status_json();
        assert!(
            status.get("mode").is_none(),
            "status 不应再输出 mode: {status}"
        );
        assert!(!status.to_string().contains("0.0.0.0"), "status={status}");
        assert_eq!(status["path"], "/mcp");
        assert_eq!(status["addrs"][0], format!("127.0.0.1:{port}"));

        // 带 token + 正确 Host → 200
        let ok = http_post(
            &format!("127.0.0.1:{port}"),
            &format!("127.0.0.1:{port}"),
            "/mcp",
            Some("test-token"),
        );
        assert!(status_line(&ok).contains(" 200"), "请求失败: {ok}");
        // 绑定含 127.0.0.1 → localhost Host 允许
        let localhost_ok = http_post(
            &format!("127.0.0.1:{port}"),
            &format!("localhost:{port}"),
            "/mcp",
            Some("test-token"),
        );
        assert!(
            status_line(&localhost_ok).contains(" 200"),
            "localhost Host 应允许: {localhost_ok}"
        );
        // 缺 token → 401
        let no_auth = http_post(
            &format!("127.0.0.1:{port}"),
            &format!("127.0.0.1:{port}"),
            "/mcp",
            None,
        );
        assert!(
            status_line(&no_auth).contains(" 401"),
            "未返回 401: {no_auth}"
        );
        // 错误 token → 401
        let bad_auth = http_post(
            &format!("127.0.0.1:{port}"),
            &format!("127.0.0.1:{port}"),
            "/mcp",
            Some("wrong"),
        );
        assert!(
            status_line(&bad_auth).contains(" 401"),
            "错 token 未 401: {bad_auth}"
        );
        // 伪造 Host（DNS rebinding 场景）→ 403
        let bad_host = http_post(
            &format!("127.0.0.1:{port}"),
            "evil.example",
            "/mcp",
            Some("test-token"),
        );
        assert!(
            status_line(&bad_host).contains(" 403"),
            "坏 Host 未 403: {bad_host}"
        );
        // Host 校验先于鉴权：无 token + 坏 Host 也应是 403 而非 401
        let bad_host_no_auth =
            http_post(&format!("127.0.0.1:{port}"), "evil.example", "/mcp", None);
        assert!(
            status_line(&bad_host_no_auth).contains(" 403"),
            "坏 Host 无 token 未 403: {bad_host_no_auth}"
        );

        running.shutdown().await;
        // 关闭后端口释放
        assert!(std::net::TcpListener::bind(("127.0.0.1", port)).is_ok());
    }

    #[tokio::test(flavor = "multi_thread", worker_threads = 2)]
    async fn start_http_multiple_concrete_ips_dedup_status_and_host_whitelist() {
        let server = EgmServerBuilder::new("t", "0.9.0", "d")
            .bearer_token("test-token")
            .bind_addresses(["127.0.0.1", "127.0.0.2", "127.0.0.1"])
            .build();
        let mut running = server.start_http().await.unwrap();
        let port = running.port();
        let addrs = running.addrs();
        assert_eq!(
            addrs,
            vec![format!("127.0.0.1:{port}"), format!("127.0.0.2:{port}")],
            "addrs={addrs:?}"
        );
        assert!(addrs.iter().all(|a| a.ends_with(&format!(":{port}"))));
        assert!(addrs.iter().all(|a| !a.contains('[') && !a.contains("::")));
        // status：无 mode，addr 为首个地址，addrs 全为具体 ip:port，绝不出现 0.0.0.0。
        let status = running.status_json();
        assert!(status.get("mode").is_none(), "status={status}");
        assert_eq!(status["addr"], "127.0.0.1");
        assert_eq!(status["addrs"][0], format!("127.0.0.1:{port}"));
        assert_eq!(status["addrs"][1], format!("127.0.0.2:{port}"));
        assert!(!status.to_string().contains("0.0.0.0"), "status={status}");
        // 两个具体地址均可访问，Host 白名单按实际绑定 IP 推导（含 localhost，因绑定了 127.0.0.1）。
        for ip in ["127.0.0.1", "127.0.0.2"] {
            let ok = http_post(
                &format!("{ip}:{port}"),
                &format!("{ip}:{port}"),
                "/mcp",
                Some("test-token"),
            );
            assert!(status_line(&ok).contains(" 200"), "{ip} 请求失败: {ok}");
        }
        let localhost_ok = http_post(
            &format!("127.0.0.1:{port}"),
            &format!("localhost:{port}"),
            "/mcp",
            Some("test-token"),
        );
        assert!(
            status_line(&localhost_ok).contains(" 200"),
            "含 127.0.0.1 时 localhost 应放行: {localhost_ok}"
        );
        // 未绑定的 127.0.0.3 端口未开。
        assert!(std::net::TcpStream::connect(("127.0.0.3", port)).is_err());
        // 非绑定地址的 Host 仍被拒绝。
        let bad_host = http_post(
            &format!("127.0.0.1:{port}"),
            &format!("127.0.0.3:{port}"),
            "/mcp",
            Some("test-token"),
        );
        assert!(
            status_line(&bad_host).contains(" 403"),
            "未绑定 IP 的 Host 应 403: {bad_host}"
        );
        running.shutdown().await;
    }

    #[tokio::test(flavor = "multi_thread", worker_threads = 2)]
    async fn start_http_concrete_ip_only_does_not_open_loopback_or_allow_localhost() {
        let server = EgmServerBuilder::new("t", "0.9.0", "d")
            .bearer_token("test-token")
            .bind_addresses(["127.0.0.2", "127.0.0.2"])
            .build();
        let mut running = server.start_http().await.unwrap();
        let port = running.port();
        let addrs = running.addrs();
        // 只绑定勾选地址并去重；不自动叠加 127.0.0.1。
        assert_eq!(addrs, vec![format!("127.0.0.2:{port}")], "addrs={addrs:?}");
        let ok = http_post(
            &format!("127.0.0.2:{port}"),
            &format!("127.0.0.2:{port}"),
            "/mcp",
            Some("test-token"),
        );
        assert!(status_line(&ok).contains(" 200"), "选中 IP 请求失败: {ok}");
        assert!(
            std::net::TcpStream::connect(("127.0.0.1", port)).is_err(),
            "未列出的 127.0.0.1 不应自动监听"
        );
        // 绑定地址只有 127.0.0.2 时，localhost 不在 Host 白名单。
        let bad_localhost = http_post(
            &format!("127.0.0.2:{port}"),
            &format!("localhost:{port}"),
            "/mcp",
            Some("test-token"),
        );
        assert!(
            status_line(&bad_localhost).contains(" 403"),
            "只绑 127.0.0.2 时 localhost Host 应 403: {bad_localhost}"
        );
        running.shutdown().await;
    }

    #[tokio::test]
    async fn start_http_rejects_anonymous_or_disabled_auth() {
        let server = EgmServerBuilder::from_config_json(r#"{"auth":{"enabled":false}}"#)
            .unwrap()
            .build();
        let err = server
            .start_http()
            .await
            .err()
            .expect("应拒绝 enabled=false");
        assert!(err.to_string().contains("anonymous"), "err={err}");

        let server = EgmServerBuilder::from_config_json(r#"{"auth":{"allowAnonymous":true}}"#)
            .unwrap()
            .build();
        let err = server
            .start_http()
            .await
            .err()
            .expect("应拒绝 allowAnonymous=true");
        assert!(err.to_string().contains("anonymous"), "err={err}");
    }

    #[tokio::test(flavor = "multi_thread", worker_threads = 2)]
    async fn start_http_auto_generates_token_when_missing_or_blank() {
        for blank in [None, Some("   ")] {
            let mut builder = EgmServerBuilder::new("t", "0.9.0", "d");
            if let Some(t) = blank {
                builder = builder.bearer_token(t);
            }
            let server = builder.build();
            let token = server.token().to_string();
            assert!(token.starts_with("egm_"), "token={token}");
            assert!(token.len() > 40);
            let mut running = server.start_http().await.unwrap();
            let port = running.port();
            assert_eq!(running.token(), token);
            // status JSON 不回显 token
            let status = running.status_json().to_string();
            assert!(!status.contains(&token), "status 不应包含明文 token");
            let no_auth = http_post(
                &format!("127.0.0.1:{port}"),
                &format!("127.0.0.1:{port}"),
                "/mcp",
                None,
            );
            assert!(
                status_line(&no_auth).contains(" 401"),
                "缺 token 应 401: {no_auth}"
            );
            let ok = http_post(
                &format!("127.0.0.1:{port}"),
                &format!("127.0.0.1:{port}"),
                "/mcp",
                Some(&token),
            );
            assert!(
                status_line(&ok).contains(" 200"),
                "自动 token 应可鉴权: {ok}"
            );
            running.shutdown().await;
        }
    }

    #[tokio::test]
    async fn start_http_rejects_wildcard_invalid_and_accepts_empty_addresses() {
        // 0.0.0.0 明确报错。
        let server = EgmServerBuilder::new("t", "0.9.0", "d")
            .bearer_token("t")
            .bind_addresses(["0.0.0.0"])
            .build();
        let err = server.start_http().await.err().expect("应拒绝 0.0.0.0");
        assert!(err.to_string().contains("0.0.0.0"), "err={err}");

        // bind_addr("0.0.0.0") 同样在启动校验阶段明确报错。
        let server = EgmServerBuilder::new("t", "0.9.0", "d")
            .bearer_token("t")
            .bind_addr("0.0.0.0:7310")
            .build();
        let err = server.start_http().await.err().expect("应拒绝 0.0.0.0");
        assert!(err.to_string().contains("0.0.0.0"), "err={err}");

        // 空列表合法：不监听、保持停止、不报错、不退化为仅回环。
        let server = EgmServerBuilder::new("t", "0.9.0", "d")
            .bearer_token("t")
            .bind_addresses(Vec::<String>::new())
            .build();
        let mut stopped = server.start_http().await.expect("空列表启动不应报错");
        let status = stopped.status_json();
        assert_eq!(status["status"], "stopped");
        assert_eq!(status["running"], false);
        assert_eq!(status["addrs"], serde_json::json!([]));
        assert_eq!(status["port"], 0);
        assert_eq!(stopped.port(), 0);
        assert!(stopped.addrs().is_empty());
        stopped.shutdown().await;

        let server = EgmServerBuilder::new("t", "0.9.0", "d")
            .bearer_token("t")
            .bind_addresses(["192.0.2.1"])
            .build();
        let err = server.start_http().await.err().expect("应拒绝非本机 IP");
        assert!(err.to_string().contains("192.0.2.1"), "err={err}");

        // IPv6（裸写 / 方括号 / 链路本地）在启动校验阶段拒绝，错误信息指明需 IPv4。
        for bad in ["::1", "[::1]", "fe80::1", "2001:db8::1"] {
            let server = EgmServerBuilder::new("t", "0.9.0", "d")
                .bearer_token("t")
                .bind_addresses([bad])
                .build();
            let err = server.start_http().await.err().expect("应拒绝 {bad}");
            assert!(err.to_string().contains("IPv4"), "err={err}");
        }
    }

    #[test]
    fn bind_addr_does_not_override_explicit_addresses() {
        // bind_addresses 后再 bind_addr：显式地址列表保持，仅更新端口。
        let b = EgmServerBuilder::new("t", "0.9.0", "d")
            .bind_addresses(["127.0.0.1", "127.0.0.2"])
            .bind_addr("192.168.1.5:7310");
        assert_eq!(
            b.config.network.addresses,
            vec!["127.0.0.1".to_string(), "127.0.0.2".to_string()]
        );
        assert_eq!(b.config.bind_port, 7310);

        // bind_addr 后再显式 bind_addresses：以显式配置为准。
        let b = EgmServerBuilder::new("t", "0.9.0", "d")
            .bind_addr("192.168.1.5:7310")
            .bind_addresses(["127.0.0.1", "192.168.1.5"]);
        assert_eq!(
            b.config.network.addresses,
            vec!["127.0.0.1".to_string(), "192.168.1.5".to_string()]
        );

        // JSON 已含 network：bind_addr 不覆盖。
        let b = EgmServerBuilder::from_config_json(
            r#"{"network":{"addresses":["127.0.0.2"]},"bind":{"port":7310}}"#,
        )
        .unwrap()
        .bind_addr("192.168.1.5:7310");
        assert_eq!(b.config.network.addresses, vec!["127.0.0.2".to_string()]);

        // JSON 不含 network：保持旧版 bind.address 兼容推导。
        let b =
            EgmServerBuilder::from_config_json(r#"{"bind":{"address":"127.0.0.1","port":7310}}"#)
                .unwrap()
                .bind_addr("192.168.1.5:7310");
        assert_eq!(b.config.network.addresses, vec!["192.168.1.5".to_string()]);
    }

    #[test]
    fn from_config_json_rejects_all_mode_and_wildcard() {
        for json in [
            r#"{"network":{"mode":"all"}}"#,
            r#"{"network":{"mode":"selected","selectedIps":["127.0.0.1"]}}"#,
            r#"{"network":{"addresses":["0.0.0.0"]}}"#,
            r#"{"bind":{"address":"0.0.0.0"}}"#,
        ] {
            let err = EgmServerBuilder::from_config_json(json)
                .err()
                .unwrap_or_else(|| panic!("应拒绝 {json}"))
                .to_string();
            assert!(
                err.contains("0.0.0.0")
                    || err.contains("not allowed")
                    || err.contains("unsupported")
                    || err.contains("not supported"),
                "json={json} err={err}"
            );
        }
    }

    #[tokio::test(flavor = "multi_thread", worker_threads = 2)]
    async fn status_json_field_contract_and_bearer_case_insensitive_and_origin_reject() {
        let server = EgmServerBuilder::from_config_json(
            r#"{"server":{"name":"t","version":"0.9.0","instructions":"d"},"access":{"allowedOrigins":["https://ok.example"]}}"#,
        )
        .unwrap()
        .bearer_token("test-token")
        .build();
        let mut running = server.start_http().await.unwrap();
        let port = running.port();
        let status = running.status_json();
        assert_eq!(status["status"], "running");
        assert_eq!(status["running"], true);
        assert!(status.get("endpoint").is_none(), "status={status}");
        assert!(
            status.get("mode").is_none(),
            "status 不应再输出 mode: {status}"
        );
        assert_eq!(status["name"], "t");
        assert_eq!(status["version"], "0.9.0");
        assert_eq!(status["transport"], "streamable-http");
        assert_eq!(status["addr"], "127.0.0.1");
        assert_eq!(status["port"], port);
        assert_eq!(status["path"], "/mcp");
        assert_eq!(status["addrs"][0], format!("127.0.0.1:{port}"));
        assert!(!status.to_string().contains("0.0.0.0"), "status={status}");
        assert!(status["tools"].is_array());
        assert!(status["concurrentRequests"].is_u64());
        assert!(status.get("token").is_none());

        let connect = format!("127.0.0.1:{port}");
        let host = connect.clone();
        let body = r#"{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"t","version":"0"}}}"#;
        // RFC 6750：scheme 大小写不敏感 + 额外空白可接受。
        for auth in [
            "bearer test-token",
            "BEARER   test-token",
            "Bearer\ttest-token",
        ] {
            let resp = http_exchange(
                &connect,
                &host,
                "/mcp",
                None,
                &[("Authorization", auth)],
                body,
            );
            assert!(
                status_line(&resp).contains(" 200"),
                "auth={auth:?} 应通过: {resp}"
            );
        }
        // 显式 allowedOrigins 白名单：不在白名单的 Origin 403，白名单内 Origin 放行。
        let bad_origin = http_exchange(
            &connect,
            &host,
            "/mcp",
            Some("test-token"),
            &[("Origin", "https://evil.example")],
            body,
        );
        assert!(
            status_line(&bad_origin).contains(" 403"),
            "坏 Origin 应 403: {bad_origin}"
        );
        let ok_origin = http_exchange(
            &connect,
            &host,
            "/mcp",
            Some("test-token"),
            &[("Origin", "https://ok.example")],
            body,
        );
        assert!(
            status_line(&ok_origin).contains(" 200"),
            "白名单 Origin 应 200: {ok_origin}"
        );
        // 缺 Origin 的非浏览器请求不受影响。
        running.shutdown().await;
    }

    #[tokio::test(flavor = "multi_thread", worker_threads = 2)]
    async fn concurrency_gate_holds_permit_through_slow_tool_execution() {
        use crate::registry::ToolHandler;
        use rmcp::model::CallToolResult;
        use std::sync::Arc as StdArc;
        #[cfg(feature = "tls")]
        use std::time::Duration;

        let started = StdArc::new(tokio::sync::Notify::new());
        let release = StdArc::new(tokio::sync::Notify::new());
        let started_h = started.clone();
        let release_h = release.clone();
        let handler: ToolHandler = Arc::new(move |_args: Value| {
            let started = started_h.clone();
            let release = release_h.clone();
            Box::pin(async move {
                started.notify_one();
                release.notified().await;
                Ok(CallToolResult::structured(
                    serde_json::json!({"slow": true}),
                ))
            })
        });
        let mut builder = EgmServerBuilder::from_config_json(r#"{"session":{"maxConcurrent":1}}"#)
            .unwrap()
            .bearer_token("test-token");
        builder
            .register_tool(ToolRegistration {
                name: "slow_tool".into(),
                title: None,
                description: "slow".into(),
                input_schema: serde_json::json!({"type": "object"}),
                output_schema: None,
                annotations: None,
                meta: None,
                context_handler: None,
                handler,
            })
            .unwrap();
        let server = builder.build();
        let mut running = server.start_http().await.unwrap();
        let port = running.port();
        let connect = format!("127.0.0.1:{port}");
        let host = connect.clone();
        let init_body = r#"{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"t","version":"0"}}}"#;
        let init = http_exchange(&connect, &host, "/mcp", Some("test-token"), &[], init_body);
        assert!(
            status_line(&init).contains(" 200"),
            "initialize 失败: {init}"
        );
        let sid = header_value(&init, "mcp-session-id").expect("initialize 响应缺 Mcp-Session-Id");
        assert_eq!(
            running.status_json()["concurrentRequests"].as_u64(),
            Some(0)
        );

        let call_body = r#"{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"slow_tool","arguments":{}}}"#;
        let (tx, rx) = std::sync::mpsc::channel();
        let connect_t = connect.clone();
        let host_t = host.clone();
        let sid_t = sid.clone();
        let call_thread = std::thread::spawn(move || {
            let resp = http_exchange(
                &connect_t,
                &host_t,
                "/mcp",
                Some("test-token"),
                &[("Mcp-Session-Id", &sid_t)],
                call_body,
            );
            let _ = tx.send(resp);
        });

        // 慢工具已进入执行期：许可必须仍被持有，concurrentRequests=1。
        tokio::time::timeout(Duration::from_secs(5), started.notified())
            .await
            .expect("slow_tool 未在 5s 内开始执行");
        for _ in 0..50 {
            if running.status_json()["concurrentRequests"].as_u64() == Some(1) {
                break;
            }
            tokio::time::sleep(Duration::from_millis(20)).await;
        }
        assert_eq!(
            running.status_json()["concurrentRequests"].as_u64(),
            Some(1),
            "工具执行期并发计数应为 1: {}",
            running.status_json()
        );

        // 慢工具执行期间第二请求必须被并发闸口拒绝（503 max_concurrent_reached）。
        let blocked = http_exchange(
            &connect,
            &host,
            "/mcp",
            Some("test-token"),
            &[("Mcp-Session-Id", &sid)],
            init_body,
        );
        assert!(
            status_line(&blocked).contains(" 503"),
            "并发超限应 503: {blocked}"
        );
        assert!(
            blocked.contains("max_concurrent_reached"),
            "应携带 max_concurrent_reached: {blocked}"
        );
        assert_eq!(
            running.status_json()["concurrentRequests"].as_u64(),
            Some(1)
        );

        // 释放慢工具：响应体消费完成、连接关闭后许可释放，计数归 0。
        release.notify_one();
        let slow_resp = rx
            .recv_timeout(Duration::from_secs(8))
            .expect("slow_tool 响应未返回");
        assert!(
            status_line(&slow_resp).contains(" 200"),
            "slow_tool 响应异常: {slow_resp}"
        );
        call_thread.join().unwrap();
        let mut released = false;
        for _ in 0..100 {
            if running.status_json()["concurrentRequests"].as_u64() == Some(0) {
                released = true;
                break;
            }
            tokio::time::sleep(Duration::from_millis(20)).await;
        }
        assert!(
            released,
            "工具完成/响应体关闭后并发计数应归 0: {}",
            running.status_json()
        );
        running.shutdown().await;
    }

    #[tokio::test]
    async fn start_http_partial_bind_failure_releases_prior_listener() {
        // 占用 127.0.0.2 的某端口，再让服务器同时绑定 127.0.0.1 + 127.0.0.2：
        // 第一个监听绑定成功、第二个失败时必须回滚已绑定监听（127.0.0.1 端口不可连接）且不置 active。
        // 占满 127.0.0.2 上连续 5 个端口（start_http 默认端口重试窗口），确保第二个地址必然失败。
        let mut occupied = Vec::new();
        let mut port = 0u16;
        for _ in 0..200 {
            let base = std::net::TcpListener::bind("127.0.0.2:0").unwrap();
            let p = base.local_addr().unwrap().port();
            if p > 65530 {
                continue;
            }
            occupied.push(base);
            let mut ok = true;
            for off in 1..5u16 {
                match std::net::TcpListener::bind(("127.0.0.2", p + off)) {
                    Ok(l) => occupied.push(l),
                    Err(_) => {
                        ok = false;
                        break;
                    }
                }
            }
            if ok {
                port = p;
                break;
            }
            occupied.clear();
        }
        assert!(port != 0, "未能找到连续 5 个可占用端口");
        let server = EgmServerBuilder::new("t", "0.9.0", "d")
            .bearer_token("t")
            .bind_addresses(["127.0.0.1", "127.0.0.2"])
            .bind_addr(format!("127.0.0.1:{port}"))
            .build();
        let err = server
            .start_http()
            .await
            .err()
            .expect("第二个地址被占用时应失败");
        assert!(err.to_string().contains("127.0.0.2"), "err={err}");
        // 127.0.0.1 上不应残留监听（已绑定监听随错误全部回滚）。
        for off in 0..5u16 {
            assert!(
                std::net::TcpStream::connect(("127.0.0.1", port + off)).is_err(),
                "回滚后 127.0.0.1:{} 不应仍有监听",
                port + off
            );
        }
        drop(occupied);
    }
}
