// 日志（logging）能力在 rmcp 3.16 被 SEP-2577 标记 deprecated，
// 这里保留实现以兼容旧客户端；新代码不应依赖本模块的日志级别接口。
#![allow(deprecated)]

//! EGM 协议处理器：把动态注册表映射为 rmcp `ServerHandler`（0.10.0 协议完整度升级）。
//!
//! 覆盖 MCP 标准：tools / resources / templates / prompts / completions /
//! logging / tasks / subscriptions / pagination / progress / cancellation / MRTR；
//! 工具结果一律返回原生 MCP `CallToolResult`（或 `input_required` / `task` 结果），
//! 宿主状态通过 [`EgmHandler::status_json`] 查询，不以协议工具暴露。

use std::collections::{HashMap, HashSet};
use std::net::SocketAddrV4;
use std::sync::atomic::{AtomicBool, AtomicU8, Ordering};
use std::sync::{Arc, Mutex};
use std::time::Instant;

use base64::Engine;
use rmcp::ErrorData as McpError;
use rmcp::RoleServer;
use rmcp::ServerHandler;
use rmcp::model::{
    CallToolRequestParams, CallToolResponse, CallToolResult, CancelledNotificationParam,
    CompleteRequestParams, CompleteResult, ContentBlock, GetPromptRequestParams, GetPromptResponse,
    GetPromptResult, ListPromptsResult, ListResourceTemplatesResult, ListResourcesResult,
    ListToolsResult, MetaObject, PaginatedRequestParams, ProgressNotificationParam, ProgressToken,
    PromptMessage, ReadResourceRequestParams, ReadResourceResponse, ReadResourceResult, Reference,
    Resource, ResourceContents, ResourceTemplate, SetLevelRequestParams, SubscribeRequestParams,
    SubscriptionFilter, Tool, UnsubscribeRequestParams,
};
#[cfg(feature = "tasks")]
use rmcp::model::{
    CancelTaskParams, CreateTaskResult, GetTaskParams, GetTaskResult, UpdateTaskParams,
};
use rmcp::service::{
    NotificationContext, Peer, RequestContext, SubscriptionContext, SubscriptionSendError,
};
use rmcp::task_manager::TaskContext;
#[cfg(feature = "tasks")]
use rmcp::task_manager::{TaskExit, TaskManager, TaskOptions};
use serde_json::{Map, Value, json};
use tokio::sync::broadcast::error::RecvError;
use tokio_util::sync::CancellationToken;

use crate::config::EgmConfig;
use crate::context::{ToolContext, level_rank};
use crate::host;
#[cfg(feature = "metrics")]
use crate::host::ServerMetrics;
#[cfg(feature = "audit")]
use crate::host::{AuditEntry, AuditLog};
use crate::host::{ConcurrencyGate, ToolOutcome};
use crate::registry::{RegistryChange, SharedRegistry, ToolEntry};

/// `Value` 归一化为 JSON 对象（非对象返回空对象）。
fn into_object(v: Value) -> Map<String, Value> {
    match v {
        Value::Object(m) => m,
        _ => Map::new(),
    }
}

/// 请求 id 转为字符串（数字为十进制文本）。
fn request_id_string(id: &rmcp::model::RequestId) -> String {
    match id {
        rmcp::model::NumberOrString::Number(n) => n.to_string(),
        rmcp::model::NumberOrString::String(s) => s.to_string(),
    }
}

/// 分页游标前缀（编码前明文格式 `p:<offset>`）。
const CURSOR_PREFIX: &str = "p:";

/// 编码分页游标：`base64url_nopad("p:<offset>")`，对客户端完全不透明。
pub(crate) fn encode_cursor(offset: usize) -> String {
    base64::engine::general_purpose::URL_SAFE_NO_PAD.encode(format!("{CURSOR_PREFIX}{offset}"))
}

/// 解码分页游标；非法/越界返回 JSON-RPC `-32602`。
pub(crate) fn decode_cursor(cursor: &str) -> Result<usize, McpError> {
    let invalid = || McpError::invalid_params("invalid_cursor", None);
    let raw = base64::engine::general_purpose::URL_SAFE_NO_PAD
        .decode(cursor)
        .map_err(|_| invalid())?;
    let text = String::from_utf8(raw).map_err(|_| invalid())?;
    let rest = text.strip_prefix(CURSOR_PREFIX).ok_or_else(invalid)?;
    rest.parse::<usize>().map_err(|_| invalid())
}

/// 对已排序条目做游标分页：`page_size == 0` 表示不分页（一次性返回剩余全部）。
pub(crate) fn paginate_slice<T: Clone>(
    items: &[T],
    cursor: Option<&str>,
    page_size: usize,
) -> Result<(Vec<T>, Option<String>), McpError> {
    let offset = match cursor {
        Some(c) if !c.is_empty() => decode_cursor(c)?,
        _ => 0,
    };
    if offset > items.len() {
        return Err(McpError::invalid_params("invalid_cursor", None));
    }
    if page_size == 0 {
        return Ok((items[offset..].to_vec(), None));
    }
    let end = offset.saturating_add(page_size).min(items.len());
    let page = items[offset..end].to_vec();
    let next = if end < items.len() {
        Some(encode_cursor(end))
    } else {
        None
    };
    Ok((page, next))
}

fn cursor_of(request: &Option<PaginatedRequestParams>) -> Option<&str> {
    request
        .as_ref()
        .and_then(|p| p.cursor.as_deref())
        .filter(|c| !c.is_empty())
}

/// 单次工具调用的请求级信息（用于在同步 / 任务两条路径上构造 [`ToolContext`]）。
struct CallInfo {
    tool_name: String,
    request_id: String,
    client_name: Option<String>,
    client_version: Option<String>,
    protocol_version: Option<String>,
    meta_map: Map<String, Value>,
    progress_token: Option<ProgressToken>,
    input_responses: Option<Value>,
    request_state: Option<String>,
    peer: Option<Peer<RoleServer>>,
    elicitation_enabled: bool,
    logging_enabled: bool,
    log_level: Arc<AtomicU8>,
}

