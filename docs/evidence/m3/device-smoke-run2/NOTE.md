# device-smoke-run2 — 中间调试轮次（非最终结论）

本轮为 CheckJNI abort / 参数名缺陷修复前的中间真机复测，**5 个请求全部在早期中断**：

- 5 个响应头均为 `HTTP/1.1 -1`，`error: RemoteDisconnected('Remote end closed connection without response')`；
- 5 个响应体均为 **0 字节**（`*.response.body` 长度 0）；
- 连接未返回任何 SSE / JSON-RPC 信封。

**口径说明**：参数名缺陷（`arg0/arg1` 退化）在本轮是否已修复，**本轮不可验证**——tools/list 请求未得到响应；本轮不构成任何「02–04 通过」的结论。最终复测结论以 `../device-smoke-run3/` 为准（修复后 5/5 HTTP 200）；修复前首轮原始记录见 `../device-smoke-run/`。
