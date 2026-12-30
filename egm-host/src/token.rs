//! Bearer 令牌保险库（SPEC §7.1）：只存 SHA-256 摘要，常量时间比对，支持 TTL 轮换与宽限。

use base64::Engine;
use base64::engine::general_purpose::URL_SAFE_NO_PAD;
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};
use std::io::Read;
use std::path::Path;
use std::sync::Mutex;
use subtle::ConstantTimeEq;

/// 令牌记录（仅摘要，不落明文）。
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct TokenRecord {
    /// 凭据标识。
    pub credential_id: String,
    /// 客户端名称。
    pub client_name: String,
    /// 摘要：`sha256:<hex>`，不含明文。
    pub digest: String,
    /// 创建时间（毫秒 Unix epoch）。
    pub created_at: u64,
    /// 最近使用时间（毫秒 Unix epoch）。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub last_used_at: Option<u64>,
    /// 过期时间（毫秒 Unix epoch）；`None` 表示不轮换。
    #[serde(skip_serializing_if = "Option::is_none")]
    pub expires_at: Option<u64>,
}

struct VaultInner {
    active: Option<TokenRecord>,
    /// 旧 active：(记录, 宽限截止毫秒时间戳)。
    previous: Option<(TokenRecord, u64)>,
    ttl_ms: Option<u64>,
    grace_ms: u64,
}

/// 令牌保险库。内部 `Mutex`，可跨线程共享（`&self` 方法）。
pub struct TokenVault {
    inner: Mutex<VaultInner>,
    static_token: Option<String>,
}

