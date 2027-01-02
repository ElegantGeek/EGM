# egm-host

EGM 宿主基础件 crate：IPv4 多地址统一端口绑定、访问策略（Host / 路径 / Origin）、
Bearer 令牌保险库、并发在途闸门，以及可选企业模块（令牌桶限流、访问审计、RBAC 主体判定、JWT 校验、TLS 装配）。
默认 feature `enterprise`；`--no-default-features` 仅编译核心 `config`/`concurrency`/`policy`/`port`/`token`。
契约见 [`../docs/CORE-API.md`](../docs/CORE-API.md)。

## 模块一览

| 模块 | 职责 |
| --- | --- |
| `port` | 空闲端口探测、单 / 多地址 HTTP 监听绑定（统一端口、失败整组回滚；端口回读，不假设等于配置值）。 |
| `policy` | Host / 路径 / Origin 白名单评估；Host 校验在鉴权层之前，拒绝映射 403。 |
| `token` | 高熵令牌生成、摘要存储、常量时间比对。 |
| `concurrency` | tokio `Semaphore` 并发上限包装。 |
| `config` | 纯配置数据类型（始终编译）：`AuditConfig` / `JwtConfig` / `JwtAlgorithm` / `RateLimitConfig` / `TlsConfig` / `ClientAuthMode`。 |
| `ratelimit`（feature `rate-limit`） | 每键令牌桶限流：连续按真实时间补充、超容量封顶、拒绝计数。 |
| `audit`（feature `audit`） | 环形审计队列、JSONL 落盘。 |
| `rbac`（feature `rbac`） | 主体作用域判定（全权 / 前缀通配 / 精确匹配）、令牌摘要存储、RPC 方法 → scope 映射。 |
| `jwt`（feature `jwt`） | HS256 / RS256 / ES256 JWT 校验（ring 实现）：签名、exp / nbf / iss / aud / scope 声明校验。 |
| `tls`（feature `tls`） | rustls 服务端装配：证书链 / 私钥加载、客户端证书认证（None / Optional / Require）。 |

`token_fingerprint` 位于核心 `token` 模块（始终可用），`audit` 复用同一实现。

## 公共 API 摘要

- 绑定：`bind_http_listeners(ips: &[Ipv4Addr], …)` 底层 helper 统一端口、失败整组回滚；空列表或含 `0.0.0.0`
  返回 `InvalidInput`（上层 `egm-core` 的 `EgmServer::start_http` 已将空 `network.addresses` 处理为合法停止态，不会把空列表传入本 helper）。
  `bind_http_listener(host, …)` / `pick_free_port(host)` 的 host 仅接受 IPv4 字面量；
  `format_socket(ip: Ipv4Addr, port)` 输出 `ip:port`（无方括号）；`BoundHttpListeners`；
  `BindError`；`now_ms()`。
- 策略：`AccessPolicy::new(AccessPolicyConfig { whitelist_paths, allowed_origins, allowed_hosts })`；
  `evaluate_path(path)` / `evaluate_host(host)` / `evaluate_origin(origin)`；`PolicyDeny`。
- 令牌：`TokenVault::from_static(token)` / `generate()` / `try_generate()` / `verify(&token)` / `digest_of(&token)` /
  `records()`；`TokenRecord`。`generate()` 优先 OS `getrandom`，其次 `/dev/urandom`，随机源全失败时 fail-closed panic（不以时间戳兜底）；`try_generate()` 返回 `Result<String, String>`。轮换 / 宽限相关路径为预留，当前静态 token 不轮换。
- 并发：`ConcurrencyGate::new(max)`；`try_acquire()` / `max()` / `in_flight()`。`egm-core` 的 HTTP 并发层把 `OwnedSemaphorePermit` 绑定到响应体生命周期（覆盖工具真实执行期与 SSE 流）。
- 限流：`RateLimiter::new(RateLimitConfig { enabled, requests_per_second, burst })`；`check(key)` 放行 / `Err(retry_after_ms)`；`enabled()` / `config()` / `rejected_total()`。`burst=0` 容量回退 `max(1, ceil(rps))`；是否按主体分桶由上层 `perToken` 开关决定。
- 审计：`AuditLog::new(AuditConfig { enabled, capacity, persist_path })`；`record(entry)` 返回递增 `seq`；`tail(limit)` / `len()` / `capacity()` / `is_empty()` / `persist_to(path)`；`token_fingerprint(token)`（`sha256:` + SHA-256 前 12 位 hex）。`AuditEntry` 字段：`seq` / `tsMs` / `kind` / `outcome` / `status?` / `method?` / `path?` / `tool?` / `principal?` / `detail?` / `durationMs`。
- RBAC：`Principal { name, scopes }` + `allows(scope)` / `has_full_access()`；**缺省 / 空 `scopes` = 默认拒绝，显式 `["*"]` 才全权**；`PrincipalStore::add_token / authenticate / len / is_empty / names`；`required_scope_for_rpc_method(method)`；非全权主体非空请求体必须为 JSON 对象且含字符串 `method`，否则 fail-closed 拒绝。
- JWT：`JwtConfig { enabled, algorithm, secret, public_key_pem, issuer, audience, leeway_secs, scope_claim }`；`verify_jwt(token, &cfg, now_secs) -> Result<JwtClaims, String>`；`JwtAlgorithm::{Hs256, Rs256, Es256}`；`JwtClaims { subject, scopes }`。
- TLS：`build_tls_acceptor(&TlsConfig { enabled, cert_path, key_path, client_ca_path, client_auth }) -> TlsAcceptor`；`ClientAuthMode::{None, Optional, Require}`。

## 快速上手

```toml
[dependencies]
egm-host = { path = "../egm-host", version = "0.13.0" }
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
- 本 crate 仅提供上述端口、策略、令牌、并发基础件与可选限流/审计/RBAC/JWT/TLS 模块。

## 版本与许可证

版本 `0.13.0`；许可证 Apache-2.0。测试以 `cargo test -p egm-host` 与 `bash scripts/verify.sh`
实测为准。
