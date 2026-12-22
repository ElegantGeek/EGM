//! 端口探测与绑定（SPEC §7.2）：实际监听地址/端口 MUST 回读。
//!
//! v0.2.0 起支持多地址统一端口绑定：按 `loopback` / `selected` / `all` 三种网络模式
//! 一次性绑定全部候选地址；任一地址失败即回滚已绑监听并返回带 `ip:port` 的清晰错误。
//! 所有 IPv6 监听均设置 `IPV6_V6ONLY`，避免与 IPv4 监听抢占同一端口。

use std::fmt;
use std::net::{IpAddr, Ipv6Addr, SocketAddr};
use std::time::{SystemTime, UNIX_EPOCH};

use socket2::{Domain, Protocol, Socket, Type};
use tokio::net::TcpListener;

/// 当前 Unix 时间戳（毫秒）。
pub fn now_ms() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

/// 绑定失败信息：带上具体 `ip:port` 与底层错误，便于宿主定位。
#[derive(Debug)]
pub struct BindError {
    /// 失败的地址（`ip:port`）或参数描述。
    pub addr: String,
    /// 底层 I/O 错误。
    pub source: std::io::Error,
}

impl fmt::Display for BindError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        write!(f, "bind {} failed: {}", self.addr, self.source)
    }
}

impl std::error::Error for BindError {
    fn source(&self) -> Option<&(dyn std::error::Error + 'static)> {
        Some(&self.source)
    }
}

/// 多地址绑定结果：同一端口上的全部监听器与实际端口（回读值）。
pub struct BoundHttpListeners {
    /// `(绑定 IP, listener)`，顺序与输入候选 IP 一致。
    pub listeners: Vec<(IpAddr, TcpListener)>,
    /// 统一实际端口（`preferred_port == 0` 时为首个监听器系统分配值）。
    pub port: u16,
}

/// 绑定 `:0` 读回空闲端口后释放（仅用于探测）。
pub fn pick_free_port(host: &str) -> std::io::Result<u16> {
    let listener = std::net::TcpListener::bind((host, 0))?;
    Ok(listener.local_addr()?.port())
}

/// 绑定 HTTP 监听（单地址旧接口，保留兼容）。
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

/// 绑定单个地址的 TCP 监听器（`IPV6_V6ONLY` 对 IPv6 恒开启）。
fn bind_one(ip: IpAddr, port: u16) -> std::io::Result<std::net::TcpListener> {
    let sock_addr = SocketAddr::new(ip, port);
    let domain = Domain::for_address(sock_addr);
    let socket = Socket::new(domain, Type::STREAM, Some(Protocol::TCP))?;
    if ip.is_ipv6() {
        // 避免 [::] 双栈监听抢占 IPv4 端口，保证 0.0.0.0 与 [::] 可绑到同一端口。
        socket.set_only_v6(true)?;
    }
    let _ = socket.set_reuse_address(true);
    socket.set_nonblocking(true)?;
    socket.bind(&sock_addr.into())?;
    socket.listen(1024)?;
    Ok(socket.into())
}

/// 在当前端口上依次绑定全部候选 IP；任一失败则已绑监听随作用域回滚。
fn bind_all(ips: &[IpAddr], port: u16) -> Result<Vec<(IpAddr, TcpListener)>, BindError> {
    let mut bound: Vec<(IpAddr, TcpListener)> = Vec::with_capacity(ips.len());
    for &ip in ips {
        let std_listener = bind_one(ip, port).map_err(|e| BindError {
            addr: format_socket(ip, port),
            source: e,
        })?;
        let listener = TcpListener::from_std(std_listener).map_err(|e| BindError {
            addr: format_socket(ip, port),
            source: e,
        })?;
        bound.push((ip, listener));
    }
    Ok(bound)
}

/// 格式化 `ip:port`（IPv6 带方括号）。
pub fn format_socket(ip: IpAddr, port: u16) -> String {
    match ip {
        IpAddr::V4(v4) => format!("{v4}:{port}"),
        IpAddr::V6(v6) => format!("[{v6}]:{port}"),
    }
}

fn is_unsupported_ipv6(e: &std::io::Error) -> bool {
    matches!(
        e.kind(),
        std::io::ErrorKind::Unsupported | std::io::ErrorKind::AddrNotAvailable
    )
}

