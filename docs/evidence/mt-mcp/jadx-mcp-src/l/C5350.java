package l;
/* compiled from: D6W4 */
/* renamed from: l.ۚۡ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C5350 {

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final long f18920;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final boolean f18921;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final java.util.Map f18922;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final boolean f18923;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final java.util.List f18924;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final long f18925;

    public C5350(boolean z, boolean z2, long j, long j2, java.util.List list) {
        this.f18921 = z;
        this.f18923 = z2;
        this.f18920 = j;
        this.f18925 = j2;
        java.util.ArrayList arrayList = new java.util.ArrayList(list.size());
        for (java.lang.Object obj : list) {
            l.C24189.requireNonNull(obj);
            arrayList.add(obj);
        }
        this.f18924 = l.C4838.unmodifiableList(arrayList);
        java.util.LinkedHashMap linkedHashMap = new java.util.LinkedHashMap();
        java.util.Iterator it = list.iterator();
        while (it.hasNext()) {
            l.C23307 c23307 = (l.C23307) it.next();
            linkedHashMap.put(c23307.f80173, c23307);
        }
        this.f18922 = l.C4838.unmodifiableMap(linkedHashMap);
    }
}
