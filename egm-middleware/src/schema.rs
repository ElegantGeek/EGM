//! 最小 JSON Schema 校验器（SPEC §8.1），不引入新依赖。
//!
//! 支持：type（字符串或数组，含 integer/number/string/boolean/object/array/null）、
//! required、properties、additionalProperties:false → unknown_field、enum、
//! minimum/maximum → range、minLength/maxLength → range、pattern → format、
//! items（数组逐项递归）、嵌套 object/array。path 为 JSON Pointer（根 `""`，
//! 字段 `/field`，数组 `/items/2/name`）。不回显输入值。

use crate::envelope::{Issue, IssueCode};
use serde_json::Value;

/// 按 schema 校验入参，返回字段级问题列表（未截断）。
pub fn validate_args(schema: &Value, args: &Value) -> Vec<Issue> {
    let mut issues = Vec::new();
    validate(schema, args, "", &mut issues);
    issues
}

/// 条数 ≤ `max_issues` 且 minified JSON 码点 ≤ `max_codepoints`；返回是否发生截断。
pub fn cap_issues(issues: &mut Vec<Issue>, max_issues: usize, max_codepoints: usize) -> bool {
    let mut truncated = false;
    if issues.len() > max_issues {
        issues.truncate(max_issues);
        truncated = true;
    }
    while !issues.is_empty() {
        let serialized = serde_json::to_string(&*issues).unwrap_or_default();
        if serialized.chars().count() <= max_codepoints {
            break;
        }
        issues.pop();
        truncated = true;
    }
    truncated
}

fn join(path: &str, key: &str) -> String {
    if path.is_empty() {
        format!("/{}", key)
    } else {
        format!("{}/{}", path, key)
    }
}

fn type_matches(ty: &str, args: &Value) -> bool {
    match ty {
        "null" => args.is_null(),
        "boolean" => args.is_boolean(),
        "string" => args.is_string(),
        "number" => args.as_f64().is_some(),
        "integer" => args.as_i64().is_some() || args.as_u64().is_some(),
        "object" => args.is_object(),
        "array" => args.is_array(),
        _ => true,
    }
}

fn type_label(types: &[&str]) -> String {
    if types.is_empty() {
        "any".to_string()
    } else {
        types.join(" | ")
    }
}

