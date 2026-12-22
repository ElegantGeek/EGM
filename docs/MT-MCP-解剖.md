# MT-MCP 解剖：MT 管理器内置 APK MCP（2.26.12 / MCP 0.2.0）逆向分析

> 用途：作为 EGM（Elegant Geek MCP，Rust 内核 rmcp 3.x + Kotlin AAR + JNI，仅 server 侧）SDK 的设计参考。
> 分析对象：MT 管理器 2.26.12（versionCode 26120347，APK 39,781,935 字节），内置 MCP 服务端 `MT MCP 0.2.0`。
> 证据目录：`EGM/docs/evidence/mt-mcp/`（APK、摘出的关键源码、实测请求/响应、清单）。

## 0. 结论先行（TL;DR）

1. **形态**：MCP 服务跑在一个**独立前台服务（FGS）**里，内嵌一个 **NanoHTTPD fork 的纯 Java ServerSocket HTTP 栈**（无 Netty / Ktor / OkHttp server / 框架），单端点 `POST /mcp`，文件传输走 `/mcp/files/<ticket>`；**无 SSE、无 Streamable HTTP 流式、无会话 ID**，协议上是**无状态 JSON-RPC 2.0** 单次请求/响应。
2. **鉴权**：HTTP `Authorization: Bearer mtmcp_<id>_<secret>`；secret 为 32 字节随机数的 43 字符 base64url，落盘只存 **SHA-256 摘要**；凭据存 `<noBackupFilesDir>/apk-mcp-credentials.json`，上限 32 个；校验失败返回 `401 Unauthorized` + `WWW-Authenticate: Bearer realm="MT MCP"`。
3. **工具组织**：89 个 `mt_*` 工具，每个工具一个 `AbstractC18849` 子类（64 个类，部分泛型 handler 覆盖一族 CRUD），handler 自报 name/title/description/annotations/inputSchema/outputSchema；参数校验由 schema + 约束列表在调用前完成，错误聚合成 `issues[]` 一次返回。
4. **协议增强（EGM 最值得抄的部分）**：
   - **nextActions**：`[{tool, purpose: "continue"|"retry"|"restart", description, arguments}]`，翻页/重试/重启查询的自描述下一步；
   - **分页**：`data.pagination.{hasMore, cursor}`，cursor 为不透明串（文件列表游标是 base64(JSON)），翻页参数必须保持不变；
   - **乐观锁 targetVersion**：读/查返回不透明版本号，写操作带回；版本陈旧 → `TARGET_VERSION_MISMATCH`，诊断里回带 `currentTargetVersion`；
   - **错误信封**：`{ok, data, error:{code, message, severity, recoverable, retrySameArguments, issues[], issuesTruncated, diagnostics}, nextActions}`，`issues[].path` 为 JSON Pointer，issue code 枚举 `missing/unknown_field/duplicate_field/type/enum/range/format/conflict`；
   - **诊断回写**：编辑类失败回带 `workspaceId/editSessionId/locator/currentTargetVersion/conflictingEditIndex/failedEditIndex/failures[]`，以及 `diagnostics.changed` 标记失败后状态是否已知。
5. **工作区/会话**：`workspaceId`（APK 临时/持久工作区）+ `editSessionId`（编辑会话叠加层）；**源 APK 在 `mt_apk_build` 之前保持不动**，所有改动先落在会话叠加层；build 才产出输出 APK。
6. **线程/IO**：监听线程 + **每连接一个守护线程**（无连接池、无队列）；连接注册表随服务停止统一关闭；大响应（tools/list 845,283 字节）**整包一次性 JSON 返回**，不分流；MCP 协议/鉴权/校验**纯 JVM**，原生 so 只服务 ELF 反汇编（libmt-radare2）与加壳保护（libmtprotect）。
7. **对 EGM 的一句话建议**：**错误信封 / nextActions / 分页游标 / targetVersion 乐观锁 / 审计工单注册表**直接吸收；**线程-per-连接、0.0.0.0 通配绑定、工具类爆炸、全量大响应**作为反模式避开。

### 关键实测数字（2026-12-20，OnePlus PJZ110 / Android 17）

| 项 | 实测值 |
| --- | --- |
| 工具总数 | 89（device 1 / apk 49 / file 26 / zip 7 / codec 1 / crypto 5） |
| tools/list 响应 | 845,283 字节，单次 JSON-RPC 响应，无 cursor/hasMore |
| initialize | 200，`serverInfo:{name:"MT MCP", version:"0.2.0"}`，`capabilities:{tools:{}}`，无 `Mcp-Session-Id` |
| 并发 | 5 路并行 `mt_device_get_info` 全部 200，单路约 150ms |
| 鉴权 | 无 token / 错 token 均 401，body `Unauthorized` |
| 通知 | `notifications/initialized` → 202 空 body |
| 批量 | 数组请求 → 数组响应；通知条目不出现在响应里 |

---

## 1. 样本、方法与可信度标注

### 1.1 样本

| 项 | 值 |
| --- | --- |
| APK 直链 | `https://pan.mt2.cn/apk/26120347`（302 至小米应用商店 CDN） |
| 本地样本 | `evidence/mt-mcp/mt2.26.12.apk` |
| 包名 | `bin.mt.plus` |
| 版本 | 2.26.12 / versionCode 26120347 |
| dex | classes.dex ~9.9MB、classes2.dex ~9.6MB、classes3.dex ~8.8MB、classes4.dex ~10MB；另有加密加载的 `runtime_dex` / `compile_dex` / `killer_dex`（assets，运行期解密） |

### 1.2 工具链

- JDK 11（`/usr/bin/java`），jadx 1.4.7（解压即用；1.5.x 启动脚本依赖 JDK 17 标志）；
- 反编译全量产物未保留（168MB），仅摘出 MCP 相关 95 个关键类到 `evidence/mt-mcp/jadx-mcp-src/l/`；
- 实测经 EasyTier no_tun 端口转发：VM `http://127.0.0.1:18888/mcp` → 手机 `10.144.144.20:8787`；手机页面显示的 `127.0.0.1:8787` 是手机本机回环地址。

### 1.3 可信度标注规则

- **【实测】**：本次对活服务发出请求并观测到响应（证据见 `live/NN-*`）；
- **【静态·已证实】**：APK 内代码/字符串/清单直接支持，摘出源码可查；
- **【推测】**：静态方法体被混淆/裁剪或间接引用，依据邻近代码与协议惯例推断；
- **未实测**：因手机息屏被 ColorOS `OplusHansManager` 冻结进程、服务停止而未能复测的用例，单列于 §10。

