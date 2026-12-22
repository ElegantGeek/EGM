package l;
/* compiled from: V77Q */
/* renamed from: l.ۚ۫᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C5456 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f19201;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final boolean f19202;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f19203;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f19204;

    static {
        l.ApplicationC17918.m27355(90);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_session_create";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public native l.C1611 mo616(bin.mt.json.JSONObject jSONObject);

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Create APK Edit Session";
    }

    public C5456(l.C8731 c8731, boolean z) {
        this.f19203 = c8731;
        this.f19202 = z;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public final l.AbstractC18849 mo10871() {
        return new l.C5456(this.f19203, false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۜ */
    public final void mo9707() {
        l.C24088.m34340();
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return l.C19789.m29543(new java.lang.StringBuilder("Create an isolated APK edit session from an immutable workspace. Choose semantic write tools when applicable: use "), this.f19202 ? "mt_apk_native_patch_instructions for executable ELF instructions, mt_apk_native_patch_string for ELF UTF-8 strings, " : "", "mt_apk_edit_text for text targets, and mt_apk_resource_edit for resource values. Use mt_apk_patch_bytes as the raw-byte fallback only when exact bytes are intentionally required or no semantic editor applies. The base workspace remains unchanged, and multiple sessions for the same workspace are independent. Pass the returned editSessionId to every follow-up read, search, analyze, continue, edit, check, or build tool that accepts editSessionId; use an empty string only when you intentionally want the base workspace.");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f19204;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  }\n}\n");
        this.f19204 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f19201;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_session_create. data returns the new edit session id.", l.C8305.m15133(bin.mt.json.JSON.object(), "string", "New edit session id; reuse with the workspace id from the request.", "editSessionId", "Created session."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33520("string", "Workspace id, or null.")), "mt_apk_session_create diagnostics.")), l.C14647.m23064());
        this.f19201 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, l.C3075.m6669(c12385.f42057, "workspaceId", bin.mt.json.JSON.object(), "workspaceId"), l.C14647.m23060(c12385));
    }
}
