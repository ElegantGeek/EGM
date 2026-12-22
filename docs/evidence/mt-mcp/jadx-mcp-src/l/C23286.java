package l;
/* compiled from: 76WC */
/* renamed from: l.᩺۠᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C23286 {
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33523(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("type", "object").add("additionalProperties", false);
        if (str != null) {
            add.add("description", str);
        }
        bin.mt.json.JSONObject add2 = add.add("properties", jSONObject);
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        for (java.lang.String str2 : jSONObject.names()) {
            array.add(str2);
        }
        add2.add(org.simpleframework.xml.core.AnnotationHandler.REQUIRED, array);
        return add;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33516(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONObject jSONObject2 = new bin.mt.json.JSONObject(jSONObject);
        jSONObject2.put("type", bin.mt.json.JSON.array().add("object").add("null"));
        return jSONObject2;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33526(java.lang.String str, bin.mt.json.JSONObject jSONObject, bin.mt.json.JSONObject jSONObject2, bin.mt.json.JSONObject jSONObject3) {
        return m33523(bin.mt.json.JSON.object().add("ok", m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the tool call succeeded.")).add(com.alipay.sdk.m.t.e.m, m33516(jSONObject)).add(com.umeng.analytics.pro.d.O, m33516(jSONObject2)).add("nextActions", jSONObject3), str);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33518(bin.mt.json.JSONObject jSONObject) {
        return m33523(bin.mt.json.JSON.object().add("code", m33517("string", "Business error code.")).add("message", m33517("string", "Human-readable error message.")).add("severity", m33529("info: informational condition; warning: expected or correctable rejection; fatal: blocking execution, access, or capability failure under current conditions, not a permanently impossible task. Use recoverable and retrySameArguments to decide recovery; severity alone does not determine retry.", "info", "warning", "fatal")).add("recoverable", m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this task has a correction path, possibly by correcting arguments or changing state. This does not imply retrying unchanged arguments, guarantee success, or authorize a different target, access, or destructive scope. nextActions may be empty when the correction requires caller judgment.")).add("retrySameArguments", m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether retrying the same arguments is appropriate.")).add("issues", bin.mt.json.JSON.object().add("type", "array").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, m33517("string", "JSON Pointer relative to tool arguments; empty string denotes the root. Array indexes are zero-based. May identify a containing object when the exact path is too long.")).add("code", m33529("Parameter problem category.", "missing", "unknown_field", "duplicate_field", "type", "enum", "range", "format", "conflict")), "string", "Requirement to satisfy.", "message", null)).add("description", "Parameter issues, up to 32 and 16384 Unicode code points of minified JSON. Usually empty for non-parameter errors. No input values are echoed.")).add("issuesTruncated", m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Reporting stopped at its issue or character limit. false does not mean every possible check has completed.")).add("diagnostics", m33516(jSONObject)), "Tool error details when ok=false.");
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33517(java.lang.String str, java.lang.String str2) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("type", str);
        if (str2 != null) {
            add.add("description", str2);
        }
        return add;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33520(java.lang.String str, java.lang.String str2) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("type", bin.mt.json.JSON.array().add(str).add("null"));
        add.add("description", str2);
        return add;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33519(java.lang.String str) {
        return l.C4963.m10062("type", "array", "description", str).add("items", m33517("string", "String value."));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33527(java.lang.String str, java.lang.String str2) {
        return m33517("string", str2).add("enum", bin.mt.json.JSON.array().add(str));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33529(java.lang.String str, java.lang.String... strArr) {
        bin.mt.json.JSONObject m33517 = m33517("string", str);
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        for (java.lang.String str2 : strArr) {
            array.add(str2);
        }
        return m33517.add("enum", array);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33521(java.lang.String str, java.lang.String... strArr) {
        bin.mt.json.JSONObject m33529 = m33529(str, strArr);
        m33529.put("type", bin.mt.json.JSON.array("string", "null"));
        m33529.getJSONArray("enum").add(bin.mt.json.JSON.NULL);
        return m33529;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33528(java.lang.String str, bin.mt.json.JSONObject... jSONObjectArr) {
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.LinkedHashMap linkedHashMap = new java.util.LinkedHashMap();
        for (bin.mt.json.JSONObject jSONObject : jSONObjectArr) {
            bin.mt.json.JSONObject jSONObject2 = new bin.mt.json.JSONObject(jSONObject.getJSONObject("properties"));
            bin.mt.json.JSONObject jSONObject3 = jSONObject2.getJSONObject("purpose");
            jSONObject2.remove("purpose");
            java.lang.String jSONValue = new bin.mt.json.JSONObject(jSONObject).put("properties", jSONObject2).toString();
            bin.mt.json.JSONArray jSONArray = (bin.mt.json.JSONArray) linkedHashMap.get(jSONValue);
            if (jSONArray == null) {
                bin.mt.json.JSONArray jSONArray2 = new bin.mt.json.JSONArray(jSONObject3.getJSONArray("enum"));
                linkedHashMap.put(jSONValue, jSONArray2);
                jSONObject2.put("purpose", new bin.mt.json.JSONObject(jSONObject3).put("enum", jSONArray2));
                array.add(new bin.mt.json.JSONObject(jSONObject).put("properties", new bin.mt.json.JSONObject(jSONObject.getJSONObject("properties")).put("purpose", jSONObject2.getJSONObject("purpose"))));
            } else {
                java.util.Iterator it = jSONObject3.getJSONArray("enum").iterator();
                while (it.hasNext()) {
                    bin.mt.json.JSONValue jSONValue2 = (bin.mt.json.JSONValue) it.next();
                    if (!jSONArray.values().contains(jSONValue2)) {
                        jSONArray.add(jSONValue2);
                    }
                }
            }
        }
        return l.C4963.m10062("type", "array", "description", str).add("items", bin.mt.json.JSON.object().add("anyOf", array));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33525(java.lang.String str) {
        return l.C4963.m10062("type", "array", "description", str).add("items", m33523(bin.mt.json.JSON.object(), "Unused nextActions item; this array is always empty."));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33524(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String str2) {
        return m33523(bin.mt.json.JSON.object().add("tool", m33527(str, "Tool to call.")).add("purpose", m33527(str2, "Action purpose.")).add("description", m33517("string", "Why this action is useful.")).add("arguments", m33522(jSONObject).put("description", "Copy these arguments unchanged. Parameter meanings are defined by the target tool inputSchema.")), (java.lang.String) null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m33522(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONObject jSONObject2 = new bin.mt.json.JSONObject(jSONObject);
        jSONObject2.remove("description");
        bin.mt.json.JSONObject jSONObject3 = jSONObject.getJSONObject("properties");
        if (jSONObject3 != null) {
            bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
            java.util.Iterator it = jSONObject3.iterator();
            while (it.hasNext()) {
                bin.mt.json.JSONObject.Member member = (bin.mt.json.JSONObject.Member) it.next();
                object.add(member.getName(), m33522(member.getValue().asObject()));
            }
            jSONObject2.put("properties", object);
        }
        bin.mt.json.JSONObject jSONObject4 = jSONObject.getJSONObject("items");
        if (jSONObject4 != null) {
            jSONObject2.put("items", m33522(jSONObject4));
        }
        return jSONObject2;
    }
}
