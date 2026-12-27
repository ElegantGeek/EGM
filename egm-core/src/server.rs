//! EGM 服务器装配：构造器、动态登记、HTTP/stdio 启动与运行句柄。
//!
//! 公共生命周期（SPEC §14）：
//! 1. 构造器登记工具/资源/提示/补全；
//! 2. `start_http` 或 `serve_stdio` 装配传输；
//! 3. 运行期回调线程安全；
//! 4. `shutdown` 优雅关闭并释放端口。

use std::net::SocketAddrV4;
use std::sync::Arc;

use axum::Router;
use axum::middleware;
use rmcp::ServiceExt;
use rmcp::transport::StreamableHttpService;
use rmcp::transport::streamable_http_server::StreamableHttpServerConfig;
use rmcp::transport::streamable_http_server::session::local::LocalSessionManager;
use serde_json::Value;

use crate::config::{EgmConfig, EgmServerConfig, NetworkConfig, NetworkMode};
use crate::handler::EgmHandler;
use crate::host::{
    AccessPolicy, AccessPolicyConfig, ConcurrencyGate, TokenVault, bind_http_listeners,
};
use crate::layers::{AuthState, auth_layer, concurrency_layer, policy_layer};
use crate::registry::{
    CompletionRegistration, PromptRegistration, ResourceRegistration, ResourceTemplateRegistration,
    SharedRegistry, ToolRegistration,
};

/// EGM 服务器构造器。
#[derive(Default)]
pub struct EgmServerBuilder {
    config: EgmConfig,
    registry: SharedRegistry,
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
    /// 同时按旧地址推导网络模式：`127.0.0.1`/`localhost` → `selected` + `["127.0.0.1"]`，
    /// `0.0.0.0` → `all`，其余具体 IPv4 → `selected` + `[该地址]`。
    pub fn bind_addr(mut self, addr: impl Into<String>) -> Self {
        let addr = addr.into();
        if let Some((host, port)) = split_host_port(&addr) {
            self.config.bind_address = host;
            self.config.bind_port = port.parse().unwrap_or(0);
        } else {
            self.config.bind_address = addr;
            self.config.bind_port = 0;
        }
        self.config.network = NetworkConfig::from_legacy_address(&self.config.bind_address);
        self
    }

    /// 设置网络接入配置（仅 `selected` / `all` 二选一互斥；`all` 会清空勾选列表）。
    pub fn network(mut self, mut network: NetworkConfig) -> Self {
        if network.mode == NetworkMode::All {
            network.selected_ips.clear();
        }
        self.config.network = network;
        self
    }

    /// 允许全部网卡：只绑定 `0.0.0.0`，忽略并清空勾选列表（显式调用才会开启；仅 IPv4）。
    pub fn listen_all(mut self) -> Self {
        self.config.network = NetworkConfig {
            mode: NetworkMode::All,
            selected_ips: Vec::new(),
        };
        self
    }

