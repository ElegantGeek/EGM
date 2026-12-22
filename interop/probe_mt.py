#!/usr/bin/env python3
"""EGM 互工作包：MT 管理器内置 MCP（MT 2.26.12 / MCP 0.2.0）只读冒烟探测。

只读约束：只跑 initialize / ping / tools/list / 通知 / 只读查询工具；
不调用任何写 / 改 / 删 / 安装 / 构建类工具。

用法：
    python3 probe_mt.py            # 全部用例
    python3 probe_mt.py 1 2 5      # 仅指定编号

证据落盘： EGM/docs/evidence/interop/mt-live/NN-<name>.{request.json,response.headers,response.body}
摘要：     EGM/docs/evidence/interop/mt-live/summary.json
"""
from __future__ import annotations

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mcp_client import McpClient, dump_case, write_summary  # noqa: E402

URL = "http://127.0.0.1:18888/mcp"
TOKEN = os.environ.get("MT_MCP_TOKEN", "")
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "docs", "evidence", "interop", "mt-live"))

INIT_PARAMS = {
    "protocolVersion": "2025-03-26",
    "capabilities": {},
    "clientInfo": {"name": "egm-interop-probe", "version": "0.1.0"},
}


def build_cases(client: McpClient):
    """返回 [(num, name, call_kwargs)]；kwargs 透传 McpClient.call。"""
    C = []
    # 01 initialize（基线版本 2025-03-26）
    C.append((1, "initialize", {
        "payload": {"jsonrpc": "2.0", "id": 1, "method": "initialize",
                     "params": INIT_PARAMS},
    }))
    # 02 tools/list（记录工具数与字节数，不整份读入上下文）
    C.append((2, "tools-list", {
        "payload": {"jsonrpc": "2.0", "id": 2, "method": "tools/list", "params": {}},
    }))
    # 03 notifications/initialized（无 id，通知）
    C.append((3, "notifications-initialized", {
        "payload": {"jsonrpc": "2.0", "method": "notifications/initialized"},
    }))
    # 04 ping
    C.append((4, "ping", {
        "payload": {"jsonrpc": "2.0", "id": 3, "method": "ping"},
    }))
    # 05 只读：设备信息
    C.append((5, "call-device-info", {
        "payload": {"jsonrpc": "2.0", "id": 4, "method": "tools/call",
                    "params": {"name": "mt_device_get_info", "arguments": {}}},
    }))
    # 06 只读：访问策略
    C.append((6, "call-access-policy", {
        "payload": {"jsonrpc": "2.0", "id": 5, "method": "tools/call",
                    "params": {"name": "mt_file_get_access_policy", "arguments": {}}},
    }))
    # 07 只读：已装应用（limit 5，user 类）
    C.append((7, "call-installed-apps-min", {
        "payload": {"jsonrpc": "2.0", "id": 6, "method": "tools/call",
                    "params": {"name": "mt_apk_list_installed_apps",
                               "arguments": {"query": "", "appType": "user",
                                              "limit": 5, "cursor": ""}}},
    }))
    # 08 未知方法
    C.append((8, "unknown-method", {
        "payload": {"jsonrpc": "2.0", "id": 7, "method": "foo/bar"},
    }))
    # 09 未知工具
    C.append((9, "unknown-tool", {
        "payload": {"jsonrpc": "2.0", "id": 8, "method": "tools/call",
                    "params": {"name": "mt_no_such_tool", "arguments": {}}},
    }))
    # 10 缺参：mt_file_stat 不传 path
    C.append((10, "missing-arg", {
        "payload": {"jsonrpc": "2.0", "id": 9, "method": "tools/call",
                    "params": {"name": "mt_file_stat", "arguments": {}}},
    }))
    # 11 无 token
    C.append((11, "no-token", {
        "payload": {"jsonrpc": "2.0", "id": 10, "method": "tools/list", "params": {}},
        "include_auth": False,
    }))
    # 12 错 token
    C.append((12, "bad-token", {
        "payload": {"jsonrpc": "2.0", "id": 11, "method": "tools/list", "params": {}},
        "token": "mtmcp_wrong_wrong_wrong_wrong_wrong_wrong_wrong_wrong_wrong_wrong",
    }))
    # 13 批量：[带 id 请求 + 通知]
    C.append((13, "batch", {
        "payload": [
            {"jsonrpc": "2.0", "id": 12, "method": "tools/call",
             "params": {"name": "mt_device_get_info", "arguments": {}}},
            {"jsonrpc": "2.0", "method": "notifications/initialized"},
        ],
    }))
    # 14 Accept 不含 application/json（解剖：应 400）
    C.append((14, "accept-no-json", {
        "payload": {"jsonrpc": "2.0", "id": 13, "method": "tools/list", "params": {}},
        "extra_headers": {"Accept": "text/plain, application/xml"},
    }))
    # 15 Origin 不允许（解剖：应 403）
    C.append((15, "origin-disallowed", {
        "payload": {"jsonrpc": "2.0", "id": 14, "method": "tools/list", "params": {}},
        "extra_headers": {"Origin": "http://evil.example.com:9999"},
    }))
    # 16 GET /mcp（解剖：应 405）
    C.append((16, "get-method", {
        "payload": None, "method": "GET",
        "raw_body": b"",
    }))
    # 17 畸形 JSON
    C.append((17, "malformed-json", {
        "payload": None, "raw_body": b'{"jsonrpc": "2.0", "method": "tools/list", ',
    }))
    # 18 协商：请求 2025-11-25（高于基线）
    p18 = dict(INIT_PARAMS)
    p18["protocolVersion"] = "2025-11-25"
    C.append((18, "initialize-newer-ver", {
        "payload": {"jsonrpc": "2.0", "id": 15, "method": "initialize", "params": p18},
    }))
    # 19 协商：请求 2026-07-28（MT 不支持）
    p19 = dict(INIT_PARAMS)
    p19["protocolVersion"] = "2026-07-28"
    C.append((19, "initialize-unsupported-ver", {
        "payload": {"jsonrpc": "2.0", "id": 16, "method": "initialize", "params": p19},
    }))
    # 20 带 MCP-Protocol-Version 头的 tools/list
    C.append((20, "tools-list-version-header", {
        "payload": {"jsonrpc": "2.0", "id": 17, "method": "tools/list", "params": {}},
        "extra_headers": {"MCP-Protocol-Version": "2025-11-25"},
    }))
    return C


def main():
    wanted = {int(x) for x in sys.argv[1:]} if len(sys.argv) > 1 else None
    client = McpClient(URL, TOKEN)
    results = []
    for num, name, kw in build_cases(client):
        if wanted is not None and num not in wanted:
            continue
        token_kw = kw.pop("token", None)
        c = client if token_kw is None else McpClient(URL, token_kw)
        res = c.call(num, name, **kw)
        dump_case(OUT, res)
        results.append(res)
        s = res.summary()
        print(f"[{num:02d}] {name}: HTTP {res.status} {res.elapsed_ms}ms "
              f"({res.body_len}B) :: {s.get('jsonrpc_error') or s.get('serverInfo') or ''}")
    summary = write_summary(OUT, results, "mt-live")
    print(f"\n证据目录: {OUT}\n用例数: {summary['case_count']}")


if __name__ == "__main__":
    main()
