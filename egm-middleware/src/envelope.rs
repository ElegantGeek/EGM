//! 统一结果信封与错误结构（SPEC §8.5）。

use crate::next_action::NextAction;
use rmcp::model::{CallToolResult, ContentBlock};
use serde::{Deserialize, Serialize};
use serde_json::{json, Value};

/// 错误严重级别。
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum Severity {
    /// 提示性信息。
    Info,
    /// 可纠正的拒绝（字段校验等）。
    Warning,
    /// 阻塞性失败。
    Fatal,
}

/// 字段级问题码（JSON Pointer 定位）。
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum IssueCode {
    /// 必填字段缺失。
    Missing,
    /// 出现未声明的字段。
    UnknownField,
    /// 重复字段。
    DuplicateField,
    /// 类型不符。
    Type,
    /// 不在枚举取值内。
    Enum,
    /// 数值/长度越界。
    Range,
    /// 格式（pattern 等）不符。
    Format,
    /// 状态冲突（如版本陈旧）。
    Conflict,
}

/// 单个字段级问题。
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct Issue {
    /// JSON Pointer 定位出错字段（根 `""`，字段 `/field`，数组 `/items/0/name`）。
    pub path: String,
    /// 问题码。
    pub code: IssueCode,
    /// 人类可读的字段级要求说明（不回显输入值）。
    pub message: String,
}

/// 编辑 / 冲突现场诊断；空值字段省略。
#[derive(Debug, Clone, Default, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Diagnostics {
    #[serde(skip_serializing_if = "Option::is_none")]
    pub workspace_id: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub edit_session_id: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub locator: Option<Value>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub current_target_version: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub conflicting_edit_index: Option<u32>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub failed_edit_index: Option<u32>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub failures: Option<Vec<Value>>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub changed: Option<bool>,
}

/// 错误对象（L2 应用码）。
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ErrorObject {
    /// EGM 应用错误码（大写下划线，见 SPEC §13.3）。
    pub code: String,
    /// 人类可读摘要，可直接展示给用户/模型。
    pub message: String,
    /// 严重级别。
    pub severity: Severity,
    /// 是否存在纠正路径（不等于可原样重试）。
    pub recoverable: bool,
    /// 是否可用完全相同参数重试；`false` 时 MUST NOT 原样重试。
    pub retry_same_arguments: bool,
    /// 字段级问题列表（一次聚合全部问题）。
    #[serde(default, skip_serializing_if = "Vec::is_empty")]
    pub issues: Vec<Issue>,
    /// 问题条数/字符数是否触顶截断。
    #[serde(default)]
    pub issues_truncated: bool,
    /// 编辑/冲突现场诊断；无现场为 `None`。
    #[serde(default)]
    pub diagnostics: Option<Diagnostics>,
}

impl ErrorObject {
    pub fn new(
        code: impl Into<String>,
        message: impl Into<String>,
        severity: Severity,
        recoverable: bool,
    ) -> Self {
        Self {
            code: code.into(),
            message: message.into(),
            severity,
            recoverable,
            retry_same_arguments: false,
            issues: Vec::new(),
            issues_truncated: false,
            diagnostics: None,
        }
    }

    /// 按配额截断 issues 并设置 `issues_truncated`。
    pub fn with_issues(
        mut self,
        issues: Vec<Issue>,
        max_issues: usize,
        max_codepoints: usize,
    ) -> Self {
        let mut kept = issues;
        let truncated = crate::schema::cap_issues(&mut kept, max_issues, max_codepoints);
        self.issues = kept;
        self.issues_truncated = truncated;
        self
    }
}

/// 顶层信封：`{ok, data, error, nextActions}`。
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Envelope {
    /// 业务是否成功。
    pub ok: bool,
    /// 成功结果；失败时为 `None`。
    pub data: Option<Value>,
    /// 失败错误对象；成功时为 `None`。
    pub error: Option<ErrorObject>,
    /// 后续建议动作；无动作为空数组（不省略为 `null`）。
    pub next_actions: Vec<NextAction>,
}

impl Envelope {
    /// 成功信封：`ok=true, error=None`。
    pub fn success(data: Value) -> Self {
        Self {
            ok: true,
            data: Some(data),
            error: None,
            next_actions: Vec::new(),
        }
    }

