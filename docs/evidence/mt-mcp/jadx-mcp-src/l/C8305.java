package l;
/* compiled from: MAK5 */
/* renamed from: l.۠ۨܿ  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final /* synthetic */ class C8305 implements l.InterfaceC23759, l.InterfaceC17746, l.InterfaceC23536, l.InterfaceC12630, l.InterfaceC1347 {

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ int f29115;

    public /* synthetic */ C8305(int i) {
        this.f29115 = i;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static /* bridge */ /* synthetic */ java.lang.Class m15130() {
        return android.content.pm.ShortcutManager.class;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m15131(int i, int i2, int i3, int i4) {
        return ((i * i2) / i3) + i4;
    }

    /* JADX WARN: Removed duplicated region for block: B:53:0x00a9 A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:57:0x009e A[SYNTHETIC] */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static /* synthetic */ long m15132(java.lang.String r27) {
        /*
            Method dump skipped, instructions count: 204
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C8305.m15132(java.lang.String):long");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m15133(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String str2, java.lang.String str3, java.lang.String str4) {
        return l.C23286.m33523(jSONObject.add(str3, l.C23286.m33517(str, str2)), str4);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m15134(int i, java.lang.String str) {
        return str + i;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m15135(java.lang.Exception exc, java.lang.StringBuilder sb) {
        sb.append(exc.toString());
        return sb.toString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m15136(java.lang.String str, java.lang.String str2, java.lang.String str3) {
        return str + str2 + str3;
    }

    @Override // l.InterfaceC23536
    public void accept(java.lang.Object obj) {
        ((java.util.concurrent.ExecutorService) obj).shutdown();
    }

    @Override // l.InterfaceC23759
    public java.lang.Object apply(java.lang.Object obj) {
        switch (this.f29115) {
            case 5:
                return java.lang.Integer.valueOf(((l.C19944) obj).f68906);
            default:
                return ((l.C6816) obj).f23555;
        }
    }

    @Override // l.InterfaceC17746
    /* renamed from: ᩳ */
    public void mo884(java.lang.Object obj) {
        ((l.InterfaceC22692) obj).getClass();
    }

    @Override // l.InterfaceC1347
    /* renamed from: ᩳ */
    public java.lang.String mo1268() {
        return l.C3995.f14617;
    }

    @Override // l.InterfaceC12630
    /* renamed from: ᩳ */
    public void mo1270(l.InterfaceC19094 interfaceC19094, l.AbstractC14066 abstractC14066, boolean z) {
        interfaceC19094.onTransitionPause(abstractC14066);
    }
}
