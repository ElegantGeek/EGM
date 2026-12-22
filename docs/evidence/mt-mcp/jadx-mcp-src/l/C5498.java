package l;
/* compiled from: H7AC */
/* renamed from: l.ۚܰ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C5498 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f19297;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final boolean f19298;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f19299;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f19300;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_search_structured";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Search Structured APK Content";
    }

    public C5498(l.C8731 c8731, boolean z) {
        this.f19299 = c8731;
        this.f19298 = z;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩵ */
    public final l.AbstractC18849 mo10871() {
        return new l.C5498(this.f19299, false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return (this.f19298 ? "Search decoded AXML, DEX, resources and native metadata." : "Search decoded AXML, DEX and resources.").concat(" Use mt_apk_search_text or mt_apk_search_bytes for ordinary file contents and path filtering. Start with target=overview, query.patternType=literal, query.caseSensitive=false, query.matchMode=contains, prefix=\"\", includeMatchOffsets=false, limit=50 and snippetMaxChars=240. Read notSearchedTargets and filterHint before treating zero hits as absence. Choose a specific target for content outside overview; see target and prefix for scope rules. Narrow query or prefix to reduce scan work.");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r0v7, types: [java.lang.Object, l.ܶۧ᩻] */
    /* JADX WARN: Type inference failed for: r2v3, types: [java.lang.Object, l.ܶۧ᩻] */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C1611 c1611;
        bin.mt.json.JSONObject m13100 = l.C6935.m13100(jSONObject);
        java.lang.String string = m13100.getString("workspaceId", "");
        java.lang.String string2 = m13100.getString("editSessionId", "");
        l.C8731 c8731 = this.f19299;
        l.C13314 m13104 = l.C6935.m13104(jSONObject, "search", string, string2, c8731);
        try {
            if (m13104 != null) {
                c1611 = m11021(m13104, jSONObject, (l.C15468) new java.lang.Object());
            } else {
                l.C1189 m19284 = l.C11603.m19284(m13100);
                l.C23603 m11130 = l.C5646.m11130(m13100.getString("target", ""));
                l.C1611 m11022 = m11022(l.C11603.m19353(m19284, c8731.m15544(m19284.f4441)), (l.C15468) new java.lang.Object(), (java.lang.String) null);
                m11130.close();
                int i = l.C16904.f57784;
                c1611 = m11022;
            }
            l.C6935.m13106(c1611, "mt_apk_search_structured", jSONObject);
            return c1611;
        } finally {
            int i2 = l.C16904.f57784;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f19300;
        if (jSONObject == null) {
            jSONObject = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass the id returned by mt_apk_session_create to search the edited session; pass an empty string to search the base workspace.\"\n  },\n  \"target\": {\n    \"type\": \"string\",\n    \"enum\": [\n      \"overview\",\n      \"axml\",\n      \"resource_table_names\",\n      \"resource_table_values\",\n      \"resource_table_file_paths\",\n      \"dex_names\",\n      \"dex_strings\",\n      \"dex_string_members\",\n      \"smali\"\n    ],\n    \"description\": \"Search target. Use overview when the target is unknown; it searches decoded AXML, resource ids/names/decoded values, dex names, and dex strings when available, but not smali or the dedicated resource_table_file_paths target. See notSearchedTargets for the full list. Use axml for decoded AXML text, resource_table_names for resource ids/names, resource_table_values for decoded resource values, resource_table_file_paths only when specifically looking for resource values that point to APK ZIP entry paths, dex_names for class/field/method names, dex_strings for dex string values/literals grouped by class, dex_string_members for dex string values/literals grouped by field or method, and smali for disassembled class text. dex_strings and dex_string_members do not search the entire DEX string pool or symbol names/signatures unless they occur as string values; use dex_names for names and smali for signatures.\"\n  },\n  \"query\": {\n    \"type\": \"object\",\n    \"properties\": {\n      \"pattern\": {\"type\":\"string\", \"description\":\"With patternType=literal, the JSON string value after decoding should be the text you want to match. Use standard JSON string escaping in the request. Regex metacharacters are ordinary characters in literal mode. The pattern must be non-empty. To search by resource ID, use literal with the full ID in the form 0x followed by eight hex digits. Resource IDs are case-insensitive.\"},\n      \"patternType\": {\"type\":\"string\", \"enum\":[\"literal\",\"regex\"], \"description\":\"Use literal for plain text (recommended). Use regex for regular expressions.\"},\n      \"caseSensitive\": {\"type\":\"boolean\", \"description\":\"Controls case sensitivity for text matching in query.pattern. See prefix for its matching rules.\"},\n      \"matchMode\": {\"type\":\"string\", \"enum\":[\"contains\",\"exact\"], \"description\":\"Use contains to find a match within a value. Use exact to match the whole value. For smali, use contains. To filter DEX classes by package, use prefix. For contains matches confined to a DEX class's package name, include . or / in a literal pattern, or \\\\. or / in a regex.\"}\n    },\n    \"required\": [\"pattern\",\"patternType\",\"caseSensitive\",\"matchMode\"],\n    \"additionalProperties\": false\n  },\n  \"prefix\": {\n    \"type\": \"string\",\n    \"description\": \"Required candidate prefix filter; pass \\\"\\\" for no filter. overview requires \\\"\\\". For axml, this is an APK ZIP entry path prefix like res/layout/. For resource_table_* targets, match resource locator targets like 0x7f010000, type/name, or name; only 0x resource ids are case-insensitive. For dex_names, dex_strings, dex_string_members, and smali, this is a dex class owner prefix; pass a Java package, slash prefix, L-prefix, or full descriptor.\"\n  },\n  \"includeMatchOffsets\": {\n    \"type\": \"boolean\",\n    \"description\": \"When true, include hit.matchOffsets and matchedStrings[].matchOffsets. Offsets are zero-based UTF-16 positions in the original searched candidate, with end exclusive. Each text preview has a textStartOffset; subtract it from start/end to locate the match within the preview. Long matches may extend beyond the preview. Name candidates may use decoded or normalized aliases, so offsets are not byte offsets or edit ranges. Pass false normally, or true to inspect exact match spans.\"\n  },\n  \"limit\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum hits on this page. Recommended value is 50; maximum 200 is enforced at runtime.\"\n  },\n  \"snippetMaxChars\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum snippet length per hit. Recommended value is 240; maximum 1000 is enforced at runtime. Use 0 to disable snippets.\"\n  }\n}\n");
            bin.mt.json.JSONObject jSONObject2 = jSONObject.getJSONObject("properties");
            bin.mt.json.JSONObject jSONObject3 = jSONObject2.getJSONObject("target");
            if (this.f19298) {
                jSONObject3.getJSONArray("enum").add("native_symbols").add("native_strings");
                m11019(jSONObject3, " Use native_symbols for raw and C++ demangled ELF import/symbol/relocation names plus raw entry names in lib/**/*.so, and native_strings for printable strings reported from ELF files.");
                m11019(jSONObject2.getJSONObject("prefix"), " For native_symbols and native_strings, this is the SO ZIP entry path prefix such as lib/arm64-v8a/; it is not a symbol or string text prefix.");
                m11019(jSONObject2.getJSONObject("includeMatchOffsets"), " Use data.hits[i].hit.nativeLocation.name as the raw native namePrefix source.");
                m11019(jSONObject2.getJSONObject("snippetMaxChars"), " For native hits, snippet is readable context only; data.hits[i].hit.nativeLocation remains available for follow-up parameters even when snippets are disabled or suppressed.");
            }
            this.f19300 = jSONObject;
        }
        return l.C6935.m13102(jSONObject);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m11019(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        jSONObject.put("description", jSONObject.getString("description") + str);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, bin.mt.json.JSON.NULL, l.C21301.m31175(c12385.f42059));
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f19297;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject mo611 = mo611();
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("type", "array");
        boolean z = this.f19298;
        bin.mt.json.JSONObject add2 = add.add("description", "Current page search hits. Reuse the request workspaceId/editSessionId for follow-up calls. For dex_class/dex_method logic, first use mt_apk_dex_read_pseudocode; use mt_apk_read_text for exact Smali, editing, or when pseudocode is unavailable or insufficient. Read dex_field, axml and ordinary text with mt_apk_read_text; use mt_apk_read_bytes for binary entries. For a class outline, pass the locator to mt_apk_dex_read_class_outline. For resource values, call mt_apk_resource_read: copy locator to reads[].locator and hit.variant to reads[].variant. For incoming references, use mt_apk_dex_xref for DEX locators or mt_apk_resource_xref for resources.".concat(z ? " For native hits, use hit.nativeLocation for mt_apk_native_list_items, mt_apk_native_xref or mt_apk_read_bytes arguments; snippet is readable context only." : ""));
        bin.mt.json.JSONObject add3 = bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Copy this complete locator unchanged to the selected follow-up tool. DEX members include full Smali references.".concat(z ? " For native hits the locator identifies the containing SO zip_entry." : ""))).add("searchScope", l.C23286.m33517("string", "Search scope that produced this hit."));
        bin.mt.json.JSONArray add4 = bin.mt.json.JSON.array().add(l.C23286.m33523(bin.mt.json.JSON.object().add("kind", l.C23286.m33529("Hit kind.", "dex_class_name", "dex_field_name", "dex_method_name")).add("matchKind", l.C23286.m33520("string", "What part of the candidate matched, or null when unavailable.")).add("matchOffsets", l.C23286.m33516(l.C21301.m31176())), "DEX name hit.")).add(l.C23286.m33523(bin.mt.json.JSON.object().add("kind", l.C23286.m33529("Hit kind.", "axml_text", "smali_text")).add("matchKind", l.C23286.m33520("string", "What part of the candidate matched, or null when unavailable.")).add("snippet", l.C23286.m33520("string", "Bounded readable preview, or null when disabled or omitted by the preview budget.")).add("line", l.C23286.m33517("integer", "0-based line containing the match.")).add("column", l.C23286.m33517("integer", "0-based column containing the match.")).add("matchOffsets", l.C23286.m33516(l.C21301.m31176())), "Decoded AXML or Smali text hit.")).add(l.C23286.m33523(bin.mt.json.JSON.object().add("kind", l.C23286.m33529("Hit kind.", "resource_table_name")).add("matchKind", l.C23286.m33520("string", "What part of the candidate matched, or null when unavailable.")).add("type", l.C23286.m33517("string", "Resource table type name.")).add("name", l.C23286.m33517("string", "Resource entry name.")).add("matchField", l.C23286.m33529("Matched resource field.", "resource_id", "name")).add("matchOffsets", l.C23286.m33516(l.C21301.m31176())), "Resource table id or name hit.")).add(l.C23286.m33523(bin.mt.json.JSON.object().add("kind", l.C23286.m33529("Hit kind.", "resource_table_value")).add("matchKind", l.C23286.m33520("string", "What part of the candidate matched, or null when unavailable.")).add("type", l.C23286.m33517("string", "Resource table type name.")).add("name", l.C23286.m33517("string", "Resource entry name.")).add("variant", l.C23286.m33520("string", "Variant containing the matched value, or null.")).add("valueKind", l.C21301.m31179("Top-level resource value kind, or null.")).add("valueSnippet", l.C23286.m33520("string", "Matched resource value preview up to 300 chars, or null.")).add("styled", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the matched resource value is styled text.")).add("truncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether valueSnippet was truncated.")).add("matchField", l.C23286.m33521("Matched resource field, or null.", "resource_id", "name", com.alipay.sdk.m.u0.b.d, "styledText", "file_path")).add("fileLocator", l.C23286.m33520("string", "Matched file locator, or null.")).add("targetLocator", l.C23286.m33520("string", "Matched target resource locator, or null.")).add("itemKey", l.C23286.m33520("string", "Item key for item value hits, or null.")).add("itemValueKind", l.C21301.m31179("Item value kind for item value hits, or null.")).add("itemKeyLocator", l.C23286.m33520("string", "Item key resource locator, or null.")).add("matchOffsets", l.C23286.m33516(l.C21301.m31176())), "Resource table value hit.")).add(l.C8305.m15133(bin.mt.json.JSON.object().add("kind", l.C23286.m33529("Hit kind.", "dex_string_matches")).add("matchKind", l.C23286.m33520("string", "What part of the candidate matched, or null when unavailable.")).add("snippet", l.C23286.m33520("string", "Bounded readable preview, or null when disabled or omitted by the preview budget.")).add("matchOffsets", l.C23286.m33516(l.C21301.m31176())).add("matchCount", l.C23286.m33517("integer", "Total dex string match count for this locator.")).add("matchedStrings", l.C4963.m10062("type", "array", "description", "Bounded dex_string match previews.").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, l.C23286.m33520("string", "Continuous window of the original matched string, limited to 120 Unicode code points.")).add("textStartOffset", l.C23286.m33517("integer", "Zero-based UTF-16 start offset of text in the original string.")).add("textTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether text omits any part of the original string.")).add("matchOffsets", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("start", l.C23286.m33517("integer", "Inclusive match start in the original string.")).add("end", l.C23286.m33517("integer", "Exclusive match end in the original string; may extend beyond the text preview when truncated.")), "Matched dex string offsets when includeMatchOffsets=true. Zero-based UTF-16 positions in the original string; subtract the containing item's textStartOffset to locate the match within its text preview."))), "One matched dex string preview."))), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether matchedStrings was truncated.", "matchedStringsTruncated", "Dex string matches grouped by one class, field, or method locator."));
        if (z) {
            bin.mt.json.JSONObject add5 = bin.mt.json.JSON.object().add("kind", l.C23286.m33529("Hit kind.", "native_symbol_name")).add("matchKind", l.C23286.m33529("Matched ELF name field. Its prefix equals nativeLocation.itemKind; entries only use the raw entries.name field.", "imports.name", "imports.demangledName", "symbols.name", "symbols.demangledName", "entries.name", "relocations.name", "relocations.demangledName")).add("snippet", l.C23286.m33520("string", "Bounded readable preview, or null when disabled or omitted by the preview budget.")).add("matchOffsets", l.C23286.m33516(l.C21301.m31176()));
            bin.mt.json.JSONObject add6 = bin.mt.json.JSON.object().add("itemKind", l.C23286.m33529("ELF list containing this raw name. Copy it to mt_apk_native_list_items.itemKind.", "imports", "symbols", "entries", "relocations")).add("name", l.C23286.m33517("string", "Non-empty raw ELF name. Copy it to mt_apk_native_list_items.namePrefix; that tool has no name parameter.")).add("demangledName", l.C23286.m33517("string", "Readable C++ name when available; entries always use an empty string.")).add("imported", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the symbol is imported. imports always use true; relocations use false."));
            l.C21301.m31181(add6, "Symbol byte size when known; 0 for imports, relocations, or unknown. It is not a guaranteed function boundary.");
            bin.mt.json.JSONArray add7 = add4.add(l.C23286.m33523(add5.add("nativeLocation", l.C23286.m33523(add6, "Structured native symbol follow-up values. xrefAddressKind and xrefAddress are either both non-null or both null; copy both to mt_apk_native_xref when present. For functions use scanKind=both and referenceKinds=[\"call\",\"jump\",\"data\"]. ARM32 errors may provide thumb/arm retry actions. Imports may lack an xref address; inspect same-name relocations or non-imported symbols. Relocation references concern the slot, not a complete caller graph.")), "Native ELF symbol-like name hit with structured follow-up values."));
            bin.mt.json.JSONObject add8 = bin.mt.json.JSON.object().add("kind", l.C23286.m33529("Hit kind.", "native_string")).add("matchKind", l.C23286.m33529("Matched native string field.", "strings.text")).add("snippet", l.C23286.m33520("string", "Bounded readable preview, or null when disabled or omitted by the preview budget.")).add("matchOffsets", l.C23286.m33516(l.C21301.m31176()));
            bin.mt.json.JSONObject object2 = bin.mt.json.JSON.object();
            l.C21301.m31181(object2, "ELF string byte length when known, otherwise 0.");
            add7.add(l.C23286.m33523(add8.add("nativeLocation", l.C23286.m33523(object2, "Structured native string follow-up values. xrefAddressKind and xrefAddress are either both non-null or both null; copy both to mt_apk_native_xref when present, with scanKind=data, referenceKinds=[\"data\"], and instructionMode=auto. Alternatively use readBytesByteOffset with mt_apk_read_bytes.")), "Native ELF printable string hit with structured follow-up values."));
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_search_structured. Search hits and coverage information. While data.pagination.hasMore=true, follow the purpose=continue action, including after empty pages.", l.C23286.m33523(object.add("hits", add2.add("items", l.C23286.m33523(add3.add("hit", bin.mt.json.JSON.object().add("description", "Search hit details selected by hit.kind. Each branch contains only fields that apply to that hit kind.").add("anyOf", add4)), "One search hit. locator is the follow-up read target; hit contains fields for the specific hit.kind."))).add("filterHint", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("code", l.C23286.m33517("string", "Stable hint code, or empty string when no hint applies.")).add("message", l.C23286.m33517("string", "Short hint message, or empty string when no hint applies.")), z ? "Null when no hint applies. native_prefix_no_so_candidates means the SO path prefix matched no candidate." : "Null when no hint applies."))).add("notSearchedTargets", l.C4963.m10062("type", "array", "description", "Public mt_apk_search_structured target values not searched by target=overview. Empty for non-overview searches. This is a coverage hint, not an error list.").add("items", l.C23286.m33517("string", "A public mt_apk_search_structured target value to call explicitly when needed."))).add("skippedScopes", l.C4963.m10062("type", "array", "description", "Scopes skipped because a partial search error did not fail the whole overview search.").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add("searchScope", l.C23286.m33517("string", "Skipped search scope.")).add("code", l.C23286.m33517("string", "Business error code for this skipped scope.")), "string", "Human-readable skipped scope message.", "message", "One skipped search scope error."))).add("pagination", l.C23286.m33516(l.C6935.m13103(false))), "Successful mt_apk_search_structured data."), l.C23286.m33518(l.C4806.m9751()), l.C23286.m33528("Executable continue or retry actions; copy arguments directly.", l.C23286.m33524(mo611, "mt_apk_search_structured", "continue"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        this.f19297 = m33526;
        return m33526;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m11021(l.C13314 c13314, bin.mt.json.JSONObject jSONObject, l.C15468 c15468) {
        java.lang.String str;
        java.lang.String str2;
        l.C10800 c10800;
        l.C13314 c133142 = c13314;
        l.C1189 m19284 = l.C11603.m19284(l.C6935.m13100(jSONObject));
        l.C10800 m2779 = m19284.m2779();
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        java.lang.String str3 = m19284.f4442;
        bin.mt.json.JSONObject add = object.add("target", str3).add("query", m19284.f4435);
        l.C14265 c14265 = m19284.f4439;
        l.C6935.m13105(add.add("queryType", c14265.f47599).add("caseSensitive", c14265.f47603).add("matchMode", c14265.f47600).add("includeMatchOffsets", m19284.f4438).add("snippetMaxChars", m19284.f4443).add("zipEntryPrefix", m19284.m2778()).add("resourcePrefix", ("resource_table_names".equals(str3) || "resource_table_values".equals(str3) || "resource_table_file_paths".equals(str3)) ? l.C11603.m19282(m19284.f4436) : null).add("classPrefixMode", m2779.f37578).add("classPrefix", m2779.f37577), c133142);
        java.lang.String string = jSONObject.getString("workspaceId", null);
        java.lang.String str4 = "";
        java.lang.String string2 = jSONObject.getString("editSessionId", "");
        bin.mt.json.JSONObject jSONObject2 = c133142.f44942;
        java.lang.String m19286 = l.C11603.m19286(jSONObject2, "query");
        java.lang.String m192862 = l.C11603.m19286(jSONObject2, "matchMode");
        java.lang.String str5 = "classPrefix";
        java.util.ArrayList m19346 = l.C11603.m19346(l.C11603.m19295(jSONObject2, "scopes"), false, false, false);
        if (!this.f19298 && (m19346.contains("native_symbol") || m19346.contains("native_string"))) {
            throw l.C12385.m20279("This cursor requires native search. Restart with an empty cursor.", "cursor", jSONObject.get("cursor"), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", ""));
        }
        if ("exact".equals(m192862)) {
            java.util.Iterator it = m19346.iterator();
            while (it.hasNext()) {
                java.util.Iterator it2 = it;
                java.lang.String str6 = str4;
                if ("smali".equals((java.lang.String) it.next())) {
                    throw l.C12385.m20279("matchMode=exact is invalid for smali scope", "matchMode", bin.mt.json.JSON.value(m192862), bin.mt.json.JSON.array("contains"), bin.mt.json.JSON.object().add("scopes", bin.mt.json.JSON.array("smali")).add("matchMode", "contains"));
                }
                str4 = str6;
                it = it2;
            }
        }
        java.lang.String str7 = str4;
        int m19291 = l.C11603.m19291(jSONObject, "limit");
        l.C11603.m19355(m19291, 1, c133142.f44944, "limit");
        if (!jSONObject2.contains("includeSnippet")) {
            throw l.C11603.m19367("includeSnippet");
        }
        boolean m19361 = l.C11603.m19361(jSONObject2, "includeSnippet");
        if (!jSONObject2.contains("snippetMaxChars")) {
            throw l.C11603.m19367("snippetMaxChars");
        }
        int m19330 = l.C11603.m19330(0, jSONObject2, "snippetMaxChars");
        l.C11603.m19355(m19330, 0, 1000, "snippetMaxChars");
        if (!jSONObject2.contains("explicitScopes")) {
            throw l.C11603.m19367("explicitScopes");
        }
        boolean m193612 = l.C11603.m19361(jSONObject2, "explicitScopes");
        bin.mt.json.JSONValue jSONValue = jSONObject.get("cursor");
        java.lang.String m19314 = l.C11603.m19314(jSONObject2, "target");
        int i = m19330;
        if (m19314 != null) {
            java.lang.String[] strArr = l.C11603.f39899;
            str = "<cursor>";
            int i2 = 0;
            while (i2 < 11) {
                if (strArr[i2].equals(m19314)) {
                    str2 = m19314;
                } else {
                    i2++;
                    c133142 = c13314;
                    i = i;
                    str5 = str5;
                }
            }
            throw l.C12385.m20279("Invalid cursor", "cursor", jSONValue, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", str));
        }
        if (!m193612) {
            str7 = "overview";
        }
        str = "<cursor>";
        str2 = str7;
        if (!jSONObject2.contains("includeMatchOffsets")) {
            throw l.C11603.m19367("includeMatchOffsets");
        }
        boolean m193613 = l.C11603.m19361(jSONObject2, "includeMatchOffsets");
        java.lang.String m193142 = l.C11603.m19314(jSONObject2, "zipEntryPrefix");
        java.lang.String m193143 = l.C11603.m19314(jSONObject2, "resourcePrefix");
        java.lang.String m19282 = m193143 == null ? null : l.C11603.m19282(m193143);
        java.lang.String m192863 = l.C11603.m19286(jSONObject2, "classPrefixMode");
        java.lang.String m193144 = l.C11603.m19314(jSONObject2, str5);
        if ("none".equals(m192863)) {
            if (m193144 != null) {
                throw l.C12385.m20279("Invalid prefix", "prefix", bin.mt.json.JSON.value(m193144), (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
            }
            c10800 = l.C10800.f37576;
        } else if (m193144 == null || m193144.isEmpty()) {
            throw l.C12385.m20279("Invalid prefix", "prefix", m193144 == null ? null : bin.mt.json.JSON.value(m193144), (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        } else if (!"prefix".equals(m192863) && !"nameOrDescriptorPrefix".equals(m192863) && !"descriptorExact".equals(m192863)) {
            throw l.C12385.m20279("Invalid prefix", "prefix", bin.mt.json.JSON.value(m193144), (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        } else {
            c10800 = new l.C10800(m192863, m193144);
        }
        java.lang.String m192864 = l.C11603.m19286(jSONObject2, "dexStringResultMode");
        if (!org.simpleframework.xml.strategy.Name.LABEL.equals(m192864) && !"member".equals(m192864)) {
            throw l.C12385.m20279("Invalid cursor", (java.lang.String) null, (bin.mt.json.JSONValue) null, (bin.mt.json.JSONArray) null, (bin.mt.json.JSONObject) null);
        }
        bin.mt.json.JSONObject jSONObject3 = c133142.f44941;
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("cursor");
        int i3 = jSONObject3.getInt("scopeIndex", 0);
        int i4 = jSONObject3.getInt("entryIndex", 0);
        int i5 = jSONObject3.getInt("classIndex", 0);
        int i6 = jSONObject3.getInt("memberIndex", -1);
        int i7 = jSONObject3.getInt("classCharOffset", 0);
        long j = jSONObject3.getLong("nativeStringScanOffset", -1L);
        int i8 = jSONObject3.getInt("nativeStringTotalCount", -1);
        if (i3 < 0 || i4 < 0 || i5 < 0 || i6 < -1 || i7 < 0 || j < -1 || i8 < -1 || ((j >= 0 && i8 < 0) || (i8 >= 0 && (i6 < 0 || i6 > i8)))) {
            throw l.C12385.m20279("Invalid cursor position", "cursor", jSONValue2, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", str));
        }
        l.C16545 c16545 = new l.C16545(string, string2, str2, m19286, m19346, m19291, m19361, i, m193612, m193613, m193142, m19282, c10800, m192864, c14265, new l.C9238(i3, i4, i5, i6, i7, j, i8));
        l.C23603 m11130 = l.C5646.m11130(c16545.f56191);
        try {
            try {
                l.C1611 m11022 = m11022(c16545, c15468, jSONObject.getString("cursor", null));
                m11130.close();
                return m11022;
            } catch (java.lang.Throwable th) {
                th = th;
                java.lang.Throwable th2 = th;
                try {
                    m11130.close();
                } catch (java.lang.Throwable th3) {
                    th2.addSuppressed(th3);
                }
                throw th2;
            }
        } catch (java.lang.Throwable th4) {
            th = th4;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m11022(l.C16545 c16545, l.C15468 c15468, java.lang.String str) {
        java.lang.String str2 = c16545.f56193;
        l.C8731 c8731 = this.f19299;
        l.InterfaceC14201 m15546 = c8731.m15546();
        try {
            l.C1611 c1611 = (l.C1611) c8731.m15549(str2, c16545.f56188, str, new l.C1907(this, c16545, c15468));
            c8731.m15556(str2);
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
    public static bin.mt.json.JSONValue m11018(long j) {
        if (j < 0) {
            return bin.mt.json.JSON.NULL;
        }
        return bin.mt.json.JSON.value("0x" + java.lang.Long.toHexString(j));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m11020(java.lang.String str) {
        return "native_symbols".equals(str) || "native_strings".equals(str);
    }
}
