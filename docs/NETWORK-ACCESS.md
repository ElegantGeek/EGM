# 网络接入与访问控制（NETWORK-ACCESS）

> 适用版本 0.4.0。网络口径：纯 IPv4；强制 Bearer 鉴权。本文只描述 SDK 对外可观察的行为与边界。

## 1. 网络三模式

三模式互斥，默认 `loopback`。

| 模式 | 绑定范围 | 说明 |
| --- | --- | --- |
| `loopback` | 仅 `127.0.0.1` | 外部网络不可达，安全默认值。 |
| `selected` | 本机回环 + 勾选 IPv4 | 勾选 IP 去重；空列表退化为仅回环。只监听勾选地址 + 回环。 |
| `all` | 仅 `0.0.0.0` | 显式开启才使用；同网络内可达设备均可尝试连接，必须在可信网络下开启。 |

### 地址校验

`selected` 勾选 IP 必须为严格点分十进制 IPv4 字面量。以下一律拒绝：

- IPv6 字面量（`::1`、`fe80::1`、`2001:db8::1` 等）与带方括号的地址；
- 主机名 / DNS 解析；
- 未指定地址 `0.0.0.0`（仅 `all` 模式可作为绑定目标）；
- 链路本地 `169.254.0.0/16`、组播 `224.0.0.0/4`、广播 `255.255.255.255`。

`loopback` 只绑 `127.0.0.1`，`all` 只绑 `0.0.0.0`；SDK 不生成也不接受 IPv6 端点。

## 2. 强制 Bearer 鉴权

- 鉴权恒开启：`auth.enabled=false` 或 `allowAnonymous=true` 在启动配置阶段直接报错，不允许匿名。
- token 留空 / 空白时，SDK 自动生成 `egm_` + base64url(32B 随机，无 padding)。
- 无 token / token 不匹配返回 401；策略拒绝（Host / 路径 / Origin）返回 403。
- 状态 JSON、日志与提示词均不回显明文 token。
- `tokenTtlMs`（TTL 轮换）为预留字段，当前静态 token 不轮换。

## 3. Host / 路径 / Origin 策略

- **Host 白名单**：`loopback` / `selected` 模式由实际绑定 IP + `localhost` 推导，在**鉴权层之前**
  校验，拒绝坏 Host（防 DNS rebinding）。`all` 模式显式关闭 Host 白名单，仅靠强制 token + 可选
  Origin 白名单缓解。
- **路径白名单**：仅放行配置内路径（默认 MCP 端点路径）。
- **Origin 白名单**：空表示不校验；配置后只允许列表内 Origin。
- 层序（外 → 内）：访问策略（Host / 路径 / Origin）→ 鉴权 → 并发闸口 → 服务。未通过策略的请求
  不消耗鉴权与并发配额。

## 4. 绑定与端口

- 多地址绑定为同一整组：全部候选地址绑定到统一端口；任一地址失败即回滚已绑监听并返回错误。
- 端口 `0` 由系统分配空闲端口，实际端口 / 地址从状态快照回读，不假设等于配置值。
- 端口探测存在“先读空闲端口再释放、随后被抢占”的窄竞态窗口；直绑端口 `0` 可规避。
- 请求体大小上限由 rmcp 默认值决定（4 MiB），超限返回 413；该上限当前不可由 SDK 配置调整。

## 5. HTTP 与 stdio 接入要点

- HTTP：`Content-Type: application/json`；`Accept` 必须同时含 `application/json` 与
  `text/event-stream`（否则 406）；鉴权头 `Authorization: Bearer <token>`。
- 会话：`Mcp-Session-Id` 由服务端在 initialize 响应回传，后续请求携带。
- HTTP 响应为 `text/event-stream`（SSE）：首个事件可能是仅含空 `data:` 与 `id` / `retry` 的预热事件，客户端须按 SSE 聚合连续 `data:` 行、跳过空事件后再解析 JSON-RPC。
- stdio：响应可能并发乱序，客户端 MUST 按 JSON-RPC `id` 关联请求 / 响应。
- HTTP 请求不接受批量 JSON-RPC 数组。

## 6. 风险边界

- `all` 模式关闭 Host 白名单，暴露面最大；必须在可信网络下显式开启，并配合强制 token 与 Origin 白名单。
- SDK 不做网络隔离、不做 NAT / 端口转发；跨设备可达性依赖宿主所在网络环境。
- 0.4.0 尚未在真机验证三模式连通性，真机结果以实测为准。
