//! 并发在途上限（SPEC §7.5）：tokio `Semaphore` 包装。

use std::sync::Arc;
use tokio::sync::{OwnedSemaphorePermit, Semaphore};

/// 并发闸门：限制在途请求数。
#[derive(Debug, Clone)]
pub struct ConcurrencyGate {
    semaphore: Arc<Semaphore>,
    max: usize,
}

impl ConcurrencyGate {
    pub fn new(max: usize) -> Self {
        let max = max.max(1);
        Self {
            semaphore: Arc::new(Semaphore::new(max)),
            max,
        }
    }

    /// 尝试获取许可；超限返回 `Err(())`。
    pub fn try_acquire(&self) -> Result<OwnedSemaphorePermit, ()> {
        self.semaphore
            .clone()
            .try_acquire_owned()
            .map_err(|_| ())
    }

    pub fn max(&self) -> usize {
        self.max
    }

    /// 当前在途数 = max - 可用许可数。
    pub fn in_flight(&self) -> usize {
        self.max.saturating_sub(self.semaphore.available_permits())
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn acquire_up_to_limit_and_reject() {
        let gate = ConcurrencyGate::new(2);
        assert_eq!(gate.max(), 2);
        let p1 = gate.try_acquire().unwrap();
        let p2 = gate.try_acquire().unwrap();
        assert_eq!(gate.in_flight(), 2);
        assert!(gate.try_acquire().is_err());
        drop(p1);
        assert_eq!(gate.in_flight(), 1);
        let p3 = gate.try_acquire().unwrap();
        assert!(gate.try_acquire().is_err());
        drop(p2);
        drop(p3);
        assert_eq!(gate.in_flight(), 0);
    }
}
