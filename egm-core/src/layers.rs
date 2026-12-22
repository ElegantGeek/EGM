//! HTTP 中间件层：Bearer 鉴权、访问策略（路径/Origin）、并发闸口。
//!
//! 错误信封对齐 SPEC §12.7 / §13.3：传输层拒绝用正整数应用码（10001 起），
//! 字符串语义码放 `data.egmCode`。

use std::sync::Arc;

use axum::extract::{ConnectInfo, Request, State};
use axum::http::{HeaderValue, StatusCode, header};
use axum::middleware::Next;
use axum::response::{IntoResponse, Response};
use axum::Json;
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

/// Bearer 鉴权层。
pub async fn auth_layer(State(state): State<AuthState>, request: Request, next: Next) -> Result<Response, Response> {
    if !state.enabled {
        return Ok(next.run(request).await);
    }
    let candidate = request
        .headers()
        .get(header::AUTHORIZATION)
        .and_then(|v| v.to_str().ok())
        .and_then(|v| v.strip_prefix("Bearer "))
        .map(|c| c.to_string());

    let ok = match candidate {
        Some(token) => state.vault.verify(&token),
        None => state.allow_anonymous,
    };

    if ok {
        Ok(next.run(request).await)
    } else {
        let mut response = (StatusCode::UNAUTHORIZED, deny_body(10001, "PERMISSION_DENIED", "token_rejected")).into_response();
        response.headers_mut().insert(header::WWW_AUTHENTICATE, HeaderValue::from_static("Bearer"));
        Err(response)
    }
}

/// 访问策略层（Host 白名单 + 路径白名单 + Origin 白名单；在鉴权层之前执行）。
pub async fn policy_layer(
    State(policy): State<AccessPolicy>,
    request: Request,
    next: Next,
) -> Result<Response, Response> {
    let host = request.headers().get(header::HOST).and_then(|v| v.to_str().ok());
    if let Err(deny) = policy.evaluate_host(host) {
        return Err(policy_deny_response(deny));
    }
    let path = request.uri().path().to_string();
    if let Err(deny) = policy.evaluate_path(&path) {
        return Err(policy_deny_response(deny));
    }
    let origin = request.headers().get(header::ORIGIN).and_then(|v| v.to_str().ok());
    if let Err(deny) = policy.evaluate_origin(origin) {
        return Err(policy_deny_response(deny));
    }
    Ok(next.run(request).await)
}

fn policy_deny_response(deny: PolicyDeny) -> Response {
    let status = StatusCode::from_u16(deny.status).unwrap_or(StatusCode::FORBIDDEN);
    (status, deny_body(10002, &deny.egm_code, &deny.reason)).into_response()
}

/// 并发闸口层：超限返回 503 `UNAVAILABLE`。
pub async fn concurrency_layer(
    State(gate): State<ConcurrencyGate>,
    request: Request,
    next: Next,
) -> Result<Response, Response> {
    match gate.try_acquire() {
        Ok(_permit) => Ok(next.run(request).await),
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

/// 取连接信息（若启用了 ConnectInfo），用于审计来源。
#[allow(dead_code)]
pub fn client_info(request: &Request) -> Option<String> {
    request
        .extensions()
        .get::<ConnectInfo<std::net::SocketAddr>>()
        .map(|ci| ci.ip().to_string())
}
