//! EGM middleware crate：结果信封、分页游标、乐观锁、preview/apply、nextActions、
//! 最小 JSON Schema 校验（契约见 `docs/INTERFACES.md` §1、`docs/SPEC.md` §8）。
//!
//! # 快速上手
//!
//! ```
//! use egm_middleware::{invalid_argument_envelope, validate_args, Envelope};
//! use serde_json::json;
//!
//! let env = Envelope::success(json!({"items": [1, 2, 3]}));
//! assert!(env.ok);
//!
//! let issues = validate_args(
//!     &json!({"type": "object", "properties": {"name": {"type": "string"}}}),
//!     &json!({"name": 42}),
//! );
//! let env = invalid_argument_envelope(issues, 32, 16384);
//! assert!(!env.ok);
//! ```

#![forbid(unsafe_code)]

pub mod envelope;
pub mod next_action;
pub mod optimistic;
pub mod pagination;
pub mod preview;
pub mod schema;

pub use envelope::{
    invalid_argument_envelope, to_call_tool_result, Diagnostics, Envelope, ErrorObject, Issue,
    IssueCode, Severity,
};
pub use next_action::{NextAction, NextActionPurpose};
pub use optimistic::{
    check_target_version, new_target_version, version_mismatch_envelope, VersionMismatch,
};
pub use pagination::{
    decode_cursor, encode_cursor, paginate, query_fingerprint, CursorError, CursorPayload,
    PageInfo, PaginationRequest, PaginateResult,
};
pub use preview::{ChangeItem, PreviewMode, PreviewPlan};
pub use schema::{cap_issues, validate_args};
