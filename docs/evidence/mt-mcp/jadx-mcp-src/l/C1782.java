package l;
/* compiled from: 22T1 */
/* renamed from: l.֫ۤ֡  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C1782 {

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static final java.util.concurrent.atomic.AtomicReference f6136 = new java.util.concurrent.atomic.AtomicReference();

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static final char[] f6135 = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'};

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static java.security.MessageDigest m4099() {
        try {
            return java.security.MessageDigest.getInstance(org.bouncycastle.pqc.crypto.xmss.XMSSKeyParameters.SHA_256);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new java.lang.RuntimeException(e);
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.security.MessageDigest m4103() {
        try {
            return java.security.MessageDigest.getInstance("SHA1");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new java.lang.RuntimeException(e);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.security.MessageDigest m4106() {
        try {
            return java.security.MessageDigest.getInstance("MD5");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new java.lang.RuntimeException(e);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m4107(java.security.MessageDigest messageDigest, java.io.InputStream inputStream) {
        java.util.concurrent.atomic.AtomicReference atomicReference = f6136;
        byte[] bArr = (byte[]) atomicReference.getAndSet(null);
        if (bArr == null) {
            bArr = new byte[1024];
        }
        while (true) {
            try {
                int read = inputStream.read(bArr);
                if (read == -1) {
                    break;
                }
                messageDigest.update(bArr, 0, read);
            } finally {
                while (!atomicReference.compareAndSet(null, bArr) && atomicReference.get() == null) {
                }
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (java.io.IOException unused) {
                    }
                }
            }
        }
        try {
            inputStream.close();
        } catch (java.io.IOException unused2) {
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m4108(java.security.MessageDigest messageDigest, java.lang.String str) {
        int length = str.length();
        for (int i = 0; i < length; i++) {
            char charAt = str.charAt(i);
            if (charAt != 0 && charAt < 128) {
                messageDigest.update((byte) charAt);
            } else if (charAt < 2048) {
                messageDigest.update((byte) (((charAt >> 6) & 31) | 192));
                messageDigest.update((byte) ((charAt & '?') | 128));
            } else {
                messageDigest.update((byte) (((charAt >> '\f') & 15) | org.bouncycastle.asn1.BERTags.FLAGS));
                messageDigest.update((byte) (((charAt >> 6) & 63) | 128));
                messageDigest.update((byte) ((charAt & '?') | 128));
            }
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m4102(byte[] bArr) {
        char[] cArr = new char[bArr.length * 2];
        int i = 0;
        for (byte b : bArr) {
            int i2 = i + 1;
            char[] cArr2 = f6135;
            cArr[i] = cArr2[(b >>> 4) & 15];
            i += 2;
            cArr[i2] = cArr2[b & 15];
        }
        return new java.lang.String(cArr);
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static byte[] m4100(java.lang.String str) {
        int length = str.length();
        if (length % 2 != 0) {
            throw new java.lang.IllegalArgumentException("Hex string length is not even.");
        }
        byte[] bArr = new byte[length / 2];
        for (int i = 0; i < length; i += 2) {
            int digit = java.lang.Character.digit(str.charAt(i), 16);
            int digit2 = java.lang.Character.digit(str.charAt(i + 1), 16);
            if (digit == -1 || digit2 == -1) {
                throw new java.lang.IllegalArgumentException("Invalid hex digit in input.");
            }
            bArr[i / 2] = (byte) ((digit << 4) + digit2);
        }
        return bArr;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m4098(byte[] bArr) {
        char[] cArr = new char[(bArr.length * 3) - 1];
        int i = 0;
        for (byte b : bArr) {
            if (i > 0) {
                cArr[i] = ':';
                i++;
            }
            int i2 = i + 1;
            char[] cArr2 = f6135;
            cArr[i] = cArr2[(b >>> 4) & 15];
            i += 2;
            cArr[i2] = cArr2[b & 15];
        }
        return new java.lang.String(cArr);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m4104(java.lang.String str) {
        java.security.MessageDigest m4106 = m4106();
        int length = str.length();
        for (int i = 0; i < length; i++) {
            m4106.update((byte) (str.charAt(i) & 255));
        }
        return m4102(m4106.digest());
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m4105(byte[] bArr) {
        java.security.MessageDigest m4106 = m4106();
        m4106.update(bArr);
        return m4102(m4106.digest());
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m4101(java.lang.String str) {
        java.security.MessageDigest m4106 = m4106();
        m4106.update(str.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return m4102(m4106.digest());
    }
}
