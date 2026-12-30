//! 基于作用域（scope）的访问控制：主体、令牌摘要存储、RPC 方法 → 必需 scope 映射。

use std::collections::HashMap;
use subtle::ConstantTimeEq;

use crate::token::TokenVault;

/// 主体：名称 + 已授权作用域列表。
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Principal {
    /// 主体名称。
    pub name: String,
    /// 授权作用域；`*` 表示全权。
    pub scopes: Vec<String>,
}

impl Principal {
    /// 是否持有全权通配 `*`。
    pub fn has_full_access(&self) -> bool {
        self.scopes.iter().any(|s| s == "*")
    }

    /// 判断是否允许访问 `scope`：
    ///
    /// - 全权 `*` 直接放行；
    /// - 条目 `tools:*` 为前缀通配，匹配 `tools:call` 这类同前缀 scope；
    /// - 其余为精确匹配。
    pub fn allows(&self, scope: &str) -> bool {
        if self.has_full_access() {
            return true;
        }
        self.scopes
            .iter()
            .any(|entry| match entry.strip_suffix(":*") {
                Some(prefix) => scope == prefix || scope.starts_with(&format!("{prefix}:")),
                None => entry == scope,
            })
    }
}

/// 主体存储：只保存令牌摘要（SHA-256 hex），不存明文令牌。
#[derive(Debug, Clone, Default)]
pub struct PrincipalStore {
    map: HashMap<String, (String, Vec<String>)>,
}

impl PrincipalStore {
    /// 空存储。
    pub fn new() -> Self {
        Self::default()
    }

    /// 登记一个令牌：`name` 为主体名，`scopes` 为授权作用域；内部存 `digest_of(token)`。
    pub fn add_token(&mut self, name: &str, token: &str, scopes: Vec<String>) {
        let digest = TokenVault::digest_of(token);
        self.map.insert(digest, (name.to_string(), scopes));
    }

    /// 用令牌认证：摘要常量时间比对，命中返回 [`Principal`]；未命中返回 `None`。
    pub fn authenticate(&self, token: &str) -> Option<Principal> {
        let digest = TokenVault::digest_of(token);
        for (stored, (name, scopes)) in &self.map {
            if stored.as_bytes().ct_eq(digest.as_bytes()).into() {
                return Some(Principal {
                    name: name.clone(),
                    scopes: scopes.clone(),
                });
            }
        }
        None
    }

    /// 已登记主体数量。
    pub fn len(&self) -> usize {
        self.map.len()
    }

    /// 存储是否为空。
    pub fn is_empty(&self) -> bool {
        self.map.is_empty()
    }

    /// 全部主体名称（顺序不保证）。
    pub fn names(&self) -> Vec<String> {
        self.map.values().map(|(n, _)| n.clone()).collect()
    }
}

/// 根据 RPC 方法名返回所需作用域；公开方法（initialize / ping / notifications / 等）返回 `None`。
pub fn required_scope_for_rpc_method(method: &str) -> Option<&'static str> {
    match method {
        "tools/call" | "tasks/get" | "tasks/update" | "tasks/cancel" => Some("tools:call"),
        "tools/list" => Some("tools:list"),
        "resources/read" => Some("resources:read"),
        "resources/list" | "resources/templates/list" => Some("resources:list"),
        "resources/subscribe" | "resources/unsubscribe" => Some("resources:read"),
        "prompts/get" => Some("prompts:get"),
        "prompts/list" => Some("prompts:list"),
        "completion/complete" => Some("completion:complete"),
        "subscriptions/listen" => Some("subscriptions:listen"),
        "logging/setLevel" => Some("logging:set"),
        _ => None,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn full_access_wildcard_allows_everything() {
        let p = Principal {
            name: "admin".to_string(),
            scopes: vec!["*".to_string()],
        };
        assert!(p.has_full_access());
        assert!(p.allows("tools:call"));
        assert!(p.allows("resources:read"));
    }

    #[test]
    fn prefix_wildcard_and_exact_match() {
        let p = Principal {
            name: "dev".to_string(),
            scopes: vec!["tools:*".to_string(), "prompts:get".to_string()],
        };
        assert!(!p.has_full_access());
        assert!(p.allows("tools:call"));
        assert!(p.allows("tools:list"));
        assert!(!p.allows("resources:read"));
        assert!(p.allows("prompts:get"));
        assert!(!p.allows("prompts:list"));
    }

    #[test]
    fn authenticate_correct_and_wrong_token() {
        let mut store = PrincipalStore::new();
        store.add_token("alice", "token-alice", vec!["tools:list".to_string()]);
        store.add_token("bob", "token-bob", vec!["resources:read".to_string()]);
        assert_eq!(store.len(), 2);
        assert_eq!(store.names().len(), 2);

        let alice = store.authenticate("token-alice").unwrap();
        assert_eq!(alice.name, "alice");
        assert!(alice.allows("tools:list"));

        let bob = store.authenticate("token-bob").unwrap();
        assert_eq!(bob.name, "bob");
        assert!(bob.allows("resources:read"));

        assert!(store.authenticate("token-evil").is_none());
        assert!(store.authenticate("").is_none());
    }

    #[test]
    fn empty_store_rejects_all() {
        let store = PrincipalStore::new();
        assert!(store.is_empty());
        assert!(store.authenticate("anything").is_none());
    }

    #[test]
    fn scope_mapping_table() {
        assert_eq!(
            required_scope_for_rpc_method("tools/call"),
            Some("tools:call")
        );
        assert_eq!(
            required_scope_for_rpc_method("tasks/get"),
            Some("tools:call")
        );
        assert_eq!(
            required_scope_for_rpc_method("tasks/update"),
            Some("tools:call")
        );
        assert_eq!(
            required_scope_for_rpc_method("tasks/cancel"),
            Some("tools:call")
        );
        assert_eq!(
            required_scope_for_rpc_method("tools/list"),
            Some("tools:list")
        );
        assert_eq!(
            required_scope_for_rpc_method("resources/read"),
            Some("resources:read")
        );
        assert_eq!(
            required_scope_for_rpc_method("resources/list"),
            Some("resources:list")
        );
        assert_eq!(
            required_scope_for_rpc_method("resources/templates/list"),
            Some("resources:list")
        );
        assert_eq!(
            required_scope_for_rpc_method("resources/subscribe"),
            Some("resources:read")
        );
        assert_eq!(
            required_scope_for_rpc_method("resources/unsubscribe"),
            Some("resources:read")
        );
        assert_eq!(
            required_scope_for_rpc_method("subscriptions/listen"),
            Some("subscriptions:listen")
        );
        assert_eq!(
            required_scope_for_rpc_method("logging/setLevel"),
            Some("logging:set")
        );
        assert_eq!(
            required_scope_for_rpc_method("prompts/get"),
            Some("prompts:get")
        );
        assert_eq!(
            required_scope_for_rpc_method("prompts/list"),
            Some("prompts:list")
        );
        assert_eq!(
            required_scope_for_rpc_method("completion/complete"),
            Some("completion:complete")
        );

        // 公开 / 通知类方法不要求 scope。
        assert_eq!(required_scope_for_rpc_method("initialize"), None);
        assert_eq!(required_scope_for_rpc_method("ping"), None);
        assert_eq!(
            required_scope_for_rpc_method("notifications/initialized"),
            None
        );
        assert_eq!(required_scope_for_rpc_method("server/discover"), None);
    }
}