impl CallInfo {
    fn make_ctx(
        &self,
        task_id: Option<String>,
        cancelled: CancellationToken,
        task_ctx: Option<TaskContext>,
    ) -> ToolContext {
        ToolContext::new(
            self.tool_name.clone(),
            self.request_id.clone(),
            self.client_name.clone(),
            self.client_version.clone(),
            self.protocol_version.clone(),
            self.meta_map.clone(),
            self.progress_token.clone(),
            task_id,
            cancelled,
            self.input_responses.clone(),
            self.request_state.clone(),
            self.peer.clone(),
            self.elicitation_enabled,
            self.logging_enabled,
            self.log_level.clone(),
            task_ctx,
        )
    }
}

/// 旧协议会话登记项：`peer_info` Arc 地址作为会话键 + peer 句柄。
type PeerEntry = (usize, Peer<RoleServer>);

fn peer_key(peer: &Peer<RoleServer>) -> Option<usize> {
    peer.peer_info().map(|info| Arc::as_ptr(&info) as usize)
}

/// EGM 协议处理器。
pub struct EgmHandler {
    config: Arc<EgmConfig>,
    registry: Arc<SharedRegistry>,
    gate: Arc<ConcurrencyGate>,
    started_at: Instant,
    actual_addrs: Arc<Mutex<Vec<SocketAddrV4>>>,
    log_level: Arc<AtomicU8>,
    #[cfg(feature = "tasks")]
    tasks: TaskManager,
    #[cfg(feature = "metrics")]
    metrics: Arc<ServerMetrics>,
    #[cfg(feature = "audit")]
    audit: Arc<AuditLog>,
    peers: Arc<Mutex<Vec<PeerEntry>>>,
    /// 旧协议按会话键隔离的 `resources/subscribe` 订阅 URI 集合。
    legacy_subscriptions: Arc<Mutex<HashMap<usize, HashSet<String>>>>,
    /// 任务路径的独立并发闸口，上限与 `session.maxConcurrent` 一致。
    #[cfg(feature = "tasks")]
    task_gate: Arc<ConcurrencyGate>,
    /// 审计/状态用的可选服务端运行时信息（tls 等）。
    tls_enabled: AtomicBool,
    /// 是否已实际启动监听（空绑定地址列表启动时保持 false）。
    active: AtomicBool,
    rbac_enabled: bool,
}

impl EgmHandler {
    /// 构造处理器（通常由 `EgmServerBuilder` 包成 `Arc`）。
    pub fn new(
        config: Arc<EgmConfig>,
        registry: Arc<SharedRegistry>,
        gate: Arc<ConcurrencyGate>,
        #[cfg(feature = "metrics")] metrics: Arc<ServerMetrics>,
        #[cfg(feature = "audit")] audit: Arc<AuditLog>,
    ) -> Self {
        let rbac_enabled = !config.principals.is_empty() || config.jwt.enabled;
        #[cfg(feature = "tasks")]
        let task_gate = Arc::new(ConcurrencyGate::new(config.session.max_concurrent));
        Self {
            tls_enabled: AtomicBool::new(config.tls.enabled),
            active: AtomicBool::new(false),
            config,
            registry,
            gate,
            started_at: Instant::now(),
            actual_addrs: Arc::new(Mutex::new(Vec::new())),
            log_level: Arc::new(AtomicU8::new(0)),
            #[cfg(feature = "tasks")]
            tasks: TaskManager::new(),
            #[cfg(feature = "metrics")]
            metrics,
            #[cfg(feature = "audit")]
            audit,
            peers: Arc::new(Mutex::new(Vec::new())),
            legacy_subscriptions: Arc::new(Mutex::new(HashMap::new())),
            #[cfg(feature = "tasks")]
            task_gate,
            rbac_enabled,
        }
    }

    /// 共享指标句柄（HTTP 中间件与处理器共用同一份计数）。
    #[cfg(feature = "metrics")]
    pub fn metrics(&self) -> Arc<ServerMetrics> {
        self.metrics.clone()
    }

    /// 共享审计日志句柄。
    #[cfg(feature = "audit")]
    pub fn audit_log(&self) -> Arc<AuditLog> {
        self.audit.clone()
    }

    /// 回写实际监听地址列表（端口 MUST 回读，SPEC §7.2；支持多地址统一端口）。
    pub fn set_actual_addrs(&self, addrs: Vec<SocketAddrV4>) {
        *self.actual_addrs.lock().expect("addr lock poisoned") = addrs;
    }

    /// 标记 TLS 实际启用状态（由 server 启动路径写入，用于 status 展示）。
    pub fn set_tls_enabled(&self, enabled: bool) {
        self.tls_enabled.store(enabled, Ordering::Relaxed);
    }

    /// 标记监听是否实际启动（由 server 启动/关闭路径写入，用于 status 展示）。
    pub fn set_active(&self, active: bool) {
        self.active.store(active, Ordering::Release);
    }

    /// 关闭任务管理器（取消所有在途任务）。
    pub fn shutdown(&self) {
        #[cfg(feature = "tasks")]
        self.tasks.shutdown();
    }

