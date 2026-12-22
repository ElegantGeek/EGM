#!/usr/bin/env python3
"""汇总 MT 活证据与 EGM HTTP 证据，生成双端对照矩阵 comparison.json。

数据源：
- MT:  docs/evidence/interop/mt-live/summary.json（probe_mt.py curated）+ 同目录 runner 样本
- EGM: docs/evidence/interop/egm-client/summary.json（run_compare.py HTTP 实测）

分类：
- consistent     状态码与 JSON-RPC 错误码一致
- expected-diff  协议模型/能力边界导致的预期差异（resources/prompts、401 信封、批量、GET 流、Accept 严格度、Origin 校验）
- review         需人工复核的行为差异
- blocked        本轮未采集 / 链路不可用
"""
from __future__ import annotations

import json
import os
import time

HERE = os.path.dirname(os.path.abspath(__file__))
EV = os.path.normpath(os.path.join(HERE, "..", "docs", "evidence", "interop"))
MT_DIR = os.path.join(EV, "mt-live")
EGM_DIR = os.path.join(EV, "egm-client")

# (场景名, MT summary 名 / None=走 body 回退, EGM summary 名, 分类, 备注)
ROWS = [
    ("initialize", "initialize", "initialize", "consistent",
     "均 200 握手；协议版本协商差异属预期（MT 2025-03-26 / EGM 2025-11-25）；EGM 回 Mcp-Session-Id，MT 无会话头"),
    ("notifications-initialized", "notifications-initialized", "notifications-initialized", "consistent",
     "均 202 空 body"),
    ("ping", "ping", "ping", "consistent", "均 200 result:{}"),
    ("tools-list", "tools-list", "tools-list", "consistent",
     "外形同构；MT 89 工具/845,283B，EGM 6 工具/1,571B（demo 规模小，>800KB 场景 EGM 侧无法复现）"),
    ("call-status-tool", "call-device-info", "call-status-tool", "consistent",
     "均 200 双份信封（content[0].text + structuredContent）；EGM status 快照 toolCount=6 与清单一致（F2 已修复）"),
    ("call-second-tool", "call-access-policy", "call-second-tool", "consistent",
     "均 200；EGM audit_tail 非空（F3 已修复）"),
    ("unknown-method", "unknown-method", "unknown-method", "consistent",
     "均 200 + -32601 Method not found"),
    ("unknown-tool", "unknown-tool", "unknown-tool", "expected-diff",
     "MT: -32602 Unknown tool；EGM: 200 + L2 NOT_FOUND 信封（isError:true, structuredContent.error.code=NOT_FOUND）。错误模型不同，F4 已按 L2 信封修复"),
    ("unexpected-arg", "missing-arg", "unexpected-arg", "consistent",
     "均 200；两端对多余参数均宽容（未在参数层报错）"),
    ("no-token", "no-token", "no-token", "expected-diff",
     "均 401；MT body=text/plain `Unauthorized` + WWW-Authenticate: Bearer realm=\"MT MCP\"；EGM body=JSON error.code=10001 / egmCode=PERMISSION_DENIED / reason=token_rejected + WWW-Authenticate: Bearer（无 realm）"),
    ("bad-token", "bad-token", "bad-token", "expected-diff", "同 no-token，错 token 两端均 401"),
    ("accept-json-only", None, "accept-json-only", "expected-diff",
     "MT: Accept: application/json 放行 200；EGM: 406 `Client must accept both application/json and text/event-stream`（EGM 要求双值同时接受）"),
    ("accept-no-json", "accept-no-json", "accept-no-json", "consistent",
     "均 406（Accept 不含 application/json 被拒）"),
    ("resources-list", None, "resources-list", "expected-diff",
     "MT: -32601 Method not found（仅 tools 侧）；EGM: 200，返回 1 条 demo 资源 resource://demo/hello"),
    ("prompts-list", None, "prompts-list", "expected-diff",
     "MT: -32601；EGM: 200，返回 1 条 demo prompt demo_summarize"),
    ("batch", "batch", "batch", "expected-diff",
     "MT: 200 数组响应（通知条目省略）；EGM: 400 -32600 `unrecognized JSON-RPC message`（Streamable HTTP 路径不支持批量数组，单消息处理）"),
    ("malformed-json", "malformed-json", "malformed-json", "consistent",
     "均 HTTP 400 + -32700 Parse error"),
    ("origin-disallowed", "origin-disallowed", "origin-disallowed", "review",
     "MT: 403 `Origin is not allowed`（带 Origin 白名单校验）；EGM: 200 放行，未做 Origin 校验（本机/内网部署可接受，公网暴露需补 CSRF/Origin 策略）"),
    ("get-method", "get-method", "get-method", "expected-diff",
     "MT: 405 Allow: POST；EGM: 200 text/event-stream（GET 打开 SSE 长流，Streamable HTTP 流订阅语义）；无会话 GET 400，仅 json Accept 406"),
]


