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
  validate-config FILE|- [--json]   校验 EGM JSON 的 network.addresses / bind.address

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
) + DOC_FILES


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
        "cli": str(Path(__file__).resolve()),
    }
    if args.json:
        print(json.dumps(data, ensure_ascii=False, indent=2))
    else:
        print(f"EGM repo: {repo}")
        print(f"SDK: {sdk}  ({data['android_coord']})")
        print(f"skill: V{skill}")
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


def validate_config_obj(obj):
    if not isinstance(obj, dict):
        raise ValueError("配置 JSON 顶层必须是对象")
    if "network" in obj:
        net = obj["network"]
        if not isinstance(net, dict):
            raise ValueError("network 必须是对象")
        if "mode" in net or "selectedIps" in net:
            raise ValueError("network.mode / network.selectedIps 已在 EGM 0.6.0 移除；请使用 network.addresses 列具体 IPv4")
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
        raise ValueError("bind.address \"0.0.0.0\" 已在 EGM 0.6.0 移除；请使用 network.addresses 列具体 IPv4")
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
