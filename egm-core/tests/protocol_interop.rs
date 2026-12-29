//! MCP 协议互操作集成测试：通过真实 Streamable HTTP + Bearer + Session 头，
//! 走通 initialize → initialized → tools/list → tools/call（成功 / 工具错误 / 未知工具）→
//! resources/list/read → templates/list → prompts/list/get → completion/complete →
//! logging/setLevel。
//!
//! 仅使用 egm-core 公开 API + 原始 TCP HTTP 客户端，不引入额外依赖；token 为占位测试值。

use std::io::{Read, Write};
use std::sync::Arc;
use std::time::Duration;

use egm_core::{
    CallToolResult, CompletionRegistration, EgmServerBuilder, PromptRegistration,
    ResourceRegistration, ResourceTemplateRegistration, RunningServer, ToolFuture, ToolHandler,
    ToolRegistration,
};
use serde_json::{Value, json};

const TEST_TOKEN: &str = "egm_test_token";

/// 启动最小演示服务器，返回运行句柄与监听端口。
async fn setup() -> (RunningServer, u16) {
    let echo: ToolHandler = Arc::new(|args: Value| -> ToolFuture {
        Box::pin(async move { Ok(CallToolResult::structured(json!({ "echo": args }))) })
    });
    let failing: ToolHandler = Arc::new(|_: Value| -> ToolFuture {
        Box::pin(async { Err("intentional test failure".to_string()) })
    });

    let mut builder = EgmServerBuilder::new("interop-test", "0.9.0", "protocol interop test")
        .bind_addr("127.0.0.1:0")
        .bearer_token(TEST_TOKEN);

    builder
        .register_tool(ToolRegistration {
            name: "echo_tool".into(),
            title: None,
            description: "echo arguments".into(),
            input_schema: json!({ "type": "object" }),
            output_schema: None,
            annotations: None,
            meta: None,
            context_handler: None,
            handler: echo,
        })
        .unwrap();
    builder
        .register_tool(ToolRegistration {
            name: "failing_tool".into(),
            title: None,
            description: "always fails".into(),
            input_schema: json!({ "type": "object" }),
            output_schema: None,
            annotations: None,
            meta: None,
            context_handler: None,
            handler: failing,
        })
        .unwrap();

    builder.register_resource(ResourceRegistration {
        uri: "resource://example/hello".into(),
        name: "example-hello".into(),
        title: None,
        description: None,
        mime_type: Some("text/plain".into()),
        content: "hello from interop".into(),
    });
    builder.register_template(ResourceTemplateRegistration {
        uri_template: "resource://doc/{name}".into(),
        name: "example-doc".into(),
        title: None,
        description: None,
        mime_type: Some("text/plain".into()),
    });
    builder.register_prompt(PromptRegistration {
        name: "example_summarize".into(),
        title: None,
        description: Some("summarize".into()),
        arguments: vec![json!({ "name": "topic", "type": "string" })],
        messages: vec![
            ("user".into(), "Summarize: {{topic}}".into()),
            (
                "assistant".into(),
                "Here is a concise summary of the requested topic.".into(),
            ),
        ],
    });
    builder.register_completion(CompletionRegistration {
        ref_kind: "prompt".into(),
        ref_name: "example_summarize".into(),
        values: vec!["briefly".into(), "detailed".into()],
    });

    let running = builder.build().start_http().await.unwrap();
    let port = running.port();
    (running, port)
}

