package l;
/* compiled from: 56ZH */
/* renamed from: l.ܿ֫᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C17348 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f59150;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f59151;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f59152;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_workspace_list";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "List saved non-temporary APK workspaces that can be reopened. Pass data.items[].path to mt_apk_workspace_open.path with temporary=false. sourcePath is the recorded absolute source path and may no longer exist; do not pass sourcePath to mt_apk_workspace_open. Results are sorted by lastAccessedAt descending. Corrupt or unavailable saved workspaces are skipped and counted in data.unavailableCount.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "List APK Workspaces";
    }

    public C17348(l.C8731 c8731) {
        this.f59150 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f59152;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{}");
        this.f59152 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f59151;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_workspace_list. data.items[] contains saved non-temporary APK workspaces; pass items[i].path to mt_apk_workspace_open.path with temporary=false. sourcePath is informational and may no longer exist; nextActions is always empty.", l.C8305.m15133(bin.mt.json.JSON.object().add("items", l.C4963.m10062("type", "array", "description", "Saved non-temporary APK workspaces sorted by lastAccessedAt descending.").add("items", l.C13213.m21354(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id used by MT MCP tools after opening.")).add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, l.C23286.m33517("string", "Workspace URI beginning with mt://workspace/ to pass directly to mt_apk_workspace_open.path with temporary=false.")).add("sourcePath", l.C23286.m33520("string", "Absolute source APK path recorded when the workspace was created. It is informational, may no longer exist, and must not be passed to mt_apk_workspace_open; pass path instead.")).add("sourceExists", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether sourcePath currently points to an ordinary file.")).add("apkFileName", l.C23286.m33520("string", "Source APK file name when available.")).add("appLabel", l.C23286.m33520("string", "Resolved or raw application label when available.")).add("packageName", l.C23286.m33520("string", "Manifest package name when available.")).add("versionName", l.C23286.m33520("string", "Manifest versionName when available.")).add("versionCode", l.C23286.m33520("integer", "Manifest versionCode when available.")).add("createdAt", l.C23286.m33517("integer", "Workspace creation time as epoch milliseconds.")).add("lastAccessedAt", l.C23286.m33517("integer", "Last recorded workspace access time as epoch milliseconds.")).add("manifestAvailable", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether AndroidManifest.xml was parsed successfully.")), "string", "Manifest parse error, or null.", "manifestError", "Existing non-temporary APK workspace."))), "integer", "Number of saved workspaces skipped because their data was unavailable or corrupt.", "unavailableCount", "Successful mt_apk_workspace_list data."), l.C23286.m33518(l.C4806.m9751()), l.C23286.m33525("No follow-up action is required; use data.items[].path directly with mt_apk_workspace_open."));
        this.f59151 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5278(c12385);
    }

    /* JADX WARN: Finally extract failed */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        java.util.Iterator it = jSONObject.names().iterator();
        if (!it.hasNext()) {
            try {
                l.C8731 c8731 = this.f59150;
                l.C0112 c0112 = c8731.f30175;
                l.C24189.requireNonNull(c0112);
                l.C8731.m15538();
                java.util.concurrent.locks.ReentrantLock reentrantLock = l.C8731.f30170;
                l.C22906.m32999(reentrantLock);
                c8731.m15555();
                l.C9449 m677 = c0112.m677();
                reentrantLock.unlock();
                int i = l.C16904.f57784;
                return new l.C1611(l.C6576.m12609(m677));
            } catch (java.lang.Throwable th) {
                int i2 = l.C16904.f57784;
                throw th;
            }
        }
        java.lang.String str = (java.lang.String) it.next();
        throw l.C12385.m20279("Invalid list_workspaces argument", str, jSONObject.get(str), bin.mt.json.JSON.array(), bin.mt.json.JSON.object());
    }
}
