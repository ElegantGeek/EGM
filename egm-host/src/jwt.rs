//! JWT 校验：HS256 / RS256 / ES256，基于 ring 实现，不引入外部 JWT crate。
//!
//! 错误串使用稳定前缀，便于上层按类别映射：
//! `jwt_malformed` / `jwt_unsupported_alg` / `jwt_bad_signature` /
//! `jwt_expired` / `jwt_not_yet_valid` / `jwt_bad_issuer` / `jwt_bad_audience` /
//! `jwt_missing_key` / `jwt_invalid_key`。

use base64::Engine;
use base64::engine::general_purpose::URL_SAFE_NO_PAD;
use ring::hmac;
use ring::signature::{ECDSA_P256_SHA256_FIXED, RSA_PKCS1_2048_8192_SHA256, UnparsedPublicKey};
use serde_json::Value;
use subtle::ConstantTimeEq;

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

/// 校验通过后的主体声明。
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct JwtClaims {
    /// 主体标识（`sub` claim；缺失时为空串）。
    pub subject: String,
    /// 作用域列表（来自 `scope_claim` 指定的 claim）。
    pub scopes: Vec<String>,
}

/// 解析 SPKI PEM 为 DER 公钥字节；PEM 解析失败返回 `jwt_invalid_key`。
fn decode_spki_pem(pem: &str) -> Result<Vec<u8>, String> {
    let blocks = pem::parse_many(pem.as_bytes()).map_err(|_| "jwt_invalid_key".to_string())?;
    let block = blocks.first().ok_or("jwt_invalid_key")?;
    Ok(block.contents().to_vec())
}

fn verify_hs256(msg: &str, signature: &[u8], secret: Option<&str>) -> Result<(), String> {
    let secret = secret.ok_or("jwt_missing_key")?;
    let key = hmac::Key::new(hmac::HMAC_SHA256, secret.as_bytes());
    let tag = hmac::sign(&key, msg.as_bytes());
    if tag.as_ref().ct_eq(signature).into() {
        Ok(())
    } else {
        Err("jwt_bad_signature".to_string())
    }
}

fn verify_rs256(msg: &str, signature: &[u8], pem: Option<&str>) -> Result<(), String> {
    let pem = pem.ok_or("jwt_missing_key")?;
    let spki = decode_spki_pem(pem)?;
    let public_key = UnparsedPublicKey::new(&RSA_PKCS1_2048_8192_SHA256, spki);
    public_key
        .verify(msg.as_bytes(), signature)
        .map_err(|_| "jwt_bad_signature".to_string())
}

fn verify_es256(msg: &str, signature: &[u8], pem: Option<&str>) -> Result<(), String> {
    let pem = pem.ok_or("jwt_missing_key")?;
    let spki = decode_spki_pem(pem)?;
    if signature.len() != 64 {
        return Err("jwt_bad_signature".to_string());
    }
    let public_key = UnparsedPublicKey::new(&ECDSA_P256_SHA256_FIXED, spki);
    public_key
        .verify(msg.as_bytes(), signature)
        .map_err(|_| "jwt_bad_signature".to_string())
}

/// 从 scope claim 提取作用域：空格分隔字符串，或字符串数组；缺省返回空。
fn extract_scopes(value: Option<&Value>) -> Vec<String> {
    match value {
        Some(Value::String(s)) => s.split_whitespace().map(String::from).collect(),
        Some(Value::Array(arr)) => arr
            .iter()
            .filter_map(|item| item.as_str().map(String::from))
            .collect(),
        _ => Vec::new(),
    }
}