fn validate(schema: &Value, args: &Value, path: &str, issues: &mut Vec<Issue>) {
    let Some(obj) = schema.as_object() else {
        return;
    };

    // type
    if let Some(t) = obj.get("type") {
        let types: Vec<&str> = match t {
            Value::String(s) => vec![s.as_str()],
            Value::Array(a) => a.iter().filter_map(|v| v.as_str()).collect(),
            _ => Vec::new(),
        };
        if !types.iter().any(|ty| type_matches(ty, args)) {
            issues.push(Issue {
                path: path.to_string(),
                code: IssueCode::Type,
                message: format!("Expected value of type {}.", type_label(&types)),
            });
        }
    }

    // enum
    if let Some(en) = obj.get("enum").and_then(|v| v.as_array()) {
        if !en.iter().any(|e| e == args) {
            issues.push(Issue {
                path: path.to_string(),
                code: IssueCode::Enum,
                message: "Value is not one of the allowed enumeration values.".to_string(),
            });
        }
    }

    match args {
        Value::Object(map) => {
            if let Some(required) = obj.get("required").and_then(|v| v.as_array()) {
                for k in required.iter().filter_map(|v| v.as_str()) {
                    if !map.contains_key(k) {
                        issues.push(Issue {
                            path: join(path, k),
                            code: IssueCode::Missing,
                            message: "Required field is missing.".to_string(),
                        });
                    }
                }
            }
            if let Some(props) = obj.get("properties").and_then(|v| v.as_object()) {
                for (k, sub) in props {
                    if let Some(v) = map.get(k) {
                        validate(sub, v, &join(path, k), issues);
                    }
                }
                if obj.get("additionalProperties") == Some(&Value::Bool(false)) {
                    for k in map.keys() {
                        if !props.contains_key(k) {
                            issues.push(Issue {
                                path: join(path, k),
                                code: IssueCode::UnknownField,
                                message: "Unknown field is not allowed.".to_string(),
                            });
                        }
                    }
                }
            } else if obj.get("additionalProperties") == Some(&Value::Bool(false)) {
                for k in map.keys() {
                    issues.push(Issue {
                        path: join(path, k),
                        code: IssueCode::UnknownField,
                        message: "Unknown field is not allowed.".to_string(),
                    });
                }
            }
        }
        Value::Array(arr) => {
            if let Some(items) = obj.get("items") {
                for (i, v) in arr.iter().enumerate() {
                    validate(items, v, &format!("{}/items/{}", path, i), issues);
                }
            }
        }
        Value::String(s) => {
            if let Some(min) = obj.get("minLength").and_then(|v| v.as_u64()) {
                if s.chars().count() < min as usize {
                    issues.push(Issue {
                        path: path.to_string(),
                        code: IssueCode::Range,
                        message: format!("String is shorter than the minimum length ({}).", min),
                    });
                }
            }
            if let Some(max) = obj.get("maxLength").and_then(|v| v.as_u64()) {
                if s.chars().count() > max as usize {
                    issues.push(Issue {
                        path: path.to_string(),
                        code: IssueCode::Range,
                        message: format!("String is longer than the maximum length ({}).", max),
                    });
                }
            }
            if let Some(pat) = obj.get("pattern").and_then(|v| v.as_str()) {
                if !pattern_match(pat, s) {
                    issues.push(Issue {
                        path: path.to_string(),
                        code: IssueCode::Format,
                        message: "String does not match the required pattern.".to_string(),
                    });
                }
            }
        }
        Value::Number(n) => {
            if let Some(min) = obj.get("minimum").and_then(|v| v.as_f64()) {
                if let Some(v) = n.as_f64() {
                    if v < min {
                        issues.push(Issue {
                            path: path.to_string(),
                            code: IssueCode::Range,
                            message: format!("Number is below the minimum ({}).", min),
                        });
                    }
                }
            }
            if let Some(max) = obj.get("maximum").and_then(|v| v.as_f64()) {
                if let Some(v) = n.as_f64() {
                    if v > max {
                        issues.push(Issue {
                            path: path.to_string(),
                            code: IssueCode::Range,
                            message: format!("Number is above the maximum ({}).", max),
                        });
                    }
                }
            }
        }
        _ => {}
    }
}

// ---------- 极简 pattern 匹配（手写子集，不引 regex 依赖） ----------

#[derive(Clone, Debug)]
enum Tok {
    Char(char),
    Dot,
    Class {
        neg: bool,
        ranges: Vec<(char, char)>,
        literal: Vec<char>,
    },
    Star(Box<Tok>),
    Plus(Box<Tok>),
    Opt(Box<Tok>),
    Repeat(Box<Tok>, usize, usize),
}

fn class_match(class: &Tok, c: char) -> bool {
    let Tok::Class { neg, ranges, literal } = class else { return false };
    let hit = ranges.iter().any(|(lo, hi)| *lo <= c && c <= *hi) || literal.contains(&c);
    hit != *neg
}

fn atom_match(atom: &Tok, text: &[char], ci: usize) -> bool {
    if ci >= text.len() {
        return false;
    }
    match atom {
        Tok::Char(c) => text[ci] == *c,
        Tok::Dot => true,
        Tok::Class { .. } => class_match(atom, text[ci]),
        Tok::Star(a) | Tok::Plus(a) | Tok::Opt(a) => atom_match(a, text, ci),
        Tok::Repeat(a, _, _) => atom_match(a, text, ci),
    }
}

