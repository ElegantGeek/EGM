//! 乐观锁 targetVersion 改动检测（SPEC §8.3）。

use crate::envelope::{Diagnostics, Envelope, ErrorObject, Issue, IssueCode, Severity};
use crate::next_action::{NextAction, NextActionPurpose};
use serde_json::json;
use sha2::{Digest, Sha256};

/// 版本不匹配：携带当前实际版本。
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct VersionMismatch {
    /// 当前实际版本。
    pub current: String,
}

/// 不透明版本串：`v1_` + sha256(seed) 前 16 hex。
pub fn new_target_version(seed: &[u8]) -> String {
    let hash = Sha256::digest(seed);
    let hex: String = hash.iter().take(8).map(|b| format!("{:02x}", b)).collect();
    format!("v1_{}", hex)
}

/// 版本比对。
///
/// `expected=None` 表示调用方未带 targetVersion：按 SPEC 8.3「先读后写」默认拒绝，
/// 返回 `Err(VersionMismatch{current})`；调用方可按需放宽。
pub fn check_target_version(expected: Option<&str>, current: &str) -> Result<(), VersionMismatch> {
    match expected {
        Some(e) if e == current => Ok(()),
        _ => Err(VersionMismatch {
            current: current.to_string(),
        }),
    }
}

/// L2 信封：`code=TARGET_VERSION_MISMATCH`，severity=fatal，recoverable=true，
/// retrySameArguments=false，issues 定位 `/targetVersion`，
/// `diagnostics.currentTargetVersion=Some(current)`；附带重读重试 nextAction。
pub fn version_mismatch_envelope(
    current: &str,
    _expected: Option<&str>,
    tool: &str,
) -> Envelope {
    let issue = Issue {
        path: "/targetVersion".to_string(),
        code: IssueCode::Conflict,
        message: "Target version is stale; re-read the latest version before writing."
            .to_string(),
    };
    let diagnostics = Diagnostics {
        current_target_version: Some(current.to_string()),
        ..Default::default()
    };
    let err = ErrorObject {
        code: "TARGET_VERSION_MISMATCH".to_string(),
        message: "Target version changed; re-read the latest version before writing."
            .to_string(),
        severity: Severity::Fatal,
        recoverable: true,
        retry_same_arguments: false,
        issues: vec![issue],
        issues_truncated: false,
        diagnostics: Some(diagnostics),
    };
    let retry = NextAction::new(tool, NextActionPurpose::Retry, json!({ "targetVersion": current }))
        .with_description("重读最新版本后再写");
    Envelope::failure(err).with_next_actions(vec![retry])
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::Value;

    #[test]
    fn match_ok() {
        let v = new_target_version(b"seed");
        assert!(check_target_version(Some(&v), &v).is_ok());
    }

    #[test]
    fn mismatch_and_none_rejected() {
        let v = new_target_version(b"seed");
        let err = check_target_version(Some("other"), &v).unwrap_err();
        assert_eq!(err.current, v);
        let err2 = check_target_version(None, &v).unwrap_err();
        assert_eq!(err2.current, v);
    }

    #[test]
    fn mismatch_envelope_fields() {
        let env = version_mismatch_envelope("v1_abc", Some("v1_old"), "demo_doc_write");
        let v = env.to_json();
        assert!(!env.ok);
        assert_eq!(v["error"]["code"], Value::String("TARGET_VERSION_MISMATCH".into()));
        assert_eq!(v["error"]["severity"], Value::String("fatal".into()));
        assert_eq!(v["error"]["recoverable"], Value::Bool(true));
        assert_eq!(v["error"]["retrySameArguments"], Value::Bool(false));
        assert_eq!(
            v["error"]["diagnostics"]["currentTargetVersion"],
            Value::String("v1_abc".into())
        );
        assert_eq!(
            v["error"]["issues"][0]["path"],
            Value::String("/targetVersion".into())
        );
        assert_eq!(
            v["error"]["issues"][0]["code"],
            Value::String("conflict".into())
        );
    }
}
