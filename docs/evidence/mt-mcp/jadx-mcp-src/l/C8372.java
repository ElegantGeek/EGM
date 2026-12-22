package l;
/* compiled from: M779 */
/* renamed from: l.۠ܰ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C8372 extends l.AbstractC18849 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C16271 f29256;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f29257;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public bin.mt.json.JSONObject f29258;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_resource_read";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Read a page of resources.arsc values by exact locators and concrete variants in reads[]. Missing-resource or missing-variant errors do not stop the batch; an unreadable table fails the tool. Use mt_apk_resource_read_xml for complete XML omitted by per-value or page limits. Before editing, read complete XML in the same non-empty editSessionId; inspect editable and editableReason when reading values here.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Read APK Resource";
    }

    public C8372(l.C16271 c16271) {
        this.f29256 = c16271;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۨ */
    public final l.C12132 mo612() {
        java.lang.String[] strArr = l.C11603.f39895;
        l.C12132 c12132 = new l.C12132();
        c12132.m19968();
        c12132.m19969(200, "/reads");
        c12132.m19970("maxValueChars", 1L, org.bouncycastle.crypto.prng.X931RNG.BLOCK64_RESEED_MAX);
        c12132.m19970("maxValueXmlChars", 1L, 1048576L);
        c12132.m19970("maxItemsPerValue", 0L, 2000L);
        return c12132;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return bin.mt.json.JSON.object().add("readOnlyHint", true);
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        bin.mt.json.JSONObject jSONObject = this.f29258;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject jSONObject2 = l.C3248.m6998("{\n  \"workspaceId\": {\n    \"type\": \"string\",\n    \"description\": \"Workspace id returned by mt_apk_workspace_open.\"\n  },\n  \"editSessionId\": {\n    \"type\": \"string\",\n    \"description\": \"Edit session id. Pass the id returned by mt_apk_session_create to read the edited session; pass an empty string to read the base workspace.\"\n  },\n  \"reads\": {\n    \"type\": \"array\",\n    \"description\": \"Resource reads. Runtime accepts 1..200 items. Each item reads one exact resource locator and one concrete public variant.\",\n    \"items\": {\n      \"type\": \"object\",\n      \"additionalProperties\": false,\n      \"description\": \"One resource value read.\",\n      \"properties\": {\n        \"locator\": {\n          \"type\": \"string\",\n          \"description\": \"Resource locator string such as resource:0x7f010000. The resource: prefix is required; hex input is case-insensitive and output is lowercase.\"\n        },\n        \"variant\": {\n          \"type\": \"string\",\n          \"description\": \"Concrete public resource variant to read, such as default; not wildcard *.\"\n        }\n      },\n      \"required\": [\n        \"locator\",\n        \"variant\"\n      ]\n    }\n  },\n  \"maxValueChars\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum characters for the decoded value summary only. Suggested value is 4096; allowed range is 1..32768. valueTruncated=true only means this summary was cut; the exact full summary length is not returned.\"\n  },\n  \"maxValueXmlChars\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum characters for complete valueXml. Suggested value is 32768; allowed range is 1..1048576. valueXml is omitted rather than returned partially when it exceeds this budget.\"\n  },\n  \"maxItemsPerValue\": {\n    \"type\": \"integer\",\n    \"description\": \"Maximum item_list children returned per result. Suggested value is 50; allowed range is 0..2000. This does not affect valueXml.\"\n  },\n  \"resolveReferences\": {\n    \"type\": \"boolean\",\n    \"description\": \"Pass false normally. true includes a one-level reference summary, choosing the source variant, then default, then the first available variant. This does not follow reference chains or select by device configuration.\"\n  }\n}\n").getJSONObject("properties");
        jSONObject2.add("maxChars", l.C23624.m33953(32768, "resourceNamePolicy, variantSets and results, including item errors"));
        jSONObject2.add("cursor", l.C23286.m33517("string", "Empty string starts the batch. Copy the complete continue action. Only maxChars and per-value limits may change; retrying a cursor replaces its page."));
        bin.mt.json.JSONObject m33523 = l.C23286.m33523(jSONObject2, (java.lang.String) null);
        this.f29258 = m33523;
        return m33523;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        return l.C2329.m5279(c12385, l.C23624.m33955(c12385), c12385.f42059);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = this.f29257;
        if (jSONObject != null) {
            return jSONObject;
        }
        bin.mt.json.JSONObject m33526 = l.C23286.m33526("A page of resource values or per-item errors. Reuse the request workspaceId/editSessionId for follow-up calls.", l.C23286.m33523(bin.mt.json.JSON.object().add("resourceNamePolicy", l.C8305.m15133(bin.mt.json.JSON.object().add("confused", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether resources.arsc appears resource-name confused.")).add("appReferenceOutput", l.C23286.m33529("How APP resource references are emitted.", "names_or_hex", "hex8_upper_no_0x")).add("appNameReferencesAccepted", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether APP name references are accepted in valueXml input.")).add("systemNameReferencesAccepted", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether android: system name references are accepted in valueXml input.")), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether 0x-prefixed hex ids are accepted in all resource/attr id input positions.", "hexPrefixAccepted", "Resource name/reference policy for this ARSC snapshot.")).add("variantSets", l.C4963.m10062("type", "array", "description", "Available variant sets grouped by existing resource locator.").add("items", l.C23286.m33523(bin.mt.json.JSON.object().add("locator", l.C23286.m33520("string", "Normalized resource locator.")).add("variants", l.C4963.m10062("type", "array", "description", "All real variants for this resource; default comes first.").add("items", l.C23286.m33517("string", "String item."))), "One resource variant set."))).add("results", l.C4963.m10062("type", "array", "description", "Flat resource read results in the same order as input reads[].").add("items", bin.mt.json.JSON.object().add("description", "One resource_read result. An error object reports an item failure; otherwise valueKind selects the success fields.").add("anyOf", bin.mt.json.JSON.array().add(l.C23286.m33523(bin.mt.json.JSON.object().add("index", l.C23286.m33517("integer", "Original zero-based reads[] index, including across pages.")).add("locator", l.C23286.m33517("string", "Normalized resource locator.")).add("variant", l.C23286.m33517("string", "Requested concrete variant.")).add(com.umeng.analytics.pro.d.O, l.C13213.m21354(bin.mt.json.JSON.object().add("code", l.C23286.m33517("string", "Stable failure code.")).add("message", l.C23286.m33517("string", "Recovery guidance.")), "integer", "Required body budget when known; null otherwise.", "requiredMaxChars", "Item failure.")), "Item failure; the batch advances past this item after delivery.")).add(l.C24173.m34453(bin.mt.json.JSON.object().add("valueKind", l.C23286.m33529("Decoded scalar value kind.", org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, "styled_text", "number", org.simpleframework.xml.transform.ClassTransform.BOOLEAN, com.google.android.material.color.ColorResourcesTableCreator.RESOURCE_TYPE_NAME_COLOR, "dimension", "fraction", "null_value", "unparsed")).add(com.alipay.sdk.m.u0.b.d, l.C23286.m33520("string", "Decoded value text; null only when null_value or unparsed has no readable text.")).add("valueTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the decoded value summary was truncated by maxValueChars.")), "Scalar resource value.")).add(l.C24173.m34453(bin.mt.json.JSON.object().add("valueKind", l.C23286.m33529("Decoded reference kind.", org.simpleframework.xml.strategy.Name.REFER, org.simpleframework.xml.core.AnnotationHandler.ATTRIBUTE)).add(com.alipay.sdk.m.u0.b.d, l.C23286.m33517("string", "Decoded reference or attribute text.")).add("valueTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the decoded value summary was truncated by maxValueChars.")).add("targetLocator", l.C23286.m33520("string", "Direct resource target, or null for a zero or unavailable target id.")).add("resolvedTarget", l.C23286.m33516(l.C24173.m34455())), "Resource reference or attribute value.")).add(l.C24173.m34453(bin.mt.json.JSON.object().add("valueKind", l.C23286.m33529("Decoded file-path kind.", "file_path")).add(com.alipay.sdk.m.u0.b.d, l.C23286.m33517("string", "Decoded file path text.")).add("valueTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the decoded value summary was truncated by maxValueChars.")).add("fileLocator", l.C23286.m33517("string", "ZIP entry locator for the complete decoded file path.")), "Resource value that names a ZIP entry.")).add(l.C24173.m34453(bin.mt.json.JSON.object().add("valueKind", l.C23286.m33529("Decoded item-list kind.", "item_list")).add("items", l.C4963.m10062("type", "array", "description", "Child value summaries for item_list results.").add("items", bin.mt.json.JSON.object().add("description", "One item_list child. Inspect valueKind for the applicable fields.").add("anyOf", bin.mt.json.JSON.array().add(l.C24173.m34454(bin.mt.json.JSON.object().add("valueKind", l.C23286.m33529("Decoded scalar child kind.", org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, "styled_text", "number", org.simpleframework.xml.transform.ClassTransform.BOOLEAN, com.google.android.material.color.ColorResourcesTableCreator.RESOURCE_TYPE_NAME_COLOR, "dimension", "fraction", "null_value", "unparsed")).add(com.alipay.sdk.m.u0.b.d, l.C23286.m33520("string", "Decoded child text; null only when null_value or unparsed has no readable text.")).add("valueTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the child summary was truncated by maxValueChars.")), "Scalar child value.")).add(l.C24173.m34454(bin.mt.json.JSON.object().add("valueKind", l.C23286.m33529("Decoded reference child kind.", org.simpleframework.xml.strategy.Name.REFER, org.simpleframework.xml.core.AnnotationHandler.ATTRIBUTE)).add(com.alipay.sdk.m.u0.b.d, l.C23286.m33517("string", "Decoded reference or attribute text.")).add("valueTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the child summary was truncated by maxValueChars.")).add("targetLocator", l.C23286.m33520("string", "Direct resource target, or null for a zero or unavailable target id.")).add("resolvedTarget", l.C23286.m33516(l.C24173.m34455())), "Reference or attribute child value.")).add(l.C24173.m34454(bin.mt.json.JSON.object().add("valueKind", l.C23286.m33529("Decoded file-path child kind.", "file_path")).add(com.alipay.sdk.m.u0.b.d, l.C23286.m33517("string", "Decoded child file path text.")).add("valueTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the child summary was truncated by maxValueChars.")).add("fileLocator", l.C23286.m33517("string", "ZIP entry locator for the complete decoded child file path.")), "File-path child value."))))).add("itemsTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether children were limited by maxItemsPerValue.")).add("totalItemCount", l.C23286.m33517("integer", "Complete non-negative child item count.")), "Complex resource value with child items."))))).add("pagination", l.C23624.m33956("end", "maxChars")), "Successful mt_apk_resource_read data."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("requiredMaxChars", l.C23286.m33520("integer", "Minimum body budget for the unread result; null for other errors.")), "Resource recovery diagnostics.")), l.C23286.m33528("Continue or retry resource reads.", l.C23286.m33524(l.C3937.m8470(), "mt_apk_resource_read", "continue"), l.C23286.m33524(l.C3937.m8470(), "mt_apk_resource_read", "retry")));
        this.f29257 = m33526;
        return m33526;
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final l.C1611 mo616(final bin.mt.json.JSONObject jSONObject) {
        try {
            final l.C16271 c16271 = this.f29256;
            l.C8731 c8731 = c16271.f55439;
            final int m33952 = l.C23624.m33952(jSONObject);
            final l.C15827 m19320 = l.C11603.m19320(jSONObject);
            java.lang.String str = m19320.f53888;
            l.C1611 c1611 = (l.C1611) c8731.m15549(str, m19320.f53887, (java.lang.String) null, new l.InterfaceC1548() { // from class: l.۬ܰ᩻
                @Override // l.InterfaceC1548
                /* renamed from: ᩳ */
                public final l.C1611 mo3630(int i) {
                    l.C15827 c15827 = m19320;
                    java.util.ArrayList arrayList = c15827.f53886;
                    l.C16271 c162712 = l.C16271.this;
                    c162712.getClass();
                    java.lang.String[] strArr = {"cursor", "maxChars", "maxValueChars", "maxValueXmlChars", "maxItemsPerValue"};
                    bin.mt.json.JSONObject jSONObject2 = jSONObject;
                    int i2 = l.C15511.m24201("mt_apk_resource_read", jSONObject2, i, strArr).getInt("index", 0);
                    if (i2 < 0 || i2 >= arrayList.size()) {
                        throw l.C23624.m33960("mt_apk_resource_read", jSONObject2, l.C12385.m20276("CURSOR_MISMATCH", "Invalid resource position."));
                    }
                    bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
                    bin.mt.json.JSONArray array2 = bin.mt.json.JSON.array();
                    bin.mt.json.JSONObject[] jSONObjectArr = {null};
                    l.C8731 c87312 = c162712.f55439;
                    int i3 = m33952;
                    l.C3808 c3808 = (l.C3808) c87312.m15553(new l.C19757(c87312, c15827, i2, new l.C10526(c162712, jSONObjectArr, array2, array, new int[]{0}, new int[]{0}, i3, jSONObject2)));
                    boolean z = array.size() + i2 < arrayList.size();
                    bin.mt.json.JSONArray array3 = bin.mt.json.JSON.array();
                    if (z) {
                        array3.add(l.C14647.m23066("mt_apk_resource_read", "continue", "Continue the remaining resource reads.", new bin.mt.json.JSONObject(jSONObject2).put("cursor", l.C15511.m24202("mt_apk_resource_read", jSONObject2, i, bin.mt.json.JSON.object().add("index", array.size() + i2), strArr))));
                    }
                    bin.mt.json.JSONObject jSONObject3 = jSONObjectArr[0];
                    if (jSONObject3 == null) {
                        throw new java.lang.IllegalStateException("Missing resource body");
                    }
                    if (l.C23624.m33950(jSONObject3) > i3) {
                        throw new java.lang.IllegalStateException("Resource body exceeded maxChars");
                    }
                    jSONObjectArr[0].add("pagination", l.C23624.m33954("maxChars", z));
                    return new l.C1611(l.C2329.m5276(jSONObjectArr[0], array3));
                }
            });
            c8731.m15556(str);
            return c1611;
        } finally {
            int i = l.C16904.f57784;
        }
    }
}
