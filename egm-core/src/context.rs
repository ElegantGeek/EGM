//! 工具执行上下文：在**不改变旧 [`crate::ToolHandler`] 签名**的前提下，把请求级能力暴露给工具实现。
//!
//! 通过 [`ContextToolHandler`] 注册的工具会拿到 [`ToolContext`]，可以使用：
//!
//! - 进度通知：`report_progress`（仅在 `tools/call` 携带 `_meta.progressToken` 时发送 `notifications/progress`）；
//! - 协作取消：`is_cancelled` / `cancelled`（`notifications/cancelled` 或 `tasks/cancel` 触发）；
//! - 结构化日志：`log`（受 `logging/setLevel` 与服务端 `logging.enabled` 约束，发 `notifications/message`）；
//! - elicitation / sampling / roots（协议版本 < `2026-07-28`）：`elicit` / `sample` / `list_roots`；
//! - 多轮请求（协议版本 `2026-07-28`）：通过 [`input_required`] 与 [`elicitation_request`] / [`sampling_request`] /
//!   [`roots_request`] 返回 `resultType: "input_required"`，客户端回填的 `inputResponses` 与 `requestState`
//!   在重试时分别由 `input_responses()` / `request_state()` 读取。
//!
//! 安全边界：`elicitation.enabled=false` 时 `elicit()` 明确返回 `elicitation_disabled`；
//! 旧协议不允许服务端发起的场景（`2026-07-28`）下 `sample()` / `list_roots()` / `elicit()` 返回
//! `*_requires_input_required` 错误，提示改用 MRTR 路径。

use std::future::Future;
use std::pin::Pin;
use std::sync::Arc;
use std::sync::atomic::{AtomicU8, Ordering};

use rmcp::model::{
    CallToolResponse, ContentBlock, CreateMessageRequestParams, CreateMessageResult, ElicitResult,
    InputRequest, InputRequests, InputRequiredResult, ListRootsResult, LoggingLevel,
    LoggingMessageNotificationParam, ProgressNotificationParam, ProgressToken,
};
use rmcp::service::{Peer, RoleServer};
use rmcp::task_manager::TaskContext;
use serde_json::{Map, Value, json};
use tokio_util::sync::CancellationToken;

/// 带上下文的工具执行结果 Future：可以返回完整工具结果、`input_required`（MRTR）或任务响应。
pub type ContextToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResponse, String>> + Send>>;

/// 带上下文的工具处理器：`Fn(arguments, context) -> ContextToolFuture`。
pub type ContextToolHandler = Arc<dyn Fn(Value, ToolContext) -> ContextToolFuture + Send + Sync>;

pub(crate) fn level_rank(level: &LoggingLevel) -> u8 {
    match level {
        LoggingLevel::Debug => 0,
        LoggingLevel::Info => 1,
        LoggingLevel::Notice => 2,
        LoggingLevel::Warning => 3,
        LoggingLevel::Error => 4,
        LoggingLevel::Critical => 5,
        LoggingLevel::Alert => 6,
        LoggingLevel::Emergency => 7,
    }
}

pub(crate) struct ToolContextInner {
    pub tool_name: String,
    pub request_id: String,
    pub client_name: Option<String>,
    pub client_version: Option<String>,
    pub protocol_version: Option<String>,
    pub meta: Map<String, Value>,
    pub progress_token: Option<ProgressToken>,
    pub task_id: Option<String>,
    pub cancelled: CancellationToken,
    pub input_responses: Option<Value>,
    pub request_state: Option<String>,
    pub peer: Option<Peer<RoleServer>>,
    pub elicitation_enabled: bool,
    pub logging_enabled: bool,
    pub log_level: Arc<AtomicU8>,
    pub task_ctx: Option<TaskContext>,
}

/// 工具执行上下文。`Clone` 廉价（内部 `Arc`），可在异步任务间传递。
#[derive(Clone)]
pub struct ToolContext {
    inner: Arc<ToolContextInner>,
}

impl std::fmt::Debug for ToolContext {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        f.debug_struct("ToolContext")
            .field("tool_name", &self.inner.tool_name)
            .field("request_id", &self.inner.request_id)
            .field("has_progress_token", &self.inner.progress_token.is_some())
            .field("task_id", &self.inner.task_id)
            .field("protocol_version", &self.inner.protocol_version)
            .finish()
    }
}

