package l;
/* compiled from: 0780 */
/* renamed from: l.۬۫᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C13357 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f45070;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f45071;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f45072;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_build";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Build the current edit session into a new APK without modifying the source APK. All saved edits and deletions are included. Existing ZIP entries keep their compression method; new entries use APK compression rules. For pre-build content checks without producing an APK, use mt_apk_session_check with runChecks=true; passing them does not guarantee this build will succeed. Use nextActions to inspect the built APK.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Build APK";
    }

    public C13357(l.C8731 c8731) {
        this.f45070 = c8731;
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
        bin.mt.json.JSONObject jSONObject = this.f45072;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Non-empty edit session id returned by mt_apk_session_create.\"\n  },\n  \"outputPath\": {\n    \"type\": \"string\",\n    \"description\": \"Output APK absolute path or Home-relative path, including subdirectories. Relative paths must stay inside Home; URIs are not accepted. The file and its existing parent directory must have MCP read-write access. Missing parent directories are not created. Use an empty string for <sourceBase>_mcp_<editSessionId>_sign.apk or <sourceBase>_mcp_<editSessionId>_unsigned.apk in Home; overwrite applies to this default path too.\"\n  },\n  \"overwrite\": {\n    \"type\": \"boolean\",\n    \"description\": \"Applies to both default and explicit output paths. If the output exists and overwrite=false, returns OUTPUT_ALREADY_EXISTS. Pass true only to allow replacement.\"\n  },\n  \"sign\": {\n    \"type\": \"boolean\",\n    \"description\": \"Pass true normally to sign with the key configured in MT MCP settings. false skips signing but may preserve original signature data; it does not guarantee a valid signature on the changed APK.\"\n  }\n}\n");
        this.f45072 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        return l.C2329.m5279(c12385, l.C3075.m6669(jSONObject, "outputPath", l.C3075.m6669(jSONObject, "editSessionId", l.C3075.m6669(jSONObject, "workspaceId", object, "workspaceId"), "editSessionId"), "outputPath").add("overlaySaved", jSONObject.getBoolean("overlaySaved", false)).add("failures", l.C4806.m9750(jSONObject.getJSONArray("failures"))), c12385.f42059);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f45071;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("outputPath", l.C23286.m33520("string", "Absolute path of the published APK output file.")).add("size", l.C23286.m33517("integer", "Published APK size in bytes.")).add("signingPerformed", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this build performed APK signing; false does not imply that preserved original signature data is absent.")).add("signSchemes", l.C23286.m33519("Signing schemes requested by MT MCP settings when signingPerformed=true; empty when signingPerformed=false."));
        bin.mt.json.JSONObject m9741 = l.C4780.m9741(false);
        m9741.put("description", "Signature data summary read without full verification. When build signingPerformed=false, this may still report original V1 entries or preserved V2/V3 data. Use mt_apk_read_signature after opening the built APK for full certificate attributes.");
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_build. data describes the published APK output, including signing results and changed dex/class counts.", l.C23286.m33523(add.add("signature", m9741).add("changedDexEntries", l.C23286.m33519("Dex entries rewritten or created during dex merge.")).add("changedClassCount", l.C23286.m33517("integer", "Modified or deleted class count applied to the build.")).add("deletedClassCount", l.C23286.m33517("integer", "Deleted class count applied to the build.")).add("addedZipEntries", l.C23286.m33519("New AXML or ordinary ZIP entries added by the edit session.")).add("changedZipEntries", l.C23286.m33519("Existing AXML or ordinary ZIP entries replaced by the edit session, including raw byte patches; resource patches appear here as resources.arsc.")).add("deletedZipEntries", l.C23286.m33519("Existing AXML or ordinary ZIP entries deleted by the edit session.")), "Successful build data."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33520("string", "Workspace id, or null.")).add("editSessionId", l.C23286.m33520("string", "Edit session id, or null.")).add("outputPath", l.C23286.m33520("string", "Output path related to the error, or null.")).add("overlaySaved", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Only interpret for SMALI_COMPILE_FAILED_IN_SESSION or EDIT_TEXT_PREPARE_FAILED_IN_SESSION; true means the failing text was already saved in the edit session.")).add("failures", l.C4963.m10062("type", "array", "description", "Edit session prepare failures when build stops before packaging.").add("items", l.C13213.m21354(bin.mt.json.JSON.object().add("locator", l.C23286.m33520("string", "Failure text locator. Smali compile failures use dex_class because line and column are class-smali coordinates.")).add("className", l.C23286.m33520("string", "Dex class descriptor.")).add("errorCode", l.C23286.m33520("string", "Failure code.")).add("message", l.C23286.m33520("string", "Compiler error message.")).add("line", l.C23286.m33520("integer", "0-based line, or null.")), "integer", "0-based column, or null.", "column", "One edit session prepare failure."))), "Build diagnostics.")), l.C23286.m33528("Successful build returns mt_apk_workspace_open with temporary=true for the published APK.", l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "inspect")));
        this.f45071 = m33526;
        return m33526;
    }

    /* JADX WARN: Finally extract failed */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C8731 c8731 = this.f45070;
        try {
            l.C24088.m34340();
            l.C12406 m13862 = l.C5097.f18053.m13862();
            l.C7295 m19348 = l.C11603.m19348(jSONObject, m13862);
            java.lang.String str = m19348.f25158;
            l.C22906.m32996(str);
            java.lang.String parent = str.startsWith("/") ? l.C1110.m2640(str, new java.lang.String[0]).getParent() : m13862.f42111;
            if (parent == null) {
                parent = str;
            }
            if (str.startsWith("/")) {
                m13862.m20317(str);
                m13862.m20316(str);
            }
            m13862.m20317(parent);
            l.C18659 m20106 = l.C5097.f18052.m20106(parent);
            l.InterfaceC14201 m15546 = c8731.m15546();
            try {
                int i = l.C16904.f57784;
                l.C1611 c1611 = new l.C1611(l.C6755.m12841((l.C5772) c8731.m15553(new l.C3093(c8731, m19348, m13862.f42111))));
                m15546.close();
                m20106.close();
                return c1611;
            } catch (java.lang.Throwable th) {
                try {
                    m15546.close();
                } catch (java.lang.Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (java.lang.Throwable th3) {
            int i2 = l.C16904.f57784;
            throw th3;
        }
    }
}
