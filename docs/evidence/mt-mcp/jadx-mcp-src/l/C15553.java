package l;
/* compiled from: H79G */
/* renamed from: l.ܶܰ᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C15553 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C16271 f52893;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f52894;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f52895;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_read_text";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Read ordinary ZIP text, decoded AXML or Smali from an exact APK locator. For class or method logic, prefer mt_apk_dex_read_pseudocode; use this tool for exact instructions, editing or field inspection. Ordinary ZIP text preserves original newlines; AXML and Smali are LF-normalized. dex_field is read-only. First call: encoding=\"\", targetVersion=\"\", startLine=0, startColumn=0, limit=500, maxChars=49152. Continue with this tool using nextActions. Use mt_apk_resource_read for resource table values and mt_apk_read_bytes for raw entry bytes.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Read APK Text";
    }

    public C15553(l.C16271 c16271) {
        this.f52893 = c16271;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        l.C12132 c12132 = new l.C12132();
        c12132.m19970("limit", 1L, 2000L);
        c12132.m19970("maxChars", 2L, 131072L);
        c12132.m19970("startLine", 0L, 2147483647L);
        c12132.m19970("startColumn", 0L, 2147483647L);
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
        bin.mt.json.JSONObject jSONObject = this.f52895;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass the id returned by mt_apk_session_create to read the edited session; pass an empty string to read the base workspace.\"\n  },\n  \"targetVersion\": {\n    \"type\": \"string\",\n    \"description\": \"Empty for an initial read; copy the returned opaque version for subsequent pages. Changes may go undetected when external metadata is unchanged.\"\n  },\n  \"encoding\": {\n    \"type\": \"string\",\n    \"description\": \"Empty selects automatic detection; copy the returned encoding for continuation. Virtual text uses utf-8.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"Copy the full locator string returned by nextActions, the APK listing tools, mt_apk_dex_read_class_outline in full view, or mt_apk_search_structured. Accepted prefixes: zip_entry:, axml:, dex_class:, dex_method:, dex_field:. dex_class requires a dex descriptor such as dex_class:Lcom/example/Foo;.\"\n  },\n  \"limit\": {\n    \"type\": \"integer\",\n    \"description\": \"Text page line count. Pass 500 by default; maximum 2000.\"\n  },\n  \"maxChars\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum code points in data.text. Pass 49152 by default; range 2..131072 to keep CRLF intact.\"\n  },\n  \"startLine\": {\n    \"type\": \"integer\",\n    \"description\": \"0-based first line within this read target. Pass 0 by default. For dex_method and dex_field this is member-relative, not class-smali absolute. Smali .line N directives are original Java source debug lines; do not use them as read_text positions. edit_text does not accept line coordinates.\"\n  },\n  \"startColumn\": {\n    \"type\": \"integer\",\n    \"description\": \"0-based code point column within startLine. Pass 0 by default.\"\n  }\n}\n");
        this.f52895 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, bin.mt.json.JSON.object().add("suggestedLocator", l.C3174.m6902(c12385.f42057.get("suggestedLocator"))), c12385.f42059);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f52894;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_read_text. Text in data.text and a targetVersion for the selected target. Copy the version unchanged for subsequent edits; use nextActions to continue reading.", l.C13213.m21354(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Normalized target locator.")).add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, l.C23286.m33517("string", "Original newlines for ordinary text; LF for virtual text.")).add("encoding", l.C23286.m33517("string", "Encoding for subsequent text operations.")).add("targetVersion", l.C23286.m33517("string", "Opaque version token; copy unchanged for continuation or editing. External changes that preserve metadata may go undetected.")).add("startLine", l.C23286.m33517("integer", "Zero-based inclusive start line within this target.")).add("startColumn", l.C23286.m33517("integer", "Zero-based Unicode code-point start column.")).add("nextLine", l.C23286.m33517("integer", "Exclusive end line, paired with nextColumn, including at EOF.")).add("nextColumn", l.C23286.m33517("integer", "Exclusive end Unicode code-point column.")).add("hasMore", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "More readable text; use the continue action.")).add("incompleteReason", l.C23286.m33520("string", "Reason the source text itself is incomplete; null otherwise. Unread pages alone do not make the source incomplete.")), "integer", "For member Smali, add to target-relative line numbers to obtain class Smali lines; null for other targets.", "classLineOffset", "Text page."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("suggestedLocator", l.C23286.m33520("string", "Suggested locator for NOT_TEXT_ENTRY AXML correction; follow nextActions to execute.")), "mt_apk_read_text recovery diagnostics.")), l.C24173.m34457(l.C3937.m8466(), "mt_apk_read_text"));
        this.f52894 = m33526;
        return m33526;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r3v13, types: [java.lang.Object, l.ܶۧ᩻] */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        java.lang.String string;
        try {
            try {
                l.C10019.m17121(jSONObject, "limit", 1L, 2000L);
                l.C10019.m17121(jSONObject, "maxChars", 2L, 131072L);
                l.C10019.m17121(jSONObject, "startLine", 0L, 2147483647L);
                l.C10019.m17121(jSONObject, "startColumn", 0L, 2147483647L);
                return this.f52893.m25192(l.C11603.m19318(jSONObject), (l.C15468) new java.lang.Object(), jSONObject.getString("targetVersion", null), jSONObject.getString("encoding", null));
            } catch (l.C12385 e) {
                if ("TARGET_VERSION_MISMATCH".equals(e.f42061) && (string = e.f42057.getString("currentTargetVersion", null)) != null && !"missing".equals(string)) {
                    e.f42059.add(l.C14647.m23066("mt_apk_read_text", "retry", "Discard earlier pages and read the current target from the beginning.", new bin.mt.json.JSONObject(jSONObject).put("targetVersion", string).put("encoding", "").put("startLine", 0).put("startColumn", 0)));
                }
                throw e;
            }
        } finally {
            int i = l.C16904.f57784;
        }
    }
}
