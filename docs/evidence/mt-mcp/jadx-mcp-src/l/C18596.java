package l;
/* compiled from: RILH */
/* renamed from: l.ᩳ᩵᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C18596 extends l.AbstractC0943 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f63052;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final java.lang.String[] f63053;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f63054;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.InterfaceC22209 f63055;

    public C18596(java.lang.String str, java.lang.String str2, l.InterfaceC22209 interfaceC22209, java.lang.String[] strArr) {
        this.f63054 = str;
        this.f63052 = str2;
        this.f63055 = interfaceC22209;
        this.f63053 = strArr;
    }

    public final boolean equals(java.lang.Object obj) {
        if (obj instanceof l.C18596) {
            l.C18596 c18596 = (l.C18596) obj;
            return l.C24189.equals(this.f63054, c18596.f63054) && l.C24189.equals(this.f63052, c18596.f63052) && l.C24189.equals(this.f63055, c18596.f63055) && l.C24189.equals(this.f63053, c18596.f63053);
        }
        return false;
    }

    public final int hashCode() {
        int m29194 = l.C19469.m29194(l.C24189.hashCode(this.f63054) * 31, 31, this.f63052);
        return l.C24189.hashCode(this.f63053) + ((l.C24189.hashCode(this.f63055) + m29194) * 31);
    }

    public final java.lang.String toString() {
        java.lang.Object[] objArr = {this.f63054, this.f63052, this.f63055, this.f63053};
        java.lang.String[] split = "path;message;check;dependencies".length() == 0 ? new java.lang.String[0] : "path;message;check;dependencies".split(com.alipay.sdk.m.y.l.b);
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        l.C6636.m12653(l.C18596.class, sb, "[");
        for (int i = 0; i < split.length; i++) {
            sb.append(split[i]);
            sb.append("=");
            sb.append(objArr[i]);
            if (i != split.length - 1) {
                sb.append(", ");
            }
        }
        sb.append("]");
        return sb.toString();
    }
}
