package l;
/* compiled from: D77Z */
/* renamed from: l.ۗ֫᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C2984 extends l.AbstractC18849 {

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f10304;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f10305;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_dex_xref";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Find incoming instruction references to one dex_method, dex_field or dex_class. Field and class xrefs match exact instruction references. To understand a containing method, first pass refs[i].sourceLocator as reads[].locator to mt_apk_dex_read_pseudocode with the request workspaceId/editSessionId. Use mt_apk_read_text only when exact instructions or editing are needed, pseudocode generation fails, or the logic remains unclear after reading the relevant pseudocode pages. Continue through nextActions.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Find APK Dex Xrefs";
    }

    public C2984(l.C8731 c8731) {
        this.f10304 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        l.C12132 c12132 = new l.C12132();
        c12132.m19968();
        return c12132;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C1611 m6518;
        try {
            bin.mt.json.JSONObject m13100 = l.C6935.m13100(jSONObject);
            l.C13314 m13104 = l.C6935.m13104(jSONObject, "xref", m13100.getString("workspaceId", ""), m13100.getString("editSessionId", ""), this.f10304);
            if (m13104 != null) {
                m6518 = m6517(jSONObject, m13104);
            } else {
                m6518 = m6518(l.C11603.m19306(m13100), false, null, m13100);
            }
            int i = l.C16904.f57784;
            l.C6935.m13106(m6518, "mt_apk_dex_xref", jSONObject);
            return m6518;
        } catch (l.C12385 e) {
            throw l.C20319.m30141("mt_apk_dex_xref", jSONObject, e);
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        return l.C10085.m17226(false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f10305;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m17219 = l.C10085.m17219(false);
        this.f10305 = m17219;
        return m17219;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C20319.m30136(c12385);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m6517(bin.mt.json.JSONObject jSONObject, l.C13314 c13314) {
        l.C6935.m13105(l.C11603.m19338(l.C11603.m19306(l.C6935.m13100(jSONObject))), c13314);
        java.lang.String string = jSONObject.getString("workspaceId", null);
        java.lang.String string2 = jSONObject.getString("editSessionId", "");
        bin.mt.json.JSONObject jSONObject2 = c13314.f44942;
        int m19291 = l.C11603.m19291(jSONObject, "limit");
        l.C11603.m19355(m19291, 1, c13314.f44944, "limit");
        try {
            l.C18067 m19326 = l.C11603.m19326(l.C11603.m19286(jSONObject2, "targetLocator"), jSONObject.get("cursor"));
            java.lang.String m19286 = l.C11603.m19286(jSONObject2, "methodResolution");
            l.C11603.m19300(m19286, jSONObject.get("cursor"));
            l.C11603.m19360(m19326, m19286, jSONObject.get("cursor"));
            return m6518(new l.C12955(string, string2, m19326.f61322, m19326.f61323, m19326.f61321, m19286, m19291, l.C3914.m8433(c13314.f44941, jSONObject.get("cursor")), l.C11603.m19298(jSONObject), l.C11603.m19331(jSONObject)), true, jSONObject.getString("cursor", null), jSONObject);
        } catch (l.C12385 unused) {
            throw l.C12385.m20279("Invalid cursor", "cursor", jSONObject.get("cursor"), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", "<cursor>"));
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m6518(final l.C12955 c12955, boolean z, java.lang.String str, final bin.mt.json.JSONObject jSONObject) {
        java.lang.String str2 = c12955.f43978;
        l.C8731 c8731 = this.f10304;
        c8731.m15547(str2);
        try {
            l.InterfaceC14201 m15546 = c8731.m15546();
            l.C1611 c1611 = (l.C1611) c8731.m15549(str2, c12955.f43979, str, new l.InterfaceC1548() { // from class: l.ۛ֫᩻
                @Override // l.InterfaceC1548
                /* renamed from: ᩳ */
                public final l.C1611 mo3630(int i) {
                    java.lang.String m17783;
                    java.lang.String str3;
                    l.C8731 c87312 = l.C2984.this.f10304;
                    java.lang.Object obj = new java.lang.Object();
                    c87312.getClass();
                    l.C12955 c129552 = c12955;
                    l.C5244 c5244 = (l.C5244) c87312.m15553(new l.C16079(c87312, c129552, obj));
                    int i2 = l.C16904.f57784;
                    l.C3914 c3914 = c5244.f18478;
                    java.lang.String str4 = c5244.f18483;
                    if (c3914 == null) {
                        m17783 = null;
                    } else {
                        java.lang.String str5 = c129552.f43978;
                        java.lang.String str6 = c129552.f43979;
                        bin.mt.json.JSONObject m19338 = l.C11603.m19338(c129552);
                        l.C3914 c39142 = c5244.f18478;
                        c39142.getClass();
                        m17783 = l.C10441.m17783("xref", str5, str6, i, m19338, bin.mt.json.JSON.object().add("classIndex", c39142.f13531).add("memberIndex", c39142.f13529).add("instructionIndex", c39142.f13530));
                    }
                    int i3 = c5244.f18480;
                    bin.mt.json.JSONObject jSONObject2 = jSONObject;
                    if (i3 > 0) {
                        throw l.C20319.m30140("mt_apk_dex_xref", jSONObject2, m17783, i3, c5244.f18479);
                    }
                    if (l.C23624.m33950(c5244.f18481) > c129552.f43980) {
                        throw new java.lang.IllegalStateException("Analysis body exceeded its budget");
                    }
                    bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("locator", l.C11603.m19299(str4, c5244.f18476, c5244.f18482));
                    if ("dex_field".equals(str4)) {
                        str3 = "field_access";
                    } else {
                        str3 = "dex_class".equals(str4) ? "type_reference" : "method_call";
                    }
                    bin.mt.json.JSONObject add2 = add.add("referenceKind", str3).add("refs", c5244.f18481.getJSONArray("refs")).add("pagination", l.C20319.m30139(m17783 != null, (java.lang.Integer) null, c5244.f18477));
                    bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
                    if (m17783 != null) {
                        array.add(l.C14647.m23066("mt_apk_dex_xref", "continue", "Continue unread references.", new bin.mt.json.JSONObject(jSONObject2).put("cursor", m17783)));
                    }
                    return new l.C1611(l.C2329.m5276(add2, array));
                }
            });
            m15546.close();
            return c1611;
        } catch (java.lang.OutOfMemoryError e) {
            try {
                l.C15222.m23858("MT MCP xref out of memory: workspaceId=" + str2 + ", methodResolution=" + c12955.f43975 + ", continuation=" + z + ", error=" + e.getMessage());
            } catch (java.lang.OutOfMemoryError unused) {
            }
            throw l.C4655.m9576();
        }
    }
}
