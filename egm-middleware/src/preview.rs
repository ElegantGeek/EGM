//! dryRun / preview → apply 约定（SPEC §8.4，EGM 自创）。

use crate::envelope::Envelope;
use serde::{Deserialize, Serialize};
use serde_json::{json, Value};

/// 操作模式：预览（不落盘）或应用（落盘）。
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum PreviewMode {
    /// 预览：只返回变更计划，不产生实际写入。
    Preview,
    /// 应用：执行落盘。
    Apply,
}

impl PreviewMode {
    /// 读 `args.mode`：`"apply"` → Apply，`"preview"` → Preview；缺省/非法按 `preview_default`。
    pub fn from_args(args: &Value, preview_default: bool) -> Self {
        let raw = match args.get("mode").and_then(|v| v.as_str()) {
            Some(m) => m,
            None => {
                return if preview_default {
                    PreviewMode::Preview
                } else {
                    PreviewMode::Apply
                }
            }
        };
        match raw {
            "apply" => PreviewMode::Apply,
            "preview" => PreviewMode::Preview,
            _ => {
                if preview_default {
                    PreviewMode::Preview
                } else {
                    PreviewMode::Apply
                }
            }
        }
    }

    pub fn as_str(&self) -> &'static str {
        match self {
            PreviewMode::Preview => "preview",
            PreviewMode::Apply => "apply",
        }
    }
}

/// 单条变更条目。
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ChangeItem {
    /// 操作类型（upsert/delete/replace 等）。
    pub op: String,
    /// 变更目标定位符。
    pub target: String,
    /// 变更前值（新增时为 `None`）。
    pub before: Option<Value>,
    /// 变更后值（删除时为 `None`）。
    pub after: Option<Value>,
}

/// 变更计划：摘要 + 条目清单。
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PreviewPlan {
    /// 变更摘要。
    pub summary: String,
    /// 变更条目清单。
    pub changes: Vec<ChangeItem>,
}

impl PreviewPlan {
    /// data = `{mode, dryRun, summary, changes, applied}`，ok=true。
    pub fn to_envelope(&self, mode: PreviewMode) -> Envelope {
        let data = json!({
            "mode": mode.as_str(),
            "dryRun": mode == PreviewMode::Preview,
            "summary": self.summary,
            "changes": self.changes,
            "applied": mode == PreviewMode::Apply,
        });
        Envelope::success(data)
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn from_args_default_and_invalid() {
        assert_eq!(
            PreviewMode::from_args(&json!({"mode": "apply"}), true),
            PreviewMode::Apply
        );
        assert_eq!(
            PreviewMode::from_args(&json!({"mode": "preview"}), false),
            PreviewMode::Preview
        );
        assert_eq!(PreviewMode::from_args(&json!({}), true), PreviewMode::Preview);
        assert_eq!(PreviewMode::from_args(&json!({}), false), PreviewMode::Apply);
        assert_eq!(
            PreviewMode::from_args(&json!({"mode": "bogus"}), true),
            PreviewMode::Preview
        );
    }

    #[test]
    fn plan_envelope_data() {
        let plan = PreviewPlan {
            summary: "s".into(),
            changes: vec![ChangeItem {
                op: "upsert".into(),
                target: "/a".into(),
                before: None,
                after: Some(json!(1)),
            }],
        };
        let env = plan.to_envelope(PreviewMode::Preview);
        let d = env.to_json()["data"].clone();
        assert_eq!(d["mode"], Value::String("preview".into()));
        assert_eq!(d["dryRun"], Value::Bool(true));
        assert_eq!(d["applied"], Value::Bool(false));
        assert_eq!(d["summary"], Value::String("s".into()));

        let env2 = plan.to_envelope(PreviewMode::Apply);
        assert_eq!(env2.to_json()["data"]["applied"], Value::Bool(true));
        assert_eq!(env2.to_json()["data"]["dryRun"], Value::Bool(false));
    }
}
