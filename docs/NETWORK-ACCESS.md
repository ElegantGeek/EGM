# EGM 网络接入调研：rmcp 3.16.0 Streamable HTTP 服务端传输

> 调研对象：本机离线 cargo registry 中的 `rmcp` **3.16.0** 源码。
> 文档目的：梳理 rmcp Streamable HTTP 服务端在监听装配、会话模式、Host/Origin（DNS-rebinding）防护、协议头校验上的实现事实，作为 EGM 自有网络接入实现的设计对照参考。
> **上游事实说明**：§1–§5 的源码路径、函数名、常量名（含 rmcp 默认 `allowed_hosts` 中的 `::1`、IPv6 方括号归一化等）均为 **rmcp 3.16.0 上游事实**，原样保留；**EGM 0.3.0 自身仅 IPv4**，不监听、不接受、不解析任何 IPv6 地址。EGM 当前落地口径见 §6.9「0.3.0 纯 IPv4 落地（已核对源码）」；6.8 及 6.3 为 v0.2.0 历史设计 / 落地。
> 约定：下文 §1–§5 来自 rmcp 3.16.0 源码；§6 为设计对照，6.9 为 0.3.0 已核实落地事实，6.1–6.7 保留设计参考定位。

---

## 1. 源码位置与版本

- 版本：`rmcp = "3.16.0"`（`Cargo.toml` 中 `version = "3.16.0"`）。
- 源码根目录：`/home/user/.cargo/registry/src/rsproxy.cn-e3de039b2554c837/rmcp-3.16.0/`。
- 服务端传输入口：`src/transport/streamable_http_server.rs`
  - 仅在 `transport-streamable-http-server` feature 且非 `local` feature 下导出 `tower` 模块；`session` 模块始终导出。
  - 对外导出类型：`StreamableHttpService`、`StreamableHttpServerConfig`、`RestoreOutcome`、`SessionId`、`SessionManager`、`SessionRestoreMarker`。
- 核心实现：`src/transport/streamable_http_server/tower.rs`（服务装配、Host/Origin 校验、协议头校验、状态/无状态路由）。
- 会话子模块：`src/transport/streamable_http_server/session/`
  - `session.rs`：`SessionManager` trait 与会话恢复语义。
  - `local.rs`：`LocalSessionManager`（内存会话表，默认实现）。
  - `never.rs`：`NeverSessionManager`（拒绝全部会话操作，纯无状态）。
  - `store.rs`：`SessionStore`（跨实例会话恢复）、`EventStore`（可恢复 SSE 事件持久化）、`SessionState`。
- 公共 HTTP 头常量：`src/transport/common/http_header.rs`。
- SEP-2243 头构建/校验：`src/transport/common/mcp_headers.rs`。
- 服务端 HTTP 辅助响应/body 读取：`src/transport/common/server_side_http.rs`（`expect_json`、`accepted_response`、`sse_stream_response` 等）。
- 客户端传输（可选参考）：`src/transport/streamable_http_client.rs`、`src/transport/common/reqwest/streamable_http_client.rs`。

EGM 工作区依赖（`EGM/Cargo.toml`）：`rmcp = { version = "3.16", features = ["server", "transport-streamable-http-server", "transport-io", "macros", "schemars", "tower"] }`。

---

## 2. 监听与 Router 装配

### 2.1 服务类型

`StreamableHttpService<S, M>`（`tower.rs` L1513–1522）是一个实现了 `tower_service::Service<Request<RequestBody>>` 的通用服务（L1535–1559）：

- 字段：`config: StreamableHttpServerConfig`、`session_manager: Arc<M>`、`service_factory: Arc<dyn Fn() -> Result<S, std::io::Error> + Send + Sync>`、`pending_restores: Option<PendingRestores>`。
- 关联类型：`Response = BoxResponse`，`Error = Infallible`。
- 构造入口：`StreamableHttpService::new(service_factory, session_manager, config)`（L1635–1651）；构造时会对无端口的 Origin 条目做告警（`warn_on_portless_allowed_origins`，L1640）。

因为它是标准 tower `Service`，可以直接交给 axum 的路由装配，也可以被多个 listener 的 `axum::serve` 复用（服务内部无 per-listener 可变状态，`Clone` 实现走 `Arc` 共享，L1524–1533）。

### 2.2 axum 装配惯例（测试源码中的可复用模式）

**模式 A：整服务挂到固定路径（`route_service`）**

来自 `tests/test_streamable_http_json_response.rs` L92–106：

