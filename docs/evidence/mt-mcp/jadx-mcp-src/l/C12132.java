package l;
/* compiled from: RILH */
/* renamed from: l.ۨ᩵᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C12132 {

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.util.LinkedHashMap f41453 = new java.util.LinkedHashMap();

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final java.util.ArrayList f41452 = new java.util.ArrayList();

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m19971(java.lang.String str, java.lang.String str2, java.lang.String str3, l.InterfaceC22209 interfaceC22209) {
        ((l.C7844) l.C17723.computeIfAbsent(this.f41453, str, new l.C22927(0))).f26835.add(new l.C1379(str2, str3, interfaceC22209));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m19969(int i, java.lang.String str) {
        l.C7844 c7844 = (l.C7844) l.C17723.computeIfAbsent(this.f41453, str, new l.C9620(2));
        c7844.f26833 = 1;
        c7844.f26834 = i;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m19970(java.lang.String str, final long j, final long j2) {
        m19971("/".concat(str), "range", l.C19011.m28729(l.C8412.m15214("Expected an integer in ", "..", j), j2, "."), new l.InterfaceC22209() { // from class: l.᩷᩶᩻
            @Override // l.InterfaceC22209
            /* renamed from: ᩳ */
            public final void mo3362(bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONValue jSONValue) {
                try {
                    long longValueExact = l.C3174.m6907(19, jSONValue).longValueExact();
                    if (longValueExact >= j && longValueExact <= j2) {
                        return;
                    }
                } catch (java.lang.RuntimeException unused) {
                }
                throw l.C12385.m20279("Integer is outside the supported range.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
            }
        });
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r0v0, types: [l.᩸᩶᩻, java.lang.Object] */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m19968() {
        m19971("/maxChars", "range", "Expected an integer in 128..131072.", new java.lang.Object());
    }
}
