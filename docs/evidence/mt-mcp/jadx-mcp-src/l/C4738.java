package l;
/* compiled from: E77V */
/* renamed from: l.ۙ۫᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C4738 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f16701;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f16702;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f16703;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_edit_text";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Edit existing dex_class, dex_method, axml, or ordinary text zip_entry content in an APK edit session. First call mt_apk_read_text for the exact locator and copy data.targetVersion. Edits apply atomically; matching or compilation failures leave the session unchanged. Ordinary ZIP text and its encoded result must each fit within 10485760 bytes (10 MiB). Use mt_apk_delete for whole-target deletion and mt_apk_resource_edit for resources.arsc.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Edit APK Text";
    }

    public C4738(l.C8731 c8731) {
        this.f16701 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final void mo9707() {
        l.C24088.m34340();
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f16703;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Non-empty edit session id returned by mt_apk_session_create.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"Exact locator from mt_apk_read_text: dex_class:Lcom/example/Foo;, dex_method:Lcom/example/Foo;->bar()V, axml:res/layout/main.xml, or zip_entry:assets/config.txt.\"\n  },\n  \"encoding\": {\n    \"type\": \"string\",\n    \"description\": \"Copy encoding from read_text. Ordinary entries preserve exact newlines and BOM; virtual text uses utf-8.\"\n  },\n  \"targetVersion\": {\n    \"type\": \"string\",\n    \"description\": \"Copy the opaque targetVersion from stat or read for the same workspace, session and locator. Changing a class may also expire its member versions.\"\n  },\n  \"edits\": {\n    \"type\": \"array\",\n    \"description\": \"At least one edit against the same original target text; matched ranges cannot overlap. write_target must be the only item. Send mode, matchText, and writeText inside each item, not at the top level.\",\n    \"items\": {\n      \"type\": \"object\",\n      \"additionalProperties\": false,\n      \"properties\": {\n        \"mode\": {\n          \"type\": \"string\",\n          \"enum\": [\n            \"write_target\",\n            \"replace_match\",\n            \"insert_before_match\",\n            \"insert_after_match\"\n          ],\n          \"description\": \"write_target replaces the whole existing target (one method block for dex_method). replace_match replaces the match; insert_before_match and insert_after_match insert before or after it. Supply literal text, not a unified diff or @@ headers.\"\n        },\n        \"matchText\": {\n          \"type\": \"string\",\n          \"description\": \"Empty for write_target; otherwise non-empty text occurring exactly once in the original target text. Copy matched line breaks exactly: ordinary ZIP text may use LF, CRLF or CR; Smali and AXML use LF.\"\n        },\n        \"writeText\": {\n          \"type\": \"string\",\n          \"description\": \"For write_target: one complete Smali class or .method ... .end method block matching the locator, complete XML source for AXML, or full text (possibly empty) for zip_entry. For replace_match, empty text deletes the match; insertion requires non-empty text. No newline is added automatically. For a separate line, use the original newline style for ordinary ZIP text and LF for Smali or AXML. Ordinary ZIP text preserves the supplied newlines and selected encoding/BOM.\"\n        }\n      },\n      \"required\": [\n        \"mode\",\n        \"matchText\",\n        \"writeText\"\n      ]\n    }\n  }\n}\n");
        this.f16703 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, l.C14647.m23057(c12385), l.C14647.m23060(c12385));
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f16702;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_edit_text.", l.C14647.m23069(false), l.C23286.m33518(l.C14647.m23061()), l.C14647.m23064());
        this.f16702 = m33526;
        return m33526;
    }

    /* JADX WARN: Finally extract failed */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        try {
            l.C24088.m34340();
            l.C20138 m19283 = l.C11603.m19283(jSONObject);
            l.C8731 c8731 = this.f16701;
            java.lang.Object obj = new java.lang.Object();
            c8731.getClass();
            int i = l.C16904.f57784;
            return new l.C1611(l.C14647.m23068((l.C18172) c8731.m15553(new l.C23928(c8731, m19283, obj)), false));
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }
}