> 类名说明：MT 对自有类做 Unicode 混淆，jadx 以 `C#####` / `ServiceC#####` 重命名；下文 `C#####` 均可在 `jadx-mcp-src/l/` 下按文件名查到。混淆后的原始类名（如 `l.ۢۘ᩻`）在源码头注释 `renamed from` 中保留。

---

## 2. 入口与传输

### 2.1 入口组件：独立前台服务

**【静态·已证实】** MCP 服务由清单声明的一个专用 FGS 承载：

- 清单：`AndroidManifest.xml`（摘出 `manifest-tree.txt` 第 852 行），service 类 `l.ۢۘ᩻`，`foregroundServiceType=0x10`（connectedDevice），meta-data `specialUse` 名 `McpServer`；
- 源码：`jadx-mcp-src/l/ServiceC9512.java`（对应清单服务）。同屏另两个 FGS：`WebManager`（文件远程管理）、`FTPServer`，三者各自独立。

服务生命周期关键证据（`ServiceC9512.java`）：

| 环节 | 代码证据 |
| --- | --- |
| 启动 | `onStartCommand`：非 `ACTION_STOP` 时构造 `C7485(port)`，存入 `volatile C7485 f32423`，广播 `bin.mt.mcp.ACTION_STARTED` |
| 停止 | `ACTION_STOP` → `stopSelf()`；`onDestroy` 广播 `ACTION_STOPPED`，释放 WakeLock / WifiLock，关闭调度器 |
| 保活 | `PowerManager.WakeLock` level 1（`PARTIAL_WAKE_LOCK`）；`WifiLock` mode 3（`WIFI_MODE_FULL_HIGH_PERF`），tag 均含 `Mcp` |
| 健康巡检 | `RunnableC15762` 由 `ScheduledExecutorService` 按 `CONNECTION_POOL_BUSY_MILLIS` 周期复检服务存活 |
| 悬浮窗 | `C19780`，tag `"mcp"`；`ACTION_REFRESH_FLOAT_WINDOW` 刷新；`ACTION_FAILED_TO_START` 上报启动失败 |
| 通知渠道 | `"MT_APK_MCP"`；通知文案由 `C14698.m23149(port)` / `m23147(port, "127.0.0.1")` 生成 |

**【静态·已证实】** 服务动作广播常量（dex 字符串）：
`bin.mt.mcp.ACTION_STARTED / STOPPED / STOP / REFRESH_FLOAT_WINDOW / FAILED_TO_START`。

### 2.2 HTTP 栈：NanoHTTPD fork，纯 Java ServerSocket

**【静态·已证实】** 服务对象链：`C7485 extends C11793 extends AbstractC7913`。

- `AbstractC7913.java`（HTTP 基座）：
  - `new ServerSocket()` + `setReuseAddress(true)`；
  - 监听线程 `new Thread(RunnableC22278)`，`setDaemon(true)`，**线程名 `"NanoHttpd Main Listener"`**；
  - 连接分发 `f26990.mo1835(socket)`，默认实现 `C15812`：**每条连接 new 一个守护线程**（`RunnableC8631`），连接列表 `f53855` 跟踪，`mo1836()` 停止时全部关闭；
  - 无 Netty / Ktor / NanoHTTPD 官方库 / OkHttp server 依赖（dex 内未检出对应包名）。
- 监听绑定：`RunnableC22278` 内 `new InetSocketAddress(f26988, f26987)`；`C11793` 构造器以 `super(null, port)` 传入，host 为 `null` → **绑定通配地址 0.0.0.0（所有网卡）**，仅靠应用层 Origin/回环校验限制跨网访问（见 §2.5）。
- 端口：默认 **8787**，取自共享偏好 `amp`（`C15257.f52083`，`C9251.m16168` 校验合法性）；`amfw` 偏好控制悬浮窗。

**【实测】** 手机侧监听端口 8787；VM 经转发访问 18888。服务停止后 8787 不再 LISTEN（进程被冻结后连接 reset/超时）。

### 2.3 端点与路由

**【静态·已证实】** `C7485.java`：

| 路由 | 用途 |
| --- | --- |
| `POST /mcp`（`C11793.f40444 = "/mcp"`） | MCP JSON-RPC 主端点 |
| `POST /mcp/files/<ticket>` 前缀（`f67305.startsWith("/mcp/files/")`） | 上传工单 |
| `GET /mcp/files/<ticket>` | 下载工单（`C14455.m22709`，`Content-Disposition: attachment; filename="download"; filename*=UTF-8''...`） |
| 其他方法 | `405 METHOD_NOT_ALLOWED`，`"Only POST <path> is supported"`（`C7485` 第 169–173 行） |

**【静态·已证实】** 上传/下载工单：`C13737` 工单注册表，`C18765` 工单记录（id 等），`C14455` 上传/下载编排；下载流从 `C13737.f46226.f35378` 取 `InputStream`。

### 2.4 JSON-RPC 处理流程

**【静态·已证实】** `C11793.java`（JSON-RPC 骨架）：

1. **请求判定**：`jsonrpc == "2.0"`；有 `id` 为请求，仅 `method` 为通知（`notifications/*`）。
2. **批量**：body 为数组即批量；`initialize` 不允许出现在批量里（"Initialize requests must not be batched"）；批量响应预算 **4,194,304 字节**，触顶后后续请求不执行（`-32000`，"Batch response budget reached; this request was not executed."）；**仅协议版本 `2025-03-26` 允许批量**，其余接受版本拒绝（`-32600`，"Batch requests are not supported"，`m19587`）；响应批量内不允许再嵌请求/通知（"JSON-RPC response batches cannot contain requests or notifications"）。
3. **协议版本**：请求头 `mcp-protocol-version`；接受集合 **`2025-03-26` / `2025-06-18` / `2025-11-25`**（`C7253` hashSet）；缺省按 `2025-03-26`；协商失败回退 `2025-11-25`（`C6047.m11957`）。
4. **方法路由**：`C6047.m11960(jsonrpc)` → 返回 `C17538{InterfaceC9349 handler, JSONValue result}`；`initialize` 走 `m11959`，`tools/call` 走 `m11958`。
5. **解析限制**：请求体上限 **8 MiB**；JSON 解析上限：数组项 64、JSON 值 65536、嵌套深度 64、数字长度 128 字符。

