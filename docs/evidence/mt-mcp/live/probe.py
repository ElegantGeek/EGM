#!/usr/bin/env python3
"""EGM 只读探测 MT MCP 0.2.0。每个用例落盘 NN-*.request.json / response.headers / response.json。"""
import json, os, sys, time, urllib.request, urllib.error, concurrent.futures

URL = "http://127.0.0.1:18888/mcp"
TOKEN = os.environ.get("MT_MCP_TOKEN", "")
OUT = os.path.dirname(os.path.abspath(__file__))

def call(num, name, payload, token=TOKEN, headers_extra=None, method="POST", raw_body=None, timeout=15):
    h = {"Content-Type": "application/json", "Accept": "application/json"}
    if token is not False:
        h["Authorization"] = "Bearer " + token
    if headers_extra:
        h.update(headers_extra)
    body = raw_body if raw_body is not None else json.dumps(payload, ensure_ascii=False).encode()
    req = urllib.request.Request(URL, data=body, headers=h, method=method)
    t0 = time.time()
    j = None
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            status, hdrs, resp = r.status, dict(r.headers), r.read()
    except urllib.error.HTTPError as e:
        status, hdrs, resp = e.code, dict(e.headers), e.read()
    except Exception as e:
        status, hdrs, resp = -1, {"error": repr(e)}, b""
    ms = int((time.time() - t0) * 1000)
    base = f"{OUT}/{num:02d}-{name}"
    if raw_body is None:
        json.dump(payload, open(base + ".request.json", "w"), ensure_ascii=False, indent=1)
    else:
        open(base + ".request.json", "wb").write(body)
    with open(base + ".response.headers", "w") as f:
        f.write(f"HTTP/1.1 {status}\n")
        for k, v in hdrs.items():
            f.write(f"{k}: {v}\n")
        f.write(f"\n[elapsed_ms={ms}]\n")
    open(base + ".response.json", "wb").write(resp)
    try:
        j = json.loads(resp.decode())
        brief = json.dumps(j, ensure_ascii=False)[:260]
    except Exception:
        brief = resp[:260].decode(errors="replace")
    print(f"[{num:02d}] {name}: HTTP {status} {ms}ms :: {brief}")
    return status, j if resp else None

if __name__ == "__main__":
    which = sys.argv[1:] if len(sys.argv) > 1 else "all"
    cases = []
    # 03 通知 initialized（无 id）
    cases.append((3, "notifications-initialized", {"jsonrpc": "2.0", "method": "notifications/initialized"}))
    # 04 ping
    cases.append((4, "ping", {"jsonrpc": "2.0", "id": 2, "method": "ping"}))
    # 05 成功：设备信息
    cases.append((5, "call-device-info", {"jsonrpc": "2.0", "id": 3, "method": "tools/call",
        "params": {"name": "mt_device_get_info", "arguments": {}}}))
    # 06 成功：访问策略
    cases.append((6, "call-access-policy", {"jsonrpc": "2.0", "id": 4, "method": "tools/call",
        "params": {"name": "mt_file_get_access_policy", "arguments": {}}}))
    # 07 成功：列 Home
    cases.append((7, "call-file-list-home", {"jsonrpc": "2.0", "id": 5, "method": "tools/call",
        "params": {"name": "mt_file_list", "arguments": {"path": "", "recursive": False}}}))
    # 08 成功：已装应用（可能大）
    cases.append((8, "call-installed-apps", {"jsonrpc": "2.0", "id": 6, "method": "tools/call",
        "params": {"name": "mt_apk_list_installed_apps", "arguments": {}}}))
    # 09 未知工具
    cases.append((9, "call-unknown-tool", {"jsonrpc": "2.0", "id": 7, "method": "tools/call",
        "params": {"name": "mt_no_such_tool", "arguments": {}}}))
    # 10 参数缺失/非法：mt_file_stat 不传 path
    cases.append((10, "call-missing-arg", {"jsonrpc": "2.0", "id": 8, "method": "tools/call",
        "params": {"name": "mt_file_stat", "arguments": {}}}))
    # 11 未知方法
    cases.append((11, "unknown-method", {"jsonrpc": "2.0", "id": 9, "method": "foo/bar"}))
    # 14 tools/list 带 cursor 探测
    cases.append((14, "tools-list-cursor", {"jsonrpc": "2.0", "id": 10, "method": "tools/list",
        "params": {"cursor": "probe-cursor"}}))
    # 15 批量数组
    cases.append((15, "batch", {"jsonrpc": "2.0", "id": 11, "method": "tools/call",
        "params": {"name": "mt_device_get_info", "arguments": {}}}))  # placeholder, replaced below

    for num, name, payload in cases:
        if which != "all" and str(num) not in which:
            continue
        if num == 15:
            batch = [
                {"jsonrpc": "2.0", "id": 12, "method": "tools/call",
                 "params": {"name": "mt_device_get_info", "arguments": {}}},
                {"jsonrpc": "2.0", "method": "notifications/initialized"},
            ]
            call(num, name, batch)
        else:
            call(num, name, payload)

    # 12 无 token / 13 错 token / 16 并发 单独处理
    if which == "all" or "12" in which:
        call(12, "no-token", {"jsonrpc": "2.0", "id": 13, "method": "tools/list", "params": {}}, token=False)
    if which == "all" or "13" in which:
        call(13, "bad-token", {"jsonrpc": "2.0", "id": 14, "method": "tools/list", "params": {}},
             token="mtmcp_wrong_wrong_wrong_wrong_wrong_wrong_wrong_wrong_wrong_wrong_wrong")
    if which == "all" or "16" in which:
        def one(i):
            return call(16, f"concurrency-{i}", {"jsonrpc": "2.0", "id": 100 + i, "method": "tools/call",
                "params": {"name": "mt_device_get_info", "arguments": {}}})
        with concurrent.futures.ThreadPoolExecutor(5) as ex:
            list(ex.map(one, range(5)))
