package l;
/* compiled from: 776Z */
/* renamed from: l.ܰܰ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C14117 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f47160;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f47161;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f47162;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_resource_xref";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Find references to one resources.arsc resource id. Use scopes=[\"dex\",\"axml\",\"resource_table\"] and limit=50 for a broad check. DEX hits are instruction constants numerically equal to the id; inspect the containing method to confirm their use. R-field reads and dynamic resource lookups are not traced. No hits does not prove the resource is unused. AXML and resource_table scopes match explicit resource ids/references, not names, string values, or file paths. Each ref contains only fields applicable to its scope; inspect ref.scope and field presence.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Find APK Resource Xrefs";
    }

    public C14117(l.C8731 c8731) {
        this.f47160 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        l.C1611 m22367;
        bin.mt.json.JSONObject m13100 = l.C6935.m13100(jSONObject);
        l.C13314 m13104 = l.C6935.m13104(jSONObject, "resource_xref", m13100.getString("workspaceId", ""), m13100.getString("editSessionId", ""), this.f47160);
        try {
            if (m13104 != null) {
                m22367 = m22366(jSONObject, m13104);
            } else {
                m22367 = m22367(m22359(m13100), (java.lang.String) null);
            }
            int i = l.C16904.f57784;
            l.C6935.m13106(m22367, "mt_apk_resource_xref", jSONObject);
            return m22367;
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f47162;
        if (jSONObject == null) {
            jSONObject = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass the id returned by mt_apk_session_create to inspect the edited session; pass an empty string to inspect the base workspace.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"Resource locator string such as resource:0x7f010000. The resource: prefix is required; hex input is case-insensitive and output is lowercase.\"\n  },\n  \"scopes\": {\n    \"type\": \"array\",\n    \"description\": \"Required non-empty scopes. Suggested value is [\\\"dex\\\",\\\"axml\\\",\\\"resource_table\\\"].\",\n    \"items\": {\n      \"type\": \"string\",\n      \"enum\": [\n        \"dex\",\n        \"axml\",\n        \"resource_table\"\n      ]\n    }\n  },\n  \"limit\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum refs on this page. Suggested value is 50; allowed range is 1..200.\"\n  }\n}\n");
            this.f47162 = jSONObject;
        }
        return l.C6935.m13102(jSONObject);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f47161;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_resource_xref.", l.C23286.m33523(bin.mt.json.JSON.object().add("locator", l.C23286.m33520("string", "Target resource locator.")).add("refs", l.C4963.m10062("type", "array", "description", "Resource matches; DEX constant matches require checking their use in the containing method.").add("items", bin.mt.json.JSON.object().add("description", "One resource match, with fields determined by scope.").add("anyOf", bin.mt.json.JSON.array().add(l.C8305.m15133(bin.mt.json.JSON.object().add("scope", l.C23286.m33529("Scope that produced the hit.", "dex", "axml")).add("matchKind", l.C23286.m33529("Equal resource-id value; a DEX constant match alone does not establish resource use.", "resource_id")).add("sourceLocator", l.C23286.m33517("string", "Non-null dex_method or axml locator. Reuse the request workspace/session. For dex_method logic, first pass this value to mt_apk_dex_read_pseudocode.reads[].locator; for axml, pass it to mt_apk_read_text.locator.")), "string", "Source snippet; empty string when unavailable.", "snippet", "Dex or decoded AXML resource-id reference.")).add(l.C8305.m15133(m22361(org.simpleframework.xml.strategy.Name.REFER, "parent_reference").add("sourceType", l.C23286.m33517("string", "Source resource type.")).add("sourceName", l.C23286.m33517("string", "Source resource name.")), "string", "Source resource variant. Use this as mt_apk_resource_read.reads[].variant.", "sourceVariant", "Top-level value or parent reference from the resource table.")).add(l.C23286.m33523(m22361(org.simpleframework.xml.strategy.Name.REFER).add("sourceType", l.C23286.m33517("string", "Source resource type.")).add("sourceName", l.C23286.m33517("string", "Source resource name.")).add("sourceVariant", l.C23286.m33517("string", "Source resource variant. Use this as mt_apk_resource_read.reads[].variant.")).add("itemKey", l.C23286.m33520("string", "Source bag item key, or null for a default item.")).add("itemKeyLocator", l.C23286.m33520("string", "Resource locator for the source item key when addressable; null for default or non-resource keys.")).add("itemValueKind", l.C23286.m33529("Value kind of the source bag item, not of the xref target.", org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, "styled_text", "number", org.simpleframework.xml.transform.ClassTransform.BOOLEAN, com.google.android.material.color.ColorResourcesTableCreator.RESOURCE_TYPE_NAME_COLOR, "dimension", "fraction", org.simpleframework.xml.strategy.Name.REFER, org.simpleframework.xml.core.AnnotationHandler.ATTRIBUTE, "file_path", "null_value", "unparsed")), "Reference from one resource-table bag item."))))).add("pagination", l.C23286.m33516(l.C6935.m13103(false))), "Successful mt_apk_resource_xref data."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object(), "No tool-specific diagnostics.")), l.C23286.m33528("Continuation or retry actions.", l.C23286.m33524(mo611(), "mt_apk_resource_xref", "continue"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        this.f47161 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5278(c12385);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m22366(bin.mt.json.JSONObject jSONObject, l.C13314 c13314) {
        int i = c13314.f44943;
        int i2 = c13314.f44944;
        l.C6935.m13105(m22360(m22359(l.C6935.m13100(jSONObject))), c13314);
        java.lang.String string = jSONObject.getString("workspaceId", null);
        java.lang.String string2 = jSONObject.getString("editSessionId", "");
        bin.mt.json.JSONValue jSONValue = jSONObject.get("limit");
        if (jSONValue == null) {
            throw l.C12385.m20279("Missing parameter: limit", "limit", (bin.mt.json.JSONValue) null, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("limit", i));
        }
        if (jSONValue.isNull() || !jSONValue.isNumber()) {
            throw l.C12385.m20278("limit", jSONValue, 1L, i2, bin.mt.json.JSON.object().add("limit", i));
        }
        try {
            int m6903 = l.C3174.m6903(jSONValue);
            if (m6903 >= 1) {
                bin.mt.json.JSONObject jSONObject2 = c13314.f44942;
                if (m6903 <= i2) {
                    try {
                        return m22367(new l.C2899(string, string2, m22363(jSONObject2.getString("targetLocator", null), jSONObject.get("cursor")), m22364(jSONObject2.getJSONArray("scopes"), jSONObject.get("cursor")), m6903, l.C7400.m13816(c13314.f44941, jSONObject.get("cursor"))), jSONObject.getString("cursor", null));
                    } catch (l.C12385 unused) {
                        throw l.C12385.m20279("Invalid cursor", "cursor", jSONObject.get("cursor"), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("cursor", "<cursor>"));
                    }
                }
            }
            throw l.C12385.m20278("limit", jSONValue, 1L, i2, bin.mt.json.JSON.object().add("limit", i));
        } catch (java.lang.ArithmeticException | java.lang.NumberFormatException unused2) {
            throw l.C12385.m20278("limit", jSONValue, 1L, i2, bin.mt.json.JSON.object().add("limit", i));
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static l.C2899 m22359(bin.mt.json.JSONObject jSONObject) {
        java.lang.String[] strArr = {"workspaceId", "editSessionId", "locator", "scopes", "limit"};
        java.util.Iterator it = jSONObject.names().iterator();
        while (true) {
            if (!it.hasNext()) {
                java.lang.String[] strArr2 = {"workspaceId", "editSessionId", "locator", "scopes", "limit"};
                for (int i = 0; i < 5; i++) {
                    java.lang.String str = strArr2[i];
                    if (!jSONObject.contains(str)) {
                        throw l.C12385.m20279(l.C0226.m880("Missing parameter: ", str), str, (bin.mt.json.JSONValue) null, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add(str, "<required>"));
                    }
                }
                java.lang.String m22362 = m22362(jSONObject, "workspaceId", false);
                java.lang.String m223622 = m22362(jSONObject, "editSessionId", true);
                bin.mt.json.JSONValue jSONValue = jSONObject.get("locator");
                if (jSONValue == null || !jSONValue.isString()) {
                    throw l.C12385.m20279("Invalid locator", "locator", jSONObject.get("locator"), bin.mt.json.JSON.array("resource"), bin.mt.json.JSON.object().add("locator", l.C11603.m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, "0x7f010000")));
                }
                java.lang.String asString = jSONValue.asString();
                if ("resource".equals(l.C11603.m19287(asString)) && l.C11603.m19370(asString) != null) {
                    java.lang.String m22363 = m22363(asString, jSONObject.get("locator"));
                    java.util.ArrayList m22364 = m22364(jSONObject.getJSONArray("scopes"), jSONObject.get("scopes"));
                    bin.mt.json.JSONValue jSONValue2 = jSONObject.get("limit");
                    if (jSONValue2 == null || !jSONValue2.isNumber()) {
                        throw l.C12385.m20278("limit", jSONValue2, 1L, 200L, bin.mt.json.JSON.object().add("limit", 50));
                    }
                    try {
                        int m6903 = l.C3174.m6903(jSONValue2);
                        if (m6903 >= 1 && m6903 <= 200) {
                            return new l.C2899(m22362, m223622, m22363, m22364, m6903, new l.C7400(0, 0, 0, 0, 0, 0));
                        }
                        throw l.C12385.m20278("limit", bin.mt.json.JSON.value(m6903), 1L, 200L, bin.mt.json.JSON.object().add("limit", 50));
                    } catch (java.lang.ArithmeticException | java.lang.NumberFormatException unused) {
                        throw l.C12385.m20278("limit", jSONValue2, 1L, 200L, bin.mt.json.JSON.object().add("limit", 50));
                    }
                }
                throw l.C12385.m20279("Invalid locator", "locator", jSONObject.get("locator"), bin.mt.json.JSON.array("resource"), bin.mt.json.JSON.object().add("locator", l.C11603.m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, "0x7f010000")));
            }
            java.lang.String str2 = (java.lang.String) it.next();
            for (int i2 = 0; i2 < 5; i2++) {
                if (strArr[i2].equals(str2)) {
                    break;
                }
            }
            bin.mt.json.JSONValue jSONValue3 = jSONObject.get(str2);
            bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
            for (int i3 = 0; i3 < 5; i3++) {
                array.add(strArr[i3]);
            }
            throw l.C12385.m20279("Invalid resource_xref argument", str2, jSONValue3, array, bin.mt.json.JSON.object());
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m22367(l.C2899 c2899, java.lang.String str) {
        java.lang.String str2 = c2899.f10017;
        l.C8731 c8731 = this.f47160;
        c8731.m15547(str2);
        l.InterfaceC14201 m15546 = c8731.m15546();
        try {
            l.C1611 c1611 = (l.C1611) c8731.m15549(str2, c2899.f10022, str, new l.C17523(this, c2899));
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
    public static bin.mt.json.JSONObject m22360(l.C2899 c2899) {
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = c2899.f10021.iterator();
        while (it.hasNext()) {
            array.add((java.lang.String) it.next());
        }
        return bin.mt.json.JSON.object().add("targetLocator", l.C11603.m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, c2899.f10018)).add("scopes", array).add("recommendedLimit", c2899.f10020).add("limitMax", 200);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m22362(bin.mt.json.JSONObject jSONObject, java.lang.String str, boolean z) {
        if (!jSONObject.get(str).isString()) {
            throw l.C12385.m20279("Invalid ".concat(str), str, jSONObject.get(str), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add(str, z ? "" : "<value>"));
        }
        java.lang.String string = jSONObject.getString(str, null);
        if (z || !string.isEmpty()) {
            return string;
        }
        throw l.C12385.m20279("Invalid ".concat(str), str, bin.mt.json.JSON.value(string), bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add(str, "<value>"));
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.util.ArrayList m22364(bin.mt.json.JSONArray jSONArray, bin.mt.json.JSONValue jSONValue) {
        if (jSONArray == null || jSONArray.size() == 0) {
            throw l.C12385.m20279("Invalid scopes", "scopes", jSONArray, bin.mt.json.JSON.array("dex", "axml", "resource_table"), bin.mt.json.JSON.object().add("scopes", bin.mt.json.JSON.array("dex", "axml", "resource_table")));
        }
        java.util.HashSet hashSet = new java.util.HashSet();
        java.util.ArrayList arrayList = new java.util.ArrayList();
        for (int i = 0; i < jSONArray.size(); i++) {
            bin.mt.json.JSONValue jSONValue2 = jSONArray.get(i);
            if (jSONValue2 == null || !jSONValue2.isString()) {
                if (jSONValue != 0) {
                    jSONArray = jSONValue;
                }
                throw m22365(jSONArray);
            }
            java.lang.String asString = jSONValue2.asString();
            if (!"dex".equals(asString) && !"axml".equals(asString) && !"resource_table".equals(asString)) {
                if (jSONValue != 0) {
                    jSONArray = jSONValue;
                }
                throw m22365(jSONArray);
            } else if (!hashSet.add(asString)) {
                if (jSONValue != 0) {
                    jSONArray = jSONValue;
                }
                throw m22365(jSONArray);
            } else {
                arrayList.add(asString);
            }
        }
        return arrayList;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m22365(bin.mt.json.JSONValue jSONValue) {
        return l.C12385.m20279("Invalid scopes", "scopes", jSONValue, bin.mt.json.JSON.array("dex", "axml", "resource_table"), bin.mt.json.JSON.object().add("scopes", bin.mt.json.JSON.array("dex", "axml", "resource_table")));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m22363(java.lang.String str, bin.mt.json.JSONValue jSONValue) {
        try {
            return l.C7675.m14282(l.C11603.m19370(str), "locator");
        } catch (l.C12385 unused) {
            throw l.C12385.m20279("Invalid locator", "locator", jSONValue, bin.mt.json.JSON.array("0x00000000..0xffffffff"), bin.mt.json.JSON.object().add("locator", l.C11603.m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, "0x7f010000")));
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m22361(java.lang.String... strArr) {
        return bin.mt.json.JSON.object().add("scope", l.C23286.m33529("Scope that produced the hit.", "resource_table")).add("matchKind", l.C23286.m33529("Exact resource-table reference kind.", strArr)).add("sourceLocator", l.C23286.m33517("string", "Non-null source resource locator. Reuse the request workspace/session and pass this value to mt_apk_resource_read.reads[].locator, use sourceVariant as reads[].variant, and provide the required budget fields.")).add("snippet", l.C23286.m33517("string", "Source snippet; empty string when unavailable."));
    }
}
