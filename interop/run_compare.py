#!/usr/bin/env python3
"""EGM 互操作验证：同一组只读方法分别打 MT MCP 与 EGM demo server，产出对照证据。

用法：
    python3 run_compare.py both        # MT + EGM（EGM 未启动时自动拉起 demo server）
    python3 run_compare.py mt
    python3 run_compare.py egm

证据：
    docs/evidence/interop/mt-live/      （MT 端，与 probe_mt.py 同目录）
    docs/evidence/interop/egm-client/   （EGM 端）
    docs/evidence/interop/comparison.json  （双端对照矩阵，机器可读）

说明：本脚本使用 Python 标准库严格 MCP 客户端（mcp_client.py）。
Rust rmcp 3.16 client 优先方案见 interop/egm-client/（见该目录 README 的构建状态说明）。
"""
from __future__ import annotations

import json
import os
import signal
import subprocess
import sys
import time
import urllib.request

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mcp_client import McpClient, dump_case, write_summary  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, ".."))
EV = os.path.join(ROOT, "docs", "evidence", "interop")

MT = {
    "tag": "mt-live",
    "url": "http://127.0.0.1:18888/mcp",
    "token": os.environ.get("MT_MCP_TOKEN", ""),
    "status_tool": "mt_device_get_info",
    "second_tool": "mt_file_get_access_policy",
    "init_version": "2025-03-26",
}
EGM = {
    "tag": "egm-client",
    "url": "http://127.0.0.1:7310/mcp",
    "token": "dev-token",
    "status_tool": "egm_server_status",
    "second_tool": "egm_audit_tail",
    "init_version": "2025-11-25",
}

EGM_BIN = os.path.join(ROOT, "target", "debug", "egm-demo-server")


def _body(rid, method, params=None):
    b = {"jsonrpc": "2.0", "method": method}
    if rid is not None:
        b["id"] = rid
    if params is not None:
        b["params"] = params
    return b


def scenarios(ep: dict):
    """返回 [(num, name, kwargs)]；kwargs 透传 McpClient.call。"""
    v = ep["init_version"]
    init_params = {"protocolVersion": v, "capabilities": {},
                   "clientInfo": {"name": "egm-interop-client", "version": "0.1.0"}}
    S = [
        (1, "initialize", {"payload": _body(1, "initialize", init_params)}),
        (2, "notifications-initialized", {"payload": _body(None, "notifications/initialized")}),
        (3, "ping", {"payload": _body(2, "ping")}),
        (4, "tools-list", {"payload": _body(3, "tools/list")}),
        (5, "call-status-tool", {"payload": _body(4, "tools/call",
            {"name": ep["status_tool"], "arguments": {}})}),
        (6, "call-second-tool", {"payload": _body(5, "tools/call",
            {"name": ep["second_tool"], "arguments": {}})}),
        (7, "unknown-method", {"payload": _body(6, "foo/bar")}),
        (8, "unknown-tool", {"payload": _body(7, "tools/call",
            {"name": "no_such_tool_xyz", "arguments": {}})}),
        (9, "unexpected-arg", {"payload": _body(8, "tools/call",
            {"name": ep["status_tool"], "arguments": {"nonexistent_arg": 1}})}),
        (10, "no-token", {"payload": _body(9, "tools/list"), "include_auth": False}),
        (11, "bad-token", {"payload": _body(10, "tools/list"), "token": "wrong-token-xyz"}),
        (12, "accept-json-only", {"payload": _body(11, "tools/list"),
            "extra_headers": {"Accept": "application/json"}}),
        (13, "accept-no-json", {"payload": _body(12, "tools/list"),
            "extra_headers": {"Accept": "text/plain, application/xml"}}),
        (14, "resources-list", {"payload": _body(13, "resources/list")}),
        (15, "prompts-list", {"payload": _body(14, "prompts/list")}),
        (16, "batch", {"payload": [
            _body(15, "tools/call", {"name": ep["status_tool"], "arguments": {}}),
            _body(None, "notifications/initialized"),
        ]}),
        (17, "malformed-json", {"payload": b"{bad json", "raw_body": b"{bad json",
                                 "note": "畸形 JSON（非合法 JSON-RPC）"}),
        (18, "origin-disallowed", {"payload": _body(16, "tools/list"),
                                   "extra_headers": {"Origin": "http://evil.example"}}),
        (19, "get-method", {"payload": None, "method": "GET", "timeout": 5,
                             "note": "非 POST 方法；EGM GET 为 SSE 长流，短超时快照"}),
    ]
    return S


def wait_port(url: str, timeout: float = 15.0) -> bool:
    t0 = time.time()
    while time.time() - t0 < timeout:
        try:
            req = urllib.request.Request(url, data=b"{}", method="POST")
            urllib.request.urlopen(req, timeout=2)
            return True
        except urllib.error.HTTPError:
            return True  # 有 HTTP 响应即端口在听
        except Exception:
            time.sleep(0.5)
    return False


