package l;
/* compiled from: Y75Z */
/* renamed from: l.᩺۫᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C23413 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f80692;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f80693;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f80694;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_session_check";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Check an APK edit session without producing or signing an APK. runChecks=false reports pending work and recorded failures. runChecks=true runs pre-build content checks: prepare edited content, check changed entry readability, and merge Dex. It does not validate output paths, signing configuration, final APK packaging, or installability. Inspect checkStatus and failures; passed applies only to these content checks.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "APK Edit Session Check";
    }

    public C23413(l.C8731 c8731) {
        this.f80692 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۜ */
    public final void mo9707() {
        l.C24088.m34340();
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f80694;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Non-empty edit session id returned by mt_apk_session_create.\"\n  },\n  \"runChecks\": {\n    \"type\": \"boolean\",\n    \"description\": \"Pass false for current edit session status only. Pass true to run the pre-build content checks described above without producing or signing an APK.\"\n  }\n}\n");
        this.f80694 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONObject add = l.C3075.m6669(jSONObject, "editSessionId", l.C3075.m6669(jSONObject, "workspaceId", object, "workspaceId"), "editSessionId").add("runChecks", jSONObject.getBoolean("runChecks", false)).add("overlaySaved", jSONObject.getBoolean("overlaySaved", false)).add("failures", l.C4806.m9750(jSONObject.getJSONArray("failures")));
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = c12385.f42059.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            java.lang.String string = asObject.getString("tool", null);
            if ("mt_apk_workspace_open".equals(string) || "mt_apk_read_text".equals(string) || "mt_apk_read_bytes".equals(string) || "mt_apk_list_entries".equals(string) || "mt_apk_dex_list_classes".equals(string) || "mt_apk_resource_list".equals(string) || "mt_apk_dex_read_class_outline".equals(string)) {
                array.add(new bin.mt.json.JSONObject(asObject));
            }
        }
        return l.C2329.m5279(c12385, add, array);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f80693;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_session_check. data returns edit session status and optional pre-build content checks without producing an APK.", l.C23286.m33523(bin.mt.json.JSON.object().add("pendingCheckCount", l.C23286.m33517("integer", "Number of edited Smali or AXML targets still awaiting validation.")).add("failures", l.C2329.m5275()).add("checkStatus", l.C23286.m33529("not_run means status only; passed means session content checks passed, not final packaging, signing or installability. Failed checks return an error envelope.", "not_run", "passed")).add("changedDexEntries", l.C23286.m33519("Dex entries rewritten or created during dex merge.")).add("changedClassCount", l.C23286.m33517("integer", "Modified or deleted class count included in the check.")).add("deletedClassCount", l.C23286.m33517("integer", "Deleted class count included in the check.")).add("addedZipEntries", l.C23286.m33519("New AXML or ordinary ZIP entries added by the edit session.")).add("changedZipEntries", l.C23286.m33519("Existing AXML or ordinary ZIP entries replaced by the edit session; resource patches appear here as resources.arsc.")).add("deletedZipEntries", l.C23286.m33519("Existing AXML or ordinary ZIP entries deleted by the edit session.")), "Successful mt_apk_session_check data."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33520("string", "Workspace id, or null.")).add("editSessionId", l.C23286.m33520("string", "Edit session id, or null.")).add("runChecks", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this request was accepted for pre-build content checks. Parameter parsing failures always return false.")).add("overlaySaved", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Only interpret for SMALI_COMPILE_FAILED_IN_SESSION or EDIT_TEXT_PREPARE_FAILED_IN_SESSION; true means the failing text was already saved in the edit session.")).add("failures", l.C2329.m5275()), "mt_apk_session_check diagnostics.")), l.C23286.m33528("mt_apk_session_check success emits no follow-up actions; errors may return retry or workspace verification actions.", l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry"), l.C23286.m33524(l.C3937.m8466(), "mt_apk_read_text", "retry"), l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "retry"), l.C23286.m33524(l.C3937.m8469(), "mt_apk_list_entries", "verify_workspace"), l.C23286.m33524(l.C3937.m8471(), "mt_apk_dex_list_classes", "verify_workspace"), l.C23286.m33524(l.C3937.m8473(), "mt_apk_resource_list", "verify_workspace"), l.C23286.m33524(l.C3937.m8484(), "mt_apk_dex_read_class_outline", "verify_workspace")));
        this.f80693 = m33526;
        return m33526;
    }

    /* JADX WARN: Finally extract failed */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        try {
            l.C24088.m34340();
            try {
                l.C6491 m19364 = l.C11603.m19364(jSONObject);
                try {
                    l.C8731 c8731 = this.f80692;
                    c8731.getClass();
                    int i = l.C16904.f57784;
                    return new l.C1611(l.C2329.m5277((l.C7928) c8731.m15553(new l.C9783(c8731, m19364))));
                } catch (l.C12385 e) {
                    m33725(e, m19364);
                    throw e;
                }
            } catch (l.C12385 e2) {
                bin.mt.json.JSONObject jSONObject2 = e2.f42057;
                bin.mt.json.JSONValue jSONValue = jSONObject.get("workspaceId");
                if (jSONValue == null || !jSONValue.isString()) {
                    jSONValue = bin.mt.json.JSON.NULL;
                }
                bin.mt.json.JSONObject put = jSONObject2.put("workspaceId", jSONValue);
                bin.mt.json.JSONValue jSONValue2 = jSONObject.get("editSessionId");
                if (jSONValue2 == null || !jSONValue2.isString()) {
                    jSONValue2 = bin.mt.json.JSON.NULL;
                }
                put.put("editSessionId", jSONValue2).put("runChecks", false).put("overlaySaved", false).put("failures", bin.mt.json.JSON.array());
                throw e2;
            }
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m33725(l.C12385 c12385, l.C6491 c6491) {
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONValue value = bin.mt.json.JSON.value(c6491.f22631);
        if (!jSONObject.contains("workspaceId")) {
            jSONObject.put("workspaceId", value);
        }
        bin.mt.json.JSONValue value2 = bin.mt.json.JSON.value(c6491.f22633);
        if (!jSONObject.contains("editSessionId")) {
            jSONObject.put("editSessionId", value2);
        }
        bin.mt.json.JSONValue value3 = bin.mt.json.JSON.value(c6491.f22632);
        if (!jSONObject.contains("runChecks")) {
            jSONObject.put("runChecks", value3);
        }
        bin.mt.json.JSONValue value4 = bin.mt.json.JSON.value(false);
        if (!jSONObject.contains("overlaySaved")) {
            jSONObject.put("overlaySaved", value4);
        }
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        if (jSONObject.contains("failures")) {
            return;
        }
        jSONObject.put("failures", array);
    }
}