fn parse_pattern(p: &str) -> Option<Vec<Tok>> {
    let mut toks = Vec::new();
    let mut chars = p.chars().peekable();
    while let Some(c) = chars.next() {
        let atom = match c {
            '^' | '$' => continue,
            '.' => Tok::Dot,
            '[' => {
                let mut neg = false;
                let mut first = true;
                let mut raw: Vec<char> = Vec::new();
                loop {
                    let Some(x) = chars.next() else { return None };
                    if x == ']' && !first {
                        break;
                    }
                    if x == '^' && first {
                        neg = true;
                        first = false;
                        continue;
                    }
                    first = false;
                    raw.push(x);
                }
                let mut ranges: Vec<(char, char)> = Vec::new();
                let mut literal: Vec<char> = Vec::new();
                let mut i = 0;
                while i < raw.len() {
                    if i + 2 < raw.len() && raw[i + 1] == '-' {
                        ranges.push((raw[i], raw[i + 2]));
                        i += 3;
                    } else {
                        literal.push(raw[i]);
                        i += 1;
                    }
                }
                Tok::Class {
                    neg,
                    ranges,
                    literal,
                }
            }
            '\\' => {
                let Some(e) = chars.next() else { return None };
                match e {
                    'd' => Tok::Class {
                        neg: false,
                        ranges: vec![('0', '9')],
                        literal: vec![],
                    },
                    'w' => Tok::Class {
                        neg: false,
                        ranges: vec![('a', 'z'), ('A', 'Z'), ('0', '9')],
                        literal: vec!['_'],
                    },
                    's' => Tok::Class {
                        neg: false,
                        ranges: vec![(' ', ' '), ('\t', '\t')],
                        literal: vec![],
                    },
                    _ => Tok::Char(e),
                }
            }
            _ => Tok::Char(c),
        };
        let atom = match chars.peek() {
            Some('*') => {
                chars.next();
                Tok::Star(Box::new(atom))
            }
            Some('+') => {
                chars.next();
                Tok::Plus(Box::new(atom))
            }
            Some('?') => {
                chars.next();
                Tok::Opt(Box::new(atom))
            }
            Some('{') => {
                chars.next();
                let inner: String = chars.by_ref().take_while(|&c| c != '}').collect();
                let mut parts = inner.split(',');
                let min: usize = parts.next()?.parse().ok()?;
                let max: usize = parts.next().and_then(|s| s.parse().ok()).unwrap_or(min);
                Tok::Repeat(Box::new(atom), min, max)
            }
            _ => atom,
        };
        toks.push(atom);
    }
    Some(toks)
}

/// 贪心优先：先消费到上限，再向回退找后续子串匹配。
fn repeat_greedy(
    a: &Tok,
    min: usize,
    max: usize,
    toks: &[Tok],
    ti: usize,
    text: &[char],
    ci: usize,
) -> Option<usize> {
    let mut k = ci;
    while atom_match(a, text, k) && k - ci < max {
        k += 1;
    }
    while k >= ci + min {
        if let Some(end) = m(&toks[ti + 1..], 0, text, k) {
            return Some(end);
        }
        k -= 1;
    }
    None
}

fn m(toks: &[Tok], ti: usize, text: &[char], ci: usize) -> Option<usize> {
    if ti == toks.len() {
        return Some(ci);
    }
    match &toks[ti] {
        Tok::Char(c) => {
            if ci < text.len() && text[ci] == *c {
                m(toks, ti + 1, text, ci + 1)
            } else {
                None
            }
        }
        Tok::Dot => {
            if ci < text.len() {
                m(toks, ti + 1, text, ci + 1)
            } else {
                None
            }
        }
        class @ Tok::Class { .. } => {
            if ci < text.len() && class_match(class, text[ci]) {
                m(toks, ti + 1, text, ci + 1)
            } else {
                None
            }
        }
        Tok::Star(a) => repeat_greedy(a, 0, usize::MAX, toks, ti, text, ci),
        Tok::Plus(a) => repeat_greedy(a, 1, usize::MAX, toks, ti, text, ci),
        Tok::Opt(a) => {
            if let Some(end) = m(&toks[ti + 1..], 0, text, ci) {
                return Some(end);
            }
            if atom_match(a, text, ci) {
                m(&toks[ti + 1..], 0, text, ci + 1)
            } else {
                None
            }
        }
        Tok::Repeat(a, min, max) => repeat_greedy(a, *min, *max, toks, ti, text, ci),
    }
}

