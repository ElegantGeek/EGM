#!/usr/bin/env python3
"""EGM 互操作验证：严格 MCP Streamable HTTP 客户端（Python 标准库，无第三方依赖）。

用途：
- 对 MT MCP 0.2.0 与 EGM demo server 跑同一组只读方法；
- 每个用例落盘 request / response.headers / response.body，并产出摘要 JSON；
- 不引入任何第三方 HTTP 库，便于在受限环境复跑。

请求头按 MCP Streamable HTTP 规范最小集合：
Content-Type / Accept / Authorization，按需补 MCP-Protocol-Version、Mcp-Method。
"""
from __future__ import annotations

import json
import os
import time
import urllib.error
import urllib.request
from dataclasses import dataclass, field
from typing import Any, Optional


@dataclass
class CallResult:
    num: int
    name: str
    url: str
    status: int
    elapsed_ms: int
    req_headers: dict[str, str]
    resp_headers: list[tuple[str, str]]
    body: bytes
    payload: Any
    error: Optional[str] = None
    note: str = ""

    @property
    def body_len(self) -> int:
        return len(self.body)

    @staticmethod
    def _sse_payloads(text: str) -> list[Any]:
        """从 SSE 帧文本中解析 `data:` 负载；返回 JSON 列表（保持顺序）。"""
        out: list[Any] = []
        for line in text.splitlines():
            if line.startswith("data:"):
                payload = line[5:].strip()
                if not payload:
                    continue
                try:
                    out.append(json.loads(payload))
                except Exception:
                    continue
        return out

    def json(self) -> Any:
        if not self.body:
            return None
        text = self.body.decode("utf-8", errors="replace")
        # SSE 帧（EGM Streamable HTTP）：取最后一条 data 负载
        if any(l.startswith("data:") for l in text.splitlines()):
            payloads = self._sse_payloads(text)
            return payloads[-1] if payloads else None
        try:
            return json.loads(text)
        except Exception:
            return None

    def jsonrpc_error(self) -> Optional[dict[str, Any]]:
        j = self.json()
        if isinstance(j, dict) and isinstance(j.get("error"), dict):
            return j["error"]
        return None

    def header(self, name: str) -> Optional[str]:
        for k, v in self.resp_headers:
            if k.lower() == name.lower():
                return v
        return None

    def summary(self) -> dict[str, Any]:
        j = self.json()
        out: dict[str, Any] = {
            "num": self.num,
            "name": self.name,
            "http_status": self.status,
            "elapsed_ms": self.elapsed_ms,
            "body_bytes": self.body_len,
            "note": self.note,
            "content_type": self.header("content-type"),
        }
        sid = self.header("mcp-session-id")
        if sid:
            out["mcp_session_id"] = sid
        if self.error:
            out["transport_error"] = self.error
        err = self.jsonrpc_error()
        if err is not None:
            out["jsonrpc_error"] = {"code": err.get("code"), "message": err.get("message")}
        if isinstance(j, dict):
            res = j.get("result")
            if isinstance(res, dict):
                if isinstance(res.get("tools"), list):
                    out["tool_count"] = len(res["tools"])
                if "serverInfo" in res:
                    out["serverInfo"] = res["serverInfo"]
                if "protocolVersion" in res:
                    out["protocolVersion"] = res["protocolVersion"]
        return out


class McpClient:
    """对单个 MCP 端点的只读客户端。"""

    def __init__(self, url: str, token: Optional[str], client_name: str = "egm-interop-probe",
                 client_version: str = "0.1.0", timeout: float = 20.0):
        self.url = url
        self.token = token
        self.client_name = client_name
        self.client_version = client_version
        self.timeout = timeout
        self.session_id: Optional[str] = None

    def headers(self, extra: Optional[dict[str, str]] = None,
                include_auth: bool = True) -> dict[str, str]:
        h: dict[str, str] = {
            "Content-Type": "application/json",
            "Accept": "application/json, text/event-stream",
        }
        if include_auth and self.token is not None:
            h["Authorization"] = "Bearer " + self.token
        if self.session_id:
            h["Mcp-Session-Id"] = self.session_id
        if extra:
            h.update(extra)
        return h

    def call(self, num: int, name: str, payload: Any,
             extra_headers: Optional[dict[str, str]] = None,
             method: str = "POST", raw_body: Optional[bytes] = None,
             include_auth: bool = True, timeout: Optional[float] = None,
             note: str = "") -> CallResult:
        h = self.headers(extra_headers, include_auth=include_auth)
        if method == "GET":
            body = None
        else:
            body = raw_body if raw_body is not None else json.dumps(
                payload, ensure_ascii=False).encode("utf-8")
        req = urllib.request.Request(self.url, data=body, headers=h, method=method)
        t0 = time.time()
        status, resp_headers, resp = -1, [], b""
        err: Optional[str] = None
        try:
            with urllib.request.urlopen(req, timeout=timeout or self.timeout) as r:
                status = r.status
                resp_headers = list(r.headers.items())
                resp = r.read()
        except urllib.error.HTTPError as e:
            status = e.code
            resp_headers = list(e.headers.items())
            resp = e.read()
        except Exception as e:  # 连接 reset / 超时 / DNS 等
            err = repr(e)
        elapsed = int((time.time() - t0) * 1000)
        sid = next((v for k, v in resp_headers if k.lower() == "mcp-session-id"), None)
        if sid:
            self.session_id = sid
        return CallResult(
            num=num, name=name, url=self.url, status=status, elapsed_ms=elapsed,
            req_headers=h, resp_headers=resp_headers, body=resp, payload=payload,
            error=err, note=note,
        )


def dump_case(out_dir: str, res: CallResult) -> None:
    """把单个用例的请求/响应落盘到 out_dir。"""
    os.makedirs(out_dir, exist_ok=True)
    base = os.path.join(out_dir, f"{res.num:02d}-{res.name}")
    if res.payload is not None and not isinstance(res.payload, bytes):
        with open(base + ".request.json", "w", encoding="utf-8") as f:
            json.dump(res.payload, f, ensure_ascii=False, indent=1)
    elif isinstance(res.payload, bytes):
        with open(base + ".request.json", "wb") as f:
            f.write(res.payload)
    with open(base + ".response.headers", "w", encoding="utf-8") as f:
        f.write(f"HTTP/1.1 {res.status}\n")
        for k, v in res.resp_headers:
            f.write(f"{k}: {v}\n")
        f.write(f"\n[elapsed_ms={res.elapsed_ms}]\n")
        if res.error:
            f.write(f"[transport_error={res.error}]\n")
    with open(base + ".response.body", "wb") as f:
        f.write(res.body)


def write_summary(out_dir: str, results: list[CallResult], tag: str) -> dict[str, Any]:
    summary: dict[str, Any] = {
        "tag": tag,
        "case_count": len(results),
        "cases": [r.summary() for r in results],
    }
    os.makedirs(out_dir, exist_ok=True)
    with open(os.path.join(out_dir, "summary.json"), "w", encoding="utf-8") as f:
        json.dump(summary, f, ensure_ascii=False, indent=1)
    return summary
