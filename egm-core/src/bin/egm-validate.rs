//! 配置校验 CLI 入口（egmctl 复用 Rust schema + validate 唯一规则源）。
//!
//! 用法：
//! - `egm-validate`（从 stdin 读取 JSON）
//! - `egm-validate <file>` 或 `egm-validate -`
//! 成功：stdout 输出规范化摘要 JSON，退出码 0；失败：stderr 输出错误，退出码 1。

use std::io::Read;

fn main() {
    let args: Vec<String> = std::env::args().collect();
    let input = match args.get(1).map(String::as_str) {
        None | Some("-") => {
            let mut buf = String::new();
            if let Err(err) = std::io::stdin().read_to_string(&mut buf) {
                eprintln!("failed to read stdin: {err}");
                std::process::exit(1);
            }
            buf
        }
        Some(path) => match std::fs::read_to_string(path) {
            Ok(s) => s,
            Err(err) => {
                eprintln!("failed to read {path}: {err}");
                std::process::exit(1);
            }
        },
    };
    match egm_core::config::validate_config_summary(&input) {
        Ok(summary) => println!("{summary}"),
        Err(err) => {
            eprintln!("{err}");
            std::process::exit(1);
        }
    }
}
