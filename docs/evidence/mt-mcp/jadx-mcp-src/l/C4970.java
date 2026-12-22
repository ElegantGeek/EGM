package l;
/* compiled from: 1IM0 */
/* renamed from: l.ۙ᩶᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C4970 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public boolean f17599;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final bin.mt.json.JSONArray f17600 = bin.mt.json.JSON.array();

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public int f17601 = 2;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m10072(java.lang.String str, java.lang.String str2, java.lang.String str3) {
        if (this.f17599) {
            return;
        }
        if (str.length() > 1024) {
            do {
                int lastIndexOf = str.lastIndexOf(47);
                str = lastIndexOf < 0 ? "" : str.substring(0, lastIndexOf);
            } while (str.length() > 1024);
            str3 = "This object contains an invalid or undeclared property whose name is too long to report. Check its input definition.";
        }
        if (str3.length() > 1024) {
            str3 = "The value does not meet this field's requirements. Check its input definition.";
        }
        bin.mt.json.JSONObject add = l.C4963.m10062(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, str, "code", str2).add("message", str3);
        int m33950 = l.C23624.m33950(add);
        bin.mt.json.JSONArray jSONArray = this.f17600;
        int i = m33950 + (!jSONArray.isEmpty());
        if (jSONArray.size() >= 32 || this.f17601 + i > 16384) {
            this.f17599 = true;
            return;
        }
        jSONArray.add(add);
        this.f17601 += i;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final boolean m10073() {
        if (this.f17600.size() >= 32) {
            this.f17599 = true;
        }
        return this.f17599;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m10071(java.lang.String str, java.lang.String str2) {
        java.lang.StringBuilder m16106 = l.C9223.m16106(str, "/");
        m16106.append(str2.replace("~", "~0").replace("/", "~1"));
        return m16106.toString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m10069(bin.mt.json.JSONValue jSONValue) {
        java.lang.String asString = jSONValue.isString() ? jSONValue.asString() : jSONValue.toString();
        return asString.isEmpty() ? "\"\" (empty string)" : asString;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m10070(java.lang.String str) {
        if (str.isEmpty()) {
            return "";
        }
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        int i = 0;
        for (int i2 = 0; i2 < str.length(); i2++) {
            char charAt = str.charAt(i2);
            if (charAt == '.' || charAt == '[' || charAt == ']') {
                if (i2 > i) {
                    sb.append(m10071("", str.substring(i, i2)));
                }
                i = i2 + 1;
            }
        }
        if (i < str.length()) {
            sb.append(m10071("", str.substring(i)));
        }
        return sb.toString();
    }
}