def start_egm() -> subprocess.Popen | None:
    if not os.path.exists(EGM_BIN):
        print(f"[egm] 二进制不存在: {EGM_BIN}（EGM core 尚未编译通过）")
        os.makedirs(os.path.join(EV, EGM["tag"]), exist_ok=True)
        with open(os.path.join(EV, EGM["tag"], "BLOCKED.txt"), "w") as f:
            f.write("EGM demo server 二进制不存在，本轮无法联调；卡点见 INTEROP.md。\n")
        return None
    proc = subprocess.Popen(
        [EGM_BIN, "--transport", "http", "--addr", "127.0.0.1:7310",
         "--token", "dev-token"],
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    # 先观察 2 秒：进程若直接 panic 退出（如 axum route_layer 启动崩溃）则判定不可用。
    time.sleep(2)
    if proc.poll() is not None:
        out = proc.stdout.read() if proc.stdout else ""
        print(f"[egm] 进程启动即退出 code={proc.returncode}: {out[:300]}")
        with open(os.path.join(EV, EGM["tag"], "BLOCKED.txt"), "w") as f:
            f.write(f"EGM demo server 启动即退出 code={proc.returncode}（HTTP 传输 panic，见 INTEROP.md F1）\n{out}\n")
        return None
    if wait_port(EGM["url"]):
        print(f"[egm] demo server 已启动 pid={proc.pid}")
        return proc
    proc.send_signal(signal.SIGTERM)
    print("[egm] 等待端口超时，未启动")
    return None


def run_target(ep: dict, proc: subprocess.Popen | None = None, do_summary: bool = True):
    out_dir = os.path.join(EV, ep["tag"])
    token = ep["token"]
    # 11 号用例需要错 token，单独构造客户端
    client = McpClient(ep["url"], token)
    results = []
    for num, name, kw in scenarios(ep):
        bad = kw.pop("token", None)
        c = client if bad is None else McpClient(ep["url"], bad)
        res = c.call(num, name, **kw)
        dump_case(out_dir, res)
        results.append(res)
        s = res.summary()
        print(f"[{ep['tag']} {num:02d}] {name}: HTTP {res.status} {res.elapsed_ms}ms "
              f"({res.body_len}B) {s.get('jsonrpc_error') or ''}")
    if do_summary:
        write_summary(out_dir, results, ep["tag"])
    return results


def classify(mt: dict, egm: dict) -> str:
    """对照分类：consistent / expected-diff / egm-bug / mt-quirk / blocked."""
    if mt.get("transport_error") or egm.get("transport_error"):
        return "blocked"
    m_status, e_status = mt.get("http_status"), egm.get("http_status")
    m_err, e_err = mt.get("jsonrpc_error"), egm.get("jsonrpc_error")
    if m_status == e_status and (m_err or {}).get("code") == (e_err or {}).get("code"):
        return "consistent"
    # EGM 预期差异：resources/prompts 侧 MT 不支持（-32601），EGM 预留能力位
    if mt["name"] in ("resources-list", "prompts-list"):
        return "expected-diff"
    # 401 语义差异属于预期（信封结构不同）
    if mt["name"] in ("no-token", "bad-token"):
        return "expected-diff"
    return "review"


def build_comparison(mt_results, egm_results) -> dict:
    mt_by = {r.name: r.summary() for r in mt_results}
    egm_by = {r.name: r.summary() for r in egm_results}
    rows = []
    for name in mt_by:
        m, e = mt_by[name], egm_by.get(name, {"http_status": None, "transport_error": "no-run"})
        rows.append({"scenario": name, "mt": m, "egm": e, "classification": classify(m, e)})
    return {"generated_at": time.strftime("%Y-%m-%dT%H:%M:%S%z"), "rows": rows}


def main():
    target = sys.argv[1] if len(sys.argv) > 1 else "both"
    egm_proc = None
    mt_results, egm_results = [], []

    if target in ("mt", "both"):
        # MT 保留 probe_mt.py 的 20 用例 curated summary，runner 不覆盖
        mt_results = run_target(MT, do_summary=False)
    if target in ("egm", "both"):
        egm_proc = start_egm()
        if egm_proc is not None:
            egm_results = run_target(EGM, egm_proc)
        # 卡点占位 BLOCKED.txt 由 start_egm() 按具体原因写入，此处不覆盖。

    if mt_results and egm_results:
        comp = build_comparison(mt_results, egm_results)
        with open(os.path.join(EV, "comparison.json"), "w", encoding="utf-8") as f:
            json.dump(comp, f, ensure_ascii=False, indent=1)
        print(f"\n对照矩阵: {os.path.join(EV, 'comparison.json')}")

    if egm_proc is not None:
        egm_proc.send_signal(signal.SIGTERM)
        try:
            egm_proc.wait(timeout=5)
        except Exception:
            egm_proc.kill()


if __name__ == "__main__":
    main()
