//! EGM demo server：演示 `egm-core` SDK 的动态工具/资源/提示/补全登记与
//! 分页、乐观锁、preview→apply 能力。
//!
//! 本二进制仅作为 SDK 验证用例；所有演示业务数据都在进程内存中，不落盘。
//!
//! 用法：
//! ```bash
//! # HTTP（默认 127.0.0.1:7310，Bearer token 为 dev-token）
//! egm-demo-server --transport http
//!
//! # stdio（交 Inspector / 客户端拉起）
//! egm-demo-server --transport stdio
//!
//! # 自定义地址 / token（v0.2.0 起强制 Bearer 鉴权，不再支持匿名）
//! egm-demo-server --transport http --addr 127.0.0.1:7310 --token dev-token
//! egm-demo-server --transport http --addr 127.0.0.1:7310   # 不传 --token 时由 SDK 自动生成 egm_…
//! # --no-token 已移除：传入将直接报错（匿名访问被禁止）
//! ```

use std::sync::{Arc, Mutex};

use egm_core::{
    ChangeItem, CompletionRegistration, EgmServerBuilder, PreviewMode, PreviewPlan,
    PromptRegistration, PaginationRequest, ResourceRegistration, ResourceTemplateRegistration,
    ToolFuture, ToolHandler, ToolRegistration, check_target_version, new_target_version,
    paginate, query_fingerprint, version_mismatch_envelope,
};
use serde_json::{json, Value};

/// 演示内存文档。
#[derive(Clone)]
struct DemoDoc {
    body: String,
    version: String,
}

impl DemoDoc {
    fn initial() -> Self {
        let body = "initial demo body".to_string();
        Self { version: new_target_version(body.as_bytes()), body }
    }
}

/// 演示共享状态（工具回调在 Core 工作线程触发，必须线程安全）。
struct DemoState {
    items: Vec<Value>,
    doc: Mutex<DemoDoc>,
}

fn tool_handler(state: Arc<DemoState>, name: &str) -> ToolHandler {
    match name {
        "demo_items_list" => Arc::new(move |args: Value| -> ToolFuture {
            let state = state.clone();
            Box::pin(async move {
                let req = PaginationRequest::from_args(&args);
                let fp = query_fingerprint(&args, &["cursor", "limit"]);
                match paginate(&state.items, &req, &fp, 3, 50) {
                    Ok(page) => Ok(json!({
                        "items": page.items,
                        "page": {
                            "cursor": page.page.cursor,
                            "hasMore": page.page.has_more,
                            "incomplete": page.page.incomplete,
                            "limit": page.page.limit,
                        },
                    })),
                    Err(e) => Err(format!("cursor_error: {e:?}")),
                }
            })
        }),
        "demo_doc_read" => Arc::new(move |_args: Value| -> ToolFuture {
            let state = state.clone();
            Box::pin(async move {
                let doc = state.doc.lock().expect("doc lock poisoned").clone();
                Ok(json!({ "doc": { "body": doc.body, "version": doc.version }, "targetVersion": doc.version }))
            })
        }),
        "demo_doc_write" => Arc::new(move |args: Value| -> ToolFuture {
            let state = state.clone();
            Box::pin(async move {
                let mut doc = state.doc.lock().expect("doc lock poisoned");
                let target = args.get("targetVersion").and_then(|v| v.as_str()).unwrap_or_default();
                let body = args.get("body").and_then(|v| v.as_str()).unwrap_or_default();
                let mode = PreviewMode::from_args(&args, true);
                if check_target_version(Some(target), &doc.version).is_err() {
                    let env = version_mismatch_envelope(&doc.version, Some(target), "demo_doc_write");
                    return Ok(serde_json::to_value(env).unwrap_or(Value::Null));
                }
                let plan = PreviewPlan {
                    summary: format!("update demo doc body (mode={})", mode.as_str()),
                    changes: vec![ChangeItem {
                        op: "replace".into(),
                        target: "doc.body".into(),
                        before: Some(json!(doc.body)),
                        after: Some(json!(body)),
                    }],
                };
                if matches!(mode, PreviewMode::Apply) {
                    doc.body = body.to_string();
                    doc.version = new_target_version(doc.body.as_bytes());
                }
                Ok(serde_json::to_value(plan.to_envelope(mode)).unwrap_or(Value::Null))
            })
        }),
        "demo_confirm_write" => Arc::new(move |args: Value| -> ToolFuture {
            let confirmed = args.get("confirm").and_then(|v| v.as_bool()).unwrap_or(false);
            Box::pin(async move {
                if confirmed {
                    Ok(json!({ "accepted": true, "note": "confirmed write accepted" }))
                } else {
                    Err("confirm_required: call again with confirm=true".to_string())
                }
            })
        }),
        _ => Arc::new(|_: Value| -> ToolFuture {
            Box::pin(async { Err("unknown demo tool".to_string()) })
        }),
    }
}