/// 原始 HTTP 往返：返回 (status, 响应头, JSON-RPC 响应 Value)。
fn request(
    port: u16,
    token: &str,
    session: Option<&str>,
    id: Option<u64>,
    method: &str,
    params: Value,
) -> (u16, std::collections::HashMap<String, String>, Value) {
    let body = match id {
        Some(id) => serde_json::to_string(&json!({
            "jsonrpc": "2.0",
            "id": id,
            "method": method,
            "params": params,
        }))
        .unwrap(),
        None => serde_json::to_string(&json!({ "jsonrpc": "2.0", "method": method })).unwrap(),
    };

    let session_header = match session {
        Some(s) => format!("mcp-session-id: {s}\r\n"),
        None => String::new(),
    };
    let mut req = format!(
        "POST /mcp HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nAuthorization: Bearer {token}\r\n{session_header}Content-Length: {}\r\nConnection: close\r\n\r\n",
        body.len()
    );
    req.push_str(&body);

    let mut stream = std::net::TcpStream::connect(("127.0.0.1", port)).unwrap();
    stream
        .set_read_timeout(Some(Duration::from_secs(5)))
        .unwrap();
    stream.write_all(req.as_bytes()).unwrap();

    let mut raw = String::new();
    stream.read_to_string(&mut raw).unwrap();

    let mut parts = raw.splitn(2, "\r\n\r\n");
    let head = parts.next().unwrap_or_default();
    let body_raw = parts.next().unwrap_or("");
    let mut headers: std::collections::HashMap<String, String> = std::collections::HashMap::new();
    let mut lines = head.lines();
    let status = lines
        .next()
        .and_then(|l| l.split_whitespace().nth(1))
        .and_then(|s| s.parse::<u16>().ok())
        .unwrap_or(0);
    for line in lines {
        if let Some((k, v)) = line.split_once(": ") {
            headers.insert(k.to_lowercase(), v.to_string());
        }
    }

    // 响应可能是纯 JSON，也可能是 SSE（取 `data:` 行拼接）。
    let parsed = if body_raw.contains("data: ") {
        let data: String = body_raw
            .lines()
            .filter_map(|l| l.strip_prefix("data: "))
            .collect::<Vec<_>>()
            .join("\n");
        serde_json::from_str(data.trim()).unwrap_or(Value::Null)
    } else {
        serde_json::from_str(body.trim()).unwrap_or(Value::Null)
    };
    (status, headers, parsed)
}

