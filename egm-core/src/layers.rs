//! HTTP 接入层：访问策略、审计、Bearer 鉴权（静态 token / RBAC 主体 / JWT）、
//! RPC 级 RBAC、限流、并发闸口（0.10.0 企业级扩展）。
//!
//! 传输层拒绝用 JSON-RPC 风格的正整数应用码（10001 起）：
//! `10001` 未认证、`10002` 被拒绝（策略 / RBAC 缺 scope）、`10003` 服务不可用（并发已满）、
//! `10004` 触发限流、`10005` 请求体过大；字符串语义码放 `data.egmCode`。
//!
//! 层的顺序（外 → 内）：审计 → 策略 → 鉴权 → RBAC → 限流 → 并发 → MCP 服务。
//! 审计层最外层，记录包括策略拒绝在内的全部 HTTP 结果；通过响应扩展 [`AuthIdentity`] 拿到主体指纹
//! （绝不记录明文 token）。OAuth 受保护资源元数据端点单独挂策略 + 审计层，不经鉴权 / RBAC / 限流 / 并发。

use std::pin::Pin;
use std::sync::Arc;
use std::task::{Context, Poll};
#[cfg(feature = "rate-limit")]
use std::time::Duration;
#[cfg(feature = "audit")]
use std::time::Instant;

use axum::Json;
use axum::body::{Body, Bytes};
use axum::extract::{Request, State};
use axum::http::{HeaderValue, StatusCode, header};
use axum::middleware::Next;
use axum::response::{IntoResponse, Response};
use http_body::{Body as HttpBody, Frame, SizeHint};
use serde_json::{Value, json};

#[cfg(feature = "metrics")]
use crate::host::ServerMetrics;
#[cfg(feature = "jwt")]
use crate::host::verify_jwt;
use crate::host::{AccessPolicy, ConcurrencyGate, PolicyDeny, TokenVault, token_fingerprint};
#[cfg(feature = "audit")]
use crate::host::{AuditEntry, AuditLog};
#[cfg(feature = "rbac")]
use crate::host::{PrincipalStore, required_scope_for_rpc_method};
#[cfg(feature = "rate-limit")]
use crate::host::{RateLimitConfig, RateLimiter};

/// RBAC 校验读取请求体时的上限（与 rmcp 默认请求体上限一致）。
#[cfg(feature = "rbac")]
const MAX_RBAC_BODY_BYTES: usize = 4 * 1024 * 1024;

/// 观测状态（指标 + 审计），由审计层与其它层共享。
#[derive(Clone)]
pub struct ObservabilityState {
    #[cfg(feature = "metrics")]
    pub metrics: Arc<ServerMetrics>,
    #[cfg(feature = "audit")]
    pub audit: Arc<AuditLog>,
}

/// 鉴权层共享句柄。
#[derive(Clone)]
pub struct AuthState {
    pub vault: Arc<TokenVault>,
    pub enabled: bool,
    pub allow_anonymous: bool,
    /// RBAC 静态主体（摘要比对，不存明文）。
    #[cfg(feature = "rbac")]
    pub principals: Arc<PrincipalStore>,
    /// JWT 校验配置。
    pub jwt: crate::host::JwtConfig,
    /// OAuth 受保护资源元数据路径（配置后 401 会带 `resource_metadata`）。
    pub resource_metadata_path: Option<String>,
    pub observability: ObservabilityState,
}

/// 认证主体身份：鉴权层成功后同时写入请求扩展（供内层 RBAC / 限流读取）与响应扩展（供外层审计读取）。
#[derive(Clone, Debug)]
pub struct AuthIdentity {
    /// 主体名（`default` / 静态主体 name / JWT `sub`）。
    pub principal: String,
    /// token 的 SHA-256 指纹（`sha256:<12 hex>`），不泄露明文。
    pub fingerprint: String,
    /// 是否全权（`*`）。
    pub full_access: bool,
    /// 已授予的 scope。
    pub scopes: Vec<String>,
}

