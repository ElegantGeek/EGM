//! 动态注册表：工具 / 资源 / 提示 / 补全的描述符与回调（SPEC §5.2–5.5、§11）。
//!
//! 宿主（JNI 或 Rust 嵌入）在启动前经 [`crate::server::EgmServerBuilder::register_tool`] 登记；
//! 运行时也可继续登记并自动向已连接会话广播 `notifications/*/list_changed`。
//! Core 统一对外 `tools/list`，回调在 Core 工作线程触发，宿主实现 MUST 线程安全。

use std::collections::HashMap;
use std::future::Future;
use std::pin::Pin;
use std::sync::{Arc, Mutex};

use rmcp::model::{CallToolResponse, CallToolResult};
use serde::Serialize;
use serde_json::Value;
use tokio::sync::broadcast;

use crate::context::{ContextToolFuture, ContextToolHandler, ToolContext};

/// 工具调用异步返回值：成功为原生 MCP `CallToolResult`，`Err(msg)` 由 Core 映射为
/// `isError = true` 的文本结果。
pub type ToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>;

/// 工具回调：入参为 arguments JSON；`Ok(result)` 原样作为 MCP 工具结果返回，
/// `Err(msg)` 映射为原生错误结果（文本内容携带 msg）。
pub type ToolHandler = Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>;

/// 工具登记描述符（JNI `descriptorJson` 去掉 handler 即此结构）。
///
/// 0.10.0 新增 `meta`（MCP `Tool._meta` 扩展元数据）与 `context_handler`（带 [`ToolContext`]
/// 的执行回调）；旧字段语义不变，推荐用 [`ToolRegistration::new`] / [`ToolRegistration::with_context`]
/// 与 `with_title` / `with_output_schema` / `with_annotations` / `with_meta` 构造。
pub struct ToolRegistration {
    pub name: String,
    pub title: Option<String>,
    pub description: String,
    pub input_schema: Value,
    pub output_schema: Option<Value>,
    pub annotations: Option<Value>,
    /// MCP `Tool._meta` 扩展元数据（如 `{"egm/taskSupport":"optional"}`），原样进入 `tools/list`。
    pub meta: Option<Value>,
    pub handler: ToolHandler,
    /// 带上下文的执行回调；存在时优先于 `handler` 被调用。
    pub context_handler: Option<ContextToolHandler>,
}

impl ToolRegistration {
    /// 构造基础工具登记（title/output_schema/annotations/meta 为 None，无上下文处理器）。
    pub fn new(
        name: impl Into<String>,
        description: impl Into<String>,
        input_schema: Value,
        handler: ToolHandler,
    ) -> Self {
        Self {
            name: name.into(),
            title: None,
            description: description.into(),
            input_schema,
            output_schema: None,
            annotations: None,
            meta: None,
            handler,
            context_handler: None,
        }
    }

    /// 构造带 [`ToolContext`] 的工具登记（进度 / 取消 / 日志 / elicitation / MRTR）。
    pub fn with_context(
        name: impl Into<String>,
        description: impl Into<String>,
        input_schema: Value,
        handler: ContextToolHandler,
    ) -> Self {
        // 占位 handler：仅在 context_handler 存在时不会被执行。
        let placeholder: ToolHandler = Arc::new(|_: Value| -> ToolFuture {
            Box::pin(async { Err("context_handler_required".to_string()) })
        });
        Self {
            name: name.into(),
            title: None,
            description: description.into(),
            input_schema,
            output_schema: None,
            annotations: None,
            meta: None,
            handler: placeholder,
            context_handler: Some(handler),
        }
    }

    pub fn with_title(mut self, title: impl Into<String>) -> Self {
        self.title = Some(title.into());
        self
    }

    pub fn with_output_schema(mut self, output_schema: Value) -> Self {
        self.output_schema = Some(output_schema);
        self
    }

    pub fn with_annotations(mut self, annotations: Value) -> Self {
        self.annotations = Some(annotations);
        self
    }

    pub fn with_meta(mut self, meta: Value) -> Self {
        self.meta = Some(meta);
        self
    }
}

