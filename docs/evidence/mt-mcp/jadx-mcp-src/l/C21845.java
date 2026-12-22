package l;
/* compiled from: N673 */
/* renamed from: l.᩸۠ܽ  reason: contains not printable characters */
/* loaded from: classes2.dex */
public class C21845 {
    public static final java.util.BitSet a = new java.util.BitSet(256);
    public static final java.lang.String b;

    static {
        java.lang.String str;
        for (int i = 97; i <= 122; i++) {
            a.set(i);
        }
        for (int i2 = 65; i2 <= 90; i2++) {
            a.set(i2);
        }
        for (int i3 = 48; i3 <= 57; i3++) {
            a.set(i3);
        }
        java.util.BitSet bitSet = a;
        bitSet.set(32);
        bitSet.set(45);
        bitSet.set(95);
        bitSet.set(46);
        bitSet.set(42);
        if (java.lang.System.getSecurityManager() != null) {
            l.C17026 c17026 = new l.C17026();
            c17026.b = "file.encoding";
            str = (java.lang.String) java.security.AccessController.doPrivileged(c17026);
        } else {
            str = java.lang.System.getProperty("file.encoding");
        }
        b = str;
    }

    public static java.lang.String encode(java.lang.String str) {
        try {
            return encode(str, b);
        } catch (java.io.UnsupportedEncodingException unused) {
            return null;
        }
    }

    public static java.lang.String encode(java.lang.String str, java.lang.String str2) {
        if (str2 == null) {
            throw new java.lang.NullPointerException("charsetName");
        }
        try {
            return encode(str, java.nio.charset.Charset.forName(str2));
        } catch (java.nio.charset.IllegalCharsetNameException | java.nio.charset.UnsupportedCharsetException unused) {
            throw new java.io.UnsupportedEncodingException(str2);
        }
    }

    public static java.lang.String encode(java.lang.String str, java.nio.charset.Charset charset) {
        java.util.BitSet bitSet;
        int i;
        char charAt;
        l.C24189.requireNonNull(charset, "charset");
        java.lang.StringBuilder sb = new java.lang.StringBuilder(str.length());
        java.io.CharArrayWriter charArrayWriter = new java.io.CharArrayWriter();
        int i2 = 0;
        boolean z = false;
        while (i2 < str.length()) {
            char charAt2 = str.charAt(i2);
            if (a.get(charAt2)) {
                if (charAt2 == ' ') {
                    charAt2 = '+';
                    z = true;
                }
                sb.append(charAt2);
                i2++;
            } else {
                do {
                    charArrayWriter.write(charAt2);
                    if (charAt2 >= 55296 && charAt2 <= 56319 && (i = i2 + 1) < str.length() && (charAt = str.charAt(i)) >= 56320 && charAt <= 57343) {
                        charArrayWriter.write(charAt);
                        i2 = i;
                    }
                    i2++;
                    if (i2 >= str.length()) {
                        break;
                    }
                    bitSet = a;
                    charAt2 = str.charAt(i2);
                } while (!bitSet.get(charAt2));
                charArrayWriter.flush();
                byte[] bytes = new java.lang.String(charArrayWriter.toCharArray()).getBytes(charset);
                for (int i3 = 0; i3 < bytes.length; i3++) {
                    sb.append('%');
                    char forDigit = java.lang.Character.forDigit((bytes[i3] >> 4) & 15, 16);
                    if (java.lang.Character.isLetter(forDigit)) {
                        forDigit = (char) (forDigit - ' ');
                    }
                    sb.append(forDigit);
                    char forDigit2 = java.lang.Character.forDigit(bytes[i3] & 15, 16);
                    if (java.lang.Character.isLetter(forDigit2)) {
                        forDigit2 = (char) (forDigit2 - ' ');
                    }
                    sb.append(forDigit2);
                }
                charArrayWriter.reset();
                z = true;
            }
        }
        return z ? sb.toString() : str;
    }
}