```rust
let service: StreamableHttpService<Calculator, LocalSessionManager> =
    StreamableHttpService::new(|| Ok(Calculator::new()), Default::default(), config);

let router = axum::Router::new().route_service("/mcp", service);
let tcp_listener = tokio::net::TcpListener::bind("127.0.0.1:0").await.unwrap();

tokio::spawn(async move {
    let _ = axum::serve(tcp_listener, router)
        .with_graceful_shutdown(async move { ct.cancelled_owned().await })
        .await;
});
```

要点：
- `tokio::net::TcpListener::bind("127.0.0.1:0")` 绑临时端口，`listener.local_addr()` 回读实际地址/端口。
- `axum::serve(listener, router).with_graceful_shutdown(...)` 提供优雅关闭；关闭信号由 `CancellationToken`（`config.cancellation_token`）或 watch channel 驱动。

**模式 B：路由处理器 + 共享 state（`route`）**

来自 `tests/test_streamable_http_sessionless_version.rs` L265–280：

```rust
let router = Router::new()
    .route("/mcp", any(handler))
    .with_state(recorder.clone());
let listener = tokio::net::TcpListener::bind("127.0.0.1:0").await.expect("listener should bind");
// axum::serve(listener, router).with_graceful_shutdown(async move { ct.cancelled_owned().await })
```

### 2.3 方法白名单与默认响应

方法判定在 `StreamableHttpService::handle`（`tower.rs` L2060–2092）：

- `legacy_session_mode = true`：允许 `GET, POST, DELETE`。
- 无状态 + 存在 `EventStore`：允许 `GET, POST`。
- 无状态且无 `EventStore`：仅允许 `POST`。
- 不允许的方法：`405 Method Not Allowed`，并带 `Allow` 头（`method_not_allowed_response`，L593–599；`ALLOW` 头值随上面的方法白名单变化，L2085–2089）。

### 2.4 可复用的 listener / router 模式小结

- 服务端逻辑收敛在一个 tower `Service` 内；listener 的建立、端口回读、多 listener 并发由宿主（应用代码）用 `TcpListener` + `axum::serve` 完成，rmcp 不管理监听 socket 生命周期。
- 优雅关闭两条路径：配置自带的 `CancellationToken`（取消后终止全部活动会话并停止接收新请求），或 axum 层 `with_graceful_shutdown` 等待在途请求完成。
- 多 listener 复用时，Router 需可 `Clone` 且不携带 per-listener 可变状态；同一 `Service` 实例可挂到多个路由/多个 listener。

---

## 3. 会话模式：有状态 / 无状态与相关配置

### 3.1 配置项默认值

`StreamableHttpServerConfig::default()`（`tower.rs` L339–355）：

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `sse_keep_alive` | `Some(Duration::from_secs(15))` | SSE 连接心跳间隔；`None` 时静默掉线不会被 `SessionConfig::keep_alive` 发现 |
| `sse_retry` | `Some(Duration::from_secs(3))` | SSE priming 事件的 retry 间隔 |
| `legacy_session_mode` | `true` | 传统会话模式（有状态）开关 |
| `json_response` | `false` | 简单请求-响应优先 `application/json` 还是 `text/event-stream` |
| `cancellation_token` | `CancellationToken::new()` | 服务级取消令牌 |
| `allowed_hosts` | `["localhost", "127.0.0.1", "::1"]` | 入站 `Host` 白名单（仅 loopback） |
| `allowed_origins` | `[]`（空） | 入站 `Origin` 白名单；空列表 = 不校验 Origin |
| `validate_empty_origin_allowlist` | `false` | 即使白名单为空是否仍强制校验 Origin |
| `session_store` | `None` | 外部会话存储（跨实例恢复） |
| `max_request_body_bytes` | `DEFAULT_MAX_REQUEST_BODY_BYTES` = `4 * 1024 * 1024`（4 MiB，L55） | POST body 流式上限 |
| `stateless_protocol_metadata_required` | `false` | 无状态请求是否强制携带每请求协议信号 |

### 3.2 legacy_session_mode：有状态 vs 无状态

- **`true`（默认，legacy 有状态）**：每个发送 `initialize` 的客户端创建一个会话，会话 ID 经响应头 `Mcp-Session-Id` 回传，后续请求必须携带；启用 SSE priming 事件以支持客户端重连（`tower.rs` L227–233、L1438–1445）。
- **`false`（无状态倾向）**：不为请求保持会话上下文。
- **SEP-2567 / 2026-07-28 版本**：协商到 `2026-07-28` 的请求按无状态服务，**无论** `legacy_session_mode` 取值如何；会话机制已从该版本生命周期中移除（L230–233 注释）。具体归类由 `is_legacy_request`（L534–591）完成：先校验 `MCP-Protocol-Version` 头与 body `_meta` 版本一致性，再通过共享的 `uses_legacy_lifecycle` 辅助函数判定；`initialize` 请求一律按 legacy 语义路由。

