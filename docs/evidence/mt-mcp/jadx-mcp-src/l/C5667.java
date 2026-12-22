package l;
/* compiled from: 56BZ */
/* renamed from: l.ۚ᩵᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C5667 {

    /* renamed from: ۖ  reason: not valid java name and contains not printable characters */
    public int f19726;

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public boolean f19727;

    /* renamed from: ۘ  reason: not valid java name and contains not printable characters */
    public final long f19728;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public boolean f19729;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public java.lang.String f19730;

    /* renamed from: ۤ  reason: not valid java name and contains not printable characters */
    public long f19733;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public l.C13948 f19735;

    /* renamed from: ۬  reason: not valid java name and contains not printable characters */
    public final java.lang.String f19736;

    /* renamed from: ܶ  reason: not valid java name and contains not printable characters */
    public final int f19738;

    /* renamed from: ܺ  reason: not valid java name and contains not printable characters */
    public long f19739;

    /* renamed from: ܽ  reason: not valid java name and contains not printable characters */
    public java.lang.String f19740;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final int f19741;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public java.lang.String f19742;

    /* renamed from: ᩴ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f19743;

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public final l.C22906 f19744;

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public final long f19745;

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public long f19746;

    /* renamed from: ܳ  reason: not valid java name and contains not printable characters */
    public final long f19737 = java.lang.System.currentTimeMillis();

    /* renamed from: ۠  reason: not valid java name and contains not printable characters */
    public l.C13948 f19731 = l.C13948.m22127("");

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public java.lang.String f19725 = "";

    /* renamed from: ۧ  reason: not valid java name and contains not printable characters */
    public l.EnumC4949 f19734 = l.EnumC4949.RUNNING;

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public final l.C5667 f19732 = (l.C5667) l.C22906.f77941.get();

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:199:0x029f  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public C5667(l.C22906 r18, long r19, java.lang.String r21, bin.mt.json.JSONObject r22, long r23) {
        /*
            Method dump skipped, instructions count: 1738
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C5667.<init>(l.᩹᩵᩻, long, java.lang.String, bin.mt.json.JSONObject, long):void");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m11156(java.lang.String str, java.lang.String str2) {
        this.f19742 = str;
        java.lang.String str3 = this.f19736;
        if (str3.equals("mt_apk_build")) {
            if (this.f19729) {
                return;
            }
            if (str == null) {
                str = "";
            }
            this.f19740 = str;
            return;
        }
        java.lang.String str4 = this.f19740;
        char c = 65535;
        switch (str3.hashCode()) {
            case -224001040:
                if (str3.equals("mt_apk_workspace_delete")) {
                    c = 0;
                    break;
                }
                break;
            case 1642795232:
                if (str3.equals("mt_apk_session_create")) {
                    c = 1;
                    break;
                }
                break;
            case 1853810852:
                if (str3.equals("mt_apk_session_check")) {
                    c = 2;
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
            case 1:
            case 2:
                str4 = l.C14666.m23114(512, str2);
                break;
        }
        this.f19740 = str4;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m11155(bin.mt.json.JSONObject jSONObject) {
        synchronized (this.f19744) {
            this.f19740 = l.C10357.m17564(jSONObject, this.f19736, this.f19740);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m11157(boolean z, l.C13948 c13948) {
        l.C22906 c22906;
        synchronized (this.f19744) {
            if (this.f19727) {
                return;
            }
            this.f19744.f77948.getClass();
            long elapsedRealtime = android.os.SystemClock.elapsedRealtime();
            this.f19746 = elapsedRealtime;
            if (this.f19726 > 0) {
                this.f19733 += java.lang.Math.max(0L, elapsedRealtime - this.f19739);
            }
            this.f19726 = 0;
            this.f19731 = c13948;
            this.f19725 = c13948.f46709;
            this.f19734 = z ? l.EnumC4949.SUCCEEDED : l.EnumC4949.FAILED;
            this.f19727 = true;
            this.f19744.f77949.remove(java.lang.Long.valueOf(this.f19745));
            l.C9259 c9259 = new l.C9259(this);
            this.f19744.f77944.put(java.lang.Long.valueOf(this.f19745), c9259);
            this.f19744.f77943 += l.C9259.m16174(c9259);
            while (true) {
                int size = this.f19744.f77944.size();
                c22906 = this.f19744;
                if (size <= c22906.f77952 && c22906.f77943 <= c22906.f77947) {
                    break;
                }
                c22906.f77943 -= l.C9259.m16174((l.C9259) c22906.f77944.pollFirstEntry().getValue());
            }
            c22906.m33000();
            l.C5667 c5667 = this.f19732;
            if (c5667 == null) {
                l.C22906.f77941.remove();
            } else {
                l.C22906.f77941.set(c5667);
            }
        }
    }
}
