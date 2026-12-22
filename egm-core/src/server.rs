//! EGM 服务器装配：构造器、动态登记、HTTP/stdio 启动与运行句柄。
//!
//! 公共生命周期（SPEC §14）：
//! 1. 构造器登记工具/资源/提示/补全；
//! 2. `start_http` 或 `serve_stdio` 装配传输；
//! 3. 运行期回调线程安全；
//! 4. `shutdown` 优雅关闭并释放端口。

use std::sync::Arc;

use axum::middleware;
use axum::Router;
use rmcp::transport::streamable_http_server::session::local::LocalSessionManager;
use rmcp::transport::streamable_http_server::StreamableHttpServerConfig;
use rmcp::transport::StreamableHttpService;
use rmcp::ServiceExt;
use serde_json::Value;

use crate::audit::AuditLog;
use crate::config::{EgmConfig, EgmServerConfig};
use crate::handler::EgmHandler;
use crate::host::{AccessPolicy, AccessPolicyConfig, ConcurrencyGate, TokenVault};
use crate::layers::{AuthState, concurrency_layer, policy_layer, auth_layer};
use crate::registry::{
    CompletionRegistration, PromptRegistration, ResourceRegistration, SharedRegistry,
    ResourceTemplateRegistration, ToolRegistration,
};

/// EGM 服务器构造器。
#[derive(Default)]
pub struct EgmServerBuilder {
    config: EgmConfig,
    registry: SharedRegistry,
}

/// 将 `host:port` 拆成 `(host, port)`；裸 IPv6（多冒号）或无方括号主机不拆，返回 `None`。
fn split_host_port(addr: &str) -> Option<(String, String)> {
    let addr = addr.trim();
    if let Some(close) = addr.find(']') {
        // 形如 `[host]:port` 或 `[host]`。
        if addr.starts_with('[') {
            let host = addr[1..close].to_string();
            let rest = &addr[close + 1..];
            if rest.is_empty() {
                return Some((host, "0".to_string()));
            } else if let Some(port) = rest.strip_prefix(':') {
                return Some((host, port.to_string()));
            }
        }
        return None;
    }
    // 无方括号：仅当恰好一个冒号时按 host:port 拆；多冒号（裸 IPv6）不拆。
    if addr.matches(':').count() == 1 {
        let (host, port) = addr.rsplit_once(':')?;
        Some((host.to_string(), port.to_string()))
    } else {
        None
    }
}

impl EgmServerBuilder {
    /// 以名称/版本/说明起步；`description` 写入服务说明（`instructions`）。
    pub fn new(name: impl Into<String>, version: impl Into<String>, description: impl Into<String>) -> Self {
        let description = description.into();
        Self {
            config: EgmConfig {
                name: name.into(),
                version: version.into(),
                instructions: Some(description),
                ..EgmConfig::default()
            },
            registry: SharedRegistry::new(),
        }
    }

    /// 设置 Bearer token（启用 HTTP 鉴权）。
    pub fn bearer_token(mut self, token: impl Into<String>) -> Self {
        self.config.auth.token = Some(token.into());
        self.config.auth.enabled = true;
        self
    }

    /// 设置 HTTP 绑定地址（`host:port`，支持 `[::1]:7310` 形式的 IPv6）。
    /// 无法解析时保留 host 原值、port=0，不对裸 IPv6 / `[::1]` 误拆端口。
    pub fn bind_addr(mut self, addr: impl Into<String>) -> Self {
        let addr = addr.into();
        // 优先按完整 SocketAddr 解析（兼容带方括号的 IPv6 与标准 host:port）。
        if let Ok(sa) = addr.parse::<std::net::SocketAddr>() {
            self.config.bind_address = sa.ip().to_string();
            self.config.bind_port = sa.port();
        } else if let Some((host, port)) = split_host_port(&addr) {
            self.config.bind_address = host;
            self.config.bind_port = port.parse().unwrap_or(0);
        } else {
            self.config.bind_address = addr;
            self.config.bind_port = 0;
        }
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
        Ok(Self { config, registry: SharedRegistry::new() })
    }