### 3.3 json_response

`json_response`（L235–239）：
- `false`（默认）：响应优先 `text/event-stream`。
- `true` 且 `legacy_session_mode` 为 `false`：简单的请求-响应工具优先返回 `Content-Type: application/json`；若 handler 在最终响应之前发出通知或服务端请求，服务端回退到 `text/event-stream`，避免消息丢失。

### 3.4 会话管理器：LocalSessionManager / NeverSessionManager / SessionStore

`SessionManager` trait（`session.rs` L90–180）定义：`create_session`、`initialize_session`、`has_session`、`close_session`、`create_stream`、`accept_message`、`create_standalone_stream`、`resume`、`restore_session`、`event_store`。

- **`LocalSessionManager`**（`session/local.rs` L37–41）：内存会话实现，会话表 `sessions: RwLock<HashMap<SessionId, LocalSessionHandle>>` + `session_config: SessionConfig`；支持挂接共享 `EventStore`（`with_event_store`，L45–48）。为默认使用的管理器。
- **`NeverSessionManager`**（`session/never.rs` L19–21）：拒绝全部会话操作（`create_session` 等返回 `ErrorSessionManagementNotSupported`），用于纯无状态部署；同样可挂 `EventStore` 做可恢复 SSE 存储。
- **`session_store: Option<Arc<dyn SessionStore>>`**（L298；trait 见 `store.rs` L81 起）：跨实例会话恢复。握手成功后持久化 `SessionState`（客户端 `initialize` 参数），会话关闭时删除；当请求到达一个内存中无会话的实例时，先查外部存储，命中则透明恢复会话，客户端无需重新 initialize。配套 `EventStore`（`store.rs` L28–52）持久化可恢复的 SSE 事件：`store_event`（返回全局唯一事件 ID）、`replay_events_after`（按 `Last-Event-ID` 回放）。

### 3.5 请求 body 上限

`max_request_body_bytes` 在流式读取 body 时强制限制，与 `Content-Length`、分块传输编码、HTTP 版本无关；超限返回 `413 Payload Too Large`（L300–304）。实际读取在 `expect_json`（`server_side_http.rs` L218–247）：逐帧累计，单帧剩余字节超过 `max_bytes - 已累计` 即拒绝。

---

## 4. Host / Origin / DNS-rebinding 防护

### 4.1 校验入口与位置

校验入口：`validate_dns_rebinding_headers(uri, headers, config)`（`tower.rs` L1343–1358）。

调用位置：`StreamableHttpService::handle`（L2060–2069）在方法分发、body 解析、协议头校验**之前**最先执行；任一校验失败即直接返回拒绝响应，不进入后续处理。

流程：
1. `parse_host_header`（L1316–1341）解析 Host 权威信息：优先 `Host` 头；HTTP/2 缺 `Host` 时取 `:authority` / `uri.authority`；头非 UTF-8 或格式非法 → `400 Bad Request`；连 `:authority` 都缺失 → `400 Bad Request: missing Host header`。
2. `host_is_allowed` 判定 Host 白名单。
3. `validate_origin_header` 判定 Origin 白名单。

### 4.2 allowed_hosts 默认值与端口匹配规则

**默认值**：`vec!["localhost".into(), "127.0.0.1".into(), "::1".into()]`（L347）。默认只接受 loopback 主机，防止对本机运行服务的 DNS rebinding 攻击；公网部署需用自有主机名覆盖该列表（L245–253 注释示例：`["localhost", "127.0.0.1", "0.0.0.0"]` 或带端口 `["example.com", "example.com:8080"]`）。

**解析**：`parse_allowed_authority(allowed)`（L1090–1101）——先尝试按 `http::uri::Authority` 解析，取 `authority.host()` 与 `authority.port_u16()`；解析失败则整体当作无端口主机。归一化由 `normalize_host`（L1071–1075）完成：去掉 IPv6 方括号、转小写。

**匹配**：`host_is_allowed(host, allowed_hosts)`（L1103–1118）：
- 列表为空 → 全部放行（不推荐，L1104–1107）。
- 否则逐条解析后比较：主机名（归一化后）必须相等；端口规则：
  - 允许条目带端口（`Some(port)`）→ 请求端口必须相等；
  - 允许条目无端口（`None`）→ 任意端口放行。

**拒绝行为**：Host 不匹配 → `403 Forbidden: "Forbidden: Host header is not allowed"`（`forbidden_response`，L1064–1069；拒绝分支 L1349–1355），warn 日志标注 `possible DNS rebinding attempt`。

