package l;
/* compiled from: M75X */
/* renamed from: l.ۘܺ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C4125 extends l.AbstractC18849 {

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f14978;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final l.C9871 f14979;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C10906 f14980;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f14981;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f14982;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C5437 f14983;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_native_xref";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Find best-effort static references to 1..20 addresses in one ELF. Targets share a scan and budgets; check targets[].error before reading refs. Use code with referenceKinds=[\"data\"] for string-address instructions; data scans relocation slots and pointers. Continue while pagination.hasMore is true, even after empty pages. Supported AArch64 address-building sequences use a bounded straight-line window and may miss longer or cross-control-flow dependencies.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Find Native Xrefs";
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, l.ۚ۫֡] */
    /* JADX WARN: Type inference failed for: r1v0, types: [java.lang.Object, l.ۧۖ᩻] */
    public C4125(l.C8731 c8731) {
        ?? obj = new java.lang.Object();
        ?? obj2 = new java.lang.Object();
        this.f14979 = new l.C9871();
        this.f14978 = c8731;
        this.f14983 = obj;
        this.f14980 = obj2;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        return l.C17369.m26620("mt_apk_native_xref");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C1611 m16829;
        try {
            bin.mt.json.JSONObject m13100 = l.C6935.m13100(jSONObject);
            m13100.remove("targetVersion");
            m13100.remove("maxChars");
            l.C17369.m26628(m13100, false);
            l.C9871 c9871 = this.f14979;
            l.C8731 c8731 = this.f14978;
            l.C8919 c8919 = new l.C8919(this);
            synchronized (c9871) {
                m16829 = c9871.m16829(c8731, jSONObject, c8919);
                c9871.f34714.clear();
            }
            return m16829;
        } catch (l.C12385 e) {
            java.util.Iterator it = e.f42059.iterator();
            while (it.hasNext()) {
                bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
                if ("mt_apk_native_xref".equals(asObject.getString("tool"))) {
                    bin.mt.json.JSONObject jSONObject2 = asObject.getJSONObject("arguments");
                    if (jSONObject2.get("targetVersion") == null) {
                        jSONObject2.add("targetVersion", jSONObject.getString("targetVersion", ""));
                    }
                    if (jSONObject2.get("maxChars") == null) {
                        jSONObject2.add("maxChars", l.C23624.m33952(jSONObject));
                    }
                }
            }
            throw l.C23835.m34109("mt_apk_native_xref", this.f14978, jSONObject, e);
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f14981;
        if (jSONObject == null) {
            bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass the id returned by mt_apk_session_create to scan the edited session view; pass an empty string to scan the base APK.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"ZIP entry locator string such as zip_entry:lib/arm64-v8a/libexample.so. The zip_entry: prefix is required.\"\n  },\n  \"targets\": {\n    \"type\": \"array\",\n    \"description\": \"1..20 target addresses in input order. Target results remain fixed during pagination; address errors are reported per item. Keep the array unchanged on continuation. Correct failed targets in a separate query with the same targetVersion.\",\n    \"items\": {\n      \"type\": \"object\",\n      \"properties\": {\n        \"addressKind\": {\"type\": \"string\", \"enum\": [\"virtual\", \"file_offset\"], \"description\": \"virtual for ELF virtual addresses; file_offset for offsets within the SO bytes, not the APK.\"},\n        \"address\": {\"type\": \"string\", \"description\": \"Unsigned decimal or 0x/0X hex in 0..9223372036854775807. ARM32 executable virtual targets normalize the Thumb bit; non-executable data addresses stay exact.\"}\n      },\n      \"required\": [\"addressKind\", \"address\"],\n      \"additionalProperties\": false\n    }\n  },\n  \"instructionMode\": {\n    \"type\": \"string\",\n    \"enum\": [\"auto\", \"arm\", \"thumb\"],\n    \"description\": \"scanKind=data requires auto and ignores instruction decoding; non-ARM code/both requires auto; ARM32 code/both requires explicit thumb or arm. Odd ARM32 target virtual addresses do not choose the source scan mode.\"\n  },\n  \"scanKind\": {\n    \"type\": \"string\",\n    \"enum\": [\"code\", \"data\", \"both\"],\n    \"description\": \"Scan domain. Use code for instruction references, data for relocation slots and aligned data pointers, or both for code first then data. For data use referenceKinds=[\\\"data\\\"]; for both include data in referenceKinds.\"\n  },\n  \"referenceKinds\": {\n    \"type\": \"array\",\n    \"description\": \"Reference kinds to return. Use [\\\"call\\\",\\\"jump\\\",\\\"data\\\"] with scanKind=both for symbol/function targets, [\\\"call\\\",\\\"jump\\\"] with scanKind=code for only call and branch/jump references, and [\\\"data\\\"] with scanKind=code for string-address instructions or scanKind=data for pointer slots. jump covers branch/jump instructions.\",\n    \"items\": {\n      \"type\": \"string\",\n      \"enum\": [\"call\", \"jump\", \"data\", \"unknown\"]\n    }\n  },\n  \"maxScanBytes\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum new code/data-pointer bytes scanned across this entire call; cached results do not consume scan budget. Recommended first call: 1048576. Valid range is 16..4194304. Relocations use maxScanRelocations. Scan budgets may change on continuation.\"\n  },\n  \"limit\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum refs records on this page, shared by all targets. A record with multiple targetIndexes counts once. Recommended first call: 50. Valid range is 1..200.\"\n  }\n}\n");
            m6998.getJSONObject("properties").add("targetVersion", l.C23286.m33517("string", "Empty string starts an independent read. Copy the returned version for related calls and all cursor continuations. Metadata-preserving external changes may go undetected.")).add("maxChars", l.C23624.m33953((int) net.zetetic.database.CursorWindow.DEFAULT_CURSOR_WINDOW_SIZE, "all data fields except locator")).add("maxScanRelocations", l.C23286.m33517("integer", "Maximum new relocation records checked across this entire call; 1..262144, suggested 65536. Unused by code-only scans."));
            jSONObject = l.C23286.m33523(m6998.getJSONObject("properties"), (java.lang.String) null);
            this.f14981 = jSONObject;
        }
        bin.mt.json.JSONObject m13102 = l.C6935.m13102(jSONObject);
        m13102.getJSONObject("properties").put("cursor", l.C23286.m33517("string", "Empty string always starts a new query. Copy complete continue action arguments. Only limit, maxChars, maxScanBytes and maxScanRelocations may change. On a non-empty cursor retry, replace that page instead of appending it; changing budgets replaces that page and all later pages. Only a purpose=restart action replaces all previous query results. A separate query preserves earlier query results and has its own target indexes."));
        return m13102;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f14982;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_native_xref. Direct static references. Check targets[].error, warnings and incomplete before interpreting results; pagination.hasMore controls continuation. Results are not a complete caller graph.", l.C23286.m33523(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "zip_entry locator.")).add("resolvedInstructionMode", l.C23286.m33517("string", "Resolved instruction mode used for scanning source instructions; data-only scans return auto.")).add("targets", l.C4963.m10062("type", "array", "description", "Same count and order as input targets, fixed for this query. error=null means eligible for scanning, not a match or completion. If every target fails, ok remains true, no scan runs, and refs is empty.").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add("virtualAddress", l.C23286.m33520("string", "Normalized ELF virtual address, or null on target error.")).add("fileOffset", l.C23286.m33520("string", "SO file offset, or null on target error.")).add(com.umeng.analytics.pro.d.O, l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("code", l.C23286.m33517("string", "INVALID_ADDRESS, TARGET_NOT_MAPPED, or TARGET_NOT_SCANNABLE.")).add("message", l.C23286.m33517("string", "Confirmed reason the target cannot participate in this scan.")), "Target error; other targets continue."))), "Resolved target or per-target error."))).add("arch", l.C23286.m33517("string", "Architecture used for scanning.")).add("archBits", l.C23286.m33517("integer", "ELF class/ABI bit width; ARM32 stays 32 even when scanning Thumb instructions.")).add("instructionSet", l.C23286.m33517("string", "Instruction set used for source instructions: thumb, arm, aarch64, x86, or x86_64; data-only scans return an empty string.")).add("instructionWidth", l.C23286.m33517("string", "Instruction encoding width category: mixed16_32 for Thumb, fixed32 for ARM/AArch64, or variable for x86; data-only scans return an empty string.")).add("refs", l.C4963.m10062("type", "array", "description", "Best-effort direct static references found on this page after applying request scanKind and referenceKinds. Continue while pagination.hasMore is true, including after empty pages. Read warnings for interpretation limits. Do not treat empty refs alone as proof that no matching reference exists.").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add("targetIndexes", bin.mt.json.JSON.object().add("type", "array").add("items", l.C23286.m33517("integer", "Zero-based input target index.")).add("description", "Non-empty sorted unique indexes into this query targets. Equivalent targets share one ref; indexes cannot be reused across queries.")).add("sourceVirtualAddress", l.C23286.m33520("string", "Source virtual address.")).add("sourceFileOffset", l.C23286.m33520("string", "Source ELF file offset within the zip_entry bytes; convert this 0x hex string to a decimal byteOffset before calling mt_apk_read_bytes.")).add("sourceKind", l.C23286.m33517("string", "Source kind: instruction, data_relocation, or data_pointer.")).add("sourceSize", l.C23286.m33517("integer", "Source byte size represented by bytes: instruction size for sourceKind=instruction, or data slot size for data_relocation/data_pointer.")).add("sourceSymbol", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("name", l.C23286.m33517("string", "Raw ELF symbol name.")).add("demangledName", l.C23286.m33517("string", "Best-effort C++ demangled name when available and different from name, otherwise empty string.")).add("startVirtualAddress", l.C23286.m33517("string", "Symbol start virtual address as a lowercase 0x hex string.")).add("startFileOffset", l.C23286.m33520("string", "Symbol start ELF file offset within the zip_entry bytes, or null when unknown.")).add("offset", l.C23286.m33517("string", "Offset from startVirtualAddress to this ref source address as a lowercase 0x hex string.")).add("size", l.C23286.m33517("integer", "Symbol size in bytes; this is best-effort metadata, not proof of an exact function boundary.")), "Best-effort non-imported sized ELF symbol containing this ref source address. null means no safe symbol context is available; stripped or malformed symbol metadata can cause null. For sourceKind=instruction, use mt_apk_native_map_address to resolve a code range or mt_apk_native_disassemble for local bytes; preserve xref data.resolvedInstructionMode. This symbol alone does not prove a function entry. For data sources, this is owner context for the slot or pointer, not a CFG function entry or caller relationship."))).add("bytes", l.C23286.m33517("string", "Source bytes as lowercase hex.")).add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, l.C23286.m33517("string", "Disassembled instruction text, relocation summary, or data pointer text, truncated to 512 characters.")).add("referenceKind", l.C23286.m33517("string", "Reference kind: call, jump, data, or unknown. jump covers branch/jump instructions.")).add("relatedInstructions", bin.mt.json.JSON.object().add("type", "array").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add("virtualAddress", l.C23286.m33520("string", "ELF VA.")).add("fileOffset", l.C23286.m33520("string", "SO offset.")), "string", "Instruction text.", org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, "Required preceding address-building instruction."))), "Native xref item."))).add("progress", l.C4674.m9593("Use pagination.hasMore to continue reference delivery.")).add("targetVersion", l.C23286.m33517("string", "Target version for this result. Copy unchanged for related calls and continuation in the same workspace/session. Metadata-preserving external changes may go undetected.")).add("incomplete", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Some requested scan or metadata records were skipped because they could not be processed. Normal pagination does not set this flag. false does not guarantee complete static-analysis coverage. Target errors do not set this flag; check targets[].error separately.")).add("warnings", l.C4674.m9591()).add("pagination", l.C23624.m33956("end", "limit", "maxChars", "maxScanBytes", "maxScanRelocations", "timeLimit")), "Native xref scan result."), l.C23286.m33518(l.C16165.m24858(true, true)), l.C23286.m33528("Success continuation uses the same tool when data.pagination.hasMore=true. ARM32 or data-scan instructionMode errors may return mt_apk_native_xref retry actions; copy those arguments directly. A corrupt workspace whose source APK remains accessible may return mt_apk_workspace_open to recreate it.", l.C23286.m33524(new l.C4125(null).mo611(), "mt_apk_native_xref", "continue"), l.C23286.m33524(new l.C4125(null).mo611(), "mt_apk_native_xref", "retry"), l.C23286.m33524(new l.C4125(null).mo611(), "mt_apk_native_xref", "restart"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        this.f14982 = m33526;
        return m33526;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m8763(final l.C11624 c11624, final boolean z, final bin.mt.json.JSONValue jSONValue, final bin.mt.json.JSONObject jSONObject, final int i) {
        if (c11624.f39967 < 0 || c11624.f39975 < 0 || c11624.f39976 < 0 || c11624.f39959 < 0) {
            if (z) {
                throw m8761(jSONValue);
            }
            throw m8761((bin.mt.json.JSONValue) null);
        }
        l.C8731 c8731 = this.f14978;
        l.InterfaceC14201 m15546 = c8731.m15546();
        try {
            l.C1611 c1611 = new l.C1611((bin.mt.json.JSONObject) c8731.m15550(c11624.f39981, new l.InterfaceC12322() { // from class: l.֡ܺ᩻
                @Override // l.InterfaceC12322
                /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
                public final java.lang.Object mo1512(l.C15194 c15194, l.C16250 c16250) {
                    final l.C11624 c116242 = c11624;
                    java.lang.String str = c116242.f39982;
                    final int m25103 = c16250.m25103(c15194, str);
                    final boolean z2 = z;
                    final bin.mt.json.JSONValue jSONValue2 = jSONValue;
                    if (z2) {
                        l.C10441.m17786(m25103, jSONValue2.asString(), c116242.f39981, str);
                    }
                    final l.C4125 c4125 = l.C4125.this;
                    l.C10906 c10906 = c4125.f14980;
                    java.lang.String str2 = c116242.f39982;
                    java.lang.String str3 = c116242.f39980;
                    java.lang.String string = jSONObject.getString("targetVersion");
                    final int i2 = i;
                    l.InterfaceC3724 interfaceC3724 = new l.InterfaceC3724() { // from class: l.۠ܺ᩻
                        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                        /* JADX WARN: Code restructure failed: missing block: B:163:0x036f, code lost:
                            if (r8 > r0) goto L453;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:167:0x0376, code lost:
                            if (r5 > r0) goto L453;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:277:0x04f7, code lost:
                            if (r3.length() != (r7 * 2)) goto L299;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:279:0x04fe, code lost:
                            if (r12.size() > 2) goto L298;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:281:0x0504, code lost:
                            if (r12.isEmpty() != false) goto L227;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:283:0x050a, code lost:
                            if ("instruction".equals(r13) == false) goto L224;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:284:0x050c, code lost:
                            r0 = r12.iterator();
                            r5 = r46;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:286:0x0516, code lost:
                            if (r0.hasNext() == false) goto L257;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:287:0x0518, code lost:
                            r3 = ((bin.mt.json.JSONValue) r0.next()).asObject();
                            r7 = r51;
                            r12 = r3.getLong(r7, r5);
                            r9 = r50;
                            r5 = r3.getLong(r9, r5);
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:288:0x0530, code lost:
                            if (r12 < 0) goto L256;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:290:0x0534, code lost:
                            if (r12 <= r46) goto L255;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:292:0x0538, code lost:
                            if (r12 >= r10) goto L254;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:294:0x053c, code lost:
                            if (r5 < 0) goto L253;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:296:0x0540, code lost:
                            if (r5 >= r1) goto L252;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:297:0x0542, code lost:
                            r46 = r10 - r12;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:298:0x0548, code lost:
                            if (r46 != (r1 - r5)) goto L251;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:300:0x054e, code lost:
                            if (r46 > 128) goto L250;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:301:0x0550, code lost:
                            r5 = r20;
                            r6 = r22;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:302:0x055e, code lost:
                            if (r3.getString(r5, r6).length() > 96) goto L247;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:303:0x0560, code lost:
                            r20 = r5;
                            r22 = r6;
                            r51 = r7;
                            r50 = r9;
                            r5 = -1;
                            r46 = r12;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:305:0x0573, code lost:
                            throw l.C16165.m24864();
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:306:0x0574, code lost:
                            r5 = r20;
                            r6 = r22;
                            r9 = r50;
                            r7 = r51;
                            r0 = r8.f44198;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:307:0x057e, code lost:
                            if (r0 != null) goto L263;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:308:0x0580, code lost:
                            r46 = -1;
                            r20 = r4;
                            r22 = r6;
                            r51 = r7;
                            r50 = r9;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:309:0x058d, code lost:
                            r12 = r0.f54127;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:310:0x0591, code lost:
                            if (r12 < 0) goto L297;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:311:0x0593, code lost:
                            r22 = r6;
                            r51 = r7;
                            r6 = r0.f54128;
                            r46 = -1;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:312:0x059d, code lost:
                            if (r6 < (-1)) goto L296;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:313:0x059f, code lost:
                            r50 = r9;
                            r8 = r0.f54129;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:314:0x05a5, code lost:
                            if (r8 < 0) goto L295;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:315:0x05a7, code lost:
                            r20 = r4;
                            r3 = r0.f54131;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:316:0x05ad, code lost:
                            if (r3 <= 0) goto L294;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:318:0x05b1, code lost:
                            if (r8 >= r3) goto L293;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:319:0x05b3, code lost:
                            r62 = l.C2679.FOREVER_NS - r8;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:320:0x05bc, code lost:
                            if (r12 > r62) goto L292;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:322:0x05c2, code lost:
                            if ((r12 + r8) != r10) goto L291;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:324:0x05c6, code lost:
                            if (r6 < 0) goto L287;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:326:0x05ca, code lost:
                            if (r6 > r62) goto L286;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:328:0x05cf, code lost:
                            if ((r6 + r8) != r1) goto L283;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:330:0x05d5, code lost:
                            if (r12 > (l.C2679.FOREVER_NS - r3)) goto L289;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:331:0x05d7, code lost:
                            r3 = r16;
                            r7 = r17;
                            r4 = r20;
                            r12 = r26;
                            r2 = r27;
                            r1 = r28;
                            r10 = r29;
                            r9 = r43;
                            r13 = r44;
                            r6 = r57;
                            r0 = r59;
                            r20 = r5;
                            r43 = r15;
                            r15 = r56;
                            r5 = r58;
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:333:0x05fb, code lost:
                            throw l.C16165.m24864();
                         */
                        /* JADX WARN: Code restructure failed: missing block: B:335:0x0600, code lost:
                            throw l.C16165.m24864();
                         */
                        /* JADX WARN: Removed duplicated region for block: B:204:0x03dc  */
                        /* JADX WARN: Removed duplicated region for block: B:414:0x0932 A[LOOP:8: B:412:0x092c->B:414:0x0932, LOOP_END] */
                        /* JADX WARN: Removed duplicated region for block: B:88:0x018e  */
                        /* JADX WARN: Removed duplicated region for block: B:89:0x019d  */
                        /* JADX WARN: Removed duplicated region for block: B:92:0x01a9  */
                        /* JADX WARN: Removed duplicated region for block: B:93:0x01b5  */
                        /* JADX WARN: Removed duplicated region for block: B:96:0x01be  */
                        /* JADX WARN: Removed duplicated region for block: B:97:0x01c1  */
                        @Override // l.InterfaceC3724
                        /* renamed from: ᩳ */
                        /*
                            Code decompiled incorrectly, please refer to instructions dump.
                            To view partially-correct add '--show-bad-code' argument
                        */
                        public final java.lang.Object mo4526(l.C16651 r71, java.lang.String r72) {
                            /*
                                Method dump skipped, instructions count: 2760
                                To view this dump add '--comments-level debug' option
                            */
                            throw new UnsupportedOperationException("Method not decompiled: l.C8435.mo4526(l.ܽۖ᩻, java.lang.String):java.lang.Object");
                        }
                    };
                    c10906.getClass();
                    return (bin.mt.json.JSONObject) l.C10906.m18488(c15194, c16250, str2, str3, string, interfaceC3724);
                }
            }));
            m15546.close();
            return c1611;
        } catch (java.lang.Throwable th) {
            try {
                m15546.close();
            } catch (java.lang.Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m8762(l.C11624 c11624, bin.mt.json.JSONValue jSONValue) {
        int i;
        int i2;
        java.lang.String str = c11624.f39979;
        java.lang.String str2 = c11624.f39972;
        if ("auto".equals(str) || "arm".equals(str) || "thumb".equals(str)) {
            java.lang.String str3 = c11624.f39966;
            if (("auto".equals(str3) || "arm".equals(str3) || "thumb".equals(str3)) && c11624.f39963 > 0 && !c11624.f39968.isEmpty() && (("code".equals(str2) || com.alipay.sdk.m.t.e.m.equals(str2) || "both".equals(str2)) && (i = c11624.f39973) != 0 && (i2 = c11624.f39964) >= 0 && i2 <= 4194304 && c11624.f39967 >= 0 && c11624.f39975 >= 0 && c11624.f39976 >= 0 && c11624.f39959 >= 0)) {
                try {
                    l.C12282.m20167(i, str2);
                    return;
                } catch (java.lang.IllegalArgumentException unused) {
                    throw m8761(jSONValue);
                }
            }
        }
        throw m8761(jSONValue);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m8760(l.C13314 c13314, java.lang.String str, bin.mt.json.JSONValue jSONValue) {
        bin.mt.json.JSONValue jSONValue2 = c13314.f44942.get(str);
        if (jSONValue2 == null || !jSONValue2.isString()) {
            throw m8761(jSONValue);
        }
        return jSONValue2.asString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static long m8759(bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONValue jSONValue, java.lang.String str) {
        try {
            long j = jSONObject.getLong(str, -1L);
            if (j >= 0) {
                return j;
            }
            throw m8761(jSONValue);
        } catch (java.lang.RuntimeException unused) {
            throw m8761(jSONValue);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m8761(bin.mt.json.JSONValue jSONValue) {
        return l.C12385.m20279("Invalid cursor", "cursor", jSONValue, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", "<cursor>"));
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, l.C16165.m24862(c12385, true, true), c12385.f42059);
    }
}
