package l;
/* compiled from: 56BZ */
/* renamed from: l.᩹᩵᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C22906 {

    /* renamed from: ۘ  reason: not valid java name and contains not printable characters */
    public static final l.C22906 f77940 = new l.C22906(new java.lang.Object());

    /* renamed from: ۠  reason: not valid java name and contains not printable characters */
    public static final java.lang.ThreadLocal f77941 = new java.lang.ThreadLocal();

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public int f77943;

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public long f77946;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final l.C18157 f77948;

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public long f77950;

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public final java.lang.String f77951 = java.util.UUID.randomUUID().toString();

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.util.TreeMap f77949 = new java.util.TreeMap();

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final java.util.TreeMap f77944 = new java.util.TreeMap();

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public final java.util.LinkedHashMap f77942 = new java.util.LinkedHashMap();

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C16437 f77945 = new l.AbstractC10692();

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public final int f77952 = 500;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final int f77947 = 2097152;

    /* JADX WARN: Type inference failed for: r0v5, types: [l.ܺ᩵ᩳ, l.ۤ᩵ᩳ] */
    public C22906(l.C18157 c18157) {
        this.f77948 = c18157;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m33000() {
        long j = this.f77950 + 1;
        this.f77950 = j;
        this.f77945.m25413(java.lang.Long.valueOf(j));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m32999(java.util.concurrent.locks.ReentrantLock reentrantLock) {
        boolean z = false;
        while (true) {
            try {
                try {
                    break;
                } finally {
                    if (z) {
                        java.lang.Thread.currentThread().interrupt();
                    }
                }
            } catch (java.lang.InterruptedException unused) {
                z = true;
            }
        }
        if (!reentrantLock.tryLock(0L, java.util.concurrent.TimeUnit.NANOSECONDS)) {
            l.C21470 m32995 = m32995();
            reentrantLock.lock();
            m32995.close();
        } else if (!z) {
        }
    }

    /* JADX WARN: Type inference failed for: r0v2, types: [l.᩷᩵᩻, java.lang.Object] */
    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static l.C21470 m32995() {
        l.C5667 c5667 = (l.C5667) f77941.get();
        if (c5667 != null) {
            synchronized (c5667.f19744) {
                if (!c5667.f19727) {
                    int i = c5667.f19726;
                    c5667.f19726 = i + 1;
                    if (i == 0) {
                        c5667.f19734 = l.EnumC4949.WAITING;
                        c5667.f19744.f77948.getClass();
                        c5667.f19739 = android.os.SystemClock.elapsedRealtime();
                        c5667.f19744.m33000();
                    }
                }
            }
        }
        ?? obj = new java.lang.Object();
        obj.f73682 = c5667;
        return obj;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m32997(java.lang.String str, java.lang.String str2) {
        l.C5667 c5667 = (l.C5667) f77941.get();
        if (c5667 == null || !c5667.f19736.equals("mt_apk_resource_delete") || str.isEmpty()) {
            return;
        }
        synchronized (c5667.f19744) {
            if (!c5667.f19727) {
                c5667.f19740 = l.C14666.m23114(512, l.C10357.m17567(str, " · ", l.C10357.m17548(str2)));
                c5667.f19744.m33000();
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m32996(java.lang.String str) {
        l.C5667 c5667 = (l.C5667) f77941.get();
        if (c5667 == null || !c5667.f19736.equals("mt_apk_build") || str.isEmpty()) {
            return;
        }
        java.lang.String m30083 = l.C20261.m30083(47, 1, str);
        if (m30083.isEmpty()) {
            return;
        }
        synchronized (c5667.f19744) {
            if (!c5667.f19727) {
                c5667.f19740 = l.C14666.m23114(512, m30083);
                c5667.f19729 = true;
                c5667.f19744.m33000();
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m32998(java.lang.String str, java.lang.String str2, java.lang.String str3) {
        l.C5667 c5667 = (l.C5667) f77941.get();
        if (c5667 == null) {
            return;
        }
        if (str2 == null || str2.isEmpty()) {
            str2 = str3;
        }
        java.lang.String m23114 = l.C14666.m23114(256, str2);
        synchronized (c5667.f19744) {
            c5667.f19744.f77942.put(str, m23114);
            while (c5667.f19744.f77942.size() > 500) {
                java.util.LinkedHashMap linkedHashMap = c5667.f19744.f77942;
                linkedHashMap.remove(linkedHashMap.keySet().iterator().next());
            }
            c5667.m11156(m23114, str3);
            for (l.C5667 c56672 : c5667.f19744.f77949.values()) {
                if (str.equals(c56672.f19743)) {
                    c56672.m11156(m23114, str3);
                }
            }
            c5667.f19744.m33000();
        }
    }
}
