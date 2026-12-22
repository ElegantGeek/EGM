package l;
/* compiled from: 27BS */
/* renamed from: l.ᩴ᩺ۛ  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C19404 implements l.InterfaceC12940 {

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public java.lang.String f67297;

    /* renamed from: ۖ  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ l.AbstractC7913 f67298;

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public java.util.HashMap f67299;

    /* renamed from: ۘ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f67300;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public boolean f67301;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public l.RunnableC0642 f67302;

    /* renamed from: ۠  reason: not valid java name and contains not printable characters */
    public java.lang.String f67303;

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public java.util.HashMap f67304;

    /* renamed from: ۤ  reason: not valid java name and contains not printable characters */
    public java.lang.String f67305;

    /* renamed from: ۧ  reason: not valid java name and contains not printable characters */
    public long f67306;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public java.lang.String f67307;

    /* renamed from: ۬  reason: not valid java name and contains not printable characters */
    public final l.C10785 f67308;

    /* renamed from: ܶ  reason: not valid java name and contains not printable characters */
    public int f67309;

    /* renamed from: ܽ  reason: not valid java name and contains not printable characters */
    public int f67310;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public l.C17248 f67311;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.util.ArrayList f67312 = new java.util.ArrayList();

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public final java.io.OutputStream f67313;

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public l.EnumC14376 f67314;

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public final l.C2166 f67315;

    /* JADX WARN: Type inference failed for: r1v2, types: [java.io.BufferedInputStream, l.֫᩺ۛ] */
    public C19404(l.AbstractC7913 abstractC7913, l.C10785 c10785, java.io.InputStream inputStream, java.io.OutputStream outputStream, java.net.InetAddress inetAddress) {
        this.f67298 = abstractC7913;
        this.f67308 = c10785;
        this.f67315 = new java.io.BufferedInputStream(inputStream, 8192);
        this.f67313 = outputStream;
        this.f67300 = (inetAddress.isLoopbackAddress() || inetAddress.isAnyLocalAddress()) ? "127.0.0.1" : inetAddress.getHostAddress().toString();
        if (!inetAddress.isLoopbackAddress() && !inetAddress.isAnyLocalAddress()) {
            inetAddress.getHostName().getClass();
        }
        this.f67299 = new java.util.HashMap();
    }

    /* JADX WARN: Removed duplicated region for block: B:41:0x00aa A[Catch: IOException -> 0x0158, TRY_ENTER, TryCatch #2 {IOException -> 0x0158, blocks: (B:3:0x0002, B:6:0x0009, B:8:0x0014, B:10:0x001d, B:12:0x0026, B:14:0x002f, B:18:0x0044, B:19:0x004f, B:25:0x0061, B:28:0x006f, B:31:0x0078, B:32:0x008d, B:33:0x008e, B:36:0x0096, B:38:0x00a0, B:41:0x00aa, B:43:0x00ba, B:45:0x00c8, B:46:0x00d3, B:48:0x00e5, B:51:0x00ec, B:52:0x00f5, B:53:0x00f6, B:55:0x00fc, B:58:0x0103, B:59:0x010c, B:60:0x010d, B:61:0x0116, B:62:0x011d, B:63:0x011e, B:64:0x0125, B:65:0x0126, B:67:0x012e, B:70:0x0135, B:71:0x013e, B:72:0x013f, B:22:0x0055, B:23:0x005c, B:24:0x005d, B:75:0x0146, B:76:0x014d, B:77:0x014e, B:78:0x0157), top: B:86:0x0002, inners: #0, #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:88:0x011e A[SYNTHETIC] */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public final void m29131(java.io.BufferedReader r9, java.util.HashMap r10, java.util.HashMap r11, java.util.HashMap r12) {
        /*
            Method dump skipped, instructions count: 364
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C19404.m29131(java.io.BufferedReader, java.util.HashMap, java.util.HashMap, java.util.HashMap):void");
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static void m29120(java.util.HashMap hashMap) {
        java.lang.String str = (java.lang.String) hashMap.get("transfer-encoding");
        if (str != null && !str.trim().isEmpty()) {
            throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Transfer-Encoding is not supported.");
        }
        java.lang.String str2 = (java.lang.String) hashMap.get("content-length");
        if (str2 == null) {
            return;
        }
        if (str2.isEmpty()) {
            throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Invalid Content-Length.");
        }
        for (int i = 0; i < str2.length(); i++) {
            char charAt = str2.charAt(i);
            if (charAt < '0' || charAt > '9') {
                throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Invalid Content-Length.");
            }
        }
        try {
            java.lang.Long.parseLong(str2);
        } catch (java.lang.NumberFormatException e) {
            throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Invalid Content-Length.", e);
        }
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final void m29125() {
        java.lang.String str = (java.lang.String) this.f67299.get("expect");
        if (str == null || str.trim().isEmpty()) {
            return;
        }
        java.lang.String[] split = str.split(",");
        int length = split.length;
        boolean z = false;
        int i = 0;
        boolean z2 = false;
        while (true) {
            if (i >= length) {
                z = z2;
                break;
            }
            java.lang.String trim = split[i].trim();
            if (!trim.isEmpty()) {
                if (!"100-continue".equalsIgnoreCase(trim)) {
                    break;
                }
                z2 = true;
            }
            i++;
        }
        if (!z) {
            throw new l.C22996(l.EnumC5039.EXPECTATION_FAILED, "EXPECTATION FAILED: Unsupported Expect header.");
        }
        if (!"HTTP/1.1".equals(this.f67297)) {
            throw new l.C22996(l.EnumC5039.EXPECTATION_FAILED, "EXPECTATION FAILED: Expect header requires HTTP/1.1.");
        }
        if (this.f67306 > 0) {
            byte[] bytes = l.C19789.m29543(new java.lang.StringBuilder(), this.f67297, " 100 Continue\r\n\r\n").getBytes(java.nio.charset.Charset.forName("US-ASCII"));
            java.io.OutputStream outputStream = this.f67313;
            outputStream.write(bytes);
            outputStream.flush();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m29134(l.C4321 c4321, java.nio.ByteBuffer byteBuffer, java.util.HashMap hashMap, java.util.HashMap hashMap2) {
        java.lang.String str = c4321.f15573;
        java.lang.String str2 = c4321.f15574;
        try {
            int[] m29123 = m29123(byteBuffer, str2.getBytes(java.nio.charset.Charset.forName("US-ASCII")));
            int i = 2;
            try {
                if (m29123.length < 2) {
                    throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Content type is multipart/form-data but contains less than two boundary strings.");
                }
                int i2 = 1024;
                byte[] bArr = new byte[1024];
                int i3 = 0;
                int i4 = 0;
                int i5 = 0;
                while (i4 < m29123.length - 1) {
                    byteBuffer.position(m29123[i4]);
                    int remaining = byteBuffer.remaining() < i2 ? byteBuffer.remaining() : 1024;
                    byteBuffer.get(bArr, i3, remaining);
                    java.io.ByteArrayInputStream byteArrayInputStream = new java.io.ByteArrayInputStream(bArr, i3, remaining);
                    java.lang.String str3 = com.alipay.sdk.m.w.a.D;
                    java.io.BufferedReader bufferedReader = new java.io.BufferedReader(new java.io.InputStreamReader(byteArrayInputStream, java.nio.charset.Charset.forName(str != null ? str : com.alipay.sdk.m.w.a.D)), remaining);
                    java.lang.String readLine = bufferedReader.readLine();
                    if (readLine == null || !readLine.contains(str2)) {
                        throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Content type is multipart/form-data but chunk does not start with boundary.");
                    }
                    java.lang.String readLine2 = bufferedReader.readLine();
                    java.lang.String str4 = null;
                    java.lang.String str5 = null;
                    java.lang.String str6 = null;
                    int i6 = 2;
                    while (readLine2 != null && readLine2.trim().length() > 0) {
                        java.lang.String str7 = str2;
                        java.util.regex.Matcher matcher = l.AbstractC7913.f26983.matcher(readLine2);
                        if (matcher.matches()) {
                            java.util.regex.Matcher matcher2 = l.AbstractC7913.f26984.matcher(matcher.group(i));
                            while (matcher2.find()) {
                                java.lang.String group = matcher2.group(1);
                                java.lang.String str8 = str3;
                                if ("name".equalsIgnoreCase(group)) {
                                    str4 = matcher2.group(2);
                                } else if ("filename".equalsIgnoreCase(group)) {
                                    java.lang.String group2 = matcher2.group(2);
                                    if (!group2.isEmpty()) {
                                        if (i5 > 0) {
                                            i5++;
                                            str4 = str4 + java.lang.String.valueOf(i5);
                                        } else {
                                            i5++;
                                        }
                                    }
                                    str5 = group2;
                                }
                                str3 = str8;
                            }
                        }
                        java.lang.String str9 = str3;
                        java.util.regex.Matcher matcher3 = l.AbstractC7913.f26982.matcher(readLine2);
                        if (matcher3.matches()) {
                            str6 = matcher3.group(2).trim();
                        }
                        readLine2 = bufferedReader.readLine();
                        i6++;
                        i = 2;
                        str3 = str9;
                        str2 = str7;
                    }
                    java.lang.String str10 = str2;
                    java.lang.String str11 = str3;
                    int i7 = 0;
                    while (true) {
                        int i8 = i6 - 1;
                        if (i6 <= 0) {
                            break;
                        }
                        while (true) {
                            byte b = bArr[i7];
                            i7++;
                            if (b != 10) {
                            }
                        }
                        i6 = i8;
                    }
                    if (i7 >= remaining - 4) {
                        throw new l.C22996(l.EnumC5039.INTERNAL_ERROR, "Multipart header size exceeds MAX_HEADER_SIZE.");
                    }
                    int i9 = m29123[i4] + i7;
                    i4++;
                    int i10 = m29123[i4] - 4;
                    byteBuffer.position(i9);
                    java.util.List list = (java.util.List) hashMap.get(str4);
                    if (list == null) {
                        list = new java.util.ArrayList();
                        hashMap.put(str4, list);
                    }
                    if (str6 == null) {
                        byte[] bArr2 = new byte[i10 - i9];
                        byteBuffer.get(bArr2);
                        list.add(new java.lang.String(bArr2, str != null ? str : str11));
                    } else {
                        java.lang.String m29129 = m29129(byteBuffer, i9, i10 - i9, str5);
                        if (!hashMap2.containsKey(str4)) {
                            hashMap2.put(str4, m29129);
                        } else {
                            int i11 = 2;
                            while (true) {
                                if (!hashMap2.containsKey(str4 + i11)) {
                                    break;
                                }
                                i11++;
                            }
                            hashMap2.put(str4 + i11, m29129);
                        }
                        list.add(str5);
                    }
                    i2 = 1024;
                    i = 2;
                    str2 = str10;
                    i3 = 0;
                }
            } catch (l.C22996 e) {
            } catch (java.lang.Exception e2) {
                e = e2;
                throw new l.C22996(l.EnumC5039.INTERNAL_ERROR, e.toString());
            }
        } catch (l.C22996 e3) {
            throw e3;
        } catch (java.lang.Exception e4) {
            e = e4;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m29132(java.lang.String str, java.util.Map map) {
        java.lang.String trim;
        java.lang.String str2;
        if (str == null) {
            this.f67303 = "";
            return;
        }
        this.f67303 = str;
        java.util.StringTokenizer stringTokenizer = new java.util.StringTokenizer(str, com.alipay.sdk.m.w.a.p);
        while (stringTokenizer.hasMoreTokens()) {
            java.lang.String nextToken = stringTokenizer.nextToken();
            int indexOf = nextToken.indexOf(61);
            if (indexOf >= 0) {
                try {
                    trim = l.AbstractC7913.m14637(nextToken.substring(0, indexOf), true).trim();
                    try {
                        str2 = l.AbstractC7913.m14637(nextToken.substring(indexOf + 1), true);
                    } catch (java.lang.IllegalArgumentException e) {
                        throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Malformed percent-encoding.", e);
                    }
                } catch (java.lang.IllegalArgumentException e2) {
                    throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Malformed percent-encoding.", e2);
                }
            } else {
                try {
                    trim = l.AbstractC7913.m14637(nextToken, true).trim();
                    str2 = "";
                } catch (java.lang.IllegalArgumentException e3) {
                    throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Malformed percent-encoding.", e3);
                }
            }
            java.util.List list = (java.util.List) map.get(trim);
            if (list == null) {
                list = new java.util.ArrayList();
                map.put(trim, list);
            }
            list.add(str2);
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final void m29127() {
        l.AbstractC7913 abstractC7913 = this.f67298;
        l.C10785 c10785 = this.f67308;
        l.C2166 c2166 = this.f67315;
        java.io.OutputStream outputStream = this.f67313;
        try {
            try {
                try {
                    try {
                        try {
                            byte[] bArr = new byte[8192];
                            boolean z = false;
                            this.f67309 = 0;
                            this.f67310 = 0;
                            this.f67297 = "HTTP/1.1";
                            m29130();
                            c2166.mark(8192);
                            try {
                                int read = c2166.read(bArr, 0, 8192);
                                if (read == -1) {
                                    l.AbstractC7913.m14635(c2166);
                                    l.AbstractC7913.m14635(outputStream);
                                    throw new java.net.SocketException("NanoHttpd Shutdown");
                                }
                                while (read > 0) {
                                    int i = this.f67310 + read;
                                    this.f67310 = i;
                                    int m29121 = m29121(i, bArr);
                                    this.f67309 = m29121;
                                    if (m29121 > 0) {
                                        break;
                                    }
                                    int i2 = this.f67310;
                                    read = c2166.read(bArr, i2, 8192 - i2);
                                }
                                int i3 = this.f67309;
                                if (i3 == 0) {
                                    throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Header section too large.");
                                }
                                if (i3 < this.f67310) {
                                    c2166.reset();
                                    c2166.skip(this.f67309);
                                }
                                this.f67304 = new java.util.HashMap();
                                java.util.HashMap hashMap = this.f67299;
                                if (hashMap == null) {
                                    this.f67299 = new java.util.HashMap();
                                } else {
                                    hashMap.clear();
                                }
                                java.io.BufferedReader bufferedReader = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.ByteArrayInputStream(bArr, 0, this.f67310)));
                                java.util.HashMap hashMap2 = new java.util.HashMap();
                                this.f67303 = null;
                                this.f67312.clear();
                                m29131(bufferedReader, hashMap2, this.f67304, this.f67299);
                                m29120(this.f67299);
                                this.f67306 = m29126();
                                l.EnumC14376 m22632 = l.EnumC14376.m22632((java.lang.String) hashMap2.get(com.alipay.sdk.m.t.e.s));
                                this.f67314 = m22632;
                                if (m22632 == null) {
                                    l.EnumC5039 enumC5039 = l.EnumC5039.BAD_REQUEST;
                                    throw new l.C22996(enumC5039, "BAD REQUEST: Syntax error. HTTP verb " + ((java.lang.String) hashMap2.get(com.alipay.sdk.m.t.e.s)) + " unhandled.");
                                }
                                this.f67305 = (java.lang.String) hashMap2.get("uri");
                                c2166.m4970();
                                java.lang.String str = this.f67300;
                                if (str != null) {
                                    this.f67299.put("remote-addr", str);
                                    this.f67299.put("http-client-ip", str);
                                }
                                this.f67311 = new l.C17248(this.f67299);
                                java.lang.String str2 = (java.lang.String) this.f67299.get("connection");
                                boolean equals = "HTTP/1.1".equals(this.f67297);
                                boolean z2 = equals && (str2 == null || !str2.matches("(?i).*close.*"));
                                l.C21560 mo14026 = abstractC7913.mo14026(this);
                                if (mo14026 == null) {
                                    m29125();
                                    mo14026 = abstractC7913.mo14024(this);
                                }
                                if (mo14026 == null) {
                                    throw new l.C22996(l.EnumC5039.INTERNAL_ERROR, "SERVER INTERNAL ERROR: Serve() returned a null response.");
                                }
                                if (m29124()) {
                                    mo14026.m31483();
                                }
                                java.lang.String str3 = (java.lang.String) this.f67299.get("accept-encoding");
                                this.f67311.m26457(mo14026);
                                mo14026.m31477(m29128());
                                mo14026.m31487(this.f67314);
                                mo14026.m31479(equals);
                                if (equals && abstractC7913.mo14643(mo14026) && m29122(str3)) {
                                    z = true;
                                }
                                mo14026.m31481(z);
                                mo14026.m31476(z2);
                                mo14026.m31484(outputStream);
                                if (!z2 || mo14026.m31480()) {
                                    throw new java.net.SocketException("NanoHttpd Shutdown");
                                }
                                m29130();
                                l.AbstractC7913.m14635(mo14026);
                                c10785.m18338();
                            } catch (javax.net.ssl.SSLException e) {
                                throw e;
                            } catch (java.io.IOException unused) {
                                l.AbstractC7913.m14635(c2166);
                                l.AbstractC7913.m14635(outputStream);
                                throw new java.net.SocketException("NanoHttpd Shutdown");
                            }
                        } catch (l.C22996 e2) {
                            l.C21560 m14638 = l.AbstractC7913.m14638(e2.m33139(), "text/plain", e2.getMessage());
                            m14638.m31477(m29128());
                            m14638.m31483();
                            m14638.m31484(outputStream);
                            l.AbstractC7913.m14635(outputStream);
                        }
                    } catch (java.net.SocketTimeoutException e3) {
                        throw e3;
                    }
                } catch (javax.net.ssl.SSLException e4) {
                    l.EnumC5039 enumC50392 = l.EnumC5039.INTERNAL_ERROR;
                    l.C21560 m146382 = l.AbstractC7913.m14638(enumC50392, "text/plain", "SSL PROTOCOL FAILURE: " + e4.getMessage());
                    m146382.m31477(m29128());
                    m146382.m31484(outputStream);
                    l.AbstractC7913.m14635(outputStream);
                }
            } catch (java.net.SocketException e5) {
                throw e5;
            } catch (java.io.IOException e6) {
                l.EnumC5039 enumC50393 = l.EnumC5039.INTERNAL_ERROR;
                l.C21560 m146383 = l.AbstractC7913.m14638(enumC50393, "text/plain", "SERVER INTERNAL ERROR: IOException: " + e6.getMessage());
                m146383.m31477(m29128());
                m146383.m31484(outputStream);
                l.AbstractC7913.m14635(outputStream);
            }
        } finally {
            m29130();
            l.AbstractC7913.m14635((java.lang.Object) null);
            c10785.m18338();
        }
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final java.lang.String m29128() {
        return "HTTP/1.0".equals(this.f67297) ? "HTTP/1.0" : "HTTP/1.1";
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m29121(int i, byte[] bArr) {
        int i2;
        int i3 = 0;
        while (true) {
            int i4 = i3 + 1;
            if (i4 >= i) {
                return 0;
            }
            byte b = bArr[i3];
            if (b == 13 && bArr[i4] == 10 && (i2 = i3 + 3) < i && bArr[i3 + 2] == 13 && bArr[i2] == 10) {
                return i3 + 4;
            }
            if (b == 10 && bArr[i4] == 10) {
                return i3 + 2;
            }
            i3 = i4;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int[] m29123(java.nio.ByteBuffer byteBuffer, byte[] bArr) {
        int length;
        int length2;
        if (bArr.length == 0 || byteBuffer.limit() < bArr.length + 2) {
            return new int[0];
        }
        java.util.ArrayList arrayList = new java.util.ArrayList();
        int limit = byteBuffer.limit();
        int i = 0;
        while (i <= limit - bArr.length) {
            boolean z = true;
            boolean z2 = i == 2 && byteBuffer.get(0) == 45 && byteBuffer.get(1) == 45;
            z = (i >= 4 && byteBuffer.get(i + (-4)) == 13 && byteBuffer.get(i + (-3)) == 10 && byteBuffer.get(i + (-2)) == 45 && byteBuffer.get(i + (-1)) == 45) ? false : false;
            if ((z2 || z) && (length2 = (length = bArr.length + i) + 1) < limit && ((byteBuffer.get(length) == 13 && byteBuffer.get(length2) == 10) || (byteBuffer.get(length) == 45 && byteBuffer.get(length2) == 45))) {
                int i2 = 0;
                while (true) {
                    if (i2 < bArr.length) {
                        if (byteBuffer.get(i + i2) != bArr[i2]) {
                            break;
                        }
                        i2++;
                    } else {
                        arrayList.add(java.lang.Integer.valueOf(i));
                        break;
                    }
                }
            }
            i++;
        }
        int[] iArr = new int[arrayList.size()];
        for (int i3 = 0; i3 < arrayList.size(); i3++) {
            iArr[i3] = ((java.lang.Integer) arrayList.get(i3)).intValue();
        }
        return iArr;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m29130() {
        this.f67307 = null;
        this.f67301 = false;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m29133(java.util.HashMap hashMap) {
        long parseLong;
        java.io.RandomAccessFile randomAccessFile;
        java.io.ByteArrayOutputStream byteArrayOutputStream;
        java.io.DataOutput dataOutput;
        java.nio.channels.FileChannel convertMaybeLegacyFileChannelFromLibrary;
        java.nio.ByteBuffer map;
        java.io.RandomAccessFile randomAccessFile2 = null;
        try {
            parseLong = this.f67299.containsKey("content-length") ? java.lang.Long.parseLong((java.lang.String) this.f67299.get("content-length")) : 0L;
            if (parseLong >= com.tencent.mm.opensdk.constants.ConstantsAPI.AppSupportContentFlag.MMAPP_SUPPORT_XLS) {
                try {
                    l.C10785 c10785 = this.f67308;
                    l.C2884 c2884 = new l.C2884(c10785.f37557);
                    c10785.f37558.add(c2884);
                    randomAccessFile = new java.io.RandomAccessFile(c2884.f10002.getAbsolutePath(), l.EnumC3610.f12653);
                    byteArrayOutputStream = null;
                    dataOutput = randomAccessFile;
                } catch (java.lang.Exception e) {
                    throw new java.lang.Error(e);
                }
            } else {
                java.io.ByteArrayOutputStream byteArrayOutputStream2 = new java.io.ByteArrayOutputStream();
                dataOutput = new java.io.DataOutputStream(byteArrayOutputStream2);
                byteArrayOutputStream = byteArrayOutputStream2;
                randomAccessFile = null;
            }
        } catch (java.lang.Throwable th) {
            th = th;
        }
        try {
            byte[] bArr = new byte[512];
            while (parseLong > 0) {
                int read = this.f67315.read(bArr, 0, (int) java.lang.Math.min(parseLong, 512L));
                this.f67310 = read;
                if (read <= 0) {
                    throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Request body ended before Content-Length.");
                }
                parseLong -= read;
                dataOutput.write(bArr, 0, read);
            }
            if (byteArrayOutputStream != null) {
                map = java.nio.ByteBuffer.wrap(byteArrayOutputStream.toByteArray(), 0, byteArrayOutputStream.size());
            } else {
                convertMaybeLegacyFileChannelFromLibrary = l.C1015.convertMaybeLegacyFileChannelFromLibrary(randomAccessFile.getChannel());
                map = convertMaybeLegacyFileChannelFromLibrary.map(java.nio.channels.FileChannel.MapMode.READ_ONLY, 0L, randomAccessFile.length());
                randomAccessFile.seek(0L);
            }
            if (l.EnumC14376.POST.equals(this.f67314)) {
                l.C4321 c4321 = new l.C4321((java.lang.String) this.f67299.get(com.alipay.sdk.m.t.e.f));
                java.lang.String str = c4321.f15572;
                if ("multipart/form-data".equalsIgnoreCase(str)) {
                    java.lang.String str2 = c4321.f15574;
                    if (str2 == null || str2.isEmpty()) {
                        throw new l.C22996(l.EnumC5039.BAD_REQUEST, "BAD REQUEST: Content type is multipart/form-data but boundary missing. Usage: GET /example/file.html");
                    }
                    m29134(c4321, map, this.f67304, hashMap);
                } else {
                    byte[] bArr2 = new byte[map.remaining()];
                    map.get(bArr2);
                    java.lang.String str3 = c4321.f15573;
                    if (str3 == null) {
                        str3 = com.alipay.sdk.m.w.a.D;
                    }
                    java.lang.String trim = new java.lang.String(bArr2, str3).trim();
                    if ("application/x-www-form-urlencoded".equalsIgnoreCase(str)) {
                        m29132(trim, this.f67304);
                    } else if (trim.length() != 0) {
                        hashMap.put("postData", trim);
                    }
                }
            } else if (l.EnumC14376.PUT.equals(this.f67314)) {
                hashMap.put("content", m29129(map, 0, map.limit(), (java.lang.String) null));
            }
            l.AbstractC7913.m14635(randomAccessFile);
        } catch (java.lang.Throwable th2) {
            th = th2;
            randomAccessFile2 = randomAccessFile;
            l.AbstractC7913.m14635(randomAccessFile2);
            throw th;
        }
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final long m29126() {
        java.lang.String str = (java.lang.String) this.f67299.get("content-length");
        if (str == null) {
            return 0L;
        }
        return java.lang.Long.parseLong(str);
    }

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final boolean m29124() {
        return this.f67306 != this.f67315.f7337;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m29122(java.lang.String str) {
        double d;
        if (str == null) {
            return false;
        }
        boolean z = false;
        for (java.lang.String str2 : str.split(",")) {
            java.lang.String[] split = str2.split(com.alipay.sdk.m.y.l.b);
            if (split.length != 0) {
                java.lang.String lowerCase = split[0].trim().toLowerCase(java.util.Locale.US);
                if (lowerCase.isEmpty()) {
                    continue;
                } else {
                    int i = 1;
                    while (true) {
                        if (i >= split.length) {
                            d = 1.0d;
                            break;
                        }
                        java.lang.String trim = split[i].trim();
                        int indexOf = trim.indexOf(61);
                        if (indexOf >= 0 && "q".equalsIgnoreCase(trim.substring(0, indexOf).trim())) {
                            try {
                                d = java.lang.Double.parseDouble(trim.substring(indexOf + 1).trim());
                                break;
                            } catch (java.lang.NumberFormatException unused) {
                                d = 0.0d;
                            }
                        } else {
                            i++;
                        }
                    }
                    if ("gzip".equals(lowerCase)) {
                        return d > 0.0d;
                    } else if ("*".equals(lowerCase)) {
                        z = d > 0.0d;
                    }
                }
            }
        }
        return z;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.lang.String m29129(java.nio.ByteBuffer byteBuffer, int i, int i2, java.lang.String str) {
        java.io.FileOutputStream fileOutputStream;
        java.io.File file;
        java.nio.ByteBuffer duplicate;
        if (i2 > 0) {
            try {
                try {
                    l.C10785 c10785 = this.f67308;
                    l.C2884 c2884 = new l.C2884(c10785.f37557);
                    file = c2884.f10002;
                    c10785.f37558.add(c2884);
                    duplicate = byteBuffer.duplicate();
                    fileOutputStream = new java.io.FileOutputStream(file.getAbsolutePath());
                } catch (java.lang.Throwable th) {
                    th = th;
                    fileOutputStream = null;
                }
            } catch (java.lang.Exception e) {
                e = e;
            }
            try {
                java.nio.channels.FileChannel m6701 = l.C3106.m6701(fileOutputStream);
                duplicate.position(i).limit(i + i2);
                m6701.write(duplicate.slice());
                java.lang.String absolutePath = file.getAbsolutePath();
                l.AbstractC7913.m14635(fileOutputStream);
                return absolutePath;
            } catch (java.lang.Exception e2) {
                e = e2;
                throw new java.lang.Error(e);
            } catch (java.lang.Throwable th2) {
                th = th2;
                l.AbstractC7913.m14635(fileOutputStream);
                throw th;
            }
        }
        return "";
    }
}
