# 网络接入与访问控制（NETWORK-ACCESS）

> 适用版本 0.8.0。网络口径：纯 IPv4；只绑定一组勾选的具体 IPv4 地址（多选、去重保序，默认
> `["127.0.0.1"]`）；强制 Bearer 鉴权。本文只描述 SDK 对外可观察的行为与边界。

## 1. 地址列表绑定

0.8.0 只有一种网络模型：绑定一组具体 IPv4 地址，默认 `["127.0.0.1"]`。`0.0.0.0` 通配监听
及其旧模式概念已彻底移除。SDK 只提供「可选 IPv4 列表 + 保存前校验 / 绑定」；`127.0.0.1`
只是列表里的普通一项，与其它地址同构，无回环专用字段 / 开关 / 入口。

| 项 | 说明 |
| --- | --- |
| 绑定范围 | 仅 `bindAddresses` 列出的具体 IPv4 地址（多选、去重、保持顺序）。 |
| 回环叠加 | **不自动叠加 `127.0.0.1`**；`127.0.0.1` 是可选列表中的普通选项，只列它即仅本机可达。未列出的地址端口不开。 |
| 非法取值 | 空列表、`0.0.0.0`、IPv6、主机名、链路本地 / 组播 / 广播等非法项均报错；空列表保存必须失败。 |

- **Kotlin**：`EgmServer.Builder.bindAddresses: MutableList<String>`，默认
  `mutableListOf("127.0.0.1")`（仅是初始 / 未配置默认，不是清空后的回填值）；
  `EgmServer.bindAddresses: List<String>` 只读。列表必须非空且全为合法 IPv4 字面量，Builder 校验并去重；
  校验拒绝 `0.0.0.0`、IPv6、方括号、主机名、链路本地、组播、广播。`build()` / `start()` /
  `buildConfigJson()` 与内部 `validate()` 统一复用 `EgmNetworks.validateBindAddresses(...)`，
  `build()` 后改字段 `start()` 会再次校验，四处报错文案与行为一致。
- **Rust**：`NetworkConfig { addresses: Vec<String> }`，默认 `["127.0.0.1"]`；
  `EgmServerBuilder::bind_addresses(ips)` 多选、去重、保序，空列表 / 非法项在 `start_http` 前报错；
  `EgmServerBuilder::network(NetworkConfig)` 仍可用（只设 `addresses`）。
- **状态**：`status()` / `status_json()` 不再输出 `mode`；`addrs` 是实际绑定的具体 IPv4
  `ip:port` 列表，默认仅含 `127.0.0.1:<port>`，只列某局域网 IP 时仅含该 IP，绝不出现 `0.0.0.0`。

### 地址校验

列表中的地址必须为严格点分十进制 IPv4 字面量。以下一律拒绝：

- IPv6 字面量（`::1`、`fe80::1`、`2001:db8::1` 等）与带方括号的地址（`[::1]`）；
- 主机名 / DNS 解析（`localhost`、`example.com` 等）；
- 未指定地址 `0.0.0.0`（0.6.0 已移除通配监听；地址校验错误含 `0.0.0.0` 与 `0.6.0`，JSON 旧键迁移错误另含 `network.addresses` 提示）；
- 链路本地 `169.254.0.0/16`、组播 `224.0.0.0/4`、广播 `255.255.255.255`。

`127.0.0.1` 是合法且普通的可选 IPv4 选项；除它之外的 `127.0.0.0/8` 本机回环地址也可作为
普通 IPv4 字面量参与选择（实际绑定取决于本机是否可用）。SDK 不生成也不接受 IPv6 端点。

### 地址选择列表（Kotlin `EgmNetworks`）

- `EgmNetworks.list(): List<EgmNetworkInterface>` 是唯一 IPv4 地址枚举入口，返回按网卡分组
  的可选 IPv4 地址；包含本机 `127.0.0.1` 选项（系统未枚举到回环接口时也会补齐），全局按地址
  去重、不重复；枚举异常时至少返回含 `127.0.0.1` 的安全列表。
- `EgmNetworks.validateIpLiteral(raw)` 保留严格 IPv4 字面量校验与规范化；错误消息字段名为
  `builder.bindAddresses`（如“builder.bindAddresses 不允许未指定地址（0.0.0.0）”）。
- `EgmNetworks.validateBindAddresses(raw: List<String>): List<String>` 供宿主在保存配置前校验：
  逐项调用 `validateIpLiteral`，返回规范化 IPv4 列表（去重、保序）；空列表抛 `EgmException`，
  文案与 Builder 一致：`builder.bindAddresses 不能为空：至少需要一个具体 IPv4 地址，实际 [...]`；
  非法项透传 `validateIpLiteral` 的明确错误。SDK 不提供 UI、保存按钮或弹窗。
- 不再提供 `loopback()` / `allAddresses()` 独立入口，避免重复概念；宿主展平 `list()` 即可得到
  全部可选地址，并自行实现全选 / 清空等列表操作；SDK 不提供 UI，也不提供单独的 `127.0.0.1`
  回环开关或专用 API。

**宿主接入契约（SDK 不提供 UI）**：

