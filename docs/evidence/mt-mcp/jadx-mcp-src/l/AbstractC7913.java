package l;
/* compiled from: 27BS */
/* renamed from: l.۟᩺ۛ  reason: contains not printable characters */
/* loaded from: classes4.dex */
public abstract class AbstractC7913 {

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public java.lang.Thread f26986;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final int f26987;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f26988;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public volatile java.net.ServerSocket f26989;

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public static final java.util.regex.Pattern f26983 = java.util.regex.Pattern.compile("([ |\t]*Content-Disposition[ |\t]*:)(.*)", 2);

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static final java.util.regex.Pattern f26982 = java.util.regex.Pattern.compile("([ |\t]*content-type[ |\t]*:)(.*)", 2);

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public static final java.util.regex.Pattern f26984 = java.util.regex.Pattern.compile("[ |\t]*([a-zA-Z]*)[ |\t]*=[ |\t]*['|\"]([^\"^']*)['|\"]");

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public static final java.util.regex.Pattern f26980 = java.util.regex.Pattern.compile("[-!#$%&'*+.^_`|~0-9A-Za-z]+");

    /* renamed from: ۠  reason: not valid java name and contains not printable characters */
    public static final java.util.logging.Logger f26981 = java.util.logging.Logger.getLogger(l.AbstractC7913.class.getName());

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final l.C13658 f26985 = new java.lang.Object();

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public final l.C16530 f26991 = new java.lang.Object();

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public l.InterfaceC0730 f26990 = new l.C15812();

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m14636(char c) {
        if (c < '0' || c > '9') {
            if (c < 'a' || c > 'f') {
                if (c < 'A' || c > 'F') {
                    return -1;
                }
                return c - '7';
            }
            return c - 'W';
        }
        return c - '0';
    }

