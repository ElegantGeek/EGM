//! 确定性健壮性 / 模糊测试（不引入外部 fuzz crate）。
//!
//! 固定种子的 xorshift 伪随机，覆盖：
//! 1. 200+ 个畸形 JSON-RPC 请求打向运行中的服务，断言服务不 panic、不返回 5xx，
//!    每次响应要么是合法 JSON-RPC 错误要么是 4xx，之后一次正常 `tools/list` 仍 200；
//! 2. 一批坏配置经 `EgmConfig::from_json_str` / `EgmServerBuilder::from_config_json`
//!    必须返回 `Err` 而不是 panic；
//! 3. 工具异形入参（null / 数组 / 字符串 / 超大嵌套对象）不 panic，服务继续可用；
//! 4. 启用限流后连发请求得到 429 + `Retry-After`，等待窗口后恢复 200。

use std::io::{Read, Write};
use std::sync::Arc;
use std::time::Duration;

use egm_core::{
    CallToolResult, EgmConfig, EgmServerBuilder, RunningServer, ToolFuture, ToolHandler,
    ToolRegistration,
};
use serde_json::{Value, json};

const FUZZ_TOKEN: &str = "fuzz-token";

/// 固定种子 xorshift（可复现）。
struct Rng(u64);

impl Rng {
    fn next(&mut self) -> u64 {
        self.0 ^= self.0 << 13;
        self.0 ^= self.0 >> 7;
        self.0 ^= self.0 << 17;
        self.0
    }

    fn below(&mut self, n: u64) -> u64 {
        if n == 0 { 0 } else { self.next() % n }
    }
}

