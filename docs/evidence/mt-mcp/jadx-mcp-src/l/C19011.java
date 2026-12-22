package l;
/* compiled from: A6I5 */
/* renamed from: l.ᩴۢܶ */
/* loaded from: classes2.dex */
public final /* synthetic */ class C19011 implements l.InterfaceC12439, net.sf.sevenzipjbinding.ISequentialOutStream, l.InterfaceC0918, l.InterfaceC18060, l.InterfaceC10883 {
    /* renamed from: ᩳ */
    public static java.lang.String m28729(java.lang.StringBuilder sb, long j, java.lang.String str) {
        sb.append(j);
        sb.append(str);
        return sb.toString();
    }

    /* renamed from: ᩳ */
    public static java.lang.String m28730(org.bouncycastle.asn1.ASN1Sequence aSN1Sequence, java.lang.StringBuilder sb) {
        sb.append(aSN1Sequence.size());
        return sb.toString();
    }

    /* renamed from: ᩳ */
    public static /* synthetic */ java.util.List m28731(java.lang.Object[] objArr) {
        java.util.ArrayList arrayList = new java.util.ArrayList(objArr.length);
        int length = objArr.length;
        int i = 0;
        while (i < length) {
            java.lang.Object obj = objArr[i];
            i = l.C20959.m30804(obj, arrayList, obj, i, 1);
        }
        return l.C4838.unmodifiableList(arrayList);
    }

    @Override // l.InterfaceC12439
    /* renamed from: ᩳ */
    public boolean mo10047(int i, int i2, int i3, int i4, int i5) {
        return false;
    }

    @Override // l.InterfaceC18060
    public java.lang.Object apply(java.lang.Object obj) {
        java.util.Set set = l.ActivityC18255.f61988;
        ((java.lang.Throwable) obj).getClass();
        return null;
    }

    @Override // l.InterfaceC0918
    /* renamed from: ᩳ */
    public java.lang.String mo2150(java.lang.String str) {
        try {
            l.InterfaceC17552[] m20189 = l.C13244.m21421().f13514.m20189(str);
            if (m20189.length > 0) {
                return m20189[0].mo3574();
            }
            return null;
        } catch (java.io.IOException unused) {
            return null;
        }
    }

    @Override // l.InterfaceC10883
    /* renamed from: ۨ */
    public void mo10066() {
        java.lang.System.loadLibrary("mt-radare2");
    }

    @Override // net.sf.sevenzipjbinding.ISequentialOutStream
    public int write(java.nio.ByteBuffer byteBuffer) {
        return byteBuffer.remaining();
    }
}