/// 多地址统一端口绑定。
///
/// - `ips` 为空：返回 `InvalidInput` 错误。
/// - `preferred_port == 0`：先把首个 IP 绑到 `:0` 回读端口，再把其余 IP 绑到同一端口；
///   若后续绑定遇 `AddrInUse`（极小概率竞态）重试，最多 3 次；其他错误立即回滚并返回。
/// - `preferred_port > 0`：依次尝试 `preferred..preferred+max_tries`，
///   某端口上任一地址 `AddrInUse` 则整组回滚后换下一端口；非端口占用类错误立即返回。
/// - 任一地址绑定失败时，已绑监听器随函数返回全部释放（回滚）。
pub async fn bind_http_listeners(
    ips: &[IpAddr],
    preferred_port: u16,
    max_tries: u16,
) -> Result<BoundHttpListeners, BindError> {
    if ips.is_empty() {
        return Err(BindError {
            addr: "<empty>".to_string(),
            source: std::io::Error::new(
                std::io::ErrorKind::InvalidInput,
                "no listen address specified",
            ),
        });
    }

    if preferred_port == 0 {
        let mut last_err: Option<BindError> = None;
        for _ in 0..3 {
            let first = match bind_one(ips[0], 0) {
                Ok(l) => l,
                Err(e) => {
                    return Err(BindError {
                        addr: format_socket(ips[0], 0),
                        source: e,
                    });
                }
            };
            let port = match first.local_addr() {
                Ok(a) => a.port(),
                Err(e) => {
                    return Err(BindError {
                        addr: format_socket(ips[0], 0),
                        source: e,
                    });
                }
            };
            let first = match TcpListener::from_std(first) {
                Ok(l) => l,
                Err(e) => {
                    return Err(BindError {
                        addr: format_socket(ips[0], 0),
                        source: e,
                    });
                }
            };
            let mut listeners = vec![(ips[0], first)];
            let mut retry = false;
            for &ip in &ips[1..] {
                let std_listener = match bind_one(ip, port) {
                    Ok(l) => l,
                    Err(e) if e.kind() == std::io::ErrorKind::AddrInUse => {
                        last_err = Some(BindError {
                            addr: format_socket(ip, port),
                            source: e,
                        });
                        retry = true;
                        break;
                    }
                    Err(e) => {
                        return Err(BindError {
                            addr: format_socket(ip, port),
                            source: e,
                        });
                    }
                };
                match TcpListener::from_std(std_listener) {
                    Ok(l) => listeners.push((ip, l)),
                    Err(e) => {
                        return Err(BindError {
                            addr: format_socket(ip, port),
                            source: e,
                        });
                    }
                }
            }
            if retry {
                // listeners 在此 drop，回滚首个监听后重试。
                continue;
            }
            return Ok(BoundHttpListeners { listeners, port });
        }
        return Err(last_err.unwrap_or_else(|| BindError {
            addr: format_socket(ips[0], 0),
            source: std::io::Error::new(
                std::io::ErrorKind::AddrInUse,
                "no unified free port available",
            ),
        }));
    }

    let tries = max_tries.max(1);
    let mut last_err: Option<BindError> = None;
    for i in 0..tries {
        let Some(port) = preferred_port.checked_add(i) else { break };
        match bind_all(ips, port) {
            Ok(listeners) => return Ok(BoundHttpListeners { listeners, port }),
            Err(e) => {
                let kind = e.source.kind();
                last_err = Some(e);
                if kind == std::io::ErrorKind::AddrInUse {
                    // 当前端口被占用：换下一个候选端口，已绑监听已回滚。
                    continue;
                }
                return Err(last_err.unwrap());
            }
        }
    }
    Err(last_err.unwrap_or_else(|| BindError {
        addr: format_socket(ips[0], preferred_port),
        source: std::io::Error::new(
            std::io::ErrorKind::AddrInUse,
            "no free port available",
        ),
    }))
}

/// 绑定 `0.0.0.0` + `[::]`（IPv6 不可用时自动降级为仅 IPv4）。
pub async fn bind_unspecified_listeners(
    preferred_port: u16,
    max_tries: u16,
) -> Result<BoundHttpListeners, BindError> {
    let both = [IpAddr::V4(std::net::Ipv4Addr::UNSPECIFIED), IpAddr::V6(Ipv6Addr::UNSPECIFIED)];
    match bind_http_listeners(&both, preferred_port, max_tries).await {
        Ok(bound) => Ok(bound),
        Err(e) if e.addr.starts_with("[::]:") && is_unsupported_ipv6(&e.source) => {
            // 主机无可用 IPv6：降级为仅 IPv4 0.0.0.0。
            bind_http_listeners(&both[..1], preferred_port, max_tries).await
        }
        Err(e) => Err(e),
    }
}

