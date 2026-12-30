#!/usr/bin/env python3
"""egmctl — EGM SDK skill companion CLI (python3 stdlib only).

把固定事实、构建/验收动作与地址/配置校验程序化；skill 只保留流程与红线。

子命令：
  info [--json]                 输出 SDK / skill 版本、坐标、产物、文档路径
  preflight [--json]            核对仓库结构、版本口径与本地工具
  verify [--skip-android]       转调 scripts/verify.sh
  build-rust [--abi ABIs]       转调 android/build-rust.sh
  build-android                 转调 android/gradlew 的测试/AAR/本地 maven 任务
  package                       转调 scripts/package-release.sh
  validate-addresses A... [--json]  校验/规范化 bindAddresses 列表
  validate-config FILE|- [--json]   校验 EGM JSON 的 network.addresses / bind.address 及 0.10.1 严格扩展键校验

退出码：0 通过/成功 · 1 校验失败/脚本失败 · 2 用法错误或找不到 EGM 仓库
"""

import argparse
import ipaddress
import json
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT_MARKERS = ("Cargo.toml", "android/egm/build.gradle.kts", "skills/egm/SKILL.md")
DOC_FILES = (
    "README.md",
    "docs/SPEC.md",
    "docs/ANDROID.md",
    "docs/CORE-API.md",
    "docs/NETWORK-ACCESS.md",
    "android/egm/README.md",
)
REQUIRED_FILES = (
    "Cargo.toml",
    "android/egm/build.gradle.kts",
    "android/egm/src/main/kotlin/com/elegantgeek/egm/EgmServer.kt",
    "android/egm/src/main/kotlin/com/elegantgeek/egm/EgmNetworks.kt",
    "skills/egm/SKILL.md",
    "scripts/verify.sh",
    "scripts/package-release.sh",
    ".github/workflows/ci.yml",
) + DOC_FILES

# 0.10.1 协议兼容 / 健壮性模糊 / 多 ABI 互操作 / 端到端测试文件
TEST_FILES = (
    "egm-core/tests/protocol_compat.rs",
    "egm-core/tests/robustness_fuzz.rs",
    "egm-core/tests/protocol_interop.rs",
    "egm-core/tests/features_e2e.rs",
)

# 0.10.1 能力摘要（供 info 输出；事实以源码为准）
CAPABILITIES = (
    "pagination",
    "context-tools",
    "notifications",
    "legacy-subscriptions-isolated",
    "tasks",
    "task-concurrency-limit",
    "rbac-principals",
    "rbac-default-deny",
    "rbac-strict-body",
    "jwt",
    "oauth-protected-resource",
    "tls-mtls",
    "tls-concurrent-handshake",
    "rate-limit",
    "audit",
    "audit-persist-path",
    "metrics",
    "notify-resource-updated",
    "tools-sorted-by-name",
    "output-schema-object",
)


def find_repo(explicit=None):
    candidates = []
    if explicit:
        candidates.append(explicit)
    if os.environ.get("EGM_ROOT"):
        candidates.append(os.environ["EGM_ROOT"])
    cwd = Path.cwd()
    candidates.extend([cwd, *cwd.parents])
    seen = set()
    for cand in candidates:
        p = Path(cand).expanduser().resolve()
        if p in seen:
            continue
        seen.add(p)
        if all((p / m).exists() for m in ROOT_MARKERS):
            return p
    return None


def fail(msg, code=1):
    print(msg, file=sys.stderr)
    return code


def read_text(path):
    return path.read_text(encoding="utf-8")


def parse_versions(repo):
    cargo = read_text(repo / "Cargo.toml")
    m = re.search(r'(?ms)^\[workspace\.package\].*?^version\s*=\s*"([^"]+)"', cargo)
    cargo_ver = m.group(1) if m else None
    server = read_text(repo / "android/egm/src/main/kotlin/com/elegantgeek/egm/EgmServer.kt")
    m = re.search(r'var\s+version\s*:\s*String\s*=\s*"([^"]+)"', server)
    server_ver = m.group(1) if m else None
    gradle = read_text(repo / "android/egm/build.gradle.kts")
    gradle_has = lambda v: bool(v and re.search(r'version\s*=\s*"' + re.escape(v) + r'"', gradle))
    skill_text = read_text(repo / "skills/egm/SKILL.md")
    m = re.search(r'(?m)^\s{2}version:\s*"([^"]+)"', skill_text)
    skill_ver = m.group(1) if m else None
    desc = re.search(r'(?m)^description:\s*"(.*)"', skill_text)
    desc_v = re.search(r'V([0-9][^ ]*)', desc.group(1)).group(1) if desc and re.search(r'V([0-9][^ ]*)', desc.group(1)) else None
    return {
        "cargo": cargo_ver,
        "kotlin_default": server_ver,
        "gradle_has_kotlin": gradle_has(server_ver),
        "skill": skill_ver,
        "skill_description": desc_v,
    }


