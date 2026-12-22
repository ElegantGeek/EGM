//! 端口探测与绑定（SPEC §7.2）：实际监听地址/端口 MUST 回读。

use std::net::SocketAddr;
use std::time::{SystemTime, UNIX_EPOCH};
use tokio::net::TcpListener;

/// 当前 Unix 时间戳（毫秒）。
pub fn now_ms() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

/// 绑定 `:0` 读回空闲端口后释放（仅用于探测）。
pub fn pick_free_port(host: &str) -> std::io::Result<u16> {
    let listener = std::net::TcpListener::bind((host, 0))?;
    Ok(listener.local_addr()?.port())
}

/// 绑定 HTTP 监听。
///
/// - `preferred_port == 0`：直接绑定临时端口（0）。
/// - 否则依次尝试 `preferred..preferred+max_tries`，直到成功。
/// - 返回 listener 与真实 `local_addr`（端口回读，不假设等于配置值）。
pub async fn bind_http_listener(
    host: &str,
    preferred_port: u16,
    max_tries: u16,
) -> std::io::Result<(TcpListener, SocketAddr)> {
    if preferred_port == 0 {
        let listener = TcpListener::bind((host, 0)).await?;
        let addr = listener.local_addr()?;
        return Ok((listener, addr));
    }

    let mut last_err: Option<std::io::Error> = None;
    let tries = max_tries.max(1);
    for i in 0..tries {
        let Some(port) = preferred_port.checked_add(i) else { break };
        match TcpListener::bind((host, port)).await {
            Ok(listener) => {
                let addr = listener.local_addr()?;
                return Ok((listener, addr));
            }
            Err(e) => last_err = Some(e),
        }
    }
    Err(last_err.unwrap_or_else(|| {
        std::io::Error::new(std::io::ErrorKind::AddrInUse, "no free port available")
    }))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[tokio::test]
    async fn bind_ephemeral_port_read_back() {
        let (listener, addr) = bind_http_listener("127.0.0.1", 0, 1).await.unwrap();
        assert_ne!(addr.port(), 0);
        assert_eq!(listener.local_addr().unwrap(), addr);
        let p = pick_free_port("127.0.0.1").unwrap();
        assert_ne!(p, 0);
    }

    #[tokio::test]
    async fn preferred_port_increments_on_busy() {
        let (_l, addr) = bind_http_listener("127.0.0.1", 0, 1).await.unwrap();
        let busy = addr.port();
        let (listener, addr2) = bind_http_listener("127.0.0.1", busy, 3).await.unwrap();
        assert_ne!(addr2.port(), busy);
        assert_eq!(listener.local_addr().unwrap(), addr2);
    }
}
