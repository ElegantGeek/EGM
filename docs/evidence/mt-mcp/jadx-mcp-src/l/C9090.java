package l;
/* compiled from: IIMC */
/* renamed from: l.ۡܰ᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C9090 extends l.AbstractC18849 {

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f31276;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C14096 f31277 = new l.C14096();

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_session_diff";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Compare the original APK with an edit session. Start with locator=\"\" to list involved targets; restored targets may still be listed. Pass one returned locator for actual differences. Text, XML, Smali and resource valueXml use unified diff; raw files also support byte differences. Does not build an APK or provide an edit history. Large targets may exceed comparison limits.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Diff APK Edit Session";
    }

    public C9090(l.C8731 c8731) {
        this.f31276 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace ID returned by mt_apk_workspace_open.")).add("editSessionId", l.C23286.m33517("string", "Non-empty ID returned by mt_apk_session_create.")).add("locator", l.C23286.m33517("string", "Empty for overview, or one exact zip_entry:, axml:, dex_class: or resource: locator. Methods, fields, directories and wildcards are unsupported.")).add("format", l.C23286.m33529("Overview requires auto. axml, dex_class and resource accept auto/text; zip_entry also accepts bytes. auto falls back to bytes above the text read limit, or for non-text when encoding is empty.", "auto", org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, "bytes")).add("encoding", l.C23286.m33517("string", "For zip_entry text, empty detects each side separately; use this when encoding or BOM changed. A non-empty read_text encoding token must match both sides, including BOM. Empty for other targets, overview or bytes.")).add("contextLines", l.C23286.m33517("integer", "Context lines per side of each unified hunk, including resource XML; 0..20, suggested 3. Ignored for overview and bytes.")).add("limit", l.C23286.m33517("integer", "Target items per page; 1..200, suggested 20. Does not count hunks or resource variants.")).add("maxChars", l.C23286.m33517("integer", "Page body budget in Unicode code points; 128..131072, suggested 32768. Counts unified strings including headers, hex digits, and non-empty metadataChanges JSON. Excludes the response envelope. Hunks are never truncated. Does not raise comparison limits.")), "string", "Empty initially. For later pages, use the nextActions arguments; only limit may change. Cursors can expire or become invalid; restart with an empty cursor.", "cursor", "Session diff arguments.");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject m15971 = m15971(l.C8305.m15133(bin.mt.json.JSON.object().add("variant", l.C23286.m33520("string", "Resource configuration such as default or -zh-rCN; null for other text views.")), "string", "Each fragment has its own display-only file headers. Hunks use one-based line numbers; empty ranges may use zero. No-newline markers are preserved.", "unified", null), "Unified diff fragments on this page; variants may repeat. Combine pages by locator and variant. [] when no text changes, null for byte comparison.");
        m15971.put("type", bin.mt.json.JSON.array().add("array").add("null"));
        bin.mt.json.JSONObject m159712 = m15971(l.C8305.m15133(bin.mt.json.JSON.object().add("byteOffset", l.C23286.m33517("integer", "Zero-based byte offset in the decompressed entry.")).add("beforeHex", l.C23286.m33517("string", "Original bytes; empty when this side has reached EOF.")), "string", "Session bytes; empty when this side has reached EOF.", "afterHex", null), "Same-offset byte windows; [] when equal, null for text comparison.");
        m159712.put("type", bin.mt.json.JSON.array().add("array").add("null"));
        return l.C23286.m33526("APK edit session diff.", l.C23286.m33523(bin.mt.json.JSON.object().add("items", m15971(l.C23286.m33523(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Exact target locator for subsequent calls.")).add("diff", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("change", l.C23286.m33529("Target-level conclusion. unchanged requires complete comparison; a resource variant addition alone is modified.", "added", "deleted", "modified", "unchanged")).add("complete", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether comparison and delivery for this target are complete; false during pagination or partial failure.")).add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, m15971).add("bytes", m159712).add("metadataChanges", m15971(l.C13213.m21354(bin.mt.json.JSON.object().add("field", l.C23286.m33517("string", "Metadata field name.")).add("before", l.C23286.m33520("string", "Original value, or null if absent.")), "string", "Session value, or null if absent.", "after", (java.lang.String) null), "Changed text encoding metadata only.")), "Confirmed comparison result; null only in overview."))), (java.lang.String) null), "Overview targets or confirmed details; failed targets without a conclusion are represented by warnings.")).add("pagination", l.C8305.m15133(bin.mt.json.JSON.object(), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether a continue action provides another page.", "hasMore", null)).add("incomplete", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Some comparisons failed; normal pagination alone does not set this flag. Empty items do not imply no changes when true.")).add("warnings", m15971(l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Affected target.")).add("variant", l.C23286.m33520("string", "Affected resource configuration, or null for a whole target.")).add("code", l.C23286.m33517("string", "Failure code.")), "string", "English failure explanation.", "message", null), "Comparison failures; retain across pages.")), "Current page of session differences."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object(), (java.lang.String) null)), l.C23286.m33528("Actions for reading the next page.", l.C23286.m33524(mo611(), "mt_apk_session_diff", "continue")));
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject m5279 = l.C2329.m5279(c12385, bin.mt.json.JSON.object(), bin.mt.json.JSON.array());
        java.lang.String message = c12385.getMessage();
        if (message != null) {
            for (int i = 0; i < message.length(); i++) {
                if (message.charAt(i) < 128) {
                }
            }
            return m5279;
        }
        m5279.getJSONObject(com.umeng.analytics.pro.d.O).put("message", "Could not compare this target. Check the locator and session, then retry.");
        return m5279;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONObject jSONObject2 = mo611().getJSONObject("properties");
        if (jSONObject.size() == jSONObject2.size()) {
            java.util.HashSet hashSet = new java.util.HashSet();
            for (java.lang.String str : jSONObject.names()) {
                bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
                bin.mt.json.JSONValue jSONValue2 = jSONObject2.get(str);
                if (!hashSet.add(str) || jSONValue2 == null || jSONValue == null) {
                    throw l.C12385.m20279("Unexpected or duplicate argument.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                }
                if (jSONValue2.asObject().getString("type").equals("string") && !jSONValue.isString()) {
                    throw l.C12385.m20279(l.C8305.m15136("Expected a string for ", str, "."), (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                }
            }
            bin.mt.json.JSONObject jSONObject3 = new bin.mt.json.JSONObject(jSONObject);
            m15972(jSONObject3, "contextLines", 0, 20);
            m15972(jSONObject3, "limit", 1, 200);
            m15972(jSONObject3, "maxChars", 128, com.tencent.mm.opensdk.modelmsg.WXMediaMessage.MINI_PROGRAM__THUMB_LENGHT);
            java.lang.String string = jSONObject.getString("format");
            java.lang.String string2 = jSONObject.getString("locator");
            java.lang.String string3 = jSONObject.getString("encoding");
            if (string.equals("auto") || string.equals(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY) || string.equals("bytes")) {
                if (jSONObject.getString("editSessionId").isEmpty()) {
                    throw l.C12385.m20279("A non-empty editSessionId is required.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                }
                if (!string2.isEmpty()) {
                    l.C13673 m19308 = l.C11603.m19308(string2);
                    if (m19308.f46027 != null || m19308.f46028 != null) {
                        throw l.C12385.m20279("Use a dex_class locator for class differences.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                    }
                    if (!m19308.f46030.equals("entry_text") && (string.equals("bytes") || !string3.isEmpty())) {
                        throw l.C12385.m20279("Logical targets require auto or text with encoding=\"\".", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                    }
                } else if (!string.equals("auto") || !string3.isEmpty()) {
                    throw l.C12385.m20279("Overview requires format=auto and encoding=\"\".", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                }
                if (!string.equals("bytes") || string3.isEmpty()) {
                    if (!string3.isEmpty()) {
                        l.C8604.m15442(string3);
                    }
                    return (l.C1611) this.f31276.m15550(jSONObject.getString("workspaceId"), new l.C2377(this, jSONObject3));
                }
                throw l.C12385.m20279("Byte comparison requires encoding=\"\".", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
            }
            throw l.C12385.m20279("Unknown format.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        throw l.C12385.m20279("Unexpected or missing arguments.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m15971(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        return l.C4963.m10062("type", "array", "description", str).add("items", jSONObject);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m15972(bin.mt.json.JSONObject jSONObject, java.lang.String str, int i, int i2) {
        try {
            long longValueExact = l.C3174.m6907(19, jSONObject.get(str)).longValueExact();
            if (longValueExact >= i && longValueExact <= i2) {
                jSONObject.put(str, (int) longValueExact);
                return;
            }
        } catch (java.lang.RuntimeException unused) {
        }
        throw l.C12385.m20279(str + " must be an integer in " + i + ".." + i2 + ".", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }
}
