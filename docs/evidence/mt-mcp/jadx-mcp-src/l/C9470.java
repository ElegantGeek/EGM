package l;
/* compiled from: F762 */
/* renamed from: l.ۢۖ᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C9470 extends l.AbstractC18849 {

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f32329;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f32330;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C20244 f32331;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f32332;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final l.C10906 f32333;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C5437 f32334;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_native_disassemble";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Disassemble an instruction window from an executable ELF mapping. Use mt_apk_native_map_address when unsure whether an address is code. file_offset is inside the SO entry, not the APK. Missing symbol metadata falls back to the requested byte window. If incompleteInstructionAtEnd=true, a larger maxBytes may help only when the instruction is not cut off by a fixed range or symbol boundary. For later windows, copy the purpose=continue action from nextActions and call mt_apk_native_disassemble with its complete arguments. To edit code, disassemble in the edit session, then use mt_apk_native_patch_instructions with the returned addresses, instruction mode and bytes.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Disassemble Native Bytes";
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, l.ۚ۫֡] */
    /* JADX WARN: Type inference failed for: r1v0, types: [java.lang.Object, l.ۧۖ᩻] */
    /* JADX WARN: Type inference failed for: r3v1, types: [l.᩶ۖ᩻, java.lang.Object] */
    public C9470(l.C8731 c8731) {
        ?? obj = new java.lang.Object();
        ?? obj2 = new java.lang.Object();
        this.f32329 = c8731;
        this.f32334 = obj;
        this.f32333 = obj2;
        this.f32331 = new java.lang.Object();
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        return l.C17369.m26620("mt_apk_native_disassemble");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f32332;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass the id returned by mt_apk_session_create to disassemble the edited session view; pass an empty string to disassemble the base APK.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"ZIP entry locator string such as zip_entry:lib/arm64-v8a/libexample.so. The zip_entry: prefix is required.\"\n  },\n  \"addressKind\": {\n    \"type\": \"string\",\n    \"enum\": [\"virtual\", \"file_offset\"],\n    \"description\": \"Address kind. Use virtual for ELF virtual addresses or file_offset for ELF file offsets within the zip_entry bytes.\"\n  },\n  \"address\": {\n    \"type\": \"string\",\n    \"description\": \"Unsigned virtual address or ELF file offset string. Accepts decimal or 0x/0X hexadecimal in the non-negative signed 64-bit range 0..9223372036854775807.\"\n  },\n  \"instructionMode\": {\n    \"type\": \"string\",\n    \"enum\": [\"auto\", \"arm\", \"thumb\"],\n    \"description\": \"Instruction mode. Use exactly auto, arm, or thumb. Non-ARM ELF requires auto. ARM32 auto only infers Thumb from odd virtual addresses; otherwise retry errors may offer explicit thumb and arm calls.\"\n  },\n  \"stopAtSymbolBoundary\": {\n    \"type\": \"boolean\",\n    \"description\": \"Whether to stop before the end of the containing best-effort sized ELF symbol when available. Use true when following an xref/source address for containing-symbol context; use false for a normal maxBytes-bounded window without a symbol-end cap. This does not move the start address back to the symbol start.\"\n  },\n  \"maxBytes\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum bytes in the instruction window. Valid range is 1..4096.\"\n  },\n  \"maxInstructions\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum instructions to include in disassemblyText. Valid range is 1..200.\"\n  }\n}\n");
        m6998.getJSONObject("properties").add("endVirtualAddressExclusive", l.C23286.m33517("string", "Exclusive ELF virtual end address, regardless of addressKind. Empty string adds no range bound. Continuation preserves this bound; instructions never cross it."));
        m6998.getJSONObject("properties").add("targetVersion", l.C23286.m33517("string", "Empty string starts an independent read. Copy the returned version for related calls and all cursor continuations. Metadata-preserving external changes may go undetected."));
        bin.mt.json.JSONObject m33523 = l.C23286.m33523(m6998.getJSONObject("properties"), (java.lang.String) null);
        this.f32332 = m33523;
        return m33523;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f32330;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_native_disassemble. An instruction window in disassemblyText with address, mode, boundary, and continuation metadata. Check incompleteInstructionAtEnd before interpreting trailing bytes.", l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "zip_entry locator.")).add("targetVersion", l.C23286.m33517("string", "Target version for this result. Copy unchanged for related calls and continuation in the same workspace/session. Metadata-preserving external changes may go undetected.")).add("resolvedInstructionMode", l.C23286.m33517("string", "Resolved instruction mode; copy to mt_apk_native_patch_instructions.instructionMode when editing this window.")).add("effectiveAddress", l.C23286.m33520("string", "Effective virtual address; copy to mt_apk_native_patch_instructions.address with addressKind=virtual when editing this window.")).add("mapping", l.C23286.m33523(l.C16165.m24849(), "Address mapping details. Address fields are null on miss. isLoaded means this file-backed mapping belongs to a loaded ELF range; virtual-only runtime bytes without file backing may still miss. isExecutable means that loaded mapping is executable.")).add("symbolBoundary", l.C8305.m15133(bin.mt.json.JSON.object().add("requested", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether stopAtSymbolBoundary was requested.")).add("applied", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether a non-imported sized ELF symbol end is available as an upper bound for this disassembly view.")).add("endReached", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether bytesConsumed reaches endVirtualAddressExclusive in this response.")).add("name", l.C23286.m33517("string", "Raw ELF symbol name when applied, otherwise empty string.")).add("demangledName", l.C23286.m33517("string", "Best-effort C++ demangled symbol name when applied and available, otherwise empty string.")).add("startVirtualAddress", l.C23286.m33520("string", "Symbol start virtual address, or null.")).add("endVirtualAddressExclusive", l.C23286.m33520("string", "Symbol end address, the first address after this symbol, or null.")).add("offset", l.C23286.m33520("string", "Offset from startVirtualAddress to data.effectiveAddress, or null.")), "integer", "Symbol size in bytes, or 0 when not applied.", "size", "Best-effort disassembly stop boundary. applied=true means a symbol end address is available as an upper bound for this view; maxBytes or maxInstructions may still stop the response earlier. Disassembly never crosses endVirtualAddressExclusive when applied=true. endReached=true only means this response consumed bytes up to that end address, not that a full function was disassembled.")).add("rangeBoundary", l.C8305.m15133(bin.mt.json.JSON.object().add("endVirtualAddressExclusive", l.C23286.m33520("string", "Exclusive requested ELF VA, or null.")).add("endReached", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "True only when bytesConsumed reaches the explicit end.")), "integer", "Confirmed incomplete instruction bytes at an effective boundary; otherwise zero.", "trailingByteCount", "Explicit range bound; decoding failures are not reported as trailing bytes.")).add("arch", l.C23286.m33517("string", "Architecture used for disassembly.")).add("archBits", l.C23286.m33517("integer", "ELF class/ABI bit width; ARM32 stays 32 even when decoding Thumb instructions.")).add("instructionSet", l.C23286.m33517("string", "Instruction set used for this disassembly: thumb, arm, aarch64, x86, or x86_64.")).add("instructionWidth", l.C23286.m33517("string", "Instruction encoding width category: mixed16_32 for Thumb, fixed32 for ARM/AArch64, or variable for x86.")).add("bytesRead", l.C23286.m33517("integer", "Logical byte window length exposed for this response, capped by maxBytes, the current mapping, any applied symbol boundary, and endVirtualAddressExclusive when set.")).add("bytesConsumed", l.C23286.m33517("integer", "Bytes represented by disassemblyText.")).add("incompleteInstructionAtEnd", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the window ends with leftover bytes too short for a complete instruction; they are excluded from bytesConsumed and do not imply invalid code. When true, check rangeBoundary.trailingByteCount: if positive, a fixed boundary prevents recovery with a larger maxBytes; do not automatically widen the range. Otherwise, retrying the same address with a larger maxBytes may help.")).add("disassemblyText", l.C23286.m33517("string", "Compact instruction text. Each line is \"0x<hex-address>: <hex-bytes> <assembly>\"; addresses include the 0x prefix and can be copied directly with addressKind=virtual, addresses have no leading zero padding. Lines have no indentation and use one space between columns. Machine bytes are contiguous lowercase hex in original byte order, ready to concatenate into expectedHex. The address is the effective virtual address, not the input file offset or original odd Thumb address.")), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether another contiguous window is available.", "hasMore", "Disassembly result."), l.C23286.m33518(l.C16165.m24858(false, true)), l.C23286.m33528("When data.hasMore=true, a purpose=continue action calls mt_apk_native_disassemble with complete arguments for the next window; otherwise success has no actions. ARM32 instructionMode errors may return mt_apk_native_disassemble retry actions; copy those arguments directly. Follow each action's tool and purpose. A corrupt workspace whose source APK remains accessible may return mt_apk_workspace_open to recreate it.", l.C23286.m33524(l.C3937.m8468(), "mt_apk_native_disassemble", "continue"), l.C23286.m33524(l.C3937.m8468(), "mt_apk_native_disassemble", "retry"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        this.f32330 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C8731 c8731 = this.f32329;
        l.C9069 c9069 = null;
        try {
            try {
                bin.mt.json.JSONValue jSONValue = jSONObject.get("targetVersion");
                if (jSONValue == null || !jSONValue.isString()) {
                    throw l.C12385.m20279("targetVersion must be a string.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                }
                java.lang.String asString = jSONValue.asString();
                bin.mt.json.JSONObject jSONObject2 = new bin.mt.json.JSONObject(jSONObject);
                jSONObject2.remove("targetVersion");
                l.C9069 m26619 = l.C17369.m26619(jSONObject2);
                java.lang.String str = m26619.f31210;
                l.InterfaceC14201 m15546 = c8731.m15546();
                try {
                    l.C8731.m15538();
                    java.util.concurrent.locks.ReentrantLock reentrantLock = l.C8731.f30170;
                    l.C22906.m32999(reentrantLock);
                    c8731.m15555();
                    l.C15194 m30787 = c8731.f30177.m30787(str);
                    l.C16250 c16250 = c8731.f30179;
                    l.C10906 c10906 = this.f32333;
                    java.lang.String str2 = m26619.f31213;
                    java.lang.String str3 = m26619.f31207;
                    l.C3494 c3494 = new l.C3494(this, m26619);
                    c10906.getClass();
                    bin.mt.json.JSONObject jSONObject3 = (bin.mt.json.JSONObject) l.C10906.m18488(m30787, c16250, str2, str3, asString, c3494);
                    reentrantLock.unlock();
                    l.C1611 c1611 = new l.C1611(jSONObject3);
                    m15546.close();
                    c8731.m15556(str);
                    int i = l.C16904.f57784;
                    return c1611;
                } catch (java.lang.Throwable th) {
                    try {
                        m15546.close();
                    } catch (java.lang.Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (l.C12385 e) {
                java.util.Iterator it = e.f42059.iterator();
                while (it.hasNext()) {
                    bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
                    if ("mt_apk_native_disassemble".equals(asObject.getString("tool"))) {
                        asObject.getJSONObject("arguments").put("targetVersion", jSONObject.getString("targetVersion", ""));
                    }
                }
                throw e;
            }
        } catch (java.lang.Throwable th3) {
            if (0 != 0) {
                c8731.m15556(c9069.f31210);
            }
            int i2 = l.C16904.f57784;
            throw th3;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, l.C16165.m24862(c12385, false, true), c12385.f42059);
    }
}
