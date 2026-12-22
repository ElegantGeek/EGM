package l;
/* compiled from: R6XW */
/* renamed from: l.ܿ֨᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C17327 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C14328 f59058;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f59059;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f59060;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_file_list";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "List an allowed local directory as a compact entry list, including hidden entries. Later pages may reflect directory state up to 30 seconds old; start with an empty cursor for a fresh listing. This is not a filesystem snapshot. For later pages, copy the complete arguments from the nextActions item with purpose=continue unchanged.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "List Local Files";
    }

    public C17327(l.C14328 c14328) {
        this.f59058 = c14328;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r1v0, types: [l.᩸᩶᩻, java.lang.Object] */
    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        l.C12132 c12132 = new l.C12132();
        c12132.m19971("/limit", "range", "Expected an integer in 1..1000.", new java.lang.Object());
        return c12132;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        if (this.f59060 == null) {
            this.f59060 = m26561();
        }
        return this.f59060;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        if (this.f59059 == null) {
            this.f59059 = l.C23286.m33526("Result for mt_file_list.", l.C23286.m33523(bin.mt.json.JSON.object().add("directoryPath", l.C23286.m33517("string", "Normalized absolute directory used as the base for every listed path.")).add("listing", l.C23286.m33519("One entry per array element, formatted as type size modifiedAt relativePath. Split only at the first three ASCII spaces; preserve the remaining raw relativePath without trimming, unquoting, or splitting on newlines. Types: f=file, d=directory, l=link, o=other. Size is bytes for known regular files, otherwise -; modifiedAt is an ISO-8601 timestamp or -. Empty array for no entries.")).add("pagination", l.C8305.m15133(bin.mt.json.JSON.object(), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether another page remains for this directory traversal.", "hasMore", "File list pagination.")), "One local directory listing page."), l.C15790.m24464("mt_file_list"), l.C23286.m33528("Contains one directly executable mt_file_list continuation when hasMore=true; otherwise empty.", l.C23286.m33524(m26561(), "mt_file_list", "continue")));
        }
        return this.f59059;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C15790.m24466("mt_file_list", c12385);
    }

    /* JADX WARN: Type inference failed for: r1v0, types: [l.᩺᩸᩻, java.lang.Object] */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        java.lang.String str;
        java.lang.String str2;
        l.C21744 c21744;
        l.C5730.m11219(jSONObject, (l.InterfaceC23687) new java.lang.Object(), "Invalid mt_file_list argument", com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, "recursive", "cursor", "limit");
        java.lang.String m26563 = m26563(jSONObject, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
        bin.mt.json.JSONValue jSONValue = jSONObject.get("recursive");
        if (jSONValue == null || !jSONValue.isBoolean()) {
            throw m26564(jSONValue, "Invalid recursive", "recursive");
        }
        boolean asBoolean = jSONValue.asBoolean();
        java.lang.String m265632 = m26563(jSONObject, "cursor");
        int m26562 = m26562(jSONObject);
        l.C14328 c14328 = this.f59058;
        l.C10061 c10061 = c14328.f47834;
        l.C12406 m13862 = c10061.f35379.m13862();
        java.lang.String m26398 = l.C17200.m26398(m13862, m26563, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, true);
        java.lang.String str3 = m13862.f42112;
        if (m265632.isEmpty()) {
            c21744 = new l.C21744("", java.util.UUID.randomUUID().toString());
            str = "";
            str2 = "directoryPath";
        } else {
            str = "";
            if (m265632.length() > 65536) {
                throw l.C0914.m2130(m26398, str3);
            }
            try {
                int indexOf = m265632.indexOf(46);
                if (indexOf <= 0 || indexOf != m265632.lastIndexOf(46) || indexOf == m265632.length() - 1) {
                    throw l.C0914.m2130(m26398, str3);
                }
                byte[] decode = android.util.Base64.decode(m265632.substring(0, indexOf), 11);
                if (!java.security.MessageDigest.isEqual(l.C1782.m4099().digest(decode), android.util.Base64.decode(m265632.substring(indexOf + 1), 11))) {
                    throw l.C0914.m2130(m26398, str3);
                }
                bin.mt.json.JSONObject asObject = bin.mt.json.JSON.parse(new java.lang.String(decode, java.nio.charset.StandardCharsets.UTF_8)).asObject();
                l.C0914.m2131(asObject, m26398, str3);
                if ("mcp-file-list-v2".equals(l.C0914.m2128(asObject, "version")) && m26398.equals(l.C0914.m2128(asObject, "directoryPath"))) {
                    bin.mt.json.JSONValue jSONValue2 = asObject.get("recursive");
                    if (jSONValue2 == null || !jSONValue2.isBoolean()) {
                        throw new java.lang.IllegalArgumentException("Invalid cursor boolean field");
                    }
                    if (asBoolean == jSONValue2.asBoolean()) {
                        bin.mt.json.JSONValue jSONValue3 = asObject.get("limit");
                        if (jSONValue3 == null || !jSONValue3.isNumber()) {
                            throw new java.lang.IllegalArgumentException("Invalid cursor integer field");
                        }
                        if (m26562 == jSONValue3.asInt() && "normalized-name-asc-depth-first-v1".equals(l.C0914.m2128(asObject, "order")) && str3.equals(l.C0914.m2128(asObject, "policyRevision"))) {
                            java.lang.String m2128 = l.C0914.m2128(asObject, "lastPath");
                            java.lang.String m21282 = l.C0914.m2128(asObject, "traversalId");
                            if (m2128.isEmpty() || m21282.isEmpty()) {
                                throw l.C0914.m2130(m26398, str3);
                            }
                            java.lang.String[] split = m2128.split("/", -1);
                            int length = split.length;
                            str2 = "directoryPath";
                            int i = 0;
                            while (i < length) {
                                int i2 = length;
                                java.lang.String str4 = split[i];
                                if (!str4.isEmpty()) {
                                    java.lang.String[] strArr = split;
                                    if (!str4.equals(".") && !str4.equals("..")) {
                                        i++;
                                        length = i2;
                                        split = strArr;
                                    }
                                }
                                throw l.C0914.m2130(m26398, str3);
                            }
                            if (!asBoolean && m2128.indexOf(47) >= 0) {
                                throw l.C0914.m2130(m26398, str3);
                            }
                            c21744 = new l.C21744(m2128, m21282);
                        }
                    }
                }
                throw l.C0914.m2130(m26398, str3);
            } catch (java.lang.RuntimeException unused) {
                throw l.C0914.m2130(m26398, str3);
            } catch (l.C12385 e) {
                throw e;
            }
        }
        m13862.m20315(m26398);
        l.C18659 m20107 = c10061.f35377.m20107(m26398);
        try {
            c10061.m17186(c10061.f35378.m15216(m26398));
            l.C14756 m17183 = c10061.m17183(m26398);
            l.EnumC10447 enumC10447 = m17183.f50283;
            if (enumC10447 == l.EnumC10447.MISSING) {
                throw l.C10061.m17177(m26398);
            }
            if (enumC10447 != l.EnumC10447.DIRECTORY) {
                throw l.C10061.m17181("FILE_NOT_DIRECTORY", "The requested path is not a directory.", m26398, enumC10447);
            }
            java.lang.String str5 = str;
            l.C16482 c16482 = r13;
            java.lang.String str6 = str2;
            l.C16482 c164822 = new l.C16482(c14328, m17183.f50287, m26398, asBoolean, m13862, c21744);
            java.util.ArrayList arrayList = new java.util.ArrayList(m26562);
            while (arrayList.size() < m26562 && c16482.m25456()) {
                if (!c16482.m25456()) {
                    throw new java.lang.IllegalStateException("No more file entries");
                }
                l.C16482 c164823 = c16482;
                l.C12892 c12892 = c164823.f56009;
                c164823.f56009 = null;
                arrayList.add(c12892);
                c16482 = c164823;
            }
            boolean m25456 = c16482.m25456();
            java.lang.String m2129 = m25456 ? l.C0914.m2129(m26398, asBoolean, m26562, m13862.f42112, new l.C21744(((l.C12892) arrayList.get(arrayList.size() - 1)).f43832, c21744.f74465)) : str5;
            java.util.ArrayList m22596 = l.C14328.m22596(arrayList);
            arrayList.size();
            m20107.close();
            bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("hasMore", m25456);
            bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
            java.util.Iterator it = m22596.iterator();
            while (it.hasNext()) {
                array.add((java.lang.String) it.next());
            }
            bin.mt.json.JSONObject add2 = bin.mt.json.JSON.object().add(str6, m26398).add("listing", array).add("pagination", add);
            bin.mt.json.JSONArray array2 = bin.mt.json.JSON.array();
            if (m25456) {
                array2.add(l.C14647.m23066("mt_file_list", "continue", "Continue this exact local directory traversal.", bin.mt.json.JSON.object().add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, m26398).add("recursive", asBoolean).add("cursor", m2129).add("limit", m26562)));
            }
            return new l.C1611(l.C2329.m5276(add2, array2));
        } catch (java.lang.Throwable th) {
            try {
                m20107.close();
            } catch (java.lang.Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m26563(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        java.lang.String concat = "Invalid ".concat(str);
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || !jSONValue.isString()) {
            throw m26564(jSONValue, concat, str);
        }
        return jSONValue.asString();
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static int m26562(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get("limit");
        if (jSONValue == null || !jSONValue.isNumber()) {
            throw m26564(jSONValue, "Invalid limit", "limit");
        }
        try {
            int m6903 = l.C3174.m6903(jSONValue);
            if (m6903 < 1 || m6903 > 1000) {
                throw m26564(jSONValue, "limit must be between 1 and 1000", "limit");
            }
            return m6903;
        } catch (java.lang.ArithmeticException | java.lang.NumberFormatException unused) {
            throw m26564(jSONValue, "Invalid limit", "limit");
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m26564(bin.mt.json.JSONValue jSONValue, java.lang.String str, java.lang.String str2) {
        return l.C12385.m20279(str, str2, jSONValue, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, "").add("recursive", false).add("cursor", "").add("limit", 200));
    }

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m26561() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, l.C23286.m33517("string", "Absolute or Home-relative directory. Pass \"\" (empty string) for the current Home directory.")).add("recursive", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Pass false initially to list only the current directory; true traverses readable subdirectories depth-first without following recognized links.")).add("cursor", l.C23286.m33517("string", "Pass \"\" (empty string) initially; later copy the server-provided cursor unchanged.")), "integer", "Page size from 1 to 1000; recommended value is 200 and must remain unchanged for a cursor.", "limit", "Arguments for mt_file_list.");
    }
}
