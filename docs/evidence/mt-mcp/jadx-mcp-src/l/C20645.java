package l;
/* compiled from: OILX */
/* renamed from: l.᩶ܺ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C20645 {

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final int f71336;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f71337;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f71340;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final int f71341;

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public java.lang.String f71342;

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public final bin.mt.json.JSONObject f71343;

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public long f71344;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f71339 = java.util.UUID.randomUUID().toString();

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public long f71338 = android.os.SystemClock.elapsedRealtime();

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final java.util.HashSet f71335 = new java.util.HashSet();

    public C20645(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONObject jSONObject2 = jSONObject.getJSONObject(com.alipay.sdk.m.t.e.m);
        this.f71343 = jSONObject2;
        this.f71341 = jSONObject2.getInt("scannedBytes");
        this.f71336 = jSONObject2.getInt("scannedRelocations");
        java.util.Iterator it = jSONObject.getJSONArray("nextActions").iterator();
        java.lang.String str = "";
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            if ("continue".equals(asObject.getString("purpose"))) {
                str = asObject.getJSONObject("arguments").getString("cursor", "");
            }
        }
        this.f71337 = str;
        this.f71340 = this.f71343.getJSONObject("pagination").getString("stopReason");
    }
}
