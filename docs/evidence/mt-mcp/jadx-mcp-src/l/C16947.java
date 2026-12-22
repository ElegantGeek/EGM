package l;
/* compiled from: W760 */
/* renamed from: l.ܽ۫᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C16947 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f57888;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C18341 f57889 = new l.C18341();

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f57890;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_list_available_apks";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "List APK targets that mt_apk_workspace_open can open. Use prefix=\"\" for no filter; when the current APK is available, the first page may start with mt://current-apk. Other items recursively include APK files in the current Home folder and its subdirectories, and return paths relative to Home. Pass data.items[].path directly as mt_apk_workspace_open.path, choose mt_apk_workspace_open.temporary for the intended lifetime, pass limit=50 unless you need a different page size, and use the same tool for later pages.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "List Available APKs";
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
        l.C13314 m13104 = l.C6935.m13104(jSONObject, "available_apks", "available_apks", "", null);
        try {
            l.C11202 m25990 = m25990(m13100);
            java.lang.String str = m25990.f38862;
            int i = l.C16904.f57784;
            if (m13104 != null) {
                l.C6935.m13105(bin.mt.json.JSON.object().add("prefix", str), m13104);
            }
            l.C1611 c1611 = new l.C1611(l.C4020.m8589(this.f57889.m27857(str, m25990.f38863, m13104 == null ? 0 : m13104.f44941.getInt("offset", -1), m13104 == null)));
            l.C6935.m13106(c1611, "mt_apk_list_available_apks", jSONObject);
            return c1611;
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f57890;
        if (jSONObject == null) {
            jSONObject = l.C3248.m6998("{\n  \"prefix\": {\n    \"type\": \"string\",\n    \"description\": \"Home-relative path prefix filter for APK paths returned by this tool. Pass \\\"\\\" for no filter and to include mt://current-apk when available. Prefixes may name subdirectories such as release/.\"\n  },\n  \"limit\": {\n    \"type\": \"integer\",\n    \"description\": \"Page size. Recommended value is 50; maximum 200.\"\n  }\n}\n");
            this.f57890 = jSONObject;
        }
        return l.C6935.m13102(jSONObject);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f57888;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_list_available_apks. data.items[] contains APK targets that can be opened by mt_apk_workspace_open; pass items[i].path to mt_apk_workspace_open.path and choose mt_apk_workspace_open.temporary for the intended lifetime; nextActions carries continuation calls.", l.C23286.m33523(bin.mt.json.JSON.object().add("items", l.C4963.m10062("type", "array", "description", "APK targets that can be opened by mt_apk_workspace_open.").add("items", l.C13213.m21354(bin.mt.json.JSON.object().add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, l.C23286.m33517("string", "Path target to pass directly to mt_apk_workspace_open.path; may be mt://current-apk for the current APK or a relative APK path. Also set mt_apk_workspace_open.temporary when opening it.")).add("size", l.C23286.m33517("integer", "File size in bytes.")).add("lastModified", l.C23286.m33517("integer", "File modification time as epoch milliseconds.")).add("appLabel", l.C23286.m33520("string", "Resolved or raw application label when available.")).add("packageName", l.C23286.m33520("string", "Manifest package name when available.")).add("versionName", l.C23286.m33520("string", "Manifest versionName when available.")).add("versionCode", l.C23286.m33520("integer", "Manifest versionCode when available.")).add("manifestAvailable", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether AndroidManifest.xml was parsed successfully.")), "string", "Manifest parse error, or null.", "manifestError", "Available APK target."))).add("pagination", l.C23286.m33516(l.C6935.m13103(true))), "Successful mt_apk_list_available_apks data."), l.C23286.m33518(l.C4806.m9751()), l.C23286.m33528("Executable continue actions; copy arguments directly.", l.C23286.m33524(new l.C16947().mo611(), "mt_apk_list_available_apks", "continue")));
        this.f57888 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5278(c12385);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static l.C11202 m25990(bin.mt.json.JSONObject jSONObject) {
        for (java.lang.String str : jSONObject.names()) {
            if (!"prefix".equals(str) && !"limit".equals(str)) {
                throw l.C12385.m20279("Invalid list_available_apks argument", str, jSONObject.get(str), bin.mt.json.JSON.array("prefix", "limit"), bin.mt.json.JSON.object().add("prefix", "").add("limit", 50));
            }
        }
        bin.mt.json.JSONValue jSONValue = jSONObject.get("prefix");
        if (jSONValue == null || jSONValue.isNull()) {
            throw l.C12385.m20279("Missing parameter: prefix", "prefix", jSONValue, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("prefix", ""));
        }
        if (!jSONValue.isString()) {
            throw l.C12385.m20279("Invalid prefix", "prefix", jSONValue, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("prefix", ""));
        }
        java.lang.String asString = jSONValue.asString();
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("limit");
        if (jSONValue2 == null || jSONValue2.isNull()) {
            throw l.C12385.m20279("Missing parameter: limit", "limit", jSONValue2, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("limit", 50));
        }
        if (!jSONValue2.isNumber()) {
            throw l.C12385.m20279("Invalid limit", "limit", jSONValue2, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("limit", 50));
        }
        try {
            int m6903 = l.C3174.m6903(jSONValue2);
            if (m6903 >= 1 && m6903 <= 200) {
                return new l.C11202(asString, m6903);
            }
            throw l.C12385.m20278("limit", bin.mt.json.JSON.value(m6903), 1L, 200L, bin.mt.json.JSON.object().add("limit", 50));
        } catch (java.lang.ArithmeticException | java.lang.NumberFormatException unused) {
            throw l.C12385.m20279("Invalid limit", "limit", jSONValue2, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("limit", 50));
        }
    }
}
