package l;
/* compiled from: G8CV */
/* renamed from: l.ܳۢۧ  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C14698 implements l.InterfaceC18522 {
    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static int m23141(int i, byte[] bArr) {
        byte b = bArr[i];
        byte b2 = bArr[i + 1];
        return ((bArr[i + 3] & 255) << 24) | ((bArr[i + 2] & 255) << 16) | ((b2 & 255) << 8) | (b & 255);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static boolean m23143(l.C14637 c14637) {
        while (c14637.m23047()) {
            switch (c14637.m23037()) {
                case '[':
                    return false;
                case com.google.android.material.color.MaterialColors.TONE_SURFACE_CONTAINER_HIGH_LIGHT /* 92 */:
                    c14637.m23040();
                    char m23037 = c14637.m23037();
                    switch (m23037) {
                        case '!':
                        case '\"':
                        case '#':
                        case '$':
                        case '%':
                        case '&':
                        case '\'':
                        case '(':
                        case ')':
                        case '*':
                        case '+':
                        case ',':
                        case com.tencent.mm.opensdk.modelmsg.WXMediaMessage.IMediaObject.TYPE_BUSINESS_CARD /* 45 */:
                        case '.':
                        case '/':
                            c14637.m23040();
                            break;
                        default:
                            switch (m23037) {
                                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish256Cipher.ROTATION_6_0 /* 58 */:
                                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_2_6 /* 59 */:
                                case '<':
                                case '=':
                                case '>':
                                case '?':
                                case '@':
                                    c14637.m23040();
                                    break;
                                default:
                                    switch (m23037) {
                                        case '[':
                                        case com.google.android.material.color.MaterialColors.TONE_SURFACE_CONTAINER_HIGH_LIGHT /* 92 */:
                                        case ']':
                                        case com.google.android.material.color.MaterialColors.TONE_SURFACE_CONTAINER_LIGHT /* 94 */:
                                        case '_':
                                        case '`':
                                            c14637.m23040();
                                            break;
                                        default:
                                            switch (m23037) {
                                                case '{':
                                                case '|':
                                                case com.alipay.sdk.m.y.q.h /* 125 */:
                                                case '~':
                                                    c14637.m23040();
                                                    break;
                                            }
                                    }
                            }
                    }
                case ']':
                    return true;
                default:
                    c14637.m23040();
                    break;
            }
        }
        return true;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m23139(java.lang.String str) {
        int lastIndexOf = str.lastIndexOf(46);
        if (lastIndexOf >= 0) {
            if (lastIndexOf == 0) {
                lastIndexOf = 2;
            }
            int length = str.length();
            int i = -1;
            if (lastIndexOf < length) {
                int i2 = lastIndexOf < 0 ? 0 : lastIndexOf;
                char charAt = "E".charAt(0);
                int i3 = length - 1;
                while (true) {
                    if (i2 > i3) {
                        break;
                    }
                    if (!l.C10085.m17228(str.charAt(i2), charAt)) {
                        do {
                            i2++;
                            if (i2 > i3) {
                                break;
                            }
                        } while (!l.C10085.m17228(str.charAt(i2), charAt));
                    }
                    if (i2 <= i3) {
                        int i4 = i2 + 1;
                        int i5 = i2 + 1;
                        for (int i6 = 1; i4 < i5 && l.C10085.m17228(str.charAt(i4), "E".charAt(i6)); i6++) {
                            i4++;
                        }
                        if (i4 == i5) {
                            i = i2;
                            break;
                        }
                    }
                    i2++;
                }
            }
            int length2 = i >= 0 ? i : str.length();
            while (true) {
                int i7 = length2 - 1;
                if (i7 <= lastIndexOf) {
                    length2 = i7;
                    break;
                } else if (str.charAt(i7) != '0') {
                    break;
                } else {
                    length2 = i7;
                }
            }
            if (i < 0) {
                return str.substring(0, length2);
            }
            if (i != length2) {
                return str.substring(0, length2) + str.substring(i);
            }
        }
        return str;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.Class m23146(java.lang.String str, boolean z) {
        try {
            try {
                return java.lang.Class.forName(str);
            } catch (java.lang.Throwable unused) {
                return java.lang.Class.forName(str, true, java.lang.ClassLoader.getSystemClassLoader());
            }
        } catch (java.lang.Throwable th) {
            if (z) {
                java.io.PrintStream printStream = java.lang.System.err;
                printStream.println("Caught " + th);
            }
            return null;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m23151(l.C16049 c16049) {
        c16049.m24700("StrictHostKeyChecking", "no");
        c16049.m24700("server_host_key", m23148(c16049.m24697("server_host_key")));
        c16049.m24700("PubkeyAcceptedAlgorithms", m23148(c16049.m24697("PubkeyAcceptedAlgorithms")));
    }

    /* JADX WARN: Removed duplicated region for block: B:53:0x0097 A[FALL_THROUGH] */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static boolean m23152(l.C14637 r8) {
        /*
            boolean r0 = r8.m23047()
            r1 = 0
            if (r0 != 0) goto L9
            goto L7e
        L9:
            r0 = 60
            boolean r2 = r8.m23038(r0)
            r3 = 1
            r4 = 92
            if (r2 == 0) goto L4a
        L14:
            boolean r2 = r8.m23047()
            if (r2 == 0) goto L7e
            char r2 = r8.m23037()
            r5 = 10
            if (r2 == r5) goto L7e
            if (r2 == r0) goto L7e
            r5 = 62
            if (r2 == r5) goto L46
            if (r2 == r4) goto L2e
            r8.m23040()
            goto L14
        L2e:
            r8.m23040()
            char r2 = r8.m23037()
            switch(r2) {
                case 33: goto L42;
                case 34: goto L42;
                case 35: goto L42;
                case 36: goto L42;
                case 37: goto L42;
                case 38: goto L42;
                case 39: goto L42;
                case 40: goto L42;
                case 41: goto L42;
                case 42: goto L42;
                case 43: goto L42;
                case 44: goto L42;
                case 45: goto L42;
                case 46: goto L42;
                case 47: goto L42;
                default: goto L38;
            }
        L38:
            switch(r2) {
                case 58: goto L42;
                case 59: goto L42;
                case 60: goto L42;
                case 61: goto L42;
                case 62: goto L42;
                case 63: goto L42;
                case 64: goto L42;
                default: goto L3b;
            }
        L3b:
            switch(r2) {
                case 91: goto L42;
                case 92: goto L42;
                case 93: goto L42;
                case 94: goto L42;
                case 95: goto L42;
                case 96: goto L42;
                default: goto L3e;
            }
        L3e:
            switch(r2) {
                case 123: goto L42;
                case 124: goto L42;
                case 125: goto L42;
                case 126: goto L42;
                default: goto L41;
            }
        L41:
            goto L14
        L42:
            r8.m23040()
            goto L14
        L46:
            r8.m23040()
            return r3
        L4a:
            r0 = 1
            r2 = 0
        L4c:
            boolean r5 = r8.m23047()
            if (r5 == 0) goto L9c
            char r5 = r8.m23037()
            r6 = 32
            if (r5 == r6) goto L6a
            if (r5 == r4) goto L83
            r7 = 40
            if (r5 == r7) goto L7a
            r6 = 41
            if (r5 == r6) goto L71
            boolean r5 = java.lang.Character.isISOControl(r5)
            if (r5 == 0) goto L6d
        L6a:
            r8 = r0 ^ 1
            return r8
        L6d:
            r8.m23040()
            goto L9a
        L71:
            if (r2 != 0) goto L74
            goto L9c
        L74:
            int r2 = r2 + (-1)
            r8.m23040()
            goto L9a
        L7a:
            int r2 = r2 + 1
            if (r2 <= r6) goto L7f
        L7e:
            return r1
        L7f:
            r8.m23040()
            goto L9a
        L83:
            r8.m23040()
            char r0 = r8.m23037()
            switch(r0) {
                case 33: goto L97;
                case 34: goto L97;
                case 35: goto L97;
                case 36: goto L97;
                case 37: goto L97;
                case 38: goto L97;
                case 39: goto L97;
                case 40: goto L97;
                case 41: goto L97;
                case 42: goto L97;
                case 43: goto L97;
                case 44: goto L97;
                case 45: goto L97;
                case 46: goto L97;
                case 47: goto L97;
                default: goto L8d;
            }
        L8d:
            switch(r0) {
                case 58: goto L97;
                case 59: goto L97;
                case 60: goto L97;
                case 61: goto L97;
                case 62: goto L97;
                case 63: goto L97;
                case 64: goto L97;
                default: goto L90;
            }
        L90:
            switch(r0) {
                case 91: goto L97;
                case 92: goto L97;
                case 93: goto L97;
                case 94: goto L97;
                case 95: goto L97;
                case 96: goto L97;
                default: goto L93;
            }
        L93:
            switch(r0) {
                case 123: goto L97;
                case 124: goto L97;
                case 125: goto L97;
                case 126: goto L97;
                default: goto L96;
            }
        L96:
            goto L9a
        L97:
            r8.m23040()
        L9a:
            r0 = 0
            goto L4c
        L9c:
            return r3
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C14698.m23152(l.ܳ۟۬):boolean");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m23148(java.lang.String str) {
        if (str == null || str.isEmpty()) {
            return org.bouncycastle.crypto.util.OpenSSHPublicKeyUtil.RSA;
        }
        for (java.lang.String str2 : str.split(",")) {
            if (org.bouncycastle.crypto.util.OpenSSHPublicKeyUtil.RSA.equals(str2.trim())) {
                return str;
            }
        }
        return str.concat(",ssh-rsa");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.Object[] m23155(int i, java.lang.Object[] objArr) {
        if (i < objArr.length) {
            return objArr;
        }
        int length = objArr.length;
        while (length < i + 1) {
            length *= 2;
        }
        java.lang.Object[] objArr2 = (java.lang.Object[]) java.lang.reflect.Array.newInstance(objArr.getClass().getComponentType(), length);
        java.lang.System.arraycopy(objArr, 0, objArr2, 0, objArr.length);
        return objArr2;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.util.ArrayList m23149(int i) {
        java.util.ArrayList arrayList = new java.util.ArrayList();
        java.util.Iterator it = l.C10929.m18525().iterator();
        while (it.hasNext()) {
            arrayList.add(m23147(i, ((java.net.InetAddress) it.next()).getHostAddress()));
        }
        return arrayList;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static byte[] m23154(int i, byte[] bArr) {
        if (i < bArr.length) {
            return bArr;
        }
        int length = bArr.length;
        while (length < i + 1) {
            length *= 2;
        }
        byte[] bArr2 = new byte[length];
        java.lang.System.arraycopy(bArr, 0, bArr2, 0, bArr.length);
        return bArr2;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static boolean m23140(l.C14637 c14637) {
        if (c14637.m23047()) {
            char m23037 = c14637.m23037();
            char c = '\"';
            if (m23037 != '\"') {
                c = '\'';
                if (m23037 != '\'') {
                    if (m23037 != '(') {
                        return false;
                    }
                    c = ')';
                }
            }
            c14637.m23040();
            if (m23153(c14637, c) && c14637.m23047()) {
                c14637.m23040();
                return true;
            }
            return false;
        }
        return false;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static boolean m23142(java.lang.String str) {
        if ("127.0.0.1".equals(str) || "localhost".equalsIgnoreCase(str)) {
            return true;
        }
        java.util.ArrayList arrayList = new java.util.ArrayList();
        try {
            java.util.Iterator it = java.util.Collections.list(java.net.NetworkInterface.getNetworkInterfaces()).iterator();
            while (it.hasNext()) {
                java.net.NetworkInterface networkInterface = (java.net.NetworkInterface) it.next();
                if (networkInterface.isUp() && !networkInterface.isLoopback()) {
                    java.util.Iterator it2 = java.util.Collections.list(networkInterface.getInetAddresses()).iterator();
                    while (it2.hasNext()) {
                        java.net.InetAddress inetAddress = (java.net.InetAddress) it2.next();
                        if ((inetAddress instanceof java.net.Inet4Address) && !inetAddress.isLoopbackAddress()) {
                            arrayList.add(inetAddress.getHostAddress());
                        }
                    }
                }
            }
        } catch (java.lang.Exception unused) {
        }
        return arrayList.contains(str);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m23144(java.util.Comparator comparator, java.util.List list, java.util.List list2) {
        java.util.Iterator it = list2.iterator();
        for (java.lang.Object obj : list) {
            if (!it.hasNext()) {
                return 1;
            }
            int compare = comparator.compare(obj, it.next());
            if (compare != 0) {
                return compare;
            }
        }
        return it.hasNext() ? -1 : 0;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m23147(int i, java.lang.String str) {
        return "http://" + str + ":" + i + "/mcp";
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m23153(l.C14637 c14637, char c) {
        while (c14637.m23047()) {
            char m23037 = c14637.m23037();
            if (m23037 == '\\') {
                c14637.m23040();
                char m230372 = c14637.m23037();
                switch (m230372) {
                    case '!':
                    case '\"':
                    case '#':
                    case '$':
                    case '%':
                    case '&':
                    case '\'':
                    case '(':
                    case ')':
                    case '*':
                    case '+':
                    case ',':
                    case com.tencent.mm.opensdk.modelmsg.WXMediaMessage.IMediaObject.TYPE_BUSINESS_CARD /* 45 */:
                    case '.':
                    case '/':
                        c14637.m23040();
                        break;
                    default:
                        switch (m230372) {
                            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish256Cipher.ROTATION_6_0 /* 58 */:
                            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_2_6 /* 59 */:
                            case '<':
                            case '=':
                            case '>':
                            case '?':
                            case '@':
                                c14637.m23040();
                                break;
                            default:
                                switch (m230372) {
                                    case '[':
                                    case com.google.android.material.color.MaterialColors.TONE_SURFACE_CONTAINER_HIGH_LIGHT /* 92 */:
                                    case ']':
                                    case com.google.android.material.color.MaterialColors.TONE_SURFACE_CONTAINER_LIGHT /* 94 */:
                                    case '_':
                                    case '`':
                                        c14637.m23040();
                                        break;
                                    default:
                                        switch (m230372) {
                                            case '{':
                                            case '|':
                                            case com.alipay.sdk.m.y.q.h /* 125 */:
                                            case '~':
                                                c14637.m23040();
                                                break;
                                        }
                                }
                        }
                }
            } else if (m23037 == c) {
                return true;
            } else {
                if (c == ')' && m23037 == '(') {
                    return false;
                }
                c14637.m23040();
            }
        }
        return true;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m23150(java.util.Collection collection) {
        java.util.Comparator comparator;
        if ((collection instanceof java.util.SortedSet) && ((comparator = ((java.util.SortedSet) collection).comparator()) == null || comparator.equals(l.C21668.f74224))) {
            return;
        }
        int i = l.AbstractC14083.f47091;
        l.AbstractC14083.m22329(collection, l.C21668.f74224);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m23145(java.util.Set set, java.util.Set set2) {
        int compare = java.lang.Integer.compare(set.size(), set2.size());
        if (compare != 0) {
            return compare;
        }
        m23150(set);
        m23150(set2);
        java.util.Iterator it = set2.iterator();
        java.util.Iterator it2 = set.iterator();
        while (it2.hasNext()) {
            int compareTo = ((java.lang.Comparable) it2.next()).compareTo((java.lang.Comparable) it.next());
            if (compareTo != 0) {
                return compareTo;
            }
        }
        return 0;
    }
}
