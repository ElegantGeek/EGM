package l;
/* compiled from: 5IMT */
/* renamed from: l.ۜܰ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C6935 {
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m13102(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONObject jSONObject2 = new bin.mt.json.JSONObject(jSONObject.getJSONObject("properties"));
        jSONObject2.put("cursor", l.C23286.m33517("string", "Opaque cursor; copy it unchanged. Empty string starts a query. For later pages, copy the complete continue action arguments. Keep query settings unchanged; limit may be adjusted within its allowed range."));
        return l.C23286.m33523(jSONObject2, jSONObject.getString("description", null));
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m13100(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get("cursor");
        if (jSONValue == null || !jSONValue.isString()) {
            throw l.C12385.m20279("Invalid pagination argument", "cursor", jSONObject.get("cursor"), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", ""));
        }
        bin.mt.json.JSONObject jSONObject2 = new bin.mt.json.JSONObject(jSONObject);
        jSONObject2.remove("cursor");
        return jSONObject2;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C13314 m13104(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String str2, java.lang.String str3, l.C8731 c8731) {
        java.lang.String string = jSONObject.getString("cursor");
        if (string.isEmpty()) {
            return null;
        }
        l.C13314 m17786 = l.C10441.m17786(c8731 == null ? 0 : c8731.m15548(str2, str3), string, str2, str3);
        if (str.equals(m17786.f44940)) {
            return m17786;
        }
        throw l.C12385.m20279("Invalid pagination argument", "cursor", jSONObject.get("cursor"), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", ""));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m13105(bin.mt.json.JSONObject jSONObject, l.C13314 c13314) {
        for (java.lang.String str : jSONObject.names()) {
            if (!str.equals("recommendedLimit") && !str.equals("limitMax")) {
                if (!jSONObject.get(str).equals(c13314.f44942.get(str))) {
                    throw l.C12385.m20279("Query settings changed; restart with an empty cursor", "cursor", bin.mt.json.JSON.NULL, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", ""));
                }
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m13101(int i, java.lang.String str) {
        return bin.mt.json.JSON.object().add("cursor", str).add("limit", i);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m13106(l.C1611 c1611, java.lang.String str, bin.mt.json.JSONObject jSONObject) {
        java.util.Iterator it = c1611.f5644.getJSONArray("nextActions").iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            if (str.equals(asObject.getString("tool", "")) && "continue".equals(asObject.getString("purpose", ""))) {
                bin.mt.json.JSONObject jSONObject2 = asObject.getJSONObject("arguments");
                asObject.put("arguments", new bin.mt.json.JSONObject(jSONObject).put("cursor", jSONObject2.getString("cursor")).put("limit", jSONObject2.get("limit")));
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m13103(boolean z) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("hasMore", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "More pages; execute the continue action, even after an empty page."));
        if (z) {
            add.add("totalAvailableCount", l.C23286.m33520("integer", "Total matching items when known; null otherwise."));
        }
        return l.C23286.m33523(add, "Pagination state.");
    }
}
