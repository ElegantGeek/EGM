# 网络接入与访问控制（NETWORK-ACCESS）

> 适用版本 0.5.3。网络口径：纯 IPv4；只保留 `Selected` / `All` 两种模式；强制 Bearer 鉴权。
> 本文只描述 SDK 对外可观察的行为与边界。

## 1. 网络两模式

两种模式互斥，默认 `Selected(["127.0.0.1"])`。SDK 不再提供独立回环模式或其它模式。

| 模式 | 绑定范围 | 说明 |
| --- | --- | --- |
| `selected` | 仅勾选的 IPv4 地址（去重） | **不自动叠加 `127.0.0.1`**；只监听勾选地址。`127.0.0.1` 是可选地址列表中的普通选项，只选它即仅本机可达。空列表或非法 IP 报错。 |
| `all` | 仅 `0.0.0.0` | 忽略并清空勾选列表；显式开启才使用。同网络内可达设备均可尝试连接，必须在可信网络下开启。 |

- **Kotlin**：`EgmNetworkMode.Selected(ips)` / `EgmNetworkMode.All`；`EgmServer.Builder.networkMode`
  默认为 `Selected(listOf("127.0.0.1"))`。`Selected` 的 `ips` 必须非空且全为合法 IPv4 字面量，
  Builder 校验并去重；`All` 没有勾选列表字段，宿主可隐藏地址选择列表（SDK 不提供 UI）。
- **Rust**：`NetworkMode::Selected` / `NetworkMode::All`；`NetworkConfig::default()` 为
  `Selected` + `["127.0.0.1"]`。`Selected` 只绑定 `selected_ips`（校验、去重，不追加回环）；
  `All` 只绑定 `0.0.0.0`，忽略并清空 `selected_ips`。
- **状态**：`status()` / `status_json()` 的 `mode` 只上报 `selected` 或 `all`；`addrs` 是实际
  绑定的纯 IPv4 `ip:port` 列表。默认模式仅含 `127.0.0.1:<port>`；只勾选某局域网 IP 时仅含
  该 IP；`all` 模式仅含 `0.0.0.0:<port>`。

### 地址校验

`Selected` 勾选 IP 必须为严格点分十进制 IPv4 字面量。以下一律拒绝：

- IPv6 字面量（`::1`、`fe80::1`、`2001:db8::1` 等）与带方括号的地址；
- 主机名 / DNS 解析；
- 未指定地址 `0.0.0.0`（仅 `all` 模式可作为绑定目标）；
- 链路本地 `169.254.0.0/16`、组播 `224.0.0.0/4`、广播 `255.255.255.255`。

`127.0.0.1` 是合法且普通的可选 IPv4 选项；除它之外的 `127.0.0.0/8` 本机回环地址也可作为
普通 IPv4 字面量参与选择（实际绑定取决于本机是否可用）。SDK 不生成也不接受 IPv6 端点。

### 地址选择列表（Kotlin `EgmNetworks`）

- `EgmNetworks.list(): List<EgmNetworkInterface>` 是唯一 IPv4 地址枚举入口，返回按网卡分组
  的可选 IPv4 地址；包含本机 `127.0.0.1` 选项（系统未枚举到回环接口时也会补齐），全局按地址
  去重、不重复；枚举异常时至少返回含 `127.0.0.1` 的安全列表。
- `EgmNetworks.validateIpLiteral(raw)` 保留严格 IPv4 字面量校验与规范化。
- 不再提供 `loopback()` / `allAddresses()` 独立入口，避免重复概念；宿主展平 `list()` 即可得到
  全部可选地址。

### 配置 JSON 与迁移规则

`network.mode` 只接受 `selected` / `all`：

- `{"network":{"mode":"selected","selectedIps":["127.0.0.1"]}}`：显式勾选；数组必须非空且元素
  为合法 IPv4，解析时规范化并去重。
- `{"network":{"mode":"selected"}}`（省略 `selectedIps`）：沿用默认 `["127.0.0.1"]`。
- `{"network":{"mode":"selected","selectedIps":[]}}`：报错（空列表非法）。
- `{"network":{"mode":"all"}}` 或 `all` 同时带 `selectedIps`：忽略并清空选择列表，仅绑定 `0.0.0.0`。
- `{"network":{"mode":"loopback"}}`（0.4.0 及更早写法）：**明确报错并给出迁移提示**，提示改用
  `network.mode="selected"` + `network.selectedIps=["127.0.0.1"]`，或省略 `network` 使用默认值。
  0.5.0 起不再接受 `loopback` 作为模式名。
