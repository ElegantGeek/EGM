#!/usr/bin/env python3
"""EGM M2-core 端到端探测。

每个用例落盘 ``NN-<name>.request.json / response.headers / response.json``，
格式对齐基线证据 ``docs/evidence/egm-proto/``。服务由 ``run_evidence.sh`` 拉起。
"""
import concurrent.futures
import json
import os
import sys
import time
import urllib.error
import urllib.request

URL = os.environ.get("EGM_URL", "http://127.0.0.1:7310/mcp")
TOKEN = os.environ.get("EGM_TOKEN", "dev-token")
OUT = os.path.dirname(os.path.abspath(__file__))

_MSG_ID = 0

META = {
    "io.modelcontextprotocol/protocolVersion": "2026-07-28",
    "io.modelcontextprotocol/clientInfo": {"name": "egm-probe", "version": "0.1.0"},
    "io.modelcontextprotocol/clientCapabilities": {
        "tools": {},
        "extensions": {"io.modelcontextprotocol/tasks": {}},
    },
}


def _next_id():
    global _MSG_ID
    _MSG_ID += 1
    return _MSG_ID


def call(num, name, method, params=None, token=TOKEN, headers_extra=None,
         notification=False, timeout=15, legacy_init=False):
    """发一条 JSON-RPC 请求/通知并落盘证据。返回 ``(status, response_json)``。"""
    payload = {"jsonrpc": "2.0", "method": method}
    if not notification:
        payload["id"] = _next_id()
    if params is None:
        params = {}
    if not notification:
        params = {**params, "_meta": META}
    payload["params"] = params

    h = {
        "Content-Type": "application/json",
        "Accept": "application/json, text/event-stream",
        "Mcp-Method": method,
    }
    # SEP-2243：具名方法必须带 Mcp-Name 头（name / uri / taskId）。
    if method in ("tools/call", "prompts/get"):
        name_val = params.get("name")
    elif method == "resources/read":
        name_val = params.get("uri")
    elif method in ("tasks/get", "tasks/update", "tasks/cancel"):
        name_val = params.get("taskId")
    else:
        name_val = None
    if isinstance(name_val, str) and name_val:
        h["Mcp-Name"] = name_val
    if not legacy_init:
        h["MCP-Protocol-Version"] = "2026-07-28"
    if token is not False:
        h["Authorization"] = "Bearer " + token
    if headers_extra:
        h.update(headers_extra)

    body = json.dumps(payload, ensure_ascii=False).encode()
    req = urllib.request.Request(URL, data=body, headers=h, method="POST")
    t0 = time.time()
    resp = b""
    hdrs = {}
    status = -1
    j = None
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            status, hdrs, resp = r.status, dict(r.headers), r.read()
    except urllib.error.HTTPError as e:
        status, hdrs, resp = e.code, dict(e.headers), e.read()
    except Exception as e:  # noqa: BLE001 - 证据脚本记录原始异常
        hdrs, resp = {"error": repr(e)}, b""
    ms = int((time.time() - t0) * 1000)

    base = f"{OUT}/{num:02d}-{name}"
    json.dump(payload, open(base + ".request.json", "w"), ensure_ascii=False, indent=1)
    with open(base + ".response.headers", "w") as f:
        f.write(f"HTTP/1.1 {status}\n")
        for k, v in hdrs.items():
            f.write(f"{k}: {v}\n")
        f.write(f"\n[elapsed_ms={ms}]\n")
    open(base + ".response.json", "wb").write(resp)

    import re
    text = resp.decode(errors="replace")
    m = re.search(r"data:\s*(\{.*\})", text)
    try:
        j = json.loads(m.group(1) if m else text)
        brief = json.dumps(j, ensure_ascii=False)[:260]
    except Exception:  # noqa: BLE001
        brief = text[:260]
    print(f"[{num:02d}] {name}: HTTP {status} {ms}ms :: {brief}")
    return status, j if resp else None


