//! TLS 服务端配置：证书链 / 私钥加载、客户端证书认证模式（ring provider，rustls 0.23）。

use std::sync::Arc;

use anyhow::{Context, anyhow};
use rustls::pki_types::{CertificateDer, PrivateKeyDer};
use rustls::server::WebPkiClientVerifier;
use rustls::{RootCertStore, ServerConfig};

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

/// 解析私钥 PEM 块为 rustls [`PrivateKeyDer`]；不支持的标签返回错误。
fn parse_private_key(block: &pem::Pem) -> Result<PrivateKeyDer<'static>, String> {
    let der = block.contents().to_vec();
    match block.tag() {
        "PRIVATE KEY" => Ok(PrivateKeyDer::Pkcs8(der.into())),
        "EC PRIVATE KEY" => Ok(PrivateKeyDer::Sec1(der.into())),
        "RSA PRIVATE KEY" => Ok(PrivateKeyDer::Pkcs1(der.into())),
        other => Err(format!("unsupported private key label: {other}")),
    }
}

/// 从 PEM 文本解析证书链 DER 列表。
fn parse_cert_chain(pem_bytes: &[u8]) -> Result<Vec<CertificateDer<'static>>, String> {
    let blocks = pem::parse_many(pem_bytes).map_err(|e| format!("invalid certificate PEM: {e}"))?;
    if blocks.is_empty() {
        return Err("no certificate PEM block".to_string());
    }
    Ok(blocks
        .into_iter()
        .map(|b| CertificateDer::from(b.contents().to_vec()))
        .collect())
}

/// 从 PEM 文本解析信任根 CA 列表。
fn parse_root_ca_store(pem_bytes: &[u8]) -> Result<RootCertStore, String> {
    let blocks = pem::parse_many(pem_bytes).map_err(|e| format!("invalid client CA PEM: {e}"))?;
    if blocks.is_empty() {
        return Err("no client CA PEM block".to_string());
    }
    let mut roots = RootCertStore::empty();
    for block in blocks {
        roots
            .add(CertificateDer::from(block.contents().to_vec()))
            .map_err(|e| format!("invalid client CA certificate: {e}"))?;
    }
    Ok(roots)
}

/// 构建 TLS 接受器：读取证书链与私钥，按客户端认证模式装配校验器。
///
/// 仅使用 ring provider，避免多 provider 歧义。
pub fn build_tls_acceptor(cfg: &TlsConfig) -> anyhow::Result<tokio_rustls::TlsAcceptor> {
    anyhow::ensure!(cfg.enabled, "tls disabled in config");

    let cert_path = cfg
        .cert_path
        .as_ref()
        .ok_or_else(|| anyhow!("missing cert_path"))?;
    let key_path = cfg
        .key_path
        .as_ref()
        .ok_or_else(|| anyhow!("missing key_path"))?;

    let cert_pem = std::fs::read(cert_path)
        .with_context(|| format!("read certificate file `{cert_path}` failed"))?;
    let certs = parse_cert_chain(&cert_pem).map_err(|e| anyhow!(e))?;

    let key_pem = std::fs::read(key_path)
        .with_context(|| format!("read private key file `{key_path}` failed"))?;
    let key_blocks =
        pem::parse_many(&key_pem).map_err(|e| anyhow!("invalid private key PEM: {e}"))?;
    let key_block = key_blocks
        .first()
        .ok_or_else(|| anyhow!("no private key PEM block"))?;
    let key = parse_private_key(key_block).map_err(|e| anyhow!(e))?;

    let provider = Arc::new(rustls::crypto::ring::default_provider());
    let builder = ServerConfig::builder_with_provider(provider.clone())
        .with_safe_default_protocol_versions()?;

    let server_config = match cfg.client_auth {
        ClientAuthMode::None => builder.with_no_client_auth(),
        ClientAuthMode::Optional | ClientAuthMode::Require => {
            let ca_path = cfg.client_ca_path.as_ref().ok_or_else(|| {
                anyhow!(
                    "client_auth is `{}` but client_ca_path is missing",
                    cfg.client_auth.as_str()
                )
            })?;
            let ca_pem = std::fs::read(ca_path)
                .with_context(|| format!("read client CA file `{ca_path}` failed"))?;
            let roots = parse_root_ca_store(&ca_pem).map_err(|e| anyhow!(e))?;
            let mut verifier_builder =
                WebPkiClientVerifier::builder_with_provider(Arc::new(roots), provider);
            if cfg.client_auth == ClientAuthMode::Optional {
                verifier_builder = verifier_builder.allow_unauthenticated();
            }
            let verifier = verifier_builder
                .build()
                .map_err(|e| anyhow!("build client cert verifier failed: {e}"))?;
            builder.with_client_cert_verifier(verifier)
        }
    };

    let server_config = server_config
        .with_single_cert(certs, key)
        .map_err(|e| anyhow!("load server cert/key failed: {e}"))?;

    Ok(tokio_rustls::TlsAcceptor::from(Arc::new(server_config)))
}

