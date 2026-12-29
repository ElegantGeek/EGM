//! MCP 协议版本兼容矩阵集成测试。
//!
//! 覆盖 5 个协议版本：`2024-11-05`、`2025-03-26`、`2025-06-18`、`2025-11-25`、
//! `2026-07-28`。每个版本起一个独立 HTTP 服务，走通
//! initialize → initialized → tools/list → tools/call（成功 / 工具错误），
//! 并校验鉴权拒绝与不支持版本的 initialize 拒绝路径。
//!
//! 仅使用 egm-core 公开 API + 原始 TCP HTTP 客户端，不引入额外依赖。

use std::io::{Read, Write};
use std::sync::Arc;
use std::time::Duration;

use egm_core::{
    CallToolResult, EgmServerBuilder, ResourceRegistration, RunningServer, ToolFuture, ToolHandler,
    ToolRegistration,
};
use serde_json::{Value, json};

const TEST_TOKEN: &str = "compat-token";

/// 单个版本的协商结果：客户端请求版本 → 服务端 initialize 响应版本。
///
/// 2026-07-28 在 rmcp 中已无 `initialize` 握手（`has_initialize() == false`），
/// 服务端按协商规则回退到最新仍支持握手的版本 `2025-11-25`（见
/// `rmcp::service::negotiate_protocol_version`），这是 SDK 设计行为而非错误。
struct Case {
    requested: &'static str,
    negotiated: &'static str,
}

/// 启动带两个工具（结构化成功 / 恒失败）与一个资源的最小服务。
async fn start_server() -> RunningServer {
    let echo: ToolHandler = Arc::new(|args: Value| -> ToolFuture {
        Box::pin(async move { Ok(CallToolResult::structured(json!({ "echo": args }))) })
    });
    let failing: ToolHandler = Arc::new(|_: Value| -> ToolFuture {
        Box::pin(async { Err("intentional compat failure".to_string()) })
    });

    let mut builder = EgmServerBuilder::new("compat-test", "0.10.0", "protocol compat test")
        .bind_addr("127.0.0.1:0")
        .bearer_token(TEST_TOKEN);

    builder
        .register_tool(
            ToolRegistration::new(
                "ok_tool",
                "echo structured arguments",
                json!({ "type": "object" }),
                echo,
            )
            .with_title("Ok Tool")
            .with_output_schema(json!({ "type": "object" }))
            .with_annotations(json!({ "readOnlyHint": true }))
            .with_meta(json!({ "egm/taskSupport": "optional" })),
        )
        .unwrap();
    builder
        .register_tool(ToolRegistration::new(
            "boom_tool",
            "always fails",
            json!({ "type": "object" }),
            failing,
        ))
        .unwrap();

    builder.register_resource(ResourceRegistration {
        uri: "resource://compat/hello".into(),
        name: "compat-hello".into(),
        title: None,
        description: None,
        mime_type: Some("text/plain".into()),
        content: "hello from compat".into(),
    });

    builder.build().start_http().await.unwrap()
}

/// 原始 HTTP/1.1 往返：返回 (HTTP 状态码, 响应头(小写), 解析后的 JSON-RPC 响应)。
///
/// 响应可能是纯 JSON，也可能是 SSE（取 `data:` 行拼接）；非 JSON 响应体解析为 Null。
fn exchange(
    port: u16,
    token: Option<&str>,
    session: Option<&str>,
    extra_headers: &[(&str, &str)],
    body: &str,
) -> (u16, std::collections::HashMap<String, String>, Value) {
    let mut req = format!(
        "POST /mcp HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nConnection: close\r\n"
    );
    if let Some(t) = token {
        req.push_str(&format!("Authorization: Bearer {t}\r\n"));
    }
    if let Some(s) = session {
        req.push_str(&format!("Mcp-Session-Id: {s}\r\n"));
    }
    for (k, v) in extra_headers {
        req.push_str(&format!("{k}: {v}\r\n"));
    }
    req.push_str(&format!("Content-Length: {}\r\n\r\n{}", body.len(), body));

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
            headers.insert(k.to_lowercase(), v.trim().to_string());
        }
    }

    let parsed = if body_raw.contains("data: ") {
        let data: String = body_raw
            .lines()
            .filter_map(|l| l.strip_prefix("data: "))
            .collect::<Vec<_>>()
            .join("\n");
        serde_json::from_str(data.trim()).unwrap_or(Value::Null)
    } else {
        serde_json::from_str(body_raw.trim()).unwrap_or(Value::Null)
    };
    (status, headers, parsed)
}

