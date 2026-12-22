package l;
/* compiled from: Q7AJ */
/* renamed from: l.ܺܰ᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C16271 {

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f55439;

    public C16271(l.C8731 c8731) {
        this.f55439 = c8731;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C1611 m25192(l.C11518 c11518, l.C15468 c15468, java.lang.String str, java.lang.String str2) {
        java.lang.String str3 = c11518.f39693;
        if (str == null || str2 == null) {
            throw l.C12385.m20279("Missing read version or encoding", "targetVersion", bin.mt.json.JSON.NULL, bin.mt.json.JSON.array(), bin.mt.json.JSON.object());
        }
        l.C2625 c2625 = new l.C2625(this, c11518, str, str2, c15468);
        l.C8731 c8731 = this.f55439;
        l.C1611 c1611 = (l.C1611) c8731.m15550(str3, c2625);
        c8731.m15556(str3);
        return c1611;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m25187(l.C11518 c11518, l.C17961 c17961, java.lang.String str) {
        java.lang.String str2;
        java.lang.String str3;
        boolean z;
        bin.mt.json.JSONArray jSONArray;
        java.lang.String str4;
        java.lang.String str5;
        java.lang.String str6;
        int i;
        java.lang.String str7;
        l.C11518 c115182;
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        l.C13673 c13673 = c11518.f39689;
        int i2 = c11518.f39700;
        java.lang.String str8 = c11518.f39697;
        java.lang.String str9 = c11518.f39693;
        java.lang.String m19345 = l.C11603.m19345(c13673);
        boolean z2 = c17961.f61018;
        long j = c17961.f61015;
        long j2 = c17961.f61014;
        java.lang.String str10 = c17961.f61019;
        if (z2) {
            z = z2;
            str5 = "startColumn";
            str6 = "startLine";
            str7 = str10;
            i = i2;
            str4 = "limit";
            str2 = "encoding";
            c115182 = c11518;
            str3 = "targetVersion";
            jSONArray = array;
            jSONArray.add(l.C14647.m23066("mt_apk_read_text", "continue", "Read the next text page", l.C4963.m10062("workspaceId", str9, "editSessionId", str8).add("locator", m19345).add("encoding", str10).add("targetVersion", str).add("startLine", j2).add(str5, j).add("limit", i2).add("maxChars", c115182.f39694)));
        } else {
            str2 = "encoding";
            str3 = "targetVersion";
            z = z2;
            jSONArray = array;
            str4 = "limit";
            str5 = "startColumn";
            str6 = "startLine";
            i = i2;
            str7 = str10;
            c115182 = c11518;
        }
        boolean z3 = z;
        return l.C24173.m34456(l.C4963.m10062("workspaceId", str9, "editSessionId", str8).add("locator", m19345).add("name", c13673.m21814()).add("textSourceKind", "zip_entry").add(str3, str).add(str2, str7).add(str4, i).add("truncated", z3).add("truncatedReason", z3 ? "window" : null).add(com.alipay.sdk.m.t.e.m, bin.mt.json.JSON.object().add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, c17961.f61020).add(str6, c115182.f39699).add(str5, c115182.f39696).add("nextLine", j2).add("nextColumn", j)).add("pagination", bin.mt.json.JSON.object().add("hasMore", z3)).add("nextActions", jSONArray));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m25189(l.AbstractC20328 abstractC20328, java.lang.String str, java.lang.String str2, java.lang.String str3) {
        if (abstractC20328 instanceof l.C15299) {
            throw l.C12385.m20275("UNSUPPORTED_RESOURCE_READ", "Resource reads must use mt_apk_resource_read batch arguments.");
        }
        if (abstractC20328 instanceof l.C11708) {
            return m25188((l.C11708) abstractC20328, str, str2);
        }
        l.C13863 c13863 = (l.C13863) abstractC20328;
        l.C19060 c19060 = c13863.f46555;
        int i = c13863.f46551;
        java.lang.String str4 = c13863.f46554;
        l.C13673 c13673 = c13863.f46556;
        java.lang.String m19345 = l.C11603.m19345(c13673);
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        java.lang.String str5 = c19060.f66312;
        boolean z = c19060.f66311;
        bin.mt.json.JSONObject add = object.add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, str5);
        int i2 = c19060.f66307;
        bin.mt.json.JSONObject add2 = add.add("startLine", i2).add("startColumn", c19060.f66309).add("nextLine", c19060.f66310).add("nextColumn", c19060.f66308);
        java.lang.Integer num = c13863.f46553;
        if (num != null) {
            add2.add("absoluteStartLine", num.intValue() + i2);
        }
        bin.mt.json.JSONObject add3 = l.C4963.m10062("workspaceId", str4, "editSessionId", str).add("locator", m19345).add("name", c13673.m21814()).add("textSourceKind", c13863.f46552).add("targetVersion", str2).add("encoding", str3.isEmpty() ? "utf-8" : str3).add("truncated", z || c13863.f46549).add("limit", i).add(com.alipay.sdk.m.t.e.m, add2).add("nextActions", bin.mt.json.JSON.array());
        java.lang.String str6 = c13863.f46548;
        if (str6 != null) {
            add3.add("truncatedReason", str6);
        } else if (z) {
            add3.add("truncatedReason", "window");
        }
        if (!z || c19060.f66313 == null) {
            add3.add("pagination", bin.mt.json.JSON.object().add("hasMore", false));
        } else {
            add3.add("pagination", bin.mt.json.JSON.object().add("hasMore", true));
            bin.mt.json.JSONArray jSONArray = add3.getJSONArray("nextActions");
            bin.mt.json.JSONObject object2 = bin.mt.json.JSON.object();
            l.C19060 c190602 = c13863.f46555;
            bin.mt.json.JSONObject add4 = object2.add("workspaceId", str4).add("editSessionId", str).add("locator", l.C11603.m19345(c13673)).add("targetVersion", str2).add("encoding", str3.isEmpty() ? "utf-8" : str3).add("startLine", c190602.f66313.intValue());
            java.lang.Integer num2 = c190602.f66306;
            jSONArray.add(l.C14647.m23066("mt_apk_read_text", "continue", "Read the next text page", add4.add("startColumn", num2 == null ? 0 : num2.intValue()).add("limit", i).add("maxChars", c13863.f46550)));
        }
        return l.C24173.m34456(add3);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m25188(l.C11708 c11708, java.lang.String str, java.lang.String str2) {
        long j = c11708.f40227;
        int i = c11708.f40225;
        java.lang.String str3 = c11708.f40230;
        byte[] bArr = c11708.f40229;
        l.C13673 c13673 = c11708.f40231;
        long j2 = c11708.f40228;
        int i2 = (j > 0L ? 1 : (j == 0L ? 0 : -1));
        if (i2 >= 0 && j2 > j) {
            throw l.C12385.m20281("BYTE_OFFSET_OUT_OF_RANGE", "Byte offset exceeds EOF.", true, "warning", bin.mt.json.JSON.array(), bin.mt.json.JSON.object());
        }
        bin.mt.json.JSONObject add = l.C4963.m10062("workspaceId", str3, "editSessionId", str).add("locator", l.C11603.m19345(c13673)).add("name", c13673.m21814()).add("maxBytes", i).add("targetVersion", str2).add(com.alipay.sdk.m.t.e.m, bin.mt.json.JSON.object().add("hex", l.C0346.m1164(bArr)).add("byteOffset", j2).add("nextByteOffset", j2 + bArr.length).add("totalBytes", (i2 < 0 || j > 9007199254740991L) ? -1L : -1L)).add("nextActions", bin.mt.json.JSON.array());
        if (c11708.f40226) {
            add.add("pagination", bin.mt.json.JSON.object().add("hasMore", true));
            add.getJSONArray("nextActions").add(l.C14647.m23066("mt_apk_read_bytes", "continue", "Read the next byte page", l.C4963.m10062("workspaceId", str3, "editSessionId", str).add("locator", l.C11603.m19345(c13673)).add("targetVersion", str2).add("byteOffset", c11708.f40224).add("maxBytes", i)));
        } else {
            add.add("pagination", bin.mt.json.JSON.object().add("hasMore", false));
        }
        bin.mt.json.JSONObject jSONObject = add.getJSONObject(com.alipay.sdk.m.t.e.m);
        long j3 = jSONObject.getLong("totalBytes", -1L);
        return l.C2329.m5276(bin.mt.json.JSON.object().add("locator", l.C3174.m6902(add.get("locator"))).add("hex", jSONObject.getString("hex", "")).add("byteOffset", jSONObject.getLong("byteOffset", 0L)).add("nextByteOffset", jSONObject.getLong("nextByteOffset", 0L)).add("size", j3 < 0 ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(j3)).add("hasMore", add.getJSONObject("pagination").getBoolean("hasMore", false)).add("targetVersion", add.getString("targetVersion", null)), add.getJSONArray("nextActions"));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m25191(java.lang.String str) {
        return l.C11603.m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, str.toLowerCase(java.util.Locale.ROOT));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m25190(l.C12702 c12702) {
        if (c12702 == null) {
            return bin.mt.json.JSON.NULL;
        }
        return bin.mt.json.JSON.object().add("locator", m25191(c12702.f43410)).add("missing", c12702.f43408).add("type", c12702.f43406).add("name", c12702.f43407).add("variant", c12702.f43411).add("valueKind", c12702.f43405).add("valueSnippet", c12702.f43412).add("valueTruncated", c12702.f43409);
    }
}