    /// 按网卡勾选：只监听指定 IPv4 地址（去重），不自动叠加 `127.0.0.1`；
    /// 空列表在配置/启动校验时报错；未勾选 IP 端口不开。
    pub fn listen_selected<I, S>(mut self, ips: I) -> Self
    where
        I: IntoIterator<Item = S>,
        S: Into<String>,
    {
        self.config.network = NetworkConfig {
            mode: NetworkMode::Selected,
            selected_ips: ips.into_iter().map(Into::into).collect(),
        };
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
        Ok(Self {
            config,
            registry: SharedRegistry::new(),
        })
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
        let registry = Arc::new(registry);
        let handler = Arc::new(EgmHandler::new(
            Arc::new(config.clone()),
            registry.clone(),
            gate.clone(),
        ));
        Self {
            config: Arc::new(config),
            registry,
            vault: Arc::new(vault),
            gate,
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
    ///
    /// - 强制 Bearer 鉴权：`auth.enabled=false` 或 `auth.allowAnonymous=true` 直接报错，不允许匿名启动。
    /// - 按网络模式（`selected`/`all`）一次性绑定全部候选地址到统一端口；
    ///   `selected` 只绑勾选 IPv4（去重、空列表报错、不自动叠加回环）；`all` 只绑 `0.0.0.0`；
    ///   任一地址失败即回滚已绑监听并返回带 `ip:port` 的错误。
    /// - `selected` 的 Host 白名单由实际绑定 IP 推导（防 DNS rebinding；仅当绑定含 `127.0.0.1`
    ///   时允许 `localhost`）；`all` 模式显式关闭 Host 白名单（需用户显式开启，依赖强制 token + 可选 Origin 白名单缓解）。
    pub async fn start_http(self) -> anyhow::Result<RunningServer> {
        if !self.config.auth.enabled || self.config.auth.allow_anonymous {
            anyhow::bail!(
                "anonymous access is not allowed since EGM 0.2.0: auth.enabled must be true and auth.allowAnonymous must be false (omit auth.token to auto-generate one)"
            );
        }
        let mode = self.config.network.mode;
        let ips = self.config.resolve_listen_ips()?;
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

        // Host 白名单：selected 由实际绑定 IP 推导（防 DNS rebinding）；仅当绑定含 127.0.0.1
        // 时允许 localhost 别名。all 模式客户端可经任意本机地址访问 → 留空（rmcp 侧显式关闭），
        // 风险由强制 Bearer token、可选 Origin 白名单与用户显式开启共同缓解。
        let allowed_hosts: Vec<String> = match mode {
            NetworkMode::All => Vec::new(),
            NetworkMode::Selected => {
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
            }
        };
        let session_manager = Arc::new(LocalSessionManager::default());
        let mut rmcp_config = StreamableHttpServerConfig::default()
            .with_allowed_origins(self.config.access.allowed_origins.clone());
        rmcp_config = match mode {
            NetworkMode::All => rmcp_config.disable_allowed_hosts(),
            NetworkMode::Selected => rmcp_config.with_allowed_hosts(allowed_hosts.clone()),
        };
        let handler = self.handler.clone();
        let service =
            StreamableHttpService::new(move || Ok(handler.clone()), session_manager, rmcp_config);

        let auth_state = AuthState {
            vault: self.vault.clone(),
            enabled: true,
            // 服务器装配路径永不开启匿名；字段保留仅为内部鉴权层单测。
            allow_anonymous: false,
        };
        let policy_state = AccessPolicy::new(AccessPolicyConfig {
            whitelist_paths: self.config.access.whitelist_paths.clone(),
            allowed_origins: self.config.access.allowed_origins.clone(),
            allowed_hosts,
        });
        let gate_state = self.gate.as_ref().clone();

        // 层序（外 → 内）：访问策略（Host/路径/Origin）→ 鉴权 → 并发闸口 → rmcp 服务。
        // Host/Origin/路径校验先于鉴权，未通过者不消耗鉴权与并发配额。
        let app = Router::new()
            .fallback_service(service)
            .layer(middleware::from_fn_with_state(
                gate_state,
                concurrency_layer,
            ))
            .layer(middleware::from_fn_with_state(auth_state, auth_layer))
            .layer(middleware::from_fn_with_state(policy_state, policy_layer));

        let (shutdown_tx, shutdown_rx) = tokio::sync::watch::channel(false);
        let mut tasks = Vec::with_capacity(bound.listeners.len());
        for (_, listener) in bound.listeners {
            let app = app.clone();
            let mut rx = shutdown_rx.clone();
            let task = tokio::spawn(async move {
                let serve = axum::serve(listener, app).with_graceful_shutdown(async move {
                    while !*rx.borrow() {
                        if rx.changed().await.is_err() {
                            break;
                        }
                    }
                });
                let _ = serve.await;
            });
            tasks.push(task);
        }

        Ok(RunningServer {
            handler: self.handler.clone(),
            token: self.token.clone(),
            shutdown_tx: Some(shutdown_tx),
            tasks,
        })
    }
}

/// 运行中的 HTTP 服务句柄（支持多 listener 统一端口；仅 IPv4）。
pub struct RunningServer {
    handler: Arc<EgmHandler>,
    token: String,
    shutdown_tx: Option<tokio::sync::watch::Sender<bool>>,
    tasks: Vec<tokio::task::JoinHandle<()>>,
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

    /// 当前网络模式名（`selected` / `all`）。
    pub fn mode(&self) -> String {
        self.handler.status_json()["mode"]
            .as_str()
            .unwrap_or_default()
            .to_string()
    }

    /// 实际生效的 Bearer token（显式配置或自动生成；不写入 status JSON）。
    pub fn token(&self) -> &str {
        &self.token
    }

    /// 状态快照 JSON。
    pub fn status_json(&self) -> Value {
        self.handler.status_json()
    }

    /// 优雅关闭：通知全部 listener 停止接收并等待端口释放。
    pub async fn shutdown(&mut self) {
        if let Some(tx) = self.shutdown_tx.take() {
            let _ = tx.send(true);
        }
        for task in self.tasks.drain(..) {
            let _ = task.await;
        }
    }

    /// 阻塞等待服务结束（旧版 `serve_http` 内部使用）。
    pub async fn wait(self) {
        let RunningServer {
            mut tasks,
            shutdown_tx,
            ..
        } = self;
        // 丢弃 watch 发送端 → 所有 listener 的 graceful shutdown 触发。
        drop(shutdown_tx);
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
        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("127.0.0.1:0");
        assert_eq!(b.config.bind_address, "127.0.0.1");
        assert_eq!(b.config.bind_port, 0);

        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("localhost:7310");
        assert_eq!(b.config.bind_address, "localhost");
        assert_eq!(b.config.bind_port, 7310);

        // 方括号 / 裸 IPv6 不得解析成有效绑定：保持原文、port=0。
        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("[::1]:8080");
        assert_eq!(b.config.bind_address, "[::1]:8080");
        assert_eq!(b.config.bind_port, 0);
        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("::1");
        assert_eq!(b.config.bind_address, "::1");
        assert_eq!(b.config.bind_port, 0);
    }

    #[test]
    fn bind_addr_invalid_keeps_host_port_zero() {
        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("bad:port:80");
        assert_eq!(b.config.bind_address, "bad:port:80");
        assert_eq!(b.config.bind_port, 0);

        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("127.0.0.1:abc");
        assert_eq!(b.config.bind_address, "127.0.0.1");
        assert_eq!(b.config.bind_port, 0);
    }

    #[test]
    fn bind_addr_derives_network_mode() {
        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("127.0.0.1:0");
        assert_eq!(b.config.network.mode, NetworkMode::Selected);
        assert_eq!(b.config.network.selected_ips, vec!["127.0.0.1".to_string()]);
        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("localhost:7310");
        assert_eq!(b.config.network.mode, NetworkMode::Selected);
        assert_eq!(b.config.network.selected_ips, vec!["127.0.0.1".to_string()]);
        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("0.0.0.0:7310");
        assert_eq!(b.config.network.mode, NetworkMode::All);
        assert!(b.config.network.selected_ips.is_empty());
        let b = EgmServerBuilder::new("t", "0.5.1", "d").bind_addr("192.168.1.5:7310");
        assert_eq!(b.config.network.mode, NetworkMode::Selected);
        assert_eq!(
            b.config.network.selected_ips,
            vec!["192.168.1.5".to_string()]
        );
        // 默认构造器 = Selected(["127.0.0.1"])，不再存在独立 Loopback 模式。
        let b = EgmServerBuilder::new("t", "0.5.1", "d");
        assert_eq!(b.config.network.mode, NetworkMode::Selected);
        assert_eq!(b.config.network.selected_ips, vec!["127.0.0.1".to_string()]);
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

    #[tokio::test(flavor = "multi_thread", worker_threads = 2)]
    async fn start_http_default_selected_binds_only_loopback_and_enforces_token_and_host() {
        let server = EgmServerBuilder::new("t", "0.5.1", "d")
            .bearer_token("test-token")
            .build();
        let mut running = server.start_http().await.unwrap();
        let port = running.port();
        assert_ne!(port, 0);
        assert_eq!(running.mode(), "selected");
        assert_eq!(running.addr(), "127.0.0.1");
        let addrs = running.addrs();
        assert_eq!(addrs, vec![format!("127.0.0.1:{port}")], "addrs={addrs:?}");
        assert!(
            addrs.iter().all(|a| !a.contains('[') && !a.contains("::")),
            "addrs={addrs:?}"
        );
        let status = running.status_json();
        assert_eq!(status["mode"], "selected");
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
        // 伪造 Host（DNS rebinding 场景）→ rmcp 400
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
    async fn start_http_selected_binds_only_selected_ips_dedup_without_auto_loopback() {
        let server = EgmServerBuilder::new("t", "0.5.1", "d")
            .bearer_token("test-token")
            .listen_selected(["127.0.0.2", "127.0.0.2"])
            .build();
        let mut running = server.start_http().await.unwrap();
        let port = running.port();
        assert_eq!(running.mode(), "selected");
        let addrs = running.addrs();
        // 只绑定勾选地址并去重；不自动叠加 127.0.0.1。
        assert_eq!(addrs, vec![format!("127.0.0.2:{port}")], "addrs={addrs:?}");
        assert!(
            addrs.iter().all(|a| a.ends_with(&format!(":{port}"))),
            "端口不统一: {addrs:?}"
        );
        assert!(
            addrs.iter().all(|a| !a.contains('[') && !a.contains("::")),
            "addrs={addrs:?}"
        );
        // 选中 IP 可达且 Host 白名单允许
        let ok = http_post(
            &format!("127.0.0.2:{port}"),
            &format!("127.0.0.2:{port}"),
            "/mcp",
            Some("test-token"),
        );
        assert!(status_line(&ok).contains(" 200"), "选中 IP 请求失败: {ok}");
        // 未勾选的 127.0.0.1 / 127.0.0.3 端口未开。
        assert!(
            std::net::TcpStream::connect(("127.0.0.1", port)).is_err(),
            "未勾选 127.0.0.1 不应自动监听"
        );
        assert!(
            std::net::TcpStream::connect(("127.0.0.3", port)).is_err(),
            "未勾选 IP 不应可连"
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

        // 空 selected 报错，不再退化为仅回环。
        let server = EgmServerBuilder::new("t", "0.5.1", "d")
            .bearer_token("test-token")
            .listen_selected(Vec::<String>::new())
            .build();
        let err = server.start_http().await.err().expect("空 selected 应报错");
        assert!(err.to_string().contains("selectedIps"), "err={err}");
    }

    #[tokio::test(flavor = "multi_thread", worker_threads = 2)]
    async fn start_http_all_mode_binds_unspecified_and_serves() {
        let server = EgmServerBuilder::new("t", "0.5.1", "d")
            .bearer_token("test-token")
            .listen_all()
            .build();
        let mut running = server.start_http().await.unwrap();
        let port = running.port();
        assert_eq!(running.mode(), "all");
        let addrs = running.addrs();
        assert_eq!(addrs, vec![format!("0.0.0.0:{port}")], "addrs={addrs:?}");
        assert!(
            addrs.iter().all(|a| !a.contains('[') && !a.contains("::")),
            "addrs={addrs:?}"
        );
        let ok = http_post(
            &format!("127.0.0.1:{port}"),
            &format!("192.168.1.99:{port}"),
            "/mcp",
            Some("test-token"),
        );
        assert!(status_line(&ok).contains(" 200"), "all 模式请求失败: {ok}");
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
            let mut builder = EgmServerBuilder::new("t", "0.5.1", "d");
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
    async fn start_http_rejects_invalid_or_unbindable_selected_ip() {
        let server = EgmServerBuilder::new("t", "0.5.1", "d")
            .bearer_token("t")
            .listen_selected(["0.0.0.0"])
            .build();
        let err = server.start_http().await.err().expect("应拒绝 0.0.0.0");
        assert!(err.to_string().contains("unspecified"), "err={err}");

        let server = EgmServerBuilder::new("t", "0.5.1", "d")
            .bearer_token("t")
            .listen_selected(["192.0.2.1"])
            .build();
        let err = server.start_http().await.err().expect("应拒绝非本机 IP");
        assert!(err.to_string().contains("192.0.2.1"), "err={err}");

        // IPv6（裸写 / 方括号 / 链路本地）在启动校验阶段拒绝，错误信息指明需 IPv4。
        for bad in ["::1", "[::1]", "fe80::1", "2001:db8::1"] {
            let server = EgmServerBuilder::new("t", "0.5.1", "d")
                .bearer_token("t")
                .listen_selected([bad])
                .build();
            let err = server.start_http().await.err().expect("应拒绝 {bad}");
            assert!(err.to_string().contains("IPv4"), "err={err}");
        }
    }
}