**【实测】** 已跑通的方法：`initialize`、`ping`、`tools/list`、`tools/call`、`notifications/initialized`。

| 实测用例 | 证据 | 结果 |
| --- | --- | --- |
| `notifications/initialized`（无 id） | `live/03-notifications-initialized.*` | **HTTP 202**，空 body |
| `ping` | `live/04-ping.*` | 200，`result:{}` |
| 未知方法 `foo/bar` | `live/11-unknown-method.*` | 200，JSON-RPC `error.code=-32601`，`"Method not found"` |
| 批量 [请求 + 通知] | `live/15-batch.*` | 200，数组响应仅含带 id 的请求结果，通知条目被省略 |

**【静态·已证实】** 未检出 `notifications/cancelled`、`progress/progressToken`、`logging/setLevel`、`resources/*`、`prompts/*`、`completion/*` 的实现；MT MCP 只实现 tools 一侧。

**【推测】** 方法路由表（`C6047.m11960`）方法体在 jadx 中被裁剪为 native 标记，具体 `case` 分支未逐行还原；方法集合以实测为准。

### 2.5 Origin 与 Accept 校验

**【静态·已证实】** `C7485.java`：

- `m19588(request)`：Origin 校验。带 `Origin` 头时，仅当 scheme 为 http/https、**端口等于绑定端口**、host 命中 `C14698.m23142` 回环/允许名单才放行；否则 403 `"Origin is not allowed"`。**无 Origin 头视为本地客户端放行**（curl/本机调用场景）。
- `Accept` 头必须允许 `application/json`（"Accept must allow application/json"），否则 400。

### 2.6 无状态 / 无会话

**【实测】** `initialize` 响应头（`live/01-initialize.response.headers`）**无 `Mcp-Session-Id`**；`tools/list`、`tools/call` 均不依赖前置 `initialized`；服务端不保存连接会话。调用上下文（当前工单/工具索引）走 `ThreadLocal`（`C22906.f77941`）与请求上下文 `C5329`，不跨请求保留。

---

## 3. 鉴权

### 3.1 凭据模型与落盘

**【静态·已证实】** 鉴权器 `C4632`（`InterfaceC18257` 实现），凭据聚合 `C5350`，单条凭据 `C23307`，持久化 `C21153`（JSON v2）。

存储文件：**`<noBackupFilesDir>/apk-mcp-credentials.json`**。

JSON v2 结构（`C21153`）：

```json
{
  "version": "2",
  "credentials": [
    {
      "credentialId": "<16 字符 base64url>",
      "clientName": "<≤64 字符客户端名>",
      "digest": "<64 位十六进制，SHA-256(解码后的 secret 字节)>",
      "token": "mtmcp_<id>_<secret>",
      "createdAt": "<epoch ms>",
      "lastUsedAt": "<epoch ms>",
      "lastIp": "<≤128 字符>"
    }
  ]
}
```

- 凭据上限 **32** 个（`C15722.run`：`"MCP credential limit reached"`）。
- v1 旧格式无 `token` 字段，迁移时补建。

### 3.2 Token 生成

**【静态·已证实】** `C15722.java`（新建凭据回调）：

```
id     = Base64url(12 字节 SecureRandom)  → 16 字符，去重后生成
secret = Base64url(32 字节 SecureRandom)  → 43 字符
token  = "mtmcp_" + id + "_" + secret
digest = SHA-256( Base64url.decode(secret) )   // 不落明文 secret
```

- `clientName` ≤ 64 码点，禁止控制字符；
- 摘要用 `MessageDigest.isEqual` **常量时间比较**（`C4632.m9555`）。

### 3.3 校验与 401 响应

**【静态·已证实】** `C4632.mo9557(request)` 返回 `C0788`：`f2991` 为预构建拒绝响应（null 表示放行），`f2992` 为主体标识，`f2993` 为过期时间。

**【实测】** 鉴权失败响应（`live/12-no-token.*`、`live/13-bad-token.*`）：

```
HTTP/1.1 401
Content-Type: text/plain
WWW-Authenticate: Bearer realm="MT MCP"
connection: close

Unauthorized
```

- 无 Authorization 头与错 token **同为 401**，body 固定 `Unauthorized`（12 字节）；
- 连接关闭（`connection: close`），不做连接复用。

### 3.4 页面地址与 token 来源

**【静态·已证实】** 展示地址 `http://127.0.0.1:<port>/mcp`（`C14698.m23147(port, "127.0.0.1")`）；token 由 `C4632.m9556/m9554` 从凭据库读出，UI 侧复制（`C15722` 绑定 `C2794` 容器）。**【推测】** 地址中的回环地址仅为展示口径，实际监听仍绑 0.0.0.0（§2.2）。

---

## 4. 工具注册与 Schema

### 4.1 工具规模与分组

**【实测】** `live/02-tools-list.response.json`，共 **89** 个工具，按命名前缀分组：

| 分组 | 数量 | 前缀 | 代表工具 |
| --- | --- | --- | --- |
| device | 1 | `mt_device_` | `mt_device_get_info` |
| apk | 49 | `mt_apk_` | workspace/session/dex/resource/native/字节文本编辑/build/install |
| file | 26 | `mt_file_` | 列目录/读读写/搜索/替换/复制移动/删除/传输工单 |
| zip | 7 | `mt_zip_` | list/read/test/extract/create/update |
| codec | 1 | `mt_codec_` | `mt_codec_convert` |
| crypto | 5 | `mt_crypto_` | digest/hmac/aes-encrypt/aes-decrypt/generate-random |

### 4.2 Handler 抽象（工具契约）

**【静态·已证实】** 基类 `AbstractC18849.java`，每个工具一个子类（`grep "extends AbstractC18849"` 得 64 个类；同族 CRUD 由泛型 handler 参数化覆盖）。

| 方法 | 职责 |
| --- | --- |
| `mo610()` | 工具名（`mt_xxx`） |
| `mo618()` | 标题（title，如 "Stat Local File"） |
| `mo613()` | 描述（description，含用法/约束/下一步指引） |
| `mo614()` | annotations，如 `{"readOnlyHint": true}` |
| `mo611()` | inputSchema（JSON Schema 对象） |
| `mo619()` | outputSchema（JSON Schema 对象） |
| `mo612()` | 必填/约束集合 `C12132` |
| `mo616(args)` / `mo14692(args, toolIndex)` | 执行，返回 `C1611` 结果 |
| `mo615(error)` | 业务错误 → JSON（默认 `C2329.m5278`） |
| `mo9707()` | 前置准备钩子（默认空） |

