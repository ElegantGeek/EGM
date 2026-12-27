//! HTTP 接入层：Bearer 鉴权、访问策略（路径/Origin/Host）、并发闸口。
//!
//! 传输层拒绝用 JSON-RPC 风格的正整数应用码（10001 起），字符串语义码放 `data.egmCode`。

use std::pin::Pin;
use std::sync::Arc;
use std::task::{Context, Poll};

use axum::Json;
use axum::body::{Body, Bytes};
use axum::extract::{Request, State};
use axum::http::{HeaderValue, StatusCode, header};
use axum::middleware::Next;
use axum::response::{IntoResponse, Response};
use http_body::{Body as HttpBody, Frame, SizeHint};
use serde_json::json;

use crate::host::{AccessPolicy, ConcurrencyGate, PolicyDeny, TokenVault};

/// 鉴权层共享句柄。
#[derive(Clone)]
pub struct AuthState {
    pub vault: Arc<TokenVault>,
    pub enabled: bool,
    pub allow_anonymous: bool,
}

fn deny_body(code: u32, egm_code: &str, reason: &str) -> Json<serde_json::Value> {
    Json(json!({
        "jsonrpc": "2.0",
        "error": {
            "code": code,
            "message": match code {
                10001 => "Unauthorized: missing or invalid Bearer token",
                10002 => "Forbidden: access policy denied",
                _ => "Service unavailable",
            },
            "data": { "egmCode": egm_code, "reason": reason }
        }
    }))
}

/// 解析 RFC 6750 Bearer 凭据：认证方案大小写不敏感，允许方案与 token 之间多个空格/制表符。
fn parse_bearer(raw: &str) -> Option<String> {
    let raw = raw.trim();
    let mut parts = raw.splitn(2, char::is_whitespace);
    let scheme = parts.next()?;
    let token = parts.next()?.trim();
    if !scheme.eq_ignore_ascii_case("Bearer") || token.is_empty() {
        return None;
    }
    Some(token.to_string())
}

/// Bearer 鉴权层。
pub async fn auth_layer(
    State(state): State<AuthState>,
    request: Request,
    next: Next,
) -> Result<Response, Response> {
    if !state.enabled {
        return Ok(next.run(request).await);
    }
    let candidate = request
        .headers()
        .get(header::AUTHORIZATION)
        .and_then(|v| v.to_str().ok())
        .and_then(parse_bearer);

    let ok = match candidate {
        Some(token) => state.vault.verify(&token),
        None => state.allow_anonymous,
    };

    if ok {
        Ok(next.run(request).await)
    } else {
        let mut response = (
            StatusCode::UNAUTHORIZED,
            deny_body(10001, "PERMISSION_DENIED", "token_rejected"),
        )
            .into_response();
        response
            .headers_mut()
            .insert(header::WWW_AUTHENTICATE, HeaderValue::from_static("Bearer"));
        Err(response)
    }
}

/// 访问策略层（Host 白名单 + 路径白名单 + Origin 白名单；在鉴权层之前执行）。
pub async fn policy_layer(
    State(policy): State<AccessPolicy>,
    request: Request,
    next: Next,
) -> Result<Response, Response> {
    let host = request
        .headers()
        .get(header::HOST)
        .and_then(|v| v.to_str().ok());
    if let Err(deny) = policy.evaluate_host(host) {
        return Err(policy_deny_response(deny));
    }
    let path = request.uri().path().to_string();
    if let Err(deny) = policy.evaluate_path(&path) {
        return Err(policy_deny_response(deny));
    }
    let origin = request
        .headers()
        .get(header::ORIGIN)
        .and_then(|v| v.to_str().ok());
    if let Err(deny) = policy.evaluate_origin(origin) {
        return Err(policy_deny_response(deny));
    }
    Ok(next.run(request).await)
}

fn policy_deny_response(deny: PolicyDeny) -> Response {
    let status = StatusCode::from_u16(deny.status).unwrap_or(StatusCode::FORBIDDEN);
    (status, deny_body(10002, &deny.egm_code, &deny.reason)).into_response()
}

/// 将并发许可绑定到响应体生命周期：axum 中间件返回 `Response` 时工具可能仍在 SSE 流中执行，
/// 若许可在 `next.run().await` 返回时即释放，`maxConcurrent` 只覆盖响应头之前，无法限制工具执行期。
/// 包装响应体并持有许可，直到响应体被消费完 / 连接断开释放，`concurrentRequests` 才能反映真实在途。
struct PermitBody {
    inner: Body,
    _permit: tokio::sync::OwnedSemaphorePermit,
}

impl HttpBody for PermitBody {
    type Data = Bytes;
    type Error = <Body as HttpBody>::Error;

    fn poll_frame(
        mut self: Pin<&mut Self>,
        cx: &mut Context<'_>,
    ) -> Poll<Option<Result<Frame<Self::Data>, Self::Error>>> {
        Pin::new(&mut self.inner).poll_frame(cx)
    }

    fn is_end_stream(&self) -> bool {
        self.inner.is_end_stream()
    }

    fn size_hint(&self) -> SizeHint {
        self.inner.size_hint()
    }
}

/// 并发闸口层：超限返回 503 `UNAVAILABLE`；许可随响应体释放，覆盖工具真实执行期。
pub async fn concurrency_layer(
    State(gate): State<ConcurrencyGate>,
    request: Request,
    next: Next,
) -> Result<Response, Response> {
    match gate.try_acquire() {
        Ok(permit) => {
            let response = next.run(request).await;
            Ok(response.map(|body| {
                Body::new(PermitBody {
                    inner: body,
                    _permit: permit,
                })
            }))
        }
        Err(()) => {
            let response = (
                StatusCode::SERVICE_UNAVAILABLE,
                deny_body(10003, "UNAVAILABLE", "max_concurrent_reached"),
            )
                .into_response();
            Err(response)
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parse_bearer_is_scheme_case_insensitive_and_whitespace_tolerant() {
        assert_eq!(parse_bearer("Bearer abc"), Some("abc".to_string()));
        assert_eq!(parse_bearer("bearer abc"), Some("abc".to_string()));
        assert_eq!(parse_bearer("BEARER   abc"), Some("abc".to_string()));
        assert_eq!(parse_bearer("Bearer\tabc"), Some("abc".to_string()));
        assert_eq!(parse_bearer("  Bearer abc  "), Some("abc".to_string()));
        assert_eq!(parse_bearer("Bearer"), None);
        assert_eq!(parse_bearer("Bearer   "), None);
        assert_eq!(parse_bearer("Basic abc"), None);
        assert_eq!(parse_bearer("Bearerabc"), None);
    }
}
