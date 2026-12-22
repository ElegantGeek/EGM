#!/usr/bin/env python3
"""EGM 端证据采集：HTTP 启动卡点 + stdio 链路样本。

背景：本轮 EGM HTTP 传输在启动时 panic（见 INTEROP.md 问题 F1），端口未监听；
本脚本先记录 HTTP 卡点证据，再退而通过 stdio 传输采集 handler 层行为样本，
供双端对照与后续 HTTP 链路恢复后复核。

证据落盘： docs/evidence/interop/egm-client/
"""
from __future__ import annotations

import json
import os
import subprocess
import sys
import time

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, ".."))
EV = os.path.join(ROOT, "docs", "evidence", "interop", "egm-client")
BIN = os.path.join(ROOT, "target", "debug", "egm-demo-server")

STDIO_CASES = [
    (1, "initialize", {"jsonrpc": "2.0", "id": 1, "method": "initialize",
        "params": {"protocolVersion": "2025-11-25", "capabilities": {},
                   "clientInfo": {"name": "egm-interop-client", "version": "0.1.0"}}}),
    (2, "tools-list", {"jsonrpc": "2.0", "id": 2, "method": "tools/list"}),
    (3, "call-status", {"jsonrpc": "2.0", "id": 3, "method": "tools/call",
        "params": {"name": "egm_server_status", "arguments": {}}}),
    (4, "call-audit-tail", {"jsonrpc": "2.0", "id": 4, "method": "tools/call",
        "params": {"name": "egm_audit_tail", "arguments": {"limit": 5}}}),
    (5, "unknown-method", {"jsonrpc": "2.0", "id": 5, "method": "foo/bar"}),
    (6, "unknown-tool", {"jsonrpc": "2.0", "id": 6, "method": "tools/call",
        "params": {"name": "no_such_tool", "arguments": {}}}),
    (7, "resources-list", {"jsonrpc": "2.0", "id": 7, "method": "resources/list"}),
    (8, "prompts-list", {"jsonrpc": "2.0", "id": 8, "method": "prompts/list"}),
]


def record_http_panic() -> None:
    os.makedirs(EV, exist_ok=True)
    if not os.path.exists(BIN):
        with open(os.path.join(EV, "00-http-startup-panic.txt"), "w") as f:
            f.write(f"二进制不存在: {BIN}\n")
        return
    proc = subprocess.run(
        [BIN, "--transport", "http", "--addr", "127.0.0.1:7310", "--token", "dev-token"],
        capture_output=True, text=True, timeout=6)
    out = (proc.stdout or "") + (proc.stderr or "")
    listening = "7310" in subprocess.run(["ss", "-ltn"], capture_output=True, text=True).stdout
    with open(os.path.join(EV, "00-http-startup-panic.txt"), "w") as f:
        f.write(f"命令: {BIN} --transport http --addr 127.0.0.1:7310 --token dev-token\n")
        f.write(f"时间: {time.strftime('%Y-%m-%dT%H:%M:%S%z')}\n")
        f.write(f"退出码: {proc.returncode}\n")
        f.write(f"7310 监听: {listening}\n--- stderr/stdout ---\n{out}\n")


def run_stdio() -> None:
    if not os.path.exists(BIN):
        print(f"二进制不存在: {BIN}，跳过 stdio 采集")
        return
    stdin_payload = "\n".join(json.dumps(c[2], ensure_ascii=False) for c in STDIO_CASES) + "\n"
    proc = subprocess.run([BIN, "--transport", "stdio"], input=stdin_payload,
                          capture_output=True, text=True, timeout=6)
    os.makedirs(os.path.join(EV, "stdio"), exist_ok=True)
    responses: dict[int, str] = {}
    for line in proc.stdout.splitlines():
        line = line.strip()
        if not line:
            continue
        try:
            msg = json.loads(line)
            rid = msg.get("id")
            if isinstance(rid, int):
                responses[rid] = line
        except json.JSONDecodeError:
            continue
    for num, name, req in STDIO_CASES:
        d = os.path.join(EV, "stdio")
        with open(os.path.join(d, f"{num:02d}-{name}.request.json"), "w", encoding="utf-8") as f:
            json.dump(req, f, ensure_ascii=False, indent=1)
        with open(os.path.join(d, f"{num:02d}-{name}.response.body"), "w", encoding="utf-8") as f:
            f.write(responses.get(req["id"], "<无匹配响应>\n"))
        print(f"[{num:02d}] {name}: {responses.get(req['id'], '<no response>')[:160]}")
    if proc.stderr.strip():
        with open(os.path.join(EV, "stdio", "stderr.txt"), "w") as f:
            f.write(proc.stderr)


def main():
    record_http_panic()
    run_stdio()
    print(f"\n证据目录: {EV}")


if __name__ == "__main__":
    main()
