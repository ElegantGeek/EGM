package l;
/* compiled from: W76J */
/* renamed from: l.ۖ۫᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C2583 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f9014;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f9015;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f9016;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_workspace_delete";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Delete an APK workspace and all associated state, including edit sessions. Delete temporary workspaces opened with mt_apk_workspace_open temporary=true after they are no longer needed. Keep ordinary non-temporary workspaces because they are intended for reuse and later analysis; delete one only when the user explicitly asks or clearly confirms it is no longer needed.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Delete APK Workspace";
    }

    public C2583(l.C8731 c8731) {
        this.f9014 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f9016;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open. Delete temporary=true workspaces after they are no longer needed. Keep ordinary non-temporary workspaces because they are reusable; delete an ordinary workspace only when the user explicitly asks or clearly confirms it is no longer needed. This deletes the workspace and associated state, including edit sessions.\"\n  }\n}\n");
        this.f9016 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f9015;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_workspace_delete. Success confirms deletion of the workspace and all state under it. data is empty; nextActions is always empty.", l.C23286.m33523(bin.mt.json.JSON.object(), "Successful mt_apk_workspace_delete data."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33520("string", "Requested workspace id after argument parsing, or null when the argument was missing or not a string.")).add("temporary", l.C23286.m33520(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the workspace was temporary when known, or null when it could not be confirmed.")), "mt_apk_workspace_delete diagnostics.")), l.C23286.m33525("mt_apk_workspace_delete has no follow-up actions."));
        this.f9015 = m33526;
        return m33526;
    }

    /* JADX WARN: Finally extract failed */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        try {
            l.C11603.m19356(jSONObject, "close", "workspaceId");
            l.C11603.m19357(jSONObject, "workspaceId");
            l.C16311 c16311 = new l.C16311(l.C11603.m19286(jSONObject, "workspaceId"));
            l.C8731 c8731 = this.f9014;
            c8731.getClass();
            c8731.m15553(new l.C0872(c8731, c16311));
            int i = l.C16904.f57784;
            return new l.C1611(l.C2329.m5276(bin.mt.json.JSON.object(), bin.mt.json.JSON.array()));
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONValue jSONValue;
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("temporary");
        if (jSONValue2 != null && jSONValue2.isBoolean()) {
            jSONValue = bin.mt.json.JSON.value(jSONValue2.asBoolean());
        } else {
            jSONValue = bin.mt.json.JSON.NULL;
        }
        return l.C2329.m5279(c12385, l.C3075.m6669(jSONObject, "workspaceId", bin.mt.json.JSON.object(), "workspaceId").add("temporary", jSONValue), bin.mt.json.JSON.array());
    }
}
