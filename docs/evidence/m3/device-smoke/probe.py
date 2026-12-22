#!/usr/bin/env python3
"""EGM M3 真机/远端只读探测：initialize → tools/list → tools/call（成功 + 异常分支）。

用法：
  python3 probe.py --base http://127.0.0.1:18888/mcp --token <dev-token> --out .
端口转发（真机）：
  adb forward tcp:18888 tcp:<demo-app-port>
"""
import argparse
import json
import os
import time
import urllib.error
import urllib.request

CASES = [
    ("01-initialize", "initialize", {
        "protocolVersion": "2025-11-25",
        "capabilities": {},
        "clientInfo": {"name": "egm-device-probe", "version": "0.1.0"},
    }),
    ("02-tools-list", "tools/list", {}),
    ("03-call-echo", "tools/call", {
        "name": "demo_echo", "arguments": {"text": "hello-device"},
    }),
    ("04-call-add", "tools/call", {
        "name": "demo_add", "arguments": {"a": 1, "b": 2},
    }),
    ("05-call-failing", "tools/call", {
        "name": "demo_failing", "arguments": {},
    }),
]


def call(base, token, out, tag, method, params, id_counter, session):
    payload = {"jsonrpc": "2.0", "id": next(id_counter), "method": method}
    if params:
        payload["params"] = params
    body = json.dumps(payload, ensure_ascii=False).encode()
    req = urllib.request.Request(base, data=body, method="POST")
    req.add_header("Content-Type", "application/json")
    # Streamable HTTP 要求同时声明两种响应类型；会话头在 initialize 后回传。
    req.add_header("Accept", "application/json, text/event-stream")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    if session.get("id"):
        req.add_header("Mcp-Session-Id", session["id"])
    t0 = time.time()
    try:
        with urllib.request.urlopen(req, timeout=10) as r:
            status, hdrs, resp = r.status, dict(r.headers), r.read()
    except urllib.error.HTTPError as e:
        status, hdrs, resp = e.code, dict(e.headers), e.read()
    except Exception as e:
        status, hdrs, resp = -1, {"error": repr(e)}, b""
    ms = int((time.time() - t0) * 1000)

    # 大小写不敏感提取会话 id
    for k, v in hdrs.items():
        if k and k.lower() == "mcp-session-id":
            session["id"] = v
            break

    with open(f"{out}/{tag}.request.json", "w") as f:
        json.dump(payload, f, ensure_ascii=False, indent=1)
    with open(f"{out}/{tag}.response.headers", "w") as f:
        f.write(f"HTTP/1.1 {status}\n")
        for k, v in hdrs.items():
            f.write(f"{k}: {v}\n")
        f.write(f"\n[elapsed_ms={ms}]\n")
    with open(f"{out}/{tag}.response.body", "wb") as f:
        f.write(resp)
    brief = resp[:260].decode(errors="replace")
    print(f"[{tag}] HTTP {status} {ms}ms :: {brief}")
    return status, resp


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--base", required=True)
    ap.add_argument("--token", default="")
    ap.add_argument("--out", default=os.path.dirname(os.path.abspath(__file__)))
    args = ap.parse_args()

    os.makedirs(args.out, exist_ok=True)
    counter = iter(range(1, 100))
    session = {}
    for tag, method, params in CASES:
        call(args.base, args.token, args.out, tag, method, params, counter, session)


if __name__ == "__main__":
    main()