**关闭开关**：`disable_allowed_hosts()`（L366–369）清空 `allowed_hosts`，任意 Host 放行；注释明确不建议用于公开部署。

### 4.3 allowed_origins 语义

**默认值**：空列表。空列表且 `validate_empty_origin_allowlist = false`（默认）→ **不校验 Origin**，兼容旧行为（`validate_origin_header` L1401–1403）。

**校验规则**（`validate_origin_header` L1397–1428；`origin_is_allowed` L1213–1233；`parse_origin_value` L1130–1146）：
- 请求不带 `Origin` 头 → 直接放行（L1404–1406）。
- `Origin` 非 UTF-8 → `403 Forbidden: Invalid Origin header encoding`；格式无法解析 → `403 Forbidden: Invalid Origin header`。
- 解析结果为三元组 `(scheme, host, port)`，按 RFC 6454 逐段匹配；scheme 必须相等、host 必须相等（归一化后），端口按下表规则匹配。

**端口条目语义**（`AllowedPort` L1157–1174；`parse_allowed_origin` L1186–1211）：

| 条目写法 | 匹配类型 | 规则 |
| --- | --- | --- |
| `https://app.example.com:*` | `Any`（`:*` 后缀） | 匹配任意端口 |
| `https://app.example.com:8443` | `Exact` | 仅匹配该端口；Origin 缺端口时按 scheme 默认端口比对（`http` 80 / `https` 443，`default_port` L1149–1155） |
| `https://app.example.com`（无端口） | `Unspecified` | 当前匹配任意端口；**已弃用**，`warn_on_portless_allowed_origins`（L1235–1249）会发 warn，未来版本将只匹配 scheme 默认端口；建议改用 `:*` 或显式端口 |
| `null` | `Null` | 只匹配浏览器的 `Origin: null`（大小写不敏感）；`null:*` 通配写法被拒绝（L1301–1303 测试） |

**拒绝行为**：Origin 不匹配 → `403 Forbidden: "Forbidden: Origin header is not allowed"`，warn 日志标注 `possible cross-origin attack`（L1420–1426）。

**相关开关**：
- `enforce_origin_validation()`（L378–381）：置 `validate_empty_origin_allowlist = true`，即使白名单为空也校验，拒绝每一个出现的 Origin 值。
- `disable_allowed_origins()`（L383–387）：清空白名单并关闭校验。
- `with_allowed_origins(...)`（L370–376）：设置 Origin 白名单。

### 4.4 校验位置汇总（函数清单）

| 职责 | 函数 | 位置（tower.rs） |
| --- | --- | --- |
| Host + Origin 总入口 | `validate_dns_rebinding_headers` | L1343–1358 |
| Host 头解析（含 `:authority` 回退） | `parse_host_header` | L1316–1341 |
| Host 白名单匹配 | `host_is_allowed` | L1103–1118 |
| Host 条目解析 | `parse_allowed_authority` | L1090–1101 |
| Origin 白名单校验 | `validate_origin_header` | L1397–1428 |
| Origin 解析 | `parse_origin_value` | L1130–1146 |
| Origin 条目解析（含 `:*` / `null`） | `parse_allowed_origin` | L1186–1211 |
| Origin 白名单匹配 | `origin_is_allowed` | L1213–1233 |
| 403 响应构造 | `forbidden_response` | L1064–1069 |

---

## 5. 协议头校验简述

> 本节只列服务端对标准 MCP 头的校验位置与拒绝语义，不展开协议细节。

**头常量**（`http_header.rs`）：
- `HEADER_MCP_PROTOCOL_VERSION = "MCP-Protocol-Version"`（L3）
- `HEADER_SESSION_ID = "Mcp-Session-Id"`（L1）
- `HEADER_LAST_EVENT_ID = "Last-Event-Id"`（L2）
- `HEADER_MCP_METHOD = "Mcp-Method"`（L8，SEP-2243）
- `HEADER_MCP_NAME = "Mcp-Name"`（L9，SEP-2243）
- `HEADER_MCP_PARAM_PREFIX = "Mcp-Param-"`（L10，SEP-2243）

