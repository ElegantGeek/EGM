// 日志（logging）能力在 rmcp 3.16 被 SEP-2577 标记 deprecated，
// 这里保留实现以兼容旧客户端；新代码不应依赖本模块的日志级别接口。
#![allow(deprecated)]

//! EGM 协议处理器：把动态注册表映射为 rmcp `ServerHandler`。
//!
//! 协议方法覆盖 SPEC §5；元工具（`egm_server_status`、`egm_audit_tail`）由 Core 内置，
//! 可经 `metaTools` 配置关闭。

use std::collections::{BTreeMap, HashSet};
use std::net::SocketAddr;
use std::sync::{Arc, Mutex};
use std::time::Instant;

use rmcp::ErrorData as McpError;
use rmcp::model::{
    CallToolRequestParams, CallToolResponse, CompleteRequestParams, CompleteResult,
    GetPromptRequestParams, GetPromptResponse, GetPromptResult, GetTaskParams, GetTaskResult,
    InputRequiredResult, ListPromptsResult, ListResourceTemplatesResult, ListResourcesResult,
    ListToolsResult, PromptMessage, ReadResourceRequestParams, ReadResourceResponse,
    ReadResourceResult, Reference, Resource, ResourceContents, ResourceTemplate,
    SetLevelRequestParams, Task, TaskPayload, Tool, UpdateTaskParams, CancelTaskParams,
    DetailedTask, TaskStatus, InputRequests,
};
use rmcp::service::RequestContext;
use rmcp::RoleServer;
use rmcp::ServerHandler;
use serde_json::{json, Map, Value};

use crate::audit::AuditLog;
use crate::config::EgmConfig;
use crate::host::{self, AuditEventKind, ConcurrencyGate};
use crate::middleware::{self, Envelope, ErrorObject, Severity};
use crate::registry::{SharedRegistry, ToolEntry, ToolFuture};

/// `Value` 归一化为 JSON 对象（非对象返回空对象）。
fn into_object(v: Value) -> Map<String, Value> {
    match v {
        Value::Object(m) => m,
        _ => Map::new(),
    }
}

/// 服务端内部任务登记（tasks 扩展骨架）。
#[derive(Default, Clone)]
struct TaskEntry {
    status: TaskStatus,
    result: Option<Value>,
    error: Option<Value>,
    input_requests: Option<InputRequests>,
    updated_ms: u64,
}

/// EGM 协议处理器。
pub struct EgmHandler {
    config: Arc<EgmConfig>,
    registry: Arc<SharedRegistry>,
    audit: Arc<AuditLog>,
    gate: Arc<ConcurrencyGate>,
    started_at: Instant,
    actual_addrs: Arc<Mutex<Vec<SocketAddr>>>,
    logger_level: Arc<Mutex<Option<rmcp::model::LoggingLevel>>>,
    tasks: Arc<Mutex<BTreeMap<String, TaskEntry>>>,
}

impl EgmHandler {
    /// 构造处理器（通常由 `EgmServerBuilder` 包成 `Arc`）。
    #[allow(clippy::too_many_arguments)]
    pub fn new(
        config: Arc<EgmConfig>,
        registry: Arc<SharedRegistry>,
        audit: Arc<AuditLog>,
        gate: Arc<ConcurrencyGate>,
    ) -> Self {
        Self {
            config,
            registry,
            audit,
            gate,
            started_at: Instant::now(),
            actual_addrs: Arc::new(Mutex::new(Vec::new())),
            logger_level: Arc::new(Mutex::new(None)),
            tasks: Arc::new(Mutex::new(BTreeMap::new())),
        }
    }

    /// 回写实际监听地址列表（端口 MUST 回读，SPEC §7.2；v0.2.0 支持多地址统一端口）。
    pub fn set_actual_addrs(&self, addrs: Vec<SocketAddr>) {
        *self.actual_addrs.lock().expect("addr lock poisoned") = addrs;
    }

