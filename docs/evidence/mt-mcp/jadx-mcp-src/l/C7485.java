package l;
/* compiled from: 56XL */
/* renamed from: l.۟۠᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public class C7485 extends l.C11793 {

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public static final l.C7253 f25787;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public final l.C8731 f25788;

    /* renamed from: ܳ  reason: not valid java name and contains not printable characters */
    public final l.C14455 f25789;

    /* renamed from: ܺ  reason: not valid java name and contains not printable characters */
    public final int f25790;

    /* renamed from: ᩴ  reason: not valid java name and contains not printable characters */
    public final l.C13737 f25791;

    public native C7485(int i, l.C8731 c8731, l.C10061 c10061, l.C1442 c1442, l.C13737 c13737);

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static native java.util.List m14022(l.C8731 c8731, l.C10061 c10061, l.C1442 c1442, l.C13737 c13737);

    static {
        l.ApplicationC17918.m27355(moe.shizuku.server.IShizukuService.Stub.TRANSACTION_attachUserService);
        java.lang.String[] strArr = {"2025-06-18", "2025-03-26"};
        java.util.HashSet hashSet = new java.util.HashSet();
        hashSet.add("2025-11-25");
        for (int i = 0; i < 2; i++) {
            java.lang.String str = strArr[i];
            l.C24189.requireNonNull(str, "supportedProtocolVersion");
            hashSet.add(str);
        }
        f25787 = new l.C7253(hashSet);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m14023(l.C20286 c20286) {
        l.C3977 c3977;
        l.C21850 c21850 = new l.C21850(c20286);
        java.util.concurrent.locks.ReentrantLock reentrantLock = l.C8731.f30170;
        reentrantLock.lock();
        try {
            java.util.ArrayList m18771 = new l.C11159().m18771();
            int size = m18771.size();
            int size2 = m18771.size();
            while (true) {
                size2--;
                if (size2 < 0) {
                    break;
                }
                l.AbstractC22336.m32446();
                if (size <= l.C11434.m19102()) {
                    break;
                }
                try {
                    l.C8731.m15542((l.C3977) m18771.get(size2), c21850);
                    size--;
                } catch (java.io.IOException e) {
                    l.C15222.m23860("MT MCP excess workspace delete failed, workspaceId=" + c3977.f14537, e);
                }
            }
        } finally {
            reentrantLock.unlock();
        }
    }

    /* JADX WARN: Illegal instructions before constructor call */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public C7485(int r7) {
        /*
            r6 = this;
            l.ۡ֫᩻ r2 = new l.ۡ֫᩻
            r2.<init>()
            l.ۢ᩹᩻ r3 = new l.ۢ᩹᩻
            l.ۨ᩸᩻ r0 = l.C5097.f18052
            r3.<init>(r0)
            l.֨᩹᩻ r4 = new l.֨᩹᩻
            r4.<init>(r3)
            l.ܰ֨᩻ r5 = new l.ܰ֨᩻
            l.ۙۡ᩻ r0 = l.C4632.m9553()
            r5.<init>(r3, r4, r0)
            r0 = r6
            r1 = r7
            r0.<init>(r1, r2, r3, r4, r5)
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C7485.<init>(int):void");
    }

    @Override // l.AbstractC7913
    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final void mo14025() {
        boolean z = true;
        this.f25788.f30174 = true;
        java.lang.StringBuilder sb = new java.lang.StringBuilder("MT MCP server stop requested: port=");
        sb.append(this.f25790);
        sb.append(", wasStarted=");
        sb.append((this.f26989 == null || this.f26986 == null) ? false : false);
        sb.append(", alive=");
        sb.append(m14641());
        sb.append(", listeningPort=");
        sb.append(m14642());
        l.C15222.m23860(sb.toString(), new java.lang.Throwable("MT MCP server stop trace"));
        try {
            this.f25791.close();
            super.mo14025();
        } finally {
            try {
                this.f25788.m15545();
            } catch (java.lang.Exception e) {
                l.C15222.m23860("MT MCP smali cache shutdown failed", e);
            }
        }
    }

    @Override // l.AbstractC7913
    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C21560 mo14024(l.C19404 c19404) {
        if (c19404.f67305.startsWith("/mcp/files/")) {
            if (!m19588(c19404)) {
                l.C21560 m14638 = l.AbstractC7913.m14638(l.EnumC5039.FORBIDDEN, "text/plain", "Origin is not allowed");
                m14638.m31483();
                return m14638;
            }
            l.C14455 c14455 = this.f25789;
            l.C13737 c13737 = c14455.f48156;
            try {
                l.C18765 m21890 = c13737.m21890(c19404);
                if (m21890 == null) {
                    return l.C14455.m22707(l.EnumC5039.OK, l.C2329.m5276(c13737.m21893(c13737.m21894(c19404)), bin.mt.json.JSON.array()));
                }
                if (m21890.f63597.f41834) {
                    l.C21560 m22708 = c14455.m22708(m21890);
                    c13737.m21891(m21890);
                    return m22708;
                }
                return c14455.m22709(m21890);
            } catch (java.io.IOException | java.lang.RuntimeException unused) {
                e = l.C12385.m20275("TRANSFER_IO_ERROR", "File transfer could not complete; query its recorded result.");
                if (0 != 0) {
                    c13737.m21899((l.C18765) null, e);
                    c13737.m21891((l.C18765) null);
                }
                return l.C14455.m22707(l.C14455.m22706(e), l.C13737.m21885(e));
            } catch (l.C12385 e) {
                e = e;
                if (0 != 0) {
                    c13737.m21899((l.C18765) null, e);
                    c13737.m21891((l.C18765) null);
                }
                return l.C14455.m22707(l.C14455.m22706(e), l.C13737.m21885(e));
            }
        }
        java.lang.String str = c19404.f67305;
        java.lang.String str2 = this.f40444;
        if (!str2.equals(str)) {
            l.C21560 m146382 = l.AbstractC7913.m14638(l.EnumC5039.NOT_FOUND, "text/plain; charset=UTF-8", "Not Found");
            l.C11793.m19585(c19404, m146382);
            return m146382;
        }
        l.EnumC14376 enumC14376 = c19404.f67314;
        if (enumC14376 == l.EnumC14376.GET) {
            l.C21560 m146383 = l.AbstractC7913.m14638(l.EnumC5039.METHOD_NOT_ALLOWED, "text/plain; charset=UTF-8", l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130617, this.f40443));
            m146383.m31486("Allow", "POST");
            l.C11793.m19585(c19404, m146383);
            return m146383;
        } else if (enumC14376 != l.EnumC14376.POST) {
            l.C21560 m146384 = l.AbstractC7913.m14638(l.EnumC5039.METHOD_NOT_ALLOWED, "text/plain; charset=UTF-8", l.C8305.m15136("Only POST ", str2, " is supported"));
            m146384.m31486("Allow", "POST");
            l.C11793.m19585(c19404, m146384);
            return m146384;
        } else {
            java.lang.String str3 = (java.lang.String) c19404.f67299.get("accept");
            if (str3 != null && !str3.trim().isEmpty()) {
                java.util.HashSet hashSet = new java.util.HashSet();
                for (java.lang.String str4 : str3.split(",")) {
                    java.lang.String lowerCase = str4.split(com.alipay.sdk.m.y.l.b, 2)[0].trim().toLowerCase(java.util.Locale.ROOT);
                    if (!lowerCase.isEmpty()) {
                        hashSet.add(lowerCase);
                    }
                }
                if (!hashSet.contains("application/json") && !hashSet.contains("application/*") && !hashSet.contains("*/*")) {
                    l.C21560 m146385 = l.AbstractC7913.m14638(l.EnumC5039.NOT_ACCEPTABLE, "text/plain; charset=UTF-8", "Accept must allow application/json");
                    l.C11793.m19585(c19404, m146385);
                    return m146385;
                }
            }
            if (!m19588(c19404)) {
                l.C21560 m146386 = l.AbstractC7913.m14638(l.EnumC5039.FORBIDDEN, "text/plain; charset=UTF-8", "Origin is not allowed");
                l.C11793.m19585(c19404, m146386);
                return m146386;
            }
            l.C0788 mo9557 = this.f40441.mo9557(c19404);
            l.C21560 c21560 = mo9557.f2991;
            if (c21560 != null) {
                l.C11793.m19585(c19404, c21560);
                return c21560;
            }
            int m14642 = m14642() > 0 ? m14642() : this.f40442;
            java.lang.ThreadLocal threadLocal = l.C5329.f18854;
            l.C5329 c5329 = (l.C5329) threadLocal.get();
            threadLocal.set(new l.C5329(c19404, mo9557, m14642));
            try {
                l.C21560 m19586 = m19586(c19404);
                if (c5329 == null) {
                    threadLocal.remove();
                    return m19586;
                }
                threadLocal.set(c5329);
                return m19586;
            } catch (java.lang.Throwable th) {
                java.lang.ThreadLocal threadLocal2 = l.C5329.f18854;
                if (c5329 == null) {
                    threadLocal2.remove();
                } else {
                    threadLocal2.set(c5329);
                }
                throw th;
            }
        }
    }

    @Override // l.AbstractC7913
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C21560 mo14026(l.C19404 c19404) {
        if (c19404.f67305.startsWith("/mcp/files/")) {
            if (m19588(c19404)) {
                l.C14455 c14455 = this.f25789;
                c14455.getClass();
                try {
                    c14455.f48156.m21894(c19404);
                    return null;
                } catch (l.C12385 e) {
                    return l.C14455.m22707(l.C14455.m22706(e), l.C13737.m21885(e));
                }
            }
            l.C21560 m14638 = l.AbstractC7913.m14638(l.EnumC5039.FORBIDDEN, "text/plain", "Origin is not allowed");
            m14638.m31483();
            return m14638;
        }
        return null;
    }
}
