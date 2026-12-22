package l;
/* compiled from: 27BS */
/* renamed from: l.᩷᩺ۛ  reason: contains not printable characters */
/* loaded from: classes2.dex */
public class C21560 implements java.io.Closeable {

    /* renamed from: ֫  reason: not valid java name and contains not printable characters */
    public final long f73894;

    /* renamed from: ۙ  reason: not valid java name and contains not printable characters */
    public boolean f73895;

    /* renamed from: ۚ  reason: not valid java name and contains not printable characters */
    public boolean f73896;

    /* renamed from: ۟  reason: not valid java name and contains not printable characters */
    public l.EnumC14376 f73897;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public final boolean f73899;

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public boolean f73900;

    /* renamed from: ᩳᩳ  reason: not valid java name and contains not printable characters */
    public final l.InterfaceC9349 f73901;

    /* renamed from: ᩸  reason: not valid java name and contains not printable characters */
    public java.lang.String f73903;

    /* renamed from: ᩹  reason: not valid java name and contains not printable characters */
    public final java.lang.String f73904;

    /* renamed from: ᩺  reason: not valid java name and contains not printable characters */
    public final java.io.InputStream f73905;

    /* renamed from: ֨  reason: not valid java name and contains not printable characters */
    public final java.util.ArrayList f73893 = new java.util.ArrayList();

    /* renamed from: ۡ  reason: not valid java name and contains not printable characters */
    public final l.C23714 f73898 = new l.C23714(this);

    /* renamed from: ᩷  reason: not valid java name and contains not printable characters */
    public final java.util.HashMap f73902 = new java.util.HashMap();

    /* renamed from: ᩳ */
    public void mo24573(boolean z) {
    }

    public C21560(l.InterfaceC9349 interfaceC9349, java.lang.String str, java.io.InputStream inputStream, long j) {
        this.f73901 = interfaceC9349;
        this.f73904 = str;
        if (inputStream == null) {
            this.f73905 = new java.io.ByteArrayInputStream(new byte[0]);
            this.f73894 = 0L;
        } else {
            this.f73905 = inputStream;
            this.f73894 = j;
        }
        this.f73899 = this.f73894 < 0;
        this.f73900 = true;
        this.f73903 = "HTTP/1.1";
        this.f73895 = true;
    }