/// 本机 IPv6 回环 `::1` 是否可用于监听（尝试绑定临时端口后立即释放）。
pub fn ipv6_loopback_available() -> bool {
    match bind_one(IpAddr::V6(Ipv6Addr::LOCALHOST), 0) {
        Ok(l) => {
            drop(l);
            true
        }
        Err(_) => false,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::net::{Ipv4Addr, Ipv6Addr};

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

    #[tokio::test]
    async fn multi_listener_unifies_ephemeral_port() {
        let ips = [IpAddr::V4(Ipv4Addr::LOCALHOST), IpAddr::V4(Ipv4Addr::new(127, 0, 0, 2))];
        let bound = bind_http_listeners(&ips, 0, 1).await.unwrap();
        assert_eq!(bound.listeners.len(), 2);
        assert_ne!(bound.port, 0);
        for (ip, l) in &bound.listeners {
            let a = l.local_addr().unwrap();
            assert_eq!(a.ip(), *ip);
            assert_eq!(a.port(), bound.port);
        }
    }

    #[tokio::test]
    async fn ipv6_unspecified_is_v6only_and_shares_port_with_v4() {
        let ips = [IpAddr::V4(Ipv4Addr::UNSPECIFIED), IpAddr::V6(Ipv6Addr::UNSPECIFIED)];
        let bound = match bind_http_listeners(&ips, 0, 1).await {
            Ok(b) => b,
            Err(e) if is_unsupported_ipv6(&e.source) => return, // 环境无 IPv6，跳过
            Err(e) => panic!("bind failed: {e}"),
        };
        assert_eq!(bound.listeners.len(), 2);
        assert_eq!(bound.listeners[0].1.local_addr().unwrap().port(), bound.port);
        assert_eq!(bound.listeners[1].1.local_addr().unwrap().port(), bound.port);
        // V6ONLY：IPv6 监听不占用 IPv4 地址空间（这里用另一个 V6 绑定验证双栈未抢占：
        // 若未设置 V6ONLY，Linux 下 :: 已覆盖 IPv4，0.0.0.0 绑定会失败——上面已同时成功。
        let probe = bind_one(IpAddr::V6(Ipv6Addr::LOCALHOST), 0);
        assert!(probe.is_ok());
    }

    #[tokio::test]
    async fn failed_bind_rolls_back_already_bound_listeners() {
        // 先占用 127.0.0.1 的一个端口；再以 [127.0.0.2, 127.0.0.1] 同端口绑定：
        // 127.0.0.2 先绑成功，127.0.0.1 失败 → 必须回滚 127.0.0.2 的监听。
        let hold = std::net::TcpListener::bind((Ipv4Addr::LOCALHOST, 0)).unwrap();
        let port = hold.local_addr().unwrap().port();
        let ips = [IpAddr::V4(Ipv4Addr::new(127, 0, 0, 2)), IpAddr::V4(Ipv4Addr::LOCALHOST)];
        let err = bind_http_listeners(&ips, port, 1).await.err().expect("应绑定失败");
        assert_eq!(err.addr, format!("127.0.0.1:{port}"));
        assert_eq!(err.source.kind(), std::io::ErrorKind::AddrInUse);
        // 127.0.0.2:port 已释放（回滚成功）→ 可重新绑定。
        let rebound = std::net::TcpListener::bind((Ipv4Addr::new(127, 0, 0, 2), port));
        assert!(rebound.is_ok(), "回滚失败：127.0.0.2:{port} 仍被占用");
    }

    #[tokio::test]
    async fn bind_error_reports_failed_ip() {
        // 192.0.2.1 属于 TEST-NET-1，不是本机地址 → 绑定失败并带 IP。
        let ips = [IpAddr::V4(Ipv4Addr::LOCALHOST), IpAddr::V4(Ipv4Addr::new(192, 0, 2, 1))];
        let err = bind_http_listeners(&ips, 0, 1).await.err().expect("应绑定失败");
        assert!(err.addr.starts_with("192.0.2.1:"), "错误地址: {}", err.addr);
        assert!(err.to_string().contains("192.0.2.1"));
    }

    #[tokio::test]
    async fn empty_ip_list_is_rejected() {
        let err = bind_http_listeners(&[], 0, 1).await.err().expect("应拒绝空列表");
        assert_eq!(err.source.kind(), std::io::ErrorKind::InvalidInput);
    }

    #[tokio::test]
    async fn preferred_port_retries_next_port_for_multi() {
        let hold = std::net::TcpListener::bind((Ipv4Addr::LOCALHOST, 0)).unwrap();
        let busy = hold.local_addr().unwrap().port();
        let bound = bind_http_listeners(&[IpAddr::V4(Ipv4Addr::LOCALHOST)], busy, 3)
            .await
            .unwrap();
        assert_ne!(bound.port, busy);
    }
}