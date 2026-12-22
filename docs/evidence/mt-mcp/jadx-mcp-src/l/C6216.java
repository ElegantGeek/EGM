package l;
/* compiled from: Z76Q */
/* renamed from: l.ۛܰ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C6216 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f21845;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final boolean f21846;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f21847;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f21848;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_patch_bytes";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Patch APK Bytes";
    }

    public C6216(l.C8731 c8731, boolean z) {
        this.f21847 = c8731;
        this.f21846 = z;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩵ */
    public final l.AbstractC18849 mo10871() {
        return new l.C6216(this.f21847, false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۜ */
    public final void mo9707() {
        l.C24088.m34340();
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return l.C19789.m29543(new java.lang.StringBuilder("Apply equal-length byte patches to an existing ordinary APK entry, primarily for SO editing. Every expectedHex must match and have the same byte count as replacementHex. File length and subsequent byte offsets remain unchanged."), this.f21846 ? " For executable instructions prefer mt_apk_native_patch_instructions." : "", " DEX, resources.arsc, AXML and directories are rejected.");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f21848;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Non-empty edit session id returned by mt_apk_session_create. The base workspace cannot be modified.\"\n  },\n  \"targetVersion\": {\n    \"type\": \"string\",\n    \"description\": \"Copy the current opaque targetVersion from mt_apk_stat or a read tool.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"ZIP entry locator string such as zip_entry:lib/arm64-v8a/libexample.so. Only zip_entry: is accepted.\"\n  },\n  \"patches\": {\n    \"type\": \"array\",\n    \"description\": \"Atomic byte replacements for this one locator. Runtime requires 1..200 items, no overlapping byte ranges, max 4096 bytes per item and 65536 total bytes.\",\n    \"items\": {\n      \"type\": \"object\",\n      \"additionalProperties\": false,\n      \"properties\": {\n        \"byteOffset\": {\n          \"type\": \"integer\",\n          \"description\": \"0-based byte offset inside the ZIP entry. Runtime accepts 0..2147483647.\"\n        },\n        \"expectedHex\": {\n          \"type\": \"string\",\n          \"description\": \"Current bytes expected at byteOffset, as non-empty even-length hex without spaces. Case-insensitive input.\"\n        },\n        \"replacementHex\": {\n          \"type\": \"string\",\n          \"description\": \"Replacement bytes, as non-empty even-length hex without spaces. It must have the same byte count as expectedHex.%s\"\n        }\n      },\n      \"required\": [\n        \"byteOffset\",\n        \"expectedHex\",\n        \"replacementHex\"\n      ]\n    }\n  }\n}\n".replace("%s", this.f21846 ? " For executable ELF instructions, prefer mt_apk_native_patch_instructions instead of hand-encoding machine instructions here." : ""));
        this.f21848 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONObject add = l.C3075.m6669(jSONObject, "actualHex", l.C3075.m6669(jSONObject, "expectedHex", l.C3075.m6669(jSONObject, "reason", l.C3075.m6669(jSONObject, "entryName", object, "entryName"), "reason").add("byteOffset", l.C17707.m27043(jSONObject.get("byteOffset"))).add("endByteOffset", l.C17707.m27043(jSONObject.get("endByteOffset"))).add("entrySize", l.C17707.m27043(jSONObject.get("entrySize"))), "expectedHex"), "actualHex").add("firstRange", l.C17707.m27042(jSONObject.getJSONObject("firstRange"))).add("secondRange", l.C17707.m27042(jSONObject.getJSONObject("secondRange")));
        bin.mt.json.JSONArray jSONArray = c12385.f42059;
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = jSONArray.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            java.lang.String string = asObject.getString("tool", null);
            if ("mt_apk_read_bytes".equals(string) || "mt_apk_workspace_open".equals(string)) {
                array.add(new bin.mt.json.JSONObject(asObject));
            }
        }
        return l.C2329.m5279(c12385, add, array);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f21845;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_patch_bytes. data summarizes the patched ZIP entry and nextActions contains a mt_apk_read_bytes read-back action for the window starting at the first patched offset. A corrupt workspace whose source APK remains accessible may return an mt_apk_workspace_open retry action.", l.C23286.m33523(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Normalized patched zip_entry locator.")).add("size", l.C23286.m33520("integer", "Byte size after the equal-length patch.")).add("targetVersion", l.C23286.m33517("string", "Opaque target version after patching.")).add("changed", l.C23286.m33520(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether any patch changed its expected bytes.")).add("warnings", l.C23286.m33519("Write warnings; empty when none.")), "Byte patch result."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("entryName", l.C23286.m33520("string", "Rejected ZIP entry name, or null.")).add("reason", l.C23286.m33520("string", "Unsupported-entry reason token such as resources_arsc, dex_entry, axml_entry, directory, or not_raw_zip_entry, or null for non-unsupported errors. not_raw_zip_entry means the current entry view is not raw ZIP bytes.")).add("byteOffset", l.C23286.m33520("integer", "Rejected byte offset, or null.")).add("endByteOffset", l.C23286.m33520("integer", "Exclusive rejected end offset, or null.")).add("entrySize", l.C23286.m33520("integer", "Entry size for range errors, or null.")).add("expectedHex", l.C23286.m33520("string", "Expected uppercase hex for a mismatch, or null.")).add("actualHex", l.C23286.m33520("string", "Actual uppercase hex read at byteOffset for a mismatch, or null.")).add("firstRange", l.C23286.m33516(l.C17707.m27040())).add("secondRange", l.C23286.m33516(l.C17707.m27040())), "patch_bytes diagnostics.")), l.C23286.m33528("Successful patch_bytes returns a read_bytes verification action starting at the first patched offset; mismatch errors may also return read_bytes for the actual window. A corrupt workspace whose source APK remains accessible may return mt_apk_workspace_open to recreate it.", l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "inspect"), l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "retry"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        this.f21845 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C8731 c8731 = this.f21847;
        try {
            l.C24088.m34340();
            l.C4336 m19307 = l.C11603.m19307(jSONObject);
            l.InterfaceC14201 m15546 = c8731.m15546();
            l.C1611 c1611 = (l.C1611) c8731.m15551(m19307.f15615, new l.C16829(4, m19307, jSONObject));
            m15546.close();
            return c1611;
        } finally {
            int i = l.C16904.f57784;
        }
    }
}
