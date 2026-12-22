package l;
/* compiled from: 26X3 */
/* renamed from: l.᩸ۡ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C21871 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C6660 f74784;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f74785;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f74786;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_copy_entry";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Copy the raw content of one ordinary zip_entry between an APK workspace and a local file, preserving the source. workspace_to_local reads the base APK when editSessionId=\"\" or the edited session otherwise; overwrite controls the local destination. local_to_edit_session requires a non-empty editSessionId and copies into the entry; overwrite controls replacement of an existing entry; a deleted entry can be recreated. localPath may be absolute or relative to Home and requires file access permission. Both directions reject classes*.dex, resources.arsc, AXML, and directories. ZIP metadata is not copied and text encoding is not changed. Large files are supported; disconnecting does not cancel a copy already in progress. Inspect failure diagnostics before retrying. After success, nextActions checks local file metadata or reads the first entry bytes; it does not verify complete content equality.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return l.C16085.m24756("readOnlyHint", "destructiveHint", false, true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Copy APK Entry";
    }

    public C21871(l.C6660 c6660) {
        this.f74784 = c6660;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        if (this.f74786 == null) {
            this.f74786 = l.C8305.m15133(bin.mt.json.JSON.object().add("direction", l.C23286.m33529("workspace_to_local copies an entry view to localPath; local_to_edit_session copies localPath into an edit session and requires a non-empty editSessionId.", "workspace_to_local", "local_to_edit_session")).add("workspaceId", l.C23286.m33517("string", "Non-empty workspace id returned by mt_apk_workspace_open.")).add("editSessionId", l.C23286.m33517("string", "For workspace_to_local, pass an empty string to read the base workspace or a non-empty id to read that edit-session view. For local_to_edit_session, this must be a non-empty id returned by mt_apk_session_create.")).add("locator", l.C23286.m33517("string", "Exact ordinary zip_entry locator. classes*.dex, resources.arsc, AXML, and ZIP directory entries are rejected in both directions.")).add("localPath", l.C23286.m33517("string", "Non-empty absolute or Home-relative local source or destination path, selected by direction.")), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "For workspace_to_local, true permits replacing an existing regular local file. For local_to_edit_session, true permits replacing an ordinary entry in the current session view; a tombstoned entry counts as missing.", "overwrite", "Arguments for mt_apk_copy_entry.");
        }
        return this.f74786;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        if (this.f74785 == null) {
            this.f74785 = l.C23286.m33526("Result for mt_apk_copy_entry. data identifies the copied raw payload, the normalized local path, and any warnings. For workspace_to_local, nextActions checks destination file metadata; for local_to_edit_session, it reads up to the first 256 bytes. Neither action verifies the complete copied content; a corrupt workspace may return mt_apk_workspace_open for retry.", l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Copied ordinary zip_entry locator.")).add("localPath", l.C23286.m33517("string", "Normalized absolute local source or destination path fixed for this call.")).add("warnings", l.C22589.m32656()), "integer", "Number of bytes copied.", "size", "Successful workspace entry payload copy."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("direction", l.C23286.m33520("string", "Requested direction, or null when it could not be parsed.")).add("workspaceId", l.C23286.m33520("string", "Workspace id, or null for an argument error.")).add("editSessionId", l.C23286.m33520("string", "Edit session id, including an empty base sentinel, or null.")).add("locator", l.C23286.m33520("string", "Normalized zip_entry locator, or null when unavailable.")).add("localPath", l.C23286.m33520("string", "Normalized absolute local path, or null before path resolution.")).add("changed", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the logical destination may already have changed.")).add("operationMode", l.C23286.m33520("string", "atomic replaces the destination in one step; best_effort may leave a changed destination after failure. Null when not applicable. Inspect changed and stateKnown before retrying.")).add("stateKnown", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the final destination state is known.")).add("warnings", l.C22589.m32656()).add("bytesCopied", l.C23286.m33520("integer", "Bytes copied before failure; this does not mean those bytes reached the destination. Null when unknown.")).add("safeToRetry", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether retrying the same copy arguments is safe.")), "Stable workspace entry copy failure context; unavailable values are null.")), l.C23286.m33528("Success returns mt_file_stat for the local destination or mt_apk_read_bytes for up to the first 256 entry bytes. Neither checks complete content equality. A corrupt workspace whose source APK remains accessible may return mt_apk_workspace_open for retry.", l.C23286.m33524(l.C8305.m15133(bin.mt.json.JSON.object(), "string", "Normalized absolute copied local destination path.", com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, "Arguments for mt_file_stat."), "mt_file_stat", "inspect"), l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "inspect"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        }
        return this.f74785;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONObject m6669 = l.C3075.m6669(jSONObject, "editSessionId", l.C3075.m6669(jSONObject, "workspaceId", l.C3075.m6669(jSONObject, "direction", bin.mt.json.JSON.object(), "direction"), "workspaceId"), "editSessionId");
        bin.mt.json.JSONValue jSONValue = jSONObject.get("locator");
        if (jSONValue == null || !jSONValue.isString()) {
            java.lang.String string = jSONObject.getString("entryName", null);
            if (string == null || string.isEmpty()) {
                jSONValue = bin.mt.json.JSON.NULL;
            } else {
                jSONValue = bin.mt.json.JSON.value(l.C11603.m19344("zip_entry", string, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null));
            }
        }
        bin.mt.json.JSONObject m66692 = l.C3075.m6669(jSONObject, "localPath", m6669.add("locator", jSONValue), "localPath");
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("changed");
        boolean z = false;
        bin.mt.json.JSONObject m66693 = l.C3075.m6669(jSONObject, "operationMode", m66692.add("changed", (jSONValue2 == null || !jSONValue2.isBoolean()) ? false : jSONValue2.asBoolean()), "operationMode");
        bin.mt.json.JSONValue jSONValue3 = jSONObject.get("stateKnown");
        bin.mt.json.JSONObject add = m66693.add("stateKnown", (jSONValue3 == null || !jSONValue3.isBoolean()) ? true : jSONValue3.asBoolean());
        bin.mt.json.JSONValue jSONValue4 = jSONObject.get("warnings");
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        if (jSONValue4 != null && jSONValue4.isArray()) {
            java.util.Iterator it = jSONValue4.asArray().iterator();
            while (it.hasNext()) {
                bin.mt.json.JSONValue jSONValue5 = (bin.mt.json.JSONValue) it.next();
                if (jSONValue5.isString()) {
                    array.add(jSONValue5.asString());
                }
            }
        }
        bin.mt.json.JSONObject add2 = add.add("warnings", array);
        bin.mt.json.JSONValue jSONValue6 = jSONObject.get("bytesCopied");
        if (jSONValue6 == null || !jSONValue6.isNumber()) {
            jSONValue6 = bin.mt.json.JSON.NULL;
        }
        bin.mt.json.JSONObject add3 = add2.add("bytesCopied", jSONValue6);
        bin.mt.json.JSONValue jSONValue7 = jSONObject.get("safeToRetry");
        if (jSONValue7 != null && jSONValue7.isBoolean()) {
            z = jSONValue7.asBoolean();
        }
        bin.mt.json.JSONObject add4 = add3.add("safeToRetry", z);
        bin.mt.json.JSONArray jSONArray = c12385.f42059;
        bin.mt.json.JSONArray array2 = bin.mt.json.JSON.array();
        java.util.Iterator it2 = jSONArray.iterator();
        while (it2.hasNext()) {
            bin.mt.json.JSONValue jSONValue8 = (bin.mt.json.JSONValue) it2.next();
            if (jSONValue8.isObject()) {
                bin.mt.json.JSONObject asObject = jSONValue8.asObject();
                if ("mt_apk_workspace_open".equals(asObject.getString("tool", null)) && "retry".equals(asObject.getString("purpose", null))) {
                    array2.add(new bin.mt.json.JSONObject(asObject));
                }
            }
        }
        return l.C2329.m5279(c12385, add4, array2);
    }

    /* JADX WARN: Removed duplicated region for block: B:5:0x0025  */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public final l.C1611 mo616(bin.mt.json.JSONObject r25) {
        /*
            Method dump skipped, instructions count: 930
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C21871.mo616(bin.mt.json.JSONObject):l.֫ۘ᩻");
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m31783(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || !jSONValue.isString()) {
            throw m31785(jSONValue, "Invalid string argument", str);
        }
        return jSONValue.asString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m31784(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        java.lang.String m31783 = m31783(jSONObject, str);
        if (m31783.isEmpty()) {
            throw m31785(bin.mt.json.JSON.value(m31783), "Invalid ".concat(str), str);
        }
        return m31783;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m31785(bin.mt.json.JSONValue jSONValue, java.lang.String str, java.lang.String str2) {
        return l.C12385.m20279(str, str2, jSONValue, bin.mt.json.JSON.array(), m31782());
    }

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m31782() {
        return l.C4963.m10062("direction", "workspace_to_local", "workspaceId", "workspace1234").add("editSessionId", "").add("locator", l.C11603.m19344("zip_entry", "assets/data.bin", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)).add("localPath", "copied/data.bin").add("overwrite", false);
    }
}