    /// 供 `egm_server_status` 与 JNI 状态查询使用的快照 JSON。
    ///
    /// v0.2.0 新增 `mode`（`loopback`|`selected`|`all`）、`addrs`（实际绑定的全部
    /// `ip:port` / `[ipv6]:port`，统一端口）与 `path`；`addr`/`port` 保留为主地址兼容字段。
    pub fn status_json(&self) -> Value {
        let addrs = self.actual_addrs.lock().expect("addr lock poisoned").clone();
        let (host, port) = addrs
            .first()
            .map(|a| (a.ip().to_string(), a.port()))
            .unwrap_or((self.config.bind_address.clone(), self.config.bind_port));
        let addr_list: Vec<String> = if addrs.is_empty() {
            match host.parse::<std::net::IpAddr>() {
                Ok(ip) => vec![host::format_socket(ip, port)],
                Err(_) => vec![format!("{host}:{port}")],
            }
        } else {
            addrs.iter().map(|a| host::format_socket(a.ip(), a.port())).collect()
        };
        let mut tools = self.registry.tool_names();
        tools.extend(
            Self::meta_descriptors(&self.config)
                .into_iter()
                .map(|e| e.name),
        );
        tools.sort();
        tools.dedup();
        json!({
            "status": "running",
            "name": self.config.name,
            "version": self.config.version,
            "transport": self.config.transport.as_str(),
            "mode": self.config.network.mode.as_str(),
            "addr": host,
            "port": port,
            "addrs": addr_list,
            "path": self.config.bind_path,
            "endpoint": format!("{}{}", host, self.config.bind_path),
            "tools": tools,
            "toolCount": tools.len(),
            "audit": { "entries": self.audit.len(), "capacity": self.audit.store().capacity() },
            "concurrentRequests": self.gate.in_flight(),
            "maxConcurrent": self.gate.max(),
            "uptimeMs": self.started_at.elapsed().as_millis() as u64,
            "capabilities": {
                "tools": true,
                "resources": true,
                "prompts": true,
                "completion": true,
                "logging": true,
                "tasks": self.config.tasks_enabled,
                "elicitation": self.config.elicitation_enabled,
            },
        })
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
        tool.annotations = entry.annotations.as_ref().and_then(|v| serde_json::from_value(v.clone()).ok());
        if let Some(mw) = &entry.middleware {
            let mut meta = rmcp::model::MetaObject::new();
            meta.insert("middleware".to_string(), mw.clone());
            tool.meta = Some(meta);
        }
        tool
    }

    /// 内置元工具描述符（按配置开关）。
    ///
    /// 元工具的实际执行由 [`EgmHandler::call_meta_tool`] 兜底分发；描述符里的
    /// handler 占位不会被调用。
    fn meta_descriptors(config: &EgmConfig) -> Vec<ToolEntry> {
        let stub: crate::registry::ToolHandler = Arc::new(|_: Value| -> ToolFuture {
            Box::pin(async { Err("meta tool dispatched by handler".to_string()) })
        });
        let mut out = Vec::new();
        if config.meta_tools.status_enabled {
            out.push(ToolEntry {
                name: "egm_server_status".to_string(),
                title: Some("服务器状态".to_string()),
                description: "返回服务器运行状态、工具清单、审计与并发统计。".to_string(),
                input_schema: json!({ "type": "object", "properties": {} }),
                output_schema: None,
                annotations: Some(json!({ "readOnlyHint": true, "idempotentHint": true })),
                middleware: None,
                handler: stub.clone(),
            });
        }
        if config.meta_tools.audit_tail_enabled {
            out.push(ToolEntry {
                name: "egm_audit_tail".to_string(),
                title: Some("审计尾记录".to_string()),
                description: "返回最近 N 条已脱敏审计记录。".to_string(),
                input_schema: json!({
                    "type": "object",
                    "properties": { "limit": { "type": "integer", "minimum": 1, "maximum": 200 } },
                }),
                output_schema: None,
                annotations: Some(json!({ "readOnlyHint": true })),
                middleware: None,
                handler: stub,
            });
        }
        out
    }
}

impl ServerHandler for EgmHandler {
    fn get_info(&self) -> rmcp::model::ServerConfig {
        let mut builder = rmcp::model::ServerCapabilities::builder()
            .enable_tools()
            .enable_resources()
            .enable_prompts()
            .enable_completions()
            .enable_logging();
        if self.config.tasks_enabled {
            builder = builder.enable_tasks();
        }
        let info = rmcp::model::Implementation::new(
            self.config.name.clone(),
            self.config.version.clone(),
        );
        let config = rmcp::model::ServerConfig::new(builder.build()).with_server_info(info);
        match &self.config.instructions {
            Some(inst) => config.with_instructions(inst.clone()),
            None => config,
        }
    }

    fn supported_protocol_versions(&self) -> std::borrow::Cow<'static, [rmcp::model::ProtocolVersion]> {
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
        _request: Option<rmcp::model::PaginatedRequestParams>,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ListToolsResult, McpError> {
        // 注册表快照 + 内置元工具（去重）。
        let mut entries = self.registry.tools_snapshot();
        entries.extend(Self::meta_descriptors(&self.config));
        let mut seen = HashSet::new();
        let tools: Vec<Tool> = entries
            .into_iter()
            .filter(|e| seen.insert(e.name.clone()))
            .map(|e| Self::tool_to_rmcp(&e))
            .collect();
        Ok(ListToolsResult {
            result_type: Some(rmcp::model::ResultType::COMPLETE),
            tools,
            next_cursor: None,
            ttl_ms: None,
            cache_scope: None,
            meta: None,
        })
    }