    /// 供 JNI 状态查询使用的快照 JSON。
    ///
    /// 只输出实际绑定的具体 IPv4：`addrs`（全部 `ip:port`，统一端口）、`addr`（首个地址的
    /// IPv4 便利字段）、`port` 与 `path`；不输出网络模式，绝不出现 `0.0.0.0`。
    /// 0.10.0 追加：`scheme`、`pagination`、`tasks`、`audit`、`metrics`、`security`、`capabilities` 扩展。
    pub fn status_json(&self) -> Value {
        let active = self.active.load(Ordering::Acquire);
        let addrs = self
            .actual_addrs
            .lock()
            .expect("addr lock poisoned")
            .clone();
        let fallback_host = self
            .config
            .network
            .addresses
            .iter()
            .find_map(|raw| {
                raw.parse::<std::net::Ipv4Addr>()
                    .ok()
                    .filter(|ip| !ip.is_unspecified())
                    .map(|ip| ip.to_string())
            })
            .unwrap_or_else(|| "127.0.0.1".to_string());
        let (mut host, port) = if active {
            addrs
                .first()
                .map(|a| (a.ip().to_string(), a.port()))
                .unwrap_or((fallback_host, self.config.bind_port))
        } else {
            (String::new(), 0)
        };
        if host
            .parse::<std::net::Ipv4Addr>()
            .map(|ip| ip.is_unspecified())
            .unwrap_or(false)
        {
            host = "127.0.0.1".to_string();
        }
        let addr_list: Vec<String> = if !active {
            Vec::new()
        } else if addrs.is_empty() {
            match host.parse::<std::net::Ipv4Addr>() {
                Ok(ip) if !ip.is_unspecified() => vec![host::format_socket(ip, port)],
                _ => Vec::new(),
            }
        } else {
            addrs
                .iter()
                .map(|a| host::format_socket(*a.ip(), a.port()))
                .collect()
        };
        let all_tools = self.registry.list_tools();
        let tools: Vec<String> = all_tools
            .iter()
            .filter(|t| t.enabled)
            .map(|t| t.name.clone())
            .collect();
        let disabled_tools: Vec<String> = all_tools
            .iter()
            .filter(|t| !t.enabled)
            .map(|t| t.name.clone())
            .collect();
        let registered_tool_count = all_tools.len();
        let tls_on = self.tls_enabled.load(Ordering::Relaxed) && self.config.tls.enabled;
        let mut status = json!({
            "status": if active { "running" } else { "stopped" },
            "running": active,
            "name": self.config.name,
            "version": self.config.version,
            "transport": self.config.transport.as_str(),
            "scheme": if tls_on { "https" } else { "http" },
            "addr": host,
            "port": port,
            "addrs": addr_list,
            "path": self.config.bind_path,
            "tools": tools,
            "toolCount": tools.len(),
            "disabledTools": disabled_tools,
            "registeredToolCount": registered_tool_count,
            "concurrentRequests": self.gate.in_flight(),
            "maxConcurrent": self.gate.max(),
            "uptimeMs": if active { self.started_at.elapsed().as_millis() as u64 } else { 0 },
            "capabilities": {
                "tools": true,
                "resources": true,
                "prompts": true,
                "completion": true,
                "logging": self.config.logging.enabled,
                "tasks": self.config.tasks.enabled,
                "elicitation": self.config.elicitation_enabled,
                "pagination": self.config.pagination.page_size > 0,
                "notifications": true,
                "subscriptions": true,
                "context": true,
                "rateLimit": self.config.rate_limit.enabled,
                "audit": self.config.audit.enabled,
                "rbac": self.rbac_enabled,
                "jwt": self.config.jwt.enabled,
                "tls": tls_on,
                "mtls": tls_on && self.config.tls.client_auth != crate::config::ClientAuthMode::None,
            },
            "pagination": { "pageSize": self.config.pagination.page_size },
            "security": {
                "principals": self.config.principals.len() + usize::from(self.config.auth.enabled),
                "rbac": self.rbac_enabled,
                "jwt": self.config.jwt.enabled,
                "jwtAlgorithm": self.config.jwt.algorithm.as_str(),
                "tls": tls_on,
                "clientAuth": self.config.tls.client_auth.as_str(),
                "rateLimit": {
                    "enabled": self.config.rate_limit.enabled,
                    "requestsPerSecond": self.config.rate_limit.requests_per_second,
                    "burst": self.config.rate_limit.burst,
                    "perToken": self.config.rate_limit_per_token,
                },
                "audit": self.config.audit.enabled,
            },
        });
        #[cfg(feature = "tasks")]
        {
            status["tasks"] = json!({
                "enabled": self.config.tasks.enabled,
                "pollIntervalMs": self.config.tasks.poll_interval_ms,
                "ttlMs": self.config.tasks.ttl_ms,
                "running": self.tasks.running_task_count(),
            });
        }
        #[cfg(feature = "audit")]
        {
            status["audit"] = json!({
                "enabled": self.audit.enabled(),
                "size": self.audit.len(),
                "capacity": self.audit.capacity(),
            });
        }
        #[cfg(feature = "metrics")]
        {
            status["metrics"] = self.metrics.snapshot_json();
        }
        status
    }

    /// 仅导出运行指标 JSON（供宿主 Prometheus 适配器或日志系统采集）。
    #[cfg(feature = "metrics")]
    pub fn metrics_json(&self) -> Value {
        self.metrics.snapshot_json()
    }

    /// 读取最近 `limit` 条审计记录（按时间正序，旧→新）。
    #[cfg(feature = "audit")]
    pub fn audit_tail(&self, limit: usize) -> Vec<AuditEntry> {
        self.audit.tail(limit)
    }

    /// 共享注册表句柄（运行期动态管理工具 / 查询启用状态）。
    pub fn registry(&self) -> Arc<SharedRegistry> {
        self.registry.clone()
    }

    /// 手动广播资源更新事件（触发订阅者的 `notifications/resources/updated`）。
    pub fn notify_resource_updated(&self, uri: impl Into<String>) {
        self.registry.notify_resource_updated(uri);
    }

    /// 手动广播列表变更（触发 `notifications/*/list_changed`）。
    pub fn notify_registry_changed(&self, change: RegistryChange) {
        self.registry.notify_change(change);
    }