def result_data(j):
    """从响应 result 中取 data 信封（兼容 structuredContent / 文本）。"""
    if not j:
        return None
    result = j.get("result") or {}
    if "structuredContent" in result:
        env = result["structuredContent"]
    else:
        content = result.get("content") or []
        env = None
        if content and content[0].get("type") == "text":
            try:
                env = json.loads(content[0]["text"])
            except Exception:  # noqa: BLE001
                env = None
    if isinstance(env, dict) and "data" in env:
        return env["data"]
    return env


def main():
    which = set(sys.argv[1:]) if len(sys.argv) > 1 else {"all"}
    all_cases = which == {"all"}

    def want(n):
        return all_cases or str(n) in which

    # 01 握手兼容：initialize（2025-11-25 路径）
    if want(1):
        call(1, "initialize", "initialize", {
            "protocolVersion": "2025-11-25",
            "capabilities": {
                "tools": {},
                "extensions": {"io.modelcontextprotocol/tasks": {}},
            },
            "clientInfo": {"name": "egm-probe", "version": "0.1.0"},
        }, legacy_init=True)

    # 02 能力发现：server/discover（2026-07-28 无状态路径）
    if want(2):
        call(2, "server-discover", "server/discover", {})

    # 03 tools/list
    if want(3):
        call(3, "tools-list", "tools/list", {})

    # 04 resources/list
    if want(4):
        call(4, "resources-list", "resources/list", {})

    # 05 resources/read
    if want(5):
        call(5, "resources-read", "resources/read", {"uri": "resource://demo/hello"})

    # 06 resources/templates/list
    if want(6):
        call(6, "resources-templates-list", "resources/templates/list", {})

    # 07 prompts/list
    if want(7):
        call(7, "prompts-list", "prompts/list", {})

    # 08 prompts/get
    if want(8):
        call(8, "prompts-get", "prompts/get", {
            "name": "demo_summarize",
            "arguments": {"topic": "MCP 协议"},
        })

    # 09 completion/complete
    if want(9):
        call(9, "completion-complete", "completion/complete", {
            "ref": {"type": "ref/prompt", "name": "demo_summarize"},
            "argument": {"name": "topic", "value": "b"},
        })

    # 10 logging/setLevel（deprecated 兼容路径）
    if want(10):
        call(10, "logging-set-level", "logging/setLevel", {"level": "info"})

    # 11 未知方法 → -32601
    if want(11):
        call(11, "unknown-method", "foo/bar", {})

    # 12 未知工具 → NOT_FOUND / method not found
    if want(12):
        call(12, "call-unknown-tool", "tools/call", {
            "name": "demo_no_such_tool",
            "arguments": {},
        })

    # 13 分页第一页（limit=3）
    page1 = None
    if want(13):
        _, j = call(13, "items-list-page1", "tools/call", {
            "name": "demo_items_list",
            "arguments": {"limit": 3},
        })
        page1 = result_data(j)

    # 14 分页第二页（承接第一页游标）
    page2 = None
    if want(14) and page1:
        cursor = (page1.get("page") or {}).get("cursor")
        _, j2 = call(14, "items-list-page2", "tools/call", {
            "name": "demo_items_list",
            "arguments": {"limit": 3, "cursor": cursor},
        })
        page2 = result_data(j2)

    # 15 分页第三页（承接第二页游标，hasMore=false）
    if want(15) and page2:
        cursor = (page2.get("page") or {}).get("cursor")
        call(15, "items-list-page3", "tools/call", {
            "name": "demo_items_list",
            "arguments": {"limit": 3, "cursor": cursor},
        })

    # 16 非法游标
    if want(16):
        call(16, "items-list-bad-cursor", "tools/call", {
            "name": "demo_items_list",
            "arguments": {"limit": 3, "cursor": "%%%not-a-cursor%%%"},
        })

    # 17 乐观锁：读取当前文档
    doc = None
    if want(17):
        _, j = call(17, "doc-read", "tools/call", {
            "name": "demo_doc_read",
            "arguments": {},
        })
        doc = result_data(j)

    # 18 preview：不落盘
    if want(18) and doc:
        call(18, "doc-write-preview", "tools/call", {
            "name": "demo_doc_write",
            "arguments": {
                "targetVersion": doc.get("targetVersion"),
                "body": "preview body",
                "mode": "preview",
            },
        })

    # 19 apply：提交写入
    if want(19) and doc:
        call(19, "doc-write-apply", "tools/call", {
            "name": "demo_doc_write",
            "arguments": {
                "targetVersion": doc.get("targetVersion"),
                "body": "applied body",
                "mode": "apply",
            },
        })

    # 20 版本冲突：陈旧 targetVersion
    if want(20) and doc:
        call(20, "doc-write-conflict", "tools/call", {
            "name": "demo_doc_write",
            "arguments": {
                "targetVersion": "v1_stale00000000",
                "body": "conflict body",
                "mode": "apply",
            },
        })

    # 21 MRTR：首次 input_required，回填 input_responses 后接受写入
    if want(21):
        call(21, "confirm-write-mrtr", "tools/call", {
            "name": "demo_confirm_write",
            "arguments": {},
        })
        call(21, "confirm-write-resolve", "tools/call", {
            "name": "demo_confirm_write",
            "arguments": {"body": "confirmed body"},
            "inputResponses": {"confirm": True},
        })

    # 22 无 token → 401 / 10001
    if want(22):
        call(22, "no-token", "tools/list", {}, token=False)

    # 23 坏 token → 401 / 10001
    if want(23):
        call(23, "bad-token", "tools/list", {}, token="egm_wrong_wrong_wrong")

    # 24 坏 Origin → 403 / 10002
    if want(24):
        call(24, "bad-origin", "tools/list", {},
             headers_extra={"Origin": "https://evil.test"})

    # 25 并发上限：maxConcurrent=1，两发并行，其一应 503 / 10003
    if want(25):
        def one(i):
            return call(25, f"concurrency-{i}", "tools/call", {
                "name": "demo_items_list",
                "arguments": {"limit": 1},
            })
        with concurrent.futures.ThreadPoolExecutor(2) as ex:
            list(ex.map(one, range(2)))

    # 26 进度通知（接收骨架）
    if want(26):
        call(26, "progress-notification", "notifications/progress", {
            "progressToken": "probe-token",
            "progress": 0.5,
            "total": 1,
        }, notification=True)

    # 27 取消通知（接收骨架）
    if want(27):
        call(27, "cancelled-notification", "notifications/cancelled", {
            "requestId": "probe-token",
        }, notification=True)

    # 28 元工具：服务器状态（含回读端口）
    if want(28):
        call(28, "server-status", "tools/call", {
            "name": "egm_server_status",
            "arguments": {},
        })

    # 29 元工具：审计尾记录
    if want(29):
        call(29, "audit-tail", "tools/call", {
            "name": "egm_audit_tail",
            "arguments": {"limit": 10},
        })

    # 31 tasks/get：读取 21 号 MRTR 挂起的任务（InputRequired）
    if want(31):
        call(31, "tasks-get", "tasks/get", {"taskId": "demo-confirm"})

    # 32 tasks/update：回填 inputResponses，任务进入 Working
    if want(32):
        call(32, "tasks-update", "tasks/update", {
            "taskId": "demo-confirm",
            "inputResponses": {"confirm": True},
        })

    # 33 tasks/cancel：取消任务
    if want(33):
        call(33, "tasks-cancel", "tasks/cancel", {"taskId": "demo-confirm"})

    # 34 tasks/get：未知任务 → -32602 / task_not_found
    if want(34):
        call(34, "tasks-get-unknown", "tasks/get", {"taskId": "no-such-task"})

    # 30 审计落盘文件检查：token 必须脱敏
    if want(30):
        audit_path = os.environ.get("EGM_AUDIT_JSONL")
        redacted = True
        entries = 0
        if audit_path and os.path.exists(audit_path):
            for line in open(audit_path, encoding="utf-8"):
                line = line.strip()
                if not line:
                    continue
                entries += 1
                obj = json.loads(line)
                detail = obj.get("detail") or {}
                if "token" in detail and detail["token"] != "***":
                    redacted = False
        result = {"entries": entries, "token_redacted": redacted, "path": audit_path}
        json.dump(result, open(f"{OUT}/30-audit-persist.response.json", "w"), ensure_ascii=False, indent=1)
        print(f"[30] audit-persist: {result}")


if __name__ == "__main__":
    main()
