//! 纯配置数据类型（始终编译；具体实现模块按 Cargo feature 启用）。
//!
//! TLS / JWT / RBAC / 限流 / 审计的实现分别由 `tls` / `jwt` / `rbac` / `rate-limit` /
//! `audit` feature 控制；禁用 feature 时配置结构仍可用于解析与「功能未编译」校验。

/// 审计配置。
#[derive(Debug, Clone)]
pub struct AuditConfig {
    /// 是否启用入队；未启用时 `record` 仍分配序号但不进内存队列、不落盘。
    pub enabled: bool,
    /// 环形队列容量；超出后丢弃最旧记录。
    pub capacity: usize,
    /// 追加落盘路径（JSONL，每行一条）；写失败被忽略，不 panic。
    pub persist_path: Option<String>,
}

impl Default for AuditConfig {
    fn default() -> Self {
        Self {
            enabled: false,
            capacity: 256,
            persist_path: None,
        }
    }
}

/// JWT 签名算法。
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum JwtAlgorithm {
    /// HMAC-SHA256（对称）。
    Hs256,
    /// RSA PKCS#1 v1.5 SHA-256（公钥 SPKI PEM）。
    Rs256,
    /// ECDSA P-256 SHA-256（签名为 64 字节 r||s）。
    Es256,
}

impl JwtAlgorithm {
    /// 大小写不敏感解析 `"HS256"` / `"RS256"` / `"ES256"`；其余返回 `None`。
    pub fn parse(s: &str) -> Option<Self> {
        match s.to_ascii_uppercase().as_str() {
            "HS256" => Some(Self::Hs256),
            "RS256" => Some(Self::Rs256),
            "ES256" => Some(Self::Es256),
            _ => None,
        }
    }

    /// 算法标准名。
    pub fn as_str(&self) -> &'static str {
        match self {
            Self::Hs256 => "HS256",
            Self::Rs256 => "RS256",
            Self::Es256 => "ES256",
        }
    }
}

/// JWT 校验配置。
#[derive(Debug, Clone)]
pub struct JwtConfig {
    /// 是否启用 JWT 校验；未启用时调用方仍可显式调用 [`verify_jwt`]。
    pub enabled: bool,
    /// 期望的签名算法；header.alg 必须与之相等。
    pub algorithm: JwtAlgorithm,
    /// HS256 对称密钥。
    pub secret: Option<String>,
    /// RS256 / ES256 公钥（SPKI PEM）。
    pub public_key_pem: Option<String>,
    /// 期望 iss（可选）。
    pub issuer: Option<String>,
    /// 期望 aud（可选；字符串或字符串数组任一匹配即可）。
    pub audience: Option<String>,
    /// 时间宽限（秒）。
    pub leeway_secs: u64,
    /// 携带作用域列表的 claim 名。
    pub scope_claim: String,
}

impl Default for JwtConfig {
    fn default() -> Self {
        Self {
            enabled: false,
            algorithm: JwtAlgorithm::Hs256,
            secret: None,
            public_key_pem: None,
            issuer: None,
            audience: None,
            leeway_secs: 30,
            scope_claim: "scope".to_string(),
        }
    }
}

/// 限流配置。
#[derive(Debug, Clone, Copy, PartialEq)]
pub struct RateLimitConfig {
    /// 是否启用限流；未启用时 [`RateLimiter::check`] 恒放行。
    pub enabled: bool,
    /// 每秒补充令牌数（令牌 / 秒）。
    pub requests_per_second: f64,
    /// 桶容量（突发上限）；`0` 视为 `max(1, ceil(rps))`。
    pub burst: u32,
}

impl Default for RateLimitConfig {
    fn default() -> Self {
        Self {
            enabled: false,
            requests_per_second: 0.0,
            burst: 0,
        }
    }
}

/// 客户端证书认证模式。
#[derive(Debug, Clone, Copy, PartialEq, Eq, Default)]
pub enum ClientAuthMode {
    /// 不要求客户端证书（`NoClientAuth`）。
    #[default]
    None,
    /// 提供客户端证书则校验，不提供也放行（`allow_unauthenticated`）。
    Optional,
    /// 必须提供并校验客户端证书。
    Require,
}

impl ClientAuthMode {
    /// 大小写不敏感解析：`none` / `optional` / `require`。
    pub fn parse(s: &str) -> Option<Self> {
        match s.to_ascii_lowercase().as_str() {
            "none" => Some(Self::None),
            "optional" => Some(Self::Optional),
            "require" => Some(Self::Require),
            _ => None,
        }
    }

    /// 模式标准名。
    pub fn as_str(&self) -> &'static str {
        match self {
            Self::None => "none",
            Self::Optional => "optional",
            Self::Require => "require",
        }
    }
}

/// TLS 服务端配置。
#[derive(Debug, Clone, Default)]
pub struct TlsConfig {
    /// 是否启用 TLS。
    pub enabled: bool,
    /// 证书链 PEM 文件路径（首块为叶子证书，后续为中间 CA）。
    pub cert_path: Option<String>,
    /// 私钥 PEM 文件路径（PKCS#8 / SEC1 / PKCS#1 均可）。
    pub key_path: Option<String>,
    /// 客户端 CA 证书 PEM 文件路径（`client_auth != None` 时必填）。
    pub client_ca_path: Option<String>,
    /// 客户端证书认证模式。
    pub client_auth: ClientAuthMode,
}
