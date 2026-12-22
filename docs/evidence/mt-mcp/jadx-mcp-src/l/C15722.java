package l;
/* compiled from: J6WT */
/* renamed from: l.ܶ᩵᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final /* synthetic */ class C15722 implements l.InterfaceC16440, l.InterfaceC6619 {

    /* renamed from: ֫  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ java.lang.Object f53560;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ java.lang.Object f53561;

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ java.lang.Object f53562;

    public /* synthetic */ C15722(java.lang.Object obj, java.lang.Object obj2, java.lang.Object obj3) {
        this.f53561 = obj;
        this.f53562 = obj2;
        this.f53560 = obj3;
    }

    @Override // l.InterfaceC6619
    /* renamed from: onMenuItemClick */
    public boolean mo27899onMenuItemClick(android.view.MenuItem menuItem) {
        l.C8391 c8391 = (l.C8391) this.f53561;
        l.C7874 c7874 = ((l.C6543) this.f53560).f22774;
        if (!((l.C16637) this.f53562).m25707(menuItem)) {
            if (menuItem.getItemId() == bin.mt.plus.R.string.MT_Protector_res_0x7f1305b0) {
                c8391.f29311.m1106(c7874.f26912);
            } else {
                l.ActivityC18255 activityC18255 = (l.ActivityC18255) c8391.requireActivity();
                try {
                    java.lang.String m24227 = c8391.f29313.m24227(c7874.f26912);
                    java.lang.String str = c7874.f26912;
                    java.lang.String m27743 = activityC18255.m27743(str);
                    l.C2949 m6435 = l.C2949.m6435();
                    l.C17313 c17313 = m6435.f10155;
                    l.C17313 c173132 = m6435.f10157;
                    m6435.m6439(bin.mt.plus.R.string.MT_Protector_res_0x7f1302cc, m24227);
                    m6435.m6437(bin.mt.plus.R.string.MT_Protector_res_0x7f1302c9, m27743);
                    c173132.f58994 = ".smali";
                    c17313.f58994 = ".smali";
                    m6435.f10154 = 1;
                    m6435.f10156 = str;
                    m6435.m6438(bin.mt.plus.R.string.MT_Protector_res_0x7f1301c3);
                    m6435.f10152 = c7874.m14589();
                    java.lang.String str2 = l.C13443.m21649(str) + ".smali";
                    c173132.f58999 = str2;
                    c17313.f58999 = str2;
                    m6435.m6440(activityC18255);
                } catch (java.io.IOException e) {
                    activityC18255.m20046(e, (android.content.DialogInterface.OnDismissListener) null);
                }
            }
        }
        return true;
    }

    @Override // l.InterfaceC16440
    public l.C1759 run() {
        java.lang.String encodeToString;
        l.C1759 c1759;
        l.C2794 c2794 = (l.C2794) this.f53561;
        l.C23307 c23307 = (l.C23307) this.f53562;
        java.lang.String str = (java.lang.String) this.f53560;
        if (c23307 == null) {
            l.C4632 c4632 = c2794.f9621.f47675;
            synchronized (c4632) {
                l.C4632.m9552(str);
                l.C5350 c5350 = c4632.f16353;
                if (c5350.f18924.size() >= 32) {
                    throw new java.lang.IllegalStateException("MCP credential limit reached");
                }
                do {
                    byte[] bArr = new byte[12];
                    c4632.f16354.nextBytes(bArr);
                    encodeToString = android.util.Base64.encodeToString(bArr, 11);
                } while (c5350.f18922.containsKey(encodeToString));
                byte[] bArr2 = new byte[32];
                c4632.f16354.nextBytes(bArr2);
                java.lang.String encodeToString2 = android.util.Base64.encodeToString(bArr2, 11);
                java.lang.String str2 = "mtmcp_" + encodeToString + "_" + encodeToString2;
                l.C23307 c233072 = new l.C23307(encodeToString, str, l.C1782.m4102(l.C1782.m4099().digest(android.util.Base64.decode(encodeToString2, 11))), str2, java.lang.System.currentTimeMillis(), 0L, "");
                java.util.ArrayList arrayList = new java.util.ArrayList(c5350.f18924);
                arrayList.add(c233072);
                c4632.m9560(arrayList);
                c1759 = new l.C1759(str2);
            }
            return c1759;
        }
        c2794.f9621.f47675.m9559(c23307.f80173, str);
        return null;
    }
}