/// 校验 JWT，返回主体声明；`now_secs` 为当前 Unix 时间戳（秒）。
pub fn verify_jwt(token: &str, cfg: &JwtConfig, now_secs: u64) -> Result<JwtClaims, String> {
    let parts: Vec<&str> = token.split('.').collect();
    if parts.len() != 3 {
        return Err("jwt_malformed".to_string());
    }
    let (header_b64, payload_b64, signature_b64) = (parts[0], parts[1], parts[2]);

    let header_bytes = URL_SAFE_NO_PAD
        .decode(header_b64)
        .map_err(|_| "jwt_malformed".to_string())?;
    let header: Value =
        serde_json::from_slice(&header_bytes).map_err(|_| "jwt_malformed".to_string())?;
    let alg_str = header
        .get("alg")
        .and_then(Value::as_str)
        .ok_or("jwt_unsupported_alg")?;
    let alg_enum = JwtAlgorithm::parse(alg_str).ok_or("jwt_unsupported_alg")?;
    if alg_enum != cfg.algorithm {
        return Err("jwt_unsupported_alg".to_string());
    }

    let payload_bytes = URL_SAFE_NO_PAD
        .decode(payload_b64)
        .map_err(|_| "jwt_malformed".to_string())?;
    let payload: Value =
        serde_json::from_slice(&payload_bytes).map_err(|_| "jwt_malformed".to_string())?;
    let claims = payload.as_object().ok_or("jwt_malformed".to_string())?;

    let signature = URL_SAFE_NO_PAD
        .decode(signature_b64)
        .map_err(|_| "jwt_malformed".to_string())?;
    let signing_input = format!("{header_b64}.{payload_b64}");

    match cfg.algorithm {
        JwtAlgorithm::Hs256 => verify_hs256(&signing_input, &signature, cfg.secret.as_deref()),
        JwtAlgorithm::Rs256 => {
            verify_rs256(&signing_input, &signature, cfg.public_key_pem.as_deref())
        }
        JwtAlgorithm::Es256 => {
            verify_es256(&signing_input, &signature, cfg.public_key_pem.as_deref())
        }
    }?;

    // exp 必须存在且在宽限期内有效。
    let exp = claims
        .get("exp")
        .and_then(Value::as_u64)
        .ok_or("jwt_malformed".to_string())?;
    if now_secs > exp.saturating_add(cfg.leeway_secs) {
        return Err("jwt_expired".to_string());
    }

    // nbf 可选：当前时间 + 宽限期必须不早于 nbf。
    if let Some(nbf) = claims.get("nbf").and_then(Value::as_u64)
        && now_secs.saturating_add(cfg.leeway_secs) < nbf
    {
        return Err("jwt_not_yet_valid".to_string());
    }

    // iss 可选校验。
    if let Some(expected) = &cfg.issuer {
        let iss = claims
            .get("iss")
            .and_then(Value::as_str)
            .ok_or("jwt_bad_issuer".to_string())?;
        if iss != expected {
            return Err("jwt_bad_issuer".to_string());
        }
    }

    // aud 可选校验：字符串或字符串数组任一匹配。
    if let Some(expected) = &cfg.audience {
        let aud_ok = match claims.get("aud") {
            Some(Value::String(s)) => s == expected,
            Some(Value::Array(arr)) => arr.iter().any(|v| v.as_str() == Some(expected)),
            _ => false,
        };
        if !aud_ok {
            return Err("jwt_bad_audience".to_string());
        }
    }

    let subject = claims
        .get("sub")
        .and_then(Value::as_str)
        .unwrap_or_default()
        .to_string();
    let scopes = extract_scopes(claims.get(&cfg.scope_claim));

    Ok(JwtClaims { subject, scopes })
}

#[cfg(test)]
mod tests {
    use super::*;
    use base64::engine::general_purpose::URL_SAFE_NO_PAD;
    use ring::hmac;

    fn base64_json(value: &Value) -> String {
        let bytes = serde_json::to_vec(value).unwrap();
        URL_SAFE_NO_PAD.encode(bytes)
    }

    fn hs256_token(secret: &str, payload: &Value) -> String {
        let header = base64_json(&serde_json::json!({ "alg": "HS256" }));
        let payload_b64 = base64_json(payload);
        let signing_input = format!("{header}.{payload_b64}");
        let key = hmac::Key::new(hmac::HMAC_SHA256, secret.as_bytes());
        let tag = hmac::sign(&key, signing_input.as_bytes());
        let sig = URL_SAFE_NO_PAD.encode(tag.as_ref());
        format!("{signing_input}.{sig}")
    }