**实例**：`C21913.java` = `mt_apk_native_list_items`；`mo614()` 返回 `readOnlyHint:true`；`mo619()` 经 `C23286.m33526` 组装输出 schema，nextActions 动作种类 `continue/retry/restart`。

### 4.3 Schema 构造约定

**【静态·已证实】** schema 助手 `C23286.java`：

- `m33523(objectProps, description)`：`{type:"object", additionalProperties:false, description, properties, required:[...所有 properties 名]}`；
- `m33516(prop)`：把字段类型包成 `["object","null"]`（可空对象）；
- `m33526(desc, dataProps, errorSchema, nextActionsSchema)`：输出 schema 骨架 `{ok:boolean, data, error, nextActions}`；
- `m33518(...)`：错误对象 schema（见 §5.4）；
- 类型辅助 `m33517(type, desc)`、`m33520(type, desc)`（可空）、`m33519(desc)`（字符串数组）。

**【实测】** 工具对象外形（`live/02`）：

```json
{
  "name": "mt_file_stat",
  "title": "Stat Local File",
  "description": "Stat local file...",
  "annotations": {"readOnlyHint": true},
  "inputSchema": {
    "type": "object", "additionalProperties": false,
    "description": "Arguments for mt_file_stat.",
    "properties": {"path": {"type": "string", "description": "..."}},
    "required": ["path"]
  },
  "outputSchema": {
    "type": "object", "additionalProperties": false,
    "description": "Result for mt_file_stat.",
    "properties": {"ok": {"type":"boolean"}, "data": {"type":["object","null"], ...}, ...}
  }
}
```

### 4.4 参数校验与必填表达

**【静态·已证实】** 校验器 `C6386.java`：

- 持有 schema JSON（`f22308`）与约束列表 `C12132`（`f22307`，元素 `C18596`：必填字段集 `f63053`、issue code `f63054`、校验器 `f63055`）；
- `m12364(args)`：遍历约束，缺失/非法累积到 issue 收集器 `C4970`；参数错误抛 `C12385("INVALID_ARGUMENT", ...)`，带 `issues` / `issuesTruncated`；
- 校验在**工具执行前**完成，一次回带全部字段问题。

**【实测】** 必填缺失（`live/10-call-missing-arg.*`，`mt_file_stat` 不传 `path`）：

```json
{
  "ok": false, "data": null,
  "error": {
    "code": "INVALID_ARGUMENT",
    "message": "Correct the reported issues and retry. Additional issues may become apparent after correction.",
    "severity": "warning", "recoverable": true, "retrySameArguments": false,
    "issues": [{"path": "/path", "code": "missing", "message": "Required field."}],
    "issuesTruncated": false, "diagnostics": null
  },
  "nextActions": []
}
```

**【实测】** 多字段缺失（`live/08`、`live/07`）：issues 按字段逐个列出，如 `/query`、`/appType`、`/limit`、`/cursor`；issue code 来自枚举 `missing / unknown_field / duplicate_field / type / enum / range / format / conflict`（`C23286.m33518` 描述）。

### 4.5 注册表与查找

**【静态·已证实】** 注册表 `C5202.java`：

- `f18371`：调用工单注册表 `C22906`；`f18373`：工具索引；
- `m10481(toolIndex, toolName)`：按名查找工具描述符 `C23159`；找不到 → `INVALID_ARGUMENT`/"Unknown tool"；
- `m10479(...)`：构造调用上下文；
- 描述符 `C23159` 包装 handler `AbstractC18849` + 校验器 `C6386`。

**【静态·已证实】** 调用分派 `C10357.java`（148KB，大方法被裁剪）：`m17568(args, context, toolName)` 是 tools/call 的最终分发；`m17571(...)` 判定副作用/通知。`C11603.java`（111KB）集中存放参数名数组与枚举值数组。

**【推测】** 89 个工具的注册列表构造点在 `C5202` 构造链路中，jadx 未能还原具体装配语句；注册模型为「handler 实例 + 描述符」进索引表，按名查找。

---

## 5. 协议增强设计（EGM 中间件重点吸收）

### 5.1 nextActions（自描述下一步）

**【静态·已证实】** 动作项结构（`C23286.m33524` / `C4963.m10062`）：

```json
{
  "tool": "mt_file_list",
  "purpose": "continue",
  "description": "Continue this exact local directory traversal.",
  "arguments": { "...": "原样复制的参数 + 服务端游标" }
}
```

- `purpose` 枚举：**`continue`**（继续翻页）、**`retry`**（纠正后重试）、**`restart`**（替换此前全部查询结果）；
- `arguments` 携带继续所需的完整参数（含 opaque cursor），客户端**原样复制、不改查询条件**；
- 成功/失败信封顶层都带 `nextActions` 数组（无动作时为空数组）。

**【实测】** `live/17-call-file-list-paged.*`：

```json
"nextActions": [{
  "tool": "mt_file_list",
  "purpose": "continue",
  "description": "Continue this exact local directory traversal.",
  "arguments": {"path": "/storage/emulated/0/MT2/mcp", "recursive": false,
    "cursor": "eyJ2ZXJzaW9uIjoibWNwLWZpbGUtbGlzdC12MiIs...", "limit": 5}
}]
```

`live/18-call-installed-apps-min.*` 同理，游标为另一种紧凑编码。

### 5.2 分页：cursor / hasMore / incomplete

**【实测】** 分页落在业务数据 `data.pagination`，不在 MCP 协议层：

```json
"data": {
  "directoryPath": "/storage/emulated/0/MT2/mcp",
  "listing": ["d - 2026-12-19T11:09:45+08:00 EasyTierManager", "..."],
  "pagination": {"hasMore": true}
}
```

- 入参：`cursor`（首页传 `""`）、`limit`（1–1000，推荐 200；游标一旦使用，limit 必须保持不变）；
- 出参：`pagination.hasMore` + nextActions 里的 `cursor`；
- 文件列表游标明文结构（base64 解码自 `live/17`）：`{version:"mt-file-list-v2", directoryPath, recursive, limit, order, policyRevision, lastPath, traversalId, ...}`；
- **`incomplete`**：原生 ELF 列表等场景用 `incomplete` 标记准备页/部分页（schema 描述 42 处），配合 nextActions 继续；
- **tools/list 本身不分页**：`live/14-tools-list-cursor.*` 传入 `cursor:"probe-cursor"` 被忽略，仍返回全量 89 个工具（845,283 字节）。

