package l;
/* compiled from: J79S */
/* renamed from: l.ۨ֫᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C11603 {

    /* renamed from: ۧ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39895;

    /* renamed from: ܶ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String f39898;

    /* renamed from: ۘ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39890 = {"workspaceId", "editSessionId", "target", "query", "prefix", "includeMatchOffsets", "limit", "snippetMaxChars"};

    /* renamed from: ܽ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39899 = {"overview", "axml", "resource_table_names", "resource_table_values", "resource_table_file_paths", "dex_names", "dex_strings", "dex_string_members", "smali", "native_symbols", "native_strings"};

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39887 = {"workspaceId", "editSessionId", "reads", "maxValueChars", "maxValueXmlChars", "maxItemsPerValue", "resolveReferences", "maxChars", "cursor"};

    /* renamed from: ۠  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39893 = {"locator", "variant"};

    /* renamed from: ۬  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39897 = {"workspaceId", "editSessionId", "locator", "methodResolution", "view", "maxChars", "limit"};

    /* renamed from: ۖ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39888 = {"exact", "slot", "dispatch", "not_applicable"};

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39889 = {"workspaceId", "editSessionId", "locator", "targetVersion", "encoding", "edits"};

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39896 = {"workspaceId", "editSessionId", "locator", "targetVersion"};

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39902 = {"workspaceId", "editSessionId", "locator", "patches", "targetVersion"};

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39894 = {"byteOffset", "expectedHex", "replacementHex"};

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39900 = {"workspaceId", "editSessionId", "edits"};

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39892 = {"workspaceId", "editSessionId", "runChecks"};

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39904 = {"mode", "matchText", "writeText"};

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39891 = {"locator", "variant", "targetVersion", "valueXml"};

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39901 = {"workspaceId", "editSessionId", "outputPath", "overwrite", "sign"};

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f39903 = {"workspaceId", "editSessionId", "outputPath", "overwrite"};

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m19329(char c) {
        if (c < '0' || c > '9') {
            if (c < 'a' || c > 'f') {
                if (c < 'A' || c > 'F') {
                    return -1;
                }
                return c - '7';
            }
            return c - 'W';
        }
        return c - '0';
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19339(int i) {
        return l.C23767.m34051(i, "edits[", "]");
    }

    static {
        java.lang.String[] strArr = {"axml", "resource_table_id", "resource_table_name", "resource_table_value", "resource_table_file_path", "dex_class", "dex_field", "dex_method", "dex_string", "smali", "native_symbol", "native_string"};
        f39895 = strArr;
        java.lang.StringBuilder sb = new java.lang.StringBuilder("Valid scopes are: ");
        java.lang.StringBuilder sb2 = new java.lang.StringBuilder();
        if (strArr.length > 0) {
            sb2.append((java.lang.CharSequence) strArr[0]);
            for (int i = 1; i < strArr.length; i++) {
                sb2.append((java.lang.CharSequence) ", ");
                sb2.append((java.lang.CharSequence) strArr[i]);
            }
        }
        sb.append(sb2.toString());
        sb.append(". Pass scopes as a JSON array even for one scope, for example [\"dex_class\"] or [\"dex_string\", \"smali\", \"resource_table_value\", \"axml\"]. Single strings and comma-separated strings such as \"dex_string,smali\" are invalid.");
        f39898 = sb.toString();
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m19296(java.lang.String str, java.lang.String str2) {
        if (str2 == null) {
            return bin.mt.json.JSON.NULL;
        }
        return bin.mt.json.JSON.value(m19344(str, "zip_entry".equals(str) ? str2 : null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, "resource".equals(str) ? str2 : null));
    }

    /* renamed from: ۠  reason: not valid java name and contains not printable characters */
    public static l.C0745 m19303(bin.mt.json.JSONObject jSONObject) {
        m19356(jSONObject, "open", com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, "temporary");
        java.lang.String m19286 = m19286(jSONObject, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
        bin.mt.json.JSONValue jSONValue = jSONObject.get("temporary");
        if (jSONValue == null || !jSONValue.isNull()) {
            boolean m19361 = m19361(jSONObject, "temporary");
            if ("mt://current-apk".equals(m19286)) {
                return new l.C0745(null, null, !m19361, m19361, null);
            }
            if (!m19286.startsWith("mt://installed-app/")) {
                if (!m19286.startsWith("mt://workspace/")) {
                    l.C12406 m13862 = l.C5097.f18053.m13862();
                    java.lang.String m26398 = l.C17200.m26398(m13862, m19286, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, false);
                    m13862.m20315(m26398);
                    return new l.C0745(m26398, null, !m19361, m19361, null);
                }
                java.lang.String substring = m19286.substring(15);
                if (substring.isEmpty()) {
                    throw l.C12385.m20279("Invalid path", com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, bin.mt.json.JSON.value(m19286), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, "mt://workspace/ab12cd34").add("temporary", false));
                }
                if (m19361) {
                    throw l.C12385.m20279("temporary is invalid when reopening a workspace", "temporary", bin.mt.json.JSON.value(true), bin.mt.json.JSON.array(false), bin.mt.json.JSON.object().add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, "mt://workspace/ab12cd34").add("temporary", false));
                }
                return new l.C0745(null, substring, true, false, null);
            }
            java.lang.String substring2 = m19286.substring(19);
            if (!substring2.isEmpty() && substring2.length() <= 255 && substring2.charAt(0) != '.' && !substring2.endsWith(".")) {
                boolean z = false;
                for (int i = 0; i < substring2.length(); i++) {
                    char charAt = substring2.charAt(i);
                    if (charAt == '.') {
                        if (!z) {
                            z = true;
                        }
                    } else if ((charAt >= 'a' && charAt <= 'z') || ((charAt >= 'A' && charAt <= 'Z') || ((charAt >= '0' && charAt <= '9') || charAt == '_'))) {
                        z = false;
                    }
                }
                try {
                    android.content.pm.ApplicationInfo applicationInfo = l.C17388.m26647().getPackageInfo(substring2, 0).applicationInfo;
                    if (applicationInfo == null || applicationInfo.sourceDir == null || !new java.io.File(applicationInfo.sourceDir).isAbsolute()) {
                        throw l.C12385.m20276("INSTALLED_APP_UNAVAILABLE", "Installed APK is unavailable");
                    }
                    java.lang.String str = applicationInfo.sourceDir;
                    return new l.C0745(str, null, !m19361, m19361, new l.C6131(l.C3258.m7014(applicationInfo).size(), substring2, str));
                } catch (android.content.pm.PackageManager.NameNotFoundException unused) {
                    throw l.C12385.m20281("INSTALLED_APP_NOT_FOUND", "Installed app is no longer available", true, "warning", null, null);
                } catch (java.lang.SecurityException unused2) {
                    throw l.C12385.m20275("INSTALLED_APPS_ACCESS_DENIED", "Cannot query installed app");
                }
            }
            throw l.C12385.m20279("Invalid installed app target", com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, bin.mt.json.JSON.value(m19286), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, "mt://installed-app/com.example.app"));
        }
        throw l.C12385.m20279("Invalid temporary", "temporary", jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C10082 m19349(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String str2) {
        java.lang.String[] strArr = {"workspaceId", "editSessionId", "prefix", "limit"};
        m19356(jSONObject, str, strArr);
        m19357(jSONObject, strArr);
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m19369 = m19369(jSONObject, "editSessionId");
        java.lang.String m193692 = m19369(jSONObject, "prefix");
        int m19291 = m19291(jSONObject, "limit");
        m19355(m19291, 1, 1000, "limit");
        return new l.C10082(m19286, m19369, str2, m193692, m19291, 0, 200, "*", "*");
    }

    /* renamed from: ۘ  reason: not valid java name and contains not printable characters */
    public static l.C10082 m19289(bin.mt.json.JSONObject jSONObject) {
        m19356(jSONObject, "mt_apk_dex_read_class_outline", "workspaceId", "editSessionId", "locator", "view", "members", "maxChars", "limit");
        m19357(jSONObject, "workspaceId", "editSessionId", "locator", "view", "members", "maxChars", "limit");
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m19369 = m19369(jSONObject, "editSessionId");
        java.lang.String m19302 = m19302(m19285(jSONObject));
        int m19291 = m19291(jSONObject, "limit");
        m19355(m19291, 1, 1000, "limit");
        return new l.C10082(m19286, m19369, "dex_class_outline", "", m19302, m19291, 0, 0, m19291, "*", "*", m19298(jSONObject), m19313(jSONObject), m19331(jSONObject));
    }

    /* renamed from: ۬  reason: not valid java name and contains not printable characters */
    public static l.C11518 m19318(bin.mt.json.JSONObject jSONObject) {
        m19356(jSONObject, "read_text", "workspaceId", "editSessionId", "locator", "limit", "maxChars", "startLine", "startColumn", "targetVersion", "encoding");
        m19357(jSONObject, "workspaceId", "editSessionId", "locator");
        m19369(jSONObject, "targetVersion");
        m19369(jSONObject, "encoding");
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m19369 = m19369(jSONObject, "editSessionId");
        l.C13673 m19321 = m19321(jSONObject);
        java.lang.String str = m19321.f46030;
        if (!"entry_text".equals(str) && !"axml".equals(str) && !"dex_class_smali".equals(str) && !"dex_method_smali".equals(str) && !"dex_field_smali".equals(str)) {
            throw l.C12385.m20279("mt_apk_read_text accepts only text locators", "locator", bin.mt.json.JSON.value(m19287(m19345(m19321))), bin.mt.json.JSON.array("zip_entry", "axml", "dex_class", "dex_method", "dex_field"), bin.mt.json.JSON.object().add("locator", m19344("zip_entry", "AndroidManifest.xml", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)));
        }
        int m19309 = m19309(49152, jSONObject, "maxChars");
        m19355(m19309, 1, (int) com.tencent.mm.opensdk.modelmsg.WXMediaMessage.MINI_PROGRAM__THUMB_LENGHT, "maxChars");
        int m193092 = m19309(500, jSONObject, "limit");
        m19355(m193092, 1, 2000, "limit");
        int m193093 = m19309(0, jSONObject, "startLine");
        m19355(m193093, 0, Integer.MAX_VALUE, "startLine");
        int m193094 = m19309(0, jSONObject, "startColumn");
        m19355(m193094, 0, Integer.MAX_VALUE, "startColumn");
        return new l.C11518(m19286, m19369, m19321, org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, m193093, m193094, m193092, m19309, 0L, 256, "startColumn", bin.mt.json.JSON.value(m193094));
    }

    /* renamed from: ܽ  reason: not valid java name and contains not printable characters */
    public static l.C11518 m19322(bin.mt.json.JSONObject jSONObject) {
        m19356(jSONObject, "read_bytes", "workspaceId", "editSessionId", "locator", "byteOffset", "maxBytes", "targetVersion");
        m19357(jSONObject, "workspaceId", "editSessionId", "locator", "byteOffset", "maxBytes", "targetVersion");
        m19369(jSONObject, "targetVersion");
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m19369 = m19369(jSONObject, "editSessionId");
        l.C13673 m19321 = m19321(jSONObject);
        if (!"entry_text".equals(m19321.f46030)) {
            throw l.C12385.m20279("mt_apk_read_bytes accepts only zip_entry locators", "locator", bin.mt.json.JSON.value(m19287(m19345(m19321))), bin.mt.json.JSON.array("zip_entry"), bin.mt.json.JSON.object().add("locator", m19344("zip_entry", "classes.dex", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)));
        }
        long m17121 = l.C10019.m17121(jSONObject, "byteOffset", 0L, 9007199254740991L);
        int m19291 = m19291(jSONObject, "maxBytes");
        m19355(m19291, 1, 65536, "maxBytes");
        l.C10019.m17122("byteOffset", m17121, m19291);
        return new l.C11518(m19286, m19369, m19321, "hex", 0, 0, 500, 49152, m17121, m19291, null, null);
    }

    /* renamed from: ܶ  reason: not valid java name and contains not printable characters */
    public static l.C15827 m19320(bin.mt.json.JSONObject jSONObject) {
        java.lang.String[] strArr = f39887;
        m19356(jSONObject, "resource_read", strArr);
        m19357(jSONObject, strArr);
        l.C23624.m33952(jSONObject);
        m19369(jSONObject, "cursor");
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m19369 = m19369(jSONObject, "editSessionId");
        java.lang.String str = "locator";
        bin.mt.json.JSONObject add = l.C4963.m10062("workspaceId", m19286, "editSessionId", m19369).add("reads", bin.mt.json.JSON.array().add(bin.mt.json.JSON.object().add("locator", m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, "0x7F010000")).add("variant", "default"))).add("maxValueChars", 4096).add("maxValueXmlChars", 32768).add("maxItemsPerValue", 50).add("resolveReferences", false).add("maxChars", 32768).add("cursor", "");
        bin.mt.json.JSONArray m19332 = m19332(jSONObject, add, "reads");
        if (m19332.size() == 0 || m19332.size() > 200) {
            throw l.C12385.m20279("Invalid reads", "reads", bin.mt.json.JSON.value(m19332.size()), bin.mt.json.JSON.array("1..200 items"), add);
        }
        java.util.ArrayList arrayList = new java.util.ArrayList(m19332.size());
        int i = 0;
        while (i < m19332.size()) {
            bin.mt.json.JSONValue jSONValue = m19332.get(i);
            if (jSONValue == null || !jSONValue.isObject()) {
                throw l.C12385.m20279("Invalid reads item", l.C23767.m34051(i, "reads[", "]"), jSONValue, bin.mt.json.JSON.array(), add);
            }
            bin.mt.json.JSONObject asObject = jSONValue.asObject();
            java.util.List asList = java.util.Arrays.asList(f39893);
            for (java.lang.String str2 : asObject.names()) {
                bin.mt.json.JSONArray jSONArray = m19332;
                if (!asList.contains(str2)) {
                    throw l.C12385.m20279("Invalid resource_read item argument", m19297(i, str2), asObject.get(str2), l.C3174.m6905(asList), add);
                }
                m19332 = jSONArray;
            }
            bin.mt.json.JSONArray jSONArray2 = m19332;
            java.lang.String m19297 = m19297(i, str);
            bin.mt.json.JSONValue jSONValue2 = asObject.get(str);
            if (jSONValue2 == null || jSONValue2.isNull()) {
                throw m19366(add, m19297);
            }
            l.C22019 m19354 = m19354(add, jSONValue2, m19297);
            java.lang.String str3 = str;
            java.lang.String str4 = m19354.f75343;
            java.lang.String str5 = m19369;
            if (!"resource".equals(str4)) {
                throw l.C12385.m20279("mt_apk_resource_read accepts only resource locators", m19297, bin.mt.json.JSON.value(str4), bin.mt.json.JSON.array("resource"), add);
            }
            java.lang.String m14282 = l.C7675.m14282(m19354.f75342, m19297);
            java.lang.String m192972 = m19297(i, "variant");
            bin.mt.json.JSONValue jSONValue3 = asObject.get("variant");
            if (jSONValue3 == null || jSONValue3.isNull()) {
                throw m19366(add, m192972);
            }
            if (!jSONValue3.isString()) {
                throw l.C12385.m20279(l.C0226.m880("Invalid ", m192972), m192972, jSONValue3, (bin.mt.json.JSONArray) null, add);
            }
            java.lang.String asString = jSONValue3.asString();
            if (asString.isEmpty()) {
                throw l.C12385.m20279(l.C0226.m880("Invalid ", m192972), m192972, bin.mt.json.JSON.value(asString), (bin.mt.json.JSONArray) null, add);
            }
            if ("*".equals(asString)) {
                throw l.C12385.m20279("Invalid reads item variant", m19297(i, "variant"), bin.mt.json.JSON.value(asString), bin.mt.json.JSON.array("default"), add);
            }
            arrayList.add(new l.C17263(m14282, asString));
            i++;
            str = str3;
            m19369 = str5;
            m19332 = jSONArray2;
        }
        int m19291 = m19291(jSONObject, "maxValueChars");
        m19355(m19291, 1, 32768, "maxValueChars");
        int m192912 = m19291(jSONObject, "maxValueXmlChars");
        m19355(m192912, 1, 1048576, "maxValueXmlChars");
        int m192913 = m19291(jSONObject, "maxItemsPerValue");
        m19355(m192913, 0, 2000, "maxItemsPerValue");
        return new l.C15827(m19286, m19369, arrayList, m19291, m192912, m192913, m19327(jSONObject, "resolveReferences"));
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19297(int i, java.lang.String str) {
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        sb.append("reads[" + i + "]");
        sb.append(".");
        sb.append(str);
        return sb.toString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C16545 m19353(l.C1189 c1189, l.C16017 c16017) {
        java.util.ArrayList m19347;
        java.lang.String str = c16017.f54356;
        java.lang.String str2 = c1189.f4441;
        java.lang.String str3 = c1189.f4442;
        java.lang.String str4 = null;
        if (!str.equals(str2)) {
            throw l.C12385.m20279("Invalid workspaceId", "workspaceId", bin.mt.json.JSON.value(str2), (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        if ("overview".equals(str3)) {
            m19347 = m19346((bin.mt.json.JSONArray) null, c16017.f54357, c16017.f54355, c16017.f54354);
        } else if ("axml".equals(str3)) {
            m19347 = m19347("axml");
        } else if ("resource_table_names".equals(str3)) {
            m19347 = m19347("resource_table_id", "resource_table_name");
        } else if ("resource_table_values".equals(str3)) {
            m19347 = m19347("resource_table_value");
        } else if ("resource_table_file_paths".equals(str3)) {
            m19347 = m19347("resource_table_file_path");
        } else if ("dex_names".equals(str3)) {
            m19347 = m19347("dex_class", "dex_field", "dex_method");
        } else if ("dex_strings".equals(str3) || "dex_string_members".equals(str3)) {
            m19347 = m19347("dex_string");
        } else if ("smali".equals(str3)) {
            m19347 = m19347("smali");
        } else if ("native_symbols".equals(str3)) {
            m19347 = m19347("native_symbol");
        } else if ("native_strings".equals(str3)) {
            m19347 = m19347("native_string");
        } else {
            throw l.C12385.m20279("Invalid target", "target", bin.mt.json.JSON.value(str3), l.C3174.m6905(java.util.Arrays.asList(f39899)), m19292("overview", "AndroidManifest"));
        }
        java.lang.String str5 = c1189.f4440;
        java.lang.String str6 = c1189.f4442;
        java.lang.String str7 = c1189.f4435;
        int i = c1189.f4437;
        int i2 = c1189.f4443;
        boolean z = i2 > 0;
        boolean z2 = !"overview".equals(str6);
        boolean z3 = c1189.f4438;
        java.lang.String m2778 = c1189.m2778();
        if ("resource_table_names".equals(str3) || "resource_table_values".equals(str3) || "resource_table_file_paths".equals(str3)) {
            str4 = m19282(c1189.f4436);
        }
        return new l.C16545(str2, str5, str6, str7, m19347, i, z, i2, z2, z3, m2778, str4, c1189.m2779(), "dex_string_members".equals(str3) ? "member" : org.simpleframework.xml.strategy.Name.LABEL, c1189.f4439, new l.C9238(0, 0, 0, -1, 0));
    }

    /* renamed from: ۤ  reason: not valid java name and contains not printable characters */
    public static l.C12955 m19306(bin.mt.json.JSONObject jSONObject) {
        java.lang.String[] strArr = f39897;
        m19356(jSONObject, "dex_xref", strArr);
        m19357(jSONObject, strArr);
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m19369 = m19369(jSONObject, "editSessionId");
        l.C18067 m19326 = m19326(m19285(jSONObject), jSONObject.get("locator"));
        java.lang.String m192862 = m19286(jSONObject, "methodResolution");
        m19300(m192862, jSONObject.get("methodResolution"));
        m19360(m19326, m192862, jSONObject.get("methodResolution"));
        int m19291 = m19291(jSONObject, "limit");
        m19355(m19291, 1, 200, "limit");
        return new l.C12955(m19286, m19369, m19326.f61322, m19326.f61323, m19326.f61321, m192862, m19291, new l.C3914(0, 0, 0), m19298(jSONObject), m19331(jSONObject));
    }

    /* renamed from: ܽ  reason: not valid java name and contains not printable characters */
    public static void m19323(java.lang.String str) {
        if (l.C14539.m22860(str)) {
            return;
        }
        throw l.C12385.m20279("Copy the opaque targetVersion of an existing target", "targetVersion", str == null ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(str), bin.mt.json.JSON.array(), bin.mt.json.JSON.object());
    }

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public static l.C12237 m19371(bin.mt.json.JSONObject jSONObject) {
        l.C22737 c22737;
        java.lang.String[] strArr = f39896;
        m19356(jSONObject, "mt_apk_delete", strArr);
        m19357(jSONObject, strArr);
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m192862 = m19286(jSONObject, "editSessionId");
        if (m192862.isEmpty()) {
            throw l.C12385.m20279("mt_apk_delete requires a non-empty editSessionId", "editSessionId", bin.mt.json.JSON.value(m192862), bin.mt.json.JSON.array("edit session id returned by mt_apk_session_create"), m19334(m19286, "edit1234", "dex_class"));
        }
        l.C22019 m19354 = m19354(m19334("<workspaceId>", "<editSessionId>", "smali_class"), bin.mt.json.JSON.value(m19285(jSONObject)), "locator");
        java.lang.String str = m19354.f75342;
        java.lang.String str2 = m19354.f75343;
        if ("dex_class".equals(str2)) {
            c22737 = new l.C22737("smali_class", m19363(str));
        } else if (!"dex_method".equals(str2)) {
            if (!"axml".equals(str2) && !"zip_entry".equals(str2)) {
                throw l.C12385.m20279("Unsupported locator", "locator", bin.mt.json.JSON.value(str2), bin.mt.json.JSON.array("dex_class", "dex_method", "axml", "zip_entry"), m19334("<workspaceId>", "<editSessionId>", "smali_class"));
            }
            if (str != null && str.endsWith("/")) {
                m19305(str.substring(0, str.length() - 1));
            } else {
                m19305(str);
            }
            c22737 = new l.C22737(str2, str);
        } else {
            l.C7654 m19315 = m19315(str, com.alipay.sdk.m.t.e.s, true);
            c22737 = new l.C22737("smali_method", m19288(m19315.f26325, m19315.f26324));
        }
        return new l.C12237(m19286, m192862, c22737.f77481, c22737.f77482);
    }

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public static l.C17982 m19368(bin.mt.json.JSONObject jSONObject) {
        java.lang.String[] strArr;
        java.lang.String m14282;
        int i;
        int i2;
        java.lang.String str;
        m19356(jSONObject, "mt_apk_resource_delete", "workspaceId", "editSessionId", "deletes");
        m19357(jSONObject, "workspaceId", "editSessionId", "deletes");
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m192862 = m19286(jSONObject, "editSessionId");
        bin.mt.json.JSONArray m19295 = m19295(jSONObject, "deletes");
        if (m19295.isEmpty() || m19295.size() > 200) {
            throw l.C12385.m20279("deletes must contain 1..200 targets", "deletes", bin.mt.json.JSON.value(m19295.size()), (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        java.util.ArrayList arrayList = new java.util.ArrayList();
        int i3 = 0;
        while (i3 < m19295.size()) {
            try {
                bin.mt.json.JSONValue jSONValue = m19295.get(i3);
                if (!jSONValue.isObject()) {
                    throw l.C12385.m20279("Expected a deletion target object", "", jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                }
                bin.mt.json.JSONObject asObject = jSONValue.asObject();
                java.lang.String m192863 = m19286(asObject, "kind");
                if ("resource".equals(m192863)) {
                    strArr = new java.lang.String[]{"kind", "locator"};
                } else if ("variant".equals(m192863)) {
                    strArr = new java.lang.String[]{"kind", "locator", "variant"};
                } else if (!"type_variant".equals(m192863)) {
                    throw l.C12385.m20279("Unsupported resource deletion kind", "kind", bin.mt.json.JSON.value(m192863), bin.mt.json.JSON.array("resource", "variant", "type_variant"), bin.mt.json.JSON.object());
                } else {
                    strArr = new java.lang.String[]{"kind", "packageId", "typeId", "variant"};
                }
                bin.mt.json.JSONArray jSONArray = m19295;
                m19356(asObject, "resource deletion", strArr);
                m19357(asObject, strArr);
                if ("type_variant".equals(m192863)) {
                    int m19324 = m19324(m19286(asObject, "packageId"), "packageId");
                    i2 = m19324(m19286(asObject, "typeId"), "typeId");
                    m14282 = null;
                    i = m19324;
                } else {
                    java.lang.String m192864 = m19286(asObject, "locator");
                    if (!m192864.startsWith("resource:")) {
                        throw l.C12385.m20279("Expected a resource locator", "locator", bin.mt.json.JSON.value(m192864), (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                    }
                    m14282 = l.C7675.m14282(m192864.substring(9), "locator");
                    i = 0;
                    i2 = 0;
                }
                if ("resource".equals(m192863)) {
                    str = null;
                } else {
                    str = m19286(asObject, "variant");
                    if (str.indexOf(42) >= 0 || (!"default".equals(str) && (!str.startsWith("-") || str.length() == 1))) {
                        throw l.C12385.m20279("Use default or an exact returned variant with a leading hyphen; wildcards are not accepted", "variant", bin.mt.json.JSON.value(str), (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
                    }
                }
                arrayList.add(new l.C7210(m192863, i, m14282, str, i2));
                i3++;
                m19295 = jSONArray;
            } catch (l.C12385 e) {
                java.lang.String m34051 = l.C23767.m34051(i3, "deletes[", "]");
                bin.mt.json.JSONObject jSONObject2 = e.f42057;
                java.lang.String string = jSONObject2.getString("argument", "");
                if (!string.isEmpty()) {
                    m34051 = l.C13748.m21903(m34051, ".", string);
                }
                jSONObject2.put("argument", m34051).put("failedDeleteIndex", i3).put("deleteTarget", bin.mt.json.JSON.NULL);
                throw e;
            }
        }
        return new l.C17982(m19286, m192862, arrayList);
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static int m19324(java.lang.String str, java.lang.String str2) {
        if (str.length() == 4 && str.startsWith("0x")) {
            int m19329 = m19329(str.charAt(2));
            int m193292 = m19329(str.charAt(3));
            if (m19329 >= 0 && m193292 >= 0 && m19329 + m193292 > 0) {
                return (m19329 * 16) + m193292;
            }
        }
        throw l.C12385.m20279(str2.concat(" must be 0x followed by two hex digits in 0x01..0xff"), str2, bin.mt.json.JSON.value(str), (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }

    /* renamed from: ۧ  reason: not valid java name and contains not printable characters */
    public static l.C4336 m19307(bin.mt.json.JSONObject jSONObject) {
        java.lang.String[] strArr = f39902;
        m19356(jSONObject, "patch_bytes", strArr);
        m19357(jSONObject, strArr);
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m192862 = m19286(jSONObject, "editSessionId");
        if (m192862.isEmpty()) {
            throw l.C12385.m20279("mt_apk_patch_bytes requires a non-empty editSessionId", "editSessionId", bin.mt.json.JSON.value(m192862), bin.mt.json.JSON.array("edit session id returned by mt_apk_session_create"), m19310(m19286, "edit1234", "assets/data.bin"));
        }
        l.C22019 m19354 = m19354(m19310(m19286, m192862, "assets/data.bin"), bin.mt.json.JSON.value(m19285(jSONObject)), "locator");
        java.lang.String str = m19354.f75343;
        if ("zip_entry".equals(str)) {
            java.lang.String str2 = m19354.f75342;
            m19305(str2);
            bin.mt.json.JSONArray m19332 = m19332(jSONObject, m19310(m19286, m192862, str2), "patches");
            bin.mt.json.JSONObject m19310 = m19310(m19286, m192862, str2);
            if (m19332.size() != 0) {
                if (m19332.size() <= 200) {
                    java.util.ArrayList arrayList = new java.util.ArrayList();
                    int i = 0;
                    int i2 = 0;
                    while (i < m19332.size()) {
                        bin.mt.json.JSONValue jSONValue = m19332.get(i);
                        if (jSONValue == null || !jSONValue.isObject()) {
                            throw l.C12385.m20279("Invalid patches item", l.C23767.m34051(i, "patches[", "]"), jSONValue, bin.mt.json.JSON.array(), m19310);
                        }
                        bin.mt.json.JSONObject asObject = jSONValue.asObject();
                        java.util.List asList = java.util.Arrays.asList(f39894);
                        for (java.lang.String str3 : asObject.names()) {
                            if (!asList.contains(str3)) {
                                throw l.C12385.m20279("Invalid patch item argument", m19312(i, str3), asObject.get(str3), l.C3174.m6905(asList), m19310);
                            }
                        }
                        java.lang.String m19312 = m19312(i, "byteOffset");
                        bin.mt.json.JSONValue jSONValue2 = asObject.get("byteOffset");
                        if (jSONValue2 == null || jSONValue2.isNull()) {
                            throw m19366(m19310, m19312);
                        }
                        if (!jSONValue2.isNumber()) {
                            throw l.C12385.m20279(l.C0226.m880("Invalid ", m19312), m19312, jSONValue2, (bin.mt.json.JSONArray) null, m19310);
                        }
                        try {
                            int m6903 = l.C3174.m6903(jSONValue2);
                            if (m6903 < 0) {
                                throw l.C12385.m20278(m19312, jSONValue2, 0L, 2147483647L, m19310);
                            }
                            byte[] m19362 = m19362(asObject, i, "expectedHex", m19310);
                            byte[] m193622 = m19362(asObject, i, "replacementHex", m19310);
                            bin.mt.json.JSONArray jSONArray = m19332;
                            if (m19362.length != m193622.length) {
                                throw l.C12385.m20279("expectedHex and replacementHex must contain the same byte count", m19312(i, "replacementHex"), asObject.get("replacementHex"), bin.mt.json.JSON.array("same byte count as expectedHex"), m19310);
                            }
                            if (m19362.length > 4096) {
                                throw l.C12385.m20279("Patch item is too large", m19312(i, "replacementHex"), bin.mt.json.JSON.value(m19362.length), bin.mt.json.JSON.array("1..4096"), m19310);
                            }
                            i2 += m19362.length;
                            if (i2 > 65536) {
                                throw l.C12385.m20279("Patch byte budget exceeded", "patches", bin.mt.json.JSON.value(i2), bin.mt.json.JSON.array("1..65536"), m19310);
                            }
                            arrayList.add(new l.C8646(m6903, m19362, m193622));
                            i++;
                            m19332 = jSONArray;
                        } catch (java.lang.ArithmeticException | java.lang.NumberFormatException unused) {
                            throw l.C12385.m20279(l.C0226.m880("Invalid ", m19312), m19312, jSONValue2, (bin.mt.json.JSONArray) null, m19310);
                        }
                    }
                    return new l.C4336(m19286, m192862, str2, arrayList);
                }
                throw l.C12385.m20279("patches must contain at most 200 items", "patches", bin.mt.json.JSON.value(m19332.size()), bin.mt.json.JSON.array("1..200"), m19310);
            }
            throw l.C12385.m20279("patches must contain at least one item", "patches", m19332, bin.mt.json.JSON.array("1..200"), m19310);
        }
        throw l.C12385.m20279("mt_apk_patch_bytes accepts only zip_entry locators", "locator", bin.mt.json.JSON.value(str), bin.mt.json.JSON.array("zip_entry"), m19310(m19286, m192862, "assets/data.bin"));
    }

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static l.C24448 m19304(bin.mt.json.JSONObject jSONObject) {
        java.lang.String[] strArr = f39900;
        m19356(jSONObject, "mt_apk_resource_edit", strArr);
        m19357(jSONObject, strArr);
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m192862 = m19286(jSONObject, "editSessionId");
        java.lang.String str = "default";
        bin.mt.json.JSONArray m19332 = m19332(jSONObject, m19335(m19286, m192862, "0x7f010000", "default"), "edits");
        bin.mt.json.JSONObject m19335 = m19335(m19286, m192862, "0x7f010000", "default");
        if (m19332.size() == 0) {
            l.C12385 m20279 = l.C12385.m20279("edits must contain at least one item", "edits", m19332, bin.mt.json.JSON.array("1..200"), m19335);
            m19358(m20279, m19286, m192862);
            throw m20279;
        } else if (m19332.size() > 200) {
            l.C12385 m202792 = l.C12385.m20279("edits must contain at most 200 items", "edits", bin.mt.json.JSON.value(m19332.size()), bin.mt.json.JSON.array("1..200"), m19335);
            m19358(m202792, m19286, m192862);
            throw m202792;
        } else {
            java.util.ArrayList arrayList = new java.util.ArrayList();
            java.util.LinkedHashSet linkedHashSet = new java.util.LinkedHashSet();
            int i = 0;
            while (i < m19332.size()) {
                bin.mt.json.JSONValue jSONValue = m19332.get(i);
                if (jSONValue == null || !jSONValue.isObject()) {
                    l.C12385 m202793 = l.C12385.m20279("Invalid edits item", m19339(i), jSONValue, bin.mt.json.JSON.array(), m19335);
                    m19359(m202793, m19286, m192862, i, (java.lang.String) null, (java.lang.String) null);
                    throw m202793;
                }
                bin.mt.json.JSONObject asObject = jSONValue.asObject();
                java.util.List asList = java.util.Arrays.asList(f39891);
                for (java.lang.String str2 : asObject.names()) {
                    if (!asList.contains(str2)) {
                        l.C12385 m202794 = l.C12385.m20279("Invalid edit resource item argument", m19340(i, str2), asObject.get(str2), l.C3174.m6905(asList), m19335);
                        m19359(m202794, m19286, m192862, i, (java.lang.String) null, (java.lang.String) null);
                        throw m202794;
                    }
                }
                bin.mt.json.JSONValue jSONValue2 = asObject.get("locator");
                java.lang.String m19340 = m19340(i, "locator");
                if (jSONValue2 == null || jSONValue2.isNull()) {
                    l.C12385 m19366 = m19366(m19335, m19340);
                    m19359(m19366, m19286, m192862, i, (java.lang.String) null, (java.lang.String) null);
                    throw m19366;
                }
                try {
                    l.C22019 m19354 = m19354(m19335, jSONValue2, m19340);
                    java.lang.String str3 = m19354.f75343;
                    if (!"resource".equals(str3)) {
                        l.C12385 m202795 = l.C12385.m20279("mt_apk_resource_edit accepts only resource locators", m19340, bin.mt.json.JSON.value(str3), bin.mt.json.JSON.array("resource"), m19335);
                        m19359(m202795, m19286, m192862, i, (java.lang.String) null, (java.lang.String) null);
                        throw m202795;
                    }
                    try {
                        java.lang.String m14282 = l.C7675.m14282(m19354.f75342, m19340);
                        bin.mt.json.JSONObject m193352 = m19335(m19286, m192862, m14282, str);
                        bin.mt.json.JSONArray jSONArray = m19332;
                        java.lang.String m19342 = m19342(asObject, m19286, m192862, i, m14282, null, "variant", m193352);
                        if ("*".equals(m19342)) {
                            l.C12385 m202796 = l.C12385.m20279("Invalid variant", m19340(i, "variant"), bin.mt.json.JSON.value(m19342), bin.mt.json.JSON.array(str), m193352);
                            m19359(m202796, m19286, m192862, i, m14282, m19342);
                            throw m202796;
                        }
                        int i2 = i;
                        bin.mt.json.JSONObject jSONObject2 = m19335;
                        java.lang.String m193422 = m19342(asObject, m19286, m192862, i2, m14282, m19342, "targetVersion", m19335(m19286, m192862, m14282, m19342));
                        java.lang.String str4 = str;
                        java.lang.String m193423 = m19342(asObject, m19286, m192862, i2, m14282, m19342, "valueXml", m19335(m19286, m192862, m14282, m19342));
                        if (m193423.trim().isEmpty()) {
                            l.C12385 m202797 = l.C12385.m20279("valueXml is required", m19340(i, "valueXml"), bin.mt.json.JSON.value(m193423), bin.mt.json.JSON.array(), m19335(m19286, m192862, m14282, m19342));
                            m19359(m202797, m19286, m192862, i, m14282, m19342);
                            throw m202797;
                        }
                        if (!linkedHashSet.add(m14282 + '\n' + m19342)) {
                            l.C12385 m202798 = l.C12385.m20279("Duplicate resource edit target", m19340(i, "locator"), bin.mt.json.JSON.value(m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, m14282)), bin.mt.json.JSON.array(), m19335(m19286, m192862, m14282, m19342));
                            m19359(m202798, m19286, m192862, i, m14282, m19342);
                            throw m202798;
                        }
                        arrayList.add(new l.C3618(m14282, m19342, m193422, m193423));
                        i++;
                        str = str4;
                        m19332 = jSONArray;
                        m19335 = jSONObject2;
                    } catch (l.C12385 e) {
                        m19359(e, m19286, m192862, i, (java.lang.String) null, (java.lang.String) null);
                        throw e;
                    }
                } catch (l.C12385 e2) {
                    m19359(e2, m19286, m192862, i, (java.lang.String) null, (java.lang.String) null);
                    throw e2;
                }
            }
            return new l.C24448(m19286, m192862, arrayList);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19342(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String str2, int i, java.lang.String str3, java.lang.String str4, java.lang.String str5, bin.mt.json.JSONObject jSONObject2) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str5);
        java.lang.String m19340 = m19340(i, str5);
        if (jSONValue == null || jSONValue.isNull()) {
            l.C12385 m19366 = m19366(jSONObject2, m19340);
            m19359(m19366, str, str2, i, str3, str4);
            throw m19366;
        } else if (jSONValue.isString()) {
            java.lang.String asString = jSONValue.asString();
            if (asString.isEmpty()) {
                l.C12385 m20279 = l.C12385.m20279(l.C0226.m880("Invalid ", m19340), m19340, bin.mt.json.JSON.value(asString), (bin.mt.json.JSONArray) null, jSONObject2);
                m19359(m20279, str, str2, i, str3, str4);
                throw m20279;
            }
            return asString;
        } else {
            l.C12385 m202792 = l.C12385.m20279(l.C0226.m880("Invalid ", m19340), m19340, jSONValue, (bin.mt.json.JSONArray) null, jSONObject2);
            m19359(m202792, str, str2, i, str3, str4);
            throw m202792;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m19359(l.C12385 c12385, java.lang.String str, java.lang.String str2, int i, java.lang.String str3, java.lang.String str4) {
        bin.mt.json.JSONValue value;
        bin.mt.json.JSONObject put = c12385.f42057.put("workspaceId", str).put("editSessionId", str2).put("failedEditIndex", i);
        if (str3 == null) {
            value = bin.mt.json.JSON.NULL;
        } else {
            value = bin.mt.json.JSON.value(m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, str3));
        }
        bin.mt.json.JSONObject put2 = put.put("locator", value).put("variant", str4 == null ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(str4));
        bin.mt.json.JSONValue jSONValue = bin.mt.json.JSON.NULL;
        put2.put("currentTargetVersion", jSONValue).put("resourceNamePolicy", jSONValue);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m19358(l.C12385 c12385, java.lang.String str, java.lang.String str2) {
        bin.mt.json.JSONObject put = c12385.f42057.put("workspaceId", str).put("editSessionId", str2);
        bin.mt.json.JSONValue jSONValue = bin.mt.json.JSON.NULL;
        put.put("failedEditIndex", jSONValue).put("locator", jSONValue).put("variant", jSONValue).put("currentTargetVersion", jSONValue).put("resourceNamePolicy", jSONValue);
    }

    /* renamed from: ۘ  reason: not valid java name and contains not printable characters */
    public static l.C22737 m19290(java.lang.String str) {
        l.C22019 m19354 = m19354(bin.mt.json.JSON.object().add("locator", m19344("dex_class", (java.lang.String) null, "Lcom/example/Foo;", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)), bin.mt.json.JSON.value(str), "locator");
        java.lang.String str2 = m19354.f75343;
        java.lang.String str3 = m19354.f75342;
        if ("dex_class".equals(str2)) {
            return new l.C22737("smali_class", m19363(str3));
        }
        if (!"dex_method".equals(str2)) {
            if ("axml".equals(str2) || "zip_entry".equals(str2)) {
                m19305(str3);
                return new l.C22737(str2, str3);
            }
            throw l.C12385.m20279("Unsupported locator", "locator", bin.mt.json.JSON.value(str2), bin.mt.json.JSON.array("dex_class", "dex_method", "axml", "zip_entry"), bin.mt.json.JSON.object().add("locator", m19344("dex_class", (java.lang.String) null, "Lcom/example/Foo;", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)));
        }
        l.C7654 m19315 = m19315(str3, com.alipay.sdk.m.t.e.s, true);
        return new l.C22737("smali_method", m19288(m19315.f26325, m19315.f26324));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19341(bin.mt.json.JSONObject jSONObject, int i, java.lang.String str, boolean z, bin.mt.json.JSONObject jSONObject2) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        java.lang.String m19340 = m19340(i, str);
        if (jSONValue == null || jSONValue.isNull()) {
            throw m19366(jSONObject2, m19340);
        }
        if (!jSONValue.isString()) {
            throw l.C12385.m20279(l.C0226.m880("Invalid ", m19340), m19340, jSONValue, (bin.mt.json.JSONArray) null, jSONObject2);
        }
        java.lang.String asString = jSONValue.asString();
        if (z || !asString.isEmpty()) {
            return asString;
        }
        throw l.C12385.m20279(l.C0226.m880("Invalid ", m19340), m19340, bin.mt.json.JSON.value(asString), (bin.mt.json.JSONArray) null, jSONObject2);
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static boolean m19301(java.lang.String str) {
        return "write_target".equals(str) || "replace_match".equals(str) || "insert_before_match".equals(str) || "insert_after_match".equals(str);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19340(int i, java.lang.String str) {
        return m19339(i) + "." + str;
    }

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public static l.C20138 m19283(bin.mt.json.JSONObject jSONObject) {
        java.lang.String[] strArr = f39889;
        java.util.List asList = java.util.Arrays.asList(strArr);
        for (java.lang.String str : jSONObject.names()) {
            if (!asList.contains(str)) {
                throw l.C12385.m20279("Invalid edit_text argument", str, jSONObject.get(str), l.C3174.m6905(asList), m19325(jSONObject));
            }
        }
        java.util.ArrayList arrayList = new java.util.ArrayList();
        for (int i = 0; i < 6; i++) {
            java.lang.String str2 = strArr[i];
            if (!jSONObject.contains(str2)) {
                arrayList.add(str2);
            }
        }
        if (!arrayList.isEmpty()) {
            bin.mt.json.JSONObject m19325 = m19325(jSONObject);
            if (arrayList.size() != 1) {
                java.lang.StringBuilder sb = new java.lang.StringBuilder("Missing parameters: ");
                for (int i2 = 0; i2 < arrayList.size(); i2++) {
                    if (i2 > 0) {
                        sb.append(", ");
                    }
                    sb.append((java.lang.String) arrayList.get(i2));
                }
                throw l.C12385.m20279(sb.toString(), "parameters", (bin.mt.json.JSONValue) null, l.C3174.m6905(arrayList), m19325);
            }
            throw m19366(m19325, (java.lang.String) arrayList.get(0));
        }
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m192862 = m19286(jSONObject, "editSessionId");
        l.C22737 m19290 = m19290(m19285(jSONObject));
        java.lang.String str3 = m19290.f77481;
        java.lang.String str4 = m19290.f77482;
        java.lang.String m19369 = m19369(jSONObject, "targetVersion");
        try {
            m19323(m19369);
            bin.mt.json.JSONArray m19332 = m19332(jSONObject, m19336(m19286, m192862, str3, "replace_match", str4), "edits");
            if (m19332.size() != 0) {
                java.util.ArrayList arrayList2 = new java.util.ArrayList();
                int i3 = -1;
                int i4 = 0;
                while (i4 < m19332.size()) {
                    bin.mt.json.JSONObject m19336 = m19336(m19286, m192862, str3, "replace_match", str4);
                    bin.mt.json.JSONValue jSONValue = m19332.get(i4);
                    if (jSONValue == null || !jSONValue.isObject()) {
                        throw l.C12385.m20279("Invalid edits item", m19339(i4), jSONValue, bin.mt.json.JSON.array(), m19336);
                    }
                    bin.mt.json.JSONObject asObject = jSONValue.asObject();
                    bin.mt.json.JSONArray jSONArray = m19332;
                    java.util.List asList2 = java.util.Arrays.asList(f39904);
                    for (java.lang.String str5 : asObject.names()) {
                        java.lang.String str6 = m19369;
                        if (!asList2.contains(str5)) {
                            throw l.C12385.m20279("Invalid edit item argument", m19340(i4, str5), asObject.get(str5), l.C3174.m6905(asList2), m19336);
                        }
                        m19369 = str6;
                    }
                    java.lang.String str7 = m19369;
                    java.lang.String m19341 = m19341(asObject, i4, "mode", false, m19336);
                    if (m19301(m19341)) {
                        m19336 = m19336(m19286, m192862, str3, m19341, str4);
                    }
                    int i5 = i3;
                    java.util.ArrayList arrayList3 = arrayList2;
                    java.lang.String m193412 = m19341(asObject, i4, "matchText", true, m19336);
                    java.lang.String m193413 = m19341(asObject, i4, "writeText", true, m19336);
                    if ("write_target".equals(m19341)) {
                        if (!m193412.isEmpty()) {
                            throw l.C12385.m20279("write_target requires empty matchText", m19340(i4, "matchText"), bin.mt.json.JSON.value(m193412), bin.mt.json.JSON.array(""), m19336(m19286, m192862, str3, m19341, str4));
                        }
                        if (m193413.isEmpty() && !"zip_entry".equals(str3)) {
                            throw l.C12385.m20279("write_target requires non-empty writeText", m19340(i4, "writeText"), bin.mt.json.JSON.value(m193413), bin.mt.json.JSON.array(), m19336(m19286, m192862, str3, m19341, str4));
                        }
                    } else if ("replace_match".equals(m19341)) {
                        if (m193412.isEmpty()) {
                            throw l.C12385.m20279("replace_match requires non-empty matchText", m19340(i4, "matchText"), bin.mt.json.JSON.value(m193412), bin.mt.json.JSON.array(), m19336(m19286, m192862, str3, m19341, str4));
                        }
                    } else if (!"insert_before_match".equals(m19341) && !"insert_after_match".equals(m19341)) {
                        throw l.C12385.m20279("Invalid mode", m19340(i4, "mode"), bin.mt.json.JSON.value(m19341), bin.mt.json.JSON.array("write_target", "replace_match", "insert_before_match", "insert_after_match"), m19336(m19286, m192862, str3, "replace_match", str4));
                    } else {
                        if (m193412.isEmpty()) {
                            throw l.C12385.m20279(l.C0832.m1995(m19341, " requires non-empty matchText"), m19340(i4, "matchText"), bin.mt.json.JSON.value(m193412), bin.mt.json.JSON.array(), m19336(m19286, m192862, str3, m19341, str4));
                        }
                        if (m193413.isEmpty()) {
                            throw l.C12385.m20279(l.C0832.m1995(m19341, " requires non-empty writeText"), m19340(i4, "writeText"), bin.mt.json.JSON.value(m193413), bin.mt.json.JSON.array(), m19336(m19286, m192862, str3, m19341, str4));
                        }
                    }
                    i3 = "write_target".equals(m19341) ? i4 : i5;
                    l.C20857 c20857 = new l.C20857(m19341, m193412, m193413);
                    arrayList2 = arrayList3;
                    arrayList2.add(c20857);
                    i4++;
                    m19332 = jSONArray;
                    m19369 = str7;
                }
                int i6 = i3;
                java.lang.String str8 = m19369;
                if (arrayList2.size() <= 1 || i6 < 0) {
                    l.C20138 c20138 = new l.C20138(m19286, m192862, str3, str4, str8, arrayList2);
                    c20138.f69691 = m19286(jSONObject, "encoding");
                    if (str3.equals("zip_entry") || c20138.f69691.equals("utf-8")) {
                        return c20138;
                    }
                    throw l.C12385.m20279("Virtual text uses utf-8", "encoding", jSONObject.get("encoding"), bin.mt.json.JSON.array("utf-8"), bin.mt.json.JSON.object());
                }
                throw l.C12385.m20279("write_target must be the only edit", m19340(i6, "mode"), bin.mt.json.JSON.value(((l.C20857) arrayList2.get(i6)).f71870), bin.mt.json.JSON.array("replace_match", "insert_before_match", "insert_after_match"), m19336(m19286, m192862, str3, "replace_match", str4));
            }
            throw l.C12385.m20279("edits must contain at least one item", "edits", m19332, bin.mt.json.JSON.array(), m19336(m19286, m192862, str3, "replace_match", str4));
        } catch (l.C12385 e) {
            throw l.C12385.m20279(e.getMessage(), "targetVersion", bin.mt.json.JSON.value(m19369), bin.mt.json.JSON.array(), m19336(m19286, m192862, str3, m19293(jSONObject), str4));
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static byte[] m19362(bin.mt.json.JSONObject jSONObject, int i, java.lang.String str, bin.mt.json.JSONObject jSONObject2) {
        java.lang.String m19312 = m19312(i, str);
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || jSONValue.isNull()) {
            throw m19366(jSONObject2, m19312);
        }
        if (!jSONValue.isString()) {
            throw l.C12385.m20279(l.C0226.m880("Invalid ", m19312), m19312, jSONValue, (bin.mt.json.JSONArray) null, jSONObject2);
        }
        java.lang.String asString = jSONValue.asString();
        if (asString.isEmpty() || (asString.length() & 1) != 0) {
            throw l.C12385.m20279(l.C0226.m880("Invalid ", m19312), m19312, bin.mt.json.JSON.value(asString), bin.mt.json.JSON.array("non-empty even-length hex"), jSONObject2);
        }
        int length = asString.length() / 2;
        byte[] bArr = new byte[length];
        for (int i2 = 0; i2 < length; i2++) {
            int i3 = i2 * 2;
            int m19329 = m19329(asString.charAt(i3));
            int m193292 = m19329(asString.charAt(i3 + 1));
            if (m19329 < 0 || m193292 < 0) {
                throw l.C12385.m20279(l.C0226.m880("Invalid ", m19312), m19312, bin.mt.json.JSON.value(asString), bin.mt.json.JSON.array("hex characters 0-9, a-f, A-F"), jSONObject2);
            }
            bArr[i2] = (byte) (m193292 | (m19329 << 4));
        }
        return bArr;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19312(int i, java.lang.String str) {
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        sb.append("patches[" + i + "]");
        sb.append(".");
        sb.append(str);
        return sb.toString();
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19325(bin.mt.json.JSONObject jSONObject) {
        l.C22737 c22737;
        l.C22737 c227372;
        bin.mt.json.JSONValue jSONValue = jSONObject.get("workspaceId");
        java.lang.String asString = (jSONValue == null || !jSONValue.isString() || jSONValue.asString().isEmpty()) ? "<workspaceId>" : jSONValue.asString();
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("editSessionId");
        java.lang.String asString2 = (jSONValue2 == null || !jSONValue2.isString() || jSONValue2.asString().isEmpty()) ? "<editSessionId>" : jSONValue2.asString();
        bin.mt.json.JSONValue jSONValue3 = jSONObject.get("locator");
        java.lang.String str = "Lcom/example/EditTarget;";
        if (jSONValue3 == null || !jSONValue3.isString()) {
            c22737 = new l.C22737("smali_class", "Lcom/example/EditTarget;");
        } else {
            java.lang.String asString3 = jSONValue3.asString();
            java.lang.String m19287 = m19287(asString3);
            java.lang.String m19370 = m19370(asString3);
            if (m19287 == null || m19370 == null) {
                c22737 = new l.C22737("smali_class", "Lcom/example/EditTarget;");
            } else {
                if ("dex_method".equals(m19287)) {
                    if (m19370.isEmpty()) {
                        m19370 = "Lcom/example/EditTarget;->target()V";
                    }
                    c227372 = new l.C22737("smali_method", m19370);
                } else if ("axml".equals(m19287)) {
                    if (m19370.isEmpty()) {
                        m19370 = "AndroidManifest.xml";
                    }
                    c227372 = new l.C22737("axml", m19370);
                } else if ("zip_entry".equals(m19287)) {
                    if (m19370.isEmpty()) {
                        m19370 = "assets/example.txt";
                    }
                    c227372 = new l.C22737("zip_entry", m19370);
                } else {
                    if (!m19370.isEmpty()) {
                        try {
                            str = l.C16250.m25087(m19370);
                        } catch (java.lang.RuntimeException | l.C12385 unused) {
                        }
                    }
                    c227372 = new l.C22737("smali_class", str);
                }
                return m19336(asString, asString2, c227372.f77481, m19293(jSONObject), c227372.f77482);
            }
        }
        c227372 = c22737;
        return m19336(asString, asString2, c227372.f77481, m19293(jSONObject), c227372.f77482);
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19293(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONValue jSONValue;
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("mode");
        if (jSONValue2 != null && jSONValue2.isString() && m19301(jSONValue2.asString())) {
            return jSONValue2.asString();
        }
        bin.mt.json.JSONValue jSONValue3 = jSONObject.get("edits");
        return (jSONValue3 != null && jSONValue3.isArray() && jSONValue3.asArray().size() > 0 && jSONValue3.asArray().get(0).isObject() && (jSONValue = jSONValue3.asArray().get(0).asObject().get("mode")) != null && jSONValue.isString() && m19301(jSONValue.asString())) ? jSONValue.asString() : "replace_match";
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19336(java.lang.String str, java.lang.String str2, java.lang.String str3, java.lang.String str4, java.lang.String str5) {
        java.lang.String str6;
        java.lang.String str7;
        java.lang.String str8;
        java.lang.String str9 = ".class public ";
        java.lang.String str10 = "";
        if ("write_target".equals(str4)) {
            if ("smali_class".equals(str3)) {
                str8 = "\n.super Ljava/lang/Object;\n";
                str6 = l.C8305.m15136(str9, str5, str8);
            } else if ("smali_method".equals(str3)) {
                java.lang.StringBuilder sb = new java.lang.StringBuilder(".method public ");
                int indexOf = str5.indexOf("->");
                str6 = l.C19789.m29543(sb, indexOf < 0 ? "method()V" : str5.substring(indexOf + 2), "\n    .registers 1\n    return-void\n.end method");
            } else {
                str6 = "axml".equals(str3) ? "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" />\n" : "text\n";
            }
        } else if ("replace_match".equals(str4)) {
            if ("smali_class".equals(str3)) {
                str8 = "\n";
                str10 = l.C8305.m15136(".class public ", str5, "\n");
                str9 = ".class public final ";
                str6 = l.C8305.m15136(str9, str5, str8);
            } else if ("smali_method".equals(str3)) {
                str7 = "    # inserted marker\n    return-void\n";
                str6 = str7;
                str10 = "    return-void\n";
            } else {
                str10 = "old";
                str6 = "new";
            }
        } else if (!"insert_before_match".equals(str4) && !"insert_after_match".equals(str4)) {
            str6 = "";
        } else if ("smali_class".equals(str3)) {
            str10 = ".super Ljava/lang/Object;\n";
            str6 = "# inserted comment\n";
        } else if ("smali_method".equals(str3)) {
            str7 = "    # inserted marker\n";
            str6 = str7;
            str10 = "    return-void\n";
        } else {
            str10 = "</";
            str6 = "inserted";
        }
        return l.C4963.m10062("workspaceId", str, "editSessionId", str2).add("locator", m19343(str3, str5)).add("targetVersion", "<copy data.targetVersion from mt_apk_read_text>").add("edits", bin.mt.json.JSON.array().add(l.C4963.m10062("mode", str4, "matchText", str10).add("writeText", str6)));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19334(java.lang.String str, java.lang.String str2, java.lang.String str3) {
        return l.C4963.m10062("workspaceId", str, "editSessionId", str2).add("locator", m19343(str3, "Lcom/example/EditTarget;"));
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19310(java.lang.String str, java.lang.String str2, java.lang.String str3) {
        return l.C4963.m10062("workspaceId", str, "editSessionId", str2).add("locator", m19344("zip_entry", str3, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)).add("patches", bin.mt.json.JSON.array().add(bin.mt.json.JSON.object().add("byteOffset", 0).add("expectedHex", com.google.android.material.timepicker.ChipTextInputComboView.TextFormatter.DEFAULT_TEXT).add("replacementHex", "01")));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19335(java.lang.String str, java.lang.String str2, java.lang.String str3, java.lang.String str4) {
        return l.C4963.m10062("workspaceId", str, "editSessionId", str2).add("edits", bin.mt.json.JSON.array().add(bin.mt.json.JSON.object().add("locator", m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, str3)).add("variant", str4).add("targetVersion", "<copy results[0].targetVersion from mt_apk_resource_read>").add("valueXml", "<string name=\"example\">text</string>")));
    }

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public static l.C6491 m19364(bin.mt.json.JSONObject jSONObject) {
        java.lang.String[] strArr = f39892;
        m19356(jSONObject, "mt_apk_session_check", strArr);
        m19357(jSONObject, strArr);
        return new l.C6491(m19286(jSONObject, "workspaceId"), m19286(jSONObject, "editSessionId"), m19327(jSONObject, "runChecks"));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C7295 m19348(bin.mt.json.JSONObject jSONObject, l.C12406 c12406) {
        m19356(jSONObject, "build", f39901);
        m19357(jSONObject, f39903);
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m192862 = m19286(jSONObject, "editSessionId");
        java.lang.String m19369 = m19369(jSONObject, "outputPath");
        return new l.C7295(m19286, m192862, !m19369.isEmpty() ? l.C17200.m26398(c12406, m19369, "outputPath", false) : m19369, m19327(jSONObject, "overwrite"), jSONObject.contains("sign") ? m19327(jSONObject, "sign") : true);
    }

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static void m19305(java.lang.String str) {
        if (str == null || str.isEmpty() || str.indexOf(0) >= 0 || str.endsWith("/")) {
            throw l.C12385.m20279("Invalid locator", "locator", str == null ? null : bin.mt.json.JSON.value(str), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("locator", m19344("zip_entry", "res/layout/activity_main.xml", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)));
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19337(l.C10082 c10082) {
        return bin.mt.json.JSON.object().add("locator", m19344("dex_class", (java.lang.String) null, c10082.f35448, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)).add("members", c10082.f35450).add("recommendedLimit", c10082.f35441).add("limitMax", 1000);
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19298(bin.mt.json.JSONObject jSONObject) {
        java.lang.String m19286 = m19286(jSONObject, "view");
        if (m19286.equals("compact") || m19286.equals("full")) {
            return m19286;
        }
        throw l.C12385.m20279("view must be compact or full.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19313(bin.mt.json.JSONObject jSONObject) {
        java.lang.String m19286 = m19286(jSONObject, "members");
        if (m19286.equals(org.bouncycastle.jcajce.provider.config.ProviderConfigurationPermission.ALL_STR) || m19286.equals("fields") || m19286.equals("methods")) {
            return m19286;
        }
        throw l.C12385.m20279("members must be all, fields or methods.", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m19331(bin.mt.json.JSONObject jSONObject) {
        int m19291 = m19291(jSONObject, "maxChars");
        m19355(m19291, 128, (int) com.tencent.mm.opensdk.modelmsg.WXMediaMessage.MINI_PROGRAM__THUMB_LENGHT, "maxChars");
        return m19291;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19338(l.C12955 c12955) {
        return bin.mt.json.JSON.object().add("targetLocator", m19299(c12955.f43983, c12955.f43981, c12955.f43976)).add("methodResolution", c12955.f43975).add("recommendedLimit", c12955.f43977).add("limitMax", 200);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19345(l.C13673 c13673) {
        java.lang.String str = c13673.f46030;
        java.lang.String str2 = c13673.f46030;
        if ("entry_text".equals(str)) {
            return m19344("zip_entry", c13673.f46029, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null);
        }
        if ("axml".equals(str2)) {
            return m19344("axml", c13673.f46029, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null);
        }
        if ("dex_class_smali".equals(str2)) {
            return m19344("dex_class", (java.lang.String) null, c13673.f46031, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null);
        }
        if ("dex_method_smali".equals(str2)) {
            return m19344("dex_method", (java.lang.String) null, c13673.f46031, c13673.f46027, (java.lang.String) null, (java.lang.String) null);
        }
        if ("dex_field_smali".equals(str2)) {
            return m19344("dex_field", (java.lang.String) null, c13673.f46031, (java.lang.String) null, c13673.f46028, (java.lang.String) null);
        }
        return m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, c13673.f46026);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19344(java.lang.String str, java.lang.String str2, java.lang.String str3, java.lang.String str4, java.lang.String str5, java.lang.String str6) {
        if (!"zip_entry".equals(str) && !"axml".equals(str)) {
            if ("dex_class".equals(str)) {
                str2 = l.C20666.m30546(str3);
            } else if ("dex_method".equals(str)) {
                str2 = m19288(str3, str4);
            } else if ("dex_field".equals(str)) {
                str2 = m19288(str3, str5);
            } else if (!"resource".equals(str)) {
                throw new java.lang.IllegalArgumentException(l.C0226.m880("Unsupported target kind: ", str));
            } else {
                str2 = str6 == null ? null : str6.toLowerCase(java.util.Locale.ROOT);
            }
        }
        if (str2 == null || str2.isEmpty()) {
            throw new java.lang.IllegalArgumentException(l.C0226.m880("Empty target for locator kind: ", str));
        }
        return l.C9523.m16457(str, ':', str2);
    }

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19287(java.lang.String str) {
        int indexOf = str == null ? -1 : str.indexOf(58);
        if (indexOf <= 0) {
            return null;
        }
        return str.substring(0, indexOf);
    }

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19370(java.lang.String str) {
        int indexOf = str == null ? -1 : str.indexOf(58);
        if (indexOf <= 0 || indexOf == str.length() - 1) {
            return null;
        }
        return str.substring(indexOf + 1);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m19311(java.lang.String str, java.lang.String str2) {
        if (str == null || str2 == null) {
            return bin.mt.json.JSON.NULL;
        }
        if ("axml".equals(str) || "zip_entry".equals(str) || "smali_method".equals(str) || "smali_class".equals(str)) {
            return bin.mt.json.JSON.value(m19343(str, str2));
        }
        return bin.mt.json.JSON.NULL;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19343(java.lang.String str, java.lang.String str2) {
        if ("axml".equals(str)) {
            return m19344("axml", str2, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null);
        }
        if ("zip_entry".equals(str)) {
            return m19344("zip_entry", str2, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null);
        }
        if ("smali_method".equals(str)) {
            return l.C0226.m880("dex_method:", str2);
        }
        if ("smali_class".equals(str)) {
            return m19344("dex_class", (java.lang.String) null, str2, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null);
        }
        throw new java.lang.IllegalArgumentException(l.C0226.m880("Unsupported edit target type: ", str));
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19299(java.lang.String str, java.lang.String str2, java.lang.String str3) {
        if ("dex_method".equals(str)) {
            return m19344(str, (java.lang.String) null, str2, str3, (java.lang.String) null, (java.lang.String) null);
        }
        if ("dex_field".equals(str)) {
            return m19344(str, (java.lang.String) null, str2, (java.lang.String) null, str3, (java.lang.String) null);
        }
        if ("dex_class".equals(str)) {
            return m19344(str, (java.lang.String) null, str2, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null);
        }
        throw new java.lang.IllegalArgumentException(l.C0226.m880("Unsupported xref target kind: ", str));
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static l.C18067 m19326(java.lang.String str, bin.mt.json.JSONValue jSONValue) {
        l.C22019 m19354 = m19354(m19319("dex_method"), bin.mt.json.JSON.value(str), "locator");
        java.lang.String str2 = m19354.f75343;
        try {
            java.lang.String str3 = m19354.f75342;
            if (!"dex_method".equals(str2)) {
                if (!"dex_field".equals(str2)) {
                    if ("dex_class".equals(str2)) {
                        return new l.C18067(str2, m19363(str3), null);
                    }
                    throw l.C12385.m20279("Unsupported locator", "locator", bin.mt.json.JSON.value(str2), bin.mt.json.JSON.array("dex_method", "dex_field", "dex_class"), m19319("dex_method"));
                }
                l.C7654 m19315 = m19315(str3, "field", true);
                return new l.C18067(str2, m19315.f26325, m19315.f26324);
            }
            l.C7654 m193152 = m19315(str3, com.alipay.sdk.m.t.e.s, true);
            return new l.C18067(str2, m193152.f26325, m193152.f26324);
        } catch (l.C12385 unused) {
            throw l.C12385.m20279("Invalid locator", "locator", jSONValue, bin.mt.json.JSON.array(), m19319(str2));
        }
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static void m19300(java.lang.String str, bin.mt.json.JSONValue jSONValue) {
        int i = 0;
        while (true) {
            java.lang.String[] strArr = f39888;
            if (i < 4) {
                if (strArr[i].equals(str)) {
                    return;
                }
                i++;
            } else {
                throw l.C12385.m20279("Invalid methodResolution", "methodResolution", jSONValue, l.C3174.m6905(java.util.Arrays.asList(strArr)), bin.mt.json.JSON.object().add("methodResolution", "dispatch"));
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m19360(l.C18067 c18067, java.lang.String str, bin.mt.json.JSONValue jSONValue) {
        if ("dex_method".equals(c18067.f61322)) {
            if ("not_applicable".equals(str)) {
                throw l.C12385.m20279("Invalid methodResolution for dex_method", "methodResolution", jSONValue, l.C3174.m6905(java.util.Arrays.asList("exact", "slot", "dispatch")), bin.mt.json.JSON.object().add("methodResolution", "dispatch"));
            }
        } else if (!"not_applicable".equals(str)) {
            throw l.C12385.m20279("Invalid methodResolution for xref target", "methodResolution", jSONValue, bin.mt.json.JSON.array("not_applicable"), bin.mt.json.JSON.object().add("methodResolution", "not_applicable"));
        }
    }

    /* renamed from: ۧ  reason: not valid java name and contains not printable characters */
    public static l.C13673 m19308(java.lang.String str) {
        return m19321(bin.mt.json.JSON.object().add("locator", str));
    }

    /* renamed from: ܺ  reason: not valid java name and contains not printable characters */
    public static l.C13673 m19321(bin.mt.json.JSONObject jSONObject) {
        l.C22019 m19354 = m19354(bin.mt.json.JSON.object().add("locator", m19344("zip_entry", "AndroidManifest.xml", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)), bin.mt.json.JSON.value(m19285(jSONObject)), "locator");
        java.lang.String str = m19354.f75343;
        java.lang.String str2 = m19354.f75342;
        if ("zip_entry".equals(str)) {
            return l.C13673.m21813(str2);
        }
        if ("axml".equals(str)) {
            return new l.C13673("axml", str2, null, null, null, null);
        }
        if ("dex_class".equals(str)) {
            return new l.C13673("dex_class_smali", null, m19363(str2), null, null, null);
        }
        if (!"dex_method".equals(str)) {
            if (!"dex_field".equals(str)) {
                if ("resource".equals(str)) {
                    return new l.C13673("resource_item", null, null, null, null, l.C7675.m14282(str2, "locator"));
                }
                throw l.C12385.m20279("Unsupported locator", "locator", bin.mt.json.JSON.value(str), bin.mt.json.JSON.array("zip_entry", "axml", "dex_class", "dex_method", "dex_field", "resource"), bin.mt.json.JSON.object().add("locator", m19344("zip_entry", "AndroidManifest.xml", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)));
            }
            l.C7654 m19315 = m19315(str2, "field", true);
            return new l.C13673("dex_field_smali", null, m19315.f26325, null, m19315.f26324, null);
        }
        l.C7654 m193152 = m19315(str2, com.alipay.sdk.m.t.e.s, true);
        return new l.C13673("dex_method_smali", null, m193152.f26325, m193152.f26324, null, null);
    }

    /* renamed from: ۠  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19302(java.lang.String str) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("locator", m19344("dex_class", (java.lang.String) null, "Lcom/example/Foo;", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null));
        l.C22019 m19354 = m19354(add, bin.mt.json.JSON.value(str), "locator");
        java.lang.String str2 = m19354.f75343;
        if (!"dex_class".equals(str2)) {
            throw l.C12385.m20279("Unsupported locator", "locator", bin.mt.json.JSON.value(str2), bin.mt.json.JSON.array("dex_class"), add);
        }
        return m19363(m19354.f75342);
    }

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19285(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get("locator");
        if (jSONValue == null || jSONValue.isNull()) {
            throw m19316("locator", jSONValue);
        }
        if (!jSONValue.isString()) {
            throw l.C12385.m20279("Invalid locator", "locator", jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        java.lang.String asString = jSONValue.asString();
        if (asString.isEmpty()) {
            throw l.C12385.m20279("Invalid locator", "locator", jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        return asString;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C22019 m19354(bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONValue jSONValue, java.lang.String str) {
        if (jSONValue == null || !jSONValue.isString()) {
            throw l.C12385.m20279(l.C0226.m880("Invalid ", str), str, jSONValue, bin.mt.json.JSON.array(), jSONObject);
        }
        java.lang.String asString = jSONValue.asString();
        int indexOf = asString.indexOf(58);
        if (indexOf <= 0 || indexOf == asString.length() - 1) {
            throw l.C12385.m20279(l.C0226.m880("Invalid ", str), str, jSONValue, bin.mt.json.JSON.array(), jSONObject);
        }
        return new l.C22019(asString.substring(0, indexOf), asString.substring(indexOf + 1));
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static int m19309(int i, bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        return (jSONValue != null && jSONValue.isString() && jSONValue.asString().isEmpty()) ? i : m19330(i, jSONObject, str);
    }

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19288(java.lang.String str, java.lang.String str2) {
        return l.C20666.m30546(str) + "->" + str2;
    }

    /* JADX WARN: Code restructure failed: missing block: B:49:0x00b1, code lost:
        if (r0 != false) goto L20;
     */
    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static l.C7654 m19315(java.lang.String r7, java.lang.String r8, boolean r9) {
        /*
            java.lang.String r0 = "->"
            int r1 = r7.indexOf(r0)
            if (r1 <= 0) goto Lcf
            int r0 = r7.lastIndexOf(r0)
            if (r1 != r0) goto Lcf
            r0 = 0
            java.lang.String r2 = r7.substring(r0, r1)
            r3 = 2
            int r1 = r1 + r3
            java.lang.String r1 = r7.substring(r1)
            java.lang.String r4 = "L"
            boolean r4 = r2.startsWith(r4)
            if (r4 == 0) goto Lca
            java.lang.String r4 = ";"
            boolean r4 = r2.endsWith(r4)
            if (r4 == 0) goto Lca
            int r4 = r2.length()
            if (r4 <= r3) goto Lca
            boolean r3 = r1.isEmpty()
            if (r3 != 0) goto Lca
            java.lang.String r3 = "method"
            boolean r3 = r3.equals(r8)
            r4 = 41
            r5 = 40
            if (r3 == 0) goto L5d
            int r0 = r1.indexOf(r5)
            int r3 = r0 + 1
            int r3 = r1.indexOf(r4, r3)
            if (r0 <= 0) goto L58
            if (r3 <= r0) goto L58
            int r0 = r1.length()
            int r0 = r0 + (-1)
            if (r3 >= r0) goto L58
            goto Lb3
        L58:
            l.۫ۘ᩻ r7 = m19352(r7, r8, r9)
            throw r7
        L5d:
            java.lang.String r3 = "field"
            boolean r3 = r3.equals(r8)
            if (r3 == 0) goto Lbe
            r3 = 58
            int r3 = r1.indexOf(r3)
            if (r3 <= 0) goto Lb9
            int r6 = r1.length()
            int r6 = r6 + (-1)
            if (r3 >= r6) goto Lb9
            int r5 = r1.indexOf(r5)
            if (r5 >= 0) goto Lb9
            int r4 = r1.indexOf(r4)
            if (r4 >= 0) goto Lb9
            int r3 = r3 + 1
            java.lang.String r3 = r1.substring(r3)
            if (r3 == 0) goto Lb1
            boolean r4 = r3.isEmpty()
            if (r4 == 0) goto L90
            goto Lb1
        L90:
            r4 = 0
        L91:
            int r5 = r3.length()
            if (r4 >= r5) goto La2
            char r5 = r3.charAt(r4)
            r6 = 91
            if (r5 != r6) goto La2
            int r4 = r4 + 1
            goto L91
        La2:
            int r5 = r3.length()
            if (r4 < r5) goto La9
            goto Lb1
        La9:
            java.lang.String r0 = r3.substring(r4)
            boolean r0 = m19294(r0)
        Lb1:
            if (r0 == 0) goto Lb9
        Lb3:
            l.۟ܰ᩻ r7 = new l.۟ܰ᩻
            r7.<init>(r2, r1)
            return r7
        Lb9:
            l.۫ۘ᩻ r7 = m19352(r7, r8, r9)
            throw r7
        Lbe:
            java.lang.IllegalArgumentException r7 = new java.lang.IllegalArgumentException
            java.lang.String r9 = "Unsupported smali reference kind: "
            java.lang.String r8 = r9.concat(r8)
            r7.<init>(r8)
            throw r7
        Lca:
            l.۫ۘ᩻ r7 = m19352(r7, r8, r9)
            throw r7
        Lcf:
            l.۫ۘ᩻ r7 = m19352(r7, r8, r9)
            throw r7
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C11603.m19315(java.lang.String, java.lang.String, boolean):l.۟ܰ᩻");
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public static boolean m19294(java.lang.String str) {
        return str.length() == 1 ? "ZBCSIJFD".indexOf(str.charAt(0)) >= 0 : str.startsWith("L") && str.endsWith(com.alipay.sdk.m.y.l.b) && str.length() > 2 && str.indexOf(91) < 0 && str.indexOf(58) < 0 && str.indexOf(40) < 0 && str.indexOf(41) < 0 && str.indexOf(59) == str.length() - 1;
    }

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19363(java.lang.String str) {
        if (!m19294(str) || str.indexOf(46) >= 0 || str.indexOf(59) != str.length() - 1) {
            throw l.C12385.m20279("Invalid locator", "locator", bin.mt.json.JSON.value(str), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("locator", m19344("dex_class", (java.lang.String) null, "Lcom/example/Foo;", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)));
        }
        return l.C20666.m30546(str);
    }

    /* renamed from: ܶ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19319(java.lang.String str) {
        if ("dex_field".equals(str)) {
            return bin.mt.json.JSON.object().add("locator", m19344("dex_field", (java.lang.String) null, "Lcom/example/Foo;", (java.lang.String) null, "fieldFlag:Z", (java.lang.String) null));
        }
        if ("dex_class".equals(str)) {
            return bin.mt.json.JSON.object().add("locator", m19344("dex_class", (java.lang.String) null, "Lcom/example/Foo;", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null));
        }
        return bin.mt.json.JSON.object().add("locator", m19344("dex_method", (java.lang.String) null, "Lcom/example/Foo;", "onCreate(Landroid/os/Bundle;)V", (java.lang.String) null, (java.lang.String) null));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m19352(java.lang.String str, java.lang.String str2, boolean z) {
        java.lang.String str3 = com.alipay.sdk.m.t.e.s.equals(str2) ? "Lcom/example/Foo;->onCreate(Landroid/os/Bundle;)V" : "Lcom/example/Foo;->fieldFlag:Z";
        if (z) {
            bin.mt.json.JSONValue value = bin.mt.json.JSON.value(str);
            bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
            bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
            return l.C12385.m20279("Invalid locator", "locator", value, array, object.add("locator", "dex_" + str2 + ':' + str3));
        }
        return l.C12385.m20279("Invalid target", "target", bin.mt.json.JSON.value(str), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("target", "Lcom/example/Foo;->bar()V"));
    }

    /* renamed from: ۖ  reason: not valid java name and contains not printable characters */
    public static l.C1189 m19284(bin.mt.json.JSONObject jSONObject) {
        java.lang.String[] strArr = f39890;
        m19356(jSONObject, "search", strArr);
        m19357(jSONObject, strArr);
        java.lang.String m19286 = m19286(jSONObject, "workspaceId");
        java.lang.String m19369 = m19369(jSONObject, "editSessionId");
        java.lang.String m193692 = m19369(jSONObject, "target");
        int i = 0;
        while (true) {
            java.lang.String[] strArr2 = f39899;
            if (i >= 11) {
                throw l.C12385.m20279("Invalid target", "target", bin.mt.json.JSON.value(m193692), l.C3174.m6905(java.util.Arrays.asList(strArr2)), m19292("overview", "AndroidManifest"));
            }
            if (strArr2[i].equals(m193692)) {
                bin.mt.json.JSONValue jSONValue = jSONObject.get("query");
                if (jSONValue == null || !jSONValue.isObject()) {
                    throw l.C12385.m20279("Expected a query object", "query", jSONValue, (bin.mt.json.JSONArray) null, m19292(m193692, "AndroidManifest"));
                }
                bin.mt.json.JSONObject asObject = jSONValue.asObject();
                java.lang.String[] strArr3 = {"pattern", "patternType", "caseSensitive", "matchMode"};
                m19356(asObject, "query", strArr3);
                m19357(asObject, strArr3);
                java.lang.String m193693 = m19369(asObject, "pattern");
                if (m193693.isEmpty()) {
                    throw l.C12385.m20279("Invalid query pattern", "query.pattern", bin.mt.json.JSON.value(m193693), (bin.mt.json.JSONArray) null, m19292(m193692, "AndroidManifest"));
                }
                java.lang.String m193694 = m19369(asObject, "patternType");
                boolean m19327 = m19327(asObject, "caseSensitive");
                java.lang.String m193695 = m19369(asObject, "matchMode");
                java.lang.String m193696 = m19369(jSONObject, "prefix");
                boolean m193272 = m19327(jSONObject, "includeMatchOffsets");
                int m19291 = m19291(jSONObject, "limit");
                bin.mt.json.JSONObject m19292 = m19292(m193692, m193693);
                if (m19291 < 1 || m19291 > 200) {
                    throw l.C12385.m20278("limit", bin.mt.json.JSON.value(m19291), 1, 200, m19292);
                }
                int m192912 = m19291(jSONObject, "snippetMaxChars");
                bin.mt.json.JSONObject m192922 = m19292(m193692, m193693);
                if (m192912 < 0 || m192912 > 1000) {
                    throw l.C12385.m20278("snippetMaxChars", bin.mt.json.JSON.value(m192912), 0, 1000, m192922);
                }
                if (!"overview".equals(m193692) || m193696.isEmpty()) {
                    java.lang.String str = "query.matchMode";
                    if ("smali".equals(m193692) && "exact".equals(m193695)) {
                        throw l.C12385.m20279("query.matchMode=exact is invalid for target=smali", "query.matchMode", bin.mt.json.JSON.value(m193695), bin.mt.json.JSON.array("contains"), m19292("smali", "onCreate"));
                    }
                    if ("resource_table_names".equals(m193692) || "resource_table_values".equals(m193692) || "resource_table_file_paths".equals(m193692)) {
                        m19282(m193696);
                    } else if (m19317(m193692) && !m193696.isEmpty()) {
                        m19365(m19292(m193692, "Outer").put("prefix", "com.example."), m193696);
                    }
                    try {
                        return new l.C1189(m19286, m19369, m193692, m193693, m193696, m193272, m19291, m192912, l.C14265.m22527(m193693, m193694, m193695, m19327));
                    } catch (l.C12385 e) {
                        if (e.f42063) {
                            bin.mt.json.JSONObject jSONObject2 = e.f42057;
                            java.lang.String string = jSONObject2.getString("argument", null);
                            if ("query".equals(string) || "queryType".equals(string) || "matchMode".equals(string)) {
                                java.lang.String str2 = "query".equals(string) ? "AndroidManifest" : m193693;
                                string.getClass();
                                if (string.equals("queryType")) {
                                    str = "query.patternType";
                                } else if (string.equals("query")) {
                                    str = "query.pattern";
                                }
                                throw l.C12385.m20279(e.getMessage().replace("queryType", "query.patternType"), str, e.f42060, jSONObject2.getJSONArray("allowedValues"), m19292(m193692, str2));
                            }
                            throw e;
                        }
                        throw e;
                    }
                }
                throw l.C12385.m20279("prefix must be empty for target=overview", "prefix", bin.mt.json.JSON.value(m193696), bin.mt.json.JSON.array(""), m19292("overview", "AndroidManifest"));
            }
            i++;
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static boolean m19317(java.lang.String str) {
        return "dex_names".equals(str) || "dex_strings".equals(str) || "dex_string_members".equals(str) || "smali".equals(str);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.util.ArrayList m19347(java.lang.String... strArr) {
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        for (java.lang.String str : strArr) {
            array.add(str);
        }
        return m19346(array, false, false, false);
    }

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19282(java.lang.String str) {
        if (str.isEmpty()) {
            return null;
        }
        if (str.startsWith("/") || str.contains("//")) {
            throw m19350(str);
        }
        int indexOf = str.indexOf(47);
        if (indexOf >= 0) {
            if (indexOf == 0 || indexOf != str.lastIndexOf(47)) {
                throw m19350(str);
            }
            if (str.substring(0, indexOf).isEmpty()) {
                throw m19350(str);
            }
        }
        return str;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m19350(java.lang.String str) {
        return l.C12385.m20279("Invalid prefix", "prefix", bin.mt.json.JSON.value(str), bin.mt.json.JSON.array("", "0x7f", "string", "string/app_", "app_"), m19292("resource_table_names", "app_name").put("prefix", "string/"));
    }

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public static l.C10800 m19365(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        if (str == null) {
            return l.C10800.f37576;
        }
        if (str.contains(com.alipay.sdk.m.y.l.b)) {
            if (!str.startsWith("L") || !str.endsWith(com.alipay.sdk.m.y.l.b) || str.indexOf(59) != str.length() - 1 || str.length() <= 2 || l.C13870.m22004(2, str) == '/') {
                throw l.C12385.m20279("Invalid prefix", "prefix", bin.mt.json.JSON.value(str), (bin.mt.json.JSONArray) null, jSONObject);
            }
            return new l.C10800("descriptorExact", str);
        }
        java.lang.String replace = str.replace('.', '/');
        if (replace.isEmpty()) {
            throw l.C12385.m20279("Invalid prefix", "prefix", bin.mt.json.JSON.value(str), (bin.mt.json.JSONArray) null, jSONObject);
        }
        return new l.C10800("nameOrDescriptorPrefix", replace);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.util.ArrayList m19346(bin.mt.json.JSONArray jSONArray, boolean z, boolean z2, boolean z3) {
        java.util.Iterator it;
        java.util.LinkedHashSet linkedHashSet = new java.util.LinkedHashSet();
        java.lang.String[] strArr = f39895;
        java.lang.String str = f39898;
        if (jSONArray == null || jSONArray.isNull()) {
            linkedHashSet.add("axml");
            if (z3) {
                linkedHashSet.add("resource_table_id");
                linkedHashSet.add("resource_table_name");
                linkedHashSet.add("resource_table_value");
            }
            if (z) {
                linkedHashSet.add("dex_class");
                linkedHashSet.add("dex_field");
                linkedHashSet.add("dex_method");
            }
            if (z2) {
                linkedHashSet.add("dex_string");
            }
        } else if (!jSONArray.isArray()) {
            throw l.C12385.m20279(l.C0226.m880("Invalid scopes. ", str), "scopes", jSONArray, l.C3174.m6905(java.util.Arrays.asList(strArr)), m19333());
        } else {
            java.util.Iterator it2 = jSONArray.asArray().iterator();
            while (it2.hasNext()) {
                bin.mt.json.JSONValue jSONValue = (bin.mt.json.JSONValue) it2.next();
                if (!jSONValue.isString()) {
                    throw l.C12385.m20279(l.C0226.m880("Invalid scopes. ", str), "scopes", jSONValue, l.C3174.m6905(java.util.Arrays.asList(strArr)), m19333());
                }
                java.lang.String asString = jSONValue.asString();
                if ("axml".equals(asString) || "resource_table_id".equals(asString) || "resource_table_name".equals(asString) || "resource_table_value".equals(asString)) {
                    it = it2;
                } else {
                    it = it2;
                    if (!"resource_table_file_path".equals(asString) && !"dex_class".equals(asString) && !"dex_field".equals(asString) && !"dex_method".equals(asString) && !"dex_string".equals(asString) && !"smali".equals(asString) && !"native_symbol".equals(asString) && !"native_string".equals(asString)) {
                        throw l.C12385.m20279(l.C24094.m34343("Invalid scope: ", asString, ". ", str), "scopes", bin.mt.json.JSON.value(asString), l.C3174.m6905(java.util.Arrays.asList(strArr)), m19333());
                    }
                }
                linkedHashSet.add(asString);
                it2 = it;
            }
        }
        java.util.ArrayList arrayList = new java.util.ArrayList();
        for (int i = 0; i < 12; i++) {
            java.lang.String str2 = strArr[i];
            if (linkedHashSet.contains(str2)) {
                arrayList.add(str2);
            }
        }
        if (arrayList.isEmpty()) {
            throw l.C12385.m20279(l.C0226.m880("Invalid scopes. ", str), "scopes", jSONArray, l.C3174.m6905(java.util.Arrays.asList(strArr)), m19333());
        }
        return arrayList;
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static boolean m19328(java.lang.String str) {
        return "resource_table_id".equals(str) || "resource_table_name".equals(str) || "resource_table_value".equals(str) || "resource_table_file_path".equals(str);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m19356(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String... strArr) {
        java.util.List asList = java.util.Arrays.asList(strArr);
        for (java.lang.String str2 : jSONObject.names()) {
            if (!asList.contains(str2)) {
                throw l.C12385.m20279(l.C8305.m15136("Invalid ", str, " argument"), str2, jSONObject.get(str2), l.C3174.m6905(asList), bin.mt.json.JSON.object());
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m19357(bin.mt.json.JSONObject jSONObject, java.lang.String... strArr) {
        java.util.ArrayList arrayList = new java.util.ArrayList();
        for (java.lang.String str : strArr) {
            if (!jSONObject.contains(str)) {
                arrayList.add(str);
            }
        }
        if (arrayList.isEmpty()) {
            return;
        }
        if (arrayList.size() == 1) {
            throw m19367((java.lang.String) arrayList.get(0));
        }
        java.lang.StringBuilder sb = new java.lang.StringBuilder("Missing parameters: ");
        for (int i = 0; i < arrayList.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append((java.lang.String) arrayList.get(i));
        }
        throw l.C12385.m20279(sb.toString(), "parameters", (bin.mt.json.JSONValue) null, l.C3174.m6905(arrayList), bin.mt.json.JSON.object());
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19292(java.lang.String str, java.lang.String str2) {
        return l.C4963.m10062("workspaceId", "ab12cd34", "editSessionId", "").add("target", str).add("query", l.C4963.m10062("pattern", str2, "patternType", "literal").add("caseSensitive", false).add("matchMode", "contains")).add("prefix", "").add("includeMatchOffsets", false).add("limit", 50).add("snippetMaxChars", 240);
    }

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19286(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || jSONValue.isNull()) {
            throw m19316(str, jSONValue);
        }
        java.lang.String m19314 = m19314(jSONObject, str);
        if (m19314.isEmpty()) {
            throw l.C12385.m20279("Invalid ".concat(str), str, bin.mt.json.JSON.value(m19314), (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        return m19314;
    }

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19369(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || jSONValue.isNull()) {
            throw m19316(str, jSONValue);
        }
        if (!jSONValue.isString()) {
            throw l.C12385.m20279("Invalid ".concat(str), str, jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        return jSONValue.asString();
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONArray m19295(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || jSONValue.isNull()) {
            throw m19316(str, jSONValue);
        }
        if (!jSONValue.isArray()) {
            throw l.C12385.m20279("Invalid ".concat(str), str, jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        return jSONValue.asArray();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONArray m19332(bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONObject jSONObject2, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || jSONValue.isNull()) {
            throw l.C12385.m20279("Missing ".concat(str), str, jSONValue, (bin.mt.json.JSONArray) null, jSONObject2);
        }
        if (!jSONValue.isArray()) {
            throw l.C12385.m20279("Invalid ".concat(str), str, jSONValue, (bin.mt.json.JSONArray) null, jSONObject2);
        }
        return jSONValue.asArray();
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19314(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || jSONValue.isNull()) {
            return null;
        }
        if (!jSONValue.isString()) {
            throw l.C12385.m20279("Invalid ".concat(str), str, jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        return jSONValue.asString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m19330(int i, bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || jSONValue.isNull()) {
            return i;
        }
        if (!jSONValue.isNumber()) {
            throw m19351(str, jSONValue);
        }
        try {
            return l.C3174.m6903(jSONValue);
        } catch (java.lang.ArithmeticException | java.lang.NumberFormatException unused) {
            throw m19351(str, jSONValue);
        }
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public static int m19291(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null) {
            throw m19367(str);
        }
        if (jSONValue.isNull()) {
            throw m19351(str, jSONValue);
        }
        return m19330(0, jSONObject, str);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m19361(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || jSONValue.isNull()) {
            return false;
        }
        if (!jSONValue.isBoolean()) {
            throw l.C12385.m20279("Invalid ".concat(str), str, jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        return jSONValue.asBoolean();
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static boolean m19327(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null) {
            throw m19367(str);
        }
        if (jSONValue.isNull()) {
            throw l.C12385.m20279("Invalid ".concat(str), str, jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        return m19361(jSONObject, str);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m19355(int i, int i2, int i3, java.lang.String str) {
        if (i < i2 || i > i3) {
            throw l.C12385.m20278(str, bin.mt.json.JSON.value(i), i2, i3, bin.mt.json.JSON.object());
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m19351(java.lang.String str, bin.mt.json.JSONValue jSONValue) {
        return l.C12385.m20279(l.C8305.m15136("Invalid ", str, ": expected a 32-bit integer JSON number"), str, jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public static l.C12385 m19367(java.lang.String str) {
        return l.C12385.m20279(l.C0226.m880("Missing ", str), str, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m19316(java.lang.String str, bin.mt.json.JSONValue jSONValue) {
        return l.C12385.m20279("Missing ".concat(str), str, jSONValue, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
    }

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public static l.C12385 m19366(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        return l.C12385.m20279(l.C0226.m880("Missing ", str), str, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, jSONObject);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m19333() {
        return bin.mt.json.JSON.object().add("scopes", bin.mt.json.JSON.array("dex_string", "smali"));
    }
}
