package l;
/* compiled from: V6WN */
/* renamed from: l.ۖۘ᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C2329 implements l.InterfaceC18522 {
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m5278(l.C12385 c12385) {
        return m5279(c12385, bin.mt.json.JSON.NULL, c12385.f42059);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m5276(bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONArray jSONArray) {
        return bin.mt.json.JSON.object().add("ok", true).add(com.alipay.sdk.m.t.e.m, jSONObject).add(com.umeng.analytics.pro.d.O, bin.mt.json.JSON.NULL).add("nextActions", jSONArray == null ? bin.mt.json.JSON.array() : new bin.mt.json.JSONArray(jSONArray));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m5279(l.C12385 c12385, bin.mt.json.JSONValue jSONValue, bin.mt.json.JSONArray jSONArray) {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        java.lang.String str = c12385.f42061;
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONObject add = object.add("code", str);
        java.lang.String str2 = c12385.f42061;
        bin.mt.json.JSONObject add2 = add.add("message", "INVALID_ARGUMENT".equals(str2) ? "Correct the reported issues and retry. Additional issues may become apparent after correction." : c12385.getMessage()).add("severity", c12385.f42062).add("recoverable", c12385.f42058).add("retrySameArguments", false);
        bin.mt.json.JSONValue jSONValue2 = c12385.f42060;
        bin.mt.json.JSONArray jSONArray2 = jSONObject.getJSONArray("issues");
        if (jSONArray2 == null) {
            l.C4970 c4970 = new l.C4970();
            boolean equals = "INVALID_ARGUMENT".equals(str2);
            bin.mt.json.JSONArray jSONArray3 = c4970.f17600;
            if (equals) {
                java.lang.String str3 = "";
                java.lang.String string = jSONObject.getString("argument", "");
                java.lang.String string2 = jSONObject.getString("argumentPointer", null);
                if (string2 == null) {
                    string2 = l.C4970.m10070(string);
                }
                java.lang.String message = c12385.getMessage();
                java.lang.String str4 = message.startsWith("Missing ") ? "missing" : "format";
                bin.mt.json.JSONArray jSONArray4 = jSONObject.getJSONArray("allowedValues");
                java.lang.String string3 = jSONObject.getString("argumentRequirement", null);
                if (string3 != null) {
                    str4 = jSONObject.getString("argumentIssueCode", "format");
                    message = string3;
                } else if ("integer_range".equals(jSONObject.getString("argumentConstraint", ""))) {
                    str4 = "range";
                } else if (jSONArray4 != null && !jSONArray4.isEmpty()) {
                    java.lang.StringBuilder sb = new java.lang.StringBuilder("Expected ");
                    java.util.Iterator it = jSONArray4.iterator();
                    while (true) {
                        if (!it.hasNext()) {
                            break;
                        }
                        java.lang.String m10069 = l.C4970.m10069((bin.mt.json.JSONValue) it.next());
                        if (m10069.length() + sb.length() > 900) {
                            sb = new java.lang.StringBuilder("Use one of the values specified in this field's input definition");
                            break;
                        }
                        if (sb.length() > 9) {
                            sb.append(", ");
                        }
                        sb.append(m10069);
                    }
                    sb.append('.');
                    message = sb.toString();
                } else if (jSONValue2 != null && !jSONValue2.isNull()) {
                    boolean z = jSONValue2.isObject() || jSONValue2.isArray();
                    if (!z) {
                        str3 = jSONValue2.isString() ? jSONValue2.asString() : jSONValue2.toString();
                    }
                    if (z || (!str3.isEmpty() && message.contains(str3))) {
                        message = "The value does not meet this field's requirements. Check its input definition.";
                    }
                }
                c4970.m10072(string2, str4, message);
            }
            jSONArray2 = jSONArray3;
        }
        return bin.mt.json.JSON.object().add("ok", false).add(com.alipay.sdk.m.t.e.m, bin.mt.json.JSON.NULL).add(com.umeng.analytics.pro.d.O, add2.add("issues", jSONArray2).add("issuesTruncated", jSONObject.getBoolean("issuesTruncated", false)).add("diagnostics", (jSONObject.contains("issues") || "ARGUMENTS_TOO_COMPLEX".equals(str2) || jSONValue == null) ? bin.mt.json.JSON.NULL : jSONValue)).add("nextActions", jSONArray == null ? bin.mt.json.JSON.array() : new bin.mt.json.JSONArray(jSONArray));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m5277(l.C7928 c7928) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("pendingCheckCount", c7928.f27058);
        java.util.ArrayList<l.C5054> arrayList = c7928.f27059;
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        for (l.C5054 c5054 : arrayList) {
            bin.mt.json.JSONObject add2 = bin.mt.json.JSON.object().add("locator", l.C11603.m19311(c5054.f17957, c5054.f17958)).add("className", c5054.f17955).add("errorCode", c5054.f17954).add("message", c5054.f17950);
            java.lang.Integer num = c5054.f17951;
            bin.mt.json.JSONObject add3 = add2.add("line", num == null ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(num.intValue()));
            java.lang.Integer num2 = c5054.f17953;
            array.add(add3.add("column", num2 == null ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(num2.intValue())));
        }
        return m5276(add.add("failures", array).add("checkStatus", c7928.f27053).add("changedDexEntries", l.C3174.m6905(c7928.f27054)).add("changedClassCount", c7928.f27055).add("deletedClassCount", c7928.f27052).add("addedZipEntries", l.C3174.m6905(c7928.f27057)).add("changedZipEntries", l.C3174.m6905(c7928.f27056)).add("deletedZipEntries", l.C3174.m6905(c7928.f27060)), bin.mt.json.JSON.array());
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m5275() {
        return l.C4963.m10062("type", "array", "description", "Edit session prepare failures bound to locator. Success data describes current saved session failures. Error diagnostics describe prepare failures; use overlaySaved to distinguish saved text from rejected edits.").add("items", l.C13213.m21354(bin.mt.json.JSON.object().add("locator", l.C23286.m33520("string", "Failure text locator. Smali compile failures use dex_class because line and column are class-smali coordinates.")).add("className", l.C23286.m33520("string", "Dex class descriptor.")).add("errorCode", l.C23286.m33520("string", "Failure code.")).add("message", l.C23286.m33520("string", "Compiler error message.")).add("line", l.C23286.m33520("integer", "0-based line, or null.")), "integer", "0-based column, or null.", "column", "One edit session prepare failure."));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m5280(int i) {
        switch (i) {
            case 1:
                return "nop";
            case 2:
                return "move";
            case 3:
                return "move-param";
            case 4:
                return "move-exception";
            case 5:
                return "const";
            case 6:
                return "goto";
            case 7:
                return "if-eq";
            case 8:
                return "if-ne";
            case 9:
                return "if-lt";
            case 10:
                return "if-ge";
            case 11:
                return "if-le";
            case 12:
                return "if-gt";
            case 13:
                return "switch";
            case 14:
                return "add";
            case 15:
                return "sub";
            case 16:
                return "mul";
            case 17:
                return "div";
            case 18:
                return "rem";
            case 19:
                return "neg";
            case 20:
                return "and";
            case 21:
                return "or";
            case 22:
                return "xor";
            case 23:
                return "shl";
            case 24:
                return "shr";
            case 25:
                return "ushr";
            case 26:
                return "not";
            case 27:
                return "cmpl";
            case 28:
                return "cmpg";
            case 29:
                return "conv";
            case 30:
                return "to-byte";
            case 31:
                return "to-char";
            case 32:
                return "to-short";
            case 33:
                return "return";
            case 34:
                return "array-length";
            case 35:
                return "throw";
            case 36:
                return "monitor-enter";
            case 37:
                return "monitor-exit";
            case 38:
                return "aget";
            case 39:
                return "aput";
            case 40:
                return "new-instance";
            case 41:
                return "new-array";
            case 42:
                return "filled-new-array";
            case 43:
                return "check-cast";
            case 44:
                return "instance-of";
            case com.tencent.mm.opensdk.modelmsg.WXMediaMessage.IMediaObject.TYPE_BUSINESS_CARD /* 45 */:
                return "get-field";
            case 46:
                return "get-static";
            case 47:
                return "put-field";
            case 48:
                return "put-static";
            case 49:
                return "invoke-static";
            case 50:
                return "invoke-virtual";
            case 51:
                return "invoke-super";
            case 52:
                return "invoke-direct";
            case 53:
                return "invoke-interface";
            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish512Cipher.ROTATION_3_2 /* 54 */:
            default:
                return "unknown-".concat(l.C9562.m16494(i));
            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_1_3 /* 55 */:
                return "move-result";
            case 56:
                return "move-result-pseudo";
            case 57:
                return "fill-array-data";
            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish256Cipher.ROTATION_6_0 /* 58 */:
                return "invoke-polymorphic";
            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_2_6 /* 59 */:
                return "invoke-custom";
        }
    }
}
