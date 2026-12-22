package l;
/* compiled from: Z79J */
/* renamed from: l.۫ۘ᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C12385 extends java.lang.Exception {

    /* renamed from: ֫  reason: not valid java name and contains not printable characters */
    public final bin.mt.json.JSONObject f42057;

    /* renamed from: ۙ  reason: not valid java name and contains not printable characters */
    public final boolean f42058;

    /* renamed from: ۚ  reason: not valid java name and contains not printable characters */
    public final bin.mt.json.JSONArray f42059;

    /* renamed from: ۡ  reason: not valid java name and contains not printable characters */
    public final bin.mt.json.JSONValue f42060;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public final java.lang.String f42061;

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f42062;

    /* renamed from: ᩺  reason: not valid java name and contains not printable characters */
    public final boolean f42063;

    public C12385(java.lang.String str, boolean z, java.lang.String str2, boolean z2, java.lang.String str3, bin.mt.json.JSONArray jSONArray, bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONValue jSONValue) {
        super(str);
        this.f42063 = z;
        this.f42061 = str2;
        this.f42058 = z2;
        this.f42062 = str3;
        this.f42059 = jSONArray == null ? bin.mt.json.JSON.array() : jSONArray;
        this.f42057 = jSONObject == null ? bin.mt.json.JSON.object() : jSONObject;
        this.f42060 = jSONValue;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m20279(java.lang.String str, java.lang.String str2, bin.mt.json.JSONValue jSONValue, bin.mt.json.JSONArray jSONArray, bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("argument", str2).add("badValue", jSONValue == null ? bin.mt.json.JSON.NULL : jSONValue);
        if (jSONArray == null) {
            jSONArray = bin.mt.json.JSON.array();
        }
        bin.mt.json.JSONObject add2 = add.add("allowedValues", jSONArray);
        if (jSONObject == null) {
            jSONObject = bin.mt.json.JSON.object();
        }
        return new l.C12385(str, true, "INVALID_ARGUMENT", true, "warning", null, add2.add("example", jSONObject), jSONValue);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m20278(java.lang.String str, bin.mt.json.JSONValue jSONValue, long j, long j2, bin.mt.json.JSONObject jSONObject) {
        l.C12385 m20279 = m20279(l.C19011.m28729(l.C8412.m15214("Expected an integer in ", "..", j), j2, "."), str, jSONValue, bin.mt.json.JSON.array(j, j2), jSONObject);
        m20279.f42057.put("argumentConstraint", "integer_range");
        return m20279;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m20284(java.lang.String str, java.lang.String str2) {
        bin.mt.json.JSONObject jSONObject = this.f42057;
        jSONObject.put("argumentIssueCode", str);
        jSONObject.put("argumentRequirement", str2);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m20283(int i, java.lang.String str) {
        if ("INVALID_ARGUMENT".equals(this.f42061)) {
            bin.mt.json.JSONObject jSONObject = this.f42057;
            java.lang.String string = jSONObject.getString("argument", "");
            java.lang.String string2 = jSONObject.getString("argumentPointer", null);
            if (string2 == null) {
                string2 = str.equals(string) ? "" : l.C4970.m10070(string);
            }
            jSONObject.put("argumentPointer", l.C4970.m10071("", str) + "/" + i + string2);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C12385 m20282(bin.mt.json.JSONArray jSONArray) {
        return new l.C12385(getMessage(), this.f42063, this.f42061, this.f42058, this.f42062, jSONArray, this.f42057, this.f42060);
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m20275(java.lang.String str, java.lang.String str2) {
        return m20281(str, str2, false, m20277(str), null, null);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m20276(java.lang.String str, java.lang.String str2) {
        return m20281(str, str2, true, m20277(str), null, null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m20280(java.lang.String str, java.lang.String str2, java.lang.String str3, bin.mt.json.JSONArray jSONArray) {
        return m20281(str, str2, true, str3, jSONArray, null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m20281(java.lang.String str, java.lang.String str2, boolean z, java.lang.String str3, bin.mt.json.JSONArray jSONArray, bin.mt.json.JSONObject jSONObject) {
        return new l.C12385(str2, false, str, z, str3, jSONArray, jSONObject, null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m20277(java.lang.String str) {
        return ("PATH_NOT_FOUND".equals(str) || "APK_CHANGED".equals(str) || "ENTRY_READ_FAILED".equals(str) || "AXML_DECODE_FAILED".equals(str) || "DEX_READ_FAILED".equals(str) || "SMALI_READ_FAILED".equals(str) || "RESOURCE_TABLE_PARSE_FAILED".equals(str)) ? "warning" : "fatal";
    }
}
