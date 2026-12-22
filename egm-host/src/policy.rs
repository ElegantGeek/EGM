//! 访问策略（SPEC §7.3）：路径白名单 + Origin 白名单。

/// 策略配置。
#[derive(Debug, Clone)]
pub struct AccessPolicyConfig {
    /// 路径白名单；默认仅 `["/mcp"]`。
    pub whitelist_paths: Vec<String>,
    /// Origin 白名单；空数组表示不校验。
    pub allowed_origins: Vec<String>,
}

impl Default for AccessPolicyConfig {
    fn default() -> Self {
        Self {
            whitelist_paths: vec!["/mcp".to_string()],
            allowed_origins: Vec::new(),
        }
    }
}

/// 策略拒绝结果。
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PolicyDeny {
    /// HTTP 状态码（403）。
    pub status: u16,
    /// EGM 应用码（`PERMISSION_DENIED`）。
    pub egm_code: String,
    /// 拒绝原因。
    pub reason: String,
}

/// 访问策略评估器。
#[derive(Debug, Clone)]
pub struct AccessPolicy {
    cfg: AccessPolicyConfig,
}

impl AccessPolicy {
    pub fn new(cfg: AccessPolicyConfig) -> Self {
        Self { cfg }
    }

    /// 命中规则：`path == p` 或 `path` 以 `p + "/"` 开头（如 `/mcp` 放行 `/mcp/files/x`）。
    /// 未命中 → 403 `PERMISSION_DENIED`。
    pub fn evaluate_path(&self, path: &str) -> Result<(), PolicyDeny> {
        for p in &self.cfg.whitelist_paths {
            if path == p || path.starts_with(&format!("{}/", p)) {
                return Ok(());
            }
        }
        Err(PolicyDeny {
            status: 403,
            egm_code: "PERMISSION_DENIED".to_string(),
            reason: format!("path '{}' is not allowed", path),
        })
    }

    /// `allowed_origins` 为空 => 放行；非空时 Origin 不匹配 => 403 `PERMISSION_DENIED`。
    /// 不带 Origin 头的非浏览器客户端（`None`）放行；仅当 Origin 存在且不在白名单才拒绝。
    pub fn evaluate_origin(&self, origin: Option<&str>) -> Result<(), PolicyDeny> {
        match origin {
            // 非浏览器客户端不带 Origin：放行。
            None => Ok(()),
            Some(_) if self.cfg.allowed_origins.is_empty() => Ok(()),
            Some(o) if self.cfg.allowed_origins.iter().any(|a| a == o) => Ok(()),
            Some(_) => Err(PolicyDeny {
                status: 403,
                egm_code: "PERMISSION_DENIED".to_string(),
                reason: "origin is not allowed".to_string(),
            }),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn path_whitelist() {
        let p = AccessPolicy::new(AccessPolicyConfig::default());
        assert!(p.evaluate_path("/mcp").is_ok());
        assert!(p.evaluate_path("/mcp/files/x").is_ok());
        let deny = p.evaluate_path("/admin").unwrap_err();
        assert_eq!(deny.status, 403);
        assert_eq!(deny.egm_code, "PERMISSION_DENIED");
    }

    #[test]
    fn origin_whitelist() {
        let open = AccessPolicy::new(AccessPolicyConfig::default());
        assert!(open.evaluate_origin(None).is_ok());
        assert!(open.evaluate_origin(Some("https://x")).is_ok());

        let strict = AccessPolicy::new(AccessPolicyConfig {
            whitelist_paths: vec!["/mcp".into()],
            allowed_origins: vec!["https://egm.local".into()],
        });
        assert!(strict.evaluate_origin(None).is_ok());
        assert!(strict.evaluate_origin(Some("https://evil")).is_err());
        assert!(strict.evaluate_origin(Some("https://egm.local")).is_ok());
    }
}