    /// 记录已连接会话（`notifications/initialized` 后登记，上限 64，超出丢弃最旧）。
    fn register_peer(&self, peer: &Peer<RoleServer>) {
        let Some(key) = peer_key(peer) else {
            return;
        };
        let mut peers = self.peers.lock().expect("peers lock poisoned");
        if let Some(pos) = peers.iter().position(|(k, _)| *k == key) {
            peers[pos] = (key, peer.clone());
            return;
        }
        if peers.len() >= 64 {
            let (evicted, _) = peers.remove(0);
            self.legacy_subscriptions
                .lock()
                .expect("subscriptions lock poisoned")
                .remove(&evicted);
        }
        peers.push((key, peer.clone()));
    }

    /// 向所有已登记旧协议会话广播一次列表变更。
    async fn broadcast_list_changed(&self, change: RegistryChange) {
        let peers: Vec<PeerEntry> = self.peers.lock().expect("peers lock poisoned").clone();
        if peers.is_empty() {
            return;
        }
        let mut alive: Vec<PeerEntry> = Vec::with_capacity(peers.len());
        for (key, peer) in peers {
            let result = match change {
                RegistryChange::Tools => peer.notify_tool_list_changed().await,
                RegistryChange::Resources => peer.notify_resource_list_changed().await,
                RegistryChange::Prompts => peer.notify_prompt_list_changed().await,
            };
            if result.is_ok() {
                #[cfg(feature = "metrics")]
                self.metrics.record_notification_sent();
                alive.push((key, peer));
            }
        }
        let mut guard = self.peers.lock().expect("peers lock poisoned");
        *guard = alive;
    }

    /// 向订阅了该 URI 的旧协议会话广播资源更新（按会话隔离，不打扰未订阅会话）。
    async fn broadcast_resource_updated(&self, uri: &str) {
        let matched: Vec<PeerEntry> = {
            let peers = self.peers.lock().expect("peers lock poisoned");
            let subs = self
                .legacy_subscriptions
                .lock()
                .expect("subscriptions lock poisoned");
            peers
                .iter()
                .filter(|(key, _)| subs.get(key).is_some_and(|uris| uris.contains(uri)))
                .cloned()
                .collect()
        };
        if matched.is_empty() {
            return;
        }
        let mut dead: Vec<usize> = Vec::new();
        for (key, peer) in matched {
            let result = peer
                .notify_resource_updated(rmcp::model::ResourceUpdatedNotificationParam::new(
                    uri.to_string(),
                ))
                .await;
            if result.is_ok() {
                #[cfg(feature = "metrics")]
                self.metrics.record_notification_sent();
            } else {
                dead.push(key);
            }
        }
        if !dead.is_empty() {
            self.peers
                .lock()
                .expect("peers lock poisoned")
                .retain(|(key, _)| !dead.contains(key));
            let mut subs = self
                .legacy_subscriptions
                .lock()
                .expect("subscriptions lock poisoned");
            for key in dead {
                subs.remove(&key);
            }
        }
    }

    /// 后台通知任务：把注册表列表变更与资源更新转发到已登记旧协议会话
    /// （由 `start_http` / `serve_stdio` 派生；2026-07-28 会话走 `subscriptions/listen`）。
    pub(crate) async fn run_notifier(&self) {
        let mut changes = self.registry.subscribe_changes();
        let mut updates = self.registry.subscribe_resource_updates();
        loop {
            tokio::select! {
                res = changes.recv() => match res {
                    Ok(change) => self.broadcast_list_changed(change).await,
                    Err(RecvError::Lagged(_)) => {}
                    Err(RecvError::Closed) => break,
                },
                res = updates.recv() => match res {
                    Ok(uri) => self.broadcast_resource_updated(&uri).await,
                    Err(RecvError::Lagged(_)) => {}
                    Err(RecvError::Closed) => break,
                }
            }
        }
    }

    fn tool_to_rmcp(entry: &ToolEntry) -> Tool {
        let mut tool = Tool::new(
            entry.name.clone(),
            entry.description.clone(),
            Arc::new(into_object(entry.input_schema.clone())),
        );
        tool.title = entry.title.clone();
        tool.output_schema = entry
            .output_schema
            .clone()
            .map(|v| Arc::new(into_object(v)));
        tool.annotations = entry
            .annotations
            .as_ref()
            .and_then(|v| serde_json::from_value(v.clone()).ok());
        tool.meta = entry
            .meta
            .as_ref()
            .and_then(|v| v.as_object().cloned())
            .map(MetaObject);
        tool
    }

    fn record_tool_outcome(
        &self,
        tool: &str,
        outcome: ToolOutcome,
        duration_ms: u64,
        detail: &str,
    ) {
        let _ = (tool, outcome, duration_ms, detail);
        #[cfg(feature = "metrics")]
        self.metrics.record_tool_call(tool, outcome, duration_ms);
        #[cfg(feature = "audit")]
        {
            let outcome_str = match outcome {
                ToolOutcome::Ok => "ok",
                ToolOutcome::Error => "error",
                ToolOutcome::Cancelled => "cancelled",
            };
            self.audit.record(AuditEntry {
                seq: 0,
                ts_ms: 0,
                kind: "tool".to_string(),
                outcome: outcome_str.to_string(),
                status: None,
                method: Some("tools/call".to_string()),
                path: None,
                tool: Some(tool.to_string()),
                principal: None,
                detail: if detail.is_empty() {
                    None
                } else {
                    Some(detail.to_string())
                },
                duration_ms,
            });
        }
    }
}