fn result(resp: &Value) -> &Value {
    resp.get("result").unwrap_or(&Value::Null)
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn protocol_interop() {
    let (_running, port) = setup().await;

    // initialize
    let (status, headers, resp) = request(
        port,
        TEST_TOKEN,
        None,
        Some(1),
        "initialize",
        json!({
            "protocolVersion": "2025-11-25",
            "capabilities": {},
            "clientInfo": { "name": "interop-client", "version": "0" }
        }),
    );
    assert_eq!(status, 200, "initialize 响应: {resp}");
    assert!(resp.get("error").is_none(), "initialize 出错: {resp}");
    assert_eq!(result(&resp)["serverInfo"]["name"], json!("interop-test"));
    let session = headers.get("mcp-session-id").cloned();

    // notifications/initialized → 202
    let (status, _, _) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        None,
        "notifications/initialized",
        Value::Null,
    );
    assert_eq!(status, 202, "initialized 通知应返回 202");

    // tools/list：只含用户注册工具，无内置元工具，无 middleware 字段。
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(2),
        "tools/list",
        json!({}),
    );
    assert_eq!(status, 200, "tools/list 响应: {resp}");
    let tools = &result(&resp)["tools"];
    let names: Vec<&str> = tools
        .as_array()
        .unwrap()
        .iter()
        .filter_map(|t| t["name"].as_str())
        .collect();
    assert!(names.contains(&"echo_tool"));
    assert!(names.contains(&"failing_tool"));
    assert!(!names.contains(&"egm_server_status"));
    assert!(!names.contains(&"egm_audit_tail"));
    for tool in tools.as_array().unwrap() {
        assert!(tool.get("meta").and_then(|m| m.get("middleware")).is_none());
    }

    // tools/call 成功：原生 CallToolResult，无 ok/data/nextActions 信封。
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(3),
        "tools/call",
        json!({ "name": "echo_tool", "arguments": { "x": 1 } }),
    );
    assert_eq!(status, 200, "tools/call 响应: {resp}");
    let res = result(&resp);
    assert_eq!(res["isError"], json!(false));
    assert_eq!(res["structuredContent"]["echo"]["x"], json!(1));
    assert!(res.get("ok").is_none());
    assert!(res.get("data").is_none());
    assert!(res.get("nextActions").is_none());

    // tools/call 工具错误：isError = true，文本携带错误信息。
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(4),
        "tools/call",
        json!({ "name": "failing_tool", "arguments": {} }),
    );
    assert_eq!(status, 200, "tools/call 错误响应: {resp}");
    let res = result(&resp);
    assert_eq!(res["isError"], json!(true));
    let text = serde_json::to_string(&res["content"]).unwrap();
    assert!(text.contains("intentional test failure"), "text: {text}");

    // tools/call 未知工具：isError = true，tool_not_found。
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(5),
        "tools/call",
        json!({ "name": "does_not_exist", "arguments": {} }),
    );
    assert_eq!(status, 200, "未知工具响应: {resp}");
    let res = result(&resp);
    assert_eq!(res["isError"], json!(true));
    let text = serde_json::to_string(&res["content"]).unwrap();
    assert!(
        text.contains("tool_not_found: does_not_exist"),
        "text: {text}"
    );

    // resources/list
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(6),
        "resources/list",
        json!({}),
    );
    assert_eq!(status, 200, "resources/list: {resp}");
    let uris: Vec<&str> = result(&resp)["resources"]
        .as_array()
        .unwrap()
        .iter()
        .filter_map(|r| r["uri"].as_str())
        .collect();
    assert!(uris.contains(&"resource://example/hello"));

    // resources/read
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(7),
        "resources/read",
        json!({ "uri": "resource://example/hello" }),
    );
    assert_eq!(status, 200, "resources/read: {resp}");
    let text = serde_json::to_string(&result(&resp)["contents"]).unwrap();
    assert!(text.contains("hello from interop"), "text: {text}");

    // resources/templates/list
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(8),
        "resources/templates/list",
        json!({}),
    );
    assert_eq!(status, 200, "templates/list: {resp}");
    let tnames: Vec<&str> = result(&resp)["resourceTemplates"]
        .as_array()
        .unwrap()
        .iter()
        .filter_map(|t| t["uriTemplate"].as_str())
        .collect();
    assert!(tnames.contains(&"resource://doc/{name}"));

    // prompts/list
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(9),
        "prompts/list",
        json!({}),
    );
    assert_eq!(status, 200, "prompts/list: {resp}");
    let pnames: Vec<&str> = result(&resp)["prompts"]
        .as_array()
        .unwrap()
        .iter()
        .filter_map(|p| p["name"].as_str())
        .collect();
    assert!(pnames.contains(&"example_summarize"));

    // prompts/get
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(10),
        "prompts/get",
        json!({ "name": "example_summarize" }),
    );
    assert_eq!(status, 200, "prompts/get: {resp}");
    assert_eq!(result(&resp)["messages"].as_array().unwrap().len(), 2);

    // completion/complete
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(11),
        "completion/complete",
        json!({
            "ref": { "type": "ref/prompt", "name": "example_summarize" },
            "argument": { "name": "topic", "value": "b" }
        }),
    );
    assert_eq!(status, 200, "completion/complete: {resp}");
    let values: Vec<&str> = result(&resp)["completion"]["values"]
        .as_array()
        .unwrap()
        .iter()
        .filter_map(|v| v.as_str())
        .collect();
    assert!(values.contains(&"briefly"));

    // logging/setLevel（deprecated 但仍被接受）。
    let (status, _, resp) = request(
        port,
        TEST_TOKEN,
        session.as_deref(),
        Some(12),
        "logging/setLevel",
        json!({ "level": "info" }),
    );
    assert_eq!(status, 200, "logging/setLevel: {resp}");
    assert!(resp.get("error").is_none());
}
