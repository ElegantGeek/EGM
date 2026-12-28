// 日志（logging）能力在 rmcp 3.16 被 SEP-2577 标记 deprecated，
// 这里保留实现以兼容旧客户端；新代码不应依赖本模块的日志级别接口。
#![allow(deprecated)]

//! EGM 协议处理器：把动态注册表映射为 rmcp `ServerHandler`。
//!
//! 协议方法覆盖 MCP 标准：tools / resources / templates / prompts / completions /
//! logging / tasks 通用骨架；工具结果一律返回原生 MCP `CallToolResult`，
//! 宿主状态通过 [`EgmHandler::status_json`] 查询，不以协议工具暴露。

use std::collections::BTreeMap;
use std::net::SocketAddrV4;
use std::sync::{Arc, Mutex};
use std::time::Instant;

use rmcp::ErrorData as McpError;
use rmcp::RoleServer;
use rmcp::ServerHandler;
use rmcp::model::CallToolResult;
use rmcp::model::{
    CallToolRequestParams, CallToolResponse, CancelTaskParams, CompleteRequestParams,
    CompleteResult, ContentBlock, DetailedTask, GetPromptRequestParams, GetPromptResponse,
    GetPromptResult, GetTaskParams, GetTaskResult, InputRequests, ListPromptsResult,
    ListResourceTemplatesResult, ListResourcesResult, ListToolsResult, PromptMessage,
    ReadResourceRequestParams, ReadResourceResponse, ReadResourceResult, Reference, Resource,
    ResourceContents, ResourceTemplate, SetLevelRequestParams, Task, TaskPayload, TaskStatus, Tool,
    UpdateTaskParams,
};
use rmcp::service::RequestContext;
use serde_json::{Map, Value, json};

use crate::config::EgmConfig;
use crate::host;
use crate::host::ConcurrencyGate;
use crate::registry::{SharedRegistry, ToolEntry};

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
    gate: Arc<ConcurrencyGate>,
    started_at: Instant,
    actual_addrs: Arc<Mutex<Vec<SocketAddrV4>>>,
    logger_level: Arc<Mutex<Option<rmcp::model::LoggingLevel>>>,
    tasks: Arc<Mutex<BTreeMap<String, TaskEntry>>>,
}

impl EgmHandler {
    /// 构造处理器（通常由 `EgmServerBuilder` 包成 `Arc`）。
    pub fn new(
        config: Arc<EgmConfig>,
        registry: Arc<SharedRegistry>,
        gate: Arc<ConcurrencyGate>,
    ) -> Self {
        Self {
            config,
            registry,
            gate,
            started_at: Instant::now(),
            actual_addrs: Arc::new(Mutex::new(Vec::new())),
            logger_level: Arc::new(Mutex::new(None)),
            tasks: Arc::new(Mutex::new(BTreeMap::new())),
        }
    }

    /// 回写实际监听地址列表（端口 MUST 回读，SPEC §7.2；支持多地址统一端口）。
    pub fn set_actual_addrs(&self, addrs: Vec<SocketAddrV4>) {
        *self.actual_addrs.lock().expect("addr lock poisoned") = addrs;
    }