def cmd_info(args):
    repo = find_repo(args.repo)
    if not repo:
        return fail("找不到 EGM 仓库；请在仓库内执行或传 --repo / EGM_ROOT", 2)
    v = parse_versions(repo)
    sdk = v["kotlin_default"] or v["cargo"] or "unknown"
    skill = v["skill"] or "unknown"
    dist = repo / "dist"
    artifacts = sorted(p.name for p in dist.glob("EGM-*") if p.is_file()) if dist.is_dir() else []
    data = {
        "repo": str(repo),
        "sdk_version": sdk,
        "skill_version": skill,
        "android_coord": f"com.elegantgeek.egm:egm:{sdk}",
        "artifacts": artifacts,
        "docs": list(DOC_FILES),
        "capabilities": list(CAPABILITIES),
        "cli": str(Path(__file__).resolve()),
    }
    if args.json:
        print(json.dumps(data, ensure_ascii=False, indent=2))
    else:
        print(f"EGM repo: {repo}")
        print(f"SDK: {sdk}  ({data['android_coord']})")
        print(f"skill: V{skill}")
        print("capabilities: " + ", ".join(CAPABILITIES))
        print("artifacts: " + (", ".join(artifacts) if artifacts else "(dist/ 未生成)"))
        print("docs: " + ", ".join(DOC_FILES))
    return 0


def cmd_preflight(args):
    repo = find_repo(args.repo)
    if not repo:
        return fail("找不到 EGM 仓库；请在仓库内执行或传 --repo / EGM_ROOT", 2)
    issues = []
    warnings = []
    for f in REQUIRED_FILES:
        if not (repo / f).is_file():
            issues.append(f"缺少文件: {f}")
    for f in TEST_FILES:
        if not (repo / f).is_file():
            issues.append(f"缺少测试文件: {f}")
    v = parse_versions(repo)
    cargo = v["cargo"]
    kotlin = v["kotlin_default"]
    skill = v["skill"]
    if not cargo:
        issues.append("无法解析 Cargo.toml [workspace.package].version")
    if not kotlin:
        issues.append("无法解析 EgmServer.kt Builder.version 默认值")
    if cargo and kotlin and cargo != kotlin:
        issues.append(f"版本不一致: Cargo={cargo} Kotlin={kotlin}")
    if kotlin and not v["gradle_has_kotlin"]:
        issues.append(f"android/egm/build.gradle.kts 未声明 version = \"{kotlin}\"")
    if not skill:
        issues.append("无法解析 skills/egm/SKILL.md metadata.version")
    if skill and v["skill_description"] != skill:
        issues.append(f"skill description 版本 V{v['skill_description']} != metadata.version {skill}")
    if skill:
        for f in ("README.md", "CHANGELOG.md"):
            text = read_text(repo / f) if (repo / f).is_file() else ""
            if f"V{skill}" not in text:
                issues.append(f"{f} 未出现 skill 版本 V{skill}")
    if kotlin:
        readme = read_text(repo / "README.md") if (repo / "README.md").is_file() else ""
        if kotlin not in readme:
            issues.append(f"README.md 未出现 SDK 版本 {kotlin}")
        changelog = read_text(repo / "CHANGELOG.md") if (repo / "CHANGELOG.md").is_file() else ""
        if f"## {kotlin}" not in changelog:
            issues.append(f"CHANGELOG.md 未出现 ## {kotlin}")
    dist = repo / "dist"
    if dist.is_dir() and kotlin:
        sums = dist / f"EGM-SHA256SUMS-v{kotlin}.txt"
        if not sums.is_file():
            warnings.append(f"dist/ 缺少 {sums.name}")
        else:
            for line in sums.read_text(encoding="utf-8").splitlines():
                parts = line.split()
                if len(parts) != 2:
                    continue
                expected, name = parts
                p = dist / name
                if not p.is_file():
                    issues.append(f"dist 缺少资产: {name}")
                    continue
                import hashlib
                got = hashlib.sha256(p.read_bytes()).hexdigest()
                if got != expected:
                    issues.append(f"dist 校验失败: {name}")
    else:
        warnings.append("dist/ 未生成（打包前可忽略）")
    for tool in ("bash", "python3", "java"):
        if not any((Path(p) / tool).exists() for p in os.environ.get("PATH", "").split(os.pathsep) if p):
            warnings.append(f"PATH 未找到 {tool}")
    if not any(os.environ.get(k) for k in ("ANDROID_HOME", "ANDROID_SDK_ROOT", "ANDROID_NDK_HOME", "ANDROID_NDK_ROOT")):
        warnings.append("未检测到 ANDROID_HOME/ANDROID_SDK_ROOT/ANDROID_NDK_HOME（仅 Android 构建需要）")
    data = {"repo": str(repo), "ok": not issues, "issues": issues, "warnings": warnings, **v}
    if args.json:
        print(json.dumps(data, ensure_ascii=False, indent=2))
    else:
        if issues:
            for x in issues:
                print(f"FAIL: {x}")
        else:
            print(f"OK: EGM repo={repo} sdk={kotlin} skill=V{skill}")
        for x in warnings:
            print(f"WARN: {x}")
    return 0 if not issues else 1


