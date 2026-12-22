package l;
/* compiled from: D6W4 */
/* renamed from: l.ۙۡ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C4632 implements l.InterfaceC18257 {

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static l.C4632 f16350;

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public static final byte[] f16351 = new byte[64];

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public static final java.util.concurrent.ScheduledExecutorService f16352 = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(new java.lang.Object());

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public volatile l.C5350 f16353;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final java.security.SecureRandom f16354;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.ConcurrentMapC24317 f16355;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final java.util.concurrent.ScheduledExecutorService f16356;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final l.InterfaceC4106 f16357;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.util.concurrent.atomic.AtomicBoolean f16358;

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public final l.C21153 f16359;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final synchronized java.lang.String m9556(java.lang.String str) {
        l.C23307 c23307;
        c23307 = (l.C23307) this.f16353.f18922.get(str);
        return (c23307 == null || c23307.f80177.isEmpty()) ? null : c23307.f80177;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final synchronized l.C23307 m9558(java.lang.String str) {
        l.C23307 c23307 = (l.C23307) this.f16353.f18922.get(str);
        if (c23307 == null) {
            return null;
        }
        l.C8942 c8942 = (l.C8942) this.f16355.get(str);
        if (c8942 != null) {
            c23307 = new l.C23307(str, c23307.f80176, c23307.f80175, c23307.f80177, c23307.f80174, c8942.f30855, c8942.f30854);
        }
        return c23307;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final synchronized void m9559(java.lang.String str, java.lang.String str2) {
        m9552(str2);
        java.util.ArrayList arrayList = new java.util.ArrayList(this.f16353.f18924);
        l.C23307 c23307 = (l.C23307) this.f16353.f18922.get(str);
        if (c23307 != null) {
            arrayList.set(arrayList.indexOf(c23307), new l.C23307(str, str2, c23307.f80175, c23307.f80177, c23307.f80174, c23307.f80171, c23307.f80172));
            m9560(arrayList);
        } else {
            throw new java.lang.IllegalArgumentException("Unknown MCP credential");
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static synchronized l.C4632 m9553() {
        l.C4632 c4632;
        synchronized (l.C4632.class) {
            if (f16350 == null) {
                f16350 = new l.C4632(l.C17388.f59315, new java.io.File(l.C17388.m26650().getNoBackupFilesDir(), "apk-mcp-credentials.json"));
            }
            c4632 = f16350;
        }
        return c4632;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r11v1, types: [java.util.List] */
    public C4632(l.InterfaceC4106 interfaceC4106, java.io.File file) {
        java.util.ArrayList arrayList;
        boolean z;
        java.util.concurrent.ScheduledExecutorService scheduledExecutorService = f16352;
        this.f16354 = new java.security.SecureRandom();
        this.f16355 = new l.ConcurrentMapC24317();
        this.f16358 = new java.util.concurrent.atomic.AtomicBoolean();
        this.f16357 = interfaceC4106;
        this.f16356 = scheduledExecutorService;
        l.C21153 c21153 = new l.C21153(file);
        this.f16359 = c21153;
        boolean z2 = interfaceC4106.getBoolean("amae", false);
        try {
            arrayList = c21153.m30968();
            z = true;
        } catch (java.io.IOException unused) {
            arrayList = java.util.Collections.EMPTY_LIST;
            z = false;
        }
        this.f16353 = new l.C5350(z2, z, 0L, 0L, arrayList);
    }

    /* JADX WARN: Code restructure failed: missing block: B:51:0x00ea, code lost:
        if (java.security.MessageDigest.isEqual(r3 == null ? l.C4632.f16351 : r3.f80175.getBytes(java.nio.charset.StandardCharsets.US_ASCII), l.C1782.m4102(l.C1782.m4099().digest(r11)).getBytes(java.nio.charset.StandardCharsets.US_ASCII)) != false) goto L48;
     */
    @Override // l.InterfaceC18257
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public final l.C0788 mo9557(l.C19404 r18) {
        /*
            Method dump skipped, instructions count: 331
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C4632.mo9557(l.ᩴ᩺ۛ):l.֨֡᩻");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final boolean m9561(long j, java.lang.String str) {
        l.C5350 c5350 = this.f16353;
        if (c5350.f18925 == j) {
            return c5350.f18921 ? c5350.f18923 && !str.isEmpty() && c5350.f18922.containsKey(str) : str.isEmpty();
        }
        return false;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m9560(java.util.ArrayList arrayList) {
        l.C5350 c5350 = this.f16353;
        try {
            this.f16359.m30969(arrayList);
            this.f16353 = new l.C5350(c5350.f18921, true, c5350.f18920 + 1, c5350.f18925, arrayList);
        } catch (java.io.IOException unused) {
            this.f16353 = new l.C5350(c5350.f18921, false, c5350.f18920 + 1, c5350.f18925, java.util.Collections.EMPTY_LIST);
            throw new java.io.IOException("Cannot save MCP credentials");
        }
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static void m9552(java.lang.String str) {
        if (str != null && !str.trim().isEmpty()) {
            int i = 0;
            if (str.codePointCount(0, str.length()) <= 64) {
                while (i < str.length()) {
                    char charAt = str.charAt(i);
                    if (java.lang.Character.isHighSurrogate(charAt)) {
                        i++;
                        if (i >= str.length() || !java.lang.Character.isLowSurrogate(str.charAt(i))) {
                            throw new java.lang.IllegalArgumentException("Invalid MCP client name");
                        }
                    } else if (java.lang.Character.isLowSurrogate(charAt) || java.lang.Character.isISOControl(charAt)) {
                        throw new java.lang.IllegalArgumentException("Invalid MCP client name");
                    }
                    i++;
                }
                return;
            }
        }
        throw new java.lang.IllegalArgumentException("Invalid MCP client name");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m9555(java.lang.String str, java.lang.String str2, java.lang.String str3) {
        if (str.length() == 66) {
            if (str.startsWith("mtmcp_" + str2 + "_")) {
                java.lang.String substring = str.substring(23);
                if (m9554(43, substring)) {
                    byte[] decode = android.util.Base64.decode(substring, 11);
                    return decode.length == 32 && android.util.Base64.encodeToString(decode, 11).equals(substring) && l.C1782.m4102(l.C1782.m4099().digest(decode)).equals(str3);
                }
                return false;
            }
            return false;
        }
        return false;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m9554(int i, java.lang.String str) {
        if (str.length() == i) {
            for (int i2 = 0; i2 < i; i2++) {
                char charAt = str.charAt(i2);
                if ((charAt >= 'A' && charAt <= 'Z') || ((charAt >= 'a' && charAt <= 'z') || ((charAt >= '0' && charAt <= '9') || charAt == '-' || charAt == '_'))) {
                }
            }
            return true;
        }
        return false;
    }
}