    /* renamed from: ᩳ */
    public l.C21560 mo14026(l.C19404 c19404) {
        return null;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public boolean mo14643(l.C21560 c21560) {
        java.lang.String str = c21560.f73904;
        if (str != null) {
            return str.toLowerCase().contains("text/") || str.toLowerCase().contains("/json");
        }
        return false;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static final void m14635(java.lang.Object obj) {
        if (obj != null) {
            try {
                if (obj instanceof java.io.Closeable) {
                    ((java.io.Closeable) obj).close();
                } else if (obj instanceof java.net.Socket) {
                    ((java.net.Socket) obj).close();
                } else if (obj instanceof java.net.ServerSocket) {
                    ((java.net.ServerSocket) obj).close();
                } else {
                    throw new java.lang.IllegalArgumentException("Unknown object to close");
                }
            } catch (java.io.IOException e) {
                f26981.log(java.util.logging.Level.SEVERE, "Could not close", (java.lang.Throwable) e);
            }
        }
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, l.۬᩺ۛ] */
    /* JADX WARN: Type inference failed for: r2v1, types: [java.lang.Object, l.ܺ᩺ۛ] */
    public AbstractC7913(java.lang.String str, int i) {
        this.f26988 = str;
        this.f26987 = i;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m14637(java.lang.String str, boolean z) {
        java.lang.StringBuilder sb = new java.lang.StringBuilder(str.length());
        java.io.ByteArrayOutputStream byteArrayOutputStream = new java.io.ByteArrayOutputStream();
        int i = 0;
        while (i < str.length()) {
            char charAt = str.charAt(i);
            if (charAt == '%') {
                byteArrayOutputStream.reset();
                while (i < str.length() && str.charAt(i) == '%') {
                    int i2 = i + 2;
                    if (i2 >= str.length()) {
                        throw new java.lang.IllegalArgumentException("Incomplete percent encoding");
                    }
                    int m14636 = m14636(str.charAt(i + 1));
                    int m146362 = m14636(str.charAt(i2));
                    if (m14636 < 0 || m146362 < 0) {
                        throw new java.lang.IllegalArgumentException("Invalid percent encoding");
                    }
                    byteArrayOutputStream.write((m14636 << 4) + m146362);
                    i += 3;
                }
                sb.append(new java.lang.String(byteArrayOutputStream.toByteArray(), java.nio.charset.Charset.forName(com.alipay.sdk.m.w.a.D)));
            } else {
                if (charAt == '+' && z) {
                    charAt = ' ';
                }
                sb.append(charAt);
                i++;
            }
        }
        return sb.toString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final int m14642() {
        if (this.f26989 == null) {
            return -1;
        }
        return this.f26989.getLocalPort();
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final void m14640() {
        this.f26985.getClass();
        this.f26989 = new java.net.ServerSocket();
        this.f26989.setReuseAddress(true);
        l.RunnableC22278 runnableC22278 = new l.RunnableC22278(this);
        java.lang.Thread thread = new java.lang.Thread(runnableC22278);
        this.f26986 = thread;
        thread.setDaemon(true);
        this.f26986.setName("NanoHttpd Main Listener");
        this.f26986.start();
        while (!runnableC22278.f76069 && runnableC22278.f76068 == null) {
            try {
                java.lang.Thread.sleep(10L);
            } catch (java.lang.Throwable unused) {
            }
        }
        java.io.IOException iOException = runnableC22278.f76068;
        if (iOException != null) {
            throw iOException;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C21560 m14638(l.InterfaceC9349 interfaceC9349, java.lang.String str, java.lang.String str2) {
        byte[] bArr;
        l.C4321 c4321 = new l.C4321(str);
        if (str2 != null) {
            java.lang.String str3 = com.alipay.sdk.m.w.a.D;
            java.lang.String str4 = c4321.f15573;
            try {
                if (!java.nio.charset.Charset.forName(str4 != null ? str4 : com.alipay.sdk.m.w.a.D).newEncoder().canEncode(str2) && str4 == null) {
                    c4321 = new l.C4321(str.concat("; charset=UTF-8"));
                }
                java.lang.String str5 = c4321.f15573;
                if (str5 != null) {
                    str3 = str5;
                }
                bArr = str2.getBytes(str3);
            } catch (java.io.UnsupportedEncodingException e) {
                f26981.log(java.util.logging.Level.SEVERE, "encoding problem, responding nothing", (java.lang.Throwable) e);
                bArr = new byte[0];
            }
            return new l.C21560(interfaceC9349, c4321.f15571, new java.io.ByteArrayInputStream(bArr), bArr.length);
        }
        return new l.C21560(interfaceC9349, str, new java.io.ByteArrayInputStream(new byte[0]), 0L);
    }

    /* renamed from: ۨ */
    public l.C21560 mo14024(l.C19404 c19404) {
        java.util.HashMap hashMap = new java.util.HashMap();
        l.EnumC14376 enumC14376 = c19404.f67314;
        if (l.EnumC14376.PUT.equals(enumC14376) || l.EnumC14376.POST.equals(enumC14376)) {
            try {
                c19404.m29133(hashMap);
            } catch (java.io.IOException e) {
                l.EnumC5039 enumC5039 = l.EnumC5039.INTERNAL_ERROR;
                return m14638(enumC5039, "text/plain", "SERVER INTERNAL ERROR: IOException: " + e.getMessage());
            } catch (l.C22996 e2) {
                return m14638(e2.f78277, "text/plain", e2.getMessage());
            }
        }
        java.util.HashMap hashMap2 = new java.util.HashMap();
        for (java.lang.String str : c19404.f67304.keySet()) {
            hashMap2.put(str, (java.lang.String) ((java.util.List) c19404.f67304.get(str)).get(0));
        }
        hashMap2.put("NanoHttpd.QUERY_STRING", c19404.f67303);
        return m14638(l.EnumC5039.NOT_FOUND, "text/plain", "Not Found");
    }

    /* renamed from: ܿ */
    public void mo14025() {
        try {
            m14635(this.f26989);
            this.f26990.mo1836();
            java.lang.Thread thread = this.f26986;
            if (thread != null) {
                thread.join();
            }
        } catch (java.lang.Exception e) {
            f26981.log(java.util.logging.Level.SEVERE, "Could not stop all connections", (java.lang.Throwable) e);
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final boolean m14641() {
        return (this.f26989 == null || this.f26986 == null || this.f26989.isClosed() || !this.f26986.isAlive()) ? false : true;
    }
}
