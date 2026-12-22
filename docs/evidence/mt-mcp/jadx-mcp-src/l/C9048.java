package l;
/* compiled from: L779 */
/* renamed from: l.ۡ۫᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C9048 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f31125;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f31126;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f31127;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_resource_edit";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Edit one or more resources.arsc values inside an APK edit session using complete valueXml from mt_apk_resource_read. Pass edits[] items; each item has locator, variant, targetVersion, and valueXml for one resourceId+variant. Runtime allows 1..200 items; around 20 per call is recommended. Items apply atomically in edits[] order, later items can observe earlier edits, and dependent valueXml edits should put the dependency first. Duplicate resourceId+variant items are rejected; failedEditIndex is 0-based and matches edits[i]. valueXml must contain exactly one supported root element and cannot change the root name, resource id, or variant, and it cannot create new resources. stale targetVersion is checked before semantic no-op. On resource-name-confused APKs, APP references and style item attr names must use 8 uppercase hex digits without 0x in output, while input also accepts a 0x prefix; android: system names remain accepted.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Edit APK Resource";
    }

    public C9048(l.C8731 c8731) {
        this.f31125 = c8731;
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
        bin.mt.json.JSONObject jSONObject = this.f31127;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m6998 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Non-empty edit session id returned by mt_apk_session_create.\"\n  },\n  \"edits\": {\n    \"type\": \"array\",\n    \"description\": \"Atomic resource value edits. Must contain 1..200 items at runtime; around 20 is recommended. Items apply in order and failedEditIndex uses this 0-based array index.\",\n    \"items\": {\n      \"type\": \"object\",\n      \"additionalProperties\": false,\n      \"properties\": {\n        \"locator\": {\n          \"type\": \"string\",\n          \"description\": \"Resource locator string copied from mt_apk_resource_read, such as resource:0x7f010000. The resource: prefix is required; hex input is case-insensitive and output is lowercase.\"\n        },\n        \"variant\": {\n          \"type\": \"string\",\n          \"description\": \"Exact resource variant copied from the value to edit. Do not pass *.\"\n        },\n        \"targetVersion\": {\n          \"type\": \"string\",\n          \"description\": \"Required semantic targetVersion copied from results[].targetVersion for the same workspaceId, editSessionId, resourceId, and variant.\"\n        },\n        \"valueXml\": {\n          \"type\": \"string\",\n          \"description\": \"Complete single-entry resource XML copied from results[].valueXml, optionally modified. The root name attribute is read-only and must remain unchanged.\"\n        }\n      },\n      \"required\": [\n        \"locator\",\n        \"variant\",\n        \"targetVersion\",\n        \"valueXml\"\n      ]\n    }\n  }\n}\n");
        this.f31127 = m6998;
        return m6998;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f31126;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("Result for mt_apk_resource_edit. data returns batch edit counts and per-item new targetVersion values.", l.C23286.m33523(bin.mt.json.JSON.object().add("changed", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this batch changed resource values in the edit session.")).add("results", l.C4963.m10062("type", "array", "description", "Per-edit results in the same order as input edits[].").add("items", l.C13213.m21354(bin.mt.json.JSON.object().add("index", l.C23286.m33517("integer", "0-based input edits[] index.")).add("locator", l.C23286.m33520("string", "Edited resource locator.")).add("variant", l.C23286.m33520("string", "Edited resource variant.")).add("changed", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this item changed its resource value in the edit session.")), "string", "Version after this edit; copy unchanged into the next edit of the same resource and variant in this session.", "targetVersion", "One mt_apk_resource_edit item result."))), "Successful mt_apk_resource_edit data."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33520("string", "Workspace id, or null.")).add("editSessionId", l.C23286.m33520("string", "Edit session id, or null.")).add("locator", l.C23286.m33520("string", "Rejected resource locator, or null.")).add("variant", l.C23286.m33520("string", "Rejected resource variant, or null.")).add("currentTargetVersion", l.C23286.m33520("string", "Current targetVersion when stale was detected, or null.")).add("failedEditIndex", l.C23286.m33520("integer", "0-based edits[] index for the rejected item, or null for top-level parameter errors.")).add("resourceNamePolicy", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("confused", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether resources.arsc appears resource-name confused.")).add("appReferenceOutput", l.C23286.m33529("APP reference output policy.", "names_or_hex", "hex8_upper_no_0x")).add("appNameReferencesAccepted", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether APP name references are accepted in valueXml input.")).add("systemNameReferencesAccepted", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether android: system name references are accepted in valueXml input.")).add("hexPrefixAccepted", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether 0x-prefixed hex ids are accepted in all resource/attr id input positions.")), "Resource name/reference policy for this ARSC snapshot."))), "mt_apk_resource_edit diagnostics.")), l.C23286.m33528("mt_apk_resource_edit errors may return a re-read action with current valueXml and targetVersion.", l.C23286.m33524(l.C3937.m8470(), "mt_apk_resource_read", "retry")));
        this.f31126 = m33526;
        return m33526;
    }

    /* JADX WARN: Finally extract failed */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(bin.mt.json.JSONObject jSONObject) {
        try {
            l.C24088.m34340();
            l.C24448 m19304 = l.C11603.m19304(jSONObject);
            l.C8731 c8731 = this.f31125;
            c8731.getClass();
            int i = l.C16904.f57784;
            return new l.C1611(l.C14647.m23067((l.C16735) c8731.m15553(new l.C10484(c8731, m19304))));
        } catch (java.lang.Throwable th) {
            int i2 = l.C16904.f57784;
            throw th;
        }
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONObject jSONObject2 = jSONObject.getJSONObject("resourceNamePolicy");
        bin.mt.json.JSONObject add = l.C3075.m6669(jSONObject, "currentTargetVersion", l.C3075.m6669(jSONObject, "variant", l.C3075.m6669(jSONObject, "editSessionId", l.C3075.m6669(jSONObject, "workspaceId", bin.mt.json.JSON.object(), "workspaceId"), "editSessionId").add("locator", l.C14647.m23071(c12385)), "variant"), "currentTargetVersion").add("failedEditIndex", l.C14647.m23070(jSONObject.get("failedEditIndex"))).add("resourceNamePolicy", jSONObject2 == null ? bin.mt.json.JSON.NULL : new bin.mt.json.JSONObject(jSONObject2));
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = c12385.f42059.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            if ("mt_apk_resource_read".equals(asObject.getString("tool", null))) {
                array.add(new bin.mt.json.JSONObject(asObject));
            }
        }
        return l.C2329.m5279(c12385, add, array);
    }
}
