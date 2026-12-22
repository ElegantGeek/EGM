package l;
/* compiled from: CIV3 */
/* renamed from: l.᩹۫᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C22695 extends l.AbstractC18849 {
    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_list_installed_apps";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Find apps installed for the current Android user that MT can see. To find APK files in Home instead, use mt_apk_list_available_apks. Pass a returned data.items[].path to mt_apk_workspace_open before inspecting APK contents; split apps open only their base APK. Installation or removal can change later pages; start a new query for a fresh full listing. Follow nextActions to continue.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "List Installed Apps";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONObject m13100 = l.C6935.m13100(jSONObject);
        for (java.lang.String str : m13100.names()) {
            if (!str.equals("query") && !str.equals("appType") && !str.equals("limit")) {
                throw m32800(str, m13100.get(str));
            }
        }
        java.lang.String m32799 = m32799(m13100, "query");
        java.lang.String m327992 = m32799(m13100, "appType");
        if (m32799.length() > 512) {
            throw m32800("query", bin.mt.json.JSON.value(m32799));
        }
        if (m327992.equals(org.bouncycastle.jcajce.provider.config.ProviderConfigurationPermission.ALL_STR) || m327992.equals("user") || m327992.equals("system")) {
            bin.mt.json.JSONValue jSONValue = m13100.get("limit");
            if (jSONValue != null) {
                try {
                    if (jSONValue.isNumber()) {
                        int m6903 = l.C3174.m6903(jSONValue);
                        if (m6903 >= 1 && m6903 <= 200) {
                            l.C13314 m13104 = l.C6935.m13104(jSONObject, "installed_apps", "installed_apps", "", null);
                            if (m13104 != null) {
                                l.C6935.m13105(bin.mt.json.JSON.object().add("query", m32799).add("appType", m327992), m13104);
                            }
                            l.C17622 m7015 = l.C3258.m7015(m6903, m32799, m327992, m13104 != null ? m32799(m13104.f44941, "afterPackage") : "");
                            java.lang.String m17783 = m7015.f59968 ? l.C10441.m17783("installed_apps", "installed_apps", "", 0, l.C4963.m10062("query", m32799, "appType", m327992).add("recommendedLimit", m6903).add("limitMax", 200), bin.mt.json.JSON.object().add("afterPackage", m7015.f59965)) : null;
                            bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
                            bin.mt.json.JSONArray array2 = bin.mt.json.JSON.array();
                            if (m17783 != null) {
                                array.add(l.C14647.m23066("mt_apk_list_installed_apps", "continue", "Continue installed apps", l.C6935.m13101(m6903, m17783)));
                            }
                            if (m7015.f59964) {
                                array2.add(bin.mt.json.JSON.object().add("code", "installed_apps_permission_denied").add("count", 1));
                            }
                            if (m7015.f59967 > 0) {
                                array2.add(bin.mt.json.JSON.object().add("code", "metadata_unavailable").add("count", m7015.f59967));
                            }
                            l.C1611 c1611 = new l.C1611(l.C2329.m5276(bin.mt.json.JSON.object().add("items", m7015.f59966).add("warnings", array2).add("pagination", bin.mt.json.JSON.object().add("hasMore", m7015.f59968)), array));
                            l.C6935.m13106(c1611, "mt_apk_list_installed_apps", jSONObject);
                            return c1611;
                        }
                    }
                } catch (java.lang.ArithmeticException | java.lang.NumberFormatException unused) {
                }
            }
            throw m32800("limit", jSONValue);
        }
        throw m32800("appType", bin.mt.json.JSON.value(m327992));
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        return l.C6935.m13102(l.C3248.m6998("{\"query\":{\"type\":\"string\",\"description\":\"One literal substring matched case-insensitively against the app name OR package name. Empty string disables filtering. Maximum 512 UTF-16 units.\"},\n \"appType\":{\"type\":\"string\",\"enum\":[\"all\",\"user\",\"system\"],\"description\":\"all: all visible installed apps, including disabled apps and apps without launcher icons; user: non-system apps; system: system apps and updated system apps. Use all unless a specific type is requested.\"},\n \"limit\":{\"type\":\"integer\",\"description\":\"Number of apps on this page, 1..200; recommended 50.\"}}\n"));
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        return l.C23286.m33526("Result for mt_apk_list_installed_apps. Use nextActions for continuation.", l.C23286.m33523(bin.mt.json.JSON.object().add("items", bin.mt.json.JSON.object().add("type", "array").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add("appLabel", l.C23286.m33520("string", "App name in the current language.")).add("packageName", l.C23286.m33517("string", "Installed package name.")).add("versionName", l.C23286.m33520("string", "Display version.")).add("versionCode", l.C23286.m33517("string", "Full version code as a decimal string, preserving 64-bit precision.")).add("systemApp", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "True for system apps and updated system apps; false for user apps.")).add("enabled", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the app is enabled.")).add("minSdk", l.C23286.m33520("integer", "Minimum Android API level.")).add("targetSdk", l.C23286.m33520("integer", "Target Android API level.")).add("size", l.C23286.m33520("integer", "Total base and split APK bytes, excluding data and cache.")).add("baseApkSize", l.C23286.m33520("integer", "Base APK bytes.")).add("splitCount", l.C23286.m33517("integer", "Additional APK count, excluding base.")), "string", "Copy to mt_apk_workspace_open.path; resolves the currently installed base APK.", com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, "Metadata for one visible installed app. Unavailable fields are null."))).add("warnings", bin.mt.json.JSON.object().add("type", "array").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add("code", l.C23286.m33517("string", "installed_apps_permission_denied: apps may be hidden by permissions. metadata_unavailable: candidate apps have unreadable metadata and may be omitted when their names cannot be matched.")), "integer", "For metadata_unavailable, the number of affected candidates encountered on this page, including omitted candidates. For installed_apps_permission_denied, 1 marks a restriction, not the number of hidden apps.", "count", "A restriction or metadata failure encountered while producing this page.")).add("description", "With warnings, even an empty last page does not prove an app is absent. Resolve permission restrictions or retry the query before concluding it is not installed.")).add("pagination", l.C6935.m13103(false)), "Installed app page."), l.C23286.m33518(l.C4806.m9751()), l.C23286.m33528("Next-page action; copy its complete arguments.", l.C23286.m33524(mo611(), "mt_apk_list_installed_apps", "continue")));
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5278(c12385);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m32799(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || !jSONValue.isString()) {
            throw m32800(str, jSONValue);
        }
        return jSONValue.asString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m32800(java.lang.String str, bin.mt.json.JSONValue jSONValue) {
        return l.C12385.m20279("Invalid installed app query argument", str, jSONValue, bin.mt.json.JSON.array(), l.C4963.m10062("query", "", "appType", org.bouncycastle.jcajce.provider.config.ProviderConfigurationPermission.ALL_STR).add("limit", 50));
    }
}