**校验要点**：
- `MCP-Protocol-Version`：`validate_protocol_version_header`（L437–470）——头存在但版本不在 `ProtocolVersion::KNOWN_VERSIONS` 内 → `400 Bad Request`；头缺省视为 `2025-03-26`，向后兼容不报错。
- `initialize` 头体一致性：`validate_header_matches_init_body`（L643–672）——若头存在，必须与 body `params.protocolVersion` 一致；不一致 → `400 Invalid Request`（JSON-RPC 错误体）。
- 每请求 `_meta` 协议元数据：`validate_request_protocol_version_meta`（L674 起）；`2026-07-28` 请求缺少必需 meta 键 → `400 Invalid params`。`stateless_protocol_metadata_required`（L330）控制无状态路径是否强制要求每请求协议信号。
- 重复单例头：`reject_duplicate_singleton_headers`（L1373–1395）——重复出现的 `MCP-Protocol-Version` / `Mcp-Session-Id` 即使值相同也拒绝，避免中间件按不同行解析造成路由歧义。
- SEP-2243 `Mcp-Method` / `Mcp-Name` / `Mcp-Param-*`：与 body 方法/名称一致性校验在 L984–1061；`Mcp-Method` 多值、与 body `initialize` 冲突、非 UTF-8 等情形分别拒绝。

---

## 6. 对 EGM 自有实现的设计对照 / 参考

> 本节为设计对照参考。**6.9 为 EGM 0.3.0 落地对照（已核对源码，当前口径）**；6.3（IPv6 V6ONLY 设计）与 6.8（0.2.0 落地对照）为 v0.2.0 历史设计 / 落地；6.1–6.7 保留设计参考定位，不代表各点在所有版本均已落地。EGM 相关源码位置：`egm-host/src/port.rs`（绑定层）、`egm-core/src/{config.rs,server.rs,handler.rs}`（配置/装配/状态层）、`egm-core/src/layers.rs`（鉴权/策略/并发中间件）。

### 6.1 多 listener 共享同一 Router 与统一端口

- **rmcp 事实**：`StreamableHttpService` 是可 `Clone` 的 tower `Service`，内部状态走 `Arc` 共享；测试惯例为单 listener + `route_service("/mcp", service)`（见 2.2 模式 A）。rmcp 本身不创建/管理 listener，监听与端口回读由宿主代码完成。
- **EGM 设计对照**：装配路径将同一 `Router`（`app`）clone 给每个监听器，统一端口由绑定层回读保证（`BoundHttpListeners.port`）。可核对点：多 listener 共享 Router 时无 per-listener 状态污染；端口一致性在装配层校验（不一致即报错）。
- **参考结论**：沿用 rmcp「服务为 tower Service、listener 由宿主绑定」的分层；多 listener 场景下确保 Router/Service 可安全 Clone，端口以实际回读值为准，不假设配置端口等于监听端口。

### 6.2 网络模式：loopback / selected / all

- **rmcp 事实**：`allowed_hosts` 默认只含三个 loopback 条目（`localhost`、`127.0.0.1`、`::1`）；要对外暴露需显式扩充列表或关闭校验。
- **EGM 设计对照**：
  - `loopback`：仅监听本机回环（0.3.0 仅 `127.0.0.1`），对应 rmcp 默认 Host 集合。
  - `selected`：监听勾选 IPv4 + 本机回环；Host 白名单由**实际绑定 IP 推导**（绑定 IP 列表 + `localhost`，排序去重），避免手工枚举漏项。
  - `all`：0.3.0 仅绑定 `0.0.0.0`（不再绑 `[::]`），对任意 IPv4 网卡暴露；此时 rmcp 默认 Host 白名单不再适用，装配路径显式关闭 Host 白名单（`disable_allowed_hosts()` 等价路径）。
- **参考结论**：loopback/selected 模式优先用绑定 IP 推导白名单；all 模式属于显式放宽，必须配套 6.4 的缓解措施，不能沿用默认 loopback 白名单静默对外。

### 6.3 IPv6 `[::]` 与 IPV6_V6ONLY（v0.2.0 历史设计）

> **历史设计**：以下 IPv6 双栈 / V6ONLY 对照为 v0.2.0 口径；**0.3.0 已彻底移除 IPv6**，无 `[::]` 监听、无 `IPV6_V6ONLY`、无 IPv6 降级，当前落地见 §6.9。

- **rmcp 事实**：源码只处理 HTTP 头层的 Host 归一化（IPv6 方括号剥离/小写），不涉及监听 socket 选项；V6ONLY 属宿主绑定层职责。
- **EGM 0.2.0 设计对照（历史）**：绑定层 `bind_one` 对 IPv6 监听恒开 `IPV6_V6ONLY`（`set_only_v6(true)`），避免双栈监听抢占同一 IPv4 端口，使 `0.0.0.0` 与 `[::]` 可绑到同一端口；IPv6 不可用时降级为仅 IPv4。
- **历史参考结论**：IPv6 监听必须显式设置 V6ONLY；该选项不在 rmcp 服务端传输范围内，由 EGM 绑定层保证。**0.3.0 已不再适用**。

### 6.4 all 模式关闭 Host 白名单：风险与缓解