/// 工具列表条目（不含回调函数，可序列化为 MCP 工具描述）。
#[derive(Debug, Clone, PartialEq, Serialize)]
pub struct ToolInfo {
    pub name: String,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub title: Option<String>,
    pub description: String,
    pub input_schema: Value,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub output_schema: Option<Value>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub annotations: Option<Value>,
    /// MCP `Tool._meta` 扩展元数据（0.10.0 新增，原样透传）。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub meta: Option<Value>,
    /// 是否注册了带上下文处理器（0.10.0 新增，进程内能力提示；不进入 MCP 线协议字段）。
    pub has_context: bool,
}

/// 内部工具条目（登记后不可变）。
#[derive(Clone)]
pub struct ToolEntry {
    pub name: String,
    pub title: Option<String>,
    pub description: String,
    pub input_schema: Value,
    pub output_schema: Option<Value>,
    pub annotations: Option<Value>,
    pub meta: Option<Value>,
    pub(crate) handler: ToolHandler,
    pub(crate) context_handler: Option<ContextToolHandler>,
}

impl From<&ToolEntry> for ToolInfo {
    fn from(entry: &ToolEntry) -> Self {
        Self {
            name: entry.name.clone(),
            title: entry.title.clone(),
            description: entry.description.clone(),
            input_schema: entry.input_schema.clone(),
            output_schema: entry.output_schema.clone(),
            annotations: entry.annotations.clone(),
            meta: entry.meta.clone(),
            has_context: entry.context_handler.is_some(),
        }
    }
}

impl ToolEntry {
    /// 触发旧式工具回调（异步）。
    pub async fn call(&self, args: Value) -> Result<CallToolResult, String> {
        (self.handler)(args).await
    }

    /// 触发工具回调：优先使用带上下文的处理器。
    pub async fn call_with_context(
        &self,
        args: Value,
        ctx: ToolContext,
    ) -> Result<CallToolResponse, String> {
        match &self.context_handler {
            Some(handler) => handler(args, ctx).await,
            None => (self.handler)(args).await.map(CallToolResponse::Complete),
        }
    }

    /// 该工具接受的 Future 形态（用于类型断言与文档）。
    #[doc(hidden)]
    pub fn context_future_type(_: ContextToolFuture) {}
}

/// 资源登记描述符。
#[derive(Clone)]
pub struct ResourceRegistration {
    pub uri: String,
    pub name: String,
    pub title: Option<String>,
    pub description: Option<String>,
    pub mime_type: Option<String>,
    pub content: String,
}

/// 资源模板登记描述符。
#[derive(Clone)]
pub struct ResourceTemplateRegistration {
    pub uri_template: String,
    pub name: String,
    pub title: Option<String>,
    pub description: Option<String>,
    pub mime_type: Option<String>,
}

/// 提示登记描述符。
#[derive(Clone)]
pub struct PromptRegistration {
    pub name: String,
    pub title: Option<String>,
    pub description: Option<String>,
    pub arguments: Vec<Value>,
    /// 消息列表：`(role, text)`。
    pub messages: Vec<(String, String)>,
}

/// 补全登记描述符。
#[derive(Clone)]
pub struct CompletionRegistration {
    /// `prompt` 或 `resource`。
    pub ref_kind: String,
    pub ref_name: String,
    pub values: Vec<String>,
}

/// 注册表变更类型（用于 `notifications/*/list_changed` 广播与 `subscriptions/listen` 推送）。
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum RegistryChange {
    /// 工具列表变更（`notifications/tools/list_changed`）。
    Tools,
    /// 资源或资源模板列表变更（`notifications/resources/list_changed`）。
    Resources,
    /// 提示列表变更（`notifications/prompts/list_changed`）。
    Prompts,
}

struct RegistryInner {
    tools: HashMap<String, ToolEntry>,
    resources: HashMap<String, ResourceRegistration>,
    templates: Vec<ResourceTemplateRegistration>,
    prompts: HashMap<String, PromptRegistration>,
    completions: Vec<CompletionRegistration>,
}

/// 线程安全的共享注册表（Clone 廉价，内部 Arc 共享）。
///
/// 支持运行时登记变更广播：`subscribe_changes()` 收到 [`RegistryChange`]，
/// `notify_resource_updated(uri)` 触发资源更新广播（`subscribe_resource_updates()`）。
#[derive(Clone)]
pub struct SharedRegistry {
    inner: Arc<Mutex<RegistryInner>>,
    change_tx: broadcast::Sender<RegistryChange>,
    resource_tx: broadcast::Sender<String>,
}