def run_subprocess(repo, cmd, cwd=None, env=None):
    full_env = os.environ.copy()
    if env:
        full_env.update(env)
    proc = subprocess.run(cmd, cwd=str(cwd or repo), env=full_env)
    return proc.returncode


def require_repo(args):
    repo = find_repo(args.repo)
    if not repo:
        fail("找不到 EGM 仓库；请在仓库内执行或传 --repo / EGM_ROOT", 2)
    return repo

def cmd_verify(args):
    repo = require_repo(args)
    if not repo:
        return 2
    cmd = ["bash", "scripts/verify.sh"]
    if args.skip_android:
        cmd.append("--skip-android")
    return run_subprocess(repo, cmd)


def cmd_package(args):
    repo = require_repo(args)
    if not repo:
        return 2
    return run_subprocess(repo, ["bash", "scripts/package-release.sh"])


def cmd_build_rust(args):
    repo = require_repo(args)
    if not repo:
        return 2
    env = {}
    if args.abi:
        env["ABIS"] = args.abi
    return run_subprocess(repo, ["bash", "build-rust.sh"], cwd=repo / "android", env=env)


def cmd_build_android(args):
    repo = require_repo(args)
    if not repo:
        return 2
    return run_subprocess(
        repo,
        [
            "./gradlew",
            ":egm:testDebugUnitTest",
            ":egm:assembleRelease",
            ":egm:publishReleasePublicationToMavenRepository",
            "--offline",
            "--no-build-cache",
        ],
        cwd=repo / "android",
    )


def validate_one(raw):
    s = raw.strip() if isinstance(raw, str) else ""
    if not s:
        raise ValueError(f"builder.bindAddresses 不能为空，仅支持 IPv4 地址字面量，实际 '{raw}'")
    try:
        ip = ipaddress.ip_address(s)
    except ValueError:
        raise ValueError(f"builder.bindAddresses 不是合法 IPv4 地址字面量（禁止主机名 / DNS 解析 / IPv6），实际 '{raw}'")
    if not isinstance(ip, ipaddress.IPv4Address):
        raise ValueError(f"builder.bindAddresses 不是合法 IPv4 地址字面量（禁止主机名 / DNS 解析 / IPv6），实际 '{raw}'")
    text = str(ip)
    if text == "0.0.0.0":
        raise ValueError(f"builder.bindAddresses 不允许未指定地址（0.0.0.0），实际 '{raw}'")
    if text == "255.255.255.255":
        raise ValueError(f"builder.bindAddresses 不允许广播地址（255.255.255.255），实际 '{raw}'")
    if ip.is_link_local:
        raise ValueError(f"builder.bindAddresses 不允许链路本地地址（169.254.0.0/16），实际 '{raw}'")
    if ip.is_multicast:
        raise ValueError(f"builder.bindAddresses 不允许组播地址（224.0.0.0/4），实际 '{raw}'")
    return text