    fn hs256_cfg(secret: &str) -> JwtConfig {
        JwtConfig {
            enabled: true,
            algorithm: JwtAlgorithm::Hs256,
            secret: Some(secret.to_string()),
            public_key_pem: None,
            issuer: None,
            audience: None,
            leeway_secs: 30,
            scope_claim: "scope".to_string(),
        }
    }

    #[test]
    fn algorithm_parse_and_str() {
        assert_eq!(JwtAlgorithm::parse("HS256"), Some(JwtAlgorithm::Hs256));
        assert_eq!(JwtAlgorithm::parse("rs256"), Some(JwtAlgorithm::Rs256));
        assert_eq!(JwtAlgorithm::parse("es256"), Some(JwtAlgorithm::Es256));
        assert_eq!(JwtAlgorithm::parse("none"), None);
        assert_eq!(JwtAlgorithm::Hs256.as_str(), "HS256");
        assert_eq!(JwtAlgorithm::Rs256.as_str(), "RS256");
        assert_eq!(JwtAlgorithm::Es256.as_str(), "ES256");
    }

    #[test]
    fn hs256_end_to_end() {
        let payload = serde_json::json!({
            "sub": "alice",
            "exp": 9_999_999_999u64,
            "scope": "tools:call tools:list",
            "iss": "egm",
        });
        let token = hs256_token("top-secret", &payload);
        let cfg = JwtConfig {
            issuer: Some("egm".to_string()),
            ..hs256_cfg("top-secret")
        };
        let claims = verify_jwt(&token, &cfg, 1_700_000_000).unwrap();
        assert_eq!(claims.subject, "alice");
        assert_eq!(claims.scopes, vec!["tools:call", "tools:list"]);
    }

    #[test]
    fn hs256_scope_array_claim() {
        let payload = serde_json::json!({
            "sub": "bob",
            "exp": 9_999_999_999u64,
            "scope": ["resources:read", "prompts:get"],
        });
        let token = hs256_token("s", &payload);
        let claims = verify_jwt(&token, &hs256_cfg("s"), 1).unwrap();
        assert_eq!(claims.scopes, vec!["resources:read", "prompts:get"]);
    }

    #[test]
    fn expired_rejected() {
        let payload = serde_json::json!({ "sub": "u", "exp": 1_000u64 });
        let token = hs256_token("s", &payload);
        let err = verify_jwt(&token, &hs256_cfg("s"), 2_000).unwrap_err();
        assert_eq!(err, "jwt_expired");
        // 宽限期内仍放行。
        let ok = verify_jwt(&token, &hs256_cfg("s"), 1_020);
        assert!(ok.is_ok());
    }

    #[test]
    fn not_yet_valid_rejected() {
        let payload =
            serde_json::json!({ "sub": "u", "exp": 9_999_999_999u64, "nbf": 9_000_000_000u64 });
        let token = hs256_token("s", &payload);
        let err = verify_jwt(&token, &hs256_cfg("s"), 100).unwrap_err();
        assert_eq!(err, "jwt_not_yet_valid");
    }

    #[test]
    fn issuer_and_audience_checks() {
        let payload = serde_json::json!({
            "sub": "u",
            "exp": 9_999_999_999u64,
            "iss": "egm",
            "aud": ["mobile", "web"],
        });
        let token = hs256_token("s", &payload);

        let bad_iss = JwtConfig {
            issuer: Some("other".to_string()),
            ..hs256_cfg("s")
        };
        assert_eq!(
            verify_jwt(&token, &bad_iss, 1).unwrap_err(),
            "jwt_bad_issuer"
        );

        let bad_aud = JwtConfig {
            audience: Some("desktop".to_string()),
            ..hs256_cfg("s")
        };
        assert_eq!(
            verify_jwt(&token, &bad_aud, 1).unwrap_err(),
            "jwt_bad_audience"
        );

        let ok = JwtConfig {
            audience: Some("web".to_string()),
            issuer: Some("egm".to_string()),
            ..hs256_cfg("s")
        };
        assert!(verify_jwt(&token, &ok, 1).is_ok());
    }

