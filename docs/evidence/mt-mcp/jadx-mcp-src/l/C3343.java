package l;
/* compiled from: 779S */
/* renamed from: l.ۗܰ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C3343 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C16271 f11826;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f11827;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f11828;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_read_bytes";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Use this when you need raw bytes from a known zip_entry locator, whether the entry is text or binary, in the base workspace or an edit session. It returns uppercase hex bytes in data.hex. It accepts only zip_entry: locator strings; AXML and resources.arsc bytes include edits from the selected session. DEX entry bytes remain those of the base APK; Smali edits and class deletions are applied when building. To verify changed DEX bytes, build and open the output APK first. Do not use this for dex smali text, resource table values, virtual addresses, or ELF section addresses. Continue byte pages via nextActions.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Read APK Bytes";
    }

    public C3343(l.C16271 c16271) {
        this.f11826 = c16271;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        l.C12132 c12132 = new l.C12132();
        c12132.m19970("byteOffset", 0L, 9007199254740991L);
        c12132.m19970("maxBytes", 1L, 65536L);
        return c12132;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f11828;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass the id returned by mt_apk_session_create to keep reading in the edited session context; pass an empty string to read the base workspace.\"\n  },\n  \"targetVersion\": {\n    \"type\": \"string\",\n    \"description\": \"Empty for an initial read; copy the returned opaque version for subsequent pages. Changes may go undetected when external metadata is unchanged.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"ZIP entry locator string such as zip_entry:classes.dex. The zip_entry: prefix is required.\"\n  },\n  \"byteOffset\": {\n    \"type\": \"integer\",\n    \"description\": \"Zero-based offset in uncompressed entry bytes; pass 0 initially. Offset plus maxBytes must not exceed 9007199254740991.\"\n  },\n  \"maxBytes\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum bytes to return on this page. Pass 256 by default; maximum 65536.\"\n  }\n}\n");
        this.f11828 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, bin.mt.json.JSON.object().add("failures", l.C4806.m9750(c12385.f42057.getJSONArray("failures"))), c12385.f42059);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f11827;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_read_bytes. data.hex contains uppercase raw ZIP entry bytes with byteOffset metadata for a zip_entry locator; reuse the request workspace/session for follow-up reads; nextActions carries continuation or retry calls.", l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Normalized zip_entry locator.")).add("hex", l.C23286.m33517("string", "Uppercase hex without separators; empty at EOF.")).add("byteOffset", l.C23286.m33517("integer", "Zero-based inclusive start byte offset.")).add("nextByteOffset", l.C23286.m33517("integer", "Exclusive end byte offset, including at EOF.")).add("size", l.C23286.m33520("integer", "Uncompressed byte size; null when unknown. DEX bytes retain the base APK view until the built APK is opened.")).add("hasMore", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "More bytes; use the continue action.")), "string", "Opaque target version, shared with ordinary text operations.", "targetVersion", "Byte page."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("failures", l.C4963.m10062("type", "array", "description", "Temporary AXML encode failures when a saved AXML overlay cannot be synthesized as bytes.").add("items", l.C13213.m21354(bin.mt.json.JSON.object().add("locator", l.C23286.m33520("string", "Failure text locator.")).add("className", l.C23286.m33520("string", "Dex class descriptor, or null for entry failures.")).add("errorCode", l.C23286.m33520("string", "Failure code.")).add("message", l.C23286.m33520("string", "Compiler or encoder message.")).add("line", l.C23286.m33520("integer", "0-based line in the failed text, or null.")), "integer", "0-based column in the failed text, or null.", "column", "One temporary entry synthesize failure."))), "mt_apk_read_bytes recovery diagnostics.")), l.C24173.m34457(l.C3937.m8483(), "mt_apk_read_bytes"));
        this.f11827 = m33526;
        return m33526;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v0, types: [java.lang.Object, l.ܶۧ᩻] */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        try {
            return this.f11826.m25192(l.C11603.m19322(jSONObject), (l.C15468) new java.lang.Object(), jSONObject.getString("targetVersion", null), "");
        } finally {
            int i = l.C16904.f57784;
        }
    }
}