impl AuthIdentity {
    fn allows(&self, scope: &str) -> bool {
        self.full_access
            || self.scopes.iter().any(|s| {
                s == "*"
                    || s == scope
                    || s.strip_suffix(":*")
                        .is_some_and(|prefix| scope.starts_with(&format!("{prefix}:")))
            })
    }
}

/// 拒绝响应体内的 `data` 附带信息（审计层用于 detail）。
#[derive(Clone, Debug)]
pub struct DenyReason(pub String);

fn deny_body(code: u32, egm_code: &str, reason: &str) -> Json<Value> {
    Json(json!({
        "jsonrpc": "2.0",
        "error": {
            "code": code,
            "message": match code {
                10001 => "Unauthorized: missing or invalid Bearer token",
                10002 => "Forbidden: access denied",
                10003 => "Service unavailable",
                10004 => "Too Many Requests: rate limit exceeded",
                10005 => "Payload too large",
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

fn unauthorized(state: &AuthState, reason: &str) -> Response {
    #[cfg(feature = "metrics")]
    state.observability.metrics.record_auth_failure();
    let mut response = (
        StatusCode::UNAUTHORIZED,
        deny_body(10001, "PERMISSION_DENIED", reason),
    )
        .into_response();
    let header_value = match &state.resource_metadata_path {
        Some(path) => format!("Bearer resource_metadata=\"{path}\""),
        None => "Bearer".to_string(),
    };
    if let Ok(value) = HeaderValue::from_str(&header_value) {
        response
            .headers_mut()
            .insert(header::WWW_AUTHENTICATE, value);
    }
    response
        .extensions_mut()
        .insert(DenyReason(reason.to_string()));
    response
}

/// Bearer 鉴权层：静态 token（全权主体 `default`）→ RBAC 静态主体 → JWT Bearer。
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

    let Some(token) = candidate else {
        if state.allow_anonymous {
            return Ok(next.run(request).await);
        }
        return Err(unauthorized(&state, "missing_bearer"));
    };

    let fingerprint = token_fingerprint(&token);
    let mut identity: Option<AuthIdentity> = None;
    if state.vault.verify(&token) {
        identity = Some(AuthIdentity {
            principal: "default".to_string(),
            fingerprint: fingerprint.clone(),
            full_access: true,
            scopes: vec!["*".to_string()],
        });
    }
    #[cfg(feature = "rbac")]
    if identity.is_none() {
        if let Some(principal) = state.principals.authenticate(&token) {
            identity = Some(AuthIdentity {
                principal: principal.name.clone(),
                fingerprint: fingerprint.clone(),
                full_access: principal.has_full_access(),
                scopes: principal.scopes.clone(),
            });
        }
    }
    #[cfg(feature = "jwt")]
    if identity.is_none() && state.jwt.enabled {
        let now_secs = std::time::SystemTime::now()
            .duration_since(std::time::UNIX_EPOCH)
            .map(|d| d.as_secs())
            .unwrap_or(0);
        match verify_jwt(&token, &state.jwt, now_secs) {
            Ok(claims) => {
                let full = claims.scopes.iter().any(|s| s == "*");
                identity = Some(AuthIdentity {
                    principal: claims.subject,
                    fingerprint,
                    full_access: full,
                    scopes: claims.scopes,
                });
            }
            Err(err) => {
                return Err(unauthorized(&state, &err));
            }
        }
    }
    let Some(identity) = identity else {
        return Err(unauthorized(&state, "token_rejected"));
    };

    // 主体身份写入请求扩展，供内层 RBAC / 限流层读取；响应也保留一份供审计层记录。
    let mut request = request;
    request.extensions_mut().insert(identity.clone());
    let mut response = next.run(request).await;
    response.extensions_mut().insert(identity);
    Ok(response)
}

/// RPC 级 RBAC：解析 JSON-RPC `method`，按 scope 映射校验主体权限；无权限返回 403。
#[cfg(feature = "rbac")]
pub async fn rbac_layer(
    State(state): State<ObservabilityState>,
    request: Request,
    next: Next,
) -> Result<Response, Response> {
    let identity = request.extensions().get::<AuthIdentity>().cloned();
    let Some(identity) = identity else {
        return Ok(next.run(request).await);
    };
    if identity.full_access {
        return Ok(next.run(request).await);
    }
    let (parts, body) = request.into_parts();
    let bytes = match axum::body::to_bytes(body, MAX_RBAC_BODY_BYTES).await {
        Ok(bytes) => bytes,
        Err(_) => {
            let response = (
                StatusCode::PAYLOAD_TOO_LARGE,
                deny_body(10005, "PAYLOAD_TOO_LARGE", "body_too_large"),
            )
                .into_response();
            return Err(response);
        }
    };
    // 安全默认：非全权主体只允许处理空的 GET/SSE 或合法 JSON-RPC 对象；
    // 非 JSON、非对象（含 JSON-RPC batch 数组）或缺 `method` 直接拒绝，避免 fail-open。
    if !bytes.is_empty() {
        let reject = |reason: &str| -> Response {
            let mut response = (
                StatusCode::BAD_REQUEST,
                deny_body(10002, "PERMISSION_DENIED", reason),
            )
                .into_response();
            response
                .extensions_mut()
                .insert(DenyReason(reason.to_string()));
            response
        };
        let value: Value = match serde_json::from_slice(&bytes) {
            Ok(v) => v,
            Err(_) => return Err(reject("invalid_json_body")),
        };
        let Some(object) = value.as_object() else {
            return Err(reject("invalid_request_body"));
        };
        let Some(method) = object.get("method").and_then(|m| m.as_str()) else {
            return Err(reject("missing_method"));
        };
        if let Some(scope) = required_scope_for_rpc_method(method) {
            if !identity.allows(scope) {
                #[cfg(feature = "metrics")]
                state.metrics.record_rbac_denied();
                let reason = format!("scope_required:{scope}");
                let mut response = (
                    StatusCode::FORBIDDEN,
                    deny_body(10002, "PERMISSION_DENIED", &reason),
                )
                    .into_response();
                response.extensions_mut().insert(DenyReason(reason));
                return Err(response);
            }
        }
    }
    let request = Request::from_parts(parts, Body::from(bytes));
    Ok(next.run(request).await)
}

/// 限流层共享句柄。
#[cfg(feature = "rate-limit")]
#[derive(Clone)]
pub struct RateLimitState {
    pub limiter: RateLimiter,
    pub per_token: bool,
    pub config: RateLimitConfig,
    pub observability: ObservabilityState,
}

/// 限流层：令牌桶（按主体指纹分桶或全局共享），超限返回 429 + `10004 RATE_LIMITED`。
#[cfg(feature = "rate-limit")]
pub async fn rate_limit_layer(
    State(state): State<RateLimitState>,
    request: Request,
    next: Next,
) -> Result<Response, Response> {
    if !state.limiter.enabled() {
        return Ok(next.run(request).await);
    }
    let key = if state.per_token {
        request
            .extensions()
            .get::<AuthIdentity>()
            .map(|id| id.fingerprint.clone())
            .unwrap_or_else(|| "anonymous".to_string())
    } else {
        "global".to_string()
    };
    match state.limiter.check(&key) {
        Ok(()) => Ok(next.run(request).await),
        Err(retry_after_ms) => {
            #[cfg(feature = "metrics")]
            state.observability.metrics.record_rate_limited();
            let retry_after_secs = retry_after_ms
                .div_ceil(1000)
                .max(1)
                .min(MAX_RETRY_AFTER.as_secs());
            let reason = format!("retry_after_ms:{retry_after_ms}");
            let mut response = (
                StatusCode::TOO_MANY_REQUESTS,
                deny_body(10004, "RATE_LIMITED", &reason),
            )
                .into_response();
            if let Ok(value) = HeaderValue::from_str(&retry_after_secs.to_string()) {
                response.headers_mut().insert(header::RETRY_AFTER, value);
            }
            response.extensions_mut().insert(DenyReason(reason));
            Err(response)
        }
    }
}

/// 审计层（最外层，覆盖所有拒绝与放行路径）：成功/失败都记一条 HTTP 级审计。
#[cfg(feature = "audit")]
pub async fn audit_layer(
    State(state): State<ObservabilityState>,
    request: Request,
    next: Next,
) -> Response {
    #[cfg(feature = "metrics")]
    state.metrics.record_http_request();
    let started = Instant::now();
    let http_method = request.method().as_str().to_string();
    let path = request.uri().path().to_string();
    let response = next.run(request).await;
    let status = response.status();
    let identity = response.extensions().get::<AuthIdentity>().cloned();
    let deny = response
        .extensions()
        .get::<DenyReason>()
        .map(|d| d.0.clone());
    let outcome = match status.as_u16() {
        200..=299 => "ok",
        401 | 403 => "denied",
        429 => "rate_limited",
        503 => "unavailable",
        _ => "error",
    };
    state.audit.record(AuditEntry {
        seq: 0,
        ts_ms: 0,
        kind: "http".to_string(),
        outcome: outcome.to_string(),
        status: Some(status.as_u16()),
        method: Some(http_method),
        path: Some(path),
        tool: None,
        principal: identity.map(|id| id.fingerprint),
        detail: deny,
        duration_ms: started.elapsed().as_millis() as u64,
    });
    response
}

/// 访问策略层（Host 白名单 + 路径白名单 + Origin 白名单；位于审计层内层，拒绝也会被审计）。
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
    let reason = format!("{}:{}", deny.egm_code, deny.reason);
    let mut response = (status, deny_body(10002, &deny.egm_code, &deny.reason)).into_response();
    response.extensions_mut().insert(DenyReason(reason));
    response
}

/// OAuth 受保护资源元数据状态（RFC 9728）。
#[cfg(feature = "oauth")]
#[derive(Clone)]
pub struct OAuthMetadataState {
    pub resource: String,
    pub authorization_servers: Vec<String>,
    pub scopes_supported: Vec<String>,
}

/// `GET /.well-known/oauth-protected-resource` 处理器。
#[cfg(feature = "oauth")]
pub async fn oauth_protected_resource(State(state): State<OAuthMetadataState>) -> Json<Value> {
    Json(json!({
        "resource": state.resource,
        "authorization_servers": state.authorization_servers,
        "scopes_supported": state.scopes_supported,
        "bearer_methods_supported": ["header"],
    }))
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
            let mut response = (
                StatusCode::SERVICE_UNAVAILABLE,
                deny_body(10003, "UNAVAILABLE", "max_concurrent_reached"),
            )
                .into_response();
            response
                .extensions_mut()
                .insert(DenyReason("max_concurrent_reached".to_string()));
            Err(response)
        }
    }
}

/// 供测试/诊断使用的限流重试等待上限。
#[cfg(feature = "rate-limit")]
pub const MAX_RETRY_AFTER: Duration = Duration::from_secs(3600);

#[cfg(test)]
mod tests {
    use super::*;
    #[cfg(feature = "rbac")]
    use crate::host::Principal;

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

    #[test]
    fn identity_scope_matching() {
        let reader = AuthIdentity {
            principal: "reader".into(),
            fingerprint: "sha256:000000000000".into(),
            full_access: false,
            scopes: vec!["tools:list".into(), "tools:*".into()],
        };
        assert!(reader.allows("tools:call"));
        assert!(!reader.allows("resources:read"));
        let admin = AuthIdentity {
            principal: "default".into(),
            fingerprint: "sha256:111111111111".into(),
            full_access: true,
            scopes: vec!["*".into()],
        };
        assert!(admin.allows("anything:at:all"));
        #[cfg(feature = "rbac")]
        {
            let p = Principal {
                name: "r".into(),
                scopes: vec!["tools:*".into()],
            };
            assert!(p.allows("tools:call"));
        }
    }

    #[test]
    fn deny_body_carries_egm_code_and_reason() {
        let body = deny_body(10004, "RATE_LIMITED", "retry_after_ms:500");
        let v: Value = body.0;
        assert_eq!(v["error"]["code"], json!(10004));
        assert_eq!(v["error"]["data"]["egmCode"], json!("RATE_LIMITED"));
        assert_eq!(v["error"]["data"]["reason"], json!("retry_after_ms:500"));
    }
}