### 5.3 targetVersion 乐观锁

**【静态·已证实】** 字段族：`targetVersion` / `expectedTargetVersion` / `actualTargetVersion` / `currentTargetVersion`。

- 读/查工具（stat/read/search）返回**不透明版本号**；写/编辑/删除工具要求带回该版本；
- 版本陈旧 → 业务错误 **`TARGET_VERSION_MISMATCH`**，诊断回带 `currentTargetVersion`（当前实际版本）；
- 描述约束（dex 字符串）："Copy the opaque targetVersion from stat or read"；"A non-empty cursor requires its targetVersion"；"Changing a class may also expire its member versions"；
- 写失败后若响应丢失，需**重新读刷新版本再重试**（"After a lost response, read the file before repeating an append with a refreshed version"）。

**【静态·已证实】** 版本与会话绑定：同一 `workspaceId + editSessionId + locator` 下版本有效；跨目标不复用。

### 5.4 错误信封与 issues 结构

**【静态·已证实】** 信封构造器 `C2329.java`：

- 成功 `m5276(data, nextActions)`：`{ok:true, data, error:null, nextActions}`；
- 失败 `m5279(error, diagnostics, issues)`：`{ok:false, data:null, error:{...}, nextActions}`。

错误对象字段（`C23286.m33518` schema + `C12385` 异常字段）：

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `code` | string | 业务错误码（见下表） |
| `message` | string | 人类可读；`INVALID_ARGUMENT` 固定文案 "Correct the reported issues and retry. Additional issues may become apparent after correction." |
| `severity` | `info` / `warning` / `fatal` | 信息 / 可纠正拒绝 / 阻塞性失败 |
| `recoverable` | boolean | 是否存在纠正路径（不等于可原样重试） |
| `retrySameArguments` | boolean | 是否可用**相同参数**直接重试（MT 当前实现恒 `false`） |
| `issues[]` | array | 参数级问题，上限 32 条、16384 码点 minified JSON；**不回显输入值** |
| `issues[].path` | string | JSON Pointer，相对工具参数；根为 `""`；数组下标从 0 |
| `issues[].code` | enum | `missing / unknown_field / duplicate_field / type / enum / range / format / conflict` |
| `issues[].message` | string | 需满足的要求描述 |
| `issuesTruncated` | boolean | 问题数/字符数是否触顶截断 |
| `diagnostics` | object \| null | 状态/编辑诊断（§5.5） |

**错误码目录**（静态字符串，标注来源）：

| 错误码 | 来源 |
| --- | --- |
| `INVALID_ARGUMENT` | 静态 + 实测（参数校验） |
| `PATH_NOT_FOUND` | 静态（读侧失败） |
| `ENTRY_READ_FAILED` / `AXML_DECODE_FAILED` / `DEX_READ_FAILED` / `SMALI_READ_FAILED` / `RESOURCE_TABLE_PARSE_FAILED` | 静态（解析读侧失败） |
| `APK_CHANGED` | 静态（源 APK 已变） |
| `TARGET_VERSION_MISMATCH` | 静态（版本陈旧） |
| `OUTPUT_ALREADY_EXISTS` | 静态（build 输出已存在） |
| `ARGUMENTS_TOO_COMPLEX` | 静态（参数复杂度超限） |
| `ALREADY_EXISTS` / `NOT_FOUND` / `PERMISSION_DENIED` / `CONFLICT` / `TIMEOUT` / `UNAVAILABLE` / `FAILED_PRECONDITION` / `UNSUPPORTED_MEDIA_TYPE` / `PAYLOAD_TOO_LARGE` / `TRANSFER_IO_ERROR` / `INTERNAL_ERROR` | 静态枚举/邻近代码推断 |

**【静态·已证实】** `C12385` 异常内部字段：`f42061` code、`f42062` severity、`f42058` recoverable、`f42059` issues、`f42060` badValue、`f42057` issue 详情对象、`f42063` 参数错误标志。

### 5.5 诊断回写（编辑失败现场）

**【静态·已证实】** `C14647.m23061` 构造诊断对象，字段：

```json
{
  "workspaceId": "...",
  "editSessionId": "...",
  "locator": { "...": "条目定位符" },
  "currentTargetVersion": "...",
  "conflictingEditIndex": 0,
  "failedEditIndex": 0,
  "failures": [
    {"locator": {...}, "className": "...", "errorCode": "...",
     "message": "...", "line": 0, "column": 0}
  ]
}
```

- `conflictingEditIndex`：0 基，冲突对应的编辑下标；
- `failedEditIndex`：运行期失败绑定的编辑下标；参数错误/版本陈旧/编译失败时为 null；
- `diagnostics.changed`：**失败后目标状态是否已被改动**；null 表示状态未知（"A failed write may have changed the file; inspect error.diagnostics.changed before retrying"）。

### 5.6 dryRun / preview

**【静态·已证实】** MT MCP **未实现** `dryRun` / `preview` / `simulate` 标志；dex 内 `preview` 仅属于 web-manager 的 Markdown 预览静态资源。**EGM 若需要预演/试算能力，需自行设计中间件契约**（如 `dryRun` 参数 + 不落地执行通道），不能参照 MT。

---

## 6. 工作区 / 会话模型

### 6.1 两级标识

**【静态·已证实】**

- `workspaceId`：APK 工作区标识。`mt_apk_workspace_open` 打开；支持**临时工作区**（临时解压）与**持久工作区**（`mt_apk_workspace_list` 列出，`mt://workspace/<id>` URI，`mt_apk_workspace_delete` 删除）；
- `editSessionId`：编辑会话标识。`mt_apk_session_create` 创建；`mt_apk_session_diff` 查看差异、`mt_apk_session_check` 校验；编辑类工具（读/改/删/资源/原生补丁）必须带。

### 6.2 会话叠加层：源 APK 不动

**【静态·已证实】**

- 工作区注册表 `C8731`：公平 `ReentrantLock f30170`，下辖 dex / axml / 资源表 / 原生 / 缓存等子管理器；
- 所有改动先落在**会话叠加层**；源 APK 在 `mt_apk_build` 之前保持不变（dex 字符串："The source APK is unchanged; build applies the deletion."）；
- 会话状态可编码保存（"AXML encode failed for saved edit session overlay"、"Unable to restore edit session state"）；
- `mt_apk_build` 才产出输出 APK：默认名 `<sourceBase>_mcp_<editSessionId>_sign.apk` / `_unsigned.apk`（Home 内），签名按 MCP 设置；`mt_apk_install` 安装产出物。