fn initialize_body(version: &str) -> String {
    json!({
        "jsonrpc": "2.0",
        "id": 1,
        "method": "initialize",
        "params": {
            "protocolVersion": version,
            "capabilities": {},
            "clientInfo": { "name": "compat-client", "version": "0" }
        }
    })
    .to_string()
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn protocol_version_matrix() {
    let cases = [
        Case {
            requested: "2024-11-05",
            negotiated: "2024-11-05",
        },
        Case {
            requested: "2025-03-26",
            negotiated: "2025-03-26",
        },
        Case {
            requested: "2025-06-18",
            negotiated: "2025-06-18",
        },
        Case {
            requested: "2025-11-25",
            negotiated: "2025-11-25",
        },
        // 2026-07-28 无握手，回退到 2025-11-25（SDK 协商规则）。
        Case {
            requested: "2026-07-28",
            negotiated: "2025-11-25",
        },
    ];

    for case in cases {
        let mut running = start_server().await;
        let port = running.port();

        // initialize：版本同时写入 body 与 MCP-Protocol-Version 头（二者必须一致）。
        let (status, headers, resp) = exchange(
            port,
            Some(TEST_TOKEN),
            None,
            &[("MCP-Protocol-Version", case.requested)],
            &initialize_body(case.requested),
        );
        assert_eq!(status, 200, "initialize({}) 响应: {resp}", case.requested);
        assert!(
            resp.get("error").is_none(),
            "initialize({}) 出错: {resp}",
            case.requested
        );
        assert_eq!(
            resp["result"]["protocolVersion"],
            json!(case.negotiated),
            "协商版本不符（请求 {}）: {resp}",
            case.requested
        );
        let session = headers.get("mcp-session-id").cloned();
        assert!(session.is_some(), "initialize 响应缺 Mcp-Session-Id");

        // notifications/initialized → 202。
        let (status, _, _) = exchange(
            port,
            Some(TEST_TOKEN),
            session.as_deref(),
            &[],
            &json!({ "jsonrpc": "2.0", "method": "notifications/initialized" }).to_string(),
        );
        assert_eq!(status, 202, "initialized 通知应返回 202");

        // tools/list：两个工具，schema / annotations / meta 完整。
        let (status, _, resp) = exchange(
            port,
            Some(TEST_TOKEN),
            session.as_deref(),
            &[],
            &json!({
                "jsonrpc": "2.0", "id": 2, "method": "tools/list", "params": {}
            })
            .to_string(),
        );
        assert_eq!(status, 200, "tools/list 响应: {resp}");
        let tools = &resp["result"]["tools"];
        let names: Vec<&str> = tools
            .as_array()
            .unwrap()
            .iter()
            .filter_map(|t| t["name"].as_str())
            .collect();
        assert!(names.contains(&"ok_tool"), "缺 ok_tool: {names:?}");
        assert!(names.contains(&"boom_tool"), "缺 boom_tool: {names:?}");

        let ok = tools
            .as_array()
            .unwrap()
            .iter()
            .find(|t| t["name"].as_str() == Some("ok_tool"))
            .expect("ok_tool 条目");
        assert!(ok["inputSchema"].is_object(), "ok_tool 缺 inputSchema");
        assert_eq!(ok["title"], json!("Ok Tool"));
        assert_eq!(ok["annotations"]["readOnlyHint"], json!(true));
        assert_eq!(ok["_meta"]["egm/taskSupport"], json!("optional"));

        // tools/call 成功工具：structuredContent 原样回显参数。
        let (status, _, resp) = exchange(
            port,
            Some(TEST_TOKEN),
            session.as_deref(),
            &[],
            &json!({
                "jsonrpc": "2.0",
                "id": 3,
                "method": "tools/call",
                "params": { "name": "ok_tool", "arguments": { "x": 1 } }
            })
            .to_string(),
        );
        assert_eq!(status, 200, "tools/call(ok_tool) 响应: {resp}");
        let res = &resp["result"];
        assert_eq!(res["isError"], json!(false));
        assert_eq!(res["structuredContent"]["echo"]["x"], json!(1));

        // tools/call 失败工具：isError = true，文本携带错误信息。
        let (status, _, resp) = exchange(
            port,
            Some(TEST_TOKEN),
            session.as_deref(),
            &[],
            &json!({
                "jsonrpc": "2.0",
                "id": 4,
                "method": "tools/call",
                "params": { "name": "boom_tool", "arguments": {} }
            })
            .to_string(),
        );
        assert_eq!(status, 200, "tools/call(boom_tool) 响应: {resp}");
        let res = &resp["result"];
        assert_eq!(res["isError"], json!(true));
        let text = serde_json::to_string(&res["content"]).unwrap();
        assert!(text.contains("intentional compat failure"), "text: {text}");

        // 2026-07-28 路径：逐请求带 _meta（protocolVersion + clientCapabilities）与
        // SEP-2243 头（Mcp-Method / Mcp-Name），响应需带新协议必需的 resultType。
        if case.requested == "2026-07-28" {
            let (status, _, resp) = exchange(
                port,
                Some(TEST_TOKEN),
                session.as_deref(),
                &[
                    ("MCP-Protocol-Version", "2026-07-28"),
                    ("Mcp-Method", "tools/call"),
                    ("Mcp-Name", "ok_tool"),
                ],
                &json!({
                    "jsonrpc": "2.0",
                    "id": 5,
                    "method": "tools/call",
                    "params": {
                        "name": "ok_tool",
                        "arguments": { "x": 1 },
                        "_meta": {
                            "io.modelcontextprotocol/protocolVersion": "2026-07-28",
                            "io.modelcontextprotocol/clientCapabilities": {}
                        }
                    }
                })
                .to_string(),
            );
            assert_eq!(status, 200, "2026-07-28 tools/call 响应: {resp}");
            let res = &resp["result"];
            assert_eq!(res["isError"], json!(false));
            assert_eq!(res["resultType"], json!("complete"));
            assert_eq!(res["structuredContent"]["echo"]["x"], json!(1));
        }

        running.shutdown().await;
    }
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn unsupported_version_is_rejected_on_initialize() {
    let mut running = start_server().await;
    let port = running.port();

    // 未知版本同时写入 body 与 MCP-Protocol-Version 头：传输层按头做版本白名单校验，
    // 返回 400（非 200，且不是合法协商结果）。
    let body = json!({
        "jsonrpc": "2.0",
        "id": 1,
        "method": "initialize",
        "params": {
            "protocolVersion": "1999-01-01",
            "capabilities": {},
            "clientInfo": { "name": "compat-client", "version": "0" }
        }
    })
    .to_string();
    let (status, _, resp) = exchange(
        port,
        Some(TEST_TOKEN),
        None,
        &[("MCP-Protocol-Version", "1999-01-01")],
        &body,
    );
    assert_ne!(status, 200, "未知版本不应协商成功: {resp}");
    assert!(
        status == 400 || resp.get("error").is_some(),
        "响应既非 4xx 也非 JSON-RPC error: status={status} resp={resp}"
    );

    // 缺 Authorization → 401，错误码 10001，data.egmCode = PERMISSION_DENIED。
    let (status, _, resp) = exchange(port, None, None, &[], &initialize_body("2025-11-25"));
    assert_eq!(status, 401, "缺 token 应 401: {resp}");
    assert_eq!(resp["error"]["code"], json!(10001));
    assert_eq!(resp["error"]["data"]["egmCode"], json!("PERMISSION_DENIED"));

    // 错 token → 同样 401。
    let (status, _, resp) = exchange(
        port,
        Some("wrong-token"),
        None,
        &[],
        &initialize_body("2025-11-25"),
    );
    assert_eq!(status, 401, "错 token 应 401: {resp}");
    assert_eq!(resp["error"]["code"], json!(10001));
    assert_eq!(resp["error"]["data"]["egmCode"], json!("PERMISSION_DENIED"));

    running.shutdown().await;
}
