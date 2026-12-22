package l;
/* compiled from: P75X */
/* renamed from: l.᩸ۤ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C21913 extends l.AbstractC18849 {

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f75090;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final l.C6829 f75091;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C10906 f75092;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f75093;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f75094;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C5437 f75095;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_native_list_items";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Read one page of an ELF detail list. Use mt_apk_native_inspect for an overview, or select itemKind directly. functions returns symbol/FDE code ranges; FDE ranges may be fragments. Continue with this tool's nextActions, including after empty preparation pages. Use functions to list observed ranges, or mt_apk_native_map_address to locate the range containing an address. See item fields for follow-up reads.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "List Native ELF Items";
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, l.ۚ۫֡] */
    /* JADX WARN: Type inference failed for: r1v0, types: [java.lang.Object, l.ۧۖ᩻] */
    public C21913(l.C8731 c8731) {
        ?? obj = new java.lang.Object();
        ?? obj2 = new java.lang.Object();
        this.f75091 = new l.C6829();
        this.f75090 = c8731;
        this.f75095 = obj;
        this.f75092 = obj2;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        return l.C17369.m26620("mt_apk_native_list_items");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C8731 c8731 = this.f75090;
        l.C23624.m33952(jSONObject);
        l.C4674.m9594(jSONObject);
        try {
            if ("functions".equals(jSONObject.getString("itemKind", ""))) {
                return l.C14497.m22760(c8731, this.f75092, jSONObject, this.f75095);
            }
            int m15548 = c8731.m15548(jSONObject.getString("workspaceId"), jSONObject.getString("editSessionId"));
            try {
                l.C1611 m32086 = m32086(new bin.mt.json.JSONObject(jSONObject).put("cursor", l.C23835.m34107("mt_apk_native_list_items", jSONObject, m15548, "cursor", "limit", "maxChars", "demangle").getString(com.umeng.commonsdk.UMConfigure.WRAPER_TYPE_NATIVE, "")));
                if (m15548 != c8731.m15548(jSONObject.getString("workspaceId"), jSONObject.getString("editSessionId"))) {
                    throw l.C12385.m20276("CURSOR_STALE", "The edit session changed while reading the item list.");
                }
                m32084(m32086.f5644.getJSONArray("nextActions"), m15548);
                return m32086;
            } catch (l.C12385 e) {
                m32084(e.f42059, m15548);
                throw e;
            }
        } catch (l.C12385 e2) {
            throw l.C23835.m34109("mt_apk_native_list_items", c8731, jSONObject, e2);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m32084(bin.mt.json.JSONArray jSONArray, int i) {
        java.util.Iterator it = jSONArray.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            if ("mt_apk_native_list_items".equals(asObject.getString("tool"))) {
                bin.mt.json.JSONObject jSONObject = asObject.getJSONObject("arguments");
                java.lang.String string = jSONObject.getString("cursor", "");
                if (!string.isEmpty()) {
                    jSONObject.put("cursor", l.C23835.m34108("mt_apk_native_list_items", jSONObject, i, bin.mt.json.JSON.object().add(com.umeng.commonsdk.UMConfigure.WRAPER_TYPE_NATIVE, string), "cursor", "limit", "maxChars", "demangle"));
                }
            }
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m32086(bin.mt.json.JSONObject jSONObject) {
        int m32081;
        java.lang.String string;
        java.lang.String string2;
        bin.mt.json.JSONValue jSONValue;
        bin.mt.json.JSONValue jSONValue2;
        l.C1611 m32087;
        int m33952 = l.C23624.m33952(jSONObject);
        l.C4674.m9594(jSONObject);
        bin.mt.json.JSONObject m13100 = l.C6935.m13100(jSONObject);
        java.lang.String string3 = m13100.getString("workspaceId", "");
        java.lang.String string4 = m13100.getString("editSessionId", "");
        l.C8731 c8731 = this.f75090;
        l.C13314 m13104 = l.C6935.m13104(jSONObject, "native_items", string3, string4, c8731);
        if (m13104 != null) {
            bin.mt.json.JSONObject jSONObject2 = m13104.f44942;
            bin.mt.json.JSONObject m131002 = l.C6935.m13100(jSONObject);
            m131002.remove("maxChars");
            m131002.remove("targetVersion");
            l.C18088 m26614 = l.C17369.m26614(m131002);
            l.C6935.m13105(bin.mt.json.JSON.object().add("locator", m26614.f61435).add("itemKind", m26614.f61427).add("namePrefix", m26614.f61431).add("targetVersion", jSONObject.getString("targetVersion")), m13104);
            java.lang.String string5 = jSONObject.getString("workspaceId", "");
            java.lang.String string6 = jSONObject.getString("editSessionId", "");
            try {
                m32081 = m32081(jSONObject, m13104);
                string = jSONObject2.getString("locator", "");
                string2 = jSONObject2.getString("itemKind", "");
                jSONValue = jSONObject.get("cursor");
                jSONValue2 = jSONObject2.get("namePrefix");
            } finally {
            }
            if (jSONValue2 == null || !jSONValue2.isString()) {
                throw m32083(jSONValue);
            }
            java.lang.String asString = jSONValue2.asString();
            boolean z = m26614.f61429;
            if (!string.startsWith("zip_entry:") || string.length() == 10 || !l.C9088.m15970(string2)) {
                throw m32083(jSONObject.get("cursor"));
            }
            bin.mt.json.JSONValue jSONValue3 = jSONObject.get("cursor");
            try {
                long j = jSONObject2.getLong("entrySize", -1L);
                if (j >= 0) {
                    bin.mt.json.JSONValue jSONValue4 = jSONObject.get("cursor");
                    try {
                        long j2 = jSONObject2.getLong("entryCrc", -1L);
                        if (j2 >= 0) {
                            bin.mt.json.JSONValue jSONValue5 = jSONObject.get("cursor");
                            try {
                                int i = jSONObject2.getInt("totalCount", -1);
                                if (i >= 0) {
                                    m32087 = m32087(new l.C18088(string5, string6, string, string.substring(10), string2, asString, z, m32081, m13104.f44941.getInt("offset", -1), i, j, j2), true, jSONObject.get("cursor"), jSONObject, m33952);
                                } else {
                                    throw m32083(jSONValue5);
                                }
                            } catch (java.lang.RuntimeException unused) {
                                throw m32083(jSONValue5);
                            }
                        } else {
                            throw m32083(jSONValue4);
                        }
                    } catch (java.lang.RuntimeException unused2) {
                        throw m32083(jSONValue4);
                    }
                } else {
                    throw m32083(jSONValue3);
                }
            } catch (java.lang.RuntimeException unused3) {
                throw m32083(jSONValue3);
            }
            if (!string5.isEmpty()) {
                c8731.m15556(string5);
            }
            int i2 = l.C16904.f57784;
        }
        l.C18088 c18088 = null;
        try {
            bin.mt.json.JSONObject jSONObject3 = new bin.mt.json.JSONObject(m13100);
            jSONObject3.remove("maxChars");
            jSONObject3.remove("targetVersion");
            l.C18088 m266142 = l.C17369.m26614(jSONObject3);
            try {
                m32087 = m32087(m266142, false, m13100.get("cursor"), m13100, m33952);
                c8731.m15556(m266142.f61430);
                int i3 = l.C16904.f57784;
            } catch (java.lang.Throwable th) {
                th = th;
                c18088 = m266142;
                if (c18088 != null) {
                    c8731.m15556(c18088.f61430);
                }
                int i4 = l.C16904.f57784;
                throw th;
            }
        } catch (java.lang.Throwable th2) {
            th = th2;
        }
        bin.mt.json.JSONObject jSONObject4 = m32087.f5644;
        l.C6935.m13106(m32087, "mt_apk_native_list_items", jSONObject);
        l.C4674.m9596(jSONObject4.getJSONArray("nextActions"), jSONObject4.getJSONObject(com.alipay.sdk.m.t.e.m).getString("targetVersion"));
        return m32087;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f75093;
        if (jSONObject == null) {
            bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass the id returned by mt_apk_session_create to read the edited session view; pass an empty string to read the base APK.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"ZIP entry locator string such as zip_entry:lib/arm64-v8a/libexample.so. The zip_entry: prefix is required.\"\n  },\n  \"itemKind\": {\n    \"type\": \"string\",\n    \"enum\": [\"neededLibraries\", \"sections\", \"segments\", \"imports\", \"symbols\", \"entries\", \"initArray\", \"finiArray\", \"relocations\", \"functions\"],\n    \"description\": \"ELF list to read. Prefer copying this from the mt_apk_native_inspect result's nextActions. For functions, select this kind directly; inspect does not report its count. For other kinds, if mt_apk_native_inspect reported count 0 for that itemKind, this returns an empty page. entries means all loader-recognized entry point records with stable entryN names, including program, init, fini, and preinit entries when present. initArray and finiArray separately read .init_array/.fini_array pointer slots and may describe the same lifecycle target with slot metadata.\"\n  },\n  \"namePrefix\": {\n    \"type\": \"string\",\n    \"description\": \"Case-sensitive literal prefix for the returned item name only. Pass an empty string for no filter. entries uses stable generated entryN names; functions uses the lexically first non-empty raw symbol name for an exact range, or an empty name for unnamed FDE ranges; other named item kinds keep their raw ELF names. It does not match demangledName, contains, regex, or other fields, and it is not an APK ZIP entry path filter; the so file is selected only by locator. initArray/finiArray items have no name, so non-empty namePrefix matches no items.\"\n  },\n  \"demangle\": {\n    \"type\": \"boolean\",\n    \"description\": \"When true, add demangledName for imports, symbols, relocations, and functions when C++ Itanium demangling succeeds. namePrefix still matches only name. This has no effect for entries, initArray, or finiArray. Pass false by default; use true when readable C++ symbols help interpretation.\"\n  },\n  \"limit\": {\n    \"type\": \"integer\",\n    \"description\": \"Page size. Pass 100 by default; valid range is 1..500.\"\n  }\n}\n");
            m6998.getJSONObject("properties").add("targetVersion", l.C23286.m33517("string", "Empty string starts an independent read. Copy the returned version for related calls and all cursor continuations. Metadata-preserving external changes may go undetected."));
            m6998.getJSONObject("properties").add("maxChars", l.C23624.m33953((int) net.zetetic.database.CursorWindow.DEFAULT_CURSOR_WINDOW_SIZE, "all data fields except locator"));
            jSONObject = l.C23286.m33523(m6998.getJSONObject("properties"), (java.lang.String) null);
            this.f75093 = jSONObject;
        }
        bin.mt.json.JSONObject m13102 = l.C6935.m13102(jSONObject);
        m13102.getJSONObject("properties").put("cursor", l.C23286.m33517("string", "Empty string starts a query. Copy the complete continue action arguments; keep target and filter unchanged. limit, maxChars and demangle may change; on a same-argument retry, replace that page instead of appending it. If you change allowed parameters, discard that page and all later results and follow the new continuation."));
        return m13102;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f75094;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "zip_entry locator.")).add("targetVersion", l.C23286.m33517("string", "Target version for this result. Copy unchanged for related calls and continuation in the same workspace/session. Metadata-preserving external changes may go undetected.")).add("incomplete", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Some requested scan or metadata records were skipped because they could not be processed. Normal pagination does not set this flag. false does not guarantee complete static-analysis coverage.")).add("warnings", l.C4674.m9591()).add("progress", l.C4674.m9593("Only itemKind=functions reports preparation progress; other kinds return null.")).add("filterHint", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("code", l.C23286.m33517("string", "Stable hint code, or empty string when no hint applies.")).add("message", l.C23286.m33517("string", "Short hint message, or empty string when no hint applies.")), "Null when no hint applies. name_prefix_not_applicable means this item kind has no name field, so a non-empty namePrefix matches nothing."))).add("items", l.C4963.m10062("type", "array", "description", "ELF items for the requested itemKind. functions uses observed symbol/FDE code ranges. neededLibraries items use {name}; sections and segments use the section shape; imports use the import shape; symbols and entries use the symbol shape. entries contain all loader-recognized ELF entry point records, including program, init, fini, and preinit entries when present, and use stable generated entryN names. initArray and finiArray use the .init_array/.fini_array pointer-slot shape, may describe the same lifecycle target with slot metadata, and have no name field. imports, symbols, and relocations may include demangledName and library=\"\" when ELF metadata does not identify a source shared library; entries always use an empty demangledName and library. relocations use the relocation shape.").add("items", bin.mt.json.JSON.object().add("anyOf", bin.mt.json.JSON.array().add(l.C8305.m15133(bin.mt.json.JSON.object(), "string", "Needed library name.", "name", "Needed shared library item.")).add(l.C8305.m15133(bin.mt.json.JSON.object().add("name", l.C23286.m33517("string", "Name.")).add("type", l.C23286.m33517("string", "Type.")).add("arch", l.C23286.m33517("string", "Architecture.")).add("virtualAddress", l.C23286.m33520("string", "Virtual address, or null.")).add("fileOffset", l.C23286.m33520("string", "ELF file offset within the zip_entry bytes, or null.")).add("size", l.C23286.m33517("integer", "File size.")).add("virtualSize", l.C23286.m33517("integer", "Virtual size.")).add("permissions", l.C23286.m33517("integer", "Permission bitset.")).add("flags", l.C23286.m33517("integer", "Flag bitset.")).add(com.alipay.sdk.m.t.e.m, l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this range is data.")), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this item is a segment.", "segment", "ELF section or segment item.")).add(l.C8305.m15133(bin.mt.json.JSON.object().add("name", l.C23286.m33517("string", "Import name.")).add("demangledName", l.C23286.m33517("string", "Best-effort C++ demangled import name when requested and different from name, otherwise empty string.")).add("library", l.C23286.m33517("string", "Source shared library name when ELF metadata identifies one, otherwise empty string.")).add("bind", l.C23286.m33517("string", "Binding.")).add("type", l.C23286.m33517("string", "Type.")).add("className", l.C23286.m33517("string", "ELF/analyzer class metadata when present. Ordinary Android ELF SO imports usually leave this empty; do not treat it as a Dex/Java class name.")).add("descriptor", l.C23286.m33517("string", "ELF/analyzer descriptor metadata when present. Ordinary Android ELF SO imports usually leave this empty; do not treat it as a Dex/Java method descriptor.")).add("ordinal", l.C23286.m33517("integer", "Ordinal.")).add("inSectionHeader", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the import is in a section header.")), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Always true for the imports itemKind because this list represents ELF imports; do not use it to infer the provider library.", "imported", "ELF import item.")).add(l.C8305.m15133(bin.mt.json.JSON.object().add("name", l.C23286.m33517("string", "Raw ELF symbol name, or a stable generated entryN name for an entries item.")).add("demangledName", l.C23286.m33517("string", "Best-effort C++ demangled symbol name when requested and different from name; always empty for entries.")).add("className", l.C23286.m33517("string", "ELF/analyzer class metadata when present. Ordinary Android ELF SO symbols usually leave this empty; do not treat it as a Dex/Java class name.")).add("library", l.C23286.m33517("string", "Source shared library name when ELF metadata identifies one, otherwise empty string.")).add("bind", l.C23286.m33517("string", "Binding.")).add("type", l.C23286.m33517("string", "Type.")).add("imported", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this item is imported.")).add("virtualAddress", l.C23286.m33520("string", "Virtual address, or null.")).add("fileOffset", l.C23286.m33520("string", "ELF file offset within the zip_entry bytes, or null.")).add("size", l.C23286.m33517("integer", "Symbol size.")), "integer", "Symbol bit width reported by ELF metadata.", "symbolBits", "ELF symbol or entry item.")).add(l.C8305.m15133(bin.mt.json.JSON.object().add("arrayName", l.C23286.m33517("string", ".init_array or .fini_array.")).add("arrayIndex", l.C23286.m33517("integer", "0-based item offset within the current itemKind view.")).add("slotVirtualAddress", l.C23286.m33520("string", "Array slot virtual address, or null.")).add("slotFileOffset", l.C23286.m33520("string", "Array slot ELF file offset within the zip_entry bytes, or null. Convert this 0x hex string to decimal before passing it as mt_apk_read_bytes.byteOffset.")).add("targetVirtualAddress", l.C23286.m33520("string", "Target function virtual address, or null. Prefer this for mt_apk_native_disassemble with addressKind=virtual when non-null.")).add("targetFileOffset", l.C23286.m33520("string", "Target function ELF file offset within the zip_entry bytes, or null. Use this for mt_apk_native_disassemble with addressKind=file_offset only when targetVirtualAddress is null.")).add("targetInstructionMode", l.C23286.m33517("string", "Instruction mode to pass to mt_apk_native_disassemble with targetVirtualAddress or targetFileOffset: auto, arm, or thumb.")), "integer", "Pointer slot size in bytes: 4 for ELF32, 8 for ELF64.", "pointerSize", "ELF init/fini array pointer slot. For disassembly use targetInstructionMode and stopAtSymbolBoundary=true. If both target addresses are null, read slotFileOffset with mt_apk_read_bytes and maxBytes=pointerSize.")).add(l.C8305.m15133(bin.mt.json.JSON.object().add("name", l.C23286.m33517("string", "Relocation name.")).add("demangledName", l.C23286.m33517("string", "Best-effort C++ demangled relocation name when requested and different from name, otherwise empty string.")).add("library", l.C23286.m33517("string", "Source shared library name when ELF metadata identifies one, otherwise empty string.")).add("type", l.C23286.m33517("integer", "Analyzer relocation category, not the architecture-specific ELF relocation code. Use numericType to identify ELF relocation semantics.")).add("numericType", l.C23286.m33517("integer", "Architecture-specific ELF relocation code, interpreted using the ELF architecture, such as R_AARCH64_RELATIVE.")).add("virtualAddress", l.C23286.m33520("string", "Virtual address, or null.")).add("fileOffset", l.C23286.m33520("string", "ELF file offset within the zip_entry bytes, or null.")).add("addend", l.C23286.m33517("integer", "Relocation addend.")).add("additive", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the relocation is additive.")), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the relocation is IFUNC.", "ifunc", "ELF relocation item.")).add(l.C4674.m9592()))));
        bin.mt.json.JSONObject m33956 = l.C23624.m33956("end", "limit", "maxChars", "scanLimit", "timeLimit");
        m33956.getJSONObject("properties").add("totalAvailableCount", l.C23286.m33520("integer", "Total items after applying namePrefix; zero means no items match that filter. For functions, null while preparing and otherwise the collected range count, not all real functions."));
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_native_list_items. One filtered ELF detail page. Read filterHint before interpreting an empty page; use nextActions to continue.", l.C23286.m33523(add.add("pagination", l.C23286.m33523(m33956.getJSONObject("properties"), (java.lang.String) null)), "One native ELF item list page; the requested itemKind determines the record shape."), l.C23286.m33518(l.C16165.m24858(true, false)), l.C23286.m33528("Continue actions deliver later pages; retry actions recover a rejected request; restart replaces all previous query results.", l.C23286.m33524(new l.C21913(null).mo611(), "mt_apk_native_list_items", "continue"), l.C23286.m33524(new l.C21913(null).mo611(), "mt_apk_native_list_items", "retry"), l.C23286.m33524(new l.C21913(null).mo611(), "mt_apk_native_list_items", "restart")));
        this.f75094 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, l.C16165.m24862(c12385, true, false), c12385.f42059);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m32087(final l.C18088 c18088, final boolean z, final bin.mt.json.JSONValue jSONValue, final bin.mt.json.JSONObject jSONObject, final int i) {
        if (c18088.f61426 < 0) {
            if (z) {
                throw m32083(jSONValue);
            }
            throw m32080();
        }
        l.C8731 c8731 = this.f75090;
        l.InterfaceC14201 m15546 = c8731.m15546();
        try {
            l.C1611 c1611 = new l.C1611((bin.mt.json.JSONObject) c8731.m15550(c18088.f61430, new l.InterfaceC12322() { // from class: l.᩷ۤ᩻
                @Override // l.InterfaceC12322
                /* renamed from: ᩳ */
                public final java.lang.Object mo1512(l.C15194 c15194, l.C16250 c16250) {
                    final l.C18088 c180882 = c18088;
                    java.lang.String str = c180882.f61433;
                    final int m25103 = c16250.m25103(c15194, str);
                    final boolean z2 = z;
                    final bin.mt.json.JSONValue jSONValue2 = jSONValue;
                    if (z2) {
                        l.C10441.m17786(m25103, jSONValue2.asString(), c180882.f61430, str);
                    }
                    final l.C21913 c21913 = l.C21913.this;
                    l.C10906 c10906 = c21913.f75092;
                    java.lang.String str2 = c180882.f61433;
                    java.lang.String str3 = c180882.f61428;
                    final bin.mt.json.JSONObject jSONObject2 = jSONObject;
                    java.lang.String m9594 = l.C4674.m9594(jSONObject2);
                    final int i2 = i;
                    l.InterfaceC3724 interfaceC3724 = new l.InterfaceC3724() { // from class: l.᩹ۤ᩻
                        @Override // l.InterfaceC3724
                        /* renamed from: ᩳ */
                        public final java.lang.Object mo4526(l.C16651 c16651, java.lang.String str4) {
                            int i3;
                            int i4;
                            bin.mt.json.JSONObject jSONObject3;
                            l.C18088 c180883;
                            int i5;
                            bin.mt.json.JSONObject jSONObject4;
                            int i6;
                            int i7;
                            int i8;
                            java.lang.String str5;
                            l.C11856 c11856;
                            bin.mt.json.JSONObject jSONObject5;
                            int i9;
                            bin.mt.json.JSONArray jSONArray;
                            java.lang.String str6;
                            int i10;
                            l.C18088 c180884;
                            int i11;
                            l.C16651 c166512 = c16651;
                            l.C21913 c219132 = l.C21913.this;
                            boolean z3 = z2;
                            l.C18088 c180885 = c180882;
                            bin.mt.json.JSONValue jSONValue3 = jSONValue2;
                            bin.mt.json.JSONObject jSONObject6 = jSONObject2;
                            int i12 = m25103;
                            int i13 = i2;
                            if (!z3 || !c180885.f61433.isEmpty() || (c180885.f61432 == c166512.f56636 && c180885.f61434 == c166512.f56635)) {
                                java.lang.String jSONValue4 = bin.mt.json.JSON.object().add("query", l.C23624.m33958(jSONObject6, "cursor", "limit", "maxChars", "targetVersion")).add("version", str4).add("revision", i12).add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, c166512.f56637).add("modified", c166512.f56632.mo6730()).add("entrySize", c166512.f56636).add("entryCrc", c166512.f56635).toString();
                                if (!z3) {
                                    c219132.f75091.m12995(jSONValue4);
                                }
                                bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
                                bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("targetVersion", str4).add("incomplete", false).add("warnings", bin.mt.json.JSON.array());
                                bin.mt.json.JSONValue jSONValue5 = bin.mt.json.JSON.NULL;
                                bin.mt.json.JSONObject add2 = add.add("progress", jSONValue5);
                                if (("initArray".equals(c180885.f61427) || "finiArray".equals(c180885.f61427)) && !c180885.f61431.isEmpty()) {
                                    i3 = i13;
                                    jSONValue5 = l.C4963.m10062("code", "name_prefix_not_applicable", "message", "This itemKind has no name field, so a non-empty namePrefix filters out every item; retry with namePrefix=\"\" to read the list.");
                                } else {
                                    i3 = i13;
                                }
                                bin.mt.json.JSONObject add3 = add2.add("filterHint", jSONValue5).add("items", array);
                                int m33950 = l.C23624.m33950(add3);
                                int i14 = c180885.f61426;
                                int i15 = c180885.f61437;
                                java.lang.String str7 = "limit";
                                int i16 = m33950;
                                int i17 = i14;
                                while (array.size() < c180885.f61436 && (i15 < 0 || i17 < i15)) {
                                    l.C6829 c6829 = c219132.f75091;
                                    synchronized (c6829) {
                                        c6829.m12994();
                                        c11856 = (l.C11856) c6829.f23596.get(jSONValue4);
                                        if (c11856 == null || ((i15 >= 0 && i15 != c11856.f40575) || i17 < (i11 = c11856.f40577))) {
                                            jSONObject5 = jSONObject6;
                                            i4 = i12;
                                            i9 = i16;
                                        } else {
                                            i9 = i16;
                                            jSONObject5 = jSONObject6;
                                            i4 = i12;
                                            if (i17 < i11 + c11856.f40579.size()) {
                                                c11856.f40578 = android.os.SystemClock.elapsedRealtime();
                                            }
                                        }
                                        c11856 = null;
                                    }
                                    if (c11856 == null) {
                                        int m12992 = c219132.f75091.m12992(c180885.f61436 - array.size(), jSONValue4);
                                        java.lang.String str8 = c166512.f56637;
                                        try {
                                            l.C5437 c5437 = c219132.f75095;
                                            java.lang.String str9 = c180885.f61427;
                                            java.lang.String str10 = c180885.f61431;
                                            boolean z4 = c180885.f61429;
                                            c5437.getClass();
                                            l.C4778 m17914 = l.C10524.m17914(str8, str9, str10, z4, i17, m12992, i15);
                                            jSONObject3 = add3;
                                            i8 = i9;
                                            jSONArray = array;
                                            str6 = jSONValue4;
                                            i10 = i3;
                                            c180884 = c180885;
                                            i6 = i17;
                                            l.C21913.m32085(c180885, m17914, i17, m12992, i15, z3, jSONValue3);
                                            c11856 = c219132.f75091.m12993(str6, m17914);
                                        } catch (java.lang.IllegalArgumentException unused) {
                                            if (z3) {
                                                throw l.C21913.m32083(jSONValue3);
                                            }
                                            throw l.C21913.m32080();
                                        } catch (java.lang.RuntimeException unused2) {
                                            throw l.C12385.m20275("NATIVE_ANALYZER_FAILED", "Native ELF analysis failed.");
                                        }
                                    } else {
                                        jSONObject3 = add3;
                                        jSONArray = array;
                                        str6 = jSONValue4;
                                        i10 = i3;
                                        i8 = i9;
                                        c180884 = c180885;
                                        i6 = i17;
                                    }
                                    i15 = c11856.f40575;
                                    if (i6 < i15) {
                                        l.C18320 c18320 = (l.C18320) c11856.f40579.get(i6 - c11856.f40577);
                                        i16 = c18320.f62171 + (!jSONArray.isEmpty()) + i8;
                                        if (i16 > i10) {
                                            if (jSONArray.isEmpty()) {
                                                int i18 = i10;
                                                l.C18088 c180886 = c180884;
                                                bin.mt.json.JSONObject put = new bin.mt.json.JSONObject(jSONObject5).put("targetVersion", str4).put("cursor", l.C21913.m32082(c180884, i15, c16651, i4, i6, str4));
                                                l.C12385 m9595 = l.C4674.m9595("mt_apk_native_list_items", put, i16, i8 > i18);
                                                int i19 = i8 + c18320.f62169;
                                                if (i16 <= 131072 || !c180886.f61429 || i19 > 131072) {
                                                    throw m9595;
                                                }
                                                throw m9595.m20282(bin.mt.json.JSON.array().add(l.C14647.m23066("mt_apk_native_list_items", "retry", "Retry without demangled names.", put.put("demangle", false).put("maxChars", java.lang.Math.max(128, i19)))));
                                            }
                                            str7 = "maxChars";
                                        } else {
                                            int i20 = i10;
                                            l.C18088 c180887 = c180884;
                                            bin.mt.json.JSONArray jSONArray2 = jSONArray;
                                            jSONArray2.add(c18320.f62170);
                                            int i21 = i6 + 1;
                                            array = jSONArray2;
                                            jSONObject6 = jSONObject5;
                                            i3 = i20;
                                            c180885 = c180887;
                                            add3 = jSONObject3;
                                            i17 = i21;
                                            jSONValue4 = str6;
                                            i12 = i4;
                                            c166512 = c16651;
                                        }
                                    }
                                    i5 = i10;
                                    i7 = i15;
                                    c180883 = c180884;
                                    str5 = str7;
                                    jSONObject4 = jSONObject5;
                                }
                                jSONObject3 = add3;
                                jSONObject4 = jSONObject6;
                                i4 = i12;
                                i8 = i16;
                                i5 = i3;
                                int i22 = i17;
                                c180883 = c180885;
                                i6 = i22;
                                i7 = i15;
                                str5 = "limit";
                                if (i8 > i5) {
                                    throw l.C4674.m9595("mt_apk_native_list_items", new bin.mt.json.JSONObject(jSONObject4).put("targetVersion", str4).put("cursor", l.C21913.m32082(c180883, i7, c16651, i4, i6, str4)), i8, true);
                                }
                                boolean z5 = i6 < i7;
                                bin.mt.json.JSONObject jSONObject7 = jSONObject3;
                                jSONObject7.add("locator", c180883.f61435).add("pagination", l.C23624.m33954(str5, z5).add("totalAvailableCount", i7));
                                bin.mt.json.JSONArray array2 = bin.mt.json.JSON.array();
                                if (z5) {
                                    array2.add(l.C14647.m23066("mt_apk_native_list_items", "continue", "Continue the ELF item list.", l.C6935.m13101(c180883.f61436, l.C21913.m32082(c180883, i7, c16651, i4, i6, str4)).put("targetVersion", str4)));
                                }
                                return l.C2329.m5276(jSONObject7, array2);
                            }
                            throw l.C21913.m32083(jSONValue3);
                        }
                    };
                    c10906.getClass();
                    return (bin.mt.json.JSONObject) l.C10906.m18488(c15194, c16250, str2, str3, m9594, interfaceC3724);
                }
            }));
            m15546.close();
            return c1611;
        } catch (java.lang.Throwable th) {
            try {
                m15546.close();
            } catch (java.lang.Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m32085(l.C18088 c18088, l.C4778 c4778, int i, int i2, int i3, boolean z, bin.mt.json.JSONValue jSONValue) {
        java.lang.String str;
        int i4;
        java.lang.String str2 = c18088.f61427;
        java.lang.String str3 = c4778.f16832;
        int i5 = c4778.f16831;
        int i6 = c4778.f16828;
        java.util.List<l.InterfaceC5496> list = c4778.f16830;
        if (!str2.equals(str3) || i5 != i || c4778.f16829 != i2 || i6 < 0 || list.size() > i2 || i5 < 0) {
            throw l.C16165.m24864();
        }
        if (i5 > i6) {
            if (z) {
                throw m32083(jSONValue);
            }
            throw m32080();
        } else if (i3 >= 0 && i6 != i3) {
            throw l.C16165.m24864();
        } else {
            int i7 = ((i5 + list.size()) > i6 ? 1 : ((i5 + list.size()) == i6 ? 0 : -1));
            if (i7 > 0) {
                throw l.C16165.m24864();
            }
            if (i7 < 0 && list.size() < i2) {
                throw l.C16165.m24864();
            }
            for (l.InterfaceC5496 interfaceC5496 : list) {
                if (interfaceC5496 instanceof l.C1905) {
                    str = ((l.C1905) interfaceC5496).f6498;
                } else if (interfaceC5496 instanceof l.C17346) {
                    str = ((l.C17346) interfaceC5496).f59142;
                } else {
                    str = interfaceC5496 instanceof l.C22735 ? ((l.C22735) interfaceC5496).f77473 : null;
                }
                if (str != null && str.length() > 4096) {
                    throw l.C16165.m24864();
                }
                if (interfaceC5496 instanceof l.C23453) {
                    l.C23453 c23453 = (l.C23453) interfaceC5496;
                    if (c23453.f80810 < 0 || ((i4 = c23453.f80807) != 4 && i4 != 8)) {
                        throw l.C16165.m24864();
                    }
                    java.lang.String str4 = c23453.f80805;
                    if (!"auto".equals(str4) && !"arm".equals(str4) && !"thumb".equals(str4)) {
                        throw l.C16165.m24864();
                    }
                }
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m32082(l.C18088 c18088, int i, l.C16651 c16651, int i2, int i3, java.lang.String str) {
        java.lang.String str2 = c18088.f61430;
        java.lang.String str3 = c18088.f61433;
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("targetVersion", str).add("locator", c18088.f61435).add("itemKind", c18088.f61427).add("namePrefix", c18088.f61431);
        java.lang.String str4 = c18088.f61433;
        return l.C10441.m17783("native_items", str2, str3, i2, add.add("entrySize", str4.isEmpty() ? c16651.f56636 : 0L).add("entryCrc", str4.isEmpty() ? c16651.f56635 : 0L).add("totalCount", i).add("recommendedLimit", c18088.f61436).add("limitMax", 500), bin.mt.json.JSON.object().add("offset", i3));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m32081(bin.mt.json.JSONObject jSONObject, l.C13314 c13314) {
        int i = c13314.f44944;
        bin.mt.json.JSONValue jSONValue = jSONObject.get("limit");
        if (jSONValue == null || !jSONValue.isNumber()) {
            throw l.C12385.m20279("Invalid limit", "limit", jSONValue, bin.mt.json.JSON.array("1.." + i), (bin.mt.json.JSONObject) null);
        }
        try {
            int m6903 = l.C3174.m6903(jSONValue);
            if (m6903 < 1 || m6903 > i) {
                bin.mt.json.JSONValue value = bin.mt.json.JSON.value(m6903);
                throw l.C12385.m20279("Invalid limit", "limit", value, bin.mt.json.JSON.array("1.." + i), (bin.mt.json.JSONObject) null);
            }
            return m6903;
        } catch (java.lang.RuntimeException unused) {
            throw l.C12385.m20279("Invalid limit", "limit", jSONValue, bin.mt.json.JSON.array("1.." + i), (bin.mt.json.JSONObject) null);
        }
    }

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m32080() {
        return l.C12385.m20279("Invalid offset", "cursor", (bin.mt.json.JSONValue) null, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", "<cursor>"));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m32083(bin.mt.json.JSONValue jSONValue) {
        return l.C12385.m20279("Invalid cursor", "cursor", jSONValue, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", "<cursor>"));
    }
}