### 6.3 访问策略

**【实测】** `live/06-call-access-policy.*`：

```json
{
  "homePath": "/storage/emulated/0/MT2/mcp",
  "rules": [
    {"path": "/storage/emulated/0/Documents/elegant_geek", "targetType": "directory", "access": "read_write", "active": true},
    {"path": "/", "targetType": "directory", "access": "deny", "active": true}
  ],
  "managedPaths": ["/data/app/.../bin.mt.plus-...", "/data/data/bin.mt.plus", "/data/user/0/bin.mt.plus"]
}
```

- `access`：`read` / `read_write` / `deny`；`managedPaths` 为应用私有目录，受保护不可访问；
- 工具层路径必须落在策略允许范围内，否则拒绝。

### 6.4 工具-会话归属（静态分组）

| 会话 | 工具族 |
| --- | --- |
| 仅 workspace | `mt_apk_workspace_open/list/delete` |
| workspace + session | session create/diff/check、entries/search/read/replace、dex/resource/native 读改、字节/文本编辑、copy/delete |
| 无会话 | device、file、zip、codec、crypto、file 传输工单 |

---

## 7. 线程 / IO / 生命周期 / 大响应 / 原生参与

### 7.1 线程模型

**【静态·已证实】**

- 1 个守护监听线程（"NanoHttpd Main Listener"）；
- **每连接 1 个守护线程**（`C15812.mo1835` → `RunnableC8631`），**无线程池、无队列、无并发上限**；
- 连接注册表 `f53855`（`C15812`）跟踪存活连接，服务停止时 `mo1836()` 全部关闭；
- 服务侧另有 `ScheduledExecutorService` 做健康巡检；`C2627.f9166` 共享池跑次要任务（`RunnableC23306`、`RunnableC3047`）；
- 请求上下文 `ThreadLocal`（`C22906.f77941` 当前工单、`C5329` 请求/鉴权/端口）。

### 7.2 生命周期与保活

**【静态·已证实】**

- FGS 启动 → WakeLock + WifiLock 获取 → 服务绑定监听 → 广播 `ACTION_STARTED`；
- 巡检线程周期复检；停止 → 释放锁、关闭调度器、关闭监听与连接、广播 `ACTION_STOPPED`；
- 悬浮窗 `C19780`（"mcp"）随服务刷新。

**【实测·环境约束】** 息屏后 ColorOS `OplusHansManager` 按 `LcdOff` 场景冻结 `bin.mt.plus`（uid 10390）：监听端口虽可能仍在 LISTEN，但连接超时/Reset；点亮屏幕后前台服务恢复。冻结后 MCP FGS 需重新由 App 内开关拉起（本次复测时服务已停，未自动恢复）。

### 7.3 大响应表现

**【实测】**

- `tools/list` 845,283 字节，**整包一次性 JSON-RPC 响应**，无分块/流式/SSE；
- 批量响应预算 4 MiB；单请求体上限 8 MiB；
- 5 路并行调用全部成功，单路约 150ms（本机回环经 EasyTier 转发）；
- 大文件读写走流式（"Large files are streamed"），但工具结果仍序列化为 JSON 返回。

### 7.4 原生 so 参与边界

**【静态·已证实】**

| so | 作用 | 与 MCP 关系 |
| --- | --- | --- |
| `libmtprotect.so` | 加壳/保护 | 不参与协议 |
| `libmt-radare2.so` | radare2 反汇编/分析 | 仅支撑 `mt_apk_native_*` 反汇编/控制流/交叉引用类工具（`C19011` `loadLibrary("mt-radare2")`） |
| MCP 协议/传输/鉴权/校验/信封 | 纯 JVM/Kotlin 代码 | 无 JNI 桥接 |

**【静态·已证实】** assets 内 `runtime_dex` / `compile_dex` / `killer_dex` 为加密 dex，运行期由原生/壳解密加载；MCP 主体代码在 classes*.dex。

---

## 8. 实测用例记录（live/）

| 编号 | 用例 | 请求 | 结果 | 证据文件 |
| --- | --- | --- | --- | --- |
| 01 | initialize 2025-03-26 | `initialize` | 200；`serverInfo{name:"MT MCP",version:"0.2.0"}`；`capabilities{tools:{}}`；无会话头 | `01-initialize.*` |
| 02 | tools/list | `tools/list` | 200；89 工具；845,283 字节；无 cursor/hasMore | `02-tools-list.*` |
| 03 | 通知 initialized | `notifications/initialized` | 202 空 body | `03-notifications-initialized.*` |
| 04 | ping | `ping` | 200 `result:{}` | `04-ping.*` |
| 05 | 成功调用 | `mt_device_get_info` | 200；`content[0].text` 内 JSON `{ok,data,error,nextActions}`；`structuredContent` 同构；`isError:false` | `05-call-device-info.*` |
| 06 | 访问策略 | `mt_file_get_access_policy` | 200；homePath + rules + managedPaths | `06-call-access-policy.*` |
| 07 | 参数校验（缺 cursor/limit） | `mt_file_list` 缺参 | 200；业务错误 `INVALID_ARGUMENT`，issues `/cursor` `/limit` | `07-call-file-list-home.*` |
| 08 | 参数校验（缺 query/appType/limit/cursor） | `mt_apk_list_installed_apps` 缺参 | 200；同上，4 条 issues | `08-call-installed-apps.*` |
| 09 | 未知工具 | `mt_no_such_tool` | 200；JSON-RPC `-32602` "Unknown tool" | `09-call-unknown-tool.*` |
| 10 | 必填缺失 | `mt_file_stat` 缺 `path` | 200；业务错误，issues `/path` `missing` | `10-call-missing-arg.*` |
| 11 | 未知方法 | `foo/bar` | 200；JSON-RPC `-32601` "Method not found" | `11-unknown-method.*` |
| 12 | 无 token | `tools/list` | 401 `Unauthorized`，`WWW-Authenticate: Bearer realm="MT MCP"` | `12-no-token.*` |
| 13 | 错 token | `tools/list` | 401 同上 | `13-bad-token.*` |
| 14 | tools/list 带 cursor | `tools/list` cursor | 200；cursor 被忽略，仍全量 89 工具 | `14-tools-list-cursor.*` |
| 15 | 批量 | [请求 + 通知] | 200；数组响应，通知省略 | `15-batch.*` |
| 16 | 并发 | 5 路并行 `mt_device_get_info` | 全部 200，约 150ms/路 | `16-concurrency-0..4.*` |
| 17 | 分页翻页 | `mt_file_list` limit 5 | 200；`pagination.hasMore:true`；nextActions continue 带 cursor | `17-call-file-list-paged.*` |
| 18 | 分页 + warnings | `mt_apk_list_installed_apps` limit 5 | 200；`items` + `warnings` + `pagination`；nextActions continue | `18-call-installed-apps-min.*` |