    async fn call_tool(
        &self,
        params: CallToolRequestParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<CallToolResponse, McpError> {
        let entry = match self.registry.get_tool(&params.name) {
            Some(e) => e,
            None => return self.call_meta_tool(params).await,
        };

        let mut args: Value = Value::Object(params.arguments.clone().unwrap_or_default());
        if args.is_null() {
            args = json!({});
        }
        // MRTR 回填：把 input_responses 合并进 arguments。
        if let Some(responses) = params.input_responses.clone() {
            if let Value::Object(map) = &mut args {
                for (k, v) in responses {
                    map.insert(k, v);
                }
            }
        }

        // 1) Schema 校验（SPEC §8.1）。
        if self.config.middleware.schema_validation {
            let issues = middleware::validate_args(&entry.input_schema, &args);
            if !issues.is_empty() {
                let env = middleware::invalid_argument_envelope(
                    issues,
                    self.config.quota.max_issues,
                    self.config.quota.max_issues_codepoints,
                );
                self.audit.record(
                    AuditEventKind::ToolCall,
                    Some(&params.name),
                    json!({ "ok": false, "reason": "invalid_argument" }),
                );
                return Ok(CallToolResponse::Complete(env.to_call_tool_result()));
            }
        }

        // 2) 演示 MRTR：需要确认但未回填 → input_required。
        let responses_confirmed = params
            .input_responses
            .as_ref()
            .and_then(|r| r.get("confirm"))
            .and_then(|v| v.as_bool())
            .unwrap_or(false);
        let confirmed = args
            .get("confirm")
            .and_then(|v| v.as_bool())
            .unwrap_or(false)
            || responses_confirmed;
        if params.name == "demo_confirm_write" && !confirmed {
            let task_id = "demo-confirm".to_string();
            self.tasks.lock().expect("tasks lock poisoned").insert(
                task_id.clone(),
                TaskEntry {
                    status: TaskStatus::InputRequired,
                    result: None,
                    error: None,
                    input_requests: None,
                    updated_ms: host::now_ms(),
                },
            );
            let required = InputRequiredResult::from_request_state(&task_id);
            self.audit.record(
                AuditEventKind::ToolCall,
                Some(params.name.as_ref()),
                json!({ "ok": true, "mrtr": "input_required" }),
            );
            return Ok(CallToolResponse::InputRequired(required));
        }

        // 3) 调用宿主回调。
        let t0 = Instant::now();
        let outcome = entry.call(args).await;
        let latency_ms = t0.elapsed().as_millis() as u64;
        let env = match outcome {
            Ok(data) => Envelope::success(data),
            Err(msg) => Envelope::failure(ErrorObject::new("INTERNAL", msg, Severity::Fatal, false)),
        };
        self.audit.record(
            AuditEventKind::ToolCall,
            Some(&params.name),
            json!({ "ok": env.ok, "latencyMs": latency_ms }),
        );
        Ok(CallToolResponse::Complete(env.to_call_tool_result()))
    }

    async fn list_resources(
        &self,
        _request: Option<rmcp::model::PaginatedRequestParams>,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ListResourcesResult, McpError> {
        let resources: Vec<Resource> = self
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
        Ok(ListResourcesResult {
            result_type: Some(rmcp::model::ResultType::COMPLETE),
            resources,
            next_cursor: None,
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
                Ok(ReadResourceResponse::Complete(ReadResourceResult::new(vec![contents])))
            }
            None => Err(McpError::invalid_params(
                format!("resource_not_found: {}", params.uri),
                None,
            )),
        }
    }

    async fn list_resource_templates(
        &self,
        _request: Option<rmcp::model::PaginatedRequestParams>,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ListResourceTemplatesResult, McpError> {
        let templates: Vec<ResourceTemplate> = self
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
        Ok(ListResourceTemplatesResult {
            result_type: Some(rmcp::model::ResultType::COMPLETE),
            resource_templates: templates,
            next_cursor: None,
            ttl_ms: None,
            cache_scope: None,
            meta: None,
        })
    }

    async fn list_prompts(
        &self,
        _request: Option<rmcp::model::PaginatedRequestParams>,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ListPromptsResult, McpError> {
        let prompts: Vec<rmcp::model::Prompt> = self
            .registry
            .list_prompts()
            .into_iter()
            .map(|p| {
                let arguments: Vec<rmcp::model::PromptArgument> = p
                    .arguments
                    .iter()
                    .filter_map(|a| serde_json::from_value(a.clone()).ok())
                    .collect();
                let mut prompt = rmcp::model::Prompt::from_raw(p.name.clone(), p.description.clone(), Some(arguments));
                prompt.title = p.title;
                prompt
            })
            .collect();
        Ok(ListPromptsResult {
            result_type: Some(rmcp::model::ResultType::COMPLETE),
            prompts,
            next_cursor: None,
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
                    GetPromptResult::new(messages).with_description(reg.description.unwrap_or_default()),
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
        __ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        *self.logger_level.lock().expect("level lock poisoned") = Some(request.level);
        Ok(())
    }

    async fn on_progress(
        &self,
        notification: rmcp::model::ProgressNotificationParam,
        _ctx: rmcp::service::NotificationContext<RoleServer>,
    ) {
        self.audit.record(
            AuditEventKind::Protocol,
            Some("progress"),
            json!({ "token": notification.progress_token, "progress": notification.progress }),
        );
    }

    async fn on_cancelled(
        &self,
        notification: rmcp::model::CancelledNotificationParam,
        _ctx: rmcp::service::NotificationContext<RoleServer>,
    ) {
        self.audit.record(
            AuditEventKind::Protocol,
            Some("cancelled"),
            json!({ "token": notification.request_id }),
        );
    }

    async fn get_task(
        &self,
        params: GetTaskParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<GetTaskResult, McpError> {
        let tasks = self.tasks.lock().expect("tasks lock poisoned");
        let Some(entry) = tasks.get(&params.task_id) else {
            return Err(McpError::invalid_params(format!("task_not_found: {}", params.task_id), None));
        };
        let now = host::now_ms();
        let payload = match entry.status {
            TaskStatus::Completed => TaskPayload::Completed {
                result: into_object(entry.result.clone().unwrap_or_default()),
            },
            TaskStatus::Failed => TaskPayload::Failed {
                error: into_object(entry.error.clone().unwrap_or_default()),
            },
            TaskStatus::Cancelled => TaskPayload::Cancelled,
            TaskStatus::InputRequired => TaskPayload::InputRequired {
                input_requests: entry.input_requests.clone().unwrap_or_default(),
            },
            TaskStatus::Working | _ => TaskPayload::Working,
        };
        let task = Task::new(params.task_id.clone(), entry.status, now.to_string(), entry.updated_ms.to_string());
        Ok(GetTaskResult::new(DetailedTask::new(task, payload)))
    }

    async fn update_task(
        &self,
        params: UpdateTaskParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        let mut tasks = self.tasks.lock().expect("tasks lock poisoned");
        let Some(entry) = tasks.get_mut(&params.task_id) else {
            return Err(McpError::invalid_params(format!("task_not_found: {}", params.task_id), None));
        };
        entry.input_requests = None;
        entry.updated_ms = host::now_ms();
        entry.status = TaskStatus::Working;
        Ok(())
    }

    async fn cancel_task(
        &self,
        params: CancelTaskParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        let mut tasks = self.tasks.lock().expect("tasks lock poisoned");
        let Some(entry) = tasks.get_mut(&params.task_id) else {
            return Err(McpError::invalid_params(format!("task_not_found: {}", params.task_id), None));
        };
        entry.status = TaskStatus::Cancelled;
        entry.updated_ms = host::now_ms();
        Ok(())
    }
}

impl EgmHandler {
    /// 内置元工具调用兜底。
    async fn call_meta_tool(&self, params: CallToolRequestParams) -> Result<CallToolResponse, McpError> {
        let known = matches!(params.name.as_ref(), "egm_server_status" | "egm_audit_tail");
        self.audit.record(
            AuditEventKind::ToolCall,
            Some(&params.name),
            json!({ "ok": known, "meta": true }),
        );
        match params.name.as_ref() {
            "egm_server_status" => {
                let env = Envelope::success(self.status_json());
                Ok(CallToolResponse::Complete(env.to_call_tool_result()))
            }
            "egm_audit_tail" => {
                let limit = params
                    .arguments
                    .as_ref()
                    .and_then(|a| a.get("limit"))
                    .and_then(|v| v.as_u64())
                    .map(|n| n as usize)
                    .unwrap_or(50)
                    .min(200);
                let entries = self.audit.tail(limit);
                let env = Envelope::success(json!({ "count": entries.len(), "entries": entries }));
                Ok(CallToolResponse::Complete(env.to_call_tool_result()))
            }
            _ => {
                let err = ErrorObject::new(
                    "NOT_FOUND",
                    format!("tool_not_found: {}", params.name),
                    Severity::Fatal,
                    false,
                );
                let env = Envelope::failure(err);
                Ok(CallToolResponse::Complete(env.to_call_tool_result()))
            }
        }
    }

    /// 审计句柄（供宿主/测试读取）。
    pub fn audit(&self) -> Arc<AuditLog> {
        self.audit.clone()
    }

    /// 当前日志级别（demo 触发机制读取）。
    pub fn logger_level(&self) -> Option<rmcp::model::LoggingLevel> {
        *self.logger_level.lock().expect("level lock poisoned")
    }
}
