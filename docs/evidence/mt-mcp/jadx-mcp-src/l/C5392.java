package l;
/* compiled from: J75M */
/* renamed from: l.ۚۤ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C5392 extends l.AbstractC18849 {

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f19029;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C10906 f19030;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f19031;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f19032;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C5437 f19033;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_native_patch_string";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Patch one UTF-8 string in an ELF shared object using a non-empty editSessionId. expectedText guards against stale content. Choose paddingMode for equal-length, NUL-terminated, or space-padded text; growth can only consume existing padding. The complete patch window is limited to 4096 UTF-8 bytes. This tool does not resize entries, update length fields, rewrite pointers, or relocate references. Use mt_apk_patch_bytes for raw bytes or embedded NUL. Success returns beforeHex/afterHex and an mt_apk_read_bytes action to inspect the patched window.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Patch Native UTF-8 String";
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, l.ۚ۫֡] */
    /* JADX WARN: Type inference failed for: r1v0, types: [java.lang.Object, l.ۧۖ᩻] */
    public C5392(l.C8731 c8731) {
        ?? obj = new java.lang.Object();
        ?? obj2 = new java.lang.Object();
        this.f19029 = c8731;
        this.f19033 = obj;
        this.f19030 = obj2;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۜ */
    public final void mo9707() {
        l.C24088.m34340();
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        return l.C17369.m26620("mt_apk_native_patch_string");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f19031;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Non-empty edit session id returned by mt_apk_session_create. The base workspace cannot be modified.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"ZIP entry locator string such as zip_entry:lib/arm64-v8a/libexample.so. Only zip_entry: ELF entries are accepted.\"\n  },\n  \"addressKind\": {\n    \"type\": \"string\",\n    \"enum\": [\"virtual\", \"file_offset\"],\n    \"description\": \"Address kind. virtual maps an ELF virtual address to file-backed bytes. file_offset uses an ELF file offset within the SO zip_entry bytes; it is not an APK container offset and does not require a loaded mapping.\"\n  },\n  \"address\": {\n    \"type\": \"string\",\n    \"description\": \"Unsigned virtual address or SO file offset string. Accepts decimal or 0x/0X hexadecimal in the non-negative signed 64-bit range 0..9223372036854775807.\"\n  },\n  \"expectedText\": {\n    \"type\": \"string\",\n    \"description\": \"Exact current UTF-8 text at the patch address for the intended replacement. Verify the bytes with mt_apk_read_bytes using the same workspace, edit session, and locator. Pass the SO file offset as a decimal integer in byteOffset. For a virtual address, get the file offset from mt_apk_native_map_address. Search snippets may be escaped or truncated. The text must be non-empty, encode as valid UTF-8, and contain no NUL. See paddingMode for the patch window and byte limit.\"\n  },\n  \"replacementText\": {\n    \"type\": \"string\",\n    \"description\": \"Replacement UTF-8 text. Empty string is allowed for null_pad or space_pad; none still requires equal UTF-8 byte length. Must be valid for strict UTF-8 encoding and contain no NUL. See paddingMode for the patch window and byte limit.\"\n  },\n  \"paddingMode\": {\n    \"type\": \"string\",\n    \"enum\": [\"none\", \"null_pad\", \"space_pad\"],\n    \"description\": \"All lengths below are UTF-8 byte lengths. none requires equal lengths and patches exactly expectedText bytes. null_pad is for NUL-terminated C strings: the window is max(expectedText bytes, replacementText bytes)+1, and growth requires existing zero padding plus a final NUL. space_pad is for fixed-width visible strings: the window is max(expectedText bytes, replacementText bytes), and growth requires existing ASCII spaces. Both padded modes verify the padding they consume. The complete window limit is 4096 UTF-8 bytes; null_pad includes its final NUL, so its longest text is 4095 UTF-8 bytes.\"\n  }\n}\n");
        this.f19031 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f19032;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_native_patch_string. String patch result. beforeHex and afterHex cover the full byte window including padding or a final NUL. Use nextActions to verify the result.", l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "zip_entry locator.")).add("effectiveAddress", l.C23286.m33520("string", "Mapped virtual address used for context, or null when file_offset input is not mapped.")).add("mapping", l.C23286.m33523(l.C16165.m24849(), "Address mapping details. Address fields are null on miss. isLoaded means this file-backed mapping belongs to a loaded ELF range; virtual-only runtime bytes without file backing may still miss. isExecutable means that loaded mapping is executable.")).add("patchedFileOffset", l.C23286.m33520("string", "Patched SO file offset inside the zip_entry bytes as lowercase 0x hex. Use nextActions[].arguments.byteOffset for decimal mt_apk_read_bytes input.")).add("expectedTextByteCount", l.C23286.m33517("integer", "UTF-8 byte count of expectedText.")).add("replacementTextByteCount", l.C23286.m33517("integer", "UTF-8 byte count of replacementText.")).add("extraPaddingBytesConsumed", l.C23286.m33517("integer", "Extra padding bytes consumed after expectedText when replacementText is longer; 0 when equal or shorter.")).add("terminatorPreserved", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "true only for successful null_pad patches; false for none and space_pad.")).add("bytesPatched", l.C23286.m33517("integer", "Complete patch window byte count, not actual changed byte count.")).add("beforeHex", l.C23286.m33517("string", "Complete bytes verified before writing, uppercase hex. Includes padding or final NUL when applicable.")), "string", "Complete bytes written, uppercase hex. Includes padding or final NUL when applicable.", "afterHex", "Native UTF-8 string patch result."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id, or empty string when unavailable.")).add("editSessionId", l.C23286.m33517("string", "Edit session id, or empty string when unavailable.")).add("locator", l.C23286.m33517("string", "zip_entry locator, or empty string when unavailable.")).add("addressKind", l.C23286.m33517("string", "Requested address kind, or empty string when unavailable.")).add("address", l.C23286.m33517("string", "Parsed input address as lowercase 0x hex, or empty string when unavailable.")).add("patchedFileOffset", l.C23286.m33520("string", "Patched SO file offset as lowercase 0x hex, or null.")).add("paddingMode", l.C23286.m33520("string", "Requested padding mode, or null.")).add("expectedText", l.C23286.m33520("string", "Expected UTF-8 text stale guard, or null.")).add("actualText", l.C23286.m33520("string", "Best-effort readable actual text prefix, or null. The exact bytes are in actualHex.")).add("expectedHex", l.C23286.m33520("string", "Expected full patch window bytes as uppercase hex, or null.")).add("actualHex", l.C23286.m33520("string", "Actual current bytes as uppercase hex, or null.")).add("expectedTextByteCount", l.C23286.m33520("integer", "UTF-8 byte count of expectedText, or null.")).add("replacementTextByteCount", l.C23286.m33520("integer", "UTF-8 byte count of replacementText, or null.")).add("requiredPaddingBytes", l.C23286.m33520("integer", "Padding bytes checked after expectedText, or null.")).add("actualPaddingHex", l.C23286.m33520("string", "Actual padding/terminator bytes as uppercase hex, or null.")).add("terminatorRequired", l.C23286.m33520(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether null_pad required a final NUL terminator, or null.")).add("bytesPatched", l.C23286.m33520("integer", "Complete patch window byte count, or null.")).add("limitBytes", l.C23286.m33520("integer", "Maximum supported patch window bytes, or null.")).add("endByteOffset", l.C23286.m33520("string", "Exclusive end SO file offset as lowercase 0x hex, or null.")).add("entrySize", l.C23286.m33520("integer", "SO entry size in bytes, or null.")), "native_patch_string diagnostics. diagnostics is null for unrelated argument errors. actualText is only a readable best-effort prefix; use actualHex as the exact stale-guard fact.")), l.C23286.m33528("Successful native string patch returns one read_bytes verification action. Stale expectedText or padding errors use a 4096-byte recovery window only for null_pad; space_pad and none stay within the exact observed window because their slot boundary is not self-describing. A corrupt workspace whose source APK remains accessible may return mt_apk_workspace_open to recreate it.", l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "inspect"), l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "retry"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        this.f19032 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C8731 c8731 = this.f19029;
        l.C7633 c7633 = null;
        try {
            l.C24088.m34340();
            final l.C7633 m26615 = l.C17369.m26615(jSONObject);
            java.lang.String str = m26615.f26279;
            l.InterfaceC14201 m15546 = c8731.m15546();
            l.C8731.m15538();
            java.util.concurrent.locks.ReentrantLock reentrantLock = l.C8731.f30170;
            l.C22906.m32999(reentrantLock);
            try {
                c8731.m15555();
                final l.C15194 m30787 = c8731.f30177.m30787(str);
                final l.C16250 c16250 = c8731.f30179;
                l.C10906 c10906 = this.f19030;
                java.lang.String str2 = m26615.f26285;
                java.lang.String str3 = m26615.f26281;
                l.InterfaceC8034 interfaceC8034 = new l.InterfaceC8034() { // from class: l.᩺ۤ᩻
                    /* JADX WARN: Code restructure failed: missing block: B:87:0x0267, code lost:
                        if ((r14 + r6) <= r1) goto L57;
                     */
                    @Override // l.InterfaceC8034
                    /* renamed from: ᩳ */
                    /*
                        Code decompiled incorrectly, please refer to instructions dump.
                        To view partially-correct add '--show-bad-code' argument
                    */
                    public final java.lang.Object mo2537(l.C16651 r52) {
                        /*
                            Method dump skipped, instructions count: 1226
                            To view this dump add '--comments-level debug' option
                        */
                        throw new UnsupportedOperationException("Method not decompiled: l.C23349.mo2537(l.ܽۖ᩻):java.lang.Object");
                    }
                };
                c10906.getClass();
                bin.mt.json.JSONObject jSONObject2 = (bin.mt.json.JSONObject) l.C10906.m18489(m30787, c16250, str2, str3, interfaceC8034, (l.C16313) null);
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
                c8731.m15556(c7633.f26279);
            }
            int i2 = l.C16904.f57784;
            throw th2;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONValue add;
        java.lang.String str = c12385.f42061;
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        if (!"PATCH_EXPECTED_MISMATCH".equals(str) && !"NATIVE_STRING_LENGTH_MISMATCH".equals(str) && !"NATIVE_STRING_PADDING_MISMATCH".equals(str) && !"NATIVE_STRING_TOO_LARGE".equals(str) && !"NATIVE_STRING_RANGE_OUT_OF_ENTRY".equals(str)) {
            add = bin.mt.json.JSON.NULL;
        } else {
            bin.mt.json.JSONObject add2 = bin.mt.json.JSON.object().add("workspaceId", l.C16165.m24847(jSONObject, "workspaceId")).add("editSessionId", l.C16165.m24847(jSONObject, "editSessionId")).add("locator", l.C16165.m24847(jSONObject, "locator")).add("addressKind", l.C16165.m24847(jSONObject, "addressKind")).add("address", l.C16165.m24847(jSONObject, "address")).add("patchedFileOffset", l.C16165.m24842(jSONObject, "patchedFileOffset")).add("paddingMode", l.C16165.m24842(jSONObject, "paddingMode")).add("expectedText", l.C16165.m24842(jSONObject, "expectedText")).add("actualText", l.C16165.m24842(jSONObject, "actualText")).add("expectedHex", l.C16165.m24842(jSONObject, "expectedHex")).add("actualHex", l.C16165.m24842(jSONObject, "actualHex")).add("expectedTextByteCount", l.C16165.m24861(jSONObject, "expectedTextByteCount")).add("replacementTextByteCount", l.C16165.m24861(jSONObject, "replacementTextByteCount")).add("requiredPaddingBytes", l.C16165.m24861(jSONObject, "requiredPaddingBytes")).add("actualPaddingHex", l.C16165.m24842(jSONObject, "actualPaddingHex"));
            bin.mt.json.JSONValue jSONValue = jSONObject.get("terminatorRequired");
            if (jSONValue == null || !jSONValue.isBoolean()) {
                jSONValue = bin.mt.json.JSON.NULL;
            }
            add = add2.add("terminatorRequired", jSONValue).add("bytesPatched", l.C16165.m24861(jSONObject, "bytesPatched")).add("limitBytes", l.C16165.m24861(jSONObject, "limitBytes")).add("endByteOffset", l.C16165.m24842(jSONObject, "endByteOffset")).add("entrySize", l.C16165.m24861(jSONObject, "entrySize"));
        }
        bin.mt.json.JSONArray m24853 = l.C16165.m24853(c12385.f42059);
        if (m24853.size() <= 0) {
            if (!"PATCH_EXPECTED_MISMATCH".equals(str) && !"NATIVE_STRING_PADDING_MISMATCH".equals(str)) {
                m24853 = bin.mt.json.JSON.array();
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
                java.lang.String m248474 = l.C16165.m24847(jSONObject, "paddingMode");
                java.lang.String m248475 = l.C16165.m24847(jSONObject, "actualHex");
                if (m24847.isEmpty() || m248472.isEmpty() || m248473.isEmpty() || i < 0 || m248475.length() < 2 || (m248475.length() & 1) != 0) {
                    m24853 = bin.mt.json.JSON.array();
                } else {
                    boolean equals = "null_pad".equals(m248474);
                    m24853 = bin.mt.json.JSON.array().add(l.C14647.m23066("mt_apk_read_bytes", "retry", equals ? "Read up to the native string patch limit and stop at the first NUL, then retry mt_apk_native_patch_string with the bytes before that terminator as refreshed expectedText." : "Read the exact observed patch window, then retry mt_apk_native_patch_string only with refreshed expectedText derived from these bytes; do not include later bytes unless the fixed slot boundary is known independently.", l.C4963.m10062("targetVersion", "", "workspaceId", m24847).add("editSessionId", m248472).add("locator", m248473).add("byteOffset", i).add("maxBytes", equals ? 4096 : m248475.length() / 2)));
                }
            }
        }
        return l.C2329.m5279(c12385, add, m24853);
    }
}
