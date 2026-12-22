package l;
/* compiled from: 7ILD */
/* renamed from: l.ۗۖ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C3005 {

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f10359 = {"blocks", "edges", "externalFlows", "unresolvedFlows"};

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final long f10360;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final long f10361;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final java.util.LinkedHashMap f10362;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public long f10363;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C18157 f10364;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final synchronized java.lang.String m6576(bin.mt.json.JSONObject jSONObject) {
        java.lang.String uuid;
        l.C5878 c5878;
        long m6573 = m6573((bin.mt.json.JSONValue) jSONObject);
        if (m6573 > this.f10361 || m6573 > this.f10360) {
            throw l.C12385.m20276("CFG_RESULT_CAPACITY", "The full CFG exceeds result limits. Retry in summary mode or reduce analysis limits.");
        }
        m6577();
        while (!this.f10362.isEmpty() && (this.f10362.size() >= 4 || this.f10363 + m6573 > this.f10360)) {
            java.util.Iterator it = this.f10362.values().iterator();
            while (true) {
                if (!it.hasNext()) {
                    c5878 = null;
                    break;
                }
                c5878 = (l.C5878) it.next();
                if (c5878.f20360 == 0) {
                    it.remove();
                    break;
                }
            }
            if (c5878 == null) {
                throw l.C12385.m20276("CFG_RESULT_CAPACITY", "The full CFG exceeds result limits. Retry in summary mode or reduce analysis limits.");
            }
            this.f10363 -= c5878.f20359;
        }
        uuid = java.util.UUID.randomUUID().toString();
        java.util.LinkedHashMap linkedHashMap = this.f10362;
        this.f10364.getClass();
        linkedHashMap.put(uuid, new l.C5878(jSONObject, m6573, android.os.SystemClock.elapsedRealtime()));
        this.f10363 += m6573;
        return uuid;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final synchronized void m6578(l.C5878 c5878) {
        c5878.f20360--;
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [l.ᩳۚۛ, java.lang.Object] */
    public C3005() {
        ?? obj = new java.lang.Object();
        this.f10362 = new java.util.LinkedHashMap(4, 0.75f, true);
        this.f10364 = obj;
        this.f10361 = org.bouncycastle.crypto.prng.X931RNG.BLOCK128_RESEED_MAX;
        this.f10360 = 16777216L;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m6577() {
        this.f10364.getClass();
        long elapsedRealtime = android.os.SystemClock.elapsedRealtime();
        java.util.Iterator it = this.f10362.values().iterator();
        while (it.hasNext()) {
            l.C5878 c5878 = (l.C5878) it.next();
            if (c5878.f20360 == 0 && (elapsedRealtime - c5878.f20361 >= 120000 || elapsedRealtime - c5878.f20363 >= 300000)) {
                this.f10363 -= c5878.f20359;
                it.remove();
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static long m6573(bin.mt.json.JSONValue jSONValue) {
        long j;
        bin.mt.json.JSONObject.Member member;
        if (jSONValue.isString()) {
            return (jSONValue.asString().length() * 2) + 64;
        }
        if (jSONValue.isArray()) {
            java.util.Iterator it = jSONValue.asArray().iterator();
            j = 64;
            while (it.hasNext()) {
                j += m6573((bin.mt.json.JSONValue) it.next()) + 16;
            }
        } else {
            j = 64;
        }
        if (jSONValue.isObject()) {
            java.util.Iterator it2 = jSONValue.asObject().iterator();
            while (it2.hasNext()) {
                j += m6573(((bin.mt.json.JSONObject.Member) it2.next()).getValue()) + (member.getName().length() * 2) + 64;
            }
        }
        return j;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C1611 m6575(l.C5878 c5878, java.lang.String str, bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONObject jSONObject2, int i) {
        java.lang.String[] strArr;
        int i2;
        bin.mt.json.JSONObject jSONObject3;
        bin.mt.json.JSONObject jSONObject4 = c5878.f20362;
        bin.mt.json.JSONObject jSONObject5 = jSONObject4.getJSONObject(com.alipay.sdk.m.t.e.m);
        bin.mt.json.JSONObject jSONObject6 = new bin.mt.json.JSONObject(jSONObject5);
        jSONObject6.remove("locator");
        int i3 = 0;
        while (true) {
            strArr = f10359;
            i2 = 4;
            if (i3 >= 4) {
                break;
            }
            jSONObject6.put(strArr[i3], bin.mt.json.JSON.array());
            i3++;
        }
        int m33952 = l.C23624.m33952(jSONObject2);
        int m33950 = l.C23624.m33950(jSONObject6);
        int i4 = jSONObject.getInt("phase", 0);
        int i5 = jSONObject.getInt("offset", 0);
        if (i4 < 0 || i4 > 4 || i5 < 0) {
            throw l.C12385.m20276("CURSOR_MISMATCH", "Invalid CFG position.");
        }
        if (m33950 > m33952) {
            int i6 = i4;
            while (true) {
                if (i6 >= 4) {
                    break;
                }
                bin.mt.json.JSONArray jSONArray = jSONObject5.getJSONArray(strArr[i6]);
                int i7 = i6 == i4 ? i5 : 0;
                if (i7 < jSONArray.size()) {
                    m33950 += l.C23624.m33950(jSONArray.get(i7));
                    break;
                }
                i6++;
            }
            throw l.C4674.m9595("mt_apk_native_analyze_control_flow", m6574(str, i4, i5, jSONObject2, i), m33950, true);
        }
        int i8 = 0;
        while (true) {
            if (i4 >= i2) {
                jSONObject3 = jSONObject4;
                break;
            }
            bin.mt.json.JSONArray jSONArray2 = jSONObject5.getJSONArray(strArr[i4]);
            jSONObject3 = jSONObject4;
            bin.mt.json.JSONArray jSONArray3 = jSONObject6.getJSONArray(strArr[i4]);
            java.lang.String[] strArr2 = strArr;
            if (i5 > jSONArray2.size()) {
                throw l.C12385.m20276("CURSOR_MISMATCH", "Invalid CFG record position.");
            }
            if (i5 == jSONArray2.size()) {
                i4++;
                i5 = 0;
            } else {
                bin.mt.json.JSONValue jSONValue = jSONArray2.get(i5);
                m33950 += l.C23624.m33950(jSONValue) + (!jSONArray3.isEmpty());
                if (m33950 <= m33952) {
                    jSONArray3.add(jSONValue);
                    i5++;
                    i8++;
                } else if (i8 == 0) {
                    throw l.C4674.m9595("mt_apk_native_analyze_control_flow", m6574(str, i4, i5, jSONObject2, i), m33950, false);
                }
            }
            i2 = 4;
            jSONObject4 = jSONObject3;
            strArr = strArr2;
        }
        boolean z = i4 < 4;
        jSONObject6.add("locator", jSONObject5.get("locator")).add("pagination", l.C23624.m33954("maxChars", z));
        bin.mt.json.JSONArray jSONArray4 = new bin.mt.json.JSONArray(jSONObject3.getJSONArray("nextActions"));
        if (z) {
            jSONArray4.add(l.C14647.m23066("mt_apk_native_analyze_control_flow", "continue", "Read the next graph records; edges may refer to blocks on other pages.", m6574(str, i4, i5, jSONObject2, i)));
        }
        return new l.C1611(l.C2329.m5276(jSONObject6, jSONArray4));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m6574(java.lang.String str, int i, int i2, bin.mt.json.JSONObject jSONObject, int i3) {
        return new bin.mt.json.JSONObject(jSONObject).put("cursor", l.C23835.m34108("mt_apk_native_analyze_control_flow", jSONObject, i3, bin.mt.json.JSON.object().add("id", str).add("phase", i).add("offset", i2), "cursor", "maxChars"));
    }
}