/// 原始 HTTP/1.1 往返，返回 (状态码, 响应头, 解析后的 JSON)。
fn exchange(
    port: u16,
    session: Option<&str>,
    extra_headers: &[(&str, &str)],
    body: &str,
) -> (u16, std::collections::HashMap<String, String>, Value) {
    let mut req = format!(
        "POST /mcp HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream\r\nConnection: close\r\nAuthorization: Bearer {FUZZ_TOKEN}\r\n"
    );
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

async fn start_echo_server() -> RunningServer {
    let echo: ToolHandler = Arc::new(|args: Value| -> ToolFuture {
        Box::pin(async move { Ok(CallToolResult::structured(json!({ "echo": args }))) })
    });
    let mut builder = EgmServerBuilder::new("fuzz", "0.10.0", "robustness fuzz")
        .bind_addr("127.0.0.1:0")
        .bearer_token(FUZZ_TOKEN);
    builder
        .register_tool(ToolRegistration::new(
            "echo_tool",
            "echo",
            json!({ "type": "object" }),
            echo,
        ))
        .unwrap();
    builder.build().start_http().await.unwrap()
}

fn initialize(port: u16) -> (u16, Option<String>, Value) {
    let body = json!({
        "jsonrpc": "2.0",
        "id": 1,
        "method": "initialize",
        "params": {
            "protocolVersion": "2025-11-25",
            "capabilities": {},
            "clientInfo": { "name": "fuzz", "version": "0" }
        }
    })
    .to_string();
    let (status, headers, resp) = exchange(port, None, &[], &body);
    let session = headers.get("mcp-session-id").cloned();
    (status, session, resp)
}

/// 构造一批畸形 JSON-RPC 请求体（确定性内容 + RNG 抖动）。
fn malformed_corpus(rng: &mut Rng) -> Vec<String> {
    let mut corpus: Vec<String> = Vec::new();

    // 非 JSON / 截断 / 语法损坏
    corpus.push("not json".to_string());
    corpus.push(String::new());
    corpus.push("{".to_string());
    corpus.push("}".to_string());
    corpus.push("}{".to_string());
    corpus.push("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{".to_string());
    corpus.push("\"plain string\"".to_string());
    corpus.push("[1,2,3]".to_string());
    corpus.push("12345".to_string());
    corpus.push("true".to_string());
    corpus.push("null".to_string());

    // 超深嵌套（500 层）
    corpus.push(format!("{}{}", "[".repeat(500), "]".repeat(500)));
    let deep_obj = format!(
        "{}{}",
        "{\"a\":".repeat(500),
        "1".to_string() + &"}".repeat(500)
    );
    corpus.push(deep_obj);

    // 未知方法 / 缺方法 / 方法类型错误
    corpus.push(json!({"jsonrpc":"2.0","id":2,"method":"foo/bar","params":{}}).to_string());
    corpus.push(json!({"jsonrpc":"2.0","id":3,"params":{}}).to_string());
    corpus.push(json!({"jsonrpc":"2.0","id":4,"method":123,"params":{}}).to_string());
    corpus.push(json!({"jsonrpc":"1.0","id":5,"method":"tools/list","params":{}}).to_string());

    // 错误类型 params
    corpus.push(json!({"jsonrpc":"2.0","id":6,"method":"tools/list","params":null}).to_string());
    corpus.push(json!({"jsonrpc":"2.0","id":7,"method":"tools/list","params":[1,2]}).to_string());
    corpus
        .push(json!({"jsonrpc":"2.0","id":8,"method":"tools/list","params":"string"}).to_string());

    // 超大 id / 字符串 id
    corpus.push(
        json!({"jsonrpc":"2.0","id":18446744073709551615u64,"method":"tools/list","params":{}})
            .to_string(),
    );
    corpus.push(
        json!({"jsonrpc":"2.0","id":"x".repeat(2000),"method":"tools/list","params":{}})
            .to_string(),
    );

    // 超长字符串 / 超多参数
    let long_arg = "x".repeat(10_000);
    corpus.push(json!({"jsonrpc":"2.0","id":9,"method":"tools/call","params":{"name":"echo_tool","arguments":{"s":long_arg}}}).to_string());
    let many: Value = serde_json::from_str(
        &(0..100)
            .map(|i| format!("\"k{i}\":{i}"))
            .collect::<Vec<_>>()
            .join(","),
    )
    .unwrap_or(json!({}));
    corpus.push(json!({"jsonrpc":"2.0","id":10,"method":"tools/call","params":{"name":"echo_tool","arguments":many}}).to_string());

    // 重复 key（手写，保证出现两次）
    corpus.push(
        "{\"jsonrpc\":\"2.0\",\"id\":11,\"id\":12,\"method\":\"tools/list\",\"params\":{}}"
            .to_string(),
    );

    // NaN-like / 非法游标
    corpus.push(
        json!({"jsonrpc":"2.0","id":13,"method":"tools/list","params":{"cursor":"!!!"}})
            .to_string(),
    );
    corpus.push(json!({"jsonrpc":"2.0","id":14,"method":"tools/call","params":{"name":"echo_tool","arguments":{"n":"NaN"}}}).to_string());
    corpus.push(json!({"jsonrpc":"2.0","id":15,"method":"tools/call","params":{"name":"echo_tool","arguments":{"n":"Infinity"}}}).to_string());

    // RNG 抖动：在已知变体上换 id / 方法名 / 参数名
    for _ in 0..200 {
        let id = rng.below(1_000_000);
        let method = match rng.below(5) {
            0 => "tools/list",
            1 => "tools/call",
            2 => "resources/list",
            3 => "prompts/list",
            _ => "unknown/method",
        };
        let params = match rng.below(4) {
            0 => json!({}),
            1 => json!({"cursor":"!!!","name":"echo_tool"}),
            2 => json!({"arguments":{"v": rng.below(1000)}}),
            _ => Value::Null,
        };
        corpus.push(json!({"jsonrpc":"2.0","id":id,"method":method,"params":params}).to_string());
    }

    corpus
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn malformed_rpc_requests_do_not_crash_server() {
    let mut running = start_echo_server().await;
    let port = running.port();

    let (status, session, resp) = initialize(port);
    assert_eq!(status, 200, "基线 initialize 失败: {resp}");
    let session = session.expect("缺 session id");

    let mut rng = Rng(0x5f3759df);
    let corpus = malformed_corpus(&mut rng);
    assert!(corpus.len() >= 200, "语料不足 200 条: {}", corpus.len());

    let mut bad_responses: Vec<(u16, String)> = Vec::new();
    for body in &corpus {
        let (status, _, parsed) = exchange(port, Some(&session), &[], body);
        // 允许的状态：成功 / 客户端错误 / 限流；禁止 5xx 与连接失败。
        let allowed = matches!(status, 200 | 400 | 401 | 403 | 404 | 429);
        if !allowed {
            bad_responses.push((status, body.clone()));
        }
        // 若响应体能解析成 JSON-RPC，必须含 result 或 error 之一。
        if parsed.is_object() {
            let well_formed = parsed.get("result").is_some() || parsed.get("error").is_some();
            assert!(
                well_formed,
                "非法 JSON-RPC 响应: {parsed}（请求体: {body}）"
            );
        }
    }
    assert!(
        bad_responses.is_empty(),
        "出现非预期状态码: {bad_responses:?}"
    );

    // 打完畸形语料后，正常 tools/list 仍可用。
    let (status, _, resp) = exchange(
        port,
        Some(&session),
        &[],
        &json!({"jsonrpc":"2.0","id":999,"method":"tools/list","params":{}}).to_string(),
    );
    assert_eq!(status, 200, "服务在畸形请求后不可用: {resp}");
    assert!(resp["result"]["tools"].as_array().is_some());

    running.shutdown().await;
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn malformed_rpc_concurrent_batch_survives() {
    let mut running = start_echo_server().await;
    let port = running.port();
    let (status, session, resp) = initialize(port);
    assert_eq!(status, 200, "基线 initialize 失败: {resp}");
    let session = session.expect("缺 session id");

    let mut rng = Rng(0x9e3779b9);
    let corpus = malformed_corpus(&mut rng);

    // 8 线程 × 16 条并发压测，每条独立 TCP 连接。
    let handles: Vec<_> = (0..8)
        .map(|t| {
            let chunk: Vec<String> = corpus
                .iter()
                .enumerate()
                .filter(|(i, _)| i % 8 == t)
                .map(|(_, b)| b.clone())
                .collect();
            let session = session.clone();
            std::thread::spawn(move || {
                let mut ok = true;
                for body in chunk {
                    let (status, _, parsed) = exchange(port, Some(&session), &[], &body);
                    if !matches!(status, 200 | 400 | 401 | 403 | 404 | 429) {
                        ok = false;
                    }
                    if parsed.is_object() {
                        let well_formed =
                            parsed.get("result").is_some() || parsed.get("error").is_some();
                        if !well_formed {
                            ok = false;
                        }
                    }
                }
                ok
            })
        })
        .collect();

    for h in handles {
        assert!(h.join().unwrap(), "并发批次出现非预期响应");
    }

    let (status, _, resp) = exchange(
        port,
        Some(&session),
        &[],
        &json!({"jsonrpc":"2.0","id":998,"method":"tools/list","params":{}}).to_string(),
    );
    assert_eq!(status, 200, "并发压测后服务不可用: {resp}");

    running.shutdown().await;
}

/// 按 `config.rs` 解析与 `validate()` 实际规则核对过的坏配置（必须 Err）。
///
/// 注意：根为非对象（数组 / 数字 / 字符串 / 布尔 / null）目前会被静默当成默认配置，
/// 不在本断言范围内（见最终汇报的边界事实）。
const BAD_CONFIGS: &[&str] = &[
    // 空串：JSON 解析即失败
    "",
    // tasks.ttlMs = 0
    r#"{"tasks":{"ttlMs":0}}"#,
    // 限流：启用但 rps 非法
    r#"{"rateLimit":{"enabled":true,"requestsPerSecond":0,"burst":1}}"#,
    r#"{"rateLimit":{"enabled":true,"requestsPerSecond":-1,"burst":1}}"#,
    // 审计：启用但容量 0
    r#"{"audit":{"enabled":true,"capacity":0}}"#,
    // JWT：启用但缺密钥 / 公钥；算法名非法（解析期即拒绝）
    r#"{"auth":{"jwt":{"enabled":true,"algorithm":"HS256"}}}"#,
    r#"{"auth":{"jwt":{"enabled":true,"algorithm":"RS256"}}}"#,
    r#"{"auth":{"jwt":{"enabled":true,"algorithm":"NOPE"}}}"#,
    // TLS：启用但缺证书
    r#"{"tls":{"enabled":true}}"#,
    // TLS：require 客户端证书但缺 clientCaPath
    r#"{"tls":{"enabled":true,"certPath":"c.pem","keyPath":"k.pem","clientAuth":"require","clientCaPath":""}}"#,
    // OAuth：受保护资源缺 resource
    r#"{"oauth":{"protectedResource":{},"authorizationServers":["https://as.example/"]}}"#,
    // OAuth：授权服务器列表为空
    r#"{"oauth":{"protectedResource":{"resource":"https://api.example/"},"authorizationServers":[]}}"#,
    // network.addresses：0.0.0.0 / IPv6 / 主机名（空列表在 0.12.0 起合法，见 GOOD_CONFIGS）
    r#"{"network":{"addresses":["0.0.0.0"]}}"#,
    r#"{"network":{"addresses":["::1"]}}"#,
    r#"{"network":{"addresses":["example.com"]}}"#,
    // principals（auth.principals）：重名 / 缺 token / scopes 非数组
    r#"{"auth":{"principals":[{"name":"a","token":"t1"},{"name":"a","token":"t2"}]}}"#,
    r#"{"auth":{"principals":[{"name":"a"}]}}"#,
    r#"{"auth":{"principals":[{"name":"a","token":"t","scopes":"read"}]}}"#,
];

/// 合法配置（解析必须 Ok，作为对照，避免把「太严」误判成健壮性）。
const GOOD_CONFIGS: &[&str] = &[
    "{}",
    r#"{"pagination":{"pageSize":50},"logging":{"level":"info"}}"#,
    r#"{"rateLimit":{"enabled":true,"requestsPerSecond":10,"burst":20}}"#,
    r#"{"audit":{"enabled":true,"capacity":1000}}"#,
    r#"{"auth":{"principals":[{"name":"a","token":"t1","scopes":["read"]}]}}"#,
    // 0.12.0：空 bindAddresses 合法（不监听，服务保持停止）。
    r#"{"network":{"addresses":[]}}"#,
];

#[test]
fn bad_configurations_are_rejected_without_panic() {
    for (i, raw) in BAD_CONFIGS.iter().enumerate() {
        let cfg = EgmConfig::from_json_str(raw);
        assert!(cfg.is_err(), "坏配置 #{i} 被接受: {raw}");
        // Builder 入口走同一套校验，也必须 Err。
        let builder = EgmServerBuilder::from_config_json(raw);
        assert!(builder.is_err(), "Builder 接受了坏配置 #{i}: {raw}");
    }
    for (i, raw) in GOOD_CONFIGS.iter().enumerate() {
        let cfg = EgmConfig::from_json_str(raw);
        assert!(cfg.is_ok(), "合法配置 #{i} 被拒: {raw} ({cfg:?})");
    }
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn malformed_tool_arguments_do_not_crash_server() {
    let mut running = start_echo_server().await;
    let port = running.port();
    let (status, session, resp) = initialize(port);
    assert_eq!(status, 200, "基线 initialize 失败: {resp}");
    let session = session.expect("缺 session id");

    let weird_args: Vec<Value> = vec![
        Value::Null,
        json!([1, 2, 3]),
        json!("hello"),
        json!({"deep": {"n": [{"k": "v"}]}}),
        json!({"a": null, "b": [true, false], "c": {}}),
        json!({"nested": {"level": {"level2": {"level3": [1, 2, {"x": "y"}]}}}}),
    ];

    for args in &weird_args {
        let body = json!({
            "jsonrpc": "2.0",
            "id": 20,
            "method": "tools/call",
            "params": { "name": "echo_tool", "arguments": args }
        })
        .to_string();
        let (status, _, resp) = exchange(port, Some(&session), &[], &body);
        assert_eq!(status, 200, "异形参数请求异常: {resp}");
        // 要么正常结果（structuredContent），要么工具级错误（isError），
        // 要么参数校验在协议层返回 in-band JSON-RPC error；不允许 panic / 5xx。
        let res = &resp["result"];
        let ok = res["structuredContent"].is_object()
            || res["isError"] == json!(true)
            || resp["error"].is_object();
        assert!(ok, "工具结果既非正常也非 isError/error: {resp}");
    }

    // 服务继续可用。
    let (status, _, resp) = exchange(
        port,
        Some(&session),
        &[],
        &json!({"jsonrpc":"2.0","id":21,"method":"tools/list","params":{}}).to_string(),
    );
    assert_eq!(status, 200, "异形参数后服务不可用: {resp}");

    running.shutdown().await;
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn rate_limited_requests_get_429_then_recover() {
    let raw = r#"{"rateLimit":{"enabled":true,"requestsPerSecond":1,"burst":1}}"#;
    let mut running = EgmServerBuilder::from_config_json(raw)
        .unwrap()
        .bind_addr("127.0.0.1:0")
        .bearer_token(FUZZ_TOKEN)
        .build()
        .start_http()
        .await
        .unwrap();
    let port = running.port();

    let (status, session, resp) = initialize(port);
    assert_eq!(status, 200, "基线 initialize 失败: {resp}");
    let session = session.expect("缺 session id");

    // 连发一批（令牌桶 burst=1，rps=1），至少出现一次 429 + Retry-After。
    let mut saw_429 = false;
    let mut saw_retry_after = false;
    for _ in 0..12 {
        let body = json!({"jsonrpc":"2.0","id":30,"method":"tools/list","params":{}}).to_string();
        let (status, headers, resp) = exchange(port, Some(&session), &[], &body);
        match status {
            200 => {}
            429 => {
                saw_429 = true;
                if headers.contains_key("retry-after") {
                    saw_retry_after = true;
                }
            }
            other => panic!("非预期状态 {other}: {resp}"),
        }
    }
    assert!(saw_429, "限流未触发 429");
    assert!(saw_retry_after, "429 响应缺 Retry-After");

    // 等待令牌补充窗口后恢复 200。
    tokio::time::sleep(Duration::from_millis(1500)).await;
    let (status, _, resp) = exchange(
        port,
        Some(&session),
        &[],
        &json!({"jsonrpc":"2.0","id":31,"method":"tools/list","params":{}}).to_string(),
    );
    assert_eq!(status, 200, "等待限流窗口后未恢复: {resp}");

    running.shutdown().await;
}