impl ToolContext {
    #[allow(clippy::too_many_arguments)]
    pub(crate) fn new(
        tool_name: String,
        request_id: String,
        client_name: Option<String>,
        client_version: Option<String>,
        protocol_version: Option<String>,
        meta: Map<String, Value>,
        progress_token: Option<ProgressToken>,
        task_id: Option<String>,
        cancelled: CancellationToken,
        input_responses: Option<Value>,
        request_state: Option<String>,
        peer: Option<Peer<RoleServer>>,
        elicitation_enabled: bool,
        logging_enabled: bool,
        log_level: Arc<AtomicU8>,
        task_ctx: Option<TaskContext>,
    ) -> Self {
        Self {
            inner: Arc::new(ToolContextInner {
                tool_name,
                request_id,
                client_name,
                client_version,
                protocol_version,
                meta,
                progress_token,
                task_id,
                cancelled,
                input_responses,
                request_state,
                peer,
                elicitation_enabled,
                logging_enabled,
                log_level,
                task_ctx,
            }),
        }
    }

    /// 当前工具名。
    pub fn tool_name(&self) -> &str {
        &self.inner.tool_name
    }

    /// 当前 JSON-RPC 请求 id 的字符串形式（数字 id 为十进制文本）。
    pub fn request_id(&self) -> &str {
        &self.inner.request_id
    }

    /// 客户端实现名称（`initialize.clientInfo.name`，旧协议回退到会话信息）。
    pub fn client_name(&self) -> Option<&str> {
        self.inner.client_name.as_deref()
    }

    /// 客户端实现版本。
    pub fn client_version(&self) -> Option<&str> {
        self.inner.client_version.as_deref()
    }

    /// 当前请求协商的协议版本（如 `2025-11-25` / `2026-07-28`）。
    pub fn protocol_version(&self) -> Option<&str> {
        self.inner.protocol_version.as_deref()
    }

    /// 请求 `_meta` 对象（始终存在，可能为空）。
    pub fn meta(&self) -> &Map<String, Value> {
        &self.inner.meta
    }

    /// 请求携带的进度令牌（`_meta.progressToken`）。
    pub fn progress_token(&self) -> Option<&ProgressToken> {
        self.inner.progress_token.as_ref()
    }

    /// 是否可发送进度通知（仅在带进度令牌且存在活跃会话时为真）。
    pub fn supports_progress(&self) -> bool {
        self.inner.progress_token.is_some() && self.inner.peer.is_some()
    }

    /// 任务模式下的任务 id（`tasks.enabled=true` 且客户端声明 tasks 能力时存在）。
    pub fn task_id(&self) -> Option<&str> {
        self.inner.task_id.as_deref()
    }

    /// 任务模式下的 rmcp 任务上下文（`tasks/get` 的 `input_required` 流程用）。
    pub fn task_context(&self) -> Option<&TaskContext> {
        self.inner.task_ctx.as_ref()
    }

    /// 任务模式下向客户端发起输入请求并等待 `tasks/update` 回填（`input_required` → `tasks/update`）。
    ///
    /// `request` 为完整 JSON-RPC 请求对象（如 [`elicitation_request`] 产出的对象）。
    pub async fn request_task_input(&self, key: &str, request: Value) -> Result<Value, String> {
        let Some(task_ctx) = &self.inner.task_ctx else {
            return Err("task_context_unavailable".to_string());
        };
        let req: InputRequest =
            serde_json::from_value(request).map_err(|e| format!("invalid_input_request: {e}"))?;
        task_ctx
            .request_input(key, req)
            .await
            .map_err(|exit| format!("task_input_failed: {exit:?}"))
    }

    /// 请求是否已被取消。
    pub fn is_cancelled(&self) -> bool {
        self.inner.cancelled.is_cancelled()
    }

    /// 取消令牌克隆：可在 `tokio::select!` 中等待 `token.cancelled()`。
    pub fn cancelled(&self) -> CancellationToken {
        self.inner.cancelled.clone()
    }

