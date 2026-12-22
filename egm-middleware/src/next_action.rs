//! NextAction 建议动作（SPEC §8.6）。

use serde::{Deserialize, Serialize};
use serde_json::Value;

/// 建议动作目的：继续 / 纠正后重试 / 重新查询。
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum NextActionPurpose {
    /// 继续翻页/续跑。
    Continue,
    /// 纠正后重试。
    Retry,
    /// 替换此前全部结果，重新查询。
    Restart,
}

/// 服务端建议的后续调用，原样透传给客户端。
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct NextAction {
    /// 建议调用的工具名。
    pub tool: String,
    /// 动作目的。
    pub purpose: NextActionPurpose,
    /// 人类可读动作说明。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub description: Option<String>,
    /// 建议入参（完整续跑参数，客户端原样复制）。
    pub arguments: Value,
}

impl NextAction {
    pub fn new(tool: impl Into<String>, purpose: NextActionPurpose, arguments: Value) -> Self {
        Self {
            tool: tool.into(),
            purpose,
            description: None,
            arguments,
        }
    }

    pub fn with_description(mut self, d: impl Into<String>) -> Self {
        self.description = Some(d.into());
        self
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn serialize_action() {
        let a = NextAction::new("example_read", NextActionPurpose::Retry, json!({"path": "a.txt"}))
            .with_description("re-read");
        let v = serde_json::to_value(&a).unwrap();
        assert_eq!(v["tool"], Value::String("example_read".into()));
        assert_eq!(v["purpose"], Value::String("retry".into()));
        assert_eq!(v["description"], Value::String("re-read".into()));
        assert_eq!(v["arguments"], json!({"path": "a.txt"}));
    }
}
