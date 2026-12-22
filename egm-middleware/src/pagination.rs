//! 分页游标约定（SPEC §8.2）：offset/limit/fingerprint 不透明游标。

use base64::engine::general_purpose::URL_SAFE_NO_PAD;
use base64::Engine;
use serde::{Deserialize, Serialize};
use serde_json::{json, Value};
use sha2::{Digest, Sha256};

/// 分页请求入参。
#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct PaginationRequest {
    /// 上一页返回的不透明游标；首页省略。
    #[serde(default)]
    pub cursor: Option<String>,
    /// 本页期望条数；省略取服务端默认值。
    #[serde(default)]
    pub limit: Option<u32>,
}

impl PaginationRequest {
    pub fn from_args(args: &Value) -> Self {
        match args {
            Value::Object(map) => Self {
                cursor: map
                    .get("cursor")
                    .and_then(|v| v.as_str())
                    .map(String::from),
                limit: map
                    .get("limit")
                    .and_then(|v| v.as_u64())
                    .map(|n| n as u32),
            },
            _ => Self::default(),
        }
    }
}

/// 本页分页信息。
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PageInfo {
    /// 下一页游标；无下一页为 `None`。
    pub cursor: Option<String>,
    /// 是否还有下一页。
    pub has_more: bool,
    /// 是否存在未完成/未覆盖的范围（为真时不得视为已查完）。
    pub incomplete: bool,
    /// 本页实际采用的上限。
    pub limit: u32,
}

/// 切片分页结果。
#[derive(Debug, Clone, PartialEq)]
pub struct PaginateResult<T: PartialEq> {
    /// 本页条目。
    pub items: Vec<T>,
    /// 分页信息。
    pub page: PageInfo,
}

/// 游标载荷（不透明，仅经编码串对外暴露）。
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct CursorPayload {
    /// 偏移量。
    pub offset: usize,
    /// 冻结的页上限。
    pub limit: u32,
    /// 查询条件指纹。
    pub fingerprint: String,
}

/// 游标错误。
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum CursorError {
    /// 编码串损坏 / JSON 解析失败。
    Malformed,
    /// 查询条件指纹已变化（参数冻结约定被破坏）。
    QueryChanged,
    /// 显式指定了与首页不同的 limit。
    LimitChanged,
}

fn normalize(value: &Value, exclude: &[&str]) -> Value {
    match value {
        Value::Object(map) => {
            let mut entries: Vec<(String, Value)> = map
                .iter()
                .filter(|(k, _)| !exclude.contains(&k.as_str()))
                .map(|(k, v)| (k.clone(), normalize(v, exclude)))
                .collect();
            entries.sort_by(|a, b| a.0.cmp(&b.0));
            Value::Object(entries.into_iter().collect())
        }
        Value::Array(arr) => Value::Array(arr.iter().map(|v| normalize(v, exclude)).collect()),
        _ => value.clone(),
    }
}

/// 查询参数指纹：去掉 exclude 字段后对规范化 JSON 求 SHA-256，取前 16 hex。
pub fn query_fingerprint(args: &Value, exclude: &[&str]) -> String {
    let norm = normalize(args, exclude);
    let bytes = serde_json::to_vec(&norm).unwrap_or_default();
    let hash = Sha256::digest(bytes);
    hash.iter().take(8).map(|b| format!("{:02x}", b)).collect()
}

/// 编码游标：base64url（无 padding）的 JSON 载荷。
pub fn encode_cursor(offset: usize, limit: u32, fingerprint: &str) -> String {
    let payload = json!({ "offset": offset, "limit": limit, "fingerprint": fingerprint });
    let bytes = serde_json::to_vec(&payload).unwrap_or_default();
    URL_SAFE_NO_PAD.encode(bytes)
}

/// 解码游标；非法串返回 `CursorError::Malformed`。
pub fn decode_cursor(cursor: &str) -> Result<CursorPayload, CursorError> {
    let bytes = URL_SAFE_NO_PAD
        .decode(cursor.trim())
        .map_err(|_| CursorError::Malformed)?;
    let value: Value = serde_json::from_slice(&bytes).map_err(|_| CursorError::Malformed)?;
    let offset = value
        .get("offset")
        .and_then(|v| v.as_u64())
        .ok_or(CursorError::Malformed)? as usize;
    let limit = value
        .get("limit")
        .and_then(|v| v.as_u64())
        .ok_or(CursorError::Malformed)? as u32;
    let fingerprint = value
        .get("fingerprint")
        .and_then(|v| v.as_str())
        .ok_or(CursorError::Malformed)?
        .to_string();
    Ok(CursorPayload {
        offset,
        limit,
        fingerprint,
    })
}