fn register_demo(builder: &mut EgmServerBuilder, state: Arc<DemoState>) -> anyhow::Result<()> {
    let list_schema = json!({
        "type": "object",
        "properties": {
            "cursor": { "type": "string" },
            "limit": { "type": "integer", "minimum": 1, "maximum": 50 }
        }
    });
    let write_schema = json!({
        "type": "object",
        "required": ["targetVersion", "body"],
        "properties": {
            "targetVersion": { "type": "string" },
            "body": { "type": "string" },
            "mode": { "type": "string", "enum": ["preview", "apply"] }
        }
    });
    let confirm_schema = json!({
        "type": "object",
        "properties": {
            "confirm": { "type": "boolean" },
            "body": { "type": "string" }
        }
    });

    for name in ["demo_items_list", "demo_doc_read", "demo_doc_write", "demo_confirm_write"] {
        let (schema, description) = match name {
            "demo_doc_write" => (write_schema.clone(), "乐观锁写入演示文档；preview 不落盘，apply 落盘并递增版本。"),
            "demo_confirm_write" => (confirm_schema.clone(), "MRTR 回填演示：首次返回 input_required，回填 confirm 后接受写入。"),
            _ => (list_schema.clone(), "分页演示：返回演示条目列表与游标。"),
        };
        let reg = ToolRegistration {
            name: name.into(),
            title: None,
            description: description.into(),
            input_schema: schema,
            output_schema: None,
            annotations: None,
            middleware: None,
            handler: tool_handler(state.clone(), name),
        };
        builder.register_tool(reg)?;
    }

    builder.register_resource(ResourceRegistration {
        uri: "resource://demo/hello".into(),
        name: "demo-hello".into(),
        title: Some("演示问候资源".into()),
        description: Some("一条静态文本资源。".into()),
        mime_type: Some("text/plain".into()),
        content: "hello from EGM demo".into(),
    });
    builder.register_template(ResourceTemplateRegistration {
        uri_template: "resource://demo/doc/{name}".into(),
        name: "demo-doc".into(),
        title: Some("演示文档模板".into()),
        description: Some("按名称取演示文档。".into()),
        mime_type: Some("text/plain".into()),
    });
    builder.register_prompt(PromptRegistration {
        name: "demo_summarize".into(),
        title: None,
        description: Some("把主题压缩成简短摘要。".into()),
        arguments: vec![json!({ "name": "topic", "type": "string", "description": "要总结的主题" })],
        messages: vec![
            ("user".into(), "Summarize: {{topic}}".into()),
            ("assistant".into(), "Here is a concise summary of the requested topic.".into()),
        ],
    });
    builder.register_completion(CompletionRegistration {
        ref_kind: "prompt".into(),
        ref_name: "demo_summarize".into(),
        values: vec!["briefly".into(), "detailed".into()],
    });
    Ok(())
}

#[tokio::main]
async fn main() -> anyhow::Result<()> {
    let args: Vec<String> = std::env::args().collect();

    let mut transport = "http".to_string();
    let mut addr = "127.0.0.1:7310".to_string();
    let mut token: Option<String> = Some("dev-token".to_string());
    let mut name = "egm-demo-server".to_string();
    let mut version = "0.3.0".to_string();
    let mut config_path: Option<String> = None;

    let mut i = 1;
    while i < args.len() {
        match args[i].as_str() {
            "--transport" => {
                transport = args[i + 1].clone();
                i += 2;
            }
            "--addr" => {
                addr = args[i + 1].clone();
                i += 2;
            }
            "--token" => {
                token = Some(args[i + 1].clone());
                i += 2;
            }
            "--no-token" => {
                anyhow::bail!(
                    "--no-token 已移除（EGM 0.2.0 强制 Bearer 鉴权，不允许匿名）；请用 --token <token> 或省略以自动生成 egm_…"
                );
            }
            "--name" => {
                name = args[i + 1].clone();
                i += 2;
            }
            "--version" => {
                version = args[i + 1].clone();
                i += 2;
            }
            "--config" => {
                config_path = Some(args[i + 1].clone());
                i += 2;
            }
            _ => i += 1,
        }
    }

    let state = Arc::new(DemoState {
        items: (1..=9).map(|n| json!({ "id": n, "title": format!("demo item {n}") })).collect(),
        doc: Mutex::new(DemoDoc::initial()),
    });

    let mut builder = match config_path {
        Some(path) => {
            let text = std::fs::read_to_string(&path)?;
            EgmServerBuilder::from_config_json(&text)?
        }
        None => EgmServerBuilder::new(name, version, "EGM demo MCP server over rmcp 3.16").bind_addr(addr),
    };
    if let Some(t) = token {
        builder = builder.bearer_token(t);
    }
    register_demo(&mut builder, state)?;

    let server = builder.build();
    match transport.as_str() {
        "stdio" => server.serve_stdio().await?,
        "http" => server.serve_http().await?,
        other => anyhow::bail!("unknown transport: {other}"),
    }
    Ok(())
}
