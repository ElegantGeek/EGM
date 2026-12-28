# egm-host

EGM 宿主基础件 crate：IPv4 多地址统一端口绑定、访问策略（Host / 路径 / Origin）、
Bearer 令牌保险库、并发在途闸门。契约见 [`../docs/CORE-API.md`](../docs/CORE-API.md)。

## 模块一览

| 模块 | 职责 |
| --- | --- |
| `port` | 空闲端口探测、单 / 多地址 HTTP 监听绑定（统一端口、失败整组回滚；端口回读，不假设等于配置值）。 |
| `policy` | Host / 路径 / Origin 白名单评估；Host 校验在鉴权层之前，拒绝映射 403。 |
| `token` | 高熵令牌生成、摘要存储、常量时间比对。 |
| `concurrency` | tokio `Semaphore` 并发上限包装。 |

## 公共 API 摘要

- 绑定：`bind_http_listeners(ips: &[Ipv4Addr], …)` 统一端口、失败整组回滚；空列表或含
  `0.0.0.0` 返回 `InvalidInput` 错误（`0.0.0.0` 错误信息含 `0.6.0`，通配监听已移除）；
  `bind_http_listener(host, …)` / `pick_free_port(host)` 的 host 仅接受 IPv4 字面量；
  `format_socket(ip: Ipv4Addr, port)` 输出 `ip:port`（无方括号）；`BoundHttpListeners`；
  `BindError`；`now_ms()`。
- 策略：`AccessPolicy::new(AccessPolicyConfig { whitelist_paths, allowed_origins, allowed_hosts })`；
  `evaluate_path(path)` / `evaluate_host(host)` / `evaluate_origin(origin)`；`PolicyDeny`。
- 令牌：`TokenVault::from_static(token)` / `generate()` / `try_generate()` / `verify(&token)` / `digest_of(&token)` /
  `records()`；`TokenRecord`。`generate()` 优先 OS `getrandom`，其次 `/dev/urandom`，随机源全失败时 fail-closed panic（不以时间戳兜底）；`try_generate()` 返回 `Result<String, String>`。轮换 / 宽限相关路径为预留，当前静态 token 不轮换。
- 并发：`ConcurrencyGate::new(max)`；`try_acquire()` / `max()` / `in_flight()`。`egm-core` 的 HTTP 并发层把 `OwnedSemaphorePermit` 绑定到响应体生命周期（覆盖工具真实执行期与 SSE 流）。

## 快速上手

```toml
[dependencies]
egm-host = { path = "../egm-host", version = "0.6.0" }
tokio = { version = "1", features = ["net", "sync"] }
```

```rust
use egm_host::{AccessPolicy, AccessPolicyConfig, ConcurrencyGate, TokenVault};

// 路径 / Origin / Host 策略
let policy = AccessPolicy::new(AccessPolicyConfig::default());
assert!(policy.evaluate_path("/mcp").is_ok());

// 并发闸门
let gate = ConcurrencyGate::new(16);
let _permit = gate.try_acquire().unwrap();

// 令牌保险库（只落摘要；轮换为预留路径）
let vault = TokenVault::from_static("egm_local_token");
assert!(vault.verify("egm_local_token"));
```

## 边界

- 纯 IPv4：不监听、不接受、不解析 IPv6 / 双栈 / 方括号地址 / 主机名。
- 本 crate 仅提供上述端口、策略、令牌与并发基础件。

## 版本与许可证

版本 `0.6.0`；许可证 Apache-2.0。测试以 `cargo test -p egm-host` 与 `bash scripts/verify.sh`
实测为准。