    #[test]
    fn tampered_signature_rejected() {
        let payload = serde_json::json!({ "sub": "u", "exp": 9_999_999_999u64 });
        let token = hs256_token("s", &payload);
        let parts: Vec<&str> = token.split('.').collect();
        let mut sig: Vec<char> = parts[2].chars().collect();
        sig[0] = if sig[0] == 'A' { 'B' } else { 'A' };
        let tampered = format!(
            "{}.{}.{}",
            parts[0],
            parts[1],
            sig.into_iter().collect::<String>()
        );
        let err = verify_jwt(&tampered, &hs256_cfg("s"), 1).unwrap_err();
        assert_eq!(err, "jwt_bad_signature");
    }

    #[test]
    fn alg_mismatch_rejected() {
        // header 声明 RS256，但配置是 HS256。
        let header = base64_json(&serde_json::json!({ "alg": "RS256" }));
        let payload = base64_json(&serde_json::json!({ "sub": "u", "exp": 9_999_999_999u64 }));
        let token = format!("{header}.{payload}.aaaa");
        let err = verify_jwt(&token, &hs256_cfg("s"), 1).unwrap_err();
        assert_eq!(err, "jwt_unsupported_alg");
    }

    #[test]
    fn hs256_missing_secret_rejected() {
        let payload = serde_json::json!({ "sub": "u", "exp": 9_999_999_999u64 });
        let token = hs256_token("s", &payload);
        let cfg = JwtConfig {
            secret: None,
            ..hs256_cfg("s")
        };
        assert_eq!(verify_jwt(&token, &cfg, 1).unwrap_err(), "jwt_missing_key");
    }

    #[test]
    fn malformed_token_rejected() {
        let cfg = hs256_cfg("s");
        assert_eq!(verify_jwt("a.b", &cfg, 1).unwrap_err(), "jwt_malformed");
        assert_eq!(verify_jwt("a.b.c.d", &cfg, 1).unwrap_err(), "jwt_malformed");
        assert_eq!(
            verify_jwt("!!!.!!!.!!!", &cfg, 1).unwrap_err(),
            "jwt_malformed"
        );
    }

    #[test]
    fn rs256_missing_key_and_invalid_pem() {
        let cfg = JwtConfig {
            enabled: true,
            algorithm: JwtAlgorithm::Rs256,
            secret: None,
            public_key_pem: None,
            issuer: None,
            audience: None,
            leeway_secs: 30,
            scope_claim: "scope".to_string(),
        };
        // 三段结构合法，签名解码通过，走到密钥检查。
        let header = base64_json(&serde_json::json!({ "alg": "RS256" }));
        let payload = base64_json(&serde_json::json!({ "sub": "u", "exp": 9_999_999_999u64 }));
        let sig = URL_SAFE_NO_PAD.encode(vec![0u8; 256]);
        let token = format!("{header}.{payload}.{sig}");
        assert_eq!(verify_jwt(&token, &cfg, 1).unwrap_err(), "jwt_missing_key");

        let bad_pem = JwtConfig {
            public_key_pem: Some("not-a-pem".to_string()),
            ..cfg.clone()
        };
        assert_eq!(
            verify_jwt(&token, &bad_pem, 1).unwrap_err(),
            "jwt_invalid_key"
        );
    }

    #[test]
    fn es256_missing_key_and_invalid_pem() {
        let cfg = JwtConfig {
            enabled: true,
            algorithm: JwtAlgorithm::Es256,
            secret: None,
            public_key_pem: None,
            issuer: None,
            audience: None,
            leeway_secs: 30,
            scope_claim: "scope".to_string(),
        };
        let header = base64_json(&serde_json::json!({ "alg": "ES256" }));
        let payload = base64_json(&serde_json::json!({ "sub": "u", "exp": 9_999_999_999u64 }));
        let sig = URL_SAFE_NO_PAD.encode(vec![0u8; 64]);
        let token = format!("{header}.{payload}.{sig}");
        assert_eq!(verify_jwt(&token, &cfg, 1).unwrap_err(), "jwt_missing_key");

        let bad_pem = JwtConfig {
            public_key_pem: Some("garbage".to_string()),
            ..cfg
        };
        assert_eq!(
            verify_jwt(&token, &bad_pem, 1).unwrap_err(),
            "jwt_invalid_key"
        );
    }
}