/// 切片分页。
///
/// - limit 取 `req.limit` 或 `default_limit`，clamp 到 `[1, max_limit]`。
/// - 有 cursor：解码后指纹不匹配 → `QueryChanged`；请求显式给了不同 limit → `LimitChanged`。
/// - `has_more = end < items.len()`；为真时 `page.cursor` 为下一页游标，否则 `None`。
pub fn paginate<T: Clone + PartialEq>(
    items: &[T],
    req: &PaginationRequest,
    fingerprint: &str,
    default_limit: u32,
    max_limit: u32,
) -> Result<PaginateResult<T>, CursorError> {
    let raw_limit = req.limit.unwrap_or(default_limit);
    let limit = raw_limit.clamp(1, max_limit.max(1));

    let offset = match &req.cursor {
        None => 0usize,
        Some(cursor) => {
            let payload = decode_cursor(cursor)?;
            if payload.fingerprint != fingerprint {
                return Err(CursorError::QueryChanged);
            }
            if req.limit.is_some() && payload.limit != raw_limit {
                return Err(CursorError::LimitChanged);
            }
            payload.offset
        }
    };

    let start = offset.min(items.len());
    let end = (start + limit as usize).min(items.len());
    let page_items: Vec<T> = items[start..end].to_vec();
    let has_more = end < items.len();
    let next_cursor = if has_more {
        Some(encode_cursor(end, limit, fingerprint))
    } else {
        None
    };

    Ok(PaginateResult {
        items: page_items,
        page: PageInfo {
            cursor: next_cursor,
            has_more,
            incomplete: false,
            limit,
        },
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    fn items() -> Vec<u32> {
        (0..10).collect()
    }

    #[test]
    fn first_page_and_last_page_no_cursor() {
        let fp = query_fingerprint(&json!({"q": "x"}), &["cursor", "limit"]);
        let req = PaginationRequest {
            cursor: None,
            limit: Some(4),
        };
        let r = paginate(&items(), &req, &fp, 50, 100).unwrap();
        assert_eq!(r.items, vec![0, 1, 2, 3]);
        assert!(r.page.has_more);
        let cursor = r.page.cursor.unwrap();

        let req2 = PaginationRequest {
            cursor: Some(cursor),
            limit: Some(4),
        };
        let r2 = paginate(&items(), &req2, &fp, 50, 100).unwrap();
        assert_eq!(r2.items, vec![4, 5, 6, 7]);
        assert!(r2.page.has_more);

        let req3 = PaginationRequest {
            cursor: Some(r2.page.cursor.unwrap()),
            limit: Some(4),
        };
        let r3 = paginate(&items(), &req3, &fp, 50, 100).unwrap();
        assert_eq!(r3.items, vec![8, 9]);
        assert!(!r3.page.has_more);
        assert!(r3.page.cursor.is_none());
    }

    #[test]
    fn default_limit_and_clamp() {
        let fp = query_fingerprint(&json!({"q": "x"}), &["cursor", "limit"]);
        let req = PaginationRequest::default();
        let r = paginate(&items(), &req, &fp, 3, 5).unwrap();
        assert_eq!(r.page.limit, 3);
        assert_eq!(r.items.len(), 3);

        let req_big = PaginationRequest {
            cursor: None,
            limit: Some(1000),
        };
        let r2 = paginate(&items(), &req_big, &fp, 50, 5).unwrap();
        assert_eq!(r2.page.limit, 5);
    }

    #[test]
    fn fingerprint_stable_key_order() {
        let a = query_fingerprint(&json!({"b": 1, "a": 2}), &["cursor"]);
        let b = query_fingerprint(&json!({"a": 2, "b": 1}), &["cursor"]);
        assert_eq!(a, b);
    }

    #[test]
    fn malformed_cursor() {
        let req = PaginationRequest {
            cursor: Some("!!!not-base64-json!!!".into()),
            limit: None,
        };
        let fp = query_fingerprint(&json!({"q": "x"}), &["cursor", "limit"]);
        assert_eq!(
            paginate(&items(), &req, &fp, 50, 100),
            Err(CursorError::Malformed)
        );
    }

    #[test]
    fn query_changed() {
        let fp1 = query_fingerprint(&json!({"q": "x"}), &["cursor", "limit"]);
        let cursor = encode_cursor(4, 4, &fp1);
        let fp2 = query_fingerprint(&json!({"q": "y"}), &["cursor", "limit"]);
        let req = PaginationRequest {
            cursor: Some(cursor),
            limit: Some(4),
        };
        assert_eq!(
            paginate(&items(), &req, &fp2, 50, 100),
            Err(CursorError::QueryChanged)
        );
    }

    #[test]
    fn limit_changed() {
        let fp = query_fingerprint(&json!({"q": "x"}), &["cursor", "limit"]);
        let cursor = encode_cursor(4, 4, &fp);
        let req = PaginationRequest {
            cursor: Some(cursor),
            limit: Some(8),
        };
        assert_eq!(
            paginate(&items(), &req, &fp, 50, 100),
            Err(CursorError::LimitChanged)
        );
    }

    #[test]
    fn encode_decode_roundtrip() {
        let c = encode_cursor(12, 7, "abc");
        let p = decode_cursor(&c).unwrap();
        assert_eq!(p.offset, 12);
        assert_eq!(p.limit, 7);
        assert_eq!(p.fingerprint, "abc");
        assert_eq!(decode_cursor("bad"), Err(CursorError::Malformed));
    }
}
