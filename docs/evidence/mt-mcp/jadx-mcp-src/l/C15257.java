package l;
/* compiled from: A6XK */
/* renamed from: l.ܶۘ᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C15257 {

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static int f52083;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public static java.lang.String f52084;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static l.C7971 f52085;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static l.C12406 f52086;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static boolean f52087;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static final l.C16714 f52088 = new l.C16714(new l.C0175(0));

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public static volatile int f52089;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m23893(int i) {
        return (i == 0 || i == 16777216) ? i : i | (-16777216);
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static synchronized l.AbstractC11165 m23887() {
        l.AbstractC11165 m2640;
        synchronized (l.C15257.class) {
            m2640 = l.C1110.m2640(f52084, new java.lang.String[0]);
        }
        return m2640;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static synchronized l.C12406 m23889() {
        l.C12406 c12406;
        synchronized (l.C15257.class) {
            java.util.List m25794 = f52088.m25794();
            l.C12406 c124062 = f52086;
            if (c124062 == null || !c124062.f42111.equals(f52084) || !f52086.f42110.equals(m25794)) {
                f52086 = f52085.m14686(f52084, m25794);
            }
            c12406 = f52086;
        }
        return c12406;
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static synchronized void m23892() {
        java.lang.String m23895;
        synchronized (l.C15257.class) {
            l.InterfaceC4106 interfaceC4106 = l.ApplicationC17431.f59466;
            int i = l.EnumC13821.f46471;
            f52089 = interfaceC4106.getInt("amgt", i) & i;
            int i2 = l.ApplicationC17431.f59466.getInt("amp", 8787);
            f52083 = l.C9251.m16168(i2) ? i2 : 8787;
            java.lang.String string = l.ApplicationC17431.f59466.getString("amop", null);
            try {
                if (android.text.TextUtils.isEmpty(string)) {
                    m23895 = m23895();
                } else {
                    try {
                        m23895 = l.C17200.m26397(string, "homePath");
                    } catch (l.C12385 unused) {
                        throw new l.C16693(l.EnumC10948.PRIMARY_STORAGE);
                    }
                }
                if (m23891(m23895) != null) {
                    m23895 = m23895();
                }
            } catch (l.C16693 unused2) {
                m23895 = m23895();
            }
            f52084 = m23895;
            java.lang.String string2 = l.ApplicationC17431.f59466.getString("amfa", null);
            l.C7971 m14682 = l.C7971.m14682(string2);
            f52085 = m14682;
            f52086 = null;
            if (string2 != null && !m14682.f27177 && !string2.equals(m14682.m14685())) {
                l.ApplicationC17431.f59466.edit().putString("amfa", f52085.m14685()).apply();
            }
            if (string != null && !m23895.equals(string)) {
                l.ApplicationC17431.f59466.edit().putString("amop", m23895).apply();
            }
            f52087 = l.ApplicationC17431.f59466.getBoolean("amfw", false);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static synchronized void m23896(java.lang.String str) {
        synchronized (l.C15257.class) {
            if (str.equals("/")) {
                throw new java.lang.IllegalArgumentException("Root rule cannot be removed");
            }
            java.util.ArrayList arrayList = new java.util.ArrayList(f52085.f27176);
            l.C12739.removeIf(arrayList, new l.C8076(0, str));
            m23898(new l.C7971(arrayList, false));
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static synchronized void m23897(java.lang.String str, l.EnumC10251 enumC10251) {
        synchronized (l.C15257.class) {
            java.util.ArrayList arrayList = new java.util.ArrayList(f52085.f27176);
            for (int i = 0; i < arrayList.size(); i++) {
                l.C18870 c18870 = (l.C18870) arrayList.get(i);
                if (c18870.f63923.equals(str)) {
                    l.EnumC2118 enumC2118 = c18870.f63925;
                    l.C24189.requireNonNull(enumC10251);
                    arrayList.set(i, new l.C18870(str, enumC2118, enumC10251, false));
                    m23898(new l.C7971(arrayList, false));
                }
            }
            throw new java.lang.IllegalArgumentException("File access rule no longer exists");
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static synchronized void m23899(l.C18870 c18870, l.EnumC10251 enumC10251) {
        synchronized (l.C15257.class) {
            m23890(c18870.f63923);
            java.util.ArrayList arrayList = new java.util.ArrayList(f52085.f27176);
            java.lang.String str = c18870.f63923;
            l.EnumC2118 enumC2118 = c18870.f63925;
            l.C24189.requireNonNull(enumC10251);
            arrayList.add(0, new l.C18870(str, enumC2118, enumC10251, false));
            m23898(new l.C7971(arrayList, false));
        }
    }

    static {
        m23892();
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static void m23890(java.lang.String str) {
        if (l.C7971.m14684(str, f52084, f52088.m25794())) {
            throw new java.lang.IllegalArgumentException("File access rule is shadowed by Home or managed paths");
        }
        for (l.C18870 c18870 : f52085.f27176) {
            if (c18870.f63923.equals(str)) {
                throw new java.lang.IllegalArgumentException("Duplicate file access rule path");
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m23898(l.C7971 c7971) {
        l.ApplicationC17431.f59466.edit().putString("amfa", c7971.m14685()).apply();
        f52085 = c7971;
        f52086 = null;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m23894(android.content.Context context, int i) {
        int m23893 = m23893(i);
        if (m23893 == 0 || m23893 == 16777216) {
            return l.C8181.m14942(new android.view.ContextThemeWrapper(context, l.C22904.m32990().f73676).getTheme(), m23893 == 16777216 ? bin.mt.plus.R.attr.MT_Protector_res_0x7f04011a : bin.mt.plus.R.attr.MT_Protector_res_0x7f0400f3);
        }
        return m23893;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static void m23888(java.lang.String str) {
        java.lang.String m26397;
        if (android.text.TextUtils.isEmpty(str)) {
            m26397 = m23895();
        } else {
            try {
                m26397 = l.C17200.m26397(str, "homePath");
            } catch (l.C12385 unused) {
                throw new l.C16693(l.EnumC10948.PRIMARY_STORAGE);
            }
        }
        l.EnumC10948 m23891 = m23891(m26397);
        if (m23891 != null) {
            throw new l.C16693(m23891);
        }
        l.AbstractC11165 m2640 = l.C1110.m2640(m26397, new java.lang.String[0]);
        if (!m2640.mo6729()) {
            try {
                m2640.m18826();
                l.C18301.m27825();
            } catch (java.lang.Exception unused2) {
                throw new l.C16693(l.EnumC10948.CREATE_FAILED);
            }
        }
        if (m2640.mo6746()) {
            synchronized (l.C15257.class) {
                f52084 = m26397;
                l.ApplicationC17431.f59466.edit().putString("amop", m26397).apply();
            }
            return;
        }
        throw new l.C16693(l.EnumC10948.CREATE_FAILED);
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static l.EnumC10948 m23891(java.lang.String str) {
        for (java.lang.String str2 : f52088.m25794()) {
            if (l.C17200.m26401(str, str2)) {
                return l.EnumC10948.MANAGED_PATH;
            }
        }
        if (l.C17200.m26400(str)) {
            return l.EnumC10948.ANDROID_DATA;
        }
        if (!l.C1110.m2632(str)) {
            return l.EnumC10948.PRIMARY_STORAGE;
        }
        l.AbstractC11165 m2640 = l.C1110.m2640(str, new java.lang.String[0]);
        if (!m2640.mo6729() || m2640.mo6746()) {
            return null;
        }
        return l.EnumC10948.FILE;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m23895() {
        return l.C1110.m2622(l.C21222.f72857.m18804("MT2").m18804("mcp").mo6736());
    }
}