#[cfg(test)]
mod tests {
    use super::*;
    use rcgen::KeyPair;
    use tempfile::TempDir;

    fn write_pem(dir: &TempDir, name: &str, pem: &str) -> String {
        let path = dir.path().join(name);
        std::fs::write(&path, pem).unwrap();
        path.to_string_lossy().to_string()
    }

    fn self_signed_pair() -> (String, String) {
        let key_pair = KeyPair::generate().expect("generate P-256 key pair");
        let cert = rcgen::CertificateParams::default()
            .self_signed(&key_pair)
            .expect("build self-signed certificate");
        let key_pem = key_pair.serialize_pem();
        (cert.pem(), key_pem)
    }

    #[test]
    fn client_auth_mode_parse_and_str() {
        assert_eq!(ClientAuthMode::parse("none"), Some(ClientAuthMode::None));
        assert_eq!(
            ClientAuthMode::parse("Optional"),
            Some(ClientAuthMode::Optional)
        );
        assert_eq!(
            ClientAuthMode::parse("REQUIRE"),
            Some(ClientAuthMode::Require)
        );
        assert_eq!(ClientAuthMode::parse("bad"), None);
        assert_eq!(ClientAuthMode::None.as_str(), "none");
        assert_eq!(ClientAuthMode::Optional.as_str(), "optional");
        assert_eq!(ClientAuthMode::Require.as_str(), "require");
    }

    #[test]
    fn acceptor_builds_with_self_signed_cert() {
        let dir = TempDir::new().unwrap();
        let (cert_pem, key_pem) = self_signed_pair();
        let cert_path = write_pem(&dir, "cert.pem", &cert_pem);
        let key_path = write_pem(&dir, "key.pem", &key_pem);

        let cfg = TlsConfig {
            enabled: true,
            cert_path: Some(cert_path),
            key_path: Some(key_path),
            client_ca_path: None,
            client_auth: ClientAuthMode::None,
        };
        let _acceptor = build_tls_acceptor(&cfg).expect("acceptor should build");
    }

    #[test]
    fn acceptor_optional_client_auth_accepts_ca() {
        let dir = TempDir::new().unwrap();
        let (cert_pem, key_pem) = self_signed_pair();
        let cert_path = write_pem(&dir, "cert.pem", &cert_pem);
        let key_path = write_pem(&dir, "key.pem", &key_pem);
        let ca_path = write_pem(&dir, "ca.pem", &cert_pem);

        let cfg = TlsConfig {
            enabled: true,
            cert_path: Some(cert_path),
            key_path: Some(key_path),
            client_ca_path: Some(ca_path),
            client_auth: ClientAuthMode::Optional,
        };
        assert!(build_tls_acceptor(&cfg).is_ok());
    }

    #[test]
    fn acceptor_require_without_ca_fails() {
        let dir = TempDir::new().unwrap();
        let (cert_pem, key_pem) = self_signed_pair();
        let cert_path = write_pem(&dir, "cert.pem", &cert_pem);
        let key_path = write_pem(&dir, "key.pem", &key_pem);

        let cfg = TlsConfig {
            enabled: true,
            cert_path: Some(cert_path),
            key_path: Some(key_path),
            client_ca_path: None,
            client_auth: ClientAuthMode::Require,
        };
        let Err(err) = build_tls_acceptor(&cfg) else {
            panic!("expected build to fail");
        };
        assert!(err.to_string().contains("client_ca_path"), "{err}");
    }

    #[test]
    fn missing_cert_or_key_path_fails() {
        let dir = TempDir::new().unwrap();
        let (_cert, key_pem) = self_signed_pair();
        let key_path = write_pem(&dir, "key.pem", &key_pem);

        let no_cert = TlsConfig {
            enabled: true,
            cert_path: None,
            key_path: Some(key_path.clone()),
            client_ca_path: None,
            client_auth: ClientAuthMode::None,
        };
        assert!(build_tls_acceptor(&no_cert).is_err());

        let cert_path = write_pem(
            &dir,
            "cert.pem",
            "-----BEGIN CERTIFICATE-----\nAA==\n-----END CERTIFICATE-----\n",
        );
        let no_key = TlsConfig {
            enabled: true,
            cert_path: Some(cert_path),
            key_path: None,
            client_ca_path: None,
            client_auth: ClientAuthMode::None,
        };
        assert!(build_tls_acceptor(&no_key).is_err());
    }

    #[test]
    fn invalid_pem_fails() {
        let dir = TempDir::new().unwrap();
        let cert_path = write_pem(&dir, "cert.pem", "not-a-pem");
        let key_path = write_pem(&dir, "key.pem", "also-not-a-pem");
        let cfg = TlsConfig {
            enabled: true,
            cert_path: Some(cert_path),
            key_path: Some(key_path),
            client_ca_path: None,
            client_auth: ClientAuthMode::None,
        };
        assert!(build_tls_acceptor(&cfg).is_err());
    }

    #[test]
    fn disabled_config_fails() {
        let cfg = TlsConfig::default();
        assert!(build_tls_acceptor(&cfg).is_err());
    }
}