    /// MRTR 重试请求带回的 `inputResponses`（原始 JSON 对象，缺失时为 `None`）。
    pub fn input_responses(&self) -> Option<&Value> {
        self.inner.input_responses.as_ref()
    }

    /// MRTR 重试请求回显的 `requestState`。
    pub fn request_state(&self) -> Option<&str> {
        self.inner.request_state.as_deref()
    }

    /// 发送一条进度通知；未携带进度令牌或发送失败返回 `false`。
    pub async fn report_progress(
        &self,
        progress: f64,
        total: Option<f64>,
        message: Option<&str>,
    ) -> bool {
        let (Some(token), Some(peer)) = (self.inner.progress_token.clone(), &self.inner.peer)
        else {
            return false;
        };
        let mut param = ProgressNotificationParam::new(token, progress);
        param.total = total;
        param.message = message.map(str::to_string);
        peer.notify_progress(param).await.is_ok()
    }

    /// 发送一条结构化日志通知（`notifications/message`）；被 `logging.enabled` 或当前级别过滤时返回 `false`。
    pub async fn log(&self, level: LoggingLevel, message: impl Into<String>) -> bool {
        if !self.inner.logging_enabled {
            return false;
        }
        // 0 = 未设置（全部放行）；1..=8 对应 Debug..=Emergency。
        let threshold = self.inner.log_level.load(Ordering::Relaxed);
        if level_rank(&level) + 1 < threshold {
            return false;
        }
        let Some(peer) = &self.inner.peer else {
            return false;
        };
        let mut param = LoggingMessageNotificationParam::new(level, Value::String(message.into()));
        param.logger = Some("egm".to_string());
        peer.notify_logging_message(param).await.is_ok()
    }

    /// 是否启用 elicitation（服务端 `elicitation.enabled`）。
    pub fn elicitation_enabled(&self) -> bool {
        self.inner.elicitation_enabled
    }

    /// 旧协议（< `2026-07-28`）服务端主动 elicitation：发送 `elicitation/create` 等待客户端应答。
    ///
    /// `requested_schema` 为表单 JSON Schema（`{"type":"object","properties":{...},"required":[...]}`）。
    /// 失败返回稳定前缀错误：`elicitation_disabled` / `elicitation_requires_input_required` /
    /// `elicitation_invalid_schema` / `elicitation_failed` / `no_active_session`。
    pub async fn elicit(
        &self,
        message: &str,
        requested_schema: Value,
    ) -> Result<ElicitResult, String> {
        if !self.inner.elicitation_enabled {
            return Err("elicitation_disabled".to_string());
        }
        let Some(peer) = &self.inner.peer else {
            return Err("no_active_session".to_string());
        };
        if is_modern_protocol(&self.inner.protocol_version, peer) {
            return Err("elicitation_requires_input_required".to_string());
        }
        let params: rmcp::model::ElicitRequestParams = serde_json::from_value(json!({
            "mode": "form",
            "message": message,
            "requestedSchema": requested_schema,
        }))
        .map_err(|e| format!("elicitation_invalid_schema: {e}"))?;
        peer.create_elicitation(params)
            .await
            .map_err(|e| format!("elicitation_failed: {e}"))
    }

    /// 旧协议（< `2026-07-28`）服务端主动 sampling：发送 `sampling/createMessage`。
    ///
    /// 需要客户端声明 `sampling` 能力；失败返回 `sampling_requires_input_required` / `sampling_failed`。
    pub async fn sample(
        &self,
        params: CreateMessageRequestParams,
    ) -> Result<CreateMessageResult, String> {
        let Some(peer) = &self.inner.peer else {
            return Err("no_active_session".to_string());
        };
        if is_modern_protocol(&self.inner.protocol_version, peer) {
            return Err("sampling_requires_input_required".to_string());
        }
        peer.create_message(params)
            .await
            .map_err(|e| format!("sampling_failed: {e}"))
    }