    @Override // java.io.Closeable, java.lang.AutoCloseable
    public void close() {
        java.io.InputStream inputStream = this.f73905;
        if (inputStream != null) {
            inputStream.close();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m31486(java.lang.String str, java.lang.String str2) {
        m31474(str, str2);
        if ("set-cookie".equalsIgnoreCase(str)) {
            this.f73893.add(new java.util.AbstractMap.SimpleImmutableEntry(str, str2));
            this.f73902.put(str.toLowerCase(java.util.Locale.US), str2);
            return;
        }
        this.f73898.put(str, str2);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m31483() {
        this.f73898.put("connection", "close");
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final boolean m31480() {
        return "close".equals(m31478("connection"));
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final java.lang.String m31478(java.lang.String str) {
        return (java.lang.String) this.f73902.get(str.toLowerCase(java.util.Locale.US));
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final void m31477(java.lang.String str) {
        this.f73903 = "HTTP/1.0".equals(str) ? "HTTP/1.0" : "HTTP/1.1";
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final void m31481(boolean z) {
        this.f73896 = z;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final void m31479(boolean z) {
        this.f73900 = z;
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final void m31476(boolean z) {
        this.f73895 = z;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:105:0x01af A[Catch: all -> 0x01bf, IOException -> 0x01c1, TRY_ENTER, TryCatch #0 {IOException -> 0x01c1, blocks: (B:4:0x0017, B:6:0x0049, B:7:0x004e, B:9:0x0056, B:10:0x0064, B:11:0x006e, B:13:0x0074, B:14:0x008a, B:15:0x0090, B:17:0x0096, B:18:0x00ac, B:20:0x00b4, B:24:0x00bf, B:25:0x00c2, B:45:0x00f4, B:47:0x00fc, B:52:0x0108, B:56:0x0113, B:58:0x0117, B:63:0x0121, B:67:0x012c, B:71:0x0134, B:77:0x013f, B:80:0x014c, B:83:0x0152, B:89:0x0166, B:94:0x017a, B:96:0x0181, B:98:0x0190, B:97:0x018d, B:100:0x0196, B:101:0x01a2, B:102:0x01a5, B:105:0x01af, B:106:0x01b6, B:88:0x0162, B:33:0x00d8, B:35:0x00e0, B:107:0x01b7, B:108:0x01be), top: B:117:0x0015, outer: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:47:0x00fc A[Catch: all -> 0x01bf, IOException -> 0x01c1, TryCatch #0 {IOException -> 0x01c1, blocks: (B:4:0x0017, B:6:0x0049, B:7:0x004e, B:9:0x0056, B:10:0x0064, B:11:0x006e, B:13:0x0074, B:14:0x008a, B:15:0x0090, B:17:0x0096, B:18:0x00ac, B:20:0x00b4, B:24:0x00bf, B:25:0x00c2, B:45:0x00f4, B:47:0x00fc, B:52:0x0108, B:56:0x0113, B:58:0x0117, B:63:0x0121, B:67:0x012c, B:71:0x0134, B:77:0x013f, B:80:0x014c, B:83:0x0152, B:89:0x0166, B:94:0x017a, B:96:0x0181, B:98:0x0190, B:97:0x018d, B:100:0x0196, B:101:0x01a2, B:102:0x01a5, B:105:0x01af, B:106:0x01b6, B:88:0x0162, B:33:0x00d8, B:35:0x00e0, B:107:0x01b7, B:108:0x01be), top: B:117:0x0015, outer: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:54:0x0110  */
    /* JADX WARN: Removed duplicated region for block: B:55:0x0112  */
    /* JADX WARN: Removed duplicated region for block: B:58:0x0117 A[Catch: all -> 0x01bf, IOException -> 0x01c1, TryCatch #0 {IOException -> 0x01c1, blocks: (B:4:0x0017, B:6:0x0049, B:7:0x004e, B:9:0x0056, B:10:0x0064, B:11:0x006e, B:13:0x0074, B:14:0x008a, B:15:0x0090, B:17:0x0096, B:18:0x00ac, B:20:0x00b4, B:24:0x00bf, B:25:0x00c2, B:45:0x00f4, B:47:0x00fc, B:52:0x0108, B:56:0x0113, B:58:0x0117, B:63:0x0121, B:67:0x012c, B:71:0x0134, B:77:0x013f, B:80:0x014c, B:83:0x0152, B:89:0x0166, B:94:0x017a, B:96:0x0181, B:98:0x0190, B:97:0x018d, B:100:0x0196, B:101:0x01a2, B:102:0x01a5, B:105:0x01af, B:106:0x01b6, B:88:0x0162, B:33:0x00d8, B:35:0x00e0, B:107:0x01b7, B:108:0x01be), top: B:117:0x0015, outer: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:69:0x0130 A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:77:0x013f A[Catch: all -> 0x01bf, IOException -> 0x01c1, TRY_LEAVE, TryCatch #0 {IOException -> 0x01c1, blocks: (B:4:0x0017, B:6:0x0049, B:7:0x004e, B:9:0x0056, B:10:0x0064, B:11:0x006e, B:13:0x0074, B:14:0x008a, B:15:0x0090, B:17:0x0096, B:18:0x00ac, B:20:0x00b4, B:24:0x00bf, B:25:0x00c2, B:45:0x00f4, B:47:0x00fc, B:52:0x0108, B:56:0x0113, B:58:0x0117, B:63:0x0121, B:67:0x012c, B:71:0x0134, B:77:0x013f, B:80:0x014c, B:83:0x0152, B:89:0x0166, B:94:0x017a, B:96:0x0181, B:98:0x0190, B:97:0x018d, B:100:0x0196, B:101:0x01a2, B:102:0x01a5, B:105:0x01af, B:106:0x01b6, B:88:0x0162, B:33:0x00d8, B:35:0x00e0, B:107:0x01b7, B:108:0x01be), top: B:117:0x0015, outer: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:80:0x014c A[Catch: all -> 0x01bf, IOException -> 0x01c1, TRY_ENTER, TryCatch #0 {IOException -> 0x01c1, blocks: (B:4:0x0017, B:6:0x0049, B:7:0x004e, B:9:0x0056, B:10:0x0064, B:11:0x006e, B:13:0x0074, B:14:0x008a, B:15:0x0090, B:17:0x0096, B:18:0x00ac, B:20:0x00b4, B:24:0x00bf, B:25:0x00c2, B:45:0x00f4, B:47:0x00fc, B:52:0x0108, B:56:0x0113, B:58:0x0117, B:63:0x0121, B:67:0x012c, B:71:0x0134, B:77:0x013f, B:80:0x014c, B:83:0x0152, B:89:0x0166, B:94:0x017a, B:96:0x0181, B:98:0x0190, B:97:0x018d, B:100:0x0196, B:101:0x01a2, B:102:0x01a5, B:105:0x01af, B:106:0x01b6, B:88:0x0162, B:33:0x00d8, B:35:0x00e0, B:107:0x01b7, B:108:0x01be), top: B:117:0x0015, outer: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:81:0x014f  */
    /* JADX WARN: Removed duplicated region for block: B:83:0x0152 A[Catch: all -> 0x01bf, IOException -> 0x01c1, TryCatch #0 {IOException -> 0x01c1, blocks: (B:4:0x0017, B:6:0x0049, B:7:0x004e, B:9:0x0056, B:10:0x0064, B:11:0x006e, B:13:0x0074, B:14:0x008a, B:15:0x0090, B:17:0x0096, B:18:0x00ac, B:20:0x00b4, B:24:0x00bf, B:25:0x00c2, B:45:0x00f4, B:47:0x00fc, B:52:0x0108, B:56:0x0113, B:58:0x0117, B:63:0x0121, B:67:0x012c, B:71:0x0134, B:77:0x013f, B:80:0x014c, B:83:0x0152, B:89:0x0166, B:94:0x017a, B:96:0x0181, B:98:0x0190, B:97:0x018d, B:100:0x0196, B:101:0x01a2, B:102:0x01a5, B:105:0x01af, B:106:0x01b6, B:88:0x0162, B:33:0x00d8, B:35:0x00e0, B:107:0x01b7, B:108:0x01be), top: B:117:0x0015, outer: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:84:0x015a  */
    /* JADX WARN: Removed duplicated region for block: B:91:0x0174  */
    /* JADX WARN: Type inference failed for: r1v10, types: [java.io.OutputStream, java.io.FilterOutputStream, l.ۚ᩺ۛ] */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public final void m31484(java.io.OutputStream r14) {
        /*
            Method dump skipped, instructions count: 470
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C21560.m31484(java.io.OutputStream):void");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m31475(java.io.PrintWriter printWriter, java.lang.String str, java.lang.String str2) {
        m31474(str, str2);
        printWriter.append((java.lang.CharSequence) str).append(": ").append((java.lang.CharSequence) str2).append("\r\n");
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static void m31474(java.lang.String str, java.lang.String str2) {
        if (str == null || !l.AbstractC7913.f26980.matcher(str).matches()) {
            throw new java.lang.IllegalArgumentException("Invalid HTTP header name");
        }
        if (str2 == null) {
            throw new java.lang.IllegalArgumentException("Invalid HTTP header value");
        }
        for (int i = 0; i < str2.length(); i++) {
            char charAt = str2.charAt(i);
            if ((charAt < ' ' && charAt != '\t') || charAt == 127) {
                throw new java.lang.IllegalArgumentException("Invalid HTTP header value");
            }
        }
        if ("content-length".equalsIgnoreCase(str)) {
            java.lang.String trim = str2.trim();
            if (trim.isEmpty()) {
                throw new java.lang.IllegalArgumentException("Invalid HTTP header value");
            }
            for (int i2 = 0; i2 < trim.length(); i2++) {
                char charAt2 = trim.charAt(i2);
                if (charAt2 < '0' || charAt2 > '9') {
                    throw new java.lang.IllegalArgumentException("Invalid HTTP header value");
                }
            }
            try {
                java.lang.Long.parseLong(trim);
            } catch (java.lang.NumberFormatException e) {
                throw new java.lang.IllegalArgumentException("Invalid HTTP header value", e);
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final long m31482(java.io.PrintWriter printWriter, long j) {
        java.lang.String m31478 = m31478("content-length");
        if (m31478 != null) {
            try {
                return java.lang.Long.parseLong(m31478);
            } catch (java.lang.NumberFormatException unused) {
                l.AbstractC7913.f26981.severe("content-length was no number ".concat(m31478));
                return j;
            }
        }
        printWriter.print("Content-Length: " + j + "\r\n");
        return j;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m31485(java.io.OutputStream outputStream, long j) {
        byte[] bArr = new byte[(int) 16384];
        boolean z = j == -1;
        while (true) {
            int i = (j > 0L ? 1 : (j == 0L ? 0 : -1));
            if (i <= 0 && !z) {
                return;
            }
            int read = this.f73905.read(bArr, 0, (int) (z ? 16384L : java.lang.Math.min(j, 16384L)));
            if (read <= 0) {
                if (i > 0) {
                    throw new java.io.IOException("Response ended before Content-Length");
                }
                return;
            }
            outputStream.write(bArr, 0, read);
            if (!z) {
                j -= read;
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m31487(l.EnumC14376 enumC14376) {
        this.f73897 = enumC14376;
    }
}
