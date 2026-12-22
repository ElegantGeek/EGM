package l;
/* compiled from: 1IVB */
/* renamed from: l.֡ܰ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C0471 extends l.AbstractC18849 {

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f2150;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public int f2151;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final int f2152;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final l.C5718 f2153;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.util.LinkedHashMap f2154;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_dex_read_pseudocode";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "For DEX class or method logic, prefer this tool first. Read Java pseudocode for exact locators in reads[]. Start with style=readable and empty cursors. Continue selected unfinished targets via nextActions. Target errors do not stop other targets; cancellation or insufficient memory aborts the whole call without guaranteed partial results. Use mt_apk_read_text only when exact instructions or editing are needed, generation fails, or questions remain after reading the relevant pseudocode pages. Analysis is limited to each selected class or method, so inferred types may be incomplete.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Read Java Pseudocode";
    }

    public C0471(l.C8731 c8731) {
        l.C5718 c5718 = new l.C5718(8);
        this.f2154 = new java.util.LinkedHashMap(16, 0.75f, true);
        this.f2150 = c8731;
        this.f2152 = 2097152;
        this.f2153 = c5718;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Opened APK workspace id.")).add("editSessionId", l.C23286.m33517("string", "Edit session id, or an empty string for the original APK.")).add("reads", l.C4963.m10062("type", "array", "description", "1..20 explicit targets in input order. Each locator may occur only once; later duplicates report an item error.").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Exact dex_class or dex_method locator copied from list, search or class outline.")), "string", "Empty string for the first page; otherwise copy this target's cursor from a returned action. A non-empty cursor reads only this target, without inner-class expansion.", "cursor", null))).add("includeInners", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Suggested false. true expands first-page classes to all $-named descendants, parent before child in lexical order. Explicit targets keep their input positions and are never duplicated by expansion. First-page methods report an item error. At most 20 results including explicit targets; a family that does not fit reports INNER_CLASS_LIMIT without partial expansion, while other targets continue.")).add("style", l.C23286.m33529("Pass readable for compact expressions or instruction for explicit low-level control flow. Keep unchanged when continuing a target.", "readable", "instruction")), "integer", "Maximum Unicode code points returned per target on this call, including LF; 1..32768, suggested 6000. Each expanded inner class has its own budget. May change on continuation.", "maxChars", null);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject m33523 = l.C23286.m33523(bin.mt.json.JSON.object().add("items", l.C4963.m10062("type", "array", "description", "Explicit targets in input order, with each automatically expanded family immediately following its root. At most 20 results.").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Normalized locator; original input string when it could not be parsed.")).add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, l.C23286.m33517("string", "LF-normalized Java pseudocode, or empty on target failure. DEX identifiers retain their original spelling, even when invalid in Java. In readable style, methods that cannot be reconstructed use instruction form with an error comment; this alone does not set items[].error.")).add("startLine", l.C23286.m33520("integer", "0-based line of this page's inclusive start in pseudocode; null on failure.")).add("startColumn", l.C23286.m33520("integer", "0-based Unicode code point column of this page's inclusive start; null on failure.")).add("hasMore", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "More text for this target; false on failure. Continue selected targets through the returned action.")).add(com.umeng.analytics.pro.d.O, l.C23286.m33516(l.C8305.m15133(bin.mt.json.JSON.object().add("code", l.C23286.m33517("string", "Stable error code.")).add("message", l.C23286.m33517("string", "English explanation.")).add("recoverable", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether correction or recovery may allow reading this target.")), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the same arguments may be retried.", "retrySameArguments", "Target failure; null on success."))), (java.lang.String) null))), "Per-target pseudocode pages and errors.");
        bin.mt.json.JSONObject m33518 = l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object(), "No additional pseudocode-specific diagnostics."));
        bin.mt.json.JSONObject m33524 = l.C23286.m33524(mo611(), "mt_apk_dex_read_pseudocode", "continue");
        m33524.getJSONObject("properties").put("purpose", l.C23286.m33529("Continue unfinished targets or restart targets whose cursor is invalid.", "continue", "retry"));
        m33524.getJSONObject("properties").getJSONObject("arguments").put("description", "May remove or split reads entries and change maxChars. Keep all other values unchanged, including each retained locator/cursor. Parameter meanings follow the target tool inputSchema.");
        return l.C23286.m33526("Batch Java pseudocode; ok=true means the batch was processed, even if all items failed. Inspect items[].error.", m33523, m33518, l.C23286.m33528("One combined continuation for unfinished targets, plus only determined recovery actions.", m33524, l.C23286.m33524(l.C3937.m8471(), "mt_apk_dex_list_classes", "verify_workspace"), l.C23286.m33524(l.C3937.m8484(), "mt_apk_dex_read_class_outline", "verify_workspace"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, bin.mt.json.JSON.object(), c12385.f42059);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        m1404(jSONObject, "arguments", "workspaceId", "editSessionId", "reads", "includeInners", "style", "maxChars");
        final java.lang.String m1402 = m1402(jSONObject, "workspaceId");
        final java.lang.String m14022 = m1402(jSONObject, "editSessionId");
        if (m1402.isEmpty()) {
            throw l.C12385.m20279("workspaceId must not be empty.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        java.lang.String m14023 = m1402(jSONObject, "style");
        if (m14023.equals("readable") || m14023.equals("instruction")) {
            bin.mt.json.JSONValue jSONValue = jSONObject.get("includeInners");
            bin.mt.json.JSONValue jSONValue2 = jSONObject.get("maxChars");
            bin.mt.json.JSONValue jSONValue3 = jSONObject.get("reads");
            if (jSONValue.isBoolean()) {
                if (jSONValue2.isNumber()) {
                    try {
                        int m6903 = l.C3174.m6903(jSONValue2);
                        if (m6903 < 1 || m6903 > 32768) {
                            throw l.C12385.m20279("maxChars must be an integer in 1..32768.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                        }
                        if (!jSONValue3.isArray() || jSONValue3.asArray().isEmpty() || jSONValue3.asArray().size() > 20) {
                            throw l.C12385.m20279("reads must contain 1..20 targets.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                        }
                        java.util.ArrayList arrayList = new java.util.ArrayList();
                        java.util.Iterator it = jSONValue3.asArray().iterator();
                        while (it.hasNext()) {
                            bin.mt.json.JSONValue jSONValue4 = (bin.mt.json.JSONValue) it.next();
                            if (!jSONValue4.isObject()) {
                                throw l.C12385.m20279("Each reads item must be an object.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                            }
                            bin.mt.json.JSONObject asObject = jSONValue4.asObject();
                            m1404(asObject, "reads item", "locator", "cursor");
                            arrayList.add(new l.C9808(m1402(asObject, "locator"), m1402(asObject, "cursor")));
                        }
                        try {
                            final l.C8731 c8731 = this.f2150;
                            final l.C20582 c20582 = new l.C20582(this, jSONObject, arrayList, m14023, jSONValue, m6903);
                            c8731.getClass();
                            return (l.C1611) c8731.m15553(new l.InterfaceC18786() { // from class: l.ܺ֫᩻
                                /* JADX WARN: Multi-variable type inference failed */
                                /* JADX WARN: Removed duplicated region for block: B:239:0x0504 A[Catch: all -> 0x061f, TryCatch #35 {all -> 0x061f, blocks: (B:158:0x038e, B:160:0x0393, B:162:0x0397, B:164:0x039d, B:166:0x03d4, B:168:0x03da, B:170:0x03e0, B:172:0x03fa, B:174:0x0401, B:237:0x04fa, B:239:0x0504, B:241:0x050e, B:243:0x0553, B:245:0x0559, B:248:0x0566, B:250:0x056c, B:258:0x0589, B:259:0x05ad, B:261:0x05b3, B:263:0x05cb, B:265:0x05d3, B:268:0x05dc, B:270:0x05e8, B:253:0x0577, B:276:0x061e, B:193:0x043f, B:195:0x0447, B:230:0x04dd), top: B:328:0x038e }] */
                                /* JADX WARN: Removed duplicated region for block: B:261:0x05b3 A[Catch: all -> 0x061f, TryCatch #35 {all -> 0x061f, blocks: (B:158:0x038e, B:160:0x0393, B:162:0x0397, B:164:0x039d, B:166:0x03d4, B:168:0x03da, B:170:0x03e0, B:172:0x03fa, B:174:0x0401, B:237:0x04fa, B:239:0x0504, B:241:0x050e, B:243:0x0553, B:245:0x0559, B:248:0x0566, B:250:0x056c, B:258:0x0589, B:259:0x05ad, B:261:0x05b3, B:263:0x05cb, B:265:0x05d3, B:268:0x05dc, B:270:0x05e8, B:253:0x0577, B:276:0x061e, B:193:0x043f, B:195:0x0447, B:230:0x04dd), top: B:328:0x038e }] */
                                /* JADX WARN: Removed duplicated region for block: B:379:0x061e A[ADDED_TO_REGION, SYNTHETIC] */
                                /* JADX WARN: Type inference failed for: r10v32 */
                                /* JADX WARN: Type inference failed for: r2v16 */
                                @Override // l.InterfaceC18786
                                /*
                                    Code decompiled incorrectly, please refer to instructions dump.
                                    To view partially-correct add '--show-bad-code' argument
                                */
                                public final java.lang.Object run() {
                                    /*
                                        Method dump skipped, instructions count: 1677
                                        To view this dump add '--comments-level debug' option
                                    */
                                    throw new UnsupportedOperationException("Method not decompiled: l.C15912.run():java.lang.Object");
                                }
                            });
                        } catch (java.lang.OutOfMemoryError unused) {
                            throw l.C4655.m9576();
                        }
                    } catch (java.lang.ArithmeticException | java.lang.NumberFormatException unused2) {
                        throw l.C12385.m20279("maxChars must be an integer in 1..32768.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                    }
                }
                throw l.C12385.m20279("maxChars must be an integer in 1..32768.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
            }
            throw l.C12385.m20279("includeInners must be boolean.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        throw l.C12385.m20279("style must be readable or instruction.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m1403(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String str2, int i) {
        return bin.mt.json.JSON.array().add(jSONObject.getString("workspaceId")).add(jSONObject.getString("editSessionId")).add(i).add(str).add(str2).toString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m1405(java.lang.String str, l.C19863 c19863, java.util.HashSet hashSet) {
        java.util.LinkedHashMap linkedHashMap = this.f2154;
        if (linkedHashMap.containsKey(str)) {
            return;
        }
        java.lang.String str2 = c19863.f68738;
        int length = str2.length();
        int i = this.f2152;
        if (length > i) {
            return;
        }
        java.util.Iterator it = linkedHashMap.entrySet().iterator();
        while (true) {
            if ((str2.length() + this.f2151 > i || linkedHashMap.size() >= 20) && it.hasNext()) {
                java.util.Map.Entry entry = (java.util.Map.Entry) it.next();
                if (!hashSet.contains(entry.getKey())) {
                    this.f2151 -= ((l.C19863) entry.getValue()).f68738.length();
                    it.remove();
                }
            }
        }
        if (str2.length() + this.f2151 > i || linkedHashMap.size() >= 20) {
            return;
        }
        linkedHashMap.put(str, c19863);
        this.f2151 = str2.length() + this.f2151;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m1404(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String... strArr) {
        if (jSONObject.size() != strArr.length) {
            throw l.C12385.m20279(l.C8305.m15136("Unexpected or missing fields in ", str, "."), (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        java.util.HashSet hashSet = new java.util.HashSet();
        for (java.lang.String str2 : strArr) {
            if (!jSONObject.contains(str2)) {
                throw l.C12385.m20279(l.C0404.m1267("Missing ", str2, " in ", str, "."), (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
            }
        }
        for (java.lang.String str3 : jSONObject.names()) {
            if (!hashSet.add(str3)) {
                throw l.C12385.m20279(l.C8305.m15136("Duplicate field in ", str, "."), (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m1402(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (!jSONValue.isString()) {
            throw l.C12385.m20279(str.concat(" must be a string."), (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        return jSONValue.asString();
    }
}
