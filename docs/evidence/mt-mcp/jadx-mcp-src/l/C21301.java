package l;
/* compiled from: S79P */
/* renamed from: l.᩷ܰ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C21301 {

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static final java.lang.String[] f73099 = {"smali", "native_symbols", "native_strings", "resource_table_file_paths"};

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m31178(bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONObject jSONObject2, java.lang.String str) {
        bin.mt.json.JSONObject m8473;
        jSONObject.add("items", l.C4963.m10062("type", "array", "description", "Current page items.").add("items", jSONObject2)).add("pagination", l.C23286.m33516(l.C6935.m13103(true)));
        java.lang.String str2 = "Result for " + str + ". data.items contains the current page; nextActions carries continuation or recovery calls.";
        bin.mt.json.JSONObject m33523 = l.C23286.m33523(jSONObject, "Successful list data.");
        bin.mt.json.JSONObject m33518 = l.C23286.m33518(l.C4806.m9751());
        char c = 65535;
        switch (str.hashCode()) {
            case -1647254348:
                if (str.equals("mt_apk_resource_list")) {
                    c = 0;
                    break;
                }
                break;
            case -1346956598:
                if (str.equals("mt_apk_list_entries")) {
                    c = 1;
                    break;
                }
                break;
            case -22322168:
                if (str.equals("mt_apk_dex_list_classes")) {
                    c = 2;
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
                m8473 = l.C3937.m8473();
                break;
            case 1:
                m8473 = l.C3937.m8469();
                break;
            case 2:
                m8473 = l.C3937.m8471();
                break;
            default:
                throw new java.lang.IllegalArgumentException(str);
        }
        return l.C23286.m33526(str2, m33523, m33518, l.C23286.m33528("Executable continue or recovery actions; copy arguments directly.", l.C23286.m33524(m8473, str, "continue"), l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry"), l.C23286.m33524(l.C3937.m8469(), "mt_apk_list_entries", "verify_workspace"), l.C23286.m33524(l.C3937.m8471(), "mt_apk_dex_list_classes", "verify_workspace"), l.C23286.m33524(l.C3937.m8473(), "mt_apk_resource_list", "verify_workspace")));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m31177(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONValue add;
        bin.mt.json.JSONValue add2;
        bin.mt.json.JSONObject add3;
        bin.mt.json.JSONObject add4 = bin.mt.json.JSON.object().add("workspaceId", jSONObject.getString("workspaceId", null)).add("temporary", jSONObject.getBoolean("temporary", false)).add("apkFileName", jSONObject.getString("apkFileName", null)).add("packageName", jSONObject.getString("packageName", null)).add("versionName", jSONObject.getString("versionName", null)).add("versionCode", l.C3174.m6904(jSONObject.get("versionCode"))).add("minSdk", l.C3174.m6904(jSONObject.get("minSdk"))).add("targetSdk", l.C3174.m6904(jSONObject.get("targetSdk"))).add("appLabel", jSONObject.getString("appLabel", null)).add("installedApp", jSONObject.getJSONObject("installedApp") == null ? bin.mt.json.JSON.NULL : jSONObject.getJSONObject("installedApp"));
        bin.mt.json.JSONObject jSONObject2 = jSONObject.getJSONObject("counts");
        if (jSONObject2 == null) {
            add = bin.mt.json.JSON.NULL;
        } else {
            add = bin.mt.json.JSON.object().add("zipEntries", jSONObject2.getInt("zipEntries", 0)).add("dexEntries", jSONObject2.getInt("dexEntries", 0)).add("xmlEntries", jSONObject2.getInt("xmlEntries", 0)).add("classes", jSONObject2.getInt("classes", 0));
        }
        bin.mt.json.JSONObject add5 = add4.add("counts", add);
        bin.mt.json.JSONObject jSONObject3 = jSONObject.getJSONObject("capabilities");
        if (jSONObject3 == null) {
            add2 = bin.mt.json.JSON.NULL;
        } else {
            add2 = bin.mt.json.JSON.object().add("canReadAxml", jSONObject3.getBoolean("canReadAxml", false)).add("canSearchDexNames", jSONObject3.getBoolean("canSearchDexNames", false)).add("canSearchDexStrings", jSONObject3.getBoolean("canSearchDexStrings", false)).add("canReadResourceTable", jSONObject3.getBoolean("canReadResourceTable", false));
        }
        bin.mt.json.JSONObject add6 = add5.add("capabilities", add2);
        bin.mt.json.JSONObject jSONObject4 = jSONObject.getJSONObject("signature");
        if (jSONObject4 == null) {
            add3 = l.C16085.m24756("available", "signaturePresent", false, false).add("schemes", bin.mt.json.JSON.array()).add("hasDifferentCertificates", false).add("certificates", bin.mt.json.JSON.array()).add(com.umeng.analytics.pro.d.O, "Signature summary is unavailable.");
        } else {
            bin.mt.json.JSONObject add7 = bin.mt.json.JSON.object().add("available", jSONObject4.getBoolean("available", false)).add("signaturePresent", jSONObject4.getBoolean("signaturePresent", false)).add("schemes", m31174(jSONObject4.getJSONArray("schemes"))).add("hasDifferentCertificates", jSONObject4.getBoolean("hasDifferentCertificates", false));
            bin.mt.json.JSONArray jSONArray = jSONObject4.getJSONArray("certificates");
            bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
            if (jSONArray != null) {
                java.util.Iterator it = jSONArray.iterator();
                while (it.hasNext()) {
                    bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
                    array.add(bin.mt.json.JSON.object().add("schemes", m31174(asObject.getJSONArray("schemes"))).add("sha256", asObject.getString("sha256", null)));
                }
            }
            add3 = add7.add("certificates", array).add(com.umeng.analytics.pro.d.O, jSONObject4.getString(com.umeng.analytics.pro.d.O, null));
        }
        return l.C2329.m5276(add6.add("signature", add3).add("resourceTableSummaryError", jSONObject.getString("resourceTableSummaryError", null)), jSONObject.getJSONArray("nextActions"));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m31181(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        jSONObject.add("virtualAddress", l.C23286.m33520("string", "SO-local virtual address as lowercase 0x hex, or null.")).add("fileOffset", l.C23286.m33520("string", "SO-local file offset as lowercase 0x hex, or null.")).add("readBytesByteOffset", l.C23286.m33520("integer", "Decimal byteOffset safe to pass to mt_apk_read_bytes, or null when unavailable or outside the integer range.")).add("byteSize", l.C23286.m33517("integer", "Non-negative. ".concat(str))).add("xrefAddressKind", l.C23286.m33521("addressKind to pass to mt_apk_native_xref, or null when xref is not directly available.", "virtual", "file_offset")).add("xrefAddress", l.C23286.m33520("string", "Address string to pass to mt_apk_native_xref, or null when unavailable."));
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONArray m31174(bin.mt.json.JSONArray jSONArray) {
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        if (jSONArray != null) {
            java.util.Iterator it = jSONArray.iterator();
            while (it.hasNext()) {
                bin.mt.json.JSONValue jSONValue = (bin.mt.json.JSONValue) it.next();
                if (jSONValue != null && jSONValue.isString()) {
                    array.add(jSONValue.asString());
                }
            }
        }
        return array;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m31180(bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONObject jSONObject2) {
        bin.mt.json.JSONValue add;
        bin.mt.json.JSONObject jSONObject3 = jSONObject2.getJSONObject("matchOffsets");
        if (jSONObject3 == null) {
            add = bin.mt.json.JSON.NULL;
        } else {
            add = bin.mt.json.JSON.object().add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, jSONObject3.getString(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, "")).add("textStartOffset", jSONObject3.getInt("textStartOffset", 0)).add("textTruncated", jSONObject3.getBoolean("textTruncated", false)).add("start", jSONObject3.getInt("start", 0)).add("end", jSONObject3.getInt("end", 0));
        }
        jSONObject.add("matchOffsets", add);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m31182(bin.mt.json.JSONObject jSONObject, java.lang.String... strArr) {
        if (jSONObject == null) {
            throw new java.lang.IllegalArgumentException("Native search hit is missing nativeLocation");
        }
        for (java.lang.String str : strArr) {
            if (!jSONObject.contains(str)) {
                throw new java.lang.IllegalArgumentException(l.C0226.m880("Native search nativeLocation is missing ", str));
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONArray m31175(bin.mt.json.JSONArray jSONArray) {
        java.lang.String[] strArr = {"mt_apk_search_structured", "mt_apk_dex_xref", "mt_apk_workspace_open"};
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        if (jSONArray != null) {
            java.util.Iterator it = jSONArray.iterator();
            while (it.hasNext()) {
                bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
                java.lang.String string = asObject.getString("tool", null);
                int i = 0;
                while (true) {
                    if (i >= 3) {
                        break;
                    } else if (strArr[i].equals(string)) {
                        array.add(new bin.mt.json.JSONObject(asObject));
                        break;
                    } else {
                        i++;
                    }
                }
            }
        }
        return array;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m31176() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, l.C23286.m33517("string", "Continuous window of the actual searched candidate, including decoded text or normalized name aliases. Limited to 240 Unicode code points and the response preview budget; may be empty when that budget is exhausted.")).add("textStartOffset", l.C23286.m33517("integer", "Start offset of text in the original candidate.")).add("textTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether text omits any part of the original candidate, including response budget truncation.")).add("start", l.C23286.m33517("integer", "Inclusive match start in the original candidate.")), "integer", "Exclusive match end in the original candidate; may exceed textStartOffset plus text length when truncated.", "end", "Match offsets and a bounded candidate text window when includeMatchOffsets=true. All offsets are zero-based UTF-16 positions in the original searched candidate, not byte offsets or edit ranges. Subtract textStartOffset from start/end to locate the match within text; a truncated window may omit part or all of the match.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m31179(java.lang.String str) {
        return l.C23286.m33521(str, org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, "styled_text", "number", org.simpleframework.xml.transform.ClassTransform.BOOLEAN, com.google.android.material.color.ColorResourcesTableCreator.RESOURCE_TYPE_NAME_COLOR, "dimension", "fraction", org.simpleframework.xml.strategy.Name.REFER, org.simpleframework.xml.core.AnnotationHandler.ATTRIBUTE, "file_path", "item_list", "null_value", "unparsed");
    }
}
