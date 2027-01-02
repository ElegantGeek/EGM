//! 0.13.0 动态工具与工具级开关协议级集成测试（真实 HTTP + Bearer + Session）。

use std::collections::HashMap;
use std::io::{Read, Write};
use std::sync::Arc;
use std::time::Duration;

use egm_core::{
    CallToolResult, EgmServer, EgmServerBuilder, ToolFuture, ToolHandler, ToolRegistration,
    ToolUpsertOutcome,
};
use serde_json::{Value, json};

const TOKEN: &str = "egm_dynamic_test_token";

fn parse_body(body_raw: &str) -> Value {
    if body_raw.contains("data: ") {
        let data: String = body_raw
            .lines()
            .filter_map(|l| l.strip_prefix("data: "))
            .collect::<Vec<_>>()
            .join("\n");
        serde_json::from_str(data.trim()).unwrap_or(Value::Null)
    } else {
        serde_json::from_str(body_raw.trim()).unwrap_or(Value::Null)
    }
}

fn rpc(
    port: u16,
    session: Option<&str>,
    id: u64,
    method: &str,
    params: Value,
) -> (u16, HashMap<String, String>, Value) {
    let body = serde_json::to_string(&json!({
        "jsonrpc": "2.0", "id": id, "method": method, "params": params,
    }))
    .unwrap();
    let mut req = format!(
        "POST /mcp HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nAuthorization: Bearer {TOKEN}\r\nConnection: close\r\n"
    );
    if let Some(s) = session {
        req.push_str(&format!("Mcp-Session-Id: {s}\r\n"));
    }
    req.push_str(&format!("Content-Length: {}\r\n\r\n{body}", body.len()));
    let mut stream = std::net::TcpStream::connect(("127.0.0.1", port)).unwrap();
    stream
        .set_read_timeout(Some(Duration::from_secs(10)))
        .unwrap();
    stream.write_all(req.as_bytes()).unwrap();
    let mut raw = String::new();
    stream.read_to_string(&mut raw).unwrap();
    let mut parts = raw.splitn(2, "\r\n\r\n");
    let head = parts.next().unwrap_or_default();
    let body_raw = parts.next().unwrap_or("");
    let mut headers: HashMap<String, String> = HashMap::new();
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
    (status, headers, parse_body(body_raw))
}

fn init_session(port: u16) -> Option<String> {
    let (status, headers, resp) = rpc(
        port,
        None,
        1,
        "initialize",
        json!({
            "protocolVersion": "2025-11-25",
            "capabilities": {},
            "clientInfo": { "name": "dynamic-test", "version": "0" }
        }),
    );
    assert_eq!(status, 200, "initialize: {resp}");
    assert!(resp.get("error").is_none(), "initialize error: {resp}");
    headers.get("mcp-session-id").cloned()
}

fn echo_handler(label: &'static str) -> ToolHandler {
    Arc::new(move |args: Value| -> ToolFuture {
        Box::pin(async move {
            Ok(CallToolResult::structured(
                json!({"handler": label, "args": args}),
            ))
        })
    })
}

fn reg(name: &str, label: &'static str) -> ToolRegistration {
    ToolRegistration::new(
        name,
        "dynamic",
        json!({"type": "object"}),
        echo_handler(label),
    )
}

fn tool_names(resp: &Value) -> Vec<String> {
    resp["result"]["tools"]
        .as_array()
        .map(|a| {
            a.iter()
                .filter_map(|t| t["name"].as_str().map(str::to_string))
                .collect()
        })
        .unwrap_or_default()
}

