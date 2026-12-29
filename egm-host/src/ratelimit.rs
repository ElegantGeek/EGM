//! 每键令牌桶限流：按真实时间连续补充令牌，桶内令牌封顶到容量，每键独立计费。

use std::collections::HashMap;
use std::sync::{Arc, Mutex};
use std::time::Instant;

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

/// 单个令牌桶的状态。
#[derive(Debug)]
struct Bucket {
    /// 当前剩余令牌（可为小数）。
    tokens: f64,
    /// 上次补充时间。
    last: Instant,
}

#[derive(Debug)]
struct Inner {
    buckets: HashMap<String, Bucket>,
    cfg: RateLimitConfig,
    /// 累计被拒绝次数。
    rejected: u64,
}

/// 限流器：内部 `Arc<Mutex<...>>`，`Clone` 后共享同一状态。
#[derive(Debug, Clone)]
pub struct RateLimiter {
    inner: Arc<Mutex<Inner>>,
}

/// 计算有效容量：`burst == 0` 时退化为 `max(1, ceil(rps))`。
fn effective_capacity(rps: f64, burst: u32) -> u32 {
    if burst > 0 {
        return burst;
    }
    let ceil = rps.ceil() as u32;
    ceil.max(1)
}

impl RateLimiter {
    /// 按配置构造限流器；`burst == 0` 时容量按规则回退。
    pub fn new(cfg: RateLimitConfig) -> Self {
        let capacity = effective_capacity(cfg.requests_per_second, cfg.burst);
        Self {
            inner: Arc::new(Mutex::new(Inner {
                buckets: HashMap::new(),
                cfg: RateLimitConfig {
                    burst: capacity,
                    ..cfg
                },
                rejected: 0,
            })),
        }
    }

    /// 限流是否启用。
    pub fn enabled(&self) -> bool {
        self.inner.lock().unwrap().cfg.enabled
    }

    /// 当前生效配置（`burst` 已按规则归一化）。
    pub fn config(&self) -> RateLimitConfig {
        self.inner.lock().unwrap().cfg
    }

    /// 累计被拒绝的请求数。
    pub fn rejected_total(&self) -> u64 {
        self.inner.lock().unwrap().rejected
    }

    /// 检查 `key` 是否可放行：`Ok(())` 放行；`Err(retry_after_ms)` 拒绝并给出建议重试毫秒数。
    ///
    /// 未启用时恒 `Ok(())`，不计入拒绝计数。
    pub fn check(&self, key: &str) -> Result<(), u64> {
        let mut inner = self.inner.lock().unwrap();
        if !inner.cfg.enabled {
            return Ok(());
        }

        let cfg = inner.cfg;
        let capacity = cfg.burst as f64;
        let now = Instant::now();
        let retry_after_ms;

        {
            let bucket = inner.buckets.entry(key.to_owned()).or_insert(Bucket {
                tokens: capacity,
                last: now,
            });

            // 按经过时间连续补充，最多补到容量。
            let elapsed = now.duration_since(bucket.last).as_secs_f64();
            bucket.tokens = (bucket.tokens + elapsed * cfg.requests_per_second).min(capacity);
            bucket.last = now;

            if bucket.tokens >= 1.0 {
                bucket.tokens -= 1.0;
                return Ok(());
            }

            retry_after_ms = if cfg.requests_per_second > 0.0 {
                let need_secs = (1.0 - bucket.tokens) / cfg.requests_per_second;
                (need_secs * 1000.0).ceil() as u64
            } else {
                1000
            };
        }

        inner.rejected += 1;
        Err(retry_after_ms.max(1))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn enabled_cfg(rps: f64, burst: u32) -> RateLimitConfig {
        RateLimitConfig {
            enabled: true,
            requests_per_second: rps,
            burst,
        }
    }

    #[test]
    fn capacity_and_refill() {
        let limiter = RateLimiter::new(enabled_cfg(10.0, 2));
        assert_eq!(limiter.config().burst, 2);

        // 桶容量内连续放行。
        assert!(limiter.check("k").is_ok());
        assert!(limiter.check("k").is_ok());
        // 第三桶已空，拒绝。
        let retry = limiter.check("k").unwrap_err();
        assert!(retry > 0);
        assert_eq!(limiter.rejected_total(), 1);

        // 等待补充后应再次放行（rps=10，约 150ms 补 1.5 个令牌）。
        std::thread::sleep(std::time::Duration::from_millis(200));
        assert!(limiter.check("k").is_ok());
    }

    #[test]
    fn burst_zero_falls_back_to_rps() {
        let limiter = RateLimiter::new(enabled_cfg(3.0, 0));
        assert_eq!(limiter.config().burst, 3);
        assert!(limiter.check("a").is_ok());
        assert!(limiter.check("a").is_ok());
        assert!(limiter.check("a").is_ok());
        assert!(limiter.check("a").is_err());
    }

    #[test]
    fn per_key_isolation() {
        let limiter = RateLimiter::new(enabled_cfg(1.0, 1));
        assert!(limiter.check("x").is_ok());
        assert!(limiter.check("x").is_err());
        // 另一键独立计费。
        assert!(limiter.check("y").is_ok());
        assert!(limiter.check("y").is_err());
        assert_eq!(limiter.rejected_total(), 2);
    }

    #[test]
    fn rejected_counter_only_counts_denials() {
        let limiter = RateLimiter::new(enabled_cfg(0.0, 1));
        assert!(limiter.check("z").is_ok());
        assert!(limiter.check("z").is_err());
        assert!(limiter.check("z").is_err());
        assert_eq!(limiter.rejected_total(), 2);
    }

    #[test]
    fn disabled_passes_through() {
        let limiter = RateLimiter::new(RateLimitConfig::default());
        assert!(!limiter.enabled());
        for _ in 0..100 {
            assert!(limiter.check("any-key").is_ok());
        }
        assert_eq!(limiter.rejected_total(), 0);
    }

    #[test]
    fn clone_shares_state() {
        let limiter = RateLimiter::new(enabled_cfg(1.0, 1));
        let other = limiter.clone();
        assert!(limiter.check("k").is_ok());
        assert!(other.check("k").is_err());
        assert_eq!(other.rejected_total(), 1);
    }
}
