package l;
/* compiled from: U7AG */
/* renamed from: l.֨۫᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C1147 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f4323;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f4324;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f4325;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_workspace_open";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Open an APK workspace before inspecting its contents or creating an edit session. Find installed apps with mt_apk_list_installed_apps, APK files in Home with mt_apk_list_available_apks, or saved workspaces with mt_apk_workspace_list, then copy the returned path. Installed-app targets (mt://installed-app/<packageName>) open the current base APK only, excluding split APKs. Prefer a reusable workspace for extensive Smali analysis or searches. Follow nextActions to inspect the opened workspace.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Open APK";
    }

    public C1147(l.C8731 c8731) {
        this.f4323 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f4325;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"path\": {\n    \"type\": \"string\",\n    \"description\": \"Copy data.items[].path returned by mt_apk_list_installed_apps, mt_apk_list_available_apks, or mt_apk_workspace_list. Use ${CURRENT_APK_PATH} only for the APK selected in MT's APK information dialog, not the app currently in the foreground; mt_apk_list_available_apks returns this target when available. Saved workspace paths (${WORKSPACE_PATH_PREFIX}<workspaceId>) require temporary=false. You may also pass a Home-relative APK path or an allowed absolute APK path. Relative paths must remain inside Home after normalization. Other URI forms, backslashes, and empty paths are rejected.\"\n  },\n  \"temporary\": {\n    \"type\": \"boolean\",\n    \"description\": \"Set true for a disposable workspace: always creates a fresh workspace that can be inspected, edited, built, and deleted as a whole with mt_apk_workspace_delete, but cannot be reopened using ${WORKSPACE_PATH_PREFIX}<workspaceId>. Set false for a reusable workspace to be kept long-term or revisited later. Reopening a saved workspace requires false.\"\n  }\n}\n".replace("${CURRENT_APK_PATH}", "mt://current-apk").replace("${WORKSPACE_PATH_PREFIX}", "mt://workspace/"));
        this.f4325 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f4324;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_workspace_open. data returns workspaceId, temporary status, compact APK summaries, capability flags, and signing certificate summaries; nextActions carries executable inspect, retry, or optional temporary cleanup calls.", l.C13213.m21354(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33520("string", "Workspace id to pass to the APK listing tools, mt_apk_dex_read_class_outline, mt_apk_read_text, mt_apk_read_bytes, mt_apk_resource_read, mt_apk_search_structured, mt_apk_dex_xref, or mt_apk_resource_xref.")).add("temporary", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this workspace was opened as a one-time temporary workspace. Delete temporary workspaces with mt_apk_workspace_delete after they are no longer needed. Keep ordinary workspaces because they are reusable; delete an ordinary workspace only when the user explicitly asks or clearly confirms it is no longer needed.")).add("apkFileName", l.C23286.m33520("string", "Opened APK file name.")).add("packageName", l.C23286.m33520("string", "Manifest package name when available.")).add("versionName", l.C23286.m33520("string", "Manifest versionName when available.")).add("versionCode", l.C23286.m33520("integer", "Manifest versionCode when available.")).add("minSdk", l.C23286.m33520("integer", "Manifest minSdk when available.")).add("targetSdk", l.C23286.m33520("integer", "Manifest targetSdk when available.")).add("appLabel", l.C23286.m33520("string", "Resolved or raw application label when available.")).add("installedApp", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("packageName", l.C23286.m33517("string", "Installed package resolved when opening.")).add("splitCount", l.C23286.m33517("integer", "Additional split APK count, excluding the opened base APK.")), "Installed app source, or null for other targets. This workspace includes only the base APK; split APKs are not included."))).add("counts", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("zipEntries", l.C23286.m33517("integer", "ZIP entry count.")).add("dexEntries", l.C23286.m33517("integer", "DEX entry count.")).add("xmlEntries", l.C23286.m33517("integer", "XML-looking entry count.")).add("classes", l.C23286.m33517("integer", "DEX class count when a dex summary is available.")), "Compact counts for major APK structures."))).add("capabilities", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("canReadAxml", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "AXML decode/read support.")).add("canSearchDexNames", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether dex name search is available.")).add("canSearchDexStrings", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether dex string search is available.")).add("canReadResourceTable", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether resource table listing and reading are available.")), "Available APK analysis features for follow-up calls."))).add("signature", l.C4780.m9741(false)), "string", "resources.arsc summary error, or null.", "resourceTableSummaryError", "Successful mt_apk_workspace_open data."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object(), "No mt_apk_workspace_open-specific diagnostics; call mt_apk_list_available_apks from nextActions to inspect available APK files.")), l.C23286.m33528("Executable inspect, retry, or optional temporary cleanup actions; copy arguments directly.", l.C23286.m33524(l.C3937.m8466(), "mt_apk_read_text", "inspect"), l.C23286.m33524(l.C6935.m13102(l.C23286.m33523(bin.mt.json.JSON.object().add("prefix", l.C23286.m33517("string", "Relative APK path prefix; empty string means no filter and may include the current APK sentinel.")).add("limit", l.C23286.m33517("integer", "Page size; recommended value is 50 and maximum is 200.")), "Arguments for mt_apk_list_available_apks.")), "mt_apk_list_available_apks", "inspect"), l.C23286.m33524(l.C3937.m8469(), "mt_apk_list_entries", "inspect"), l.C23286.m33524(l.C3937.m8471(), "mt_apk_dex_list_classes", "inspect"), l.C23286.m33524(l.C3937.m8473(), "mt_apk_resource_list", "inspect"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry"), l.C23286.m33524(l.C8305.m15133(bin.mt.json.JSON.object(), "string", "Temporary workspace id to close only when this workspace is no longer needed; close deletes the temporary workspace and associated state, including edit sessions.", "workspaceId", "Arguments for mt_apk_workspace_delete."), "mt_apk_workspace_delete", "cleanup")));
        this.f4324 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        try {
            l.C0745 m19303 = l.C11603.m19303(jSONObject);
            l.C6131 c6131 = m19303.f2857;
            l.C5962 m2711 = m2711(m19303);
            int i = l.C16904.f57784;
            bin.mt.json.JSONObject m2709 = m2709(m2711);
            if (c6131 != null) {
                m2709.add("installedApp", bin.mt.json.JSON.object().add("packageName", c6131.f21402).add("splitCount", c6131.f21401));
            }
            bin.mt.json.JSONObject m31177 = l.C21301.m31177(m2709);
            this.f4323.m15556(m2711.f20703);
            return new l.C1611(m31177);
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C5962 m2711(l.C0745 c0745) {
        l.C8731 c8731 = this.f4323;
        java.lang.String str = c0745.f2855;
        if (str == null && c0745.f2853 == null) {
            synchronized (l.C10274.class) {
                str = l.C10274.f35978;
            }
        }
        if (str == null) {
            c8731.getClass();
            return (l.C5962) c8731.m15553(new l.C11039(3, c8731, c0745));
        }
        java.lang.String m26397 = l.C17200.m26397(str, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
        if (c0745.f2855 == null) {
            c0745 = new l.C0745(m26397, null, c0745.f2854, c0745.f2856, null);
        }
        l.C18659 m20107 = l.C5097.f18052.m20107(m26397);
        try {
            c8731.getClass();
            l.C5962 c5962 = (l.C5962) c8731.m15553(new l.C11039(3, c8731, c0745));
            m20107.close();
            return c5962;
        } catch (java.lang.Throwable th) {
            try {
                m20107.close();
            } catch (java.lang.Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, bin.mt.json.JSON.NULL, c12385.f42059);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m2709(l.C5962 c5962) {
        bin.mt.json.JSONObject jSONObject;
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        java.util.ArrayList arrayList = c5962.f20704;
        boolean z = c5962.f20708;
        java.lang.String str = c5962.f20703;
        bin.mt.json.JSONObject add = object.add("zipEntries", arrayList.size()).add("dexEntries", c5962.f20710.size()).add("xmlEntries", c5962.f20707).add("classes", c5962.f20705.f60406);
        bin.mt.json.JSONObject add2 = bin.mt.json.JSON.object().add("canReadAxml", true);
        boolean z2 = c5962.f20709;
        bin.mt.json.JSONObject add3 = add2.add("canSearchDexNames", z2).add("canSearchDexStrings", c5962.f20706);
        l.C1273 c1273 = c5962.f20713;
        bin.mt.json.JSONObject add4 = add3.add("canReadResourceTable", c1273.f4683);
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        l.C5413 c5413 = c5962.f20714;
        if (c5413.f19091) {
            jSONObject = add4;
            array.add(l.C14647.m23066("mt_apk_read_text", "inspect", "Read decoded AndroidManifest.xml", l.C4963.m10062("targetVersion", "", "encoding", "").add("workspaceId", str).add("editSessionId", "").add("locator", l.C11603.m19344("axml", "AndroidManifest.xml", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null)).add("limit", 500).add("maxChars", 49152).add("startLine", 0).add("startColumn", 0)));
        } else {
            jSONObject = add4;
        }
        array.add(l.C14647.m23066("mt_apk_list_entries", "inspect", "List APK ZIP entries", l.C4963.m10062("workspaceId", str, "editSessionId", "").add("prefix", "").add("limit", 200).put("cursor", "")));
        if (z2) {
            array.add(l.C14647.m23066("mt_apk_dex_list_classes", "inspect", "List dex classes", l.C4963.m10062("workspaceId", str, "editSessionId", "").add("prefix", "").add("limit", 200).put("cursor", "")));
        }
        if (c1273.f4683) {
            array.add(l.C14647.m23066("mt_apk_resource_list", "inspect", "List resource table", l.C4963.m10062("workspaceId", str, "editSessionId", "").add("view", "resource_table").add("typeName", "*").add("variant", "*").add("limit", 200).put("cursor", "")));
        }
        if (z) {
            array.add(l.C14647.m23066("mt_apk_workspace_delete", "cleanup", "Clean up this temporary workspace only after it is no longer needed", bin.mt.json.JSON.object().add("workspaceId", str)));
        }
        java.lang.String str2 = c5413.f19095;
        if (str2 == null) {
            str2 = c5413.f19093;
        }
        bin.mt.json.JSONObject add5 = bin.mt.json.JSON.object().add("workspaceId", str).add("temporary", z);
        java.lang.String str3 = c5962.f20711;
        if (str3 != null) {
            add5.add("apkFileName", str3);
        }
        java.lang.String str4 = c5413.f19098;
        if (str4 != null) {
            add5.add("packageName", str4);
        }
        java.lang.String str5 = c5413.f19092;
        if (str5 != null) {
            add5.add("versionName", str5);
        }
        m2710(add5, "versionCode", c5413.f19096);
        m2710(add5, "minSdk", c5413.f19089);
        m2710(add5, "targetSdk", c5413.f19097);
        if (str2 != null) {
            add5.add("appLabel", str2);
        }
        add5.add("counts", add).add("capabilities", jSONObject).add("signature", l.C4780.m9740(c5962.f20712, false)).add("nextActions", array);
        java.lang.String str6 = c1273.f4682;
        if (str6 != null) {
            add5.add("resourceTableSummaryError", str6);
        }
        return add5;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m2710(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String str2) {
        java.lang.Long l2 = null;
        if (str2 != null && !str2.isEmpty()) {
            int i = 0;
            while (true) {
                if (i < str2.length()) {
                    char charAt = str2.charAt(i);
                    if (charAt < '0' || charAt > '9') {
                        break;
                    }
                    i++;
                } else {
                    try {
                        l2 = java.lang.Long.valueOf(java.lang.Long.parseLong(str2));
                        break;
                    } catch (java.lang.NumberFormatException unused) {
                    }
                }
            }
        }
        if (l2 != null) {
            jSONObject.add(str, l2.longValue());
        }
    }
}
