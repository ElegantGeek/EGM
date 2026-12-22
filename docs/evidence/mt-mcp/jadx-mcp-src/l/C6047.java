package l;
/* compiled from: H79P */
/* renamed from: l.ۛ۠᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C6047 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C5202 f21085;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final bin.mt.json.JSONObject f21086;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C7253 f21087;

    static {
        l.ApplicationC17918.m27355(94);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public native l.C17538 m11960(bin.mt.json.JSONObject jSONObject);

    public C6047(l.C7253 c7253, bin.mt.json.JSONObject jSONObject, l.C5202 c5202) {
        this.f21087 = c7253;
        this.f21086 = jSONObject;
        this.f21085 = c5202;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final bin.mt.json.JSONObject m11959(java.lang.String str) {
        return bin.mt.json.JSON.object().add("protocolVersion", str).add("serverInfo", this.f21086).add("capabilities", bin.mt.json.JSON.object().add("tools", bin.mt.json.JSON.object()));
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final java.lang.String m11957(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONObject m11956 = m11956(jSONObject, "params");
        if (m11956 == null) {
            throw l.C12385.m20279("Missing protocolVersion", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        bin.mt.json.JSONValue jSONValue = m11956.get("protocolVersion");
        if (jSONValue == null || !jSONValue.isString()) {
            throw l.C12385.m20279("Invalid protocolVersion", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        java.lang.String asString = jSONValue.asString();
        return this.f21087.f25011.contains(asString) ? asString : "2025-11-25";
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final bin.mt.json.JSONObject m11958(bin.mt.json.JSONObject jSONObject) {
        l.C5667 c5667;
        bin.mt.json.JSONObject m23065;
        if (jSONObject == null) {
            throw l.C12385.m20279("Missing params", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        bin.mt.json.JSONValue jSONValue = jSONObject.get("name");
        if (jSONValue == null || !jSONValue.isString()) {
            throw l.C12385.m20279("Missing name", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        bin.mt.json.JSONObject m11956 = m11956(jSONObject, "arguments");
        if (m11956 == null) {
            m11956 = bin.mt.json.JSON.object();
        }
        l.C5202 c5202 = this.f21085;
        java.lang.String asString = jSONValue.asString();
        l.C22906 c22906 = c5202.f18371;
        synchronized (c22906) {
            long j = 1 + c22906.f77946;
            c22906.f77946 = j;
            c22906.f77948.getClass();
            c5667 = new l.C5667(c22906, j, asString, m11956, android.os.SystemClock.elapsedRealtime());
            c22906.f77949.put(java.lang.Long.valueOf(c5667.f19745), c5667);
            l.C22906.f77941.set(c5667);
            c22906.m33000();
        }
        l.C13948 m22127 = l.C13948.m22127("");
        boolean z = false;
        try {
            int asInt = c5202.f18373.getAsInt();
            l.C23159 m10481 = c5202.m10481(asInt, asString);
            if (m10481 == null) {
                l.C13948.m22127("INVALID_ARGUMENT");
                throw l.C12385.m20279("Unknown tool", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
            }
            try {
                l.AbstractC18849 abstractC18849 = m10481.f78829;
                abstractC18849.mo9707();
                m10481.f78828.m12364(m11956);
                bin.mt.json.JSONObject m10479 = l.C5202.m10479(abstractC18849.mo14692(m11956, asInt).f5644, asInt);
                m22127 = l.C10357.m17568(m11956, m10479, asString);
                c5667.m11155(m10479);
                if (m10479.getBoolean("ok", true)) {
                    m23065 = l.C14647.m23065(m10479, false);
                } else {
                    m23065 = l.C14647.m23065(m10479, true);
                }
                if (m10479.getBoolean("ok", true)) {
                    if (!l.C10357.m17571(m10479, asString)) {
                        z = true;
                    }
                }
                return m23065;
            } catch (l.C12385 e) {
                bin.mt.json.JSONObject m104792 = l.C5202.m10479(m10481.f78829.mo615(e), asInt);
                l.C13948 m17568 = l.C10357.m17568(m11956, m104792, asString);
                bin.mt.json.JSONObject m230652 = l.C14647.m23065(m104792, true);
                c5667.m11157(false, m17568);
                return m230652;
            }
        } finally {
            c5667.m11157(false, m22127);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m11956(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || jSONValue.isNull()) {
            return null;
        }
        if (!jSONValue.isObject()) {
            throw l.C12385.m20279("Invalid ".concat(str), (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        return jSONValue.asObject();
    }
}