**响应外形要点（05/17/18 实测）**：MCP 层 `result.{content:[{type:"text", text:"<JSON 字符串>"}], structuredContent:{...同构对象...}, isError:bool}`；业务信封在 `content[0].text` 与 `structuredContent` 中双份携带（文本兜底 + 结构化直读）。

---

## 9. 对 EGM 的借鉴清单

### 9.1 直接吸收（建议 EGM 中间件原样落地的契约）

| MT 设计 | EGM 落地建议 | 依据 |
| --- | --- | --- |
| 统一业务信封 `{ok, data, error, nextActions}` | 作为 EGM 工具结果标准信封；`structuredContent` 直放结构化对象，`content[0].text` 放同构 JSON 兜底 | `C2329` / 实测 05 |
| 错误对象 `{code, message, severity, recoverable, retrySameArguments, issues[], issuesTruncated, diagnostics}` | 中间件提供 `ErrorModel` 类型与构造器；issue path 用 JSON Pointer；issue code 枚举对齐 | `C23286.m33518` / `C12385` |
| `issues[]` 一次聚合全部参数问题，不回显输入值，上限保护 | 校验中间件批量收集 issue，截断标记 `issuesTruncated`；敏感值不入错误 | `C6386` / `C4970` |
| nextActions `{tool, purpose, description, arguments}`，purpose `continue/retry/restart` | 作为 EGM 工具推荐动作契约；arguments 携带完整续跑参数 | `C23286.m33524` / 实测 17/18 |
| 分页 `pagination.{hasMore, cursor}` + opaque cursor + 参数冻结约定 | 列表类工具中间件提供游标封装；翻页参数不可变 | 实测 17/18 |
| targetVersion 乐观锁 + 冲突诊断回带 | 写操作中间件接版本号校验；陈旧错误回带当前版本与失败编辑下标 | `C14647` / dex 描述 |
| 诊断现场 `workspaceId/editSessionId/locator/currentTargetVersion/conflictingEditIndex/failedEditIndex/failures[]/diagnostics.changed` | 编辑类错误诊断结构照此建模；`changed` 表达失败后状态是否已知 | `C14647.m23061` |
| 调用工单审计注册表（工单 id/工具名/参数/起止/结果，ThreadLocal 绑定，容量预算淘汰） | EGM 中间件提供调用审计/链路追踪工单表，带容量上限与淘汰 | `C22906` / `C5667` |
| 凭据只存摘要、常量时间比较、多凭据、用量记录 | 鉴权中间件默认 SHA-256 摘要 + `MessageDigest.isEqual`，记录 lastUsedAt/lastIp | `C4632` / `C21153` |
| 协议版本协商 + 接受集合 + 缺省/回退版本 | 协议层维护支持版本集合，未知版本回退到最近兼容版 | `C6047.m11957` |

### 9.2 可借鉴但需改造

| MT 做法 | 改造点 |
| --- | --- |
| 工具 handler 自报 name/schema/title/annotations | EGM 用注册中心 + 描述符注册表替代子类爆炸；handler 接口提供 schema 元数据，工具由宿主插件注册，SDK 不写业务工具 |
| 会话/工作区模型绑死 APK 编辑 | EGM 只抽象「会话标识 + 目标定位符 + 版本号」通用骨架，APK 工作区由业务层实现 |
| 文件传输工单 `/mcp/files/<ticket>` 上传/下载 | 大字节/文件传输通道可借鉴工单制（创建工单 → 凭据/票据 → 流传输 → 取消），但路径与生命周期由 EGM 传输层统一管 |
| 每连接一线程 | 改为**有界线程池 + 队列 + 并发上限 + 空闲超时**，防止手机端线程膨胀 |
| 8 MiB 请求 / 4 MiB 批量 / 32 issues / 16384 码点等限制 | 作为默认安全配额写入 EGM 配置，可按宿主覆盖 |
| 错误 severity `info/warning/fatal` 与 recoverable/retrySameArguments 双标志 | 保留双标志区分「能否纠正」与「能否原样重试」，避免客户端误重试 |

### 9.3 反模式（避开）

| 反模式 | 问题 | EGM 对策 |
| --- | --- | --- |
| 绑定 0.0.0.0 全网卡，靠应用层 Origin/回环校验兜底 | 手机组网复杂，Origin 可伪造/缺失；一旦校验漏网即暴露 | 默认绑 `127.0.0.1`；外网监听需显式开关 + 鉴权 + 显式允许名单 |
| 无线程池/无队列/无上限的线程-per-连接 | 高并发下线程数失控，手机端 OOM/卡顿 | 有界池 + 拒绝策略 + 单客户端并发限额 |
| 89 工具类爆炸、单 FGS 全量承载 | 代码不可维护，生命周期耦合 | SDK 只做框架/中间件；工具插件化注册；服务生命周期与工具解耦 |
| tools/list 全量 82.5 万字符一次性返回 | 清单本身成为最大响应，挤占带宽/内存 | 工具清单支持分页/分组/懒加载；schema 按需获取 |
| 无状态但 ThreadLocal 工单 + 全局注册表 | 跨请求复用上下文有隐患 | 上下文显式传递；工单注册表带 TTL/容量淘汰 |
| 自有代码 Unicode 混淆 + 加壳，导致自身不可读 | 排障/审计困难（EGM 自身工程应避免） | EGM 代码保留可读符号与结构化日志 |
| 冻结后服务不自动恢复，依赖 App 内开关 | 后台可用性差 | 中间件提供存活自检/自愈钩子；宿主按需配置保活策略 |

### 9.4 EGM ↔ MT 对照速查表