    /// 失败信封：`ok=false, data=None`。
    pub fn failure(error: ErrorObject) -> Self {
        Self {
            ok: false,
            data: None,
            error: Some(error),
            next_actions: Vec::new(),
        }
    }

    pub fn with_next_actions(mut self, actions: Vec<NextAction>) -> Self {
        self.next_actions = actions;
        self
    }

    /// 序列化为 JSON 对象。
    pub fn to_json(&self) -> Value {
        serde_json::to_value(self).unwrap_or_else(|_| {
            json!({ "ok": false, "data": null, "error": null, "nextActions": [] })
        })
    }

    pub fn to_call_tool_result(&self) -> CallToolResult {
        to_call_tool_result(self)
    }
}

/// 双份携带：`structured_content` 直放结构化对象，`content[0].text` 放同构紧凑 JSON，
/// `is_error = Some(!ok)`。
pub fn to_call_tool_result(envelope: &Envelope) -> CallToolResult {
    let structured = envelope.to_json();
    let text = serde_json::to_string(&structured).unwrap_or_default();
    let mut result = CallToolResult::default();
    result.content = vec![ContentBlock::text(text)];
    result.structured_content = Some(structured);
    result.is_error = Some(!envelope.ok);
    result
}

/// `INVALID_ARGUMENT` 错误信封快捷构造（severity=warning, recoverable=true,
/// retrySameArguments=false）。
pub fn invalid_argument_envelope(
    issues: Vec<Issue>,
    max_issues: usize,
    max_codepoints: usize,
) -> Envelope {
    let err = ErrorObject::new(
        "INVALID_ARGUMENT",
        "Correct the reported issues and retry.",
        Severity::Warning,
        true,
    )
    .with_issues(issues, max_issues, max_codepoints);
    Envelope::failure(err)
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn success_envelope_fields() {
        let env = Envelope::success(json!({"a": 1}));
        let v = env.to_json();
        assert_eq!(v["ok"], Value::Bool(true));
        assert_eq!(v["data"], json!({"a": 1}));
        assert!(v["error"].is_null());
        assert_eq!(v["nextActions"], Value::Array(Vec::new()));
    }

    #[test]
    fn failure_envelope_fields() {
        let err = ErrorObject::new("NOT_FOUND", "missing", Severity::Warning, true);
        let env = Envelope::failure(err);
        let v = env.to_json();
        assert_eq!(v["ok"], Value::Bool(false));
        assert!(v["data"].is_null());
        assert_eq!(v["error"]["code"], Value::String("NOT_FOUND".into()));
        assert_eq!(v["error"]["severity"], Value::String("warning".into()));
        assert_eq!(v["error"]["recoverable"], Value::Bool(true));
        assert_eq!(v["error"]["retrySameArguments"], Value::Bool(false));
        assert_eq!(v["error"]["issuesTruncated"], Value::Bool(false));
    }

    #[test]
    fn call_tool_result_double_carry() {
        let env = Envelope::success(json!({"x": 2}));
        let r = env.to_call_tool_result();
        let structured = r.structured_content.expect("structured_content");
        assert_eq!(structured["ok"], Value::Bool(true));
        let text = r.content.first().expect("content[0]").as_text().expect("text").text.clone();
        let parsed: Value = serde_json::from_str(&text).unwrap();
        assert_eq!(parsed, structured);
        assert_eq!(r.is_error, Some(false));

        let bad = invalid_argument_envelope(vec![], 32, 16384);
        let r2 = bad.to_call_tool_result();
        assert_eq!(r2.is_error, Some(true));
        let text2 = r2.content.first().unwrap().as_text().unwrap().text.clone();
        let parsed2: Value = serde_json::from_str(&text2).unwrap();
        assert_eq!(parsed2, r2.structured_content.unwrap());
    }

    #[test]
    fn with_issues_cap_truncation() {
        let issues = vec![
            Issue {
                path: "/a".into(),
                code: IssueCode::Missing,
                message: "m".into(),
            },
            Issue {
                path: "/b".into(),
                code: IssueCode::Type,
                message: "m".into(),
            },
        ];
        let err = ErrorObject::new("INVALID_ARGUMENT", "msg", Severity::Warning, true)
            .with_issues(issues, 1, 1000);
        assert_eq!(err.issues.len(), 1);
        assert!(err.issues_truncated);
    }
}
