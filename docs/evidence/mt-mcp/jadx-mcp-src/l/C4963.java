package l;
/* compiled from: E6GQ */
/* renamed from: l.ۙ᩶ܶ  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final /* synthetic */ class C4963 implements l.InterfaceC17746, l.InterfaceC18060, l.InterfaceC10883 {
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m10062(java.lang.String str, java.lang.String str2, java.lang.String str3, java.lang.String str4) {
        return bin.mt.json.JSON.object().add(str, str2).add(str3, str4);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.util.Map m10064(java.lang.String str, java.lang.String str2, java.lang.String str3, java.lang.String str4, org.bouncycastle.jcajce.provider.config.ConfigurableProvider configurableProvider) {
        configurableProvider.addAlgorithm(str, str2, org.bouncycastle.jcajce.provider.asymmetric.EC.access$100());
        configurableProvider.addAlgorithm(str3, str4, org.bouncycastle.jcajce.provider.asymmetric.EC.access$100());
        return org.bouncycastle.jcajce.provider.asymmetric.EC.access$100();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m10065(int i, int i2, java.lang.String str, java.lang.String str2, java.lang.StringBuilder sb) {
        sb.append(i);
        sb.append(str);
        sb.append(i2);
        sb.append(str2);
    }

    @Override // l.InterfaceC18060
    public java.lang.Object apply(java.lang.Object obj) {
        java.lang.Long l2 = (java.lang.Long) obj;
        return null;
    }

    @Override // l.InterfaceC17746
    /* renamed from: ᩳ */
    public void mo884(java.lang.Object obj) {
        ((l.InterfaceC22692) obj).getClass();
    }

    @Override // l.InterfaceC10883
    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public void mo10066() {
        l.C3701.f12906.m28076((android.os.CancellationSignal) null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m10063(l.InterfaceC21484 interfaceC21484) {
        java.lang.StringBuilder sb = new java.lang.StringBuilder("MD:");
        if (l.C19877.m29661((java.util.Collection) interfaceC21484.mo1535())) {
            sb.append('<');
            sb.append(l.C19877.m29664(interfaceC21484.mo1535(), ", "));
            sb.append(">:");
        }
        sb.append('(');
        sb.append(l.C19877.m29664(interfaceC21484.mo1529(), ", "));
        sb.append("):");
        sb.append(interfaceC21484.mo1530());
        if (interfaceC21484.mo1531()) {
            sb.append(" VARARG");
        }
        java.util.List mo1534 = interfaceC21484.mo1534();
        if (l.C19877.m29661((java.util.Collection) mo1534)) {
            sb.append(" throws ");
            sb.append(l.C19877.m29664(mo1534, ", "));
        }
        return sb.toString();
    }
}
