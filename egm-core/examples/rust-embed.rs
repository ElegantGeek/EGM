//! 纯 SDK 用法示例：在 Rust 宿主进程内嵌入 `egm-core`，登记一个 echo 工具，
//! 以 Streamable HTTP 启动（端口 0 由系统分配并回读），打印地址后优雅关闭。
//!
//! 运行：
//! ```bash
//! cargo run -p egm-core --example rust-embed
//! ```

use std::sync::Arc;

use egm_core::{EgmServerBuilder, ToolFuture, ToolRegistration};
use serde_json::{json, Value};

#[tokio::main]
async fn main() -> anyhow::Result<()> {
    // 1. 定义工具回调：入参 arguments JSON，返回 `Ok(data)` 由 SDK 包统一信封。
    let handler = Arc::new(|args: Value| -> ToolFuture {
        Box::pin(async move { Ok(json!({ "echo": args })) })
    });

    let registration = ToolRegistration {
        name: "echo".into(),
        title: None,
        description: "echo the caller arguments".into(),
        input_schema: json!({ "type": "object" }),
        output_schema: None,
        annotations: None,
        middleware: None,
        handler,
    };

    // 2. 构造服务器：绑定本机回环，启用 Bearer 鉴权。
    let mut builder = EgmServerBuilder::new("egm-embed", "0.1.0", "embedded EGM server")
        .bind_addr("127.0.0.1:0")
        .bearer_token("egm_local_token");
    builder.register_tool(registration)?;

    // 3. 启动 HTTP 服务并取运行句柄。
    let server = builder.build();
    let mut running = server.start_http().await?;

    println!("listening on {}", running.addr());
    println!("status: {}", running.status_json());

    // 4. 演示结束后优雅关闭。
    running.shutdown().await;
    Ok(())
}