impl ServerHandler for EgmHandler {
    fn get_info(&self) -> rmcp::model::ServerConfig {
        let mut builder = rmcp::model::ServerCapabilities::builder()
            .enable_tools()
            .enable_tool_list_changed()
            .enable_resources()
            .enable_resources_list_changed()
            .enable_resources_subscribe()
            .enable_prompts()
            .enable_prompts_list_changed()
            .enable_completions();
        let mut capabilities = builder.build();
        if self.config.logging.enabled {
            capabilities.logging = Some(rmcp::model::JsonObject::new());
        }
        #[cfg(feature = "tasks")]
        if self.config.tasks.enabled {
            capabilities
                .extensions
                .get_or_insert_with(Default::default)
                .insert(
                    rmcp::model::TASKS_EXTENSION_ID.to_string(),
                    rmcp::model::JsonObject::new(),
                );
        }
        let info =
            rmcp::model::Implementation::new(self.config.name.clone(), self.config.version.clone());
        let config = rmcp::model::ServerConfig::new(capabilities).with_server_info(info);
        match &self.config.instructions {
            Some(inst) => config.with_instructions(inst.clone()),
            None => config,
        }
    }

    fn supported_protocol_versions(
        &self,
    ) -> std::borrow::Cow<'static, [rmcp::model::ProtocolVersion]> {
        static VERSIONS: [rmcp::model::ProtocolVersion; 5] = [
            rmcp::model::ProtocolVersion::V_2024_11_05,
            rmcp::model::ProtocolVersion::V_2025_03_26,
            rmcp::model::ProtocolVersion::V_2025_06_18,
            rmcp::model::ProtocolVersion::V_2025_11_25,
            rmcp::model::ProtocolVersion::V_2026_07_28,
        ];
        std::borrow::Cow::from(&VERSIONS[..])
    }

    async fn list_tools(
        &self,
        request: Option<PaginatedRequestParams>,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ListToolsResult, McpError> {
        let all: Vec<Tool> = self
            .registry
            .tools_snapshot()
            .iter()
            .filter(|entry| entry.enabled)
            .map(Self::tool_to_rmcp)
            .collect();
        let (tools, next_cursor) =
            paginate_slice(&all, cursor_of(&request), self.config.pagination.page_size)?;
        Ok(ListToolsResult {
            result_type: Some(rmcp::model::ResultType::COMPLETE),
            tools,
            next_cursor,
            ttl_ms: None,
            cache_scope: None,
            meta: None,
        })
    }

    async fn call_tool(
        &self,
        params: CallToolRequestParams,
        ctx: RequestContext<RoleServer>,
    ) -> Result<CallToolResponse, McpError> {
        let started = Instant::now();
        let Some(entry) = self.registry.get_tool(&params.name) else {
            return Ok(CallToolResponse::Complete(CallToolResult::error(vec![
                ContentBlock::text(format!("tool_not_found: {}", params.name)),
            ])));
        };
        if !entry.enabled {
            return Ok(CallToolResponse::Complete(CallToolResult::error(vec![
                ContentBlock::text(format!("tool_disabled: {}", params.name)),
            ])));
        }

        let mut args: Value = Value::Object(params.arguments.clone().unwrap_or_default());
        if args.is_null() {
            args = json!({});
        }
        // MRTR 回填：把 input_responses 合并进 arguments（通用处理，不限定工具名）。
        if let Some(responses) = params.input_responses.clone() {
            if let Value::Object(map) = &mut args {
                for (k, v) in responses.clone() {
                    map.insert(k, v);
                }
            }
        }

        // rmcp 在分发前会把请求的 `_meta` 换出到 `RequestContext.meta`（params.meta 置空），
        // 因此这里以 `ctx.meta` 为主，并合并 params.meta 以兼容进程内直调。
        let mut meta_map: Map<String, Value> = match serde_json::to_value(&ctx.meta.0) {
            Ok(Value::Object(map)) => map,
            _ => Map::new(),
        };
        if let Some(m) = params.meta.as_ref() {
            if let Ok(Value::Object(map)) = serde_json::to_value(m) {
                for (k, v) in map {
                    meta_map.entry(k).or_insert(v);
                }
            }
        }
        let progress_token = ctx
            .meta
            .get_progress_token()
            .or_else(|| params.meta.as_ref().and_then(|m| m.get_progress_token()));
        let protocol_version = ctx.protocol_version().map(|v| v.as_str().to_string());
        let (client_name, client_version) = match ctx.client_info() {
            Some(info) => (Some(info.name.clone()), Some(info.version.clone())),
            None => (None, None),
        };
        let input_responses_val = params
            .input_responses
            .clone()
            .map(|m| serde_json::to_value(m).unwrap_or(Value::Null));

        let info = CallInfo {
            tool_name: entry.name.clone(),
            request_id: request_id_string(&ctx.id),
            client_name,
            client_version,
            protocol_version,
            meta_map,
            progress_token,
            input_responses: input_responses_val,
            request_state: params.request_state.clone(),
            peer: Some(ctx.peer.clone()),
            elicitation_enabled: self.config.elicitation_enabled,
            logging_enabled: self.config.logging.enabled,
            log_level: self.log_level.clone(),
        };
        #[cfg(feature = "tasks")]
        let client_supports_tasks = ctx
            .client_capabilities()
            .map(|caps| caps.supports_tasks())
            .unwrap_or(false);

        #[cfg(feature = "tasks")]
        {
            // ---- 任务路径：tasks.enabled 且客户端声明 tasks 能力时，把本次 tools/call 物化为任务 ----
            if self.config.tasks.enabled && client_supports_tasks {
                // 任务执行同样受 maxConcurrent 上限约束；无可用任务槽位时拒绝创建任务。
                let task_permit = self
                    .task_gate
                    .try_acquire()
                    .map_err(|()| McpError::internal_error("max_concurrent_reached", None))?;
                let registry_entry = entry.clone();
                let args_for_task = args.clone();
                let info_for_task = Arc::new(info);
                #[cfg(feature = "metrics")]
                let metrics = self.metrics.clone();
                #[cfg(feature = "audit")]
                let audit = self.audit.clone();
                let config = self.config.clone();
                let options = TaskOptions::new()
                    .with_poll_interval_ms(self.config.tasks.poll_interval_ms)
                    .with_ttl_ms(self.config.tasks.ttl_ms);
                let task = self.tasks.spawn(options, move |task_ctx: TaskContext| {
                    Box::pin(async move {
                        // 许可随任务未来存活，任务结束（完成/失败/取消/超时）后释放。
                        let _permit = task_permit;
                        let task_id = task_ctx.task_id().to_string();
                        let cancel = CancellationToken::new();
                        let ctx_for_tool = info_for_task.make_ctx(
                            Some(task_id.clone()),
                            cancel.clone(),
                            Some(task_ctx.clone()),
                        );
                        let run = registry_entry.call_with_context(args_for_task, ctx_for_tool);
                        tokio::pin!(run);
                        let started = Instant::now();
                        let result = tokio::select! {
                            biased;
                            r = &mut run => r,
                            _ = task_ctx.cancelled() => {
                                cancel.cancel();
                                run.await
                            }
                        };
                        let duration_ms = started.elapsed().as_millis() as u64;
                        let outcome = match &result {
                            _ if cancel.is_cancelled() || task_ctx.is_cancel_requested() => {
                                ToolOutcome::Cancelled
                            }
                            Ok(CallToolResponse::Complete(r)) if r.is_error == Some(true) => {
                                ToolOutcome::Error
                            }
                            Ok(_) => ToolOutcome::Ok,
                            Err(_) => ToolOutcome::Error,
                        };
                        #[cfg(feature = "metrics")]
                        metrics.record_tool_call(&registry_entry.name, outcome, duration_ms);
                        #[cfg(feature = "audit")]
                        let _ = &audit;
                        #[cfg(feature = "audit")]
                        audit.record(AuditEntry {
                            seq: 0,
                            ts_ms: 0,
                            kind: "tool".to_string(),
                            outcome: match outcome {
                                ToolOutcome::Ok => "ok",
                                ToolOutcome::Error => "error",
                                ToolOutcome::Cancelled => "cancelled",
                            }
                            .to_string(),
                            status: None,
                            method: Some("tools/call".to_string()),
                            path: None,
                            tool: Some(registry_entry.name.clone()),
                            principal: None,
                            detail: Some(format!("task:{task_id}")),
                            duration_ms,
                        });
                        let _ = &config;
                        if outcome == ToolOutcome::Cancelled {
                            return Err(TaskExit::Cancelled);
                        }
                        match result {
                            Ok(CallToolResponse::Complete(result)) => Ok(result),
                            Ok(_) => Err(TaskExit::Error(McpError::internal_error(
                                "task_unsupported_response",
                                None,
                            ))),
                            Err(msg) => Ok(CallToolResult::error(vec![ContentBlock::text(msg)])),
                        }
                    })
                });
                #[cfg(feature = "metrics")]
                self.metrics.record_task_created();
                #[cfg(feature = "audit")]
                self.audit.record(AuditEntry {
                    seq: 0,
                    ts_ms: 0,
                    kind: "tool".to_string(),
                    outcome: "ok".to_string(),
                    status: None,
                    method: Some("tools/call".to_string()),
                    path: None,
                    tool: Some(entry.name.clone()),
                    principal: None,
                    detail: Some(format!("task_created:{}", task.task_id)),
                    duration_ms: started.elapsed().as_millis() as u64,
                });
                return Ok(CallToolResponse::Task(CreateTaskResult::new(task)));
            }
        }

        // ---- 同步路径 ----
        let cancel = ctx.ct.child_token();
        let tool_ctx = info.make_ctx(None, cancel.clone(), None);
        let tool_name = entry.name.clone();
        let result = entry.call_with_context(args, tool_ctx).await;
        let duration_ms = started.elapsed().as_millis() as u64;
        match result {
            Ok(response) => {
                let outcome = match &response {
                    CallToolResponse::Complete(r) if r.is_error == Some(true) => ToolOutcome::Error,
                    _ => ToolOutcome::Ok,
                };
                let cancelled = cancel.is_cancelled();
                let outcome = if cancelled {
                    ToolOutcome::Cancelled
                } else {
                    outcome
                };
                self.record_tool_outcome(
                    &tool_name,
                    outcome,
                    duration_ms,
                    if cancelled { "cancelled" } else { "" },
                );
                Ok(response)
            }
            Err(msg) => {
                if cancel.is_cancelled() {
                    self.record_tool_outcome(
                        &tool_name,
                        ToolOutcome::Cancelled,
                        duration_ms,
                        "cancelled",
                    );
                    Ok(CallToolResponse::Complete(CallToolResult::error(vec![
                        ContentBlock::text("request_cancelled"),
                    ])))
                } else {
                    self.record_tool_outcome(&tool_name, ToolOutcome::Error, duration_ms, &msg);
                    Ok(CallToolResponse::Complete(CallToolResult::error(vec![
                        ContentBlock::text(msg),
                    ])))
                }
            }
        }
    }

    async fn list_resources(
        &self,
        request: Option<PaginatedRequestParams>,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ListResourcesResult, McpError> {
        let all: Vec<Resource> = self
            .registry
            .list_resources()
            .into_iter()
            .map(|r| {
                let mut resource = Resource::new(r.uri, r.name);
                resource.title = r.title;
                resource.description = r.description;
                resource.mime_type = r.mime_type;
                resource
            })
            .collect();
        let (resources, next_cursor) =
            paginate_slice(&all, cursor_of(&request), self.config.pagination.page_size)?;
        Ok(ListResourcesResult {
            result_type: Some(rmcp::model::ResultType::COMPLETE),
            resources,
            next_cursor,
            ttl_ms: None,
            cache_scope: None,
            meta: None,
        })
    }

    async fn read_resource(
        &self,
        params: ReadResourceRequestParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ReadResourceResponse, McpError> {
        match self.registry.read_resource(&params.uri) {
            Some(reg) => {
                let contents = ResourceContents::text(reg.content, reg.uri.clone())
                    .with_mime_type(reg.mime_type.unwrap_or_else(|| "text/plain".to_string()));
                Ok(ReadResourceResponse::Complete(ReadResourceResult::new(
                    vec![contents],
                )))
            }
            None => Err(McpError::invalid_params(
                format!("resource_not_found: {}", params.uri),
                None,
            )),
        }
    }

    async fn list_resource_templates(
        &self,
        request: Option<PaginatedRequestParams>,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ListResourceTemplatesResult, McpError> {
        let all: Vec<ResourceTemplate> = self
            .registry
            .list_templates()
            .into_iter()
            .map(|t| {
                let mut template = ResourceTemplate::new(t.uri_template, t.name);
                template.title = t.title;
                template.description = t.description;
                template.mime_type = t.mime_type;
                template
            })
            .collect();
        let (resource_templates, next_cursor) =
            paginate_slice(&all, cursor_of(&request), self.config.pagination.page_size)?;
        Ok(ListResourceTemplatesResult {
            result_type: Some(rmcp::model::ResultType::COMPLETE),
            resource_templates,
            next_cursor,
            ttl_ms: None,
            cache_scope: None,
            meta: None,
        })
    }

    async fn list_prompts(
        &self,
        request: Option<PaginatedRequestParams>,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ListPromptsResult, McpError> {
        let all: Vec<rmcp::model::Prompt> = self
            .registry
            .list_prompts()
            .into_iter()
            .map(|p| {
                let arguments: Vec<rmcp::model::PromptArgument> = p
                    .arguments
                    .iter()
                    .filter_map(|a| serde_json::from_value(a.clone()).ok())
                    .collect();
                let mut prompt = rmcp::model::Prompt::from_raw(
                    p.name.clone(),
                    p.description.clone(),
                    Some(arguments),
                );
                prompt.title = p.title;
                prompt
            })
            .collect();
        let (prompts, next_cursor) =
            paginate_slice(&all, cursor_of(&request), self.config.pagination.page_size)?;
        Ok(ListPromptsResult {
            result_type: Some(rmcp::model::ResultType::COMPLETE),
            prompts,
            next_cursor,
            ttl_ms: None,
            cache_scope: None,
            meta: None,
        })
    }

    async fn get_prompt(
        &self,
        params: GetPromptRequestParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<GetPromptResponse, McpError> {
        match self.registry.get_prompt(&params.name) {
            Some(reg) => {
                let messages = reg
                    .messages
                    .into_iter()
                    .map(|(role, text)| {
                        let role = match role.as_str() {
                            "assistant" => rmcp::model::Role::Assistant,
                            _ => rmcp::model::Role::User,
                        };
                        PromptMessage::new_text(role, text)
                    })
                    .collect();
                Ok(GetPromptResponse::Complete(
                    GetPromptResult::new(messages)
                        .with_description(reg.description.unwrap_or_default()),
                ))
            }
            None => Err(McpError::invalid_params(
                format!("prompt_not_found: {}", params.name),
                None,
            )),
        }
    }

    async fn complete(
        &self,
        params: CompleteRequestParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<CompleteResult, McpError> {
        let (ref_kind, ref_name) = match params.r#ref {
            Reference::Prompt(p) => ("prompt", p.name),
            Reference::Resource(r) => ("resource", r.uri),
            _ => return Err(McpError::invalid_params("unsupported reference type", None)),
        };
        let prefix = params.argument.value;
        let values = self.registry.complete(ref_kind, &ref_name, &prefix);
        let info = rmcp::model::CompletionInfo::with_all_values(values)
            .map_err(|e| McpError::invalid_params(e, None))?;
        Ok(CompleteResult::new(info))
    }

    async fn set_level(
        &self,
        request: SetLevelRequestParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        // 0 = 未设置；1..=8 对应 Debug..=Emergency（避免 Debug=0 与未设置混淆）。
        self.log_level
            .store(level_rank(&request.level) + 1, Ordering::Relaxed);
        Ok(())
    }

    async fn subscribe(
        &self,
        request: SubscribeRequestParams,
        ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        if self.registry.read_resource(&request.uri).is_none() {
            return Err(McpError::invalid_params(
                format!("resource_not_found: {}", request.uri),
                None,
            ));
        }
        let Some(key) = peer_key(&ctx.peer) else {
            return Err(McpError::internal_error("session_unavailable", None));
        };
        self.legacy_subscriptions
            .lock()
            .expect("subscriptions lock poisoned")
            .entry(key)
            .or_default()
            .insert(request.uri);
        Ok(())
    }

    async fn unsubscribe(
        &self,
        request: UnsubscribeRequestParams,
        ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        let Some(key) = peer_key(&ctx.peer) else {
            return Ok(());
        };
        let mut subs = self
            .legacy_subscriptions
            .lock()
            .expect("subscriptions lock poisoned");
        if let Some(uris) = subs.get_mut(&key) {
            uris.remove(&request.uri);
            if uris.is_empty() {
                subs.remove(&key);
            }
        }
        Ok(())
    }

    fn accepted_subscription_filter(
        &self,
        requested: &SubscriptionFilter,
    ) -> Option<SubscriptionFilter> {
        let mut accepted = SubscriptionFilter::new();
        accepted.tools_list_changed = requested.tools_list_changed.filter(|v| *v);
        accepted.prompts_list_changed = requested.prompts_list_changed.filter(|v| *v);
        accepted.resources_list_changed = requested.resources_list_changed.filter(|v| *v);
        accepted.resource_subscriptions = requested.resource_subscriptions.clone().map(|uris| {
            uris.into_iter()
                .filter(|uri| self.registry.read_resource(uri).is_some())
                .collect::<Vec<String>>()
        });
        accepted.resource_subscriptions = accepted
            .resource_subscriptions
            .filter(|uris| !uris.is_empty());
        Some(accepted)
    }

    async fn listen(&self, context: SubscriptionContext) -> Result<(), McpError> {
        let mut changes = self.registry.subscribe_changes();
        let mut updates = self.registry.subscribe_resource_updates();
        let sink = context.sink().clone();
        loop {
            tokio::select! {
                _ = context.cancelled() => return Ok(()),
                change = changes.recv() => {
                    let change = match change {
                        Ok(change) => change,
                        Err(RecvError::Lagged(_)) => continue,
                        Err(RecvError::Closed) => return Ok(()),
                    };
                    let result = match change {
                        RegistryChange::Tools => sink.notify_tool_list_changed().await,
                        RegistryChange::Prompts => sink.notify_prompt_list_changed().await,
                        RegistryChange::Resources => sink.notify_resource_list_changed().await,
                    };
                    match result {
                        Ok(()) => {
                            #[cfg(feature = "metrics")]
                            self.metrics.record_notification_sent()
                        }
                        Err(SubscriptionSendError::SubscriptionClosed) => return Ok(()),
                        Err(_) => {}
                    }
                }
                uri = updates.recv() => {
                    let uri = match uri {
                        Ok(uri) => uri,
                        Err(RecvError::Lagged(_)) => continue,
                        Err(RecvError::Closed) => return Ok(()),
                    };
                    let subscribed = sink
                        .accepted()
                        .resource_subscriptions
                        .as_ref()
                        .is_some_and(|uris| uris.contains(&uri));
                    if subscribed {
                        match sink.notify_resource_updated(uri).await {
                            Ok(()) => {
                                #[cfg(feature = "metrics")]
                                self.metrics.record_notification_sent()
                            }
                            Err(SubscriptionSendError::SubscriptionClosed) => return Ok(()),
                            Err(_) => {}
                        }
                    }
                }
            }
        }
    }

    async fn on_initialized(&self, context: NotificationContext<RoleServer>) {
        self.register_peer(&context.peer);
    }

    async fn on_cancelled(
        &self,
        _notification: CancelledNotificationParam,
        _context: NotificationContext<RoleServer>,
    ) {
        // rmcp 在派发前已取消对应请求的 `RequestContext.ct`；工具通过 ToolContext::is_cancelled 感知。
    }

    async fn on_progress(
        &self,
        _notification: ProgressNotificationParam,
        _context: NotificationContext<RoleServer>,
    ) {
        // 客户端进度通知（如长任务取消前的进度回流）仅观测，不改变服务端状态。
    }

    #[cfg(feature = "tasks")]
    async fn get_task(
        &self,
        params: GetTaskParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<GetTaskResult, McpError> {
        if !self.config.tasks.enabled {
            return Err(McpError::method_not_found::<rmcp::model::GetTaskMethod>());
        }
        Ok(GetTaskResult::new(self.tasks.get_task(&params.task_id)?))
    }

    #[cfg(feature = "tasks")]
    async fn update_task(
        &self,
        params: UpdateTaskParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        if !self.config.tasks.enabled {
            return Err(McpError::method_not_found::<rmcp::model::UpdateTaskMethod>());
        }
        self.tasks
            .update_task(&params.task_id, params.input_responses)
    }

    #[cfg(feature = "tasks")]
    async fn cancel_task(
        &self,
        params: CancelTaskParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        if !self.config.tasks.enabled {
            return Err(McpError::method_not_found::<rmcp::model::CancelTaskMethod>());
        }
        self.tasks.cancel_task(&params.task_id)
    }
}

impl EgmHandler {
    /// 当前日志级别（未调用 `logging/setLevel` 时为 `None`，等价于放行全部级别）。
    pub fn logger_level(&self) -> Option<rmcp::model::LoggingLevel> {
        match self.log_level.load(Ordering::Relaxed) {
            0 => None,
            rank => Some(match rank {
                1 => rmcp::model::LoggingLevel::Debug,
                2 => rmcp::model::LoggingLevel::Info,
                3 => rmcp::model::LoggingLevel::Notice,
                4 => rmcp::model::LoggingLevel::Warning,
                5 => rmcp::model::LoggingLevel::Error,
                6 => rmcp::model::LoggingLevel::Critical,
                7 => rmcp::model::LoggingLevel::Alert,
                _ => rmcp::model::LoggingLevel::Emergency,
            }),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn cursor_roundtrip_and_invalid() {
        let cursor = encode_cursor(4);
        assert_eq!(decode_cursor(&cursor).unwrap(), 4);
        assert!(decode_cursor("not-base64!!").is_err());
        assert!(
            decode_cursor(&base64::engine::general_purpose::URL_SAFE_NO_PAD.encode("x:1")).is_err()
        );
    }

    #[test]
    fn paginate_walks_all_pages_in_order() {
        let items: Vec<u32> = (0..5).collect();
        let (page1, c1) = paginate_slice(&items, None, 2).unwrap();
        assert_eq!(page1, vec![0, 1]);
        let c1 = c1.expect("next cursor");
        let (page2, c2) = paginate_slice(&items, Some(&c1), 2).unwrap();
        assert_eq!(page2, vec![2, 3]);
        let c2 = c2.expect("next cursor");
        let (page3, c3) = paginate_slice(&items, Some(&c2), 2).unwrap();
        assert_eq!(page3, vec![4]);
        assert!(c3.is_none());
        // 不分页
        let (all, none) = paginate_slice(&items, None, 0).unwrap();
        assert_eq!(all, items);
        assert!(none.is_none());
        // 越界游标
        assert!(paginate_slice(&items, Some(&encode_cursor(99)), 2).is_err());
    }
}
