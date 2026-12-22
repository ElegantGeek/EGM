# egm-middleware

EGM 协议增强层（中间件）SDK：统一结果信封、分页游标、乐观锁、preview/apply、
nextActions 建议动作与最小 JSON Schema 校验。契约见 `docs/INTERFACES.md` §1、
`docs/SPEC.md` §8。

## 模块一览

| 模块 | 职责 |
| --- | --- |
| `envelope` | 顶层信封 `{ok, data, error, nextActions}`、错误对象、诊断、`CallToolResult` 双份携带 |
| `next_action` | 建议后续调用（continue / retry / restart）透传 |
| `pagination` | offset/limit/fingerprint 不透明游标、参数冻结校验、切片分页 |
| `optimistic` | targetVersion 版本比对与 `TARGET_VERSION_MISMATCH` 信封 |
| `preview` | preview/apply 模式解析与变更计划信封 |
| `schema` | 手写最小 JSON Schema 校验器（无新依赖），issues 配额截断 |

## 公共 API 摘要

- `Envelope::success(data) / failure(error) / with_next_actions(actions) / to_json() / to_call_tool_result()`
- `invalid_argument_envelope(issues, max_issues, max_codepoints)`
- `NextAction::new(tool, purpose, arguments) / with_description(d)`
- `PaginationRequest::from_args(args)`；`paginate(items, req, fingerprint, default_limit, max_limit)`
- `query_fingerprint(args, exclude)`、`encode_cursor(...)`、`decode_cursor(cursor)`
- `check_target_version(expected, current)`、`new_target_version(seed)`、`version_mismatch_envelope(current, expected, tool)`
- `PreviewMode::from_args(args, preview_default)`、`PreviewPlan::to_envelope(mode)`
- `validate_args(schema, args) -> Vec<Issue>`、`cap_issues(issues, max_issues, max_codepoints) -> bool`

## 快速上手

```toml
[dependencies]
egm-middleware = { path = "../egm-middleware" }
serde_json = "1"
```

```rust
use egm_middleware::{invalid_argument_envelope, validate_args, Envelope};
use serde_json::json;

// 成功信封
let env = Envelope::success(json!({"items": [1, 2, 3]}));
assert!(env.ok);

// 参数校验失败信封
let issues = validate_args(
    &json!({"type": "object", "properties": {"name": {"type": "string"}}}),
    &json!({"name": 42}),
);
let env = invalid_argument_envelope(issues, 32, 16384);
assert!(!env.ok);
```

## 信封 JSON 样例

成功：

```json
{
  "ok": true,
  "data": { "items": [1, 2, 3] },
  "error": null,
  "nextActions": []
}
```

参数错误（L2 `INVALID_ARGUMENT`）：

```json
{
  "ok": false,
  "data": null,
  "error": {
    "code": "INVALID_ARGUMENT",
    "message": "Correct the reported issues and retry.",
    "severity": "warning",
    "recoverable": true,
    "retrySameArguments": false,
    "issues": [
      { "path": "/name", "code": "type", "message": "Expected value of type string." }
    ],
    "issuesTruncated": false,
    "diagnostics": null
  },
  "nextActions": []
}
```

版本冲突（`TARGET_VERSION_MISMATCH`）：

```json
{
  "ok": false,
  "data": null,
  "error": {
    "code": "TARGET_VERSION_MISMATCH",
    "message": "Target version changed; re-read the latest version before writing.",
    "severity": "fatal",
    "recoverable": true,
    "retrySameArguments": false,
    "issues": [
      { "path": "/targetVersion", "code": "conflict", "message": "Target version is stale; re-read the latest version before writing." }
    ],
    "issuesTruncated": false,
    "diagnostics": { "currentTargetVersion": "v1_9f2c..." }
  },
  "nextActions": [
    { "tool": "demo_doc_write", "purpose": "retry", "arguments": { "targetVersion": "v1_9f2c..." } }
  ]
}
```

## 测试

```bash
cargo test -p egm-middleware
```
