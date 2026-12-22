package l;
/* compiled from: X7AT */
/* renamed from: l.ᩳܰ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C18426 extends l.AbstractC18849 {

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f62519;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f62520;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_dex_read_class_outline";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Read fields and methods of one exact dex_class. Use compact to explore signatures and instruction counts; full adds class metadata, member locators and reference summaries. For class or method logic, first use mt_apk_dex_read_pseudocode; use mt_apk_read_text only when exact instructions or editing are needed, pseudocode generation fails, or the logic remains unclear after reading the relevant pseudocode pages. Read fields directly with mt_apk_read_text. Continue through nextActions.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Outline APK Dex Class";
    }

    public C18426(l.C8731 c8731) {
        this.f62519 = c8731;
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

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r0v5, types: [java.lang.Object, l.ܶۧ᩻] */
    /* JADX WARN: Type inference failed for: r4v1, types: [java.lang.Object, l.ܶۧ᩻] */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C1611 c1611;
        l.C8731 c8731 = this.f62519;
        try {
            bin.mt.json.JSONObject m13100 = l.C6935.m13100(jSONObject);
            l.C13314 m13104 = l.C6935.m13104(jSONObject, "outline_class", m13100.getString("workspaceId", ""), m13100.getString("editSessionId", ""), c8731);
            if (m13104 != null) {
                c1611 = m27984(m13104, jSONObject, new java.lang.Object());
                int i = l.C16904.f57784;
            } else {
                l.C10082 m19289 = l.C11603.m19289(m13100);
                ?? obj = new java.lang.Object();
                java.lang.String str = m19289.f35445;
                l.C1611 c16112 = (l.C1611) c8731.m15549(str, m19289.f35446, (java.lang.String) null, new l.C7612(this, m19289, obj, m13100));
                c8731.m15556(str);
                int i2 = l.C16904.f57784;
                c1611 = c16112;
            }
            l.C6935.m13106(c1611, "mt_apk_dex_read_class_outline", jSONObject);
            return c1611;
        } catch (l.C12385 e) {
            throw l.C20319.m30141("mt_apk_dex_read_class_outline", jSONObject, e);
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        return l.C10085.m17226(true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f62520;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m17219 = l.C10085.m17219(true);
        this.f62520 = m17219;
        return m17219;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C20319.m30136(c12385);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m27984(l.C13314 c13314, bin.mt.json.JSONObject jSONObject, l.C15468 c15468) {
        l.C6935.m13105(l.C11603.m19337(l.C11603.m19289(l.C6935.m13100(jSONObject))), c13314);
        java.lang.String string = jSONObject.getString("workspaceId", null);
        java.lang.String string2 = jSONObject.getString("editSessionId", "");
        bin.mt.json.JSONObject jSONObject2 = c13314.f44942;
        bin.mt.json.JSONObject jSONObject3 = c13314.f44941;
        java.lang.String m19302 = l.C11603.m19302(l.C11603.m19286(jSONObject2, "locator"));
        int m19291 = l.C11603.m19291(jSONObject, "limit");
        l.C11603.m19355(m19291, 1, c13314.f44944, "limit");
        if (!jSONObject3.contains("memberOffset")) {
            throw l.C11603.m19367("memberOffset");
        }
        int m19330 = l.C11603.m19330(0, jSONObject3, "memberOffset");
        l.C11603.m19355(m19330, 0, Integer.MAX_VALUE, "memberOffset");
        l.C10082 c10082 = new l.C10082(string, string2, "dex_class_outline", "", m19302, m19291, 0, m19330, m19291, "*", "*", l.C11603.m19298(jSONObject), l.C11603.m19313(jSONObject), l.C11603.m19331(jSONObject));
        java.lang.String string3 = jSONObject.getString("cursor", null);
        l.C7612 c7612 = new l.C7612(this, c10082, c15468, jSONObject);
        l.C8731 c8731 = this.f62519;
        l.C1611 c1611 = (l.C1611) c8731.m15549(string, string2, string3, c7612);
        c8731.m15556(string);
        return c1611;
    }
}
