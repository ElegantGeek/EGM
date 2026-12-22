package l;
/* compiled from: SIM5 */
/* renamed from: l.᩺᩵᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C23624 {
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m33951(int i) {
        if (i == 10 || i == 13 || i == 9 || i == 34 || i == 92) {
            return 2;
        }
        return (i < 32 || i == 8232 || i == 8233) ? 6 : 1;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33953(int i, java.lang.String str) {
        return l.C23286.m33517("integer", "Current-page body budget in Unicode code points of minified JSON, including escaping. Range 128..131072; suggested " + i + ". Counts " + str + "; excludes pagination and nextActions.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m33952(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get("maxChars");
        try {
            int m6903 = l.C3174.m6903(jSONValue);
            if (m6903 >= 128 && m6903 <= 131072) {
                return m6903;
            }
        } catch (java.lang.RuntimeException unused) {
        }
        throw l.C12385.m20279("maxChars must be an integer in 128..131072", "maxChars", jSONValue, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("maxChars", net.zetetic.database.CursorWindow.DEFAULT_CURSOR_WINDOW_SIZE));
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static int m33950(bin.mt.json.JSONValue jSONValue) {
        l.C2076 c2076 = new l.C2076();
        try {
            jSONValue.writeTo(c2076);
            return c2076.f7095;
        } catch (java.io.IOException e) {
            throw new java.lang.IllegalStateException("Failed to count result JSON", e);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m33959(int i, bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        if (i <= 131072) {
            array.add(l.C14647.m23066(str, "retry", "Increase maxChars and retry the unread result. Replace any response from this same cursor.", new bin.mt.json.JSONObject(jSONObject).put("maxChars", java.lang.Math.max(128, i))));
        }
        return l.C12385.m20281("OUTPUT_ITEM_TOO_LARGE", i > 131072 ? "The unread result exceeds the maximum body budget. Narrow the request." : "The unread result does not fit maxChars.", true, "warning", array, bin.mt.json.JSON.object().add("requiredMaxChars", i));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m33960(java.lang.String str, bin.mt.json.JSONObject jSONObject, l.C12385 c12385) {
        return c12385.m20282(bin.mt.json.JSON.array().add(l.C14647.m23066(str, "retry", "Restart this query with an empty cursor; replace earlier pages if the target changed.", new bin.mt.json.JSONObject(jSONObject).put("cursor", ""))));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m33958(bin.mt.json.JSONObject jSONObject, java.lang.String... strArr) {
        bin.mt.json.JSONObject jSONObject2 = new bin.mt.json.JSONObject(jSONObject);
        for (java.lang.String str : strArr) {
            jSONObject2.remove(str);
        }
        return m33957((bin.mt.json.JSONValue) jSONObject2).toString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m33957(bin.mt.json.JSONValue jSONValue) {
        if (jSONValue.isObject()) {
            bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
            java.util.ArrayList arrayList = new java.util.ArrayList();
            for (java.lang.String str : jSONValue.asObject().names()) {
                arrayList.add(str);
            }
            java.util.Collections.sort(arrayList);
            java.util.Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                java.lang.String str2 = (java.lang.String) it.next();
                object.add(str2, m33957(jSONValue.asObject().get(str2)));
            }
            return object;
        } else if (jSONValue.isArray()) {
            bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
            java.util.Iterator it2 = jSONValue.asArray().iterator();
            while (it2.hasNext()) {
                array.add(m33957((bin.mt.json.JSONValue) it2.next()));
            }
            return array;
        } else {
            return jSONValue;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33954(java.lang.String str, boolean z) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("hasMore", z);
        if (!z) {
            str = "end";
        }
        return add.add("stopReason", str);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33956(java.lang.String... strArr) {
        return l.C23286.m33523(bin.mt.json.JSON.object().add("hasMore", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "More results remain; execute the continue action even after an empty page.")).add("stopReason", l.C23286.m33529("Why this page stopped; end means delivery is complete.", strArr)), "Delivery state; retrying a cursor replaces that page, rather than appending it twice.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33955(l.C12385 c12385) {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        return object.add("requiredMaxChars", jSONObject.get("requiredMaxChars") == null ? bin.mt.json.JSON.NULL : jSONObject.get("requiredMaxChars"));
    }
}