- **风险**：all 模式对局域网/任意网卡可达；若 Host 白名单同时关闭，Host 头伪造不被拦截，存在 DNS rebinding 与未授权直连面。rmcp 侧 Host 校验关闭后不再区分 Host 来源。
- **缓解措施（设计参考）**：
  1. **强制 Bearer token**：鉴权恒开启，不允许匿名启动；token 缺省时自动生成高熵 `egm_…` 凭据，token 不回显到状态 JSON。
  2. **Origin 白名单**：配置 `allowed_origins`；必要时用 `enforce_origin_validation()` 语义（空白名单也拒绝每一个出现的 Origin）。注意 rmcp 默认 `allowed_origins` 为空 = 不校验 Origin，必须显式配置才生效。
  3. **UI / 启动风险提示**：all 模式开启前向使用者提示暴露面与风险。
  4. **用户显式开启**：`all` 模式需显式调用（如 `listen_all`），不作为默认网络模式。
- **可对照的 rmcp 开关**：`disable_allowed_hosts()`、`with_allowed_origins(...)`、`enforce_origin_validation()`、`disable_allowed_origins()`（见 4.2 / 4.3）。

### 6.5 绑定失败回滚

- **rmcp 事实**：不管理 listener 生命周期，无回滚语义。
- **EGM 设计对照**：任一候选地址绑定失败时，已绑监听器随作用域 drop 释放（回滚），错误带上具体 `ip:port` 与底层原因；`preferred_port = 0` 时先绑 `:0` 回读端口，再把其余地址绑到同一端口，极小概率竞态下有限重试；端口占用类错误整组回滚后换下一端口。
- **参考结论**：绑定层保证「要么全部绑成功，要么全部释放」，不留半开监听；装配层只在回读端口一致后才启动服务。

### 6.6 校验顺序：Host/Origin 与鉴权的先后

- **rmcp 事实**：Host/Origin 校验在 `handle` 最前面，先于 body 解析、方法分发、协议头校验（见 4.1）。
- **EGM 0.3.0 现状对照（已核对源码）**：中间件层序为 policy（`evaluate_host` / `evaluate_path` / `evaluate_origin`）→ auth（Bearer 鉴权）→ concurrency（并发闸口）→ rmcp `fallback_service`；Host/Origin 校验在 policy 层**先于** Bearer 鉴权执行，坏 Host / 不被允许的 Origin 在进入鉴权路径前即 403 拒绝，避免鉴权凭据随请求进入被拒路径。

### 6.7 其它可对照的实现要点

- **body 上限**：rmcp 默认 `max_request_body_bytes` 4 MiB，流式强制，超限 `413`；EGM 0.3.0 继承该默认值，未另设应用层 body 上限开关（见 6.9）。
- **响应形态**：`json_response` 开关控制简单请求-响应优先 JSON 还是 SSE；需要浏览器/网页直连场景时关注回退 SSE 的行为。
- **跨实例会话**：`session_store`（`SessionState` 持久化）与 `EventStore`（SSE 事件回放）配套；单机部署可不接外部存储，`LocalSessionManager` 默认内存即可。
- **拒绝状态码语义**：`400`（Host/Origin 头格式非法、协议版本/meta 不符、缺 Session-Id）、`403`（Host/Origin 不被允许）、`405`（方法不允许）、`413`（body 超限）、`404`（会话不存在/已终止）。

---

### 6.8 0.2.0 落地对照（v0.2.0 历史落地，已核对源码）

> **历史落地**：以下对照基于 EGM 0.2.0 源码（2026-12-22 核对），其中 IPv6 双栈行为已在 0.3.0 移除；测试与产物口径见 `docs/ACCEPTANCE.md` v0.2.0 验收快照、`docs/REVIEW.md` v0.2.0 复核章节。0.3.0 当前落地见 §6.9。

