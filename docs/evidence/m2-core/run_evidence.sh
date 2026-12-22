#!/usr/bin/env bash
# EGM M2-core 端到端证据复跑脚本。
# 用法：bash docs/evidence/m2-core/run_evidence.sh [用例号 ...]
# 产物：docs/evidence/m2-core/NN-*（request.json / response.headers / response.json）。
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
cd "$ROOT"

export PATH="$HOME/.cargo/bin:$PATH"

EVID_DIR="docs/evidence/m2-core"
AUDIT_JSONL="$ROOT/$EVID_DIR/audit.jsonl"
PORT="${EGM_PORT:-7310}"
TOKEN="${EGM_TOKEN:-dev-token}"

# 生成证据配置（审计落盘路径取绝对路径）。
CONFIG="$EVID_DIR/evidence-config.json"
cat > "$CONFIG" <<JSON
{
  "transport": "streamable-http",
  "server": { "name": "egm-demo-server", "version": "0.1.0" },
  "bind": { "address": "127.0.0.1", "port": $PORT, "path": "/mcp" },
  "auth": { "enabled": true, "token": "$TOKEN", "allowAnonymous": false },
  "access": { "whitelistPaths": ["/mcp"], "allowedOrigins": ["https://example.test"] },
  "audit": { "enabled": true, "ringSize": 64, "persistPath": "$AUDIT_JSONL" },
  "session": { "maxConcurrent": 1, "idleTimeoutMs": 300000, "shutdownTimeoutMs": 10000 },
  "middleware": { "paginationDefaultLimit": 3, "optimisticLock": true, "previewDefault": true, "schemaValidation": true },
  "quota": { "maxIssues": 32, "maxIssuesCodepoints": 16384 },
  "metaTools": { "statusEnabled": true, "auditTailEnabled": true },
  "tasks": { "enabled": true },
  "elicitation": { "enabled": true }
}
JSON

echo "[evidence] building egm-demo-server (offline)..."
cargo build -p egm-demo-server --offline || exit 1

# 清理旧审计文件，避免回载历史干扰。
rm -f "$AUDIT_JSONL"
: > "$AUDIT_JSONL"

echo "[evidence] starting demo server on 127.0.0.1:$PORT ..."
./target/debug/egm-demo-server --transport http --config "$CONFIG" &
SERVER_PID=$!

cleanup() {
  kill "$SERVER_PID" 2>/dev/null || true
  wait "$SERVER_PID" 2>/dev/null || true
}
trap cleanup EXIT

# 等待端口就绪（最多 10s）。
for _ in $(seq 1 20); do
  if curl -s -o /dev/null -n "http://127.0.0.1:$PORT/mcp" 2>/dev/null; then break; fi
  if (echo > "/dev/tcp/127.0.0.1/$PORT") 2>/dev/null; then break; fi
  sleep 0.5
done

export EGM_URL="http://127.0.0.1:$PORT/mcp"
export EGM_TOKEN="$TOKEN"
export EGM_AUDIT_JSONL="$AUDIT_JSONL"

echo "[evidence] running probe..."
python3 "$EVID_DIR/probe.py" "$@"
RC=$?

echo "[evidence] audit entries: $(wc -l < "$AUDIT_JSONL" 2>/dev/null || echo 0)"
exit "$RC"