fn setup(page_size: usize) -> EgmServer {
    let mut b = EgmServerBuilder::new("dyn-test", "0.13.0", "dynamic tools")
        .bearer_token(TOKEN)
        .page_size(page_size);
    b.register_tool(reg("alpha_tool", "alpha")).unwrap();
    b.register_tool(reg("zeta_tool", "zeta")).unwrap();
    b.build()
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn dynamic_upsert_toggle_unregister_and_replace() {
    let mut running = setup(50).start_http().await.unwrap();
    let port = running.port();
    let session = init_session(port);

    let registry = running.registry();
    let mut changes = registry.subscribe_changes();
    assert_eq!(
        registry
            .upsert_tool(reg("com.example.echo", "old"))
            .unwrap(),
        ToolUpsertOutcome::Inserted
    );
    assert_eq!(changes.try_recv().unwrap(), egm_core::RegistryChange::Tools);

    let (s, _, r) = rpc(port, session.as_deref(), 2, "tools/list", json!({}));
    assert_eq!(s, 200);
    assert_eq!(
        tool_names(&r),
        vec!["alpha_tool", "com.example.echo", "zeta_tool"]
    );

    // call dynamic -> old handler
    let (_, _, r) = rpc(
        port,
        session.as_deref(),
        3,
        "tools/call",
        json!({"name": "com.example.echo", "arguments": {"x": 1}}),
    );
    assert_eq!(r["result"]["structuredContent"]["handler"], json!("old"));

    // disable -> tools/list hidden, call tool_disabled
    assert!(registry.set_tool_enabled("com.example.echo", false));
    let (_, _, r) = rpc(port, session.as_deref(), 4, "tools/list", json!({}));
    assert_eq!(tool_names(&r), vec!["alpha_tool", "zeta_tool"]);
    let (_, _, r) = rpc(
        port,
        session.as_deref(),
        5,
        "tools/call",
        json!({"name": "com.example.echo", "arguments": {}}),
    );
    assert_eq!(r["result"]["isError"], json!(true));
    assert!(
        r["result"]["content"][0]["text"]
            .as_str()
            .unwrap()
            .contains("tool_disabled: com.example.echo")
    );

    // replace disabled tool -> keep disabled, new handler stored
    assert_eq!(
        registry
            .upsert_tool(reg("com.example.echo", "new"))
            .unwrap(),
        ToolUpsertOutcome::Replaced
    );
    assert_eq!(registry.tool_enabled("com.example.echo"), Some(false));
    let (_, _, r) = rpc(
        port,
        session.as_deref(),
        6,
        "tools/call",
        json!({"name": "com.example.echo", "arguments": {}}),
    );
    assert!(
        r["result"]["content"][0]["text"]
            .as_str()
            .unwrap()
            .contains("tool_disabled: com.example.echo")
    );

    // re-enable -> new handler called
    assert!(registry.set_tool_enabled("com.example.echo", true));
    let (_, _, r) = rpc(
        port,
        session.as_deref(),
        7,
        "tools/call",
        json!({"name": "com.example.echo", "arguments": {}}),
    );
    assert_eq!(r["result"]["structuredContent"]["handler"], json!("new"));

    // replace enabled tool -> new handler
    assert_eq!(
        registry
            .upsert_tool(reg("com.example.echo", "newer"))
            .unwrap(),
        ToolUpsertOutcome::Replaced
    );
    let (_, _, r) = rpc(
        port,
        session.as_deref(),
        8,
        "tools/call",
        json!({"name": "com.example.echo", "arguments": {}}),
    );
    assert_eq!(r["result"]["structuredContent"]["handler"], json!("newer"));

    // unregister -> tools/list hidden, call tool_not_found; second unregister false/no broadcast
    while changes.try_recv().is_ok() {}
    assert!(registry.unregister_tool("com.example.echo"));
    assert_eq!(changes.try_recv().unwrap(), egm_core::RegistryChange::Tools);
    assert!(!registry.unregister_tool("com.example.echo"));
    assert!(changes.try_recv().is_err());
    let (_, _, r) = rpc(port, session.as_deref(), 9, "tools/list", json!({}));
    assert_eq!(tool_names(&r), vec!["alpha_tool", "zeta_tool"]);
    let (_, _, r) = rpc(
        port,
        session.as_deref(),
        10,
        "tools/call",
        json!({"name": "com.example.echo", "arguments": {}}),
    );
    assert!(
        r["result"]["content"][0]["text"]
            .as_str()
            .unwrap()
            .contains("tool_not_found: com.example.echo")
    );

    // status_json fields
    let st = running.status_json();
    assert_eq!(st["tools"], json!(["alpha_tool", "zeta_tool"]));
    assert_eq!(st["toolCount"], json!(2));
    assert_eq!(st["disabledTools"], json!([]));
    assert_eq!(st["registeredToolCount"], json!(2));
    registry
        .upsert_tool(reg("com.example.echo", "old"))
        .unwrap();
    registry.set_tool_enabled("com.example.echo", false);
    let st = running.status_json();
    assert_eq!(st["tools"], json!(["alpha_tool", "zeta_tool"]));
    assert_eq!(st["toolCount"], json!(2));
    assert_eq!(st["disabledTools"], json!(["com.example.echo"]));
    assert_eq!(st["registeredToolCount"], json!(3));
    // host view vs enabled view
    assert_eq!(registry.list_tools().len(), 3);
    assert_eq!(registry.list_enabled_tools().len(), 2);
    let host_view = registry.list_tools();
    assert_eq!(host_view[1].name, "com.example.echo");
    assert!(!host_view[1].enabled);
    running.shutdown().await;
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn pagination_counts_only_enabled_tools() {
    let mut b = EgmServerBuilder::new("dyn-page", "0.13.0", "dynamic")
        .bearer_token(TOKEN)
        .page_size(1);
    b.register_tool(reg("alpha_tool", "alpha")).unwrap();
    b.register_tool(reg("zeta_tool", "zeta")).unwrap();
    b.register_tool(reg("mid_tool", "mid")).unwrap();
    let mut running = b.build().start_http().await.unwrap();
    let port = running.port();
    let session = init_session(port);
    let registry = running.registry();

    // enabled sorted: alpha, mid, zeta -> page 1 alpha, page 2 mid, page 3 zeta
    let (_, _, r1) = rpc(port, session.as_deref(), 2, "tools/list", json!({}));
    assert_eq!(tool_names(&r1), vec!["alpha_tool"]);
    let cursor = r1["result"]["nextCursor"].as_str().unwrap().to_string();
    let (_, _, r2) = rpc(
        port,
        session.as_deref(),
        3,
        "tools/list",
        json!({"cursor": cursor}),
    );
    assert_eq!(tool_names(&r2), vec!["mid_tool"]);

    // disable first enabled -> pages start at mid, no empty page for disabled
    registry.set_tool_enabled("alpha_tool", false);
    let (_, _, r) = rpc(port, session.as_deref(), 4, "tools/list", json!({}));
    assert_eq!(tool_names(&r), vec!["mid_tool"]);
    let cursor = r["result"]["nextCursor"].as_str().unwrap().to_string();
    let (_, _, r) = rpc(
        port,
        session.as_deref(),
        5,
        "tools/list",
        json!({"cursor": cursor}),
    );
    assert_eq!(tool_names(&r), vec!["zeta_tool"]);
    running.shutdown().await;
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn inflight_call_uses_entry_snapshot_when_replaced_or_unregistered() {
    let mut running = setup(50).start_http().await.unwrap();
    let port = running.port();
    let session = init_session(port);
    let registry = running.registry();
    let started = Arc::new(std::sync::atomic::AtomicBool::new(false));
    let release = Arc::new(std::sync::atomic::AtomicBool::new(false));
    let started_h = started.clone();
    let release_h = release.clone();
    let old_handler: ToolHandler = Arc::new(move |_: Value| -> ToolFuture {
        let started = started_h.clone();
        let release = release_h.clone();
        Box::pin(async move {
            started.store(true, std::sync::atomic::Ordering::SeqCst);
            while !release.load(std::sync::atomic::Ordering::SeqCst) {
                tokio::time::sleep(Duration::from_millis(5)).await;
            }
            Ok(CallToolResult::structured(json!({"handler": "old"})))
        })
    });
    registry
        .upsert_tool(ToolRegistration::new(
            "com.example.slow",
            "slow",
            json!({"type": "object"}),
            old_handler,
        ))
        .unwrap();

    let port_copy = port;
    let session_copy = session.clone();
    let call = std::thread::spawn(move || {
        rpc(
            port_copy,
            session_copy.as_deref(),
            10,
            "tools/call",
            json!({"name": "com.example.slow", "arguments": {}}),
        )
    });
    for _ in 0..200 {
        if started.load(std::sync::atomic::Ordering::SeqCst) {
            break;
        }
        std::thread::sleep(Duration::from_millis(5));
    }
    assert!(
        started.load(std::sync::atomic::Ordering::SeqCst),
        "旧 handler 未开始执行"
    );

    // 在途期间替换并卸载同名工具
    registry
        .upsert_tool(ToolRegistration::new(
            "com.example.slow",
            "new",
            json!({"type": "object"}),
            echo_handler("new"),
        ))
        .unwrap();
    assert!(registry.unregister_tool("com.example.slow"));
    release.store(true, std::sync::atomic::Ordering::SeqCst);
    let (_, _, r) = call.join().unwrap();
    assert_eq!(r["result"]["structuredContent"]["handler"], json!("old"));

    // 新调用已卸载 -> tool_not_found
    let (_, _, r) = rpc(
        port,
        session.as_deref(),
        11,
        "tools/call",
        json!({"name": "com.example.slow", "arguments": {}}),
    );
    assert!(
        r["result"]["content"][0]["text"]
            .as_str()
            .unwrap()
            .contains("tool_not_found: com.example.slow")
    );
    running.shutdown().await;
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn empty_addresses_start_skips_tls_certificate_loading() {
    let cfg = r#"{"network":{"addresses":[]},"tls":{"enabled":true,"certPath":"/definitely/missing/cert.pem","keyPath":"/definitely/missing/key.pem"}}"#;
    let server = EgmServerBuilder::from_config_json(cfg)
        .unwrap()
        .bearer_token(TOKEN)
        .build();
    let mut running = server.start_http().await.unwrap();
    assert_eq!(running.status_json()["running"], json!(false));
    assert!(running.addrs().is_empty());
    running.shutdown().await;

    let cfg_nonempty = r#"{"network":{"addresses":["127.0.0.1"]},"tls":{"enabled":true,"certPath":"/definitely/missing/cert.pem","keyPath":"/definitely/missing/key.pem"}}"#;
    let err = match EgmServerBuilder::from_config_json(cfg_nonempty)
        .unwrap()
        .bearer_token(TOKEN)
        .build()
        .start_http()
        .await
    {
        Ok(_) => panic!("非空地址应尝试加载 TLS 并报错"),
        Err(e) => e,
    };
    let msg = err.to_string().to_lowercase();
    assert!(
        msg.contains("tls") || msg.contains("cert") || msg.contains("no such file"),
        "非空地址应尝试加载 TLS 并报错: {err}"
    );
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn disabled_tool_call_does_not_create_task_when_tasks_enabled() {
    let mut b = EgmServerBuilder::from_config_json(
        r#"{"tasks":{"enabled":true,"pollIntervalMs":50,"ttlMs":5000}}"#,
    )
    .unwrap()
    .bearer_token(TOKEN);
    b.register_tool(reg("alpha_tool", "alpha")).unwrap();
    let mut running = b.build().start_http().await.unwrap();
    let port = running.port();
    let body = serde_json::to_string(&json!({
        "jsonrpc": "2.0", "id": 1, "method": "initialize",
        "params": {
            "protocolVersion": "2025-11-25",
            "capabilities": {"extensions": {"io.modelcontextprotocol/tasks": {}}},
            "clientInfo": {"name": "dyn-task-test", "version": "0"}
        }
    }))
    .unwrap();
    // 复用 rpc 的 HTTP 请求结构，手工带 tasks 能力初始化并读取会话。
    let req = format!(
        "POST /mcp HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nAuthorization: Bearer {TOKEN}\r\nConnection: close\r\nContent-Length: {}\r\n\r\n{body}",
        body.len()
    );
    let mut stream = std::net::TcpStream::connect(("127.0.0.1", port)).unwrap();
    stream
        .set_read_timeout(Some(Duration::from_secs(5)))
        .unwrap();
    stream.write_all(req.as_bytes()).unwrap();
    let mut raw = String::new();
    stream.read_to_string(&mut raw).unwrap();
    let head = raw.split("\r\n\r\n").next().unwrap_or_default();
    let session = head.lines().find_map(|l| {
        l.split_once(": ").and_then(|(k, v)| {
            k.eq_ignore_ascii_case("mcp-session-id")
                .then(|| v.trim().to_string())
        })
    });

    let registry = running.registry();
    registry.upsert_tool(reg("com.example.dyn", "dyn")).unwrap();
    registry.set_tool_enabled("com.example.dyn", false);

    let (_, _, r) = rpc(
        port,
        session.as_deref(),
        2,
        "tools/call",
        json!({"name": "com.example.dyn", "arguments": {}}),
    );
    assert_eq!(
        r["result"]["isError"],
        json!(true),
        "禁用工具不应创建任务: {r}"
    );
    assert!(r["result"].get("taskId").is_none());
    assert!(
        r["result"]["content"][0]["text"]
            .as_str()
            .unwrap()
            .contains("tool_disabled: com.example.dyn")
    );
    running.shutdown().await;
}
