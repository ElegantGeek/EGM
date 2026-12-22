package l;
/* compiled from: C7AH */
/* renamed from: l.ۨ۠᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public class C11793 extends l.AbstractC7913 {

    /* renamed from: ۖ  reason: not valid java name and contains not printable characters */
    public final l.InterfaceC18257 f40441;

    /* renamed from: ۘ  reason: not valid java name and contains not printable characters */
    public final int f40442;

    /* renamed from: ۤ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f40443;

    /* renamed from: ۧ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f40444;

    /* renamed from: ۬  reason: not valid java name and contains not printable characters */
    public final l.C7253 f40445;

    /* renamed from: ܶ  reason: not valid java name and contains not printable characters */
    public final l.C22568 f40446;

    /* renamed from: ܽ  reason: not valid java name and contains not printable characters */
    public final l.C6047 f40447;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final l.C21560 m19586(l.C19404 c19404) {
        java.lang.String str;
        l.C21560 m19587;
        try {
            try {
                bin.mt.json.JSONValue parse = bin.mt.json.JSON.parse(m19580(c19404), 64, 65536, 64, 128);
                boolean isArray = parse.isArray();
                l.C6047 c6047 = this.f40447;
                if (!isArray) {
                    if (parse.isObject()) {
                        bin.mt.json.JSONObject asObject = parse.asObject();
                        if (!"initialize".equals(m19583(asObject))) {
                            java.lang.String str2 = (java.lang.String) c19404.f67299.get("mcp-protocol-version");
                            if (str2 == null) {
                                str2 = "2025-03-26";
                            }
                            if (!this.f40445.f25011.contains(str2)) {
                                return l.C4611.m9512(l.EnumC5039.BAD_REQUEST, asObject.get("id"), -32600, "Invalid MCP-Protocol-Version");
                            }
                        }
                        if (asObject.get(com.alipay.sdk.m.t.e.s) == null && (asObject.get(com.alipay.sdk.m.y.o.c) != null || asObject.get(com.umeng.analytics.pro.d.O) != null)) {
                            return m19581(asObject) ? l.AbstractC7913.m14638(l.EnumC5039.ACCEPTED, "text/plain; charset=UTF-8", "") : l.AbstractC7913.m14638(l.EnumC5039.BAD_REQUEST, "text/plain; charset=UTF-8", "Invalid JSON-RPC response");
                        }
                        l.C17538 m11960 = c6047.m11960(asObject);
                        l.InterfaceC9349 interfaceC9349 = m11960.f59805;
                        bin.mt.json.JSONValue jSONValue = m11960.f59806;
                        return jSONValue == null ? l.AbstractC7913.m14638(interfaceC9349, "text/plain; charset=UTF-8", "") : l.AbstractC7913.m14638(interfaceC9349, "application/json", jSONValue.toString());
                    }
                    return l.C4611.m9512(l.EnumC5039.BAD_REQUEST, bin.mt.json.JSON.NULL, -32600, "Invalid Request");
                }
                bin.mt.json.JSONArray asArray = parse.asArray();
                l.C21560 m195872 = m19587(c19404);
                if (m195872 != null) {
                    return m195872;
                }
                if (asArray.size() == 0) {
                    return l.C4611.m9512(l.EnumC5039.BAD_REQUEST, bin.mt.json.JSON.NULL, -32600, "Invalid Request");
                }
                java.util.Iterator it = asArray.iterator();
                boolean z = false;
                boolean z2 = false;
                while (it.hasNext()) {
                    bin.mt.json.JSONValue jSONValue2 = (bin.mt.json.JSONValue) it.next();
                    if (jSONValue2.isObject()) {
                        bin.mt.json.JSONObject asObject2 = jSONValue2.asObject();
                        if (asObject2.get(com.alipay.sdk.m.t.e.s) == null && (asObject2.get(com.alipay.sdk.m.y.o.c) != null || asObject2.get(com.umeng.analytics.pro.d.O) != null)) {
                            if (!m19581(jSONValue2.asObject())) {
                                return l.AbstractC7913.m14638(l.EnumC5039.BAD_REQUEST, "text/plain; charset=UTF-8", "Invalid JSON-RPC response batch");
                            }
                            z = true;
                        }
                    }
                    z2 = true;
                }
                if (z) {
                    return z2 ? l.AbstractC7913.m14638(l.EnumC5039.BAD_REQUEST, "text/plain; charset=UTF-8", "JSON-RPC response batches cannot contain requests or notifications") : l.AbstractC7913.m14638(l.EnumC5039.ACCEPTED, "text/plain; charset=UTF-8", "");
                }
                l.C8921 c8921 = new l.C8921();
                java.util.Iterator it2 = asArray.iterator();
                while (it2.hasNext()) {
                    bin.mt.json.JSONValue jSONValue3 = (bin.mt.json.JSONValue) it2.next();
                    if (jSONValue3.isObject()) {
                        bin.mt.json.JSONObject asObject3 = jSONValue3.asObject();
                        if ("initialize".equals(m19583(asObject3))) {
                            if (!m19582(asObject3)) {
                                c8921.m15740(l.C4611.m9510(-32600, asObject3.get("id"), "Initialize requests must not be batched"));
                            }
                        } else if (c8921.f30809 < 4194304) {
                            bin.mt.json.JSONValue jSONValue4 = c6047.m11960(asObject3).f59806;
                            if (jSONValue4 != null) {
                                c8921.m15740(jSONValue4);
                            }
                        } else if (!m19582(asObject3)) {
                            c8921.m15740(l.C4611.m9510(-32000, asObject3.get("id"), "Batch response budget reached; this request was not executed. Send it separately."));
                        }
                    } else {
                        c8921.m15740(l.C4611.m9510(-32600, bin.mt.json.JSON.NULL, "Invalid Request"));
                    }
                }
                java.util.ArrayList arrayList = c8921.f30808;
                if (arrayList.isEmpty()) {
                    return l.AbstractC7913.m14638(l.EnumC5039.ACCEPTED, "text/plain; charset=UTF-8", "");
                }
                arrayList.add(new java.io.ByteArrayInputStream(l.C8921.f30806));
                return new l.C21560(l.EnumC5039.OK, "application/json", new java.io.SequenceInputStream(java.util.Collections.enumeration(arrayList)), c8921.f30809);
            } catch (bin.mt.json.JSONParseException.LimitExceeded e) {
                bin.mt.json.JSONParseException.LimitExceeded.Kind kind = e.getKind();
                if (kind != bin.mt.json.JSONParseException.LimitExceeded.Kind.ROOT_ARRAY_ITEMS || (m19587 = m19587(c19404)) == null) {
                    int i = l.C21618.f74059[kind.ordinal()];
                    if (i == 1) {
                        str = "Batch exceeds 64 items";
                    } else if (i == 2) {
                        str = "Request exceeds 65536 JSON values";
                    } else if (i == 3) {
                        str = "Request exceeds 64 nested JSON containers";
                    } else if (i != 4) {
                        throw new java.lang.IncompatibleClassChangeError();
                    } else {
                        str = "Request contains a JSON number longer than 128 characters";
                    }
                    return l.C4611.m9512(l.EnumC5039.PAYLOAD_TOO_LARGE, bin.mt.json.JSON.NULL, -32600, str.concat("; no requests were executed."));
                }
                return m19587;
            } catch (bin.mt.json.JSONParseException unused) {
                return l.C4611.m9512(l.EnumC5039.BAD_REQUEST, bin.mt.json.JSON.NULL, -32700, "Parse error");
            }
        } catch (java.lang.Exception e2) {
            l.EnumC5039 enumC5039 = e2 instanceof l.C22996 ? ((l.C22996) e2).f78277 : null;
            l.EnumC5039 enumC50392 = l.EnumC5039.PAYLOAD_TOO_LARGE;
            l.C21560 m14638 = enumC5039 == enumC50392 ? l.AbstractC7913.m14638(enumC50392, "text/plain; charset=UTF-8", "MCP request body exceeds 8388608 bytes. Use smaller requests or compact JSON.") : enumC5039 == l.EnumC5039.UNSUPPORTED_MEDIA_TYPE ? l.AbstractC7913.m14638(enumC5039, "text/plain; charset=UTF-8", e2.getMessage()) : l.C4611.m9512(l.EnumC5039.BAD_REQUEST, bin.mt.json.JSON.NULL, -32600, "Invalid Request");
            m14638.m31483();
            return m14638;
        }
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static boolean m19581(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get("jsonrpc");
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("id");
        bin.mt.json.JSONValue jSONValue3 = jSONObject.get(com.alipay.sdk.m.y.o.c);
        bin.mt.json.JSONValue jSONValue4 = jSONObject.get(com.umeng.analytics.pro.d.O);
        boolean z = jSONValue2 != null && (jSONValue2.isString() || jSONValue2.isNumber() || jSONValue2.isNull());
        boolean z2 = (jSONValue3 == null) != (jSONValue4 == null);
        if (jSONValue != null && jSONValue.isString() && com.umeng.commonsdk.internal.crash.UMCrashManager.CM_VERSION.equals(jSONValue.asString()) && z && z2) {
            if (jSONValue4 == null) {
                return true;
            }
            if (jSONValue4.isObject()) {
                bin.mt.json.JSONValue jSONValue5 = jSONValue4.asObject().get("code");
                bin.mt.json.JSONValue jSONValue6 = jSONValue4.asObject().get("message");
                if (jSONValue5 != null && jSONValue5.isNumber() && jSONValue6 != null && jSONValue6.isString()) {
                    try {
                        jSONValue5.asLong();
                        return true;
                    } catch (java.lang.NumberFormatException unused) {
                    }
                }
            }
        }
        return false;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static boolean m19582(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get("jsonrpc");
        return jSONObject.get("id") == null && jSONValue != null && jSONValue.isString() && com.umeng.commonsdk.internal.crash.UMCrashManager.CM_VERSION.equals(jSONValue.asString()) && m19583(jSONObject) != null;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m19584(java.lang.String str) {
        int i;
        if (str == null) {
            return;
        }
        int i2 = 0;
        int i3 = 0;
        while (i2 < str.length()) {
            char charAt = str.charAt(i2);
            if (charAt < 128) {
                i3++;
            } else if (charAt < 2048) {
                i3 += 2;
            } else if (java.lang.Character.isHighSurrogate(charAt) && (i = i2 + 1) < str.length() && java.lang.Character.isLowSurrogate(str.charAt(i))) {
                i3 += 4;
                i2 = i;
            } else {
                i3 += 3;
            }
            if (i3 > 8388608) {
                throw new l.C22996(l.EnumC5039.PAYLOAD_TOO_LARGE, "Request body too large");
            }
            i2++;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19583(bin.mt.json.JSONObject jSONObject) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(com.alipay.sdk.m.t.e.s);
        if (jSONValue == null || !jSONValue.isString()) {
            return null;
        }
        return jSONValue.asString();
    }

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m19580(l.C19404 c19404) {
        java.lang.String str = (java.lang.String) c19404.f67299.get("content-length");
        if (str != null && java.lang.Long.parseLong(str) > org.bouncycastle.crypto.prng.X931RNG.BLOCK128_RESEED_MAX) {
            throw new l.C22996(l.EnumC5039.PAYLOAD_TOO_LARGE, "Request body too large");
        }
        java.lang.String str2 = (java.lang.String) c19404.f67299.get(com.alipay.sdk.m.t.e.f);
        if (str2 != null) {
            java.lang.String str3 = new l.C4321(str2).f15572;
            if ("multipart/form-data".equalsIgnoreCase(str3) || "application/x-www-form-urlencoded".equalsIgnoreCase(str3)) {
                throw new l.C22996(l.EnumC5039.UNSUPPORTED_MEDIA_TYPE, "MCP requests must use a JSON body.");
            }
        }
        if (!c19404.f67301) {
            java.util.HashMap hashMap = new java.util.HashMap();
            c19404.m29133(hashMap);
            java.lang.String str4 = (java.lang.String) hashMap.get("postData");
            java.lang.String str5 = str4 != null ? str4 : "";
            m19584(str5);
            c19404.f67307 = str5;
            c19404.f67301 = true;
            return str5;
        }
        java.lang.String str6 = c19404.f67307;
        m19584(str6);
        return str6 == null ? "" : str6;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m19585(l.C19404 c19404, l.C21560 c21560) {
        boolean containsKey;
        java.lang.String str = (java.lang.String) c19404.f67299.get("content-length");
        if (str != null) {
            containsKey = true;
            try {
                if (java.lang.Long.parseLong(str) <= 0) {
                    containsKey = false;
                }
            } catch (java.lang.NumberFormatException unused) {
            }
        } else {
            containsKey = c19404.f67299.containsKey("transfer-encoding");
        }
        if (!containsKey || c19404.f67301) {
            return;
        }
        c21560.m31483();
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C21560 m19587(l.C19404 c19404) {
        java.lang.String str = (java.lang.String) c19404.f67299.get("mcp-protocol-version");
        if (str == null) {
            str = "2025-03-26";
        }
        if (!this.f40445.f25011.contains(str)) {
            return l.C4611.m9512(l.EnumC5039.BAD_REQUEST, bin.mt.json.JSON.NULL, -32600, "Invalid MCP-Protocol-Version");
        }
        if ("2025-03-26".equals(str)) {
            return null;
        }
        return l.C4611.m9512(l.EnumC5039.BAD_REQUEST, bin.mt.json.JSON.NULL, -32600, "Batch requests are not supported");
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final boolean m19588(l.C19404 c19404) {
        java.lang.String str = (java.lang.String) c19404.f67299.get("origin");
        if (str == null || str.isEmpty()) {
            return true;
        }
        try {
            l.C22568 c22568 = this.f40446;
            java.net.URI create = java.net.URI.create(str);
            int i = c22568.f76986;
            l.C7253 c7253 = l.C7485.f25787;
            if (com.alipay.sdk.m.n.a.s.equals(create.getScheme()) && create.getPort() == i) {
                if (l.C14698.m23142(create.getHost())) {
                    return true;
                }
            }
        } catch (java.lang.Exception unused) {
        }
        return false;
    }

    public C11793(int i, l.C7253 c7253, bin.mt.json.JSONObject jSONObject, l.C5202 c5202, l.C22568 c22568, l.C4632 c4632) {
        super(null, i);
        bin.mt.json.JSONValue jSONValue;
        this.f40444 = "/mcp";
        this.f40442 = i;
        l.C24189.requireNonNull(c7253, "protocolVersions");
        this.f40445 = c7253;
        java.lang.String str = "MCP";
        if (jSONObject != null && (jSONValue = jSONObject.get("name")) != null && jSONValue.isString()) {
            java.lang.String trim = jSONValue.asString().trim();
            if (!trim.isEmpty()) {
                str = trim;
            }
        }
        this.f40443 = str;
        this.f40446 = c22568;
        l.C24189.requireNonNull(c4632, "requestAuthenticator");
        this.f40441 = c4632;
        this.f40447 = new l.C6047(c7253, jSONObject, c5202);
    }
}
