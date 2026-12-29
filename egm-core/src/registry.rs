//! 动态注册表：工具 / 资源 / 提示 / 补全的描述符与回调（SPEC §5.2–5.5、§11）。
//!
//! 宿主（JNI 或 Rust 嵌入）在启动前经 [`crate::server::EgmServerBuilder::register_tool`] 登记；
//! Core 统一对外 `tools/list`，回调在 Core 工作线程触发，宿主实现 MUST 线程安全。

use std::collections::HashMap;
use std::future::Future;
use std::pin::Pin;
use std::sync::{Arc, Mutex};

use rmcp::model::CallToolResult;
use serde::Serialize;
use serde_json::Value;

/// 工具调用异步返回值：成功为原生 MCP `CallToolResult`，`Err(msg)` 由 Core 映射为
/// `isError = true` 的文本结果。
pub type ToolFuture = Pin<Box<dyn Future<Output = Result<CallToolResult, String>> + Send>>;

/// 工具回调：入参为 arguments JSON；`Ok(result)` 原样作为 MCP 工具结果返回，
/// `Err(msg)` 映射为原生错误结果（文本内容携带 msg）。
pub type ToolHandler = Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>;

/// 工具登记描述符（JNI `descriptorJson` 去掉 handler 即此结构）。
pub struct ToolRegistration {
    pub name: String,
    pub title: Option<String>,
    pub description: String,
    pub input_schema: Value,
    pub output_schema: Option<Value>,
    pub annotations: Option<Value>,
    pub handler: ToolHandler,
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
    pub(crate) handler: ToolHandler,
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
        }
    }
}

impl ToolEntry {
    /// 触发工具回调（异步）。
    pub async fn call(&self, args: Value) -> Result<CallToolResult, String> {
        (self.handler)(args).await
    }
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

#[derive(Default)]
struct RegistryInner {
    tools: HashMap<String, ToolEntry>,
    resources: HashMap<String, ResourceRegistration>,
    templates: Vec<ResourceTemplateRegistration>,
    prompts: HashMap<String, PromptRegistration>,
    completions: Vec<CompletionRegistration>,
}

/// 线程安全的共享注册表（Clone 廉价，内部 Arc 共享）。
#[derive(Clone, Default)]
pub struct SharedRegistry {
    inner: Arc<Mutex<RegistryInner>>,
}

impl SharedRegistry {
    pub fn new() -> Self {
        Self::default()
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
            handler: reg.handler,
        };
        inner.tools.insert(reg.name, entry);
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
    }

    pub fn list_resources(&self) -> Vec<ResourceRegistration> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        inner.resources.values().cloned().collect()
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
    }

    pub fn list_templates(&self) -> Vec<ResourceTemplateRegistration> {
        self.inner
            .lock()
            .expect("registry lock poisoned")
            .templates
            .clone()
    }

    pub fn register_prompt(&self, reg: PromptRegistration) {
        self.inner
            .lock()
            .expect("registry lock poisoned")
            .prompts
            .insert(reg.name.clone(), reg);
    }

    pub fn list_prompts(&self) -> Vec<PromptRegistration> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        inner.prompts.values().cloned().collect()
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
            handler: stub_handler(),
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
        assert_eq!(list[1].input_schema, json!({ "type": "object" }));
        assert!(
            serde_json::to_value(&list[1])
                .unwrap()
                .get("handler")
                .is_none()
        );
    }
}