impl Default for SharedRegistry {
    fn default() -> Self {
        Self::new()
    }
}

impl SharedRegistry {
    pub fn new() -> Self {
        let (change_tx, _) = broadcast::channel(64);
        let (resource_tx, _) = broadcast::channel(64);
        Self {
            inner: Arc::new(Mutex::new(RegistryInner {
                tools: HashMap::new(),
                resources: HashMap::new(),
                templates: Vec::new(),
                prompts: HashMap::new(),
                completions: Vec::new(),
            })),
            change_tx,
            resource_tx,
        }
    }

    /// 订阅注册表列表变更（`Tools` / `Resources` / `Prompts`）。
    pub fn subscribe_changes(&self) -> broadcast::Receiver<RegistryChange> {
        self.change_tx.subscribe()
    }

    /// 订阅资源更新事件（URI 列表）。
    pub fn subscribe_resource_updates(&self) -> broadcast::Receiver<String> {
        self.resource_tx.subscribe()
    }

    /// 广播某资源已更新（触发 `notifications/resources/updated`）。
    pub fn notify_resource_updated(&self, uri: impl Into<String>) {
        let _ = self.resource_tx.send(uri.into());
    }

    fn broadcast_change(&self, change: RegistryChange) {
        let _ = self.change_tx.send(change);
    }

    /// 手动广播一次列表变更（宿主在外部数据源变化后可主动触发 `notifications/*/list_changed`）。
    pub fn notify_change(&self, change: RegistryChange) {
        self.broadcast_change(change);
    }

    /// 校验工具名：snake_case（`^[a-z][a-z0-9_]*$`）；重名返回 Err。
    pub fn register_tool(&self, reg: ToolRegistration) -> anyhow::Result<()> {
        let valid = reg.name.chars().enumerate().all(|(_i, c)| match c {
            'a'..='z' | '0'..='9' | '_' => true,
            _ => false,
        }) && reg.name.starts_with(|c: char| c.is_ascii_lowercase())
            && !reg.name.is_empty();
        if !valid {
            anyhow::bail!("invalid tool name (snake_case required): {}", reg.name);
        }
        if let Some(meta) = &reg.meta {
            if !meta.is_object() {
                anyhow::bail!("tool meta must be a JSON object: {}", reg.name);
            }
        }
        let mut inner = self.inner.lock().expect("registry lock poisoned");
        if inner.tools.contains_key(&reg.name) {
            anyhow::bail!("duplicate tool name: {}", reg.name);
        }
        let entry = ToolEntry {
            name: reg.name.clone(),
            title: reg.title,
            description: reg.description,
            input_schema: reg.input_schema,
            output_schema: reg.output_schema,
            annotations: reg.annotations,
            meta: reg.meta,
            handler: reg.handler,
            context_handler: reg.context_handler,
        };
        inner.tools.insert(reg.name, entry);
        drop(inner);
        self.broadcast_change(RegistryChange::Tools);
        Ok(())
    }