    /// 动态登记一个工具。
    pub fn register_tool(&mut self, reg: ToolRegistration) -> anyhow::Result<()> {
        self.registry.register_tool(reg)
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
    handler: Arc<EgmHandler>,
}

impl EgmServer {
    /// 从全量配置构造服务器（内部使用）。
    fn from_config_inner(config: EgmConfig, registry: SharedRegistry) -> Self {
        let audit = AuditLog::with_enabled(
            config.audit.ring_size,
            config.audit.persist_path.clone(),
            config.audit.enabled,
        );
        let vault = match &config.auth.token {
            Some(token) if config.auth.token_ttl_ms.is_none() => TokenVault::from_static(token.clone()),
            _ => TokenVault::new(config.auth.token_ttl_ms, config.auth.grace_period_ms),
        };
        let gate = Arc::new(ConcurrencyGate::new(config.session.max_concurrent));
        let registry = Arc::new(registry);
        let handler = Arc::new(EgmHandler::new(
            Arc::new(config.clone()),
            registry.clone(),
            audit.clone(),
            gate.clone(),
        ));
        Self {
            config: Arc::new(config),
            registry,
            vault: Arc::new(vault),
            gate,
            handler,
        }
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

    /// 处理器句柄（供 JNI / 测试读取状态与审计）。
    pub fn handler(&self) -> Arc<EgmHandler> {
        self.handler.clone()
    }

    /// 注册表句柄（运行期动态登记）。
    pub fn registry(&self) -> Arc<SharedRegistry> {
        self.registry.clone()
    }

    /// 状态快照 JSON（addr/port 为实际回读值）。
    pub fn status_json(&self) -> Value {
        self.handler.status_json()
    }

    /// 以 stdio 传输运行，直到关闭。
    pub async fn serve_stdio(self) -> anyhow::Result<()> {
        let peer = self.handler.serve(rmcp::transport::stdio()).await?;
        peer.waiting().await?;
        Ok(())
    }

    /// 兼容旧版：以 HTTP 传输运行，直到关闭。
    pub async fn serve_http(self) -> anyhow::Result<()> {
        let running = self.start_http().await?;
        running.wait().await;
        Ok(())
    }

    /// 启动 HTTP 服务并返回运行句柄（端口 `0` 由系统分配并回读）。
    pub async fn start_http(self) -> anyhow::Result<RunningServer> {
        let (listener, addr) = crate::host::bind_http_listener(
            &self.config.bind_address,
            self.config.bind_port,
            5,
        )
        .await?;
        self.handler.set_actual_addr(addr);

        let session_manager = Arc::new(LocalSessionManager::default());
        let config = StreamableHttpServerConfig::default()
            .with_allowed_origins(self.config.access.allowed_origins.clone());
        let handler = self.handler.clone();
        let service = StreamableHttpService::new(
            move || Ok(handler.clone()),
            session_manager,
            config,
        );

        let auth_state = AuthState {
            vault: self.vault.clone(),
            enabled: self.config.auth.enabled,
            allow_anonymous: self.config.auth.allow_anonymous,
        };
        let policy_state = AccessPolicy::new(AccessPolicyConfig {
            whitelist_paths: self.config.access.whitelist_paths.clone(),
            allowed_origins: self.config.access.allowed_origins.clone(),
        });
        let gate_state = self.gate.as_ref().clone();

        let app = Router::new()
            .fallback_service(service)
            .layer(middleware::from_fn_with_state(gate_state, concurrency_layer))
            .layer(middleware::from_fn_with_state(policy_state, policy_layer))
            .layer(middleware::from_fn_with_state(auth_state, auth_layer));

        let (shutdown_tx, shutdown_rx) = tokio::sync::oneshot::channel::<()>();
        let serve = axum::serve(listener, app).with_graceful_shutdown(async move {
            let _ = shutdown_rx.await;
        });
        let task = tokio::spawn(async move {
            let _ = serve.await;
        });

        Ok(RunningServer {
            handler: self.handler.clone(),
            shutdown_tx: Some(shutdown_tx),
            task: Some(task),
        })
    }
}

/// 运行中的 HTTP 服务句柄。
pub struct RunningServer {
    handler: Arc<EgmHandler>,
    shutdown_tx: Option<tokio::sync::oneshot::Sender<()>>,
    task: Option<tokio::task::JoinHandle<()>>,
}

impl RunningServer {
    /// 实际监听地址（`host:port`）。
    pub fn addr(&self) -> String {
        self.handler.status_json()["addr"].as_str().unwrap_or_default().to_string()
    }

    /// 实际监听端口（回读值）。
    pub fn port(&self) -> u16 {
        self.handler.status_json()["port"].as_u64().unwrap_or(0) as u16
    }

    /// 状态快照 JSON。
    pub fn status_json(&self) -> Value {
        self.handler.status_json()
    }

    /// 优雅关闭：取消在途会话并等待端口释放。
    pub async fn shutdown(&mut self) {
        if let Some(tx) = self.shutdown_tx.take() {
            let _ = tx.send(());
        }
        if let Some(task) = self.task.take() {
            let _ = task.await;
        }
    }

    /// 阻塞等待服务结束（旧版 `serve_http` 内部使用）。
    pub async fn wait(self) {
        if let Some(task) = self.task {
            let _ = task.await;
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn bind_addr_parses_host_port_and_ipv6() {
        let b = EgmServerBuilder::new("t", "0.1.0", "d").bind_addr("127.0.0.1:0");
        assert_eq!(b.config.bind_address, "127.0.0.1");
        assert_eq!(b.config.bind_port, 0);

        let b = EgmServerBuilder::new("t", "0.1.0", "d").bind_addr("[::1]:8080");
        assert_eq!(b.config.bind_address, "::1");
        assert_eq!(b.config.bind_port, 8080);
    }

    #[test]
    fn bind_addr_keeps_bare_ipv6_host_with_port_zero() {
        let b = EgmServerBuilder::new("t", "0.1.0", "d").bind_addr("::1");
        assert_eq!(b.config.bind_address, "::1");
        assert_eq!(b.config.bind_port, 0);

        let b = EgmServerBuilder::new("t", "0.1.0", "d").bind_addr("[::1]");
        assert_eq!(b.config.bind_address, "::1");
        assert_eq!(b.config.bind_port, 0);
    }

    #[test]
    fn bind_addr_invalid_keeps_host_port_zero() {
        let b = EgmServerBuilder::new("t", "0.1.0", "d").bind_addr("bad:port:80");
        assert_eq!(b.config.bind_address, "bad:port:80");
        assert_eq!(b.config.bind_port, 0);

        let b = EgmServerBuilder::new("t", "0.1.0", "d").bind_addr("127.0.0.1:abc");
        assert_eq!(b.config.bind_address, "127.0.0.1");
        assert_eq!(b.config.bind_port, 0);
    }
}
