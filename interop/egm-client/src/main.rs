//! EGM 互操作验证独立 MCP 客户端（rmcp 3.16 client，Streamable HTTP + Bearer）。
//!
//! 用法：
//!   EGM_MCP_URL=http://127.0.0.1:7310/mcp EGM_MCP_TOKEN=dev-token \
//!       cargo run -- <tool-name>
//!
//! 不带 tool-name 时只跑 initialize + tools/list；带 tool-name 时再 call 该工具。
//! 本 crate 是独立工程，不加入 EGM 根 workspace；构建产物 target 落在本目录。

use anyhow::{Context, Result};
use rmcp::model::CallToolRequestParams;
use rmcp::transport::streamable_http_client::StreamableHttpClientTransportConfig;
use rmcp::transport::StreamableHttpClientTransport;
use rmcp::serve_client;
use serde_json::json;

#[tokio::main]
async fn main() -> Result<()> {
    let url = std::env::var("EGM_MCP_URL")
        .unwrap_or_else(|_| "http://127.0.0.1:7310/mcp".to_string());
    let token = std::env::var("EGM_MCP_TOKEN").ok();
    let tool = std::env::args().nth(1);

    let has_token = token.is_some();
    // 注意：rmcp 的 auth_header 会经 reqwest bearer_auth() 再加 "Bearer " 前缀，
    // 这里必须传原始 token，不能传完整 "Bearer xxx"。
    let mut config = StreamableHttpClientTransportConfig::with_uri(url.clone());
    config.auth_header = token;
    let transport = StreamableHttpClientTransport::from_config(config);

    eprintln!("[client] connecting to {url} (token: {})",
        if has_token { "present" } else { "none" });

    let service = serve_client((), transport)
        .await
        .context("rmcp serve_client / initialize 握手失败")?;

    let tools = service
        .list_tools(None)
        .await
        .context("tools/list 失败")?;
    let names: Vec<String> = tools.tools.iter().map(|t| t.name.to_string()).collect();
    println!("{{\"tools\": {}}}", json!(names));

    if let Some(tool) = tool {
        let params = CallToolRequestParams::new(tool).with_arguments(serde_json::Map::new());
        let call = service.call_tool(params).await.context("tools/call 失败")?;
        println!("{{\"call\": {}}}", serde_json::to_value(&call)?);
    }

    Ok(())
}