def validate_list(raws):
    if not raws:
        raise ValueError("builder.bindAddresses 不能为空：至少需要一个具体 IPv4 地址，实际 []")
    out = []
    for raw in raws:
        if not isinstance(raw, str):
            raise ValueError(f"builder.bindAddresses 元素必须是字符串，实际 {raw!r}")
        val = validate_one(raw)
        if val not in out:
            out.append(val)
    return out


def cmd_validate_addresses(args):
    try:
        out = validate_list(args.addresses)
    except ValueError as e:
        print(str(e), file=sys.stderr)
        return 1
    if args.json:
        print(json.dumps(out, ensure_ascii=False))
    else:
        print("\n".join(out))
    return 0


def _is_number(x):
    return isinstance(x, (int, float)) and not isinstance(x, bool)


def _check_bool(obj, key, path):
    v = obj.get(key)
    if v is not None and not isinstance(v, bool):
        raise ValueError(f"{path}.{key} 必须是布尔值")
    return v


def _check_int(obj, key, path, minimum=None, maximum=None):
    v = obj.get(key)
    if v is None:
        return None
    if not isinstance(v, int) or isinstance(v, bool):
        raise ValueError(f"{path}.{key} 必须是整数")
    if minimum is not None and v < minimum:
        raise ValueError(f"{path}.{key} 必须 >= {minimum}，实际 {v}")
    if maximum is not None and v > maximum:
        raise ValueError(f"{path}.{key} 必须 <= {maximum}，实际 {v}")
    return v


def _check_str(obj, key, path):
    v = obj.get(key)
    if v is not None and not isinstance(v, str):
        raise ValueError(f"{path}.{key} 必须是字符串")
    return v


def _check_str_list(obj, key, path, nonempty=False):
    v = obj.get(key)
    if v is None:
        return None
    if not isinstance(v, list) or not all(isinstance(x, str) for x in v):
        raise ValueError(f"{path}.{key} 必须是字符串数组")
    if nonempty and not v:
        raise ValueError(f"{path}.{key} 不能为空数组")
    return v


def _validate_pagination(p, path):
    if not isinstance(p, dict):
        raise ValueError(f"{path} 必须是对象")
    _check_int(p, "pageSize", path, minimum=0)


def _validate_tasks(p, path):
    if not isinstance(p, dict):
        raise ValueError(f"{path} 必须是对象")
    _check_bool(p, "enabled", path)
    _check_int(p, "pollIntervalMs", path, minimum=1)
    _check_int(p, "ttlMs", path, minimum=1)


def _validate_rate_limit(p, path):
    if not isinstance(p, dict):
        raise ValueError(f"{path} 必须是对象")
    enabled = _check_bool(p, "enabled", path)
    rps = p.get("requestsPerSecond")
    if rps is not None and (not _is_number(rps) or rps < 0):
        raise ValueError(f"{path}.requestsPerSecond 必须是有限非负数")
    if enabled and (rps is None or not _is_number(rps) or rps <= 0):
        raise ValueError(f"{path}.enabled 为 true 时 requestsPerSecond 必须 > 0")
    _check_int(p, "burst", path, minimum=0)
    _check_bool(p, "perToken", path)


def _validate_audit(p, path):
    if not isinstance(p, dict):
        raise ValueError(f"{path} 必须是对象")
    _check_bool(p, "enabled", path)
    capacity = _check_int(p, "capacity", path, minimum=1)
    if capacity is not None and capacity < 1:
        raise ValueError(f"{path}.capacity 必须 >= 1")
    _check_str(p, "persistPath", path)


def _validate_principals(principals, path, base_token=None):
    if not isinstance(principals, list):
        raise ValueError(f"{path} 必须是数组")
    names = set()
    tokens = set()
    for i, item in enumerate(principals):
        if not isinstance(item, dict):
            raise ValueError(f"{path}[{i}] 必须是对象")
        name = item.get("name")
        token = item.get("token")
        if not isinstance(name, str) or not name.strip():
            raise ValueError(f"{path}[{i}].name 必须是非空字符串")
        if not isinstance(token, str) or not token.strip():
            raise ValueError(f"{path}[{i}].token 必须是非空字符串")
        if name in names:
            raise ValueError(f"{path}[{i}].name 重复: {name!r}")
        if token in tokens:
            raise ValueError(f"{path}[{i}].token 重复: {token!r}")
        if base_token is not None and token == base_token:
            raise ValueError(f"{path}[{i}].token 不得与 auth.token 重复")
        names.add(name)
        tokens.add(token)
        scopes = item.get("scopes")
        if scopes is not None and (not isinstance(scopes, list) or not all(isinstance(x, str) for x in scopes)):
            raise ValueError(f"{path}[{i}].scopes 必须是字符串数组（缺省/空 = 默认拒绝）")