    pub fn tool_names(&self) -> Vec<String> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        let mut names: Vec<String> = inner.tools.keys().cloned().collect();
        names.sort();
        names
    }

    pub fn get_tool(&self, name: &str) -> Option<ToolEntry> {
        self.inner
            .lock()
            .expect("registry lock poisoned")
            .tools
            .get(name)
            .cloned()
    }

    pub fn tools_snapshot(&self) -> Vec<ToolEntry> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        let mut entries: Vec<ToolEntry> = inner.tools.values().cloned().collect();
        entries.sort_by(|a, b| a.name.cmp(&b.name));
        entries
    }

    /// 工具列表（不含回调；按工具名排序，可直接返回给宿主或序列化）。
    pub fn list_tools(&self) -> Vec<ToolInfo> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        let mut entries: Vec<ToolInfo> = inner.tools.values().map(ToolInfo::from).collect();
        entries.sort_by(|a, b| a.name.cmp(&b.name));
        entries
    }

    pub fn register_resource(&self, reg: ResourceRegistration) {
        self.inner
            .lock()
            .expect("registry lock poisoned")
            .resources
            .insert(reg.uri.clone(), reg);
        self.broadcast_change(RegistryChange::Resources);
    }

    /// 资源列表（按 URI 排序，保证分页稳定）。
    pub fn list_resources(&self) -> Vec<ResourceRegistration> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        let mut items: Vec<ResourceRegistration> = inner.resources.values().cloned().collect();
        items.sort_by(|a, b| a.uri.cmp(&b.uri));
        items
    }

    pub fn read_resource(&self, uri: &str) -> Option<ResourceRegistration> {
        self.inner
            .lock()
            .expect("registry lock poisoned")
            .resources
            .get(uri)
            .cloned()
    }

    pub fn register_template(&self, reg: ResourceTemplateRegistration) {
        self.inner
            .lock()
            .expect("registry lock poisoned")
            .templates
            .push(reg);
        self.broadcast_change(RegistryChange::Resources);
    }

    /// 模板列表（按 `uri_template` 排序，保证分页稳定）。
    pub fn list_templates(&self) -> Vec<ResourceTemplateRegistration> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        let mut items = inner.templates.clone();
        items.sort_by(|a, b| a.uri_template.cmp(&b.uri_template));
        items
    }

    pub fn register_prompt(&self, reg: PromptRegistration) {
        self.inner
            .lock()
            .expect("registry lock poisoned")
            .prompts
            .insert(reg.name.clone(), reg);
        self.broadcast_change(RegistryChange::Prompts);
    }

    /// 提示列表（按名称排序，保证分页稳定）。
    pub fn list_prompts(&self) -> Vec<PromptRegistration> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        let mut items: Vec<PromptRegistration> = inner.prompts.values().cloned().collect();
        items.sort_by(|a, b| a.name.cmp(&b.name));
        items
    }

    pub fn get_prompt(&self, name: &str) -> Option<PromptRegistration> {
        self.inner
            .lock()
            .expect("registry lock poisoned")
            .prompts
            .get(name)
            .cloned()
    }

    pub fn register_completion(&self, reg: CompletionRegistration) {
        self.inner
            .lock()
            .expect("registry lock poisoned")
            .completions
            .push(reg);
    }

    /// 按引用类型/名称取补全建议；`prefix` 做前缀过滤。
    pub fn complete(&self, ref_kind: &str, ref_name: &str, prefix: &str) -> Vec<String> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        inner
            .completions
            .iter()
            .filter(|c| c.ref_kind == ref_kind && c.ref_name == ref_name)
            .flat_map(|c| c.values.iter().cloned())
            .filter(|v| prefix.is_empty() || v.starts_with(prefix))
            .collect()
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::context::{input_required, roots_request};
    use serde_json::json;

    fn stub_handler() -> ToolHandler {
        Arc::new(|_: Value| -> ToolFuture {
            Box::pin(async { Ok(CallToolResult::structured(json!({ "ok": true }))) })
        })
    }

    fn reg(name: &str) -> ToolRegistration {
        ToolRegistration {
            name: name.into(),
            title: None,
            description: "stub".into(),
            input_schema: json!({ "type": "object" }),
            output_schema: None,
            annotations: None,
            meta: None,
            handler: stub_handler(),
            context_handler: None,
        }
    }

    #[test]
    fn register_and_lookup() {
        let registry = SharedRegistry::new();
        registry.register_tool(reg("echo_tool")).unwrap();
        let entry = registry.get_tool("echo_tool").expect("registered");
        assert_eq!(entry.name, "echo_tool");
        assert!(registry.tool_names().contains(&"echo_tool".to_string()));
    }

    #[test]
    fn duplicate_name_rejected() {
        let registry = SharedRegistry::new();
        registry.register_tool(reg("echo_tool")).unwrap();
        assert!(registry.register_tool(reg("echo_tool")).is_err());
    }

    #[test]
    fn invalid_name_rejected() {
        let registry = SharedRegistry::new();
        assert!(registry.register_tool(reg("Echo-Tool")).is_err());
        assert!(registry.register_tool(reg("")).is_err());
    }

    #[test]
    fn list_tools_returns_sorted_metadata_without_handlers() {
        let registry = SharedRegistry::new();
        let mut a = reg("zeta_tool");
        a.title = Some("Zeta".into());
        a.description = "zeta desc".into();
        a.annotations = Some(json!({"readOnlyHint": true}));
        a.meta = Some(json!({"egm/taskSupport": "optional"}));
        let mut b = reg("alpha_tool");
        b.description = "alpha desc".into();
        registry.register_tool(a).unwrap();
        registry.register_tool(b).unwrap();
        let list = registry.list_tools();
        assert_eq!(
            list.iter().map(|t| t.name.as_str()).collect::<Vec<_>>(),
            vec!["alpha_tool", "zeta_tool"]
        );
        assert_eq!(list[0].description, "alpha desc");
        assert_eq!(list[1].title.as_deref(), Some("Zeta"));
        assert_eq!(list[1].annotations, Some(json!({"readOnlyHint": true})));
        assert_eq!(list[1].meta, Some(json!({"egm/taskSupport": "optional"})));
        assert_eq!(list[1].input_schema, json!({ "type": "object" }));
        assert!(!list[1].has_context);
        assert!(
            serde_json::to_value(&list[1])
                .unwrap()
                .get("handler")
                .is_none()
        );
    }

    #[test]
    fn builder_constructors_populate_metadata() {
        let tool = ToolRegistration::new("t", "desc", json!({"type":"object"}), stub_handler())
            .with_title("T")
            .with_output_schema(json!({"type":"string"}))
            .with_annotations(json!({"readOnlyHint": true}))
            .with_meta(json!({"egm/example": 1}));
        assert_eq!(tool.title.as_deref(), Some("T"));
        assert_eq!(tool.output_schema, Some(json!({"type":"string"})));
        assert_eq!(tool.meta, Some(json!({"egm/example": 1})));
        assert!(tool.context_handler.is_none());
    }

    #[test]
    fn context_tool_prefers_context_handler() {
        let registry = SharedRegistry::new();
        let ctx_handler: ContextToolHandler = Arc::new(|args: Value, ctx: ToolContext| {
            Box::pin(async move {
                let _ = ctx.tool_name();
                Ok(input_required(
                    vec![roots_request("roots")],
                    Some(args["state"].as_str().unwrap_or_default().to_string()),
                ))
            })
        });
        registry
            .register_tool(ToolRegistration::with_context(
                "ctx_tool",
                "ctx",
                json!({ "type": "object" }),
                ctx_handler,
            ))
            .unwrap();
        let info = &registry.list_tools()[0];
        assert!(info.has_context);
        assert!(registry.get_tool("ctx_tool").is_some());
    }

    #[test]
    fn list_resources_templates_prompts_are_sorted() {
        let registry = SharedRegistry::new();
        for uri in ["resource://b", "resource://a"] {
            registry.register_resource(ResourceRegistration {
                uri: uri.into(),
                name: uri.into(),
                title: None,
                description: None,
                mime_type: None,
                content: "x".into(),
            });
        }
        for tpl in ["resource://z/{id}", "resource://m/{id}"] {
            registry.register_template(ResourceTemplateRegistration {
                uri_template: tpl.into(),
                name: tpl.into(),
                title: None,
                description: None,
                mime_type: None,
            });
        }
        for name in ["zeta", "alpha"] {
            registry.register_prompt(PromptRegistration {
                name: name.into(),
                title: None,
                description: None,
                arguments: vec![],
                messages: vec![],
            });
        }
        assert_eq!(
            registry
                .list_resources()
                .iter()
                .map(|r| r.uri.as_str())
                .collect::<Vec<_>>(),
            vec!["resource://a", "resource://b"]
        );
        assert_eq!(
            registry
                .list_templates()
                .iter()
                .map(|t| t.uri_template.as_str())
                .collect::<Vec<_>>(),
            vec!["resource://m/{id}", "resource://z/{id}"]
        );
        assert_eq!(
            registry
                .list_prompts()
                .iter()
                .map(|p| p.name.as_str())
                .collect::<Vec<_>>(),
            vec!["alpha", "zeta"]
        );
    }

    #[tokio::test]
    async fn registry_broadcasts_changes_and_resource_updates() {
        let registry = SharedRegistry::new();
        let mut changes = registry.subscribe_changes();
        let mut updates = registry.subscribe_resource_updates();
        registry.register_tool(reg("echo_tool")).unwrap();
        assert_eq!(changes.recv().await.unwrap(), RegistryChange::Tools);
        registry.register_prompt(PromptRegistration {
            name: "p".into(),
            title: None,
            description: None,
            arguments: vec![],
            messages: vec![],
        });
        assert_eq!(changes.recv().await.unwrap(), RegistryChange::Prompts);
        registry.notify_resource_updated("resource://a");
        assert_eq!(updates.recv().await.unwrap(), "resource://a");
    }
}
