package l;
/* compiled from: C75V */
/* renamed from: l.ᩴۤ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C19039 extends l.AbstractC18849 {

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f66201;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C10906 f66202;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f66203;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f66204;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C5437 f66205;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_native_patch_instructions";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Patch executable ELF instructions in an edit session using assembly source. Only loaded executable file-backed mappings are writable. The replacement keeps the original window length. Final bytes must decode; AArch64 STP/LDP operands are also compared with the source. Other instructions are not checked for source equivalence. A failure leaves the entry unchanged. These checks do not establish correct control flow, stack balance, calling conventions, or function behavior.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Patch Native Instructions";
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, l.ۚ۫֡] */
    /* JADX WARN: Type inference failed for: r1v0, types: [java.lang.Object, l.ۧۖ᩻] */
    public C19039(l.C8731 c8731) {
        ?? obj = new java.lang.Object();
        ?? obj2 = new java.lang.Object();
        this.f66201 = c8731;
        this.f66205 = obj;
        this.f66202 = obj2;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۜ */
    public final void mo9707() {
        l.C24088.m34340();
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        return l.C17369.m26620("mt_apk_native_patch_instructions");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f66203;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Non-empty edit session id returned by mt_apk_session_create. The base workspace cannot be modified.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"ZIP entry locator string such as zip_entry:lib/arm64-v8a/libexample.so. Only zip_entry: ELF entries are accepted.\"\n  },\n  \"addressKind\": {\n    \"type\": \"string\",\n    \"enum\": [\"virtual\", \"file_offset\"],\n    \"description\": \"Address kind. Use virtual for ELF virtual addresses or file_offset for ELF file offsets within the zip_entry bytes.\"\n  },\n  \"address\": {\n    \"type\": \"string\",\n    \"description\": \"Unsigned virtual address or ELF file offset string. Accepts decimal or 0x/0X hexadecimal in the non-negative signed 64-bit range 0..9223372036854775807. The mapped effective virtual address must be 4-byte aligned for AArch64/ARM or 2-byte aligned for Thumb after clearing the virtual-address T-bit; x86 has no additional alignment requirement.\"\n  },\n  \"instructionMode\": {\n    \"type\": \"string\",\n    \"enum\": [\"auto\", \"arm\", \"thumb\"],\n    \"description\": \"Instruction mode. Use exactly auto, arm, or thumb. Non-ARM ELF requires auto. ARM32 auto only infers Thumb from odd virtual addresses; otherwise retry errors may offer explicit thumb and arm calls.\"\n  },\n  \"expectedHex\": {\n    \"type\": \"string\",\n    \"description\": \"Stale-view guard bytes currently present at the patch address. Copy from mt_apk_read_bytes or mt_apk_native_disassemble for the same editSessionId and locator; do not invent it. For disassembly output, concatenate the byte columns of contiguous selected lines. Use non-empty even-length hex without spaces. This defines the equal-length patch window; runtime accepts at most 256 bytes.\"\n  },\n  \"replacementAssembly\": {\n    \"type\": \"string\",\n    \"description\": \"Assembly source text containing instructions and labels only, assembled at the effective virtual address. This is not a tool command. Assembler directives such as .arm, .bits, .hex, .fill, and .incbin are rejected before assembly; do not include wa, seek commands, patch commands, or file paths. AArch64 STP/LDP offsets must be decimal or hexadecimal integer literals (for example #48 or #0x30); expressions and symbolic offsets are unsupported. Runtime accepts 1..4096 characters.\"\n  },\n  \"paddingMode\": {\n    \"type\": \"string\",\n    \"enum\": [\"none\", \"nop\"],\n    \"description\": \"Use none to require exact assembled length, or nop to fill a shorter assembled result with architecture NOP bytes.\"\n  }\n}\n");
        this.f66203 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f66204;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_native_patch_instructions. Use nextActions for read-back or error recovery.", l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "zip_entry locator.")).add("resolvedInstructionMode", l.C23286.m33517("string", "Resolved instruction mode used for assembly and follow-up disassembly.")).add("effectiveAddress", l.C23286.m33520("string", "Effective virtual address used for mapping and assembly. Thumb virtual input clears the T-bit here.")).add("mapping", l.C23286.m33523(l.C16165.m24849(), "Address mapping details. Address fields are null on miss. isLoaded means this file-backed mapping belongs to a loaded ELF range; virtual-only runtime bytes without file backing may still miss. isExecutable means that loaded mapping is executable.")).add("arch", l.C23286.m33517("string", "Architecture passed to the assembler.")).add("archBits", l.C23286.m33517("integer", "ELF class/ABI bit width; ARM32 stays 32 even when patching Thumb instructions.")).add("instructionSet", l.C23286.m33517("string", "Instruction set used for this patch: thumb, arm, aarch64, x86, or x86_64.")).add("instructionWidth", l.C23286.m33517("string", "Instruction encoding width category: mixed16_32 for Thumb, fixed32 for ARM/AArch64, or variable for x86.")).add("patchedFileOffset", l.C23286.m33520("string", "ELF file offset inside the zip_entry bytes that was patched.")).add("afterHex", l.C23286.m33517("string", "Final bytes written after optional NOP padding, uppercase hex without spaces.")).add("disassemblyText", l.C23286.m33517("string", "Disassembly of the final written bytes, including NOP padding. Each line is 0x<virtual-address>: <hex-bytes> <assembly>.")).add("paddingMode", l.C23286.m33517("string", "Padding mode used for this patch: none or nop.")), "integer", "Number of NOP padding bytes appended after the assembled instructions.", "nopBytesInserted", "Native instruction patch result."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("instructionMode", l.C23286.m33516(l.C16165.m24846())).add("guard", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("patchedFileOffset", l.C23286.m33520("string", "Patch file offset within the SO, or null.")).add("expectedHex", l.C23286.m33520("string", "Expected uppercase hex, or null.")).add("actualHex", l.C23286.m33520("string", "Current uppercase hex, or null.")), "Expected-byte mismatch; reread before deciding whether to write."))).add(org.simpleframework.xml.strategy.Name.LENGTH, l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("expectedBytes", l.C23286.m33520("integer", "Patch window size in bytes, or null.")).add("assembledBytes", l.C23286.m33520("integer", "Assembled size in bytes before padding, or null.")).add("paddingMode", l.C23286.m33520("string", "Requested padding mode, or null.")).add("remainingBytes", l.C23286.m33520("integer", "Bytes left to fill when NOP padding is unavailable, or null.")).add("instructionSet", l.C23286.m33520("string", "Instruction set used for padding, or null.")).add("instructionWidth", l.C23286.m33520("string", "Instruction width category used for padding, or null.")), "Required window and assembled lengths."))).add("assembly", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("arch", l.C23286.m33520("string", "Assembler architecture, or null.")).add("bits", l.C23286.m33520("integer", "Assembler bit width, or null.")).add("message", l.C23286.m33520("string", "Assembly or final-byte validation failure detail, or null.")), "Assembly or final-byte validation failure."))), "Patch failure evidence. Null when no applicable diagnostic exists.")), l.C23286.m33528("Successful native instruction patch returns disassemble and read_bytes verification actions. ARM32 instructionMode errors may return native patch retry actions; stale expectedHex errors may return read_bytes recovery. A corrupt workspace whose source APK remains accessible may return mt_apk_workspace_open to recreate it.", l.C23286.m33524(l.C3937.m8468(), "mt_apk_native_disassemble", "inspect"), l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "inspect"), l.C23286.m33524(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id.")).add("editSessionId", l.C23286.m33517("string", "Non-empty edit session id returned by mt_apk_session_create.")).add("locator", l.C23286.m33517("string", "ZIP entry locator for the native ELF.")).add("addressKind", l.C23286.m33529("Address kind: virtual or file_offset.", "virtual", "file_offset")).add("address", l.C23286.m33517("string", "Unsigned target address string copied from the failed request. The effective address must be 4-byte aligned for AArch64/ARM or 2-byte aligned for Thumb after clearing the virtual-address T-bit.")).add("instructionMode", l.C23286.m33529("Instruction mode: auto, arm, or thumb.", "auto", "arm", "thumb")).add("expectedHex", l.C23286.m33517("string", "Stale-view guard bytes for the patch window. Copy from mt_apk_read_bytes or mt_apk_native_disassemble for the same editSessionId and locator; do not invent it or use replacement bytes.")).add("replacementAssembly", l.C23286.m33517("string", "Assembly source text containing instructions and labels only, not a tool command. Assembler directives such as .arm, .bits, .hex, .fill, and .incbin are rejected before assembly.")).add("paddingMode", l.C23286.m33529("Padding mode: none or nop.", "none", "nop")), "Arguments for mt_apk_native_patch_instructions."), "mt_apk_native_patch_instructions", "retry"), l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "retry"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        this.f66204 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C8731 c8731 = this.f66201;
        l.C1168 c1168 = null;
        try {
            l.C24088.m34340();
            l.C1168 m26621 = l.C17369.m26621(jSONObject);
            java.lang.String str = m26621.f4381;
            l.InterfaceC14201 m15546 = c8731.m15546();
            l.C8731.m15538();
            java.util.concurrent.locks.ReentrantLock reentrantLock = l.C8731.f30170;
            l.C22906.m32999(reentrantLock);
            try {
                c8731.m15555();
                l.C15194 m30787 = c8731.f30177.m30787(str);
                l.C16250 c16250 = c8731.f30179;
                l.C10906 c10906 = this.f66202;
                java.lang.String str2 = m26621.f4384;
                java.lang.String str3 = m26621.f4379;
                l.C22357 c22357 = new l.C22357(this, m30787, c16250, m26621);
                c10906.getClass();
                bin.mt.json.JSONObject jSONObject2 = (bin.mt.json.JSONObject) l.C10906.m18489(m30787, c16250, str2, str3, c22357, (l.C16313) null);
                reentrantLock.unlock();
                int i = l.C16904.f57784;
                l.C1611 c1611 = new l.C1611(jSONObject2);
                m15546.close();
                c8731.m15556(str);
                return c1611;
            } catch (java.lang.Throwable th) {
                reentrantLock.unlock();
                throw th;
            }
        } catch (java.lang.Throwable th2) {
            if (0 != 0) {
                c8731.m15556(c1168.f4381);
            }
            int i2 = l.C16904.f57784;
            throw th2;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONValue jSONValue;
        bin.mt.json.JSONValue add;
        boolean m31626 = l.C21681.m31626(c12385);
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        if (!m31626 && jSONObject.get("patchedFileOffset") == null && jSONObject.get("expectedBytes") == null && jSONObject.get("assembledBytes") == null && jSONObject.get("remainingBytes") == null && jSONObject.get("arch") == null && jSONObject.get("message") == null) {
            add = bin.mt.json.JSON.NULL;
        } else {
            bin.mt.json.JSONObject add2 = bin.mt.json.JSON.object().add("patchedFileOffset", l.C16165.m24842(jSONObject, "patchedFileOffset")).add("expectedHex", l.C16165.m24842(jSONObject, "expectedHex")).add("actualHex", l.C16165.m24842(jSONObject, "actualHex"));
            bin.mt.json.JSONObject add3 = bin.mt.json.JSON.object().add("expectedBytes", l.C16165.m24861(jSONObject, "expectedBytes")).add("assembledBytes", l.C16165.m24861(jSONObject, "assembledBytes")).add("paddingMode", l.C16165.m24842(jSONObject, "paddingMode")).add("remainingBytes", l.C16165.m24861(jSONObject, "remainingBytes")).add("instructionSet", l.C16165.m24842(jSONObject, "instructionSet")).add("instructionWidth", l.C16165.m24842(jSONObject, "instructionWidth"));
            bin.mt.json.JSONObject add4 = bin.mt.json.JSON.object().add("arch", l.C16165.m24842(jSONObject, "arch")).add("bits", l.C16165.m24861(jSONObject, "bits")).add("message", l.C16165.m24842(jSONObject, "message"));
            bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
            if (l.C21681.m31626(c12385)) {
                jSONValue = bin.mt.json.JSON.object().add("reason", jSONObject.getString("reason")).add("message", jSONObject.getString("addressModeHint"));
            } else {
                jSONValue = bin.mt.json.JSON.NULL;
            }
            add = object.add("instructionMode", jSONValue).add("guard", l.C16165.m24860(add2)).add(org.simpleframework.xml.strategy.Name.LENGTH, l.C16165.m24860(add3)).add("assembly", l.C16165.m24860(add4));
        }
        boolean m316262 = l.C21681.m31626(c12385);
        bin.mt.json.JSONArray jSONArray = c12385.f42059;
        if (!m316262) {
            jSONArray = l.C16165.m24853(jSONArray);
            if (jSONArray.size() <= 0) {
                if (!"PATCH_EXPECTED_MISMATCH".equals(c12385.f42061)) {
                    jSONArray = bin.mt.json.JSON.array();
                } else {
                    java.lang.String m24847 = l.C16165.m24847(jSONObject, "workspaceId");
                    java.lang.String m248472 = l.C16165.m24847(jSONObject, "editSessionId");
                    java.lang.String m248473 = l.C16165.m24847(jSONObject, "locator");
                    bin.mt.json.JSONValue jSONValue2 = jSONObject.get("byteOffset");
                    int i = -1;
                    if (jSONValue2 != null && jSONValue2.isNumber()) {
                        try {
                            i = jSONValue2.asInt();
                        } catch (java.lang.RuntimeException unused) {
                        }
                    }
                    java.lang.String m248474 = l.C16165.m24847(jSONObject, "expectedHex");
                    if (m24847.isEmpty() || m248472.isEmpty() || m248473.isEmpty() || i < 0 || m248474.length() < 2) {
                        jSONArray = bin.mt.json.JSON.array();
                    } else {
                        jSONArray = bin.mt.json.JSON.array().add(l.C14647.m23066("mt_apk_read_bytes", "retry", "Read current bytes, then reassess the intended patch before choosing new expectedHex. Do not automatically retry the write.", l.C4963.m10062("targetVersion", "", "workspaceId", m24847).add("editSessionId", m248472).add("locator", m248473).add("byteOffset", i).add("maxBytes", java.lang.Math.max(1, m248474.length() / 2))));
                    }
                }
            }
        }
        return l.C2329.m5279(c12385, add, jSONArray);
    }
}