def _validate_jwt(p, path):
    if not isinstance(p, dict):
        raise ValueError(f"{path} 必须是对象")
    _check_bool(p, "enabled", path)
    alg = p.get("algorithm")
    if alg is not None and alg not in ("HS256", "RS256", "ES256"):
        raise ValueError(f"{path}.algorithm 必须是 HS256/RS256/ES256，实际 '{alg}'")
    secret = p.get("secret")
    public_key = p.get("publicKeyPem")
    for k in ("issuer", "audience", "scopeClaim"):
        _check_str(p, k, path)
    _check_int(p, "leewaySecs", path, minimum=0)
    enabled = p.get("enabled")
    if enabled is not False:
        if alg == "HS256":
            if not isinstance(secret, str) or not secret.strip():
                raise ValueError(f"{path}.algorithm=HS256 时必须提供 secret")
            if len(secret.encode("utf-8")) < 32:
                raise ValueError(f"{path}.secret 至少 32 字节，实际 {len(secret.encode('utf-8'))} 字节")
        elif alg in ("RS256", "ES256"):
            if not isinstance(public_key, str) or not public_key.strip():
                raise ValueError(f"{path}.algorithm={alg} 时必须提供 publicKeyPem")


def _validate_oauth(p, path):
    if not isinstance(p, dict):
        raise ValueError(f"{path} 必须是对象")
    res = p.get("protectedResource")
    if res is None:
        return
    if not isinstance(res, dict):
        raise ValueError(f"{path}.protectedResource 必须是对象")
    if not isinstance(res.get("resource"), str):
        raise ValueError(f"{path}.protectedResource.resource 必须是字符串")
    _check_str_list(res, "authorizationServers", f"{path}.protectedResource", nonempty=True)
    _check_str_list(res, "scopesSupported", f"{path}.protectedResource")


def _validate_tls(p, path):
    if not isinstance(p, dict):
        raise ValueError(f"{path} 必须是对象")
    enabled = _check_bool(p, "enabled", path)
    cert = _check_str(p, "certPath", path)
    key = _check_str(p, "keyPath", path)
    ca = _check_str(p, "clientCaPath", path)
    client_auth = p.get("clientAuth")
    if client_auth is not None and client_auth not in ("none", "optional", "require"):
        raise ValueError(f"{path}.clientAuth 必须是 none/optional/require，实际 '{client_auth}'")
    if enabled:
        if not cert or not key:
            raise ValueError(f"{path}.enabled 为 true 时必须提供 certPath 与 keyPath")
        if client_auth is not None and client_auth != "none" and not ca:
            raise ValueError(f"{path}.clientAuth={client_auth} 时必须提供 clientCaPath")


def validate_config_obj(obj):
    if not isinstance(obj, dict):
        raise ValueError("配置 JSON 顶层必须是对象")

    # 0.10.1 扩展键校验（未知顶层键按 config.rs 约定忽略）
    if "pagination" in obj:
        _validate_pagination(obj["pagination"], "pagination")
    if "logging" in obj:
        _check_bool(obj["logging"], "enabled", "logging")
    if "elicitation" in obj:
        _check_bool(obj["elicitation"], "enabled", "elicitation")
    if "tasks" in obj:
        _validate_tasks(obj["tasks"], "tasks")
    if "rateLimit" in obj:
        _validate_rate_limit(obj["rateLimit"], "rateLimit")
    if "audit" in obj:
        _validate_audit(obj["audit"], "audit")
    auth = obj.get("auth")
    if auth is not None:
        if not isinstance(auth, dict):
            raise ValueError("auth 必须是对象")
        base_token = auth.get("token")
        if base_token is not None and (not isinstance(base_token, str) or not base_token.strip()):
            raise ValueError("auth.token 必须是非空字符串")
        if "principals" in auth:
            _validate_principals(auth["principals"], "auth.principals", base_token)
        if "jwt" in auth:
            _validate_jwt(auth["jwt"], "auth.jwt")
    if "oauth" in obj:
        _validate_oauth(obj["oauth"], "oauth")
    if "tls" in obj:
        _validate_tls(obj["tls"], "tls")

    # 网络 / 绑定地址（既有校验）
    if "network" in obj:
        net = obj["network"]
        if not isinstance(net, dict):
            raise ValueError("network 必须是对象")
        if "mode" in net or "selectedIps" in net:
            raise ValueError("仅支持 network.addresses（具体 IPv4 字符串数组）")
        addrs = net.get("addresses", ["127.0.0.1"])
        if not isinstance(addrs, list) or not all(isinstance(x, str) for x in addrs):
            raise ValueError("network.addresses must be an array of IP strings")
        return {"network": {"addresses": validate_list(addrs)}}
    bind = obj.get("bind")
    if bind is None:
        return {"network": {"addresses": ["127.0.0.1"]}}
    if not isinstance(bind, dict):
        raise ValueError("bind 必须是对象")
    addr = bind.get("address")
    if addr is None:
        return {"network": {"addresses": ["127.0.0.1"]}}
    if not isinstance(addr, str):
        raise ValueError("bind.address 必须是字符串")
    if addr.strip() in ("", "127.0.0.1", "localhost"):
        return {"network": {"addresses": ["127.0.0.1"]}}
    if addr.strip() == "0.0.0.0":
        raise ValueError("bind.address 不允许 0.0.0.0；请使用 network.addresses 列具体 IPv4")
    return {"network": {"addresses": validate_list([addr])}}


