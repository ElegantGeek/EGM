# egm-host

EGM 宿主层 SDK：多地址统一端口绑定（loopback / selected / all，纯 IPv4，失败整组回滚）、访问策略（Host / 路径 / Origin）、
审计环形日志（JSONL 持久化 + 脱敏）、Bearer 令牌保险库（只存摘要、常量时间比对；轮换预留）、并发在途闸门。
契约见 `docs/INTERFACES.md` §2、`docs/SPEC.md` §7。

## 模块一览

| 模块 | 职责 |
| --- | --- |
| `port` | 空闲端口探测、单/多地址 HTTP 监听绑定（统一端口、失败回滚；端口回读，不假设等于配置值） |
| `policy` | Host / 路径 / Origin 白名单评估；Host 校验在鉴权层之前，拒绝映射 403 `PERMISSION_DENIED` |
| `audit` | 环形缓冲审计日志、JSONL 追加持久化与回载、递归脱敏 |
| `token` | 高熵令牌生成、摘要存储、常量时间校验；TTL 轮换与宽限预留未生效 |
| `concurrency` | tokio `Semaphore` 并发上限包装 |

## 公共 API 摘要

- `pick_free_port(host) -> io::Result<u16>`（`host` 仅接受 IPv4 字面量）
- `bind_http_listener(host, preferred_port, max_tries) -> io::Result<(TcpListener, SocketAddr)>`（`host` 仅接受 IPv4 字面量；IPv6 / 方括号 / 主机名 / 空串返回 `InvalidInput`）
- `bind_http_listeners(ips: &[Ipv4Addr], preferred_port, max_tries) -> Result<BoundHttpListeners, BindError>`
- `format_socket(ip: Ipv4Addr, port) -> String`（仅 `ip:port`，无方括号）
- `BoundHttpListeners { listeners: Vec<(Ipv4Addr, TcpListener)>, port: u16 }`
- 0.3.0 已删除 `bind_unspecified_listeners` 与 `ipv6_loopback_available`；无 IPv6 / 双栈 / 降级分支。
- `AccessPolicy::new(cfg)`；`evaluate_path(path)`、`evaluate_host(host)`、`evaluate_origin(origin)`
- `AuditStore::new(ring_size, persist_path)`；`record(kind, method, detail)`、`record_entry(entry)`、
  `tail(limit)`、`len()`、`capacity()`、`flush()`、`redact_json(v)`
- `TokenVault::new(ttl_ms, grace_ms)`、`from_static(token)`、`generate()`、`digest_of(token)`、
  `issue(client_name)`、`verify(token)`、`rotate()`、`records()`、`save(path)`、`load(path)`
  （`issue` / `rotate` / 宽限轮换为预留路径，当前静态 token 不轮换）
- `ConcurrencyGate::new(max)`；`try_acquire()`、`max()`、`in_flight()`

## 快速上手

```toml
[dependencies]
egm-host = { path = "../egm-host" }
serde_json = "1"
tokio = { version = "1", features = ["net", "sync"] }
```

```rust
use egm_host::{AccessPolicy, AccessPolicyConfig, AuditEventKind, AuditStore, ConcurrencyGate, TokenVault};

// 路径/Origin 策略
let policy = AccessPolicy::new(AccessPolicyConfig::default());
assert!(policy.evaluate_path("/mcp").is_ok());
assert!(policy.evaluate_path("/mcp/files/x").is_ok());

// 并发闸门
let gate = ConcurrencyGate::new(16);
let _permit = gate.try_acquire().unwrap();

// 令牌保险库（只落摘要；issue/rotate 轮换为预留路径，当前静态 token 不轮换）
let vault = TokenVault::new(None, 60_000);
let token = vault.issue("demo-client");
assert!(vault.verify(&token));

// 审计环形日志
let audit = AuditStore::new(1024, None);
let _seq = audit.record(AuditEventKind::ToolCall, "demo", serde_json::json!({"n": 1}));
```

## 审计条目 JSON 样例

```json
{
  "seq": 1,
  "ts": "2026-12-20T12:00:00.000Z",
  "sessionId": "sess-1",
  "requestId": "req-1",
  "method": "tools/call",
  "clientInfo": "127.0.0.1:51234",
  "result": "ok",
  "egmCode": null,
  "latencyMs": 12,
  "detail": { "eventKind": "toolCall", "token": "***", "n": 1 }
}
```

## 令牌记录 JSON 样例（无明文）

```json
{
  "credentialId": "7c9e...",
  "clientName": "demo-client",
  "digest": "sha256:9f2c...",
  "createdAt": 1734686400000,
  "lastUsedAt": 1734686400123,
  "expiresAt": null
}
```

## 测试

```bash
cargo test -p egm-host
```

0.3.0 单测 22 passed（端口回读/递增尝试、旧辅助函数 host 仅接受 IPv4 字面量、多 listener 统一端口与失败回滚、路径 / Host / Origin 策略、环形覆盖+落盘回载+脱敏、令牌生成/校验/只存摘要、并发上限与在途计数），failed=0。版本 `0.3.0`（Apache-2.0，纯 IPv4）。