- 未配置 `network` 时保留旧 `bind.address` 兼容推导：
  `127.0.0.1` / `localhost` → `selected["127.0.0.1"]`；`0.0.0.0` → `all`；
  其他具体 IPv4 → `selected[该地址]`；非法地址（如 IPv6 / 主机名）报错。

## 2. 强制 Bearer 鉴权

- 鉴权恒开启：`auth.enabled=false` 或 `allowAnonymous=true` 在启动配置阶段直接报错，不允许匿名。
- token 留空 / 空白时，SDK 自动生成 `egm_` + base64url(32B 随机，无 padding)；随机源优先 OS `getrandom`，其次 `/dev/urandom`，全部不可用时 fail-closed panic（不使用时间戳等可预测兜底）。
- Bearer 认证方案大小写不敏感（RFC 9110 / 6750），允许方案与 token 间多个空格 / 制表符。
- 无 token / token 不匹配返回 401；策略拒绝（Host / 路径 / Origin）返回 403。
- 状态 JSON、日志不回显明文 token；`EgmClientPrompt` 接入提示词按用户主动复制用途包含 token。
- `tokenTtlMs`（TTL 轮换）为预留字段，当前静态 token 不轮换。
- `session.maxConcurrent` 并发闸口：许可绑定到响应体生命周期，覆盖工具真实执行期（SSE 流关闭 / 连接断开才释放）；超限返回 503 `UNAVAILABLE`（`max_concurrent_reached`）。`status` 的 `concurrentRequests` 为真实在途计数，`maxConcurrent` 为上限。

## 3. Host / 路径 / Origin 策略

- **Host 白名单**：`selected` 模式只由实际绑定 IP 推导 Host 白名单；仅当绑定地址包含
  `127.0.0.1` 时额外允许 `localhost` 别名。只勾选其他地址（例如仅 `192.168.1.5` 或仅
  `127.0.0.2`）时不会隐式放行未绑定地址的 Host。Host 校验在**鉴权层之前**执行，拒绝坏 Host
  （防 DNS rebinding）。
- **`all` 模式**：显式关闭 Host 白名单，仅靠强制 token + 可选 Origin 白名单缓解；风险提示由
  宿主界面 / 文档承担（SDK 不提供 UI）。
- **路径白名单**：仅放行配置内路径（默认 MCP 端点路径）。
- **Origin 白名单**：空表示不校验；配置后只允许列表内 Origin。SDK 不新增 Origin 白名单 UI/API。
- 层序（外 → 内）：访问策略（Host / 路径 / Origin）→ 鉴权 → 并发闸口 → 服务。未通过策略的请求
  不消耗鉴权与并发配额。

## 4. 绑定与端口

- 多地址绑定为同一整组：`Selected` 的全部勾选地址绑定到统一端口；任一地址失败即回滚已绑监听
  并返回含 `ip:port` 的错误。空列表在配置校验 / 启动前报错。
- `All` 只创建一个 `0.0.0.0` 监听器，覆盖所有 IPv4 网卡（含回环）。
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
- 宿主可用 `EgmClientPrompt.build(server)`（或纯函数重载）生成极简接入提示词：固定头 + 端点 +
  单独一行 `端口：<port>` + Authorization；端点严格按实际 `status().addrs` 去重保序输出
  （`Selected` 只出现勾选 IP，`All` 原样出现 `0.0.0.0`），端口行全局只出现一次且端点 URL 保留
  端口；不做占位替换、不附加模式 / 可达性 / 路径 / 请求头 / 协议说明。

## 6. 风险边界

- `all` 模式关闭 Host 白名单，暴露面最大；必须在可信网络下显式开启，并配合强制 token 与 Origin 白名单。
- SDK 不做网络隔离、不做 NAT / 端口转发；跨设备可达性依赖宿主所在网络环境。
- 0.5.3 尚未在真机验证两模式连通性，真机结果以实测为准。