| 设计对照点 | 0.2.0 落地事实 | EGM 源码位置 |
| --- | --- | --- |
| 多 listener 共享同一 Router | 同一 axum Router 装配给全部 listener；Router / Service 无 per-listener 可变状态，Clone 走共享，无状态污染 | `egm-core/src/server.rs`（`app` Router 逐 listener 交 `axum::serve`） |
| 统一端口 | `port=0` 首绑 `:0` 回读端口、其余同端口；`port>0` 遇占用在 `preferred..preferred+4` 递增重试；装配层校验各 listener 端口一致，不一致即报错 | `egm-host/src/port.rs`（`bind_http_listeners`）、`egm-core/src/server.rs`（端口一致性校验） |
| 三网络模式（互斥，默认 loopback） | `loopback` 仅绑 `127.0.0.1` + `::1`（可用时）；`selected` 仅绑勾选 IP + 回环，未勾选 IP 端口不开；`all` 绑 `0.0.0.0` + `[::]` | `egm-core/src/config.rs`（`NetworkMode`）、`egm-core/src/server.rs`、`egm-host/src/port.rs` |
| IPv6 `IPV6_V6ONLY` | IPv6 监听恒 `set_only_v6(true)`（socket2），避免双栈抢占同一 IPv4 端口；主机不支持 IPv6 时降级仅 IPv4 | `egm-host/src/port.rs`（`bind_one`） |
| Host 白名单先于鉴权 + 传入 rmcp | `evaluate_host` 在 policy 层先于鉴权执行（层序 policy → auth → concurrency → rmcp），坏 Host 403；白名单同时经 `with_allowed_hosts` 传给 rmcp | `egm-core/src/layers.rs`（`policy_layer`）、`egm-core/src/server.rs`（`with_allowed_hosts`） |
| all 模式关闭 Host 白名单的权衡与缓解 | all 模式显式 `disable_allowed_hosts()`（policy `allowed_hosts` 留空）；缓解依赖：强制 Bearer token + 可选 Origin 白名单 + 用户显式开启 / UI 与文档风险提示；该模式不作为默认行为 | `egm-core/src/server.rs`（`NetworkMode::All => disable_allowed_hosts()`） |
| 绑定失败整组回滚 | 任一候选地址绑定失败，已绑监听器随作用域 drop 整组回滚；错误带 `ip:port` 与底层原因；不留半开监听 | `egm-host/src/port.rs`（`bind_all` / `bind_http_listeners`） |
| 请求体上限 | 沿用 rmcp 3.16 默认 `max_request_body_bytes = 4 MiB`，流式强制，超限 `413`；EGM 未覆盖该默认值，也未提供应用层 body 上限开关 | rmcp 3.16 默认值；EGM 配置未设置 `max_request_body_bytes` |
| 强制 Bearer token | `auth.enabled=false` 或 `auth.allowAnonymous=true` 时启动直接报错；token 缺省 / 空白自动生成 `egm_` + base64url(32B)；status JSON 不含 token | `egm-core/src/server.rs`（启动前 token 生成 / 匿名拒绝）、`egm-host/src/token.rs`（`TokenVault::generate`） |
| Origin 白名单 | 沿用 `access.allowedOrigins`；空列表 = 不校验 Origin（与 rmcp 默认语义一致） | `egm-core/src/config.rs`（`AccessConfig`）、`egm-core/src/server.rs`（`with_allowed_origins`） |

---

### 6.9 0.3.0 纯 IPv4 落地（已核对源码，当前口径）

> 以下对照基于 EGM 0.3.0 源码（2026-12-25 核对）；测试与产物口径见 `docs/ACCEPTANCE.md` v0.3.0 验收快照、`docs/REVIEW.md` v0.3.0 复核章节。0.3.0 **彻底砍掉 IPv6，仅 IPv4**（破坏性变更）。

