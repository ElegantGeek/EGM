package l;
/* compiled from: U5B8 */
/* renamed from: l.ۢ᩻ۖ  reason: contains not printable characters */
/* loaded from: classes.dex */
public class C10085 implements l.InterfaceC10658 {
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static byte m17221(byte b) {
        return (byte) ((b & 255) >>> 4);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m17226(boolean z) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Opened APK workspace id.")).add("editSessionId", l.C23286.m33517("string", "Edit session id, or empty for the original APK.")).add("locator", l.C23286.m33517("string", z ? "Exact dex_class locator copied from class listing or search." : "Exact dex_class, dex_field or dex_method locator."));
        if (z) {
            add.add("members", l.C23286.m33529("Member kinds to return. Suggested methods when exploring method logic.", org.bouncycastle.jcajce.provider.config.ProviderConfigurationPermission.ALL_STR, "fields", "methods"));
        } else {
            add.add("methodResolution", l.C23286.m33529("For methods, suggested dispatch: calls that may reach the target; exact compares bytecode references; slot selects the visible override family. For fields/classes use not_applicable.", "exact", "slot", "dispatch", "not_applicable"));
        }
        bin.mt.json.JSONObject add2 = add.add("view", l.C23286.m33529("Suggested compact; full adds metadata and reference details. Changing view on continuation affects the next page only. To reread a page, reuse its original request with a different view.", "compact", "full"));
        java.lang.StringBuilder sb = new java.lang.StringBuilder("Maximum records on this page; 1..");
        sb.append(z ? 1000 : 200);
        sb.append(", suggested 50.");
        bin.mt.json.JSONObject add3 = add2.add("limit", l.C23286.m33517("integer", sb.toString()));
        java.lang.StringBuilder sb2 = new java.lang.StringBuilder("Page body budget in Unicode code points; 128..131072, suggested 16384. Counts the requested view's minified JSON for ");
        sb2.append(z ? "class, fields and methods" : "refs");
        sb2.append(", including keys and escaping; excludes target, pagination and nextActions. Whole records only. Does not limit analysis time.");
        add3.add("maxChars", l.C23286.m33517("integer", sb2.toString())).add("cursor", l.C23286.m33517("string", "Empty initially. Continue through the returned action; view, limit and maxChars may change. Keep target, session and query settings unchanged. Invalid or changed cursors require restarting with an empty cursor."));
        return l.C23286.m33523(add, (java.lang.String) null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m17231(java.util.List list, java.util.List list2) {
        if (list.size() != list2.size()) {
            return false;
        }
        int size = list.size();
        for (int i = 0; i < size; i++) {
            if (!list.get(i).equals(list2.get(i))) {
                return false;
            }
        }
        return true;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m17230(java.util.AbstractCollection abstractCollection, java.util.AbstractCollection abstractCollection2) {
        if (abstractCollection.size() != abstractCollection2.size()) {
            return false;
        }
        return m17229((java.lang.Iterable) abstractCollection, (java.lang.Iterable) abstractCollection2);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m17219(boolean z) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Normalized target locator."));
        if (z) {
            add.add(org.simpleframework.xml.strategy.Name.LABEL, l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("javaName", l.C23286.m33520("string", "Java-style class name.")).add("classHeader", l.C23286.m33520("string", "Smali class declaration.")).add("super", l.C23286.m33520("string", "Superclass descriptor.")).add("implements", l.C23286.m33519("Interface descriptors.")).add("source", l.C23286.m33520("string", "Debug source filename; not an entry path.")), "Class metadata in full view; null in compact view."))).add("fields", m17225(m17224(m17227(false, false), m17227(false, true)), "Current page fields, in declaration order.")).add("methods", m17225(m17224(m17227(true, false), m17227(true, true)), "Current page methods, in declaration order."));
        } else {
            add.add("referenceKind", l.C23286.m33529("Incoming instruction reference kind.", "method_call", "field_access", "type_reference")).add("refs", m17225(m17224(m17218(false), m17218(true)), "One record per incoming reference, in stable traversal order."));
        }
        add.add("pagination", l.C23286.m33523(bin.mt.json.JSON.object().add("hasMore", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether another page is available. When true, continue even if this page is empty.")).add("totalAvailableCount", l.C23286.m33520("integer", z ? "Total members after filtering." : "Null; the total reference count is unknown.")).add("stopReason", l.C23286.m33529("end: query complete; limit: record limit reached; maxChars: next whole record does not fit. Known completion takes precedence, then limit. A final empty end page is possible.", "end", "limit", "maxChars")), "hasMore=true has exactly one continue action; false means end and no continue. Retry actions are not next pages."));
        bin.mt.json.JSONObject m33524 = l.C23286.m33524(m17226(z), z ? "mt_apk_dex_read_class_outline" : "mt_apk_dex_xref", "continue");
        m33524.getJSONObject("properties").put("purpose", l.C23286.m33529("Continue unread records or recover a failed request.", "continue", "retry"));
        m33524.getJSONObject("properties").getJSONObject("arguments").put("description", "Complete arguments for the indicated action; copy them directly.");
        return l.C23286.m33526("DEX analysis page. All records follow the requested compact/full view; omitted compact fields do not imply zero or absence.", l.C23286.m33523(add, "Page data."), l.C23286.m33518(l.C23286.m33523(bin.mt.json.JSON.object().add("requiredMaxChars", l.C23286.m33520("integer", "Body budget needed for the failed request's view, including required metadata and the first unread record. May exceed 131072. A retry action may use compact with a different budget; null for other errors.")), "Body budget diagnostic.")), l.C23286.m33528("Continue or recover; only purpose=continue indicates another page.", m33524, l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry"), l.C23286.m33524(l.C3937.m8471(), "mt_apk_dex_list_classes", "verify_workspace")));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m17229(java.lang.Iterable iterable, java.lang.Iterable iterable2) {
        java.util.Iterator it = iterable.iterator();
        java.util.Iterator it2 = iterable2.iterator();
        while (it.hasNext() && it2.hasNext()) {
            if (!l.C24189.equals(it.next(), it2.next())) {
                return false;
            }
        }
        return (it.hasNext() || it2.hasNext()) ? false : true;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m17225(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        return l.C4963.m10062("type", "array", "description", str).add("items", jSONObject);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m17224(bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONObject jSONObject2) {
        return bin.mt.json.JSON.object().add("anyOf", bin.mt.json.JSON.array().add(jSONObject).add(jSONObject2));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m17228(char c, char c2) {
        char upperCase;
        if (c < 'a') {
            upperCase = c;
        } else {
            upperCase = c <= 'z' ? (char) (c - ' ') : java.lang.Character.toUpperCase(c);
        }
        return upperCase == (c2 < 'a' ? c2 : c2 <= 'z' ? (char) (c2 + 65504) : java.lang.Character.toUpperCase(c2)) || m17222(c) == m17222(c2);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m17227(boolean z, boolean z2) {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        if (z2) {
            object.add("locator", l.C23286.m33517("string", "Exact member locator for follow-up reads; reuse workspace/session.")).add("name", l.C23286.m33517("string", "Original member name."));
        }
        java.lang.StringBuilder sb = new java.lang.StringBuilder("Original member signature, not a locator. Form ");
        sb.append(z ? "dex_method:" : "dex_field:");
        sb.append(" + class descriptor + -> + sig for follow-up reads.");
        object.add("sig", l.C23286.m33517("string", sb.toString())).add(com.umeng.analytics.pro.am.Q, l.C23286.m33517("string", "Smali access flags."));
        if (z) {
            object.add("instructionCount", l.C23286.m33517("integer", "Instruction count; zero for no body."));
            if (z2) {
                object.add("stringRefCount", l.C23286.m33517("integer", "String reference count.")).add("resourceRefCount", l.C23286.m33517("integer", "Resource reference count.")).add("invokeCount", l.C23286.m33517("integer", "Invoke count.")).add("interestingStrings", l.C23286.m33519("Bounded string samples, not all references.")).add("interestingInvokes", l.C23286.m33519("Up to 5 distinct complete Smali method references in first-occurrence order, e.g. Lpkg/Type;->run(I)Z. Prepend dex_method: for a locator; implementations may be outside this APK. Samples do not identify runtime dispatch targets."));
            }
        } else if (z2) {
            object.add("constantValue", l.C23286.m33520("string", "Static final initial-value preview, or null.")).add("constantValueTruncated", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Initial-value preview is truncated."));
        }
        return l.C23286.m33523(object, z2 ? "Full member." : "Compact member.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static char m17222(char c) {
        return c >= 'A' ? (c < 'a' || c > 'z') ? c <= 'Z' ? (char) (c + ' ') : java.lang.Character.toLowerCase(c) : c : c;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m17218(boolean z) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("sourceLocator", l.C23286.m33517("string", "Containing dex_method. First pass to mt_apk_dex_read_pseudocode.reads[].locator with the request workspace/session.")).add("instructionIndex", l.C23286.m33517("integer", "Zero-based instruction ordinal within the containing method; not a byte offset.")).add("matchKind", l.C23286.m33529("Why this reference matched.", "exact_reference", "same_virtual_slot", "possible_virtual_dispatch", "super_call")).add("dispatchCertainty", l.C23286.m33529("exact: resolved target; possible: dispatch may reach target; not_applicable: no runtime target certainty is claimed, including some method references and all field/type references.", "exact", "possible", "not_applicable"));
        if (z) {
            add.add("referenceOperand", l.C23286.m33517("string", "Raw instruction reference: owner->name(params)return for methods, owner->name:type for fields, or a type descriptor. May differ from the queried target; see dispatchCertainty for method target certainty.")).add("opcode", l.C23286.m33517("string", "Instruction opcode."));
        }
        return l.C23286.m33523(add, z ? "Full reference." : "Compact reference.");
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static short m17220(int i, byte[] bArr) {
        return (short) ((bArr[i] & 255) | (bArr[i + 1] << 8));
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static int m17217(int i, byte[] bArr) {
        return (bArr[i] & 255) | ((bArr[i + 1] & 255) << 8);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m17223(int i, byte[] bArr) {
        int i2 = i + 2;
        int i3 = (bArr[i + 1] & 255) << 8;
        return (bArr[i + 3] << 24) | i3 | (bArr[i] & 255) | ((bArr[i2] & 255) << 16);
    }
}
