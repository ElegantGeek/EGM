package l;
/* compiled from: CIS3 */
/* renamed from: l.ᩴܰ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C19145 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f66548;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f66549;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f66550;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_resource_delete";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Delete resources.arsc content from an APK edit session: all values of one resource ID, one value at a specific variant, or a whole type's variant table. Use mt_apk_resource_list with view=resource_table to find resource locators, or view=resource_table_variants to find packageId, typeId and variant for a whole table. The batch deletes the latest session content without targetVersion. Any failure leaves the session unchanged. Deleting individual resources or values keeps emptied tables; type_variant removes the table itself, including an already empty table. ZIP files and references to deleted resources are unchanged. Use mt_apk_build to generate the edited APK.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return l.C16085.m24756("readOnlyHint", "destructiveHint", false, true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Delete APK Resources";
    }

    public C19145(l.C8731 c8731) {
        this.f66548 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f66550;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"kind\": {\"type\": \"string\", \"enum\": [\"resource\"], \"description\": \"Delete all values of one resource ID.\"},\n  \"locator\": {\"type\": \"string\", \"description\": \"Exact resource locator, such as resource:0x7f010000.\"}\n}\n");
        bin.mt.json.JSONObject m69982 = l.C3248.m6998("{\n  \"kind\": {\"type\": \"string\", \"enum\": [\"variant\"], \"description\": \"Delete one resource's value at the specified variant.\"},\n  \"locator\": {\"type\": \"string\", \"description\": \"Exact resource locator, such as resource:0x7f010000.\"}\n}\n");
        bin.mt.json.JSONObject m69983 = l.C3248.m6998("{\n  \"kind\": {\"type\": \"string\", \"enum\": [\"type_variant\"], \"description\": \"Delete the whole table for one package, type ID and variant, including all its resource values.\"},\n  \"packageId\": {\"type\": \"string\", \"description\": \"Package ID copied from resource_table_variants, as 0x plus two hex digits in 0x01..0xff.\"},\n  \"typeId\": {\"type\": \"string\", \"description\": \"Type ID copied from resource_table_variants, as 0x plus two hex digits in 0x01..0xff. Use the ID because type names may repeat.\"}\n}\n");
        m28853(m69982);
        m28853(m69983);
        bin.mt.json.JSONObject m69984 = l.C3248.m6998("{\n  \"workspaceId\": {\"type\": \"string\", \"description\": \"Workspace ID returned by mt_apk_workspace_open.\"},\n  \"editSessionId\": {\"type\": \"string\", \"description\": \"Non-empty edit session ID returned by mt_apk_session_create.\"}\n}\n");
        this.f66550 = m69984;
        m69984.getJSONObject("properties").add("deletes", l.C4963.m10062("type", "array", "description", "Batch of 1..200 exact targets. Every target must exist and be unambiguous. Wildcards, duplicates and overlaps are rejected.").add("items", bin.mt.json.JSON.object().add("anyOf", bin.mt.json.JSON.array().add(m6998).add(m69982).add(m69983))));
        this.f66550.getJSONArray(org.simpleframework.xml.core.AnnotationHandler.REQUIRED).add("deletes");
        return this.f66550;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONValue jSONValue = jSONObject.get("failedDeleteIndex");
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("deleteTarget");
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        if (jSONValue == null || !jSONValue.isNumber()) {
            jSONValue = bin.mt.json.JSON.NULL;
        }
        bin.mt.json.JSONObject add = object.add("failedDeleteIndex", jSONValue).add("target", (jSONValue2 == null || !jSONValue2.isObject()) ? bin.mt.json.JSON.NULL : jSONValue2);
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = c12385.f42059.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            if ("mt_apk_workspace_open".equals(asObject.getString("tool", null)) && "retry".equals(asObject.getString("purpose", null))) {
                array.add(new bin.mt.json.JSONObject(asObject));
            }
        }
        java.lang.String string = jSONObject.getString("workspaceId", null);
        java.lang.String string2 = jSONObject.getString("editSessionId", null);
        if (string != null && string2 != null) {
            java.lang.String str = c12385.f42061;
            if ("RESOURCE_NOT_FOUND".equals(str) || "RESOURCE_VARIANT_NOT_FOUND".equals(str) || "RESOURCE_TYPE_VARIANT_NOT_FOUND".equals(str) || "RESOURCE_TARGET_AMBIGUOUS".equals(str)) {
                array.add(l.C14647.m23066("mt_apk_resource_list", "inspect", "Inspect the current resource table", l.C4963.m10062("workspaceId", string, "editSessionId", string2).add("view", jSONValue2 != null && jSONValue2.isObject() && "type_variant".equals(jSONValue2.asObject().getString("kind", null)) ? "resource_table_variants" : "resource_table").add("typeName", "*").add("variant", "*").add("limit", 200).put("cursor", "")));
            }
        }
        return l.C2329.m5279(c12385, add, array);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static void m28853(bin.mt.json.JSONObject jSONObject) {
        jSONObject.getJSONObject("properties").add("variant", l.C4963.m10062("type", "string", "description", "Exact variant copied from the resource list: default for no qualifiers, or a value with a leading hyphen such as -zh-rCN. No wildcard or fallback matching."));
        jSONObject.getJSONArray(org.simpleframework.xml.core.AnnotationHandler.REQUIRED).add("variant");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        if (this.f66549 == null) {
            this.f66549 = l.C23286.m33526("Result for mt_apk_resource_delete.", l.C8305.m15133(bin.mt.json.JSON.object().add("deletedResourceCount", l.C23286.m33517("integer", "Number of distinct resource IDs that lost their last value in this batch.")).add("deletedValueCount", l.C23286.m33517("integer", "Number of resource values removed, counting each resource ID and variant pair once.")), "integer", "Number of tables removed by type_variant targets, including empty tables.", "deletedTypeVariantCount", "Committed deletion counts for the entire batch."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("failedDeleteIndex", l.C23286.m33520("integer", "0-based deletes[] index, or null when no single target caused the error.")).add("target", l.C23286.m33516(l.C13213.m21354(bin.mt.json.JSON.object().add("kind", l.C23286.m33520("string", "resource, variant or type_variant.")).add("locator", l.C23286.m33520("string", "Resource locator for resource or variant.")).add("packageId", l.C23286.m33520("string", "Package ID for type_variant.")).add("typeId", l.C23286.m33520("string", "Type ID for type_variant.")), "string", "Exact variant for variant or type_variant.", "variant", "Rejected normalized target; fields not used by its kind are null."))), "A failed batch leaves the session unchanged.")), l.C23286.m33528("Success returns no action. A missing or ambiguous target may offer a resource list to inspect the same session.", l.C23286.m33524(l.C3937.m8473(), "mt_apk_resource_list", "inspect"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        }
        return this.f66549;
    }

    /* JADX WARN: Finally extract failed */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        try {
            l.C17982 m19368 = l.C11603.m19368(jSONObject);
            try {
                l.C8731 c8731 = this.f66548;
                c8731.getClass();
                int i = l.C16904.f57784;
                return new l.C1611(l.C14835.m23384((l.C21575) c8731.m15553(new l.C22954(c8731, m19368))));
            } catch (l.C12385 e) {
                l.C14835.m23385(e, m19368, -1);
                throw e;
            }
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }
}
