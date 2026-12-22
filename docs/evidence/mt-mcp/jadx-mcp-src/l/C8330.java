package l;
/* compiled from: E6L4 */
/* renamed from: l.۠۫᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C8330 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f29163;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f29164;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f29165;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_resource_add";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Add new resources or missing variants to an APK edit session. Use kind=resource to allocate a new ID in an existing package, or kind=variant to add values to an existing resource locator. Requires an existing resources.arsc; missing types and configurations can be created. The whole batch succeeds or leaves the session unchanged. For kind=resource, an existing name in the selected package/type is a conflict; for kind=variant, an existing configuration on the target is a conflict, even when values match. Use mt_apk_resource_edit to change existing values. Adding attr resources or their variants is unsupported. IDs already present are preserved. File resource values only add resource-table records; add the corresponding ZIP entries separately. Follow the returned mt_apk_resource_read action to inspect the new values.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Add APK Resource";
    }

    public C8330(l.C8731 c8731) {
        this.f29163 = c8731;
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
        bin.mt.json.JSONObject jSONObject = this.f29165;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"kind\": {\n    \"type\": \"string\",\n    \"enum\": [\"resource\"],\n    \"description\": \"Create a new resource with an automatically allocated ID. Its name must be absent from the selected package/type; put all of its configurations in this values array.\"\n  },\n  \"packageId\": {\n    \"type\": \"string\",\n    \"description\": \"Existing package ID as 0x plus two hex digits, in 0x01..0xff. It is the first byte of a resource ID: resource:0x7f010000 belongs to package 0x7f. Use mt_apk_resource_list with view=resource_table to discover resource locators.\"\n  }\n}\n");
        bin.mt.json.JSONObject m69982 = l.C3248.m6998("{\n  \"kind\": {\n    \"type\": \"string\",\n    \"enum\": [\"variant\"],\n    \"description\": \"Add missing configurations to a resource already present before this call.\"\n  },\n  \"locator\": {\n    \"type\": \"string\",\n    \"description\": \"Locator of a resource already present before this call, such as resource:0x7f010000. Each requested configuration must be absent on this resource.\"\n  }\n}\n");
        m6998.getJSONObject("properties").add("values", m15149("All values must use the same new name and resource type. The name starts with an ASCII letter or underscore, followed by ASCII letters, digits, underscores or dots. Roots bool, color, dimen, float, fraction, id, integer, plurals, string and style determine the type; array, string-array and integer-array use type array. For example: <string name='welcome_message'>Welcome</string> or <id name='new_id'/>. Roots path, reference, dynamic-reference, attribute, dynamic-attribute and complex require type='resource type', for example <path type='drawable' name='icon'>res/drawable/icon.png</path>. An explicit type on other roots must agree with the inferred type. A type supplied for a generic root uses lowercase ASCII letters, digits or underscores, starts with a letter or underscore, and cannot end with a digit; custom types are supported."));
        m6998.getJSONArray(org.simpleframework.xml.core.AnnotationHandler.REQUIRED).add("values");
        m69982.getJSONObject("properties").add("values", m15149("Read an existing configuration with mt_apk_resource_read and use its valueXml as a template. Keep the root name attribute unchanged. The resource type is inherited from the target; the root tag only determines the value format, so a drawable color value uses <color>. Any explicit type must match the target resource type."));
        m69982.getJSONArray(org.simpleframework.xml.core.AnnotationHandler.REQUIRED).add("values");
        bin.mt.json.JSONObject m69983 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace ID returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Non-empty edit session ID returned by mt_apk_session_create.\"\n  }\n}\n");
        this.f29165 = m69983;
        m69983.getJSONObject("properties").add("adds", l.C4963.m10062("type", "array", "description", "Non-empty atomic batch. Across all adds, values must total 1..200; around 20 is recommended. Where app name references are supported, values can reference resources added elsewhere in this batch.").add("items", bin.mt.json.JSON.object().add("anyOf", bin.mt.json.JSON.array().add(m6998).add(m69982))));
        this.f29165.getJSONArray(org.simpleframework.xml.core.AnnotationHandler.REQUIRED).add("adds");
        return this.f29165;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONObject m6669 = l.C3075.m6669(jSONObject, "editSessionId", l.C3075.m6669(jSONObject, "workspaceId", bin.mt.json.JSON.object(), "workspaceId"), "editSessionId");
        bin.mt.json.JSONValue jSONValue = jSONObject.get("failedAddIndex");
        if (jSONValue == null || !jSONValue.isNumber()) {
            jSONValue = bin.mt.json.JSON.NULL;
        }
        bin.mt.json.JSONObject add = m6669.add("failedAddIndex", jSONValue);
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("failedValueIndex");
        if (jSONValue2 == null || !jSONValue2.isNumber()) {
            jSONValue2 = bin.mt.json.JSON.NULL;
        }
        bin.mt.json.JSONObject add2 = l.C3075.m6669(jSONObject, "variant", add.add("failedValueIndex", jSONValue2).add("locator", l.C3174.m6902(jSONObject.get("locator"))), "variant").add("availablePackageIds", jSONObject.getJSONArray("availablePackageIds") == null ? bin.mt.json.JSON.array() : new bin.mt.json.JSONArray(jSONObject.getJSONArray("availablePackageIds")));
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = c12385.f42059.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            java.lang.String string = asObject.getString("purpose", null);
            java.lang.String string2 = asObject.getString("tool", null);
            if (("mt_apk_resource_read".equals(string2) && ("inspect".equals(string) || "retry".equals(string))) || ("mt_apk_workspace_open".equals(string2) && "retry".equals(string))) {
                array.add(new bin.mt.json.JSONObject(asObject));
            }
        }
        return l.C2329.m5279(c12385, add2, array);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m15149(java.lang.String str) {
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"variant\": {\n    \"type\": \"string\",\n    \"description\": \"Concrete configuration: default or canonical Android qualifiers with a leading hyphen, such as -en, -fr or -land. Do not pass *; equivalent aliases are rejected.\"\n  },\n  \"valueXml\": {\n    \"type\": \"string\"\n  }\n}\n");
        bin.mt.json.JSONObject jSONObject = m6998.getJSONObject("properties").getJSONObject("valueXml");
        jSONObject.put("description", "Complete single-entry XML in the valueXml format returned by mt_apk_resource_read, at most 1048576 UTF-16 code units. Do not use a resources wrapper or an item root. " + str + " On name-confused tables, use eight-digit hex IDs for app references and style attribute names; android: names remain accepted.");
        return bin.mt.json.JSON.object().add("type", "array").add("description", "One or more new configurations for this resource, with no duplicate variants.").add("items", m6998);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        if (this.f29164 == null) {
            this.f29164 = l.C23286.m33526("Result for mt_apk_resource_add.", l.C23286.m33523(bin.mt.json.JSON.object().add("results", bin.mt.json.JSON.object().add("type", "array").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add("index", l.C23286.m33517("integer", "0-based input adds[] index.")).add("locator", l.C23286.m33517("string", "Resource locator to use for subsequent read, edit or xref calls.")).add("values", bin.mt.json.JSON.object().add("type", "array").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add("variant", l.C23286.m33517("string", "Canonical variant; same order as input values[].")), "string", "Version after the whole batch. Copy unchanged when editing this locator and variant in the same session.", "targetVersion", "One newly added resource configuration."))), "One input add result."))), "Committed additions, in input adds[] order."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33520("string", "Workspace ID when known.")).add("editSessionId", l.C23286.m33520("string", "Edit session ID when known.")).add("failedAddIndex", l.C23286.m33520("integer", "0-based adds[] index, or null for an error not tied to one add.")).add("failedValueIndex", l.C23286.m33520("integer", "0-based values[] index within the failed add, or null if no specific value failed.")).add("locator", l.C23286.m33520("string", "Requested target or existing conflicting resource locator, when known; a requested target may be missing. Uncommitted new resources have no usable locator, so this field is null.")).add("variant", l.C23286.m33520("string", "Rejected variant when known.")).add("availablePackageIds", l.C4963.m10062("type", "array", "description", "Existing package IDs for correcting a missing package, otherwise empty.").add("items", l.C23286.m33517("string", "Package ID such as 0x7f."))), "A failed batch leaves the session unchanged.")), l.C23286.m33528("Success returns one action to read every added value; conflicts may offer a read of the existing resource.", l.C23286.m33524(l.C3937.m8470(), "mt_apk_resource_read", "inspect"), l.C23286.m33524(l.C3937.m8470(), "mt_apk_resource_read", "retry"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry")));
        }
        return this.f29164;
    }

    /* JADX WARN: Finally extract failed */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        try {
            l.C24088.m34340();
            l.C0830 m1304 = l.C0429.m1304(jSONObject);
            l.C8731 c8731 = this.f29163;
            c8731.getClass();
            int i = l.C16904.f57784;
            return new l.C1611(l.C23457.m33804((l.C9554) c8731.m15553(new l.C9487(c8731, m1304))));
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }
}
