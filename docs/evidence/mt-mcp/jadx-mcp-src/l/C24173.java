package l;
/* compiled from: M798 */
/* renamed from: l.᩻ܰ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C24173 {
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m34456(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONObject jSONObject2 = jSONObject.getJSONObject(com.alipay.sdk.m.t.e.m);
        java.lang.String string = jSONObject.getString("truncatedReason", null);
        return l.C2329.m5276(bin.mt.json.JSON.object().add("locator", l.C3174.m6902(jSONObject.get("locator"))).add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, jSONObject2.getString(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, "")).add("encoding", jSONObject.getString("encoding", null)).add("targetVersion", jSONObject.getString("targetVersion", null)).add("startLine", jSONObject2.getInt("startLine", 0)).add("startColumn", jSONObject2.getInt("startColumn", 0)).add("nextLine", jSONObject2.getInt("nextLine", 0)).add("nextColumn", jSONObject2.getInt("nextColumn", 0)).add("hasMore", jSONObject.getJSONObject("pagination").getBoolean("hasMore", false)).add("incompleteReason", "window".equals(string) ? null : string).add("classLineOffset", jSONObject2.get("absoluteStartLine") == null ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(jSONObject2.getInt("absoluteStartLine") - jSONObject2.getInt("startLine"))), jSONObject.getJSONArray("nextActions"));
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m34453(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("index", l.C23286.m33517("integer", "0-based index matching the input reads[] item.")).add("locator", l.C23286.m33517("string", "Normalized resource locator string formatted as resource:0x plus 8 lowercase hex digits.")).add("variant", l.C23286.m33517("string", "Actual public variant selected for this value.")).add("type", l.C23286.m33517("string", "Resource type name from the ARSC identity.")).add("name", l.C23286.m33517("string", "Resource entry name from the ARSC identity."));
        java.util.Iterator it = jSONObject.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject.Member member = (bin.mt.json.JSONObject.Member) it.next();
            add.add(member.getName(), member.getValue());
        }
        add.add("targetVersion", l.C23286.m33517("string", "Version token of 16 lowercase hex digits for this exact resource id and variant; use it with mt_apk_resource_edit only when editable and complete valueXml are available.")).add("valueXml", l.C23286.m33520("string", "Complete editable single-entry XML, or null; never a partial fragment. If editable=true and XML is omitted, use mt_apk_resource_read_xml with the same workspaceId, editSessionId, locator and variant. If editable=false, inspect editableReason.")).add("valueXmlCharCount", l.C23286.m33520("integer", "Unicode code point count of complete valueXml when known, or null when unavailable.")).add("valueXmlTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether complete valueXml exceeded maxValueXmlChars; valueXml is null when true.")).add("editable", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this value can be edited when complete valueXml is available.")).add("editableReason", l.C23286.m33521("XML editability or truncation reason, or null.", "VALUE_XML_TRUNCATED", "VALUE_XML_TOO_LARGE", "VALUE_XML_UNAVAILABLE", "UNSUPPORTED_VALUE_XML", "UNSUPPORTED_STYLED_TEXT_XML", "INVALID_VALUE_XML"));
        return l.C23286.m33523(add, str);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m34454(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("key", l.C23286.m33520("string", "Item key, or null for a default or unnamed child.")).add("keyLocator", l.C23286.m33520("string", "Resource locator when the item key is addressable, or null."));
        java.util.Iterator it = jSONObject.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject.Member member = (bin.mt.json.JSONObject.Member) it.next();
            add.add(member.getName(), member.getValue());
        }
        return l.C23286.m33523(add, str);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m34455() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Referenced resource locator.")).add("missing", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the referenced resource id is absent.")).add("type", l.C23286.m33520("string", "Referenced resource type, or null.")).add("name", l.C23286.m33520("string", "Referenced resource name, or null.")).add("variant", l.C23286.m33520("string", "Variant selected for this summary, or null; selection follows resolveReferences in mt_apk_resource_read, not Android device configuration matching.")).add("valueKind", l.C23286.m33521("Summary value kind, or null.", org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, "styled_text", "number", org.simpleframework.xml.transform.ClassTransform.BOOLEAN, com.google.android.material.color.ColorResourcesTableCreator.RESOURCE_TYPE_NAME_COLOR, "dimension", "fraction", org.simpleframework.xml.strategy.Name.REFER, org.simpleframework.xml.core.AnnotationHandler.ATTRIBUTE, "file_path", "item_list", "null_value", "unparsed")).add("valueSnippet", l.C23286.m33520("string", "Short value snippet up to 300 chars, or null.")), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether valueSnippet was truncated.", "valueTruncated", "Direct referenced resource summary.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m34457(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        return l.C23286.m33528("Continue with the same tool; retry actions may select another reader. Copy complete action arguments.", l.C23286.m33524(jSONObject, str, "continue"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry"), l.C23286.m33524(l.C3937.m8469(), "mt_apk_list_entries", "verify_workspace"), l.C23286.m33524(l.C3937.m8471(), "mt_apk_dex_list_classes", "verify_workspace"), l.C23286.m33524(l.C3937.m8473(), "mt_apk_resource_list", "verify_workspace"), l.C23286.m33524(l.C3937.m8484(), "mt_apk_dex_read_class_outline", "verify_workspace"), l.C23286.m33524(l.C3937.m8466(), "mt_apk_read_text", "retry"), l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "retry"), l.C23286.m33524(l.C3937.m8470(), "mt_apk_resource_read", "retry"), l.C23286.m33524(l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id.")).add("editSessionId", l.C23286.m33517("string", "Non-empty edit session id.")).add("edits", l.C4963.m10062("type", "array", "description", "Atomic resource value edits. Runtime accepts 1..200 items; suggested batch size is 20.").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Resource locator string such as resource:0x7f010000. Copy from mt_apk_resource_read data.results[].locator.")).add("variant", l.C23286.m33517("string", "Exact resource variant to edit.")).add("targetVersion", l.C23286.m33517("string", "Semantic targetVersion as 16 lowercase hex digits, copied from the matching resource_read value for the same workspaceId, editSessionId, locator, and variant.")), "string", "Complete single-entry resource XML to compile and save.", "valueXml", "One resource value edit."))), "Arguments for mt_apk_resource_edit."), "mt_apk_resource_edit", "retry"));
    }
}
