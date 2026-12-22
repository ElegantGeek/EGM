package l;
/* compiled from: E79L */
/* renamed from: l.᩺ۘ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C23159 extends l.AbstractC0943 {

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C6386 f78828;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.AbstractC18849 f78829;

    public final boolean equals(java.lang.Object obj) {
        if (obj instanceof l.C23159) {
            l.C23159 c23159 = (l.C23159) obj;
            return l.C24189.equals(this.f78829, c23159.f78829) && l.C24189.equals(this.f78828, c23159.f78828);
        }
        return false;
    }

    public final int hashCode() {
        return l.C24189.hashCode(this.f78828) + (l.C24189.hashCode(this.f78829) * 31);
    }

    public final java.lang.String toString() {
        java.lang.Object[] objArr = {this.f78829, this.f78828};
        java.lang.String[] split = "tool;validator".length() == 0 ? new java.lang.String[0] : "tool;validator".split(com.alipay.sdk.m.y.l.b);
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        l.C6636.m12653(l.C23159.class, sb, "[");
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

    public C23159(l.AbstractC18849 abstractC18849) {
        l.C6386 c6386 = new l.C6386(abstractC18849.mo611(), abstractC18849.mo612());
        this.f78829 = abstractC18849;
        this.f78828 = c6386;
    }
}