def cmd_validate_config(args):
    try:
        if args.path == "-":
            text = sys.stdin.read()
        else:
            text = Path(args.path).expanduser().read_text(encoding="utf-8")
        obj = json.loads(text)
        out = validate_config_obj(obj)
    except (OSError, json.JSONDecodeError, ValueError) as e:
        print(f"配置校验失败: {e}", file=sys.stderr)
        return 1
    if args.json:
        print(json.dumps(out, ensure_ascii=False))
    else:
        print("OK: network.addresses = " + json.dumps(out["network"]["addresses"], ensure_ascii=False))
    return 0


def build_parser():
    p = argparse.ArgumentParser(prog="egmctl", description="EGM SDK skill companion CLI")
    sub = p.add_subparsers(dest="command", required=True)

    def add_repo(sp):
        sp.add_argument("--repo", help="EGM 仓库根（默认当前目录向上查找或 EGM_ROOT）")

    sp = sub.add_parser("info", help="输出 SDK / skill / 产物 / 文档事实")
    add_repo(sp)
    sp.add_argument("--json", action="store_true")
    sp.set_defaults(func=cmd_info)

    sp = sub.add_parser("preflight", help="核对仓库结构、版本与工具")
    add_repo(sp)
    sp.add_argument("--json", action="store_true")
    sp.set_defaults(func=cmd_preflight)

    sp = sub.add_parser("verify", help="执行 scripts/verify.sh")
    add_repo(sp)
    sp.add_argument("--skip-android", action="store_true")
    sp.set_defaults(func=cmd_verify)

    sp = sub.add_parser("package", help="执行 scripts/package-release.sh")
    add_repo(sp)
    sp.set_defaults(func=cmd_package)

    sp = sub.add_parser("build-rust", help="执行 android/build-rust.sh")
    add_repo(sp)
    sp.add_argument("--abi", help="传给 ABIS 环境变量，如 'arm64-v8a x86_64'")
    sp.set_defaults(func=cmd_build_rust)

    sp = sub.add_parser("build-android", help="执行 android/gradlew 测试/AAR/maven 发布任务")
    add_repo(sp)
    sp.set_defaults(func=cmd_build_android)

    sp = sub.add_parser("validate-addresses", help="校验/规范化 bindAddresses 列表")
    sp.add_argument("addresses", nargs="*", help="具体 IPv4 列表；空列表会报错")
    sp.add_argument("--json", action="store_true")
    sp.set_defaults(func=cmd_validate_addresses)

    sp = sub.add_parser("validate-config", help="校验 EGM 配置 JSON")
    sp.add_argument("path", help="JSON 文件路径，或 - 从 stdin 读")
    sp.add_argument("--json", action="store_true")
    sp.set_defaults(func=cmd_validate_config)
    return p


def main(argv=None):
    parser = build_parser()
    args = parser.parse_args(argv)
    try:
        return args.func(args)
    except KeyboardInterrupt:
        return 130


if __name__ == "__main__":
    sys.exit(main())
