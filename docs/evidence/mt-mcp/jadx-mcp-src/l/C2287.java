package l;
/* compiled from: E752 */
/* renamed from: l.ۖۖ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C2287 extends l.AbstractC18849 {

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f8118;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final l.C3005 f8119;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C10906 f8120;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f8121;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f8122;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C5437 f8123;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_native_analyze_control_flow";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Analyze direct static control flow from an executable ELF address. A reliable sized FUNC symbol defines the function range; otherwise this is local analysis, not proof of a function entry. Use mt_apk_native_map_address to check the address, or inspect an instruction source from mt_apk_native_xref. Use outputMode=summary for triage or full for paged graph records. Analysis may be incomplete; check analysisSummary. Calls are not followed, and indirect flow may remain unresolved. Read instruction windows with mt_apk_native_disassemble using the returned targetVersion.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Analyze Native Control Flow";
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, l.ۚ۫֡] */
    /* JADX WARN: Type inference failed for: r1v0, types: [java.lang.Object, l.ۧۖ᩻] */
    public C2287(l.C8731 c8731) {
        ?? obj = new java.lang.Object();
        ?? obj2 = new java.lang.Object();
        this.f8119 = new l.C3005();
        this.f8118 = c8731;
        this.f8123 = obj;
        this.f8120 = obj2;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        return l.C17369.m26620("mt_apk_native_analyze_control_flow");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f8121;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass an empty string for the base APK, or the id from mt_apk_session_create for the edited view.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"ZIP entry locator such as zip_entry:lib/arm64-v8a/libexample.so. The zip_entry: prefix is required.\"\n  },\n  \"addressKind\": {\n    \"type\": \"string\",\n    \"enum\": [\"virtual\", \"file_offset\"],\n    \"description\": \"Address kind. Use virtual for an ELF virtual address or file_offset for an ELF file offset inside the SO entry bytes.\"\n  },\n  \"address\": {\n    \"type\": \"string\",\n    \"description\": \"Unsigned address, decimal or 0x/0X hex in 0..9223372036854775807. An address inside a sized FUNC symbol selects that function; missing or unreliable symbols fall back to the requested executable address. This fallback is a local analysis start, not a proven function entry.\"\n  },\n  \"instructionMode\": {\n    \"type\": \"string\",\n    \"enum\": [\"auto\", \"arm\", \"thumb\"],\n    \"description\": \"Instruction mode: auto, arm, or thumb. Non-ARM ELF requires auto. ARM32 auto only infers Thumb from an odd virtual address; otherwise choose an explicit mode from nextActions.\"\n  },\n  \"outputMode\": {\n    \"type\": \"string\",\n    \"enum\": [\"full\", \"summary\"],\n    \"description\": \"summary returns previews and whole-analysis counts with empty detail arrays. full pages all observed graph records, without complete block assembly. Neither mode guarantees complete analysis; check analysisSummary.controlFlowComplete.\"\n  },\n  \"maxAnalysisBytes\": {\n    \"type\": \"integer\",\n    \"description\": \"Unique successfully decoded instruction-byte budget. Recommended 16384; valid range 16..65536.\"\n  },\n  \"maxBlocks\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum basic-block candidates to examine. Recommended 256; valid range 1..4096. Rejected candidates count toward this limit.\"\n  },\n  \"maxInstructions\": {\n    \"type\": \"integer\",\n    \"description\": \"Unique successfully decoded instruction budget. Recommended 2000; valid range 1..10000.\"\n  }\n}\n");
        m6998.getJSONObject("properties").add("targetVersion", l.C23286.m33517("string", "Empty string starts an independent read. Copy the returned version for related calls and all cursor continuations. Metadata-preserving external changes may go undetected."));
        m6998.getJSONObject("properties").add("maxChars", l.C23624.m33953(32768, "data fields except locator")).add("cursor", l.C23286.m33517("string", "Empty string starts a new analysis. Copy continue arguments; only maxChars may change. Expired cursors require a fresh analysis. A retry of the same cursor replaces its page."));
        bin.mt.json.JSONObject m33523 = l.C23286.m33523(m6998.getJSONObject("properties"), (java.lang.String) null);
        this.f8121 = m33523;
        return m33523;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f8122;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "zip_entry locator.")).add("targetVersion", l.C23286.m33517("string", "Target version for this result. Copy unchanged for related calls and continuation in the same workspace/session. Metadata-preserving external changes may go undetected.")).add("detailOmitted", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "true only when outputMode=summary; blocks, edges, externalFlows, and unresolvedFlows remain present as empty arrays while observed counts remain populated.")).add("resolvedInstructionMode", l.C23286.m33517("string", "Instruction mode used to decode this CFG.")).add("effectiveAddress", l.C23286.m33517("string", "Mapped virtual address for the request; ARM32 Thumb clears the T-bit.")).add("mapping", l.C23286.m33523(l.C16165.m24849(), "Address mapping details. Address fields are null on miss. isLoaded means this file-backed mapping belongs to a loaded ELF range; virtual-only runtime bytes without file backing may still miss. isExecutable means that loaded mapping is executable.")).add("arch", l.C23286.m33517("string", "Architecture used for CFG decoding.")).add("archBits", l.C23286.m33517("integer", "ELF class/ABI bit width; ARM32 stays 32 for Thumb CFGs.")).add("instructionSet", l.C23286.m33517("string", "Instruction set used for this graph: thumb, arm, aarch64, x86, or x86_64.")).add("instructionWidth", l.C23286.m33517("string", "Instruction width category: mixed16_32, fixed32, or variable.")).add("function", l.C8305.m15133(bin.mt.json.JSON.object().add("startVirtualAddress", l.C23286.m33517("string", "Function candidate start virtual address as lowercase 0x hex.")).add("startFileOffset", l.C23286.m33517("string", "Function candidate start ELF file offset as lowercase 0x hex.")).add("name", l.C23286.m33517("string", "Raw ELF symbol name, or empty string for requested_address fallback.")).add("demangledName", l.C23286.m33517("string", "Best-effort C++ demangled name when available, otherwise empty string.")).add("symbolSize", l.C23286.m33517("integer", "Sized symbol byte length, or 0 for requested_address fallback.")).add("startSource", l.C23286.m33529("How the start was selected.", "function_symbol", "executable_symbol", "requested_address")).add("boundarySource", l.C23286.m33529("How the exclusive end boundary was selected.", "function_symbol", "executable_symbol", "executable_mapping")), "string", "Exclusive function boundary end as lowercase 0x hex.", "boundaryEndVirtualAddress", "Selected function candidate and exclusive analysis boundary. Symbol-based boundaries are best-effort ELF metadata; requested_address falls back to the initial executable mapping.")).add("blocks", l.C4963.m10062("type", "array", "description", "Observed basic blocks on this page, sorted by virtual address.").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add("startVirtualAddress", l.C23286.m33517("string", "Block start virtual address as lowercase 0x hex.")).add("startFileOffset", l.C23286.m33517("string", "Block start ELF file offset as lowercase 0x hex.")).add("size", l.C23286.m33517("integer", "Unique decoded instruction bytes in this block.")).add("instructionCount", l.C23286.m33517("integer", "Decoded instruction count.")).add("terminator", l.C23286.m33529("How this block path ends.", "fallthrough", "conditional_jump", "jump", "indirect_jump", "return", "trap", "invalid", "budget_boundary")), "One returned basic block."))).add("edges", l.C4963.m10062("type", "array", "description", "Confirmed direct edges on this page. Endpoints may be blocks delivered on other pages. Calls are not CFG edges.").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add("fromVirtualAddress", l.C23286.m33517("string", "Source block start as lowercase 0x hex.")).add("toVirtualAddress", l.C23286.m33517("string", "Target block start as lowercase 0x hex.")).add("kind", l.C23286.m33529("Edge kind.", "fallthrough", "branch_true", "branch_false", "jump")), "One direct block edge."))).add("externalFlows", l.C4963.m10062("type", "array", "description", "Known direct exits from the selected function on this page. These exits do not make controlFlowComplete false.").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add("sourceVirtualAddress", l.C23286.m33517("string", "Source instruction address as lowercase 0x hex.")).add("flowKind", l.C23286.m33529("Flow kind.", "fallthrough", "branch_true", "branch_false", "jump")).add("targetVirtualAddress", l.C23286.m33517("string", "Known external target as lowercase 0x hex.")).add("reason", l.C23286.m33529("Why this target was not followed.", "outside_function_boundary", "other_function_symbol")), "One known external flow.")));
        bin.mt.json.JSONObject m33523 = l.C23286.m33523(bin.mt.json.JSON.object().add("sourceVirtualAddress", l.C23286.m33517("string", "Source instruction address as lowercase 0x hex.")).add("flowKind", l.C23286.m33529("Flow kind.", "fallthrough", "branch_true", "branch_false", "jump")).add("targetVirtualAddress", l.C23286.m33517("string", "Known target address as lowercase 0x hex.")).add("reason", l.C23286.m33529("Why the target was unresolved.", "target_not_executable", "unaligned_or_overlapping_target", "instruction_mode_transition", "max_blocks_reached", "max_analysis_bytes_reached", "max_instructions_reached", "invalid_instruction")), "Known target that could not become a returned block.");
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_native_analyze_control_flow. Read analysisSummary for analysis completeness and pagination for delivery progress.", l.C23286.m33523(add.add("unresolvedFlows", l.C4963.m10062("type", "array", "description", "Observed paths on this page that were not converted into confirmed block edges. Inspect each reason before retrying.").add("items", bin.mt.json.JSON.object().add("anyOf", bin.mt.json.JSON.array().add(m33523).add(l.C23286.m33523(bin.mt.json.JSON.object().add("sourceVirtualAddress", l.C23286.m33517("string", "Source instruction address as lowercase 0x hex.")).add("flowKind", l.C23286.m33527("indirect_jump", "Indirect jump flow.")).add("reason", l.C23286.m33527("indirect_target", "The target is not statically known.")), "Indirect jump whose target was not statically known.")).add(l.C23286.m33523(bin.mt.json.JSON.object().add("sourceVirtualAddress", l.C23286.m33517("string", "Function candidate start as lowercase 0x hex.")).add("flowKind", l.C23286.m33527("decode", "Entry decode flow.")).add("reason", l.C23286.m33527("invalid_instruction", "The entry instruction could not be decoded.")), "Function entry could not be decoded."))))).add("analysisSummary", l.C8305.m15133(bin.mt.json.JSON.object().add("controlFlowComplete", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "true only when completionReason=complete and observedGraphSummary.unresolvedFlowCount=0; concerns statically resolvable direct flow within the selected boundary.")).add("completionReason", l.C23286.m33529("Why analysis stopped. Only max_*_reached may be resolved by increasing analysis budgets.", "complete", "max_analysis_bytes_reached", "max_blocks_reached", "max_instructions_reached", "invalid_instruction", "unresolved_indirect_flow", "invalid_control_flow_target")).add("meaning", l.C23286.m33517("string", "Explanation of completionReason and available recovery.")).add("bytesAnalyzed", l.C23286.m33517("integer", "Unique successfully decoded instruction bytes.")), "integer", "Unique successfully decoded instructions.", "instructionsAnalyzed", "Completeness and work performed for the whole analysis, repeated on every page.")).add("observedGraphSummary", l.C23286.m33523(bin.mt.json.JSON.object().add("blockCount", l.C23286.m33517("integer", "Observed basic-block count; this can be lower than the consumed candidate budget.")).add("edgeCount", l.C23286.m33517("integer", "Observed confirmed direct edge count.")).add("externalFlowCount", l.C23286.m33517("integer", "Observed known external flow count.")).add("unresolvedFlowCount", l.C23286.m33517("integer", "Observed unresolved flow count.")).add("terminatorCounts", l.C8305.m15133(bin.mt.json.JSON.object().add("fallthrough", l.C23286.m33517("integer", "Observed fallthrough terminator count.")).add("conditional_jump", l.C23286.m33517("integer", "Observed conditional_jump terminator count.")).add("jump", l.C23286.m33517("integer", "Observed jump terminator count.")).add("indirect_jump", l.C23286.m33517("integer", "Observed indirect_jump terminator count.")).add("return", l.C23286.m33517("integer", "Observed return terminator count.")).add("trap", l.C23286.m33517("integer", "Observed trap terminator count.")).add("invalid", l.C23286.m33517("integer", "Observed invalid terminator count.")), "integer", "Observed budget_boundary terminator count.", "budget_boundary", "Observed basic-block terminator counts; all fields are present and 0 means no observed block used that terminator.")).add("unresolvedReasonCounts", l.C8305.m15133(bin.mt.json.JSON.object().add("target_not_executable", l.C23286.m33517("integer", "Observed target_not_executable count.")).add("unaligned_or_overlapping_target", l.C23286.m33517("integer", "Observed unaligned_or_overlapping_target count.")).add("instruction_mode_transition", l.C23286.m33517("integer", "Observed instruction_mode_transition count.")).add("max_blocks_reached", l.C23286.m33517("integer", "Observed max_blocks_reached count.")).add("max_analysis_bytes_reached", l.C23286.m33517("integer", "Observed max_analysis_bytes_reached count.")).add("max_instructions_reached", l.C23286.m33517("integer", "Observed max_instructions_reached count.")).add("invalid_instruction", l.C23286.m33517("integer", "Observed invalid_instruction count.")), "integer", "Observed indirect_target count.", "indirect_target", "Observed unresolved-flow reason counts; all fields are present and 0 means no observed unresolved flow used that reason.")).add("observedShapeHints", l.C23286.m33519("Conservative observed-only hints. Values may include observed_linear, observed_branchy, and observed_dispatcher_like. Empty array means no hint matched.")), "Counts and shape hints for the whole observed graph, repeated on every page. Detail array lengths count only the current page; summary mode leaves those arrays empty.")).add("entryPreview", l.C23286.m33523(bin.mt.json.JSON.object().add("available", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether an entry or fallback first block was available.")).add("startVirtualAddress", l.C23286.m33520("string", "Preview block start address, or null when unavailable.")).add("lines", l.C23286.m33519("At most 16 assembly preview lines in instruction order.")), "Assembly preview of the entry or fallback first block.")).add("notableBlocks", l.C4963.m10062("type", "array", "description", "At most 8 representative observed blocks with assembly previews for triage.").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add("startVirtualAddress", l.C23286.m33520("string", "Block start virtual address as lowercase 0x hex.")).add("startFileOffset", l.C23286.m33520("string", "Block start ELF file offset as lowercase 0x hex.")).add("size", l.C23286.m33517("integer", "Unique decoded instruction bytes in this block.")).add("instructionCount", l.C23286.m33517("integer", "Instruction count reported for the full block.")).add("terminator", l.C23286.m33529("How this observed block path ends.", "fallthrough", "conditional_jump", "jump", "indirect_jump", "return", "trap", "invalid", "budget_boundary")).add("previewLines", l.C23286.m33519("At most 4 assembly preview lines from this block, in instruction order.")), "One observed notable block preview."))).add("pagination", l.C23624.m33956("end", "maxChars")), "One delivery page of an observed function graph. analysisSummary and observedGraphSummary describe the whole analysis."), l.C23286.m33518(l.C16165.m24858(true, true)), l.C23286.m33528("Continue delivers later records. Retry corrects a failed request; changing a page budget replaces that page and later results. Restart replaces the entire analysis.", l.C23286.m33524(l.C3937.m8467(), "mt_apk_native_analyze_control_flow", "continue"), l.C23286.m33524(l.C3937.m8467(), "mt_apk_native_analyze_control_flow", "restart"), l.C23286.m33524(l.C3937.m8467(), "mt_apk_native_analyze_control_flow", "retry"), l.C23286.m33524(l.C3937.m8468(), "mt_apk_native_disassemble", "inspect"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        this.f8122 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(final bin.mt.json.JSONObject jSONObject) {
        final l.C4759 c4759;
        final java.lang.String m9594;
        l.C8731 c8731 = this.f8118;
        final int m33952 = l.C23624.m33952(jSONObject);
        l.C4759 c47592 = null;
        try {
            try {
                m9594 = l.C4674.m9594(jSONObject);
                bin.mt.json.JSONObject jSONObject2 = new bin.mt.json.JSONObject(jSONObject);
                jSONObject2.remove("maxChars");
                jSONObject2.remove("cursor");
                jSONObject2.remove("targetVersion");
                c4759 = l.C17369.m26616(jSONObject2);
            } catch (l.C12385 e) {
                e = e;
            }
        } catch (java.lang.Throwable th) {
            th = th;
            c4759 = c47592;
        }
        try {
            java.lang.String str = c4759.f16779;
            l.InterfaceC14201 m15546 = c8731.m15546();
            l.C1611 c1611 = (l.C1611) c8731.m15550(str, new l.InterfaceC12322() { // from class: l.۬ۖ᩻
                @Override // l.InterfaceC12322
                /* renamed from: ᩳ */
                public final java.lang.Object mo1512(l.C15194 c15194, l.C16250 c16250) {
                    l.C5878 c5878;
                    int i;
                    l.C2287 c2287 = l.C2287.this;
                    l.C4759 c47593 = c4759;
                    bin.mt.json.JSONObject jSONObject3 = jSONObject;
                    java.lang.String str2 = m9594;
                    int i2 = m33952;
                    int m25103 = c16250.m25103(c15194, c47593.f16782);
                    bin.mt.json.JSONObject m34107 = l.C23835.m34107("mt_apk_native_analyze_control_flow", jSONObject3, m25103, "cursor", "maxChars");
                    java.lang.String string = m34107.getString("id", "");
                    if (string.isEmpty()) {
                        l.C10906 c10906 = c2287.f8120;
                        java.lang.String str3 = c47593.f16782;
                        java.lang.String str4 = c47593.f16777;
                        l.C2000 c2000 = new l.C2000(c2287, c47593);
                        c10906.getClass();
                        bin.mt.json.JSONObject jSONObject4 = (bin.mt.json.JSONObject) l.C10906.m18488(c15194, c16250, str3, str4, str2, c2000);
                        java.lang.String string2 = jSONObject4.getJSONObject(com.alipay.sdk.m.t.e.m).getString("targetVersion");
                        java.util.Iterator it = jSONObject4.getJSONArray("nextActions").iterator();
                        while (it.hasNext()) {
                            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
                            bin.mt.json.JSONObject jSONObject5 = asObject.getJSONObject("arguments");
                            java.util.Iterator it2 = it;
                            if ("mt_apk_native_analyze_control_flow".equals(asObject.getString("tool"))) {
                                i = i2;
                                jSONObject5.put("maxChars", i2).put("cursor", "").put("targetVersion", string2);
                            } else {
                                i = i2;
                            }
                            if ("mt_apk_native_disassemble".equals(asObject.getString("tool"))) {
                                jSONObject5.put("targetVersion", string2);
                            }
                            it = it2;
                            i2 = i;
                        }
                        try {
                            string = c2287.f8119.m6576(jSONObject4);
                        } catch (l.C12385 e2) {
                            if ("full".equals(c47593.f16775)) {
                                throw e2.m20282(bin.mt.json.JSON.array().add(l.C14647.m23066("mt_apk_native_analyze_control_flow", "retry", "Read a summary instead; no full graph was published.", new bin.mt.json.JSONObject(jSONObject3).put("targetVersion", string2).put("outputMode", org.bouncycastle.i18n.ErrorBundle.SUMMARY_ENTRY).put("cursor", ""))));
                            }
                            throw e2;
                        }
                    }
                    l.C3005 c3005 = c2287.f8119;
                    synchronized (c3005) {
                        c3005.m6577();
                        c5878 = (l.C5878) c3005.f10362.get(string);
                        if (c5878 == null) {
                            throw l.C12385.m20276("CURSOR_EXPIRED", "The CFG result expired or is unavailable. Restart with an empty cursor.");
                        }
                        c3005.f10364.getClass();
                        c5878.f20361 = android.os.SystemClock.elapsedRealtime();
                        c5878.f20360++;
                    }
                    try {
                        l.C3406.m7410(c15194, c16250, c47593.f16782, c47593.f16777, c5878.f20362.getJSONObject(com.alipay.sdk.m.t.e.m).getString("targetVersion"));
                        l.C3005 c30052 = c2287.f8119;
                        bin.mt.json.JSONObject put = new bin.mt.json.JSONObject(jSONObject3).put("targetVersion", c5878.f20362.getJSONObject(com.alipay.sdk.m.t.e.m).getString("targetVersion"));
                        c30052.getClass();
                        return l.C3005.m6575(c5878, string, m34107, put, m25103);
                    } finally {
                        c2287.f8119.m6578(c5878);
                    }
                }
            });
            m15546.close();
            c8731.m15556(str);
            int i = l.C16904.f57784;
            return c1611;
        } catch (l.C12385 e2) {
            e = e2;
            c47592 = c4759;
            l.C12385 m34109 = l.C23835.m34109("mt_apk_native_analyze_control_flow", c8731, jSONObject, e);
            java.util.Iterator it = m34109.f42059.iterator();
            while (it.hasNext()) {
                bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
                if ("mt_apk_native_analyze_control_flow".equals(asObject.getString("tool"))) {
                    bin.mt.json.JSONObject jSONObject3 = asObject.getJSONObject("arguments");
                    if (jSONObject3.get("maxChars") == null) {
                        jSONObject3.add("maxChars", m33952);
                    }
                    if (jSONObject3.get("cursor") == null) {
                        jSONObject3.add("cursor", "");
                    }
                    if (jSONObject3.get("targetVersion") == null) {
                        jSONObject3.add("targetVersion", jSONObject.getString("targetVersion", ""));
                    }
                }
            }
            throw m34109;
        } catch (java.lang.Throwable th2) {
            th = th2;
            if (c4759 != null) {
                c8731.m15556(c4759.f16779);
            }
            int i2 = l.C16904.f57784;
            throw th;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, l.C16165.m24862(c12385, true, true), c12385.f42059);
    }
}