| 落地对照点 | 0.3.0 落地事实 | EGM 源码位置 |
| --- | --- | --- |
| 三网络模式纯 IPv4（互斥，默认 loopback） | `loopback` 只绑 `127.0.0.1`（不再绑 `::1`）；`selected` 只绑回环 + 勾选 IPv4（去重；空列表退化回环）；`all` 仅绑 `0.0.0.0` 单 listener（无 `[::]`、无 IPv6 降级） | `egm-core/src/config.rs`（`NetworkMode` / `resolve_listen_ips`）、`egm-core/src/server.rs`、`egm-host/src/port.rs` |
| 移除 IPv6 socket 处理与方括号解析 | 无 `IPV6_V6ONLY` / 无双栈 / 无 IPv6 listener；`bind_unspecified_listeners`、`ipv6_loopback_available` 已删除；`format_socket(ip: Ipv4Addr, port)` 只输出 IPv4 `ip:port`；`AccessPolicy::parse_authority` 只支持 `host` / `host:port`；`bind_addr` 只按单冒号 host:port 解析，不解析 IPv6；`::1` / `::` 作为 `bind.address` 在配置解析即报错；保留的 `bind_http_listener` / `pick_free_port` 的 `host` 也仅接受 IPv4 字面量（IPv6 / 方括号 / 主机名 / 空串返回 `InvalidInput`） | `egm-host/src/port.rs`、`egm-host/src/policy.rs`、`egm-core/src/config.rs`、`egm-core/src/handler.rs` |
| Selected IPv4 校验 | 只接受 IPv4 字面量；拒绝 IPv6 / 方括号 / 主机名 / `0.0.0.0` / `169.254.0.0/16`（链路本地）/ `224.0.0.0/4`（组播）/ `255.255.255.255`（广播）；`validate_selected_ip(&str) -> anyhow::Result<Ipv4Addr>` | `egm-core/src/config.rs`（`validate_selected_ip`）、Kotlin `EgmNetworks.validateIpLiteral` |
| 配置推导 | `network{mode,selectedIps}`；缺 `network` 由 `bind.address` 推导：`""` / `127.0.0.1` / `localhost` → loopback；`0.0.0.0` → all；其余 → selected 并回灌 IPv4 校验 | `egm-core/src/config.rs`（`from_legacy_address` / 配置解析） |
| 统一端口 + 绑定失败整组回滚 | 与 0.2.0 一致：`port=0` 首绑 `:0` 回读、其余同端口；`port>0` 遇占用在 `preferred..preferred+4` 递增重试；任一失败已绑监听器随作用域 drop 整组回滚，错误带 `ip:port`；不留半开监听 | `egm-host/src/port.rs`（`bind_http_listeners` / `bind_all`）、`egm-core/src/server.rs` |
| Host 白名单先于鉴权 | 中间件层序 policy → auth → concurrency → rmcp；`evaluate_host` / `evaluate_path` / `evaluate_origin` 在 policy 层先于 Bearer 鉴权执行，坏 Host / 不被允许的 Origin 在进入鉴权路径前即 403；白名单同时经 `with_allowed_hosts` 传给 rmcp；白名单推导自实际绑定 IPv4 | `egm-core/src/layers.rs`（`policy_layer`）、`egm-core/src/server.rs`（`with_allowed_hosts`）、`egm-host/src/policy.rs` |
| all 模式关闭 Host 白名单的权衡与缓解 | all 模式显式 `disable_allowed_hosts()`（policy `allowed_hosts` 留空）；缓解依赖：强制 Bearer token + 可选 Origin 白名单 + 用户显式开启 / UI 与文档风险提示；不作为默认行为 | `egm-core/src/server.rs`（`NetworkMode::All => disable_allowed_hosts()`） |
| 请求体上限 | 沿用 rmcp 3.16 默认 `max_request_body_bytes = 4 MiB`，流式强制，超限 `413`；EGM 未覆盖该默认值，也未提供应用层 body 上限开关 | rmcp 3.16 默认值；EGM 配置未设置 `max_request_body_bytes` |
| 强制 Bearer token | `auth.enabled=false` 或 `auth.allowAnonymous=true` 时启动直接报错；token 缺省 / 空白自动生成 `egm_` + base64url(32B)；status JSON 不含 token | `egm-core/src/server.rs`、`egm-host/src/token.rs`（`TokenVault::generate`） |
| Origin 白名单 | 沿用 `access.allowedOrigins`；空列表 = 不校验 Origin（与 rmcp 默认语义一致） | `egm-core/src/config.rs`、`egm-core/src/server.rs`（`with_allowed_origins`） |
| 测试基线（0.3.0） | `cargo test --workspace --offline` 单测 65（core 21 + host 22 + middleware 22）+ doctest 3，failed=0；JVM 31 例全绿；`verify.sh` PASS=47 / FAIL=0 / WARN=3，`--skip-android` 17 / 0 / 3；证据 604 不变 | `docs/ACCEPTANCE.md` v0.3.0 快照、`docs/evidence/m3/jvm-smoke/` |

> 说明：rmcp 上游默认 `allowed_hosts` 含 `::1`、并在 Host 归一化时剥离 IPv6 方括号（见 §3.1 / §4.2），这些是上游事实；EGM 0.3.0 自身只绑定 / 校验 IPv4，不向上游传入任何 IPv6 监听地址。

---

## 附：关键源码路径速查

| 主题 | 路径 |
| --- | --- |
| 服务端入口 | `src/transport/streamable_http_server.rs` |
| 服务装配 / 校验主逻辑 | `src/transport/streamable_http_server/tower.rs` |
| `SessionManager` trait | `src/transport/streamable_http_server/session.rs` |
| 内存会话管理器 | `src/transport/streamable_http_server/session/local.rs` |
| 无状态会话管理器 | `src/transport/streamable_http_server/session/never.rs` |
| 外部会话 / 事件存储 | `src/transport/streamable_http_server/session/store.rs` |
| HTTP 头常量 | `src/transport/common/http_header.rs` |
| SEP-2243 头解析 | `src/transport/common/mcp_headers.rs` |
| body 读取 / 服务端响应辅助 | `src/transport/common/server_side_http.rs` |
| 客户端传输（可选） | `src/transport/streamable_http_client.rs` |