    /// 旧协议（< `2026-07-28`）服务端查询 roots：发送 `roots/list`。
    pub async fn list_roots(&self) -> Result<ListRootsResult, String> {
        let Some(peer) = &self.inner.peer else {
            return Err("no_active_session".to_string());
        };
        if is_modern_protocol(&self.inner.protocol_version, peer) {
            return Err("roots_requires_input_required".to_string());
        }
        peer.list_roots()
            .await
            .map_err(|e| format!("roots_failed: {e}"))
    }
}

fn is_modern_protocol(protocol_version: &Option<String>, _peer: &Peer<RoleServer>) -> bool {
    // 2026-07-28 起服务端不得再主动发起 sampling/roots/elicitation 请求，改走 MRTR。
    protocol_version
        .as_deref()
        .is_some_and(|v| v >= "2026-07-28")
}

/// 构造一条 `elicitation/create` 输入请求（用于 `2026-07-28` 的 MRTR 返回）。
pub fn elicitation_request(key: &str, message: &str, requested_schema: Value) -> (String, Value) {
    (
        key.to_string(),
        json!({
            "method": "elicitation/create",
            "params": {
                "mode": "form",
                "message": message,
                "requestedSchema": requested_schema,
            }
        }),
    )
}

/// 构造一条 `sampling/createMessage` 输入请求（用于 `2026-07-28` 的 MRTR 返回）。
pub fn sampling_request(
    key: &str,
    params: &CreateMessageRequestParams,
) -> Result<(String, Value), String> {
    let params =
        serde_json::to_value(params).map_err(|e| format!("sampling_invalid_params: {e}"))?;
    Ok((
        key.to_string(),
        json!({ "method": "sampling/createMessage", "params": params }),
    ))
}

/// 构造一条 `roots/list` 输入请求（用于 `2026-07-28` 的 MRTR 返回）。
pub fn roots_request(key: &str) -> (String, Value) {
    (key.to_string(), json!({ "method": "roots/list" }))
}

/// 把若干 `(key, request)` 组装为 [`CallToolResponse::InputRequired`]。
///
/// `request` 需为完整 JSON-RPC 请求对象（`{"method":"elicitation/create","params":{...}}` 等），
/// 推荐配合 [`elicitation_request`] / [`sampling_request`] / [`roots_request`] 使用。
/// 组装失败时退化为带 `input_requests_invalid` 文本的工具错误结果，不会 panic。
pub fn input_required(
    requests: Vec<(String, Value)>,
    request_state: Option<String>,
) -> CallToolResponse {
    let map: Map<String, Value> = requests.into_iter().collect();
    match serde_json::from_value::<InputRequests>(Value::Object(map)) {
        Ok(reqs) => {
            CallToolResponse::InputRequired(InputRequiredResult::new(Some(reqs), request_state))
        }
        Err(e) => CallToolResponse::Complete(rmcp::model::CallToolResult::error(vec![
            ContentBlock::text(format!("input_requests_invalid: {e}")),
        ])),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn level_ranks_are_ordered() {
        assert!(level_rank(&LoggingLevel::Debug) < level_rank(&LoggingLevel::Info));
        assert!(level_rank(&LoggingLevel::Warning) < level_rank(&LoggingLevel::Error));
        assert_eq!(level_rank(&LoggingLevel::Emergency), 7);
    }

    #[test]
    fn input_required_builds_mrtr_result() {
        let response = input_required(
            vec![
                elicitation_request(
                    "confirm",
                    "确认继续？",
                    json!({"type":"object","properties":{"ok":{"type":"boolean"}}}),
                ),
                roots_request("roots"),
            ],
            Some("state-1".to_string()),
        );
        match response {
            CallToolResponse::InputRequired(result) => {
                assert_eq!(result.request_state.as_deref(), Some("state-1"));
                let requests = result.input_requests.expect("inputRequests");
                assert!(requests.contains_key("confirm"));
                assert!(requests.contains_key("roots"));
            }
            other => panic!("expected input_required, got {other:?}"),
        }
    }

    #[test]
    fn input_required_rejects_unknown_request_kind() {
        let response = input_required(vec![("bad".into(), json!({"method":"ping"}))], None);
        match response {
            CallToolResponse::Complete(result) => {
                assert_eq!(result.is_error, Some(true));
            }
            other => panic!("expected degraded error result, got {other:?}"),
        }
    }
}