/// 极简 pattern 匹配：锚点 `^`/`$`、字面量、`.`、`*`/`+`/`?`、字符类与 `\d\w\s`。
fn pattern_match(pattern: &str, text: &str) -> bool {
    let toks = match parse_pattern(pattern) {
        Some(t) => t,
        None => return true,
    };
    let chars: Vec<char> = text.chars().collect();
    let anchored_start = pattern.starts_with('^');
    let anchored_end = pattern.ends_with('$');
    let starts: Vec<usize> = if anchored_start {
        vec![0]
    } else {
        (0..=chars.len()).collect()
    };
    for s in starts {
        if let Some(end) = m(&toks, 0, &chars, s) {
            if !anchored_end || end == chars.len() {
                return true;
            }
        }
    }
    false
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn pattern_basic() {
        assert!(pattern_match("^[a-z0-9_-]+$", "abc_1-2"));
        assert!(!pattern_match("^[a-z0-9_-]+$", "Abc!"));
        assert!(pattern_match("^\\d{4}-\\d{2}-\\d{2}$", "2026-12-20"));
        assert!(!pattern_match("^\\d{4}-\\d{2}-\\d{2}$", "2026/12/20"));
    }

    #[test]
    fn nested_object_array_issues() {
        let schema = json!({
            "type": "object",
            "required": ["name"],
            "properties": {
                "name": { "type": "string", "minLength": 2 },
                "tags": {
                    "type": "array",
                    "items": { "type": "string", "minLength": 1 }
                }
            },
            "additionalProperties": false
        });
        let args = json!({ "name": "x", "tags": ["ok", 5], "extra": 1 });
        let issues = validate_args(&schema, &args);
        let codes: Vec<(String, IssueCode)> = issues
            .iter()
            .map(|i| (i.path.clone(), i.code))
            .collect();
        assert!(codes.contains(&("/name".into(), IssueCode::Range)));
        assert!(codes.contains(&("/tags/items/1".into(), IssueCode::Type)));
        assert!(codes.contains(&("/extra".into(), IssueCode::UnknownField)));
    }

    #[test]
    fn enum_and_range() {
        let schema = json!({
            "type": "object",
            "properties": {
                "level": { "enum": ["low", "high"] },
                "n": { "minimum": 0, "maximum": 10 }
            }
        });
        let issues = validate_args(&schema, &json!({ "level": "mid", "n": 42 }));
        assert!(issues.iter().any(|i| i.code == IssueCode::Enum && i.path == "/level"));
        assert!(issues.iter().any(|i| i.code == IssueCode::Range && i.path == "/n"));
    }

    #[test]
    fn cap_issues_count_and_codepoints() {
        let mut issues = vec![
            Issue { path: "/a".into(), code: IssueCode::Missing, message: "m".into() },
            Issue { path: "/b".into(), code: IssueCode::Missing, message: "m".into() },
            Issue { path: "/c".into(), code: IssueCode::Missing, message: "m".into() },
        ];
        assert!(cap_issues(&mut issues, 2, 100000));
        assert_eq!(issues.len(), 2);

        let mut big = vec![Issue {
            path: "/x".into(),
            code: IssueCode::Missing,
            message: "y".repeat(500),
        }];
        let truncated = cap_issues(&mut big, 10, 64);
        assert!(truncated);
        assert!(big.is_empty());
    }

    #[test]
    fn issues_do_not_echo_input_values() {
        let schema = json!({ "type": "object", "properties": { "pw": { "type": "string" } } });
        let issues = validate_args(&schema, &json!({ "pw": 12345 }));
        for i in &issues {
            assert!(!i.message.contains("12345"));
        }
    }
}
