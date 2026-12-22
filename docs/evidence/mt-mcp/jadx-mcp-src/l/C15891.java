package l;
/* compiled from: 56G1 */
/* renamed from: l.ܺ֨᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C15891 extends l.C21560 {

    /* renamed from: ۗᩳ  reason: not valid java name and contains not printable characters */
    public final l.C10146 f54075;

    /* renamed from: ۛᩳ  reason: not valid java name and contains not printable characters */
    public final boolean f54076;

    /* renamed from: ۜᩳ  reason: not valid java name and contains not printable characters */
    public final l.C18659 f54077;

    /* renamed from: ۨᩳ  reason: not valid java name and contains not printable characters */
    public final l.C18765 f54078;

    /* renamed from: ܿᩳ  reason: not valid java name and contains not printable characters */
    public boolean f54079;

    /* renamed from: ᩶ᩳ  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ l.C14455 f54080;

    /* renamed from: ᩻ᩳ  reason: not valid java name and contains not printable characters */
    public boolean f54081;

    /* JADX WARN: Illegal instructions before constructor call */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public C15891(l.C14455 r8, l.C18765 r9, java.io.InputStream r10, l.C18659 r11, long r12, boolean r14) {
        /*
            r7 = this;
            if (r10 != 0) goto L4
            r10 = 0
            goto Lf
        L4:
            l.ۤ֨᩻ r6 = new l.ۤ֨᩻
            r0 = r6
            r1 = r8
            r2 = r10
            r3 = r9
            r4 = r12
            r0.<init>(r1, r2, r3, r4)
            r10 = r6
        Lf:
            r7.f54080 = r8
            l.ۙ᩺ۛ r1 = l.EnumC5039.OK
            java.lang.String r2 = "application/octet-stream"
            r0 = r7
            r3 = r10
            r4 = r12
            r0.<init>(r1, r2, r3, r4)
            r7.f54078 = r9
            r7.f54077 = r11
            r7.f54075 = r10
            r7.f54076 = r14
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C15891.<init>(l.ܳ֨᩻, l.ᩴ֨᩻, java.io.InputStream, l.ᩳ᩸᩻, long, boolean):void");
    }

    @Override // l.C21560
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void mo24573(boolean z) {
        this.f54079 = true;
        if (!z) {
            this.f54080.f48156.m21899(this.f54078, l.C13737.m21886("TRANSFER_SEND_FAILED", "The download response could not be completely sent."));
        } else if (this.f54076) {
            l.C13737 c13737 = this.f54080.f48156;
            l.C18765 c18765 = this.f54078;
            synchronized (c13737) {
                java.lang.String str = c18765.f63601;
                if (str != null) {
                    c13737.m21899(c18765, l.C13737.m21886(str, "File transfer was interrupted."));
                }
            }
        } else {
            this.f54080.f48156.m21898(this.f54078, l.C1782.m4102(this.f54075.f35689.digest()), bin.mt.json.JSON.array());
        }
        try {
            close();
        } catch (java.io.IOException unused) {
        }
    }

    @Override // l.C21560, java.io.Closeable, java.lang.AutoCloseable
    public final void close() {
        l.C18659 c18659 = this.f54077;
        l.C18765 c18765 = this.f54078;
        l.C14455 c14455 = this.f54080;
        if (this.f54081) {
            return;
        }
        this.f54081 = true;
        try {
            super.close();
        } finally {
            if (!this.f54079) {
                c14455.f48156.m21899(c18765, l.C13737.m21886("TRANSFER_SEND_FAILED", "The download response was closed before completion."));
            }
            c18659.close();
            c14455.f48156.m21891(c18765);
        }
    }
}
