//! 动态注册表：工具 / 资源 / 提示 / 补全的描述符与回调（SPEC §5.2–5.5、§11）。
//!
//! 宿主（JNI 或 Rust 嵌入）在启动前经 [`crate::server::EgmServerBuilder::register_tool`] 登记；
//! Core 统一对外 `tools/list`，回调在 Core 工作线程触发，宿主实现 MUST 线程安全。

use std::collections::HashMap;
use std::future::Future;
use std::pin::Pin;
use std::sync::{Arc, Mutex};

use serde_json::Value;

/// 工具调用异步返回值。
pub type ToolFuture = Pin<Box<dyn Future<Output = Result<Value, String>> + Send>>;

/// 工具回调：入参为 arguments JSON；`Ok(data)` 由 Core 包 `Envelope::success`，
/// `Err(msg)` 映射 L2 `INTERNAL` 信封。
pub type ToolHandler = Arc<dyn Fn(Value) -> ToolFuture + Send + Sync>;

/// 工具登记描述符（JNI `descriptorJson` 去掉 handler 即此结构）。
pub struct ToolRegistration {
    pub name: String,
    pub title: Option<String>,
    pub description: String,
    pub input_schema: Value,
    pub output_schema: Option<Value>,
    pub annotations: Option<Value>,
    pub middleware: Option<Value>,
    pub handler: ToolHandler,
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
    pub middleware: Option<Value>,
    pub(crate) handler: ToolHandler,
}

impl ToolEntry {
    /// 触发工具回调（异步）。
    pub async fn call(&self, args: Value) -> Result<Value, String> {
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
        let valid = reg
            .name
            .chars()
            .enumerate()
            .all(|(_i, c)| match c {
                'a'..='z' | '0'..='9' | '_' => true,
                _ => false,
            })
            && reg.name.starts_with(|c: char| c.is_ascii_lowercase())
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
            middleware: reg.middleware,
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
        self.inner.lock().expect("registry lock poisoned").tools.get(name).cloned()
    }

    pub fn tools_snapshot(&self) -> Vec<ToolEntry> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        let mut entries: Vec<ToolEntry> = inner.tools.values().cloned().collect();
        entries.sort_by(|a, b| a.name.cmp(&b.name));
        entries
    }

    pub fn register_resource(&self, reg: ResourceRegistration) {
        self.inner.lock().expect("registry lock poisoned").resources.insert(reg.uri.clone(), reg);
    }

    pub fn list_resources(&self) -> Vec<ResourceRegistration> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        inner.resources.values().cloned().collect()
    }

    pub fn read_resource(&self, uri: &str) -> Option<ResourceRegistration> {
        self.inner.lock().expect("registry lock poisoned").resources.get(uri).cloned()
    }

    pub fn register_template(&self, reg: ResourceTemplateRegistration) {
        self.inner.lock().expect("registry lock poisoned").templates.push(reg);
    }

    pub fn list_templates(&self) -> Vec<ResourceTemplateRegistration> {
        self.inner.lock().expect("registry lock poisoned").templates.clone()
    }

    pub fn register_prompt(&self, reg: PromptRegistration) {
        self.inner.lock().expect("registry lock poisoned").prompts.insert(reg.name.clone(), reg);
    }

    pub fn list_prompts(&self) -> Vec<PromptRegistration> {
        let inner = self.inner.lock().expect("registry lock poisoned");
        inner.prompts.values().cloned().collect()
    }

    pub fn get_prompt(&self, name: &str) -> Option<PromptRegistration> {
        self.inner.lock().expect("registry lock poisoned").prompts.get(name).cloned()
    }

    pub fn register_completion(&self, reg: CompletionRegistration) {
        self.inner.lock().expect("registry lock poisoned").completions.push(reg);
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
            Box::pin(async { Ok(json!({ "ok": true })) })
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
            middleware: None,
            handler: stub_handler(),
        }
    }

    #[test]
    fn register_and_lookup() {
        let registry = SharedRegistry::new();
        registry.register_tool(reg("demo_echo")).unwrap();
        let entry = registry.get_tool("demo_echo").expect("registered");
        assert_eq!(entry.name, "demo_echo");
        assert!(registry.tool_names().contains(&"demo_echo".to_string()));
    }

    #[test]
    fn duplicate_name_rejected() {
        let registry = SharedRegistry::new();
        registry.register_tool(reg("demo_echo")).unwrap();
        assert!(registry.register_tool(reg("demo_echo")).is_err());
    }

    #[test]
    fn invalid_name_rejected() {
        let registry = SharedRegistry::new();
        assert!(registry.register_tool(reg("Demo-Echo")).is_err());
        assert!(registry.register_tool(reg("")).is_err());
    }
}
