package l;
/* compiled from: A768 */
/* renamed from: l.᩹ۖ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C22399 extends l.AbstractC18849 {

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f76436;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C10906 f76437;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f76438;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f76439;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C5437 f76440;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_native_inspect";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Start here for an overview of a zip_entry ELF in the base APK or edited session view. Returns summary metadata and complete unfiltered item counts, not detail lists. Copy a nextActions call to mt_apk_native_list_items for details. Use mt_apk_native_map_address for address conversion, mt_apk_native_disassemble for instruction text, and mt_apk_read_bytes for raw entry bytes.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Inspect Native ELF";
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, l.ۚ۫֡] */
    /* JADX WARN: Type inference failed for: r1v0, types: [java.lang.Object, l.ۧۖ᩻] */
    public C22399(l.C8731 c8731) {
        ?? obj = new java.lang.Object();
        ?? obj2 = new java.lang.Object();
        this.f76436 = c8731;
        this.f76440 = obj;
        this.f76437 = obj2;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        return l.C17369.m26620("mt_apk_native_inspect");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f76438;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass the id returned by mt_apk_session_create to inspect the edited session view; pass an empty string to inspect the base APK.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"ZIP entry locator string such as zip_entry:lib/arm64-v8a/libexample.so. The zip_entry: prefix is required.\"\n  }\n}\n");
        this.f76438 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f76439;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "zip_entry locator.")).add("type", l.C23286.m33517("string", "ELF binary type.")).add("arch", l.C23286.m33517("string", "ELF architecture.")).add(com.umeng.analytics.pro.am.w, l.C23286.m33517("string", "ELF CPU name.")).add("machine", l.C23286.m33517("string", "ELF machine name.")).add("abi", l.C23286.m33517("string", "ELF ABI.")).add(com.umeng.analytics.pro.am.x, l.C23286.m33517("string", "Target OS.")).add("subsystem", l.C23286.m33517("string", "Subsystem.")).add("interpreter", l.C23286.m33517("string", "ELF interpreter path from metadata, or empty string.")).add("archBits", l.C23286.m33517("integer", "ELF class/ABI bit width. ARM32 ELF reports 32 even when Thumb instructions use 16-bit mode.")).add("hasVirtualAddress", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether virtual addresses are present.")).add("positionIndependent", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the ELF is position independent.")).add("nx", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether NX is enabled.")).add("canary", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether a stack canary was detected.")).add("baseAddress", l.C23286.m33520("string", "ELF base address, or null.")).add("entryVirtualAddress", l.C23286.m33520("string", "Entry virtual address, or null.")).add("entryFileOffset", l.C23286.m33520("string", "Entry ELF file offset within the zip_entry bytes, or null.")).add("initVirtualAddress", l.C23286.m33520("string", "Init virtual address, or null.")).add("finiVirtualAddress", l.C23286.m33520("string", "Fini virtual address, or null."));
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        java.lang.String[] strArr = {"neededLibraries", "sections", "segments", "imports", "symbols", "entries", "initArray", "finiArray", "relocations"};
        for (int i = 0; i < 9; i++) {
            java.lang.String str = strArr[i];
            object.add(str, l.C23286.m33517("integer", "Complete " + str + " count."));
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_native_inspect. ELF summary metadata and unfiltered counts. Use nextActions for detail lists.", l.C23286.m33523(add.add("counts", l.C23286.m33523(object, "Complete ELF detail counts. Use mt_apk_native_list_items to read exactly one itemKind list; entries counts all loader-recognized ELF entry point records, including program, init, fini, and preinit entries when present. initArray and finiArray separately count .init_array/.fini_array pointer slots and may describe the same lifecycle target with slot metadata.")), "ELF summary metadata for a ZIP entry. Detail lists are available only through mt_apk_native_list_items."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object(), "No tool-specific diagnostics.")), l.C23286.m33528("First-page native detail reads. Copy one action's arguments to mt_apk_native_list_items; each action already selects an itemKind with count > 0.", l.C23286.m33524(new l.C21913(null).mo611(), "mt_apk_native_list_items", "inspect")));
        this.f76439 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C21280 c21280;
        java.lang.String m26618;
        java.lang.String m266182;
        java.lang.String str;
        l.C8731 c8731 = this.f76436;
        try {
            l.C17369.m26634(jSONObject, "workspaceId", "editSessionId", "locator");
            m26618 = l.C17369.m26618(jSONObject, "workspaceId");
            m266182 = l.C17369.m26618(jSONObject, "editSessionId");
            l.C6597 m26617 = l.C17369.m26617(jSONObject);
            java.lang.String str2 = m26617.f22992;
            str = m26617.f22993;
            c21280 = new l.C21280(m26618, m266182, str2, str);
        } catch (java.lang.Throwable th) {
            th = th;
            c21280 = null;
        }
        try {
            l.InterfaceC14201 m15546 = c8731.m15546();
            l.C8731.m15538();
            java.util.concurrent.locks.ReentrantLock reentrantLock = l.C8731.f30170;
            l.C22906.m32999(reentrantLock);
            c8731.m15555();
            l.C15194 m30787 = c8731.f30177.m30787(m26618);
            l.C16250 c16250 = c8731.f30179;
            l.C10906 c10906 = this.f76437;
            l.C11271 c11271 = new l.C11271(this, c21280);
            c10906.getClass();
            bin.mt.json.JSONObject jSONObject2 = (bin.mt.json.JSONObject) l.C10906.m18489(m30787, c16250, m266182, str, c11271, (l.C16313) null);
            reentrantLock.unlock();
            l.C1611 c1611 = new l.C1611(jSONObject2);
            m15546.close();
            c8731.m15556(m26618);
            int i = l.C16904.f57784;
            return c1611;
        } catch (java.lang.Throwable th2) {
            th = th2;
            if (c21280 != null) {
                c8731.m15556(c21280.f73039);
            }
            int i2 = l.C16904.f57784;
            throw th;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, bin.mt.json.JSON.NULL, bin.mt.json.JSON.array());
    }
}