- 单一多选 IPv4 列表；`127.0.0.1` 只是普通一项，无回环专用字段 / 开关 / 入口 / 标记。
- 默认 `["127.0.0.1"]` 仅是初始 / 未配置默认，不是清空后的回填值；清空 = 0 项（真正的空列表），
  不得伪清空或自动补回 `127.0.0.1`；空列表保存必须失败（`validateBindAddresses` / `build()` /
  `start()` 报错并阻止保存 / 重启）。
- 宿主应提供保存按钮（未保存不生效）与空选保存错误弹窗；全选 / 清空是宿主对同一列表的操作。
  SDK 只提供 `EgmNetworks.list()` + `validateBindAddresses(...)` 做选择与保存前校验，
  不提供任何 UI / 保存按钮 / 弹窗。

### 配置 JSON 与迁移规则

唯一网络配置为 `network.addresses`（具体 IPv4 字符串数组，camelCase 键）：

- `{"network":{"addresses":["127.0.0.1","192.168.1.5"]}}`：显式列表；数组必须非空且元素为
  合法 IPv4，解析时规范化、去重并保持顺序。
- `{"network":{}}`（提供 `network` 但省略 `addresses`）：沿用安全默认 `["127.0.0.1"]`。
- `{"network":{"addresses":[]}}`：报错（空列表非法）；含 `0.0.0.0` 或其他非法项同样报错。
- 旧 `network.mode`（含 `selected` / `all` / `loopback`）与旧 `network.selectedIps`：
  **明确报 0.6.0 迁移错误**，错误信息含 `0.6.0` 与 `network.addresses` 迁移提示，不再生效。
- 未配置 `network` 时保留旧 `bind.address` 兼容推导：
  `""` / `127.0.0.1` / `localhost` → `["127.0.0.1"]`；`0.0.0.0` → 明确迁移报错
  （含 `0.0.0.0` 与 `0.6.0`）；其他具体 IPv4 → `[该地址]`；非法地址（如 IPv6 / 主机名）报错。

## 2. 强制 Bearer 鉴权

- 鉴权恒开启：`auth.enabled=false` 或 `allowAnonymous=true` 在启动配置阶段直接报错，不允许匿名。
- token 留空 / 空白时，SDK 自动生成 `egm_` + base64url(32B 随机，无 padding)；随机源优先 OS `getrandom`，其次 `/dev/urandom`，全部不可用时 fail-closed panic（不使用时间戳等可预测兜底）。
- Bearer 认证方案大小写不敏感（RFC 9110 / 6750），允许方案与 token 间多个空格 / 制表符。
- 无 token / token 不匹配返回 401；策略拒绝（Host / 路径 / Origin）返回 403。
- 状态 JSON、日志不回显明文 token；`EgmClientPrompt` 接入提示词按用户主动复制用途包含 token。
- `tokenTtlMs`（TTL 轮换）为预留字段，当前静态 token 不轮换。
- `session.maxConcurrent` 并发闸口：许可绑定到响应体生命周期，覆盖工具真实执行期（SSE 流关闭 / 连接断开才释放）；超限返回 503 `UNAVAILABLE`（`max_concurrent_reached`）。`status` 的 `concurrentRequests` 为真实在途计数，`maxConcurrent` 为上限。

## 3. Host / 路径 / Origin 策略

- **Host 白名单**：始终只由实际绑定的具体 IP 推导 Host 白名单；仅当绑定地址包含
  `127.0.0.1` 时额外允许 `localhost` 别名。只列其他地址（例如仅 `192.168.1.5` 或仅
  `127.0.0.2`）时不会隐式放行未绑定地址的 Host。Host 校验在**鉴权层之前**执行，拒绝坏 Host
  （防 DNS rebinding）。0.6.0 不存在关闭 Host 白名单的特例。
- **Origin 白名单**：空表示不校验；配置后只允许列表内 Origin。SDK 不新增 Origin 白名单 UI/API。
- **路径白名单**：仅放行配置内路径（默认 MCP 端点路径）。
- 层序（外 → 内）：访问策略（Host / 路径 / Origin）→ 鉴权 → 并发闸口 → 服务。未通过策略的请求
  不消耗鉴权与并发配额。

## 4. 绑定与端口

- 多地址绑定为同一整组：`bindAddresses` 列出的全部地址绑定到统一端口；任一地址失败即回滚
  已绑监听并返回含 `ip:port` 的错误。空列表在配置校验 / 启动前报错。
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
- 宿主可用 `EgmClientPrompt.build(server)`（或纯函数 `build(addrs, port, path, token)`）生成
  极简接入提示词：固定头 + 端点 + 单独一行 `端口：<port>` + Authorization；端点严格按实际
  `status().addrs` 去重保序输出，`0.0.0.0` 条目被防御性过滤、绝不出现，端口行全局只出现一次且
  端点 URL 保留端口；不做占位替换、不附加模式 / 可达性 / 路径 / 请求头 / 协议说明。

## 6. 风险边界

- 只在可信网络下列出局域网 / VPN 等具体 IPv4；未列出的地址端口不开。Host 白名单始终由实际绑定
  IP 推导，配合强制 token 与可选 Origin 白名单缓解跨设备访问风险。
- SDK 不做网络隔离、不做 NAT / 端口转发；跨设备可达性依赖宿主所在网络环境。
- 真机连通与强制 token 真机链路以实测为准。