def _load_summary(tag_dir: str) -> dict[str, dict]:
    p = os.path.join(tag_dir, "summary.json")
    if not os.path.exists(p):
        return {}
    return {c["name"]: c for c in json.load(open(p, encoding="utf-8"))["cases"]}


def _body_case(tag_dir: str, stem: str) -> dict:
    bp = os.path.join(tag_dir, stem + ".response.body")
    if not os.path.exists(bp):
        # 兼容 runner 落盘的编号前缀：NN-<stem>.response.body
        cands = [f for f in os.listdir(tag_dir) if f.endswith("-" + stem + ".response.body")]
        bp = os.path.join(tag_dir, cands[0]) if cands else bp
    if not os.path.exists(bp):
        return {"http_status": None, "note": "无证据文件"}
    raw = open(bp, encoding="utf-8", errors="replace").read()
    # SSE 解包
    payloads = [l[6:].strip() for l in raw.splitlines()
                if l.startswith("data:") and l[6:].strip()]
    text = payloads[-1] if payloads else raw
    try:
        j = json.loads(text)
    except Exception:
        return {"http_status": None, "note": "body 非 JSON"}
    out: dict = {"http_status": 200}
    if isinstance(j.get("error"), dict):
        out["jsonrpc_error"] = {"code": j["error"].get("code"), "message": j["error"].get("message")}
    res = j.get("result")
    if isinstance(res, dict) and isinstance(res.get("tools"), list):
        out["tool_count"] = len(res["tools"])
    return out


def main():
    mt_sum = _load_summary(MT_DIR)
    egm_sum = _load_summary(EGM_DIR)
    rows = []
    for scenario, mt_name, egm_name, classification, note in ROWS:
        m = mt_sum.get(mt_name) if mt_name else None
        if m is None:
            m = _body_case(MT_DIR, scenario)
        e = egm_sum.get(egm_name, {"http_status": None, "note": "EGM 未采集"})
        rows.append({"scenario": scenario, "classification": classification,
                     "note": note, "mt": m, "egm": e})
    comp = {
        "generated_at": time.strftime("%Y-%m-%dT%H:%M:%S%z"),
        "note": "EGM HTTP 全链路复测通过（F1–F4 已修复并复测）；MT 为真实对端只读探测。",
        "rows": rows,
    }
    os.makedirs(EV, exist_ok=True)
    with open(os.path.join(EV, "comparison.json"), "w", encoding="utf-8") as f:
        json.dump(comp, f, ensure_ascii=False, indent=1)
    for r in rows:
        m = r["mt"].get("http_status")
        e = r["egm"].get("http_status")
        print(f"{r['classification']:14s} {r['scenario']:22s} MT={m} EGM={e}")
    print(f"\n写入: {os.path.join(EV, 'comparison.json')}")


if __name__ == "__main__":
    main()