| 维度 | MT 实现 | EGM 目标 |
| --- | --- | --- |
| 运行形态 | 单 FGS + 内嵌 HTTP 栈 | SDK 库 + 宿主注入的服务宿主；生命周期由宿主管控 |
| 传输 | NanoHTTPD fork，ServerSocket，每连接一线程 | rmcp 3.x 内核；传输层可插拔（本地回环/可选外网）；有界并发 |
| 协议 | JSON-RPC 2.0，无会话，tools 一侧 | 对齐 MCP 规范，tools/prompts/resources 预留扩展位 |
| 鉴权 | Bearer + 摘要凭据库 + 401 realm | 鉴权中间件接口化；默认摘要 + 常量时间比较；可换 OAuth/本地口令 |
| 工具注册 | handler 子类 + 索引表 | 注册中心 + 描述符；插件注册，SDK 不含业务工具 |
| 结果信封 | `{ok,data,error,nextActions}` 双份携带 | 同构信封；结构化优先，文本兜底 |
| 错误模型 | severity/recoverable/retrySameArguments/issues/diagnostics | 完整吸收，类型化建模 |
| 分页 | cursor/hasMore/incomplete + nextActions continue | 游标中间件 + 续跑动作 |
| 乐观锁 | targetVersion + 冲突诊断 | 版本校验中间件 + 冲突回带 |
| 工作区/会话 | workspaceId + editSessionId，叠加层不动源文件 | 通用会话/定位符/版本骨架；业务层实现具体工作区 |
| 大响应 | 全量 JSON 一次性 | 清单分页 + 大结果分页 + 流式可选 |
| 审计 | 工单注册表 + ThreadLocal + 容量淘汰 | 链路追踪中间件，结构化日志 |
| 原生 | radare2/保护 so 旁挂 | Rust 内核 + JNI；原生能力按工具插件接入 |

---

## 10. 未证实 / 存疑清单

1. **方法路由表细节**：`C6047.m11960` 方法体被 jadx 裁剪为 native 标记；已实测方法集合为 initialize/ping/tools/list/tools/call/notifications/initialized，其余方法分支未逐行还原。
2. **工具注册装配点**：89 个 handler 实例如何进入 `C5202` 索引表的具体语句未还原；注册表模型为静态推断。
3. **鉴权器内部**：`C4632.mo9557` 方法体（331 条指令）未反编译出；校验流程依据 `C0788`/`C23307`/常量时间比较与实测 401 行为推断。
4. **协议版本回退**：`C6047.m11957` 回退 `2025-11-25` 的静态逻辑已见，但「请求高版本/低版本」的实际协商响应未实测（服务冻结期间未跑成 20/22 用例）。
5. **非 POST / 畸形 JSON / 版本头非法**：静态可见 405/400/-32700/-32600 分支；`live/19-22` 因连接 reset 未取得有效响应，结论以静态为准。
6. **通知 `notifications/cancelled`**：未检出实现；是否在取消场景下发未确认。
7. **targetVersion 具体生成算法**（哈希/时间戳/序号）未定位；仅确认其不透明、按会话+目标绑定、陈旧检测。
8. **传输工单生命周期**：上传/下载工单的过期、并发限制、断点续传细节未完整还原（`C13737`/`C14455`）。
9. **加密 dex 内容**：`runtime_dex/compile_dex/killer_dex` 运行期解密，未离线解包；若 MCP 有少量逻辑落在其中，本报告未覆盖。

---

## 附录 A. 证据文件索引

```
evidence/mt-mcp/
├── mt2.26.12.apk                 # 原始样本（39,781,935 字节）
├── manifest-tree.txt             # aapt dump xmltree 清单（服务/Activity/meta-data）
├── tool-names.txt                # dex 内抽出的 mt_* 名称清单
├── jadx.log                      # jadx 反编译日志（35 个反编译告警）
├── jadx-mcp-src/l/               # 摘出的 95 个 MCP 关键类源码
└── live/                         # 实测请求/响应（01–18 有效，19–22 为冻结期 reset 记录）
    ├── probe.py                  # 可复跑探测脚本
    └── NN-<case>.request.json / .response.headers / .response.json
```

## 附录 B. 关键类索引（jadx-mcp-src/l/）

| 类 | 角色 |
| --- | --- |
| `ServiceC9512` | MCP 前台服务（生命周期/保活/巡检/通知） |
| `C7485` | MCP 服务实现：路由、Origin/Accept 校验、文件传输分支 |
| `C11793` | JSON-RPC 骨架：请求/通知判定、批量、协议版本、解析限制 |
| `AbstractC7913` | NanoHTTPD 基座：ServerSocket、监听线程、连接提交、响应封装 |
| `RunnableC22278` | 监听 accept 循环 |
| `RunnableC8631` | 单连接处理线程 |
| `C15812` | 连接提交/注册表默认实现（每连接一线程） |
| `C19404` | HTTP 请求模型（方法/路径/头/查询/体/超时） |
| `C21560` | HTTP 响应模型 |
| `C13737` | 传输工单注册表 |
| `C14455` | 上传/下载编排 |
| `C18765` | 传输工单记录 |
| `C4632` | 鉴权器（凭据匹配/常量时间比较） |
| `C5350` / `C23307` / `C21153` | 凭据聚合 / 单条凭据 / JSON v2 持久化 |
| `C0788` | 鉴权结果（拒绝响应/主体/过期） |
| `C6047` | 方法路由 + initialize 结果 + 版本协商 + tools/call 入口 |
| `C5202` | 工具注册表/索引/调用上下文 |
| `C23159` | 工具描述符（handler + 校验器） |
| `AbstractC18849` | 工具 handler 抽象契约 |
| `C6386` / `C12132` / `C18596` | 参数校验器 / 约束集合 / 单条约束 |
| `C12385` | 业务异常（错误码/severity/issue/badValue） |
| `C2329` | 成功/失败信封构造 |
| `C23286` | Schema 构造助手（输入/输出/错误/nextActions） |
| `C4970` | issue 收集器 |
| `C4963` | 小工具：JSON 对象构造等 |
| `C1611` / `C13948` | 执行结果 / 不可变结果包装 |
| `C5667` / `C22906` | 调用工单 / 工单审计注册表（ThreadLocal + 容量淘汰） |
| `C8731` | APK 工作区注册表（公平锁 + 子管理器） |
| `C15257` | 全局配置（默认端口 8787、偏好键） |
| `C14698` | 主机/地址/URL 与回环允许名单 |
| `C15722` | 新凭据/token 生成回调 |
| `C10357` | tools/call 最终分发（大方法） |
| `C11603` | 参数名/枚举值数组集中存放 |
| `C14647` | 编辑失败诊断对象构造 |
| `C21913` | 示例 handler：`mt_apk_native_list_items` |
| `C16820` | 多工具分派辅助（file/apk 族） |