fn now_ms() -> u64 {
    std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

/// 填充 32B CSPRNG 随机数：优先 OS `getrandom`，其次 `/dev/urandom`；失败返回错误而非弱熵兜底。
fn fill_secure_random(buf: &mut [u8; 32]) -> Result<(), String> {
    if getrandom::fill(buf).is_ok() {
        return Ok(());
    }
    let mut file = std::fs::File::open("/dev/urandom")
        .map_err(|e| format!("getrandom failed and /dev/urandom open failed: {e}"))?;
    file.read_exact(buf)
        .map_err(|e| format!("getrandom failed and /dev/urandom read failed: {e}"))
}

impl TokenVault {
    /// `token_ttl_ms = None` 不轮换；`grace_period_ms` 为旧令牌宽限时长。
    pub fn new(token_ttl_ms: Option<u64>, grace_period_ms: u64) -> Self {
        Self {
            inner: Mutex::new(VaultInner {
                active: None,
                previous: None,
                ttl_ms: token_ttl_ms,
                grace_ms: grace_period_ms,
            }),
            static_token: None,
        }
    }

    /// 静态令牌：不轮换，`verify` 走明文常量时间比对。
    pub fn from_static(token: impl Into<String>) -> Self {
        Self {
            inner: Mutex::new(VaultInner {
                active: None,
                previous: None,
                ttl_ms: None,
                grace_ms: 0,
            }),
            static_token: Some(token.into()),
        }
    }

    /// 生成高熵令牌：`egm_` + base64url(32B 随机，无 padding)。
    ///
    /// 随机源失败时依次回退 OS `getrandom` / `/dev/urandom`，均不可用则 panic（fail-closed），
    /// 绝不以时间戳等可预测值兜底。
    pub fn try_generate() -> Result<String, String> {
        let mut buf = [0u8; 32];
        fill_secure_random(&mut buf)?;
        Ok(format!("egm_{}", URL_SAFE_NO_PAD.encode(buf)))
    }

    /// 生成高熵令牌；随机源不可用时 fail-closed panic，不输出弱 token。
    pub fn generate() -> String {
        Self::try_generate().unwrap_or_else(|e| panic!("secure random source unavailable: {e}"))
    }

    /// 令牌摘要：`sha256:<hex>`。
    pub fn digest_of(token: &str) -> String {
        let hash = Sha256::digest(token.as_bytes());
        let hex: String = hash.iter().map(|b| format!("{:02x}", b)).collect();
        format!("sha256:{}", hex)
    }

    /// 生成新令牌并落摘要记录，返回明文令牌。
    pub fn issue(&self, client_name: &str) -> String {
        let token = Self::generate();
        let digest = Self::digest_of(&token);
        let now = now_ms();
        let ttl_ms = self.inner.lock().unwrap().ttl_ms;
        let record = TokenRecord {
            credential_id: uuid::Uuid::new_v4().to_string(),
            client_name: client_name.to_string(),
            digest,
            created_at: now,
            last_used_at: None,
            expires_at: ttl_ms.map(|ttl| now + ttl),
        };
        let mut inner = self.inner.lock().unwrap();
        if let Some(active) = inner.active.take() {
            let valid_until = now + inner.grace_ms;
            inner.previous = Some((active, valid_until));
        }
        inner.active = Some(record);
        token
    }

    /// 校验：摘要 + 常量时间比较；过期/宽限后拒绝；命中更新 `last_used_at`。
    pub fn verify(&self, token: &str) -> bool {
        if let Some(static_token) = &self.static_token {
            return static_token.as_bytes().ct_eq(token.as_bytes()).into();
        }

        let digest = Self::digest_of(token);
        let now = now_ms();
        let mut inner = self.inner.lock().unwrap();

        if let Some(active) = inner.active.as_mut() {
            if active.digest.as_bytes().ct_eq(digest.as_bytes()).into() {
                if let Some(exp) = active.expires_at {
                    if now > exp {
                        return false;
                    }
                }
                active.last_used_at = Some(now);
                return true;
            }
        }
        if let Some((prev, valid_until)) = inner.previous.as_mut() {
            if prev.digest.as_bytes().ct_eq(digest.as_bytes()).into() {
                if now > *valid_until {
                    return false;
                }
                if let Some(exp) = prev.expires_at {
                    if now > exp {
                        return false;
                    }
                }
                prev.last_used_at = Some(now);
                return true;
            }
        }
        false
    }

    /// 轮换：签发新 active 令牌；旧 active 在宽限期内仍可 verify，之后拒绝并移除。
    pub fn rotate(&self) -> String {
        let client = self
            .inner
            .lock()
            .unwrap()
            .active
            .as_ref()
            .map(|r| r.client_name.clone())
            .unwrap_or_else(|| "rotated".to_string());
        self.issue(&client)
    }

    /// 全部摘要记录（不含明文）。
    pub fn records(&self) -> Vec<TokenRecord> {
        let inner = self.inner.lock().unwrap();
        let mut out = Vec::new();
        if let Some(a) = &inner.active {
            out.push(a.clone());
        }
        if let Some((p, _)) = &inner.previous {
            out.push(p.clone());
        }
        out
    }

    /// 持久化：只落摘要 JSON。
    pub fn save(&self, path: &Path) -> std::io::Result<()> {
        let records = self.records();
        let bytes = serde_json::to_vec_pretty(&records)?;
        if let Some(parent) = path.parent() {
            if !parent.as_os_str().is_empty() {
                std::fs::create_dir_all(parent)?;
            }
        }
        std::fs::write(path, bytes)
    }

    /// 从摘要 JSON 回载（TTL/宽限取默认：不轮换、无宽限）。
    pub fn load(path: &Path) -> std::io::Result<Self> {
        let text = std::fs::read_to_string(path)?;
        let records: Vec<TokenRecord> = serde_json::from_str(&text)?;
        let mut iter = records.into_iter();
        let active = iter.next();
        let previous = iter.next().map(|r| (r, u64::MAX));
        Ok(Self {
            inner: Mutex::new(VaultInner {
                active,
                previous,
                ttl_ms: None,
                grace_ms: 0,
            }),
            static_token: None,
        })
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn try_generate_uses_secure_random() {
        let t = TokenVault::try_generate().expect("OS random source should work in test");
        assert!(t.starts_with("egm_"));
        assert!(t.len() > 40);
    }

    #[test]
    fn generate_and_verify() {
        let vault = TokenVault::new(None, 0);
        let token = vault.issue("client-a");
        assert!(token.starts_with("egm_"));
        assert!(vault.verify(&token));
        assert!(!vault.verify("egm_wrong"));
        for r in vault.records() {
            assert!(r.digest.starts_with("sha256:"));
            assert!(!r.digest.contains(&token));
        }
    }

    #[test]
    fn static_token_constant_time() {
        let vault = TokenVault::from_static("fixed-token");
        assert!(vault.verify("fixed-token"));
        assert!(!vault.verify("nope"));
    }

    #[test]
    fn rotate_old_valid_within_grace() {
        let vault = TokenVault::new(None, 60_000);
        let old = vault.issue("client-a");
        let new = vault.rotate();
        assert_ne!(old, new);
        assert!(vault.verify(&new));
        assert!(vault.verify(&old));
        assert_eq!(vault.records().len(), 2);
    }

    #[test]
    fn expired_token_rejected() {
        let vault = TokenVault::new(Some(1), 0);
        let token = vault.issue("client-a");
        std::thread::sleep(std::time::Duration::from_millis(5));
        assert!(!vault.verify(&token));
    }

    #[test]
    fn save_load_roundtrip() {
        let dir = std::env::temp_dir().join(format!("egm-token-{}.json", std::process::id()));
        let vault = TokenVault::new(None, 0);
        let token = vault.issue("client-a");
        vault.save(&dir).unwrap();
        let loaded = TokenVault::load(&dir).unwrap();
        assert!(loaded.verify(&token));
        assert!(!loaded.verify("egm_nope"));
        let _ = std::fs::remove_file(&dir);
    }

    #[test]
    fn digest_of_format() {
        let d = TokenVault::digest_of("abc");
        assert!(d.starts_with("sha256:"));
        assert_eq!(d.len(), "sha256:".len() + 64);
    }
}

/// 计算 token 的 SHA-256 指纹（`sha256:<12 hex>`，只存摘要，不泄露明文）。
pub fn token_fingerprint(token: &str) -> String {
    use sha2::{Digest, Sha256};
    let hash = Sha256::digest(token.as_bytes());
    let hex: String = hash.iter().map(|b| format!("{:02x}", b)).collect();
    format!("sha256:{}", &hex[..12])
}
