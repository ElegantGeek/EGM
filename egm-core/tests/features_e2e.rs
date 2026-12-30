//! EGM 0.10.0 新功能端到端集成测试：分页、RBAC、JWT、限流、审计/指标、OAuth 保护资源
//! 元数据、工具列表元数据、上下文处理器、TLS 握手、任务扩展（尽力而为）。
//!
//! 每个用例独立起服务，绑定 127.0.0.1:0（端口回读），结束时 `shutdown().await`；
//! 全部走原始 TCP HTTP 往返，不依赖外网。

use std::collections::HashMap;
use std::io::{Read, Write};
use std::sync::{Arc, Mutex};
use std::time::Duration;

use egm_core::{
    AuditEntry, CallToolResult, ClientAuthMode, ContentBlock, ContextToolHandler, EgmServerBuilder,
    TlsConfig, ToolContext, ToolFuture, ToolHandler, ToolRegistration,
};
use serde_json::{Value, json};

const DEFAULT_TOKEN: &str = "egm_features_default_token";

/// 解析响应体：纯 JSON 或 SSE（取 `data:` 行拼接）。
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

/// 原始 HTTP/1.1 JSON-RPC 往返（POST /mcp）。
///
/// 返回 `(HTTP 状态码, 响应头, JSON-RPC 响应 Value)`。
fn rpc(
    port: u16,
    auth: Option<&str>,
    session: Option<&str>,
    id: Option<u64>,
    method: &str,
    params: Value,
) -> (u16, HashMap<String, String>, Value) {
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

    let mut req = format!(
        "POST /mcp HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nConnection: close\r\n"
    );
    if let Some(token) = auth {
        req.push_str(&format!("Authorization: Bearer {token}\r\n"));
    }
    if let Some(s) = session {
        req.push_str(&format!("Mcp-Session-Id: {s}\r\n"));
    }
    req.push_str(&format!("Content-Length: {}\r\n\r\n", body.len()));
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

/// GET 往返（用于 OAuth 元数据路由）。
fn http_get(port: u16, path: &str) -> (u16, HashMap<String, String>, String) {
    let req = format!("GET {path} HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nConnection: close\r\n\r\n");
    let mut stream = std::net::TcpStream::connect(("127.0.0.1", port)).unwrap();
    stream
        .set_read_timeout(Some(Duration::from_secs(5)))
        .unwrap();
    stream.write_all(req.as_bytes()).unwrap();
    let mut raw = String::new();
    stream.read_to_string(&mut raw).unwrap();
    let mut parts = raw.splitn(2, "\r\n\r\n");
    let head = parts.next().unwrap_or_default();
    let body_raw = parts.next().unwrap_or("").to_string();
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
    (status, headers, body_raw)
}

/// 完成 initialize 握手，返回会话 id（未启用会话时为 None）。
fn initialize(port: u16, auth: Option<&str>, capabilities: Value) -> Option<String> {
    let (status, headers, resp) = rpc(
        port,
        auth,
        None,
        Some(1),
        "initialize",
        json!({
            "protocolVersion": "2025-11-25",
            "capabilities": capabilities,
            "clientInfo": { "name": "features-e2e", "version": "0" }
        }),
    );
    assert_eq!(status, 200, "initialize 失败: {resp}");
    assert!(resp.get("error").is_none(), "initialize 出错: {resp}");
    headers.get("mcp-session-id").cloned()
}

fn echo_handler() -> ToolHandler {
    Arc::new(|args: Value| -> ToolFuture {
        Box::pin(async move { Ok(CallToolResult::structured(json!({ "echo": args }))) })
    })
}

fn failing_handler() -> ToolHandler {
    Arc::new(|_: Value| -> ToolFuture {
        Box::pin(async { Err("intentional e2e failure".to_string()) })
    })
}

// ---------------------------------------------------------------------------
// 1. 分页
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn pagination_tools_walks_pages_in_order_and_rejects_bad_cursor() {
    let mut builder = EgmServerBuilder::new("e2e-pager", "0.10.0", "pagination")
        .bearer_token(DEFAULT_TOKEN)
        .page_size(1);
    for name in ["zeta_tool", "alpha_tool", "mu_tool"] {
        builder
            .register_tool(ToolRegistration::new(
                name,
                "paged tool",
                json!({ "type": "object" }),
                echo_handler(),
            ))
            .unwrap();
    }
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let session = initialize(port, Some(DEFAULT_TOKEN), json!({}));

    // 第一页：1 个工具 + nextCursor 非空。
    let (s1, _, r1) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(2),
        "tools/list",
        json!({}),
    );
    assert_eq!(s1, 200, "第一页: {r1}");
    let tools1 = r1["result"]["tools"].as_array().unwrap();
    assert_eq!(tools1.len(), 1);
    let cursor1 = r1["result"]["nextCursor"].as_str().unwrap().to_string();

    // 依次翻页。
    let mut collected: Vec<String> = Vec::new();
    collected.push(tools1[0]["name"].as_str().unwrap().to_string());
    let mut cursor = Some(cursor1);
    let mut pages = 1;
    while let Some(c) = cursor {
        let (s, _, r) = rpc(
            port,
            Some(DEFAULT_TOKEN),
            session.as_deref(),
            Some(2 + pages as u64),
            "tools/list",
            json!({ "cursor": c }),
        );
        assert_eq!(s, 200, "翻页: {r}");
        let tools = r["result"]["tools"].as_array().unwrap();
        assert_eq!(tools.len(), 1);
        collected.push(tools[0]["name"].as_str().unwrap().to_string());
        cursor = r["result"]["nextCursor"].as_str().map(str::to_string);
        pages += 1;
        assert!(pages <= 4, "分页未收敛");
    }
    assert_eq!(collected, vec!["alpha_tool", "mu_tool", "zeta_tool"]);
    assert_eq!(collected.len(), 3, "无重复");

    // 非法游标 → JSON-RPC -32602。
    let (s_bad, _, r_bad) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(10),
        "tools/list",
        json!({ "cursor": "!!!not-base64!!!" }),
    );
    assert!(s_bad == 200 || s_bad == 400, "非法游标状态码异常: {s_bad}");
    assert_eq!(r_bad["error"]["code"], json!(-32602), "非法游标: {r_bad}");

    running.shutdown().await;

    // pageSize=0：不分页，一次返回全部且无 nextCursor。
    let mut builder = EgmServerBuilder::new("e2e-pager-all", "0.10.0", "pagination")
        .bearer_token(DEFAULT_TOKEN)
        .page_size(0);
    for name in ["a_tool", "b_tool", "c_tool"] {
        builder
            .register_tool(ToolRegistration::new(
                name,
                "all",
                json!({ "type": "object" }),
                echo_handler(),
            ))
            .unwrap();
    }
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let session = initialize(port, Some(DEFAULT_TOKEN), json!({}));
    let (s, _, r) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(2),
        "tools/list",
        json!({}),
    );
    assert_eq!(s, 200, "不分页: {r}");
    assert_eq!(r["result"]["tools"].as_array().unwrap().len(), 3);
    assert!(r["result"].get("nextCursor").is_none());
    running.shutdown().await;
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn pagination_resources_list_walks_pages() {
    let mut builder = EgmServerBuilder::new("e2e-res-pager", "0.10.0", "pagination")
        .bearer_token(DEFAULT_TOKEN)
        .page_size(1);
    for uri in ["resource://z", "resource://a", "resource://m"] {
        builder.register_resource(egm_core::ResourceRegistration {
            uri: uri.into(),
            name: uri.into(),
            title: None,
            description: None,
            mime_type: None,
            content: "x".into(),
        });
    }
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let session = initialize(port, Some(DEFAULT_TOKEN), json!({}));

    let mut uris: Vec<String> = Vec::new();
    let mut cursor: Option<String> = None;
    let mut pages = 0;
    loop {
        let params = match &cursor {
            Some(c) => json!({ "cursor": c }),
            None => json!({}),
        };
        let (s, _, r) = rpc(
            port,
            Some(DEFAULT_TOKEN),
            session.as_deref(),
            Some(2 + pages),
            "resources/list",
            params,
        );
        assert_eq!(s, 200, "resources/list: {r}");
        let items = r["result"]["resources"].as_array().unwrap();
        assert_eq!(items.len(), 1);
        uris.push(items[0]["uri"].as_str().unwrap().to_string());
        cursor = r["result"]["nextCursor"].as_str().map(str::to_string);
        pages += 1;
        if cursor.is_none() {
            break;
        }
        assert!(pages <= 4, "分页未收敛");
    }
    assert_eq!(uris, vec!["resource://a", "resource://m", "resource://z"]);
    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 2. RBAC
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn rbac_principals_allow_and_deny() {
    let builder = EgmServerBuilder::from_config_json(
        r#"{
            "auth": {
                "token": "default-token",
                "principals": [
                    { "name": "reader", "token": "reader-token", "scopes": ["tools:list"] },
                    { "name": "caller", "token": "caller-token", "scopes": ["tools:*"] }
                ]
            }
        }"#,
    )
    .unwrap();
    let mut builder = builder;
    builder
        .register_tool(ToolRegistration::new(
            "echo_tool",
            "echo",
            json!({ "type": "object" }),
            echo_handler(),
        ))
        .unwrap();
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let session = initialize(port, Some("default-token"), json!({}));

    // reader：tools/list 放行；tools/call 403，缺 tools:call。
    let (s_list, _, r_list) = rpc(
        port,
        Some("reader-token"),
        session.as_deref(),
        Some(2),
        "tools/list",
        json!({}),
    );
    assert_eq!(s_list, 200, "reader tools/list: {r_list}");

    let (s_call, _, r_call) = rpc(
        port,
        Some("reader-token"),
        session.as_deref(),
        Some(3),
        "tools/call",
        json!({ "name": "echo_tool", "arguments": {} }),
    );
    assert_eq!(s_call, 403, "reader tools/call 应 403: {r_call}");
    assert_eq!(
        r_call["error"]["data"]["egmCode"],
        json!("PERMISSION_DENIED")
    );
    assert_eq!(
        r_call["error"]["data"]["reason"],
        json!("scope_required:tools:call")
    );

    // caller：tools:* 前缀通配，可调 tools/call。
    let (s_caller, _, r_caller) = rpc(
        port,
        Some("caller-token"),
        session.as_deref(),
        Some(4),
        "tools/call",
        json!({ "name": "echo_tool", "arguments": {} }),
    );
    assert_eq!(s_caller, 200, "caller tools/call: {r_caller}");
    assert_eq!(r_caller["result"]["isError"], json!(false));

    // 默认 auth.token 主体全权。
    let (s_default, _, r_default) = rpc(
        port,
        Some("default-token"),
        session.as_deref(),
        Some(5),
        "tools/call",
        json!({ "name": "echo_tool", "arguments": {} }),
    );
    assert_eq!(s_default, 200, "default tools/call: {r_default}");
    assert_eq!(r_default["result"]["isError"], json!(false));

    // 非全权主体提交 JSON-RPC batch 数组 / 非 JSON 体：fail-closed 400。
    for (body, expect_reason) in [
        (
            r#"[{"jsonrpc":"2.0","id":9,"method":"tools/call","params":{"name":"echo_tool","arguments":{}}}]"#,
            "invalid_request_body",
        ),
        (r#"{not-json"#, "invalid_json_body"),
        (r#"{"jsonrpc":"2.0","id":9}"#, "missing_method"),
    ] {
        let req = format!(
            "POST /mcp HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nAuthorization: Bearer reader-token\r\nContent-Length: {}\r\nConnection: close\r\n\r\n{}",
            body.len(),
            body
        );
        let mut stream = std::net::TcpStream::connect(("127.0.0.1", port)).unwrap();
        stream
            .set_read_timeout(Some(Duration::from_secs(5)))
            .unwrap();
        stream.write_all(req.as_bytes()).unwrap();
        let mut raw = String::new();
        stream.read_to_string(&mut raw).unwrap();
        let (head, body_raw) = raw.split_once("\r\n\r\n").unwrap_or((&raw, ""));
        assert!(
            head.starts_with("HTTP/1.1 400"),
            "应 400: {head} / {body_raw}"
        );
        let parsed = parse_body(body_raw);
        assert_eq!(
            parsed["error"]["data"]["reason"],
            json!(expect_reason),
            "{parsed}"
        );
    }

    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 3. JWT（HS256）
// ---------------------------------------------------------------------------

fn b64_json(value: &Value) -> String {
    use base64::Engine;
    base64::engine::general_purpose::URL_SAFE_NO_PAD.encode(serde_json::to_vec(value).unwrap())
}

fn hs256_jwt(secret: &str, payload: &Value) -> String {
    use ring::hmac;
    let header = b64_json(&json!({ "alg": "HS256" }));
    let payload_b64 = b64_json(payload);
    let signing_input = format!("{header}.{payload_b64}");
    let key = hmac::Key::new(hmac::HMAC_SHA256, secret.as_bytes());
    let tag = hmac::sign(&key, signing_input.as_bytes());
    use base64::Engine;
    let sig = base64::engine::general_purpose::URL_SAFE_NO_PAD.encode(tag.as_ref());
    format!("{signing_input}.{sig}")
}

fn now_secs() -> u64 {
    std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_secs())
        .unwrap_or(0)
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn jwt_hs256_valid_and_rejects_bad_tokens() {
    let secret = "0123456789abcdef0123456789abcdef";
    let builder = EgmServerBuilder::from_config_json(&format!(
        r#"{{
            "auth": {{
                "jwt": {{
                    "enabled": true,
                    "algorithm": "HS256",
                    "secret": "{secret}",
                    "issuer": "egm-test",
                    "audience": "egm-client"
                }}
            }}
        }}"#
    ))
    .unwrap();
    let mut builder = builder;
    builder
        .register_tool(ToolRegistration::new(
            "echo_tool",
            "echo",
            json!({ "type": "object" }),
            echo_handler(),
        ))
        .unwrap();
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let static_token = running.token().to_string();
    let session = initialize(port, Some(&static_token), json!({}));

    assert_eq!(running.status_json()["capabilities"]["jwt"], json!(true));

    // 有效 JWT（scope=tools:list）：tools/list 200，tools/call 403（无 tools:call）。
    let valid = hs256_jwt(
        secret,
        &json!({
            "sub": "jwt-user",
            "iss": "egm-test",
            "aud": "egm-client",
            "exp": now_secs() + 3600,
            "scope": ["tools:list"]
        }),
    );
    let (s_list, _, r_list) = rpc(
        port,
        Some(&valid),
        session.as_deref(),
        Some(2),
        "tools/list",
        json!({}),
    );
    assert_eq!(s_list, 200, "有效 JWT tools/list: {r_list}");

    let (s_call, _, r_call) = rpc(
        port,
        Some(&valid),
        session.as_deref(),
        Some(3),
        "tools/call",
        json!({ "name": "echo_tool", "arguments": {} }),
    );
    assert_eq!(s_call, 403, "无 tools:call 应 403: {r_call}");

    // 过期 → 401。
    let expired = hs256_jwt(
        secret,
        &json!({ "sub": "u", "iss": "egm-test", "aud": "egm-client", "exp": now_secs() - 100 }),
    );
    let (s_exp, _, r_exp) = rpc(
        port,
        Some(&expired),
        session.as_deref(),
        Some(4),
        "tools/list",
        json!({}),
    );
    assert_eq!(s_exp, 401, "过期 JWT: {r_exp}");

    // 错签名 → 401。
    let bad_sig = hs256_jwt(
        "wrong-secret-value",
        &json!({
            "sub": "u", "iss": "egm-test", "aud": "egm-client", "exp": now_secs() + 3600
        }),
    );
    let (s_sig, _, r_sig) = rpc(
        port,
        Some(&bad_sig),
        session.as_deref(),
        Some(5),
        "tools/list",
        json!({}),
    );
    assert_eq!(s_sig, 401, "错签名 JWT: {r_sig}");

    // iss 不符 → 401。
    let bad_iss = hs256_jwt(
        secret,
        &json!({ "sub": "u", "iss": "other-issuer", "aud": "egm-client", "exp": now_secs() + 3600 }),
    );
    let (s_iss, _, r_iss) = rpc(
        port,
        Some(&bad_iss),
        session.as_deref(),
        Some(6),
        "tools/list",
        json!({}),
    );
    assert_eq!(s_iss, 401, "iss 不符: {r_iss}");

    // aud 不符 → 401。
    let bad_aud = hs256_jwt(
        secret,
        &json!({ "sub": "u", "iss": "egm-test", "aud": "other-aud", "exp": now_secs() + 3600 }),
    );
    let (s_aud, _, r_aud) = rpc(
        port,
        Some(&bad_aud),
        session.as_deref(),
        Some(7),
        "tools/list",
        json!({}),
    );
    assert_eq!(s_aud, 401, "aud 不符: {r_aud}");

    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 4. 限流
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn rate_limit_rejects_excess_and_recovers() {
    let builder = EgmServerBuilder::from_config_json(
        r#"{ "rateLimit": { "enabled": true, "requestsPerSecond": 1, "burst": 1, "perToken": true } }"#,
    )
    .unwrap()
    .bearer_token(DEFAULT_TOKEN);
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let token = running.token().to_string();
    let session = initialize(port, Some(&token), json!({}));

    // 立刻连续发 3 次：至少 1 次 429，带 Retry-After 与 RATE_LIMITED。
    let mut seen_429 = false;
    let mut retry_after = None;
    for i in 0..3 {
        let (s, headers, r) = rpc(
            port,
            Some(&token),
            session.as_deref(),
            Some(10 + i),
            "tools/list",
            json!({}),
        );
        if s == 429 {
            seen_429 = true;
            retry_after = headers.get("retry-after").cloned();
            assert_eq!(
                r["error"]["data"]["egmCode"],
                json!("RATE_LIMITED"),
                "限流体: {r}"
            );
        }
    }
    assert!(seen_429, "连续请求应出现 429");
    assert!(retry_after.is_some(), "429 应带 Retry-After 头");

    assert!(running.metrics_json()["rateLimited"].as_u64().unwrap() >= 1);

    // 等待约 1.1s 令牌补充后恢复 200。
    tokio::time::sleep(Duration::from_millis(1100)).await;
    let (s, _, r) = rpc(
        port,
        Some(&token),
        session.as_deref(),
        Some(20),
        "tools/list",
        json!({}),
    );
    assert_eq!(s, 200, "恢复后应 200: {r}");

    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 5. 审计与指标
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn audit_records_http_and_tool_events_without_token_leak() {
    let builder =
        EgmServerBuilder::from_config_json(r#"{ "audit": { "enabled": true, "capacity": 64 } }"#)
            .unwrap()
            .bearer_token(DEFAULT_TOKEN);
    let mut builder = builder;
    builder
        .register_tool(ToolRegistration::new(
            "echo_tool",
            "echo",
            json!({ "type": "object" }),
            echo_handler(),
        ))
        .unwrap();
    builder
        .register_tool(ToolRegistration::new(
            "failing_tool",
            "fails",
            json!({ "type": "object" }),
            failing_handler(),
        ))
        .unwrap();
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let token = running.token().to_string();
    let session = initialize(port, Some(&token), json!({}));

    // 1 次成功 tools/list
    let (s1, _, _) = rpc(
        port,
        Some(&token),
        session.as_deref(),
        Some(2),
        "tools/list",
        json!({}),
    );
    assert_eq!(s1, 200);
    // 1 次成功 tools/call
    let (s2, _, _) = rpc(
        port,
        Some(&token),
        session.as_deref(),
        Some(3),
        "tools/call",
        json!({ "name": "echo_tool", "arguments": {} }),
    );
    assert_eq!(s2, 200);
    // 1 次工具级失败 tools/call（HTTP 200，isError=true）
    let (s3, _, r3) = rpc(
        port,
        Some(&token),
        session.as_deref(),
        Some(4),
        "tools/call",
        json!({ "name": "failing_tool", "arguments": {} }),
    );
    assert_eq!(s3, 200);
    assert_eq!(r3["result"]["isError"], json!(true));
    // 1 次 401（缺 token）
    let (s4, _, _) = rpc(
        port,
        None,
        session.as_deref(),
        Some(5),
        "tools/list",
        json!({}),
    );
    assert_eq!(s4, 401);

    let entries: Vec<AuditEntry> = running.audit_tail(10);
    assert!(!entries.is_empty(), "审计队列非空");

    let http_ok = entries
        .iter()
        .any(|e| e.kind == "http" && e.outcome == "ok");
    let http_denied = entries
        .iter()
        .any(|e| e.kind == "http" && e.outcome == "denied");
    let tool_ok = entries
        .iter()
        .any(|e| e.kind == "tool" && e.tool.as_deref() == Some("echo_tool") && e.outcome == "ok");
    let tool_error = entries.iter().any(|e| {
        e.kind == "tool" && e.tool.as_deref() == Some("failing_tool") && e.outcome == "error"
    });
    assert!(http_ok, "含 http/ok 记录");
    assert!(http_denied, "含 http/denied 记录");
    assert!(tool_ok, "含 tool/echo_tool/ok 记录");
    assert!(tool_error, "含 tool/failing_tool/error 记录");

    // 审计记录不得出现明文 token，只允许 sha256: 指纹。
    for entry in &entries {
        let serialized = serde_json::to_string(entry).unwrap();
        assert!(
            !serialized.contains(&token),
            "审计泄露明文 token: {serialized}"
        );
        if let Some(principal) = &entry.principal {
            assert!(
                principal.starts_with("sha256:"),
                "主体应为指纹: {principal}"
            );
        }
    }

    let metrics = running.metrics_json();
    assert!(metrics["toolCalls"]["ok"].as_u64().unwrap() >= 1);
    assert!(metrics["toolCalls"]["error"].as_u64().unwrap() >= 1);
    assert!(metrics["authFailures"].as_u64().unwrap() >= 1);

    let status = running.status_json();
    assert!(status.get("audit").is_some(), "status 含 audit");
    assert!(status.get("metrics").is_some(), "status 含 metrics");
    assert!(status["audit"]["size"].as_u64().unwrap() >= 4);

    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 6. OAuth 保护资源元数据（RFC 9728）
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn oauth_protected_resource_metadata_and_401_challenge() {
    let builder = EgmServerBuilder::from_config_json(
        r#"{
            "audit": { "enabled": true, "capacity": 64 },
            "oauth": {
                "protectedResource": {
                    "resource": "http://127.0.0.1/mcp",
                    "authorizationServers": ["https://auth.example.test"],
                    "scopesSupported": ["tools:list", "tools:call"]
                }
            }
        }"#,
    )
    .unwrap()
    .bearer_token(DEFAULT_TOKEN);
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();

    // 元数据路由不经鉴权：无 token GET 200。
    let (s, headers, body) = http_get(port, "/.well-known/oauth-protected-resource");
    assert_eq!(s, 200, "元数据路由: {body}");
    let meta: Value = serde_json::from_str(&body).unwrap();
    assert_eq!(meta["resource"], json!("http://127.0.0.1/mcp"));
    assert_eq!(
        meta["authorization_servers"],
        json!(["https://auth.example.test"])
    );
    assert_eq!(
        meta["scopes_supported"],
        json!(["tools:list", "tools:call"])
    );
    assert!(
        headers
            .get("content-type")
            .unwrap()
            .contains("application/json")
    );

    // 未带 token 访问 /mcp → 401，WWW-Authenticate 携带 resource_metadata。
    let (s401, h401, r401) = rpc(port, None, None, Some(2), "tools/list", json!({}));
    assert_eq!(s401, 401, "无 token: {r401}");
    let www = h401
        .get("www-authenticate")
        .cloned()
        .expect("401 应带 WWW-Authenticate");
    assert!(www.contains("resource_metadata="), "challenge: {www}");

    // 元数据路由现在经过访问策略：错误 Host 被 403 拒绝，且与正常请求一样进入审计。
    let bad_host_req = format!(
        "GET /.well-known/oauth-protected-resource HTTP/1.1\r\nHost: evil.example:{port}\r\nConnection: close\r\n\r\n"
    );
    let mut stream = std::net::TcpStream::connect(("127.0.0.1", port)).unwrap();
    stream
        .set_read_timeout(Some(Duration::from_secs(5)))
        .unwrap();
    stream.write_all(bad_host_req.as_bytes()).unwrap();
    let mut raw = String::new();
    stream.read_to_string(&mut raw).unwrap();
    assert!(raw.starts_with("HTTP/1.1 403"), "错误 Host 应 403: {raw}");
    let entries = running.audit_tail(50);
    assert!(
        entries.iter().any(|e| e.kind == "http"
            && e.path.as_deref() == Some("/.well-known/oauth-protected-resource")
            && e.status == Some(200)),
        "元数据成功请求应进入审计: {entries:?}"
    );
    assert!(
        entries.iter().any(|e| e.kind == "http"
            && e.path.as_deref() == Some("/.well-known/oauth-protected-resource")
            && e.status == Some(403)
            && e.outcome == "denied"),
        "元数据策略拒绝应进入审计: {entries:?}"
    );

    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 6b. 自定义 path 无需显式 whitelistPaths：策略自动包含端点路径
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn custom_path_is_auto_allowed_by_policy() {
    let builder = EgmServerBuilder::from_config_json(
        r#"{ "bind": { "path": "/api/mcp" }, "auth": { "token": "custom-path-token" } }"#,
    )
    .unwrap();
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let body = serde_json::to_string(&json!({
        "jsonrpc": "2.0", "id": 1, "method": "initialize",
        "params": {
            "protocolVersion": "2025-11-25",
            "capabilities": {},
            "clientInfo": { "name": "custom-path", "version": "0" }
        }
    }))
    .unwrap();
    let req = format!(
        "POST /api/mcp HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nAuthorization: Bearer custom-path-token\r\nContent-Length: {}\r\nConnection: close\r\n\r\n{}",
        body.len(),
        body
    );
    let mut stream = std::net::TcpStream::connect(("127.0.0.1", port)).unwrap();
    stream
        .set_read_timeout(Some(Duration::from_secs(5)))
        .unwrap();
    stream.write_all(req.as_bytes()).unwrap();
    let mut raw = String::new();
    stream.read_to_string(&mut raw).unwrap();
    let (head, body_raw) = raw.split_once("\r\n\r\n").unwrap_or((&raw, ""));
    assert!(
        head.starts_with("HTTP/1.1 200"),
        "自定义 path 应放行: {head} / {body_raw}"
    );
    assert!(parse_body(body_raw).get("error").is_none());
    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 7. 工具列表元数据扩展
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn tool_registry_metadata_over_http_and_rust_side() {
    let mut builder =
        EgmServerBuilder::new("e2e-meta", "0.10.0", "meta").bearer_token(DEFAULT_TOKEN);
    let meta_tool = ToolRegistration::new(
        "meta_tool",
        "metadata tool",
        json!({ "type": "object" }),
        echo_handler(),
    )
    .with_title("Meta Tool")
    .with_output_schema(json!({
        "type": "object",
        "properties": { "echo": { "type": "string" } }
    }))
    .with_annotations(json!({ "readOnlyHint": true }))
    .with_meta(json!({ "egm/taskSupport": true }));
    builder.register_tool(meta_tool).unwrap();

    // Rust 侧：builder.list_tools() 的 ToolInfo.meta / has_context。
    let infos = builder.list_tools();
    let info = infos.iter().find(|i| i.name == "meta_tool").unwrap();
    assert_eq!(info.meta, Some(json!({ "egm/taskSupport": true })));
    assert_eq!(info.title, Some("Meta Tool".to_string()));
    assert_eq!(
        info.output_schema,
        Some(json!({
            "type": "object",
            "properties": { "echo": { "type": "string" } }
        }))
    );
    assert_eq!(info.annotations, Some(json!({ "readOnlyHint": true })));
    assert!(!info.has_context);

    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let session = initialize(port, Some(DEFAULT_TOKEN), json!({}));

    let (s, _, r) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(2),
        "tools/list",
        json!({}),
    );
    assert_eq!(s, 200, "tools/list: {r}");
    let tools = r["result"]["tools"].as_array().unwrap();
    let wire = tools.iter().find(|t| t["name"] == "meta_tool").unwrap();
    assert_eq!(wire["title"], json!("Meta Tool"));
    assert_eq!(
        wire["outputSchema"],
        json!({
            "type": "object",
            "properties": { "echo": { "type": "string" } }
        })
    );
    assert_eq!(wire["annotations"]["readOnlyHint"], json!(true));
    assert_eq!(wire["_meta"]["egm/taskSupport"], json!(true));

    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 8. 上下文 / 进度（尽力而为：断言上下文字段，不抓取流式通知）
// ---------------------------------------------------------------------------

#[derive(Default)]
struct CtxProbe {
    inner: Mutex<Option<CtxInfo>>,
}

#[derive(Debug, Clone, PartialEq, Eq)]
struct CtxInfo {
    tool_name: String,
    request_id: String,
    protocol_version: Option<String>,
    progress_token: Option<String>,
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn context_handler_receives_tool_name_and_request_id() {
    let probe = Arc::new(CtxProbe::default());
    let probe_h = probe.clone();
    let handler: ContextToolHandler = Arc::new(move |_args: Value, ctx: ToolContext| {
        let info = CtxInfo {
            tool_name: ctx.tool_name().to_string(),
            request_id: ctx.request_id().to_string(),
            protocol_version: ctx.protocol_version().map(str::to_string),
            progress_token: ctx.progress_token().map(|t| {
                serde_json::to_value(t)
                    .map(|v| v.to_string())
                    .unwrap_or_default()
            }),
        };
        *probe_h.inner.lock().unwrap() = Some(info);
        Box::pin(async move { Ok(CallToolResult::structured(json!({ "ok": true })).into()) })
    });

    let mut builder =
        EgmServerBuilder::new("e2e-ctx", "0.10.0", "context").bearer_token(DEFAULT_TOKEN);
    builder
        .register_tool(ToolRegistration::with_context(
            "probe_tool",
            "context probe",
            json!({ "type": "object" }),
            handler,
        ))
        .unwrap();

    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let session = initialize(port, Some(DEFAULT_TOKEN), json!({}));

    let (s, _, r) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(42),
        "tools/call",
        json!({
            "name": "probe_tool",
            "arguments": {},
            "_meta": { "progressToken": "pt-1" }
        }),
    );
    assert_eq!(s, 200, "probe_tool: {r}");
    assert_eq!(r["result"]["isError"], json!(false));

    let info = probe.inner.lock().unwrap().clone().expect("上下文已写入");
    assert_eq!(info.tool_name, "probe_tool");
    assert_eq!(info.request_id, "42");
    assert!(info.protocol_version.is_some());
    // rmcp 分发前会把请求 `_meta` 换出到 RequestContext.meta；handler 必须从 ctx.meta 回填 progressToken。
    assert_eq!(info.progress_token.as_deref(), Some("\"pt-1\""));

    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 9. TLS（自签证书 + 自定义 CA 客户端握手）
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn tls_self_signed_server_and_client_handshake() {
    use std::net::IpAddr;
    use tokio::io::{AsyncReadExt, AsyncWriteExt};

    let dir = tempfile::TempDir::new().unwrap();
    let mut params = rcgen::CertificateParams::new(Vec::<String>::new()).unwrap();
    params.subject_alt_names = vec![rcgen::SanType::IpAddress(IpAddr::V4(
        std::net::Ipv4Addr::new(127, 0, 0, 1),
    ))];
    let key_pair = rcgen::KeyPair::generate().unwrap();
    let cert = params.self_signed(&key_pair).unwrap();
    let cert_path = dir.path().join("cert.pem");
    let key_path = dir.path().join("key.pem");
    std::fs::write(&cert_path, cert.pem()).unwrap();
    std::fs::write(&key_path, key_pair.serialize_pem()).unwrap();

    let tls_cfg = TlsConfig {
        enabled: true,
        cert_path: Some(cert_path.to_string_lossy().to_string()),
        key_path: Some(key_path.to_string_lossy().to_string()),
        client_ca_path: None,
        client_auth: ClientAuthMode::None,
    };
    let builder = EgmServerBuilder::new("e2e-tls", "0.10.0", "tls")
        .bearer_token(DEFAULT_TOKEN)
        .tls(tls_cfg);
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();

    let status = running.status_json();
    assert_eq!(status["scheme"], json!("https"));
    assert_eq!(status["capabilities"]["tls"], json!(true));
    assert_eq!(status["capabilities"]["mtls"], json!(false));

    // 客户端：只信任该自签 CA，完成 TLS 握手并发起 initialize。
    let mut root_store = rustls::RootCertStore::empty();
    root_store.add(cert.der().clone()).unwrap();
    let client_config = rustls::ClientConfig::builder_with_provider(Arc::new(
        rustls::crypto::ring::default_provider(),
    ))
    .with_safe_default_protocol_versions()
    .unwrap()
    .with_root_certificates(root_store)
    .with_no_client_auth();
    let connector = tokio_rustls::TlsConnector::from(Arc::new(client_config));

    // 慢握手连接：建立 TCP 后不发送 ClientHello，不得阻塞其他连接的 TLS 握手。
    let _stalled = tokio::net::TcpStream::connect(("127.0.0.1", port))
        .await
        .unwrap();

    let stream = tokio::net::TcpStream::connect(("127.0.0.1", port))
        .await
        .unwrap();
    let server_name =
        rustls::pki_types::ServerName::IpAddress(std::net::Ipv4Addr::new(127, 0, 0, 1).into());
    let mut tls = tokio::time::timeout(
        Duration::from_secs(5),
        connector.connect(server_name, stream),
    )
    .await
    .expect("慢握手不应阻塞后续 TLS 连接（5s 超时）")
    .unwrap();

    let body = serde_json::to_string(&json!({
        "jsonrpc": "2.0",
        "id": 1,
        "method": "initialize",
        "params": {
            "protocolVersion": "2025-11-25",
            "capabilities": {},
            "clientInfo": { "name": "tls-client", "version": "0" }
        }
    }))
    .unwrap();
    let req = format!(
        "POST /mcp HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nAuthorization: Bearer {DEFAULT_TOKEN}\r\nContent-Length: {}\r\nConnection: close\r\n\r\n",
        body.len()
    );
    tls.write_all(req.as_bytes()).await.unwrap();
    tls.write_all(body.as_bytes()).await.unwrap();

    let mut raw = Vec::new();
    let _ = tls.read_to_end(&mut raw).await;
    let text = String::from_utf8_lossy(&raw);
    assert!(text.contains(" 200 "), "TLS initialize 响应: {text}");

    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 10. 任务扩展（尽力而为）：tools/call → task → tasks/get 轮询 completed → tasks/cancel
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn tasks_extension_call_poll_and_cancel() {
    let builder = EgmServerBuilder::from_config_json(
        r#"{ "tasks": { "enabled": true, "pollIntervalMs": 50, "ttlMs": 5000 } }"#,
    )
    .unwrap()
    .bearer_token(DEFAULT_TOKEN);
    let mut builder = builder;
    builder
        .register_tool(ToolRegistration::new(
            "echo_tool",
            "echo",
            json!({ "type": "object" }),
            echo_handler(),
        ))
        .unwrap();

    // 可取消的慢工具：select 在取消令牌与释放通知之间。
    let release = Arc::new(tokio::sync::Notify::new());
    let release_h = release.clone();
    let slow: ContextToolHandler = Arc::new(move |_args: Value, ctx: ToolContext| {
        let release = release_h.clone();
        let cancel = ctx.cancelled();
        Box::pin(async move {
            tokio::select! {
                _ = cancel.cancelled() => Ok(CallToolResult::error(vec![ContentBlock::text("cancelled")]).into()),
                _ = release.notified() => Ok(CallToolResult::structured(json!({ "slow": true })).into()),
            }
        })
    });
    builder
        .register_tool(ToolRegistration::with_context(
            "slow_tool",
            "slow",
            json!({ "type": "object" }),
            slow,
        ))
        .unwrap();

    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();

    let caps = json!({ "extensions": { "io.modelcontextprotocol/tasks": {} } });
    let session = initialize(port, Some(DEFAULT_TOKEN), caps);

    // tools/call → 返回 task。
    let (s, _, r) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(2),
        "tools/call",
        json!({ "name": "echo_tool", "arguments": {} }),
    );
    assert_eq!(s, 200, "task tools/call: {r}");
    assert_eq!(r["result"]["resultType"], json!("task"));
    let task_id = r["result"]["taskId"].as_str().unwrap().to_string();
    assert!(!task_id.is_empty());

    // 轮询 tasks/get 直到 completed（最多 ~1s）。
    let mut completed = false;
    for _ in 0..20 {
        let (s, _, g) = rpc(
            port,
            Some(DEFAULT_TOKEN),
            session.as_deref(),
            Some(3),
            "tasks/get",
            json!({ "taskId": task_id }),
        );
        assert_eq!(s, 200, "tasks/get: {g}");
        if g["result"]["status"].as_str() == Some("completed") {
            assert!(g["result"].get("result").is_some(), "completed 应带 result");
            completed = true;
            break;
        }
        tokio::time::sleep(Duration::from_millis(50)).await;
    }
    assert!(completed, "echo 任务应在 ~1s 内 completed");

    // 慢工具任务：发起后立即 cancel，轮询到 cancelled。
    let (s2, _, r2) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(4),
        "tools/call",
        json!({ "name": "slow_tool", "arguments": {} }),
    );
    assert_eq!(s2, 200, "slow task tools/call: {r2}");
    let slow_task_id = r2["result"]["taskId"].as_str().unwrap().to_string();

    let (s_cancel, _, r_cancel) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(5),
        "tasks/cancel",
        json!({ "taskId": slow_task_id }),
    );
    assert_eq!(s_cancel, 200, "tasks/cancel: {r_cancel}");

    let mut cancelled = false;
    for _ in 0..20 {
        let (s, _, g) = rpc(
            port,
            Some(DEFAULT_TOKEN),
            session.as_deref(),
            Some(6),
            "tasks/get",
            json!({ "taskId": slow_task_id }),
        );
        assert_eq!(s, 200, "tasks/get after cancel: {g}");
        if g["result"]["status"].as_str() == Some("cancelled") {
            cancelled = true;
            break;
        }
        tokio::time::sleep(Duration::from_millis(50)).await;
    }
    assert!(cancelled, "慢任务应在 cancel 后到达 cancelled");

    running.shutdown().await;
}

// ---------------------------------------------------------------------------
// 11. 任务路径纳入 maxConcurrent 上限
// ---------------------------------------------------------------------------

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn tasks_respect_max_concurrent_limit() {
    let builder = EgmServerBuilder::from_config_json(
        r#"{ "session": { "maxConcurrent": 1 }, "tasks": { "enabled": true, "pollIntervalMs": 50, "ttlMs": 5000 } }"#,
    )
    .unwrap()
    .bearer_token(DEFAULT_TOKEN);
    let mut builder = builder;
    let slow: ContextToolHandler = Arc::new(move |_args: Value, ctx: ToolContext| {
        let cancel = ctx.cancelled();
        Box::pin(async move {
            tokio::select! {
                _ = cancel.cancelled() => Ok(CallToolResult::error(vec![ContentBlock::text("cancelled")]).into()),
                _ = tokio::time::sleep(Duration::from_secs(30)) => Ok(CallToolResult::structured(json!({ "slow": true })).into()),
            }
        })
    });
    builder
        .register_tool(ToolRegistration::with_context(
            "slow_tool",
            "slow",
            json!({ "type": "object" }),
            slow,
        ))
        .unwrap();
    let mut running = builder.build().start_http().await.unwrap();
    let port = running.port();
    let caps = json!({ "extensions": { "io.modelcontextprotocol/tasks": {} } });
    let session = initialize(port, Some(DEFAULT_TOKEN), caps);

    // 第一个任务占满唯一任务槽位。
    let (s1, _, r1) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(2),
        "tools/call",
        json!({ "name": "slow_tool", "arguments": {} }),
    );
    assert_eq!(s1, 200, "first task: {r1}");
    assert_eq!(r1["result"]["resultType"], json!("task"));
    let task_id = r1["result"]["taskId"].as_str().unwrap().to_string();

    // 第二个任务应被 maxConcurrent 上限拒绝（error -32603 max_concurrent_reached）。
    let (s2, _, r2) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(3),
        "tools/call",
        json!({ "name": "slow_tool", "arguments": {} }),
    );
    assert_eq!(s2, 200, "second task response: {r2}");
    assert_eq!(r2["error"]["code"], json!(-32603), "second task: {r2}");
    assert!(
        r2["error"]["message"]
            .as_str()
            .unwrap_or_default()
            .contains("max_concurrent_reached"),
        "second task reason: {r2}"
    );

    // 取消第一个任务后释放槽位，再次创建任务应成功。
    let (sc, _, rc) = rpc(
        port,
        Some(DEFAULT_TOKEN),
        session.as_deref(),
        Some(4),
        "tasks/cancel",
        json!({ "taskId": task_id }),
    );
    assert_eq!(sc, 200, "cancel: {rc}");
    let mut slot_freed = false;
    for i in 0..40 {
        tokio::time::sleep(Duration::from_millis(25)).await;
        let (s, _, r) = rpc(
            port,
            Some(DEFAULT_TOKEN),
            session.as_deref(),
            Some(10 + i),
            "tools/call",
            json!({ "name": "slow_tool", "arguments": {} }),
        );
        if r.get("result").is_some() {
            assert_eq!(r["result"]["resultType"], json!("task"), "retry task: {r}");
            slot_freed = true;
            break;
        }
        assert_eq!(s, 200);
    }
    assert!(slot_freed, "取消任务后应释放并发槽位");
    running.shutdown().await;
}
