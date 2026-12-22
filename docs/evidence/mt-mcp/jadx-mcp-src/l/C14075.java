package l;
/* compiled from: C6YK */
/* renamed from: l.ܰ۫᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C14075 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f47063;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f47064;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f47065;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_delete";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Delete one existing APK target after checking targetVersion. Accepts ordinary zip_entry, axml, dex_class and dex_method locators in an edit session. Deleting whole DEX entries, resources.arsc or directories is unsupported. The source APK is unchanged; build applies the deletion.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return l.C16085.m24756("readOnlyHint", "destructiveHint", false, true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Delete APK Target";
    }

    public C14075(l.C8731 c8731) {
        this.f47063 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONObject m6669 = l.C3075.m6669(jSONObject, "editSessionId", l.C3075.m6669(jSONObject, "workspaceId", object, "workspaceId"), "editSessionId");
        bin.mt.json.JSONValue jSONValue = jSONObject.get("locator");
        if (jSONValue == null || !jSONValue.isString()) {
            jSONValue = bin.mt.json.JSON.NULL;
        }
        bin.mt.json.JSONObject add = m6669.add("locator", jSONValue);
        bin.mt.json.JSONArray jSONArray = c12385.f42059;
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = jSONArray.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            java.lang.String string = asObject.getString("tool", null);
            if ("mt_apk_list_entries".equals(string) || "mt_apk_dex_list_classes".equals(string) || "mt_apk_resource_list".equals(string) || "mt_apk_dex_read_class_outline".equals(string) || "mt_apk_workspace_open".equals(string)) {
                array.add(new bin.mt.json.JSONObject(asObject));
            }
        }
        return l.C2329.m5279(c12385, add, array);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f47065;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Non-empty edit session id returned by mt_apk_session_create. The base workspace cannot be modified.\"\n  },\n  \"targetVersion\": {\n    \"type\": \"string\",\n    \"description\": \"Copy the current opaque targetVersion from mt_apk_stat or a read tool.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"Exact dex_class:, dex_method:, axml:, or zip_entry: locator to delete. Use mt_apk_stat to obtain a version without reading content. zip_entry: may identify text, binary, oversized, or AXML content, but not resources.arsc, a standard classes*.dex entry, or a ZIP directory entry.\"\n  }\n}\n");
        this.f47065 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f47064;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_delete. Successful data identifies the one deleted locator. Errors may suggest listing classes, reading a class outline, or reopening a corrupt workspace.", l.C23286.m33523(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Normalized deleted locator.")).add("warnings", l.C23286.m33519("Deletion warnings; empty when none.")), "Deleted target."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33520("string", "Workspace id, or null for an argument error.")).add("editSessionId", l.C23286.m33520("string", "Edit session id, or null for an argument error.")).add("locator", l.C23286.m33520("string", "Rejected normalized locator, or null when it could not be parsed.")), "mt_apk_delete diagnostics.")), l.C23286.m33528("Successful deletion returns no next action. Missing class or method errors may suggest the matching session list or outline, and a corrupt workspace may suggest mt_apk_workspace_open.", l.C23286.m33524(l.C3937.m8471(), "mt_apk_dex_list_classes", "verify_workspace"), l.C23286.m33524(l.C3937.m8484(), "mt_apk_dex_read_class_outline", "verify_workspace"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        this.f47064 = m33526;
        return m33526;
    }

    /* JADX WARN: Finally extract failed */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        try {
            l.C12237 m19371 = l.C11603.m19371(jSONObject);
            try {
                int i = l.C16904.f57784;
                return new l.C1611(l.C3821.m8249((l.C23011) this.f47063.m15551(m19371.f41675, new l.C3513(m19371, jSONObject))));
            } catch (l.C12385 e) {
                e.f42057.put("workspaceId", m19371.f41675).put("editSessionId", m19371.f41676).put("locator", l.C11603.m19343(m19371.f41673, m19371.f41674));
                throw e;
            }
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }
}