    /// 供 JNI 状态查询使用的快照 JSON。
    ///
    /// 只输出实际绑定的具体 IPv4：`addrs`（全部 `ip:port`，统一端口）、`addr`（首个地址的
    /// IPv4 便利字段）、`port` 与 `path`；不输出网络模式，绝不出现 `0.0.0.0`。
    pub fn status_json(&self) -> Value {
        let addrs = self
            .actual_addrs
            .lock()
            .expect("addr lock poisoned")
            .clone();
        // 兜底首地址同样过滤未指定地址（0.0.0.0），保证 status 绝不出现通配地址。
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
        let (mut host, port) = addrs
            .first()
            .map(|a| (a.ip().to_string(), a.port()))
            .unwrap_or((fallback_host, self.config.bind_port));
        if host
            .parse::<std::net::Ipv4Addr>()
            .map(|ip| ip.is_unspecified())
            .unwrap_or(false)
        {
            host = "127.0.0.1".to_string();
        }
        let addr_list: Vec<String> = if addrs.is_empty() {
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
        let tools = self.registry.tool_names();
        json!({
            "status": "running",
            "running": true,
            "name": self.config.name,
            "version": self.config.version,
            "transport": self.config.transport.as_str(),
            "addr": host,
            "port": port,
            "addrs": addr_list,
            "path": self.config.bind_path,
            "tools": tools,
            "toolCount": tools.len(),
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
        tool.annotations = entry
            .annotations
            .as_ref()
            .and_then(|v| serde_json::from_value(v.clone()).ok());
        tool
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
        let info =
            rmcp::model::Implementation::new(self.config.name.clone(), self.config.version.clone());
        let config = rmcp::model::ServerConfig::new(builder.build()).with_server_info(info);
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
        _request: Option<rmcp::model::PaginatedRequestParams>,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<ListToolsResult, McpError> {
        let tools: Vec<Tool> = self
            .registry
            .tools_snapshot()
            .into_iter()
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
        let Some(entry) = self.registry.get_tool(&params.name) else {
            return Ok(CallToolResponse::Complete(CallToolResult::error(vec![
                ContentBlock::text(format!("tool_not_found: {}", params.name)),
            ])));
        };

        let mut args: Value = Value::Object(params.arguments.clone().unwrap_or_default());
        if args.is_null() {
            args = json!({});
        }
        // MRTR 回填：把 input_responses 合并进 arguments（通用处理，不限定工具名）。
        if let Some(responses) = params.input_responses.clone() {
            if let Value::Object(map) = &mut args {
                for (k, v) in responses {
                    map.insert(k, v);
                }
            }
        }

        // 调用宿主回调：Ok 原样返回原生 CallToolResult；Err 映射为 isError=true 文本结果。
        let result = match entry.call(args).await {
            Ok(result) => result,
            Err(msg) => CallToolResult::error(vec![ContentBlock::text(msg)]),
        };
        Ok(CallToolResponse::Complete(result))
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
                let mut prompt = rmcp::model::Prompt::from_raw(
                    p.name.clone(),
                    p.description.clone(),
                    Some(arguments),
                );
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
        __ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        *self.logger_level.lock().expect("level lock poisoned") = Some(request.level);
        Ok(())
    }

    async fn get_task(
        &self,
        params: GetTaskParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<GetTaskResult, McpError> {
        let tasks = self.tasks.lock().expect("tasks lock poisoned");
        let Some(entry) = tasks.get(&params.task_id) else {
            return Err(McpError::invalid_params(
                format!("task_not_found: {}", params.task_id),
                None,
            ));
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
        let task = Task::new(
            params.task_id.clone(),
            entry.status,
            now.to_string(),
            entry.updated_ms.to_string(),
        );
        Ok(GetTaskResult::new(DetailedTask::new(task, payload)))
    }

    async fn update_task(
        &self,
        params: UpdateTaskParams,
        _ctx: RequestContext<RoleServer>,
    ) -> Result<(), McpError> {
        let mut tasks = self.tasks.lock().expect("tasks lock poisoned");
        let Some(entry) = tasks.get_mut(&params.task_id) else {
            return Err(McpError::invalid_params(
                format!("task_not_found: {}", params.task_id),
                None,
            ));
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
            return Err(McpError::invalid_params(
                format!("task_not_found: {}", params.task_id),
                None,
            ));
        };
        entry.status = TaskStatus::Cancelled;
        entry.updated_ms = host::now_ms();
        Ok(())
    }
}

impl EgmHandler {
    /// 当前日志级别（供宿主查询）。
    pub fn logger_level(&self) -> Option<rmcp::model::LoggingLevel> {
        *self.logger_level.lock().expect("level lock poisoned")
    }
}
