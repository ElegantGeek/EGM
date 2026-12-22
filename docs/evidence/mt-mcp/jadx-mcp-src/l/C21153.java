package l;
/* compiled from: D6W2 */
/* renamed from: l.᩷ۡ᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C21153 {

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.io.File f72670;

    public C21153(java.io.File file) {
        this.f72670 = file;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.util.ArrayList m30968() {
        try {
            java.io.FileInputStream fileInputStream = new java.io.FileInputStream(this.f72670);
            byte[] bArr = new byte[org.bouncycastle.crypto.engines.IDEAEngine.BASE];
            int i = 0;
            while (i < 65537) {
                int read = fileInputStream.read(bArr, i, org.bouncycastle.crypto.engines.IDEAEngine.BASE - i);
                if (read == -1) {
                    break;
                }
                i += read;
            }
            if (i > 65536) {
                throw new java.io.IOException("MCP credential store is too large");
            }
            java.nio.charset.CharsetDecoder newDecoder = java.nio.charset.StandardCharsets.UTF_8.newDecoder();
            java.nio.charset.CodingErrorAction codingErrorAction = java.nio.charset.CodingErrorAction.REPORT;
            bin.mt.json.JSONObject asObject = bin.mt.json.JSON.parse(newDecoder.onMalformedInput(codingErrorAction).onUnmappableCharacter(codingErrorAction).decode(java.nio.ByteBuffer.wrap(bArr, 0, i)).toString()).asObject();
            m30967(asObject, "version", "credentials");
            java.lang.String jSONValue = asObject.get("version").toString();
            if (!"1".equals(jSONValue) && !"2".equals(jSONValue)) {
                throw new java.io.IOException("Unsupported MCP credential store version");
            }
            bin.mt.json.JSONArray asArray = asObject.get("credentials").asArray();
            if (asArray.size() > 32) {
                throw new java.io.IOException("Too many MCP credentials");
            }
            java.util.ArrayList arrayList = new java.util.ArrayList();
            java.util.HashSet hashSet = new java.util.HashSet();
            java.util.Iterator it = asArray.iterator();
            while (it.hasNext()) {
                bin.mt.json.JSONObject asObject2 = ((bin.mt.json.JSONValue) it.next()).asObject();
                if ("1".equals(jSONValue)) {
                    m30967(asObject2, "credentialId", "clientName", "digest", "createdAt", "lastUsedAt", "lastIp");
                } else {
                    m30967(asObject2, "credentialId", "clientName", "digest", "token", "createdAt", "lastUsedAt", "lastIp");
                }
                java.lang.String asString = asObject2.get("credentialId").asString();
                java.lang.String asString2 = asObject2.get("clientName").asString();
                java.lang.String asString3 = asObject2.get("digest").asString();
                java.lang.String asString4 = asObject2.get("lastIp").asString();
                long asLong = asObject2.get("createdAt").asLong();
                long asLong2 = asObject2.get("lastUsedAt").asLong();
                l.C4632.m9552(asString2);
                if (!l.C4632.m9554(16, asString) || !hashSet.add(asString) || asString3.length() != 64 || asLong < 0 || asLong2 < 0 || asString4.length() > 128) {
                    throw new java.io.IOException("Invalid MCP credential metadata");
                }
                for (int i2 = 0; i2 < asString3.length(); i2++) {
                    char charAt = asString3.charAt(i2);
                    if ((charAt < '0' || charAt > '9') && (charAt < 'a' || charAt > 'f')) {
                        throw new java.io.IOException("Invalid MCP credential digest");
                    }
                }
                java.lang.String asString5 = "1".equals(jSONValue) ? "" : asObject2.get("token").asString();
                if (!asString5.isEmpty() && !l.C4632.m9555(asString5, asString, asString3)) {
                    throw new java.io.IOException("Invalid MCP credential token");
                }
                arrayList.add(new l.C23307(asString, asString2, asString3, asString5, asLong, asLong2, asString4));
            }
            fileInputStream.close();
            return arrayList;
        } catch (java.lang.RuntimeException unused) {
            throw new java.io.IOException("Invalid MCP credential store");
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m30969(java.util.ArrayList arrayList) {
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            l.C23307 c23307 = (l.C23307) it.next();
            c23307.getClass();
            array.add(bin.mt.json.JSON.object().add("credentialId", c23307.f80173).add("clientName", c23307.f80176).add("digest", c23307.f80175).add("token", c23307.f80177).add("createdAt", c23307.f80174).add("lastUsedAt", c23307.f80171).add("lastIp", c23307.f80172));
        }
        byte[] bytes = bin.mt.json.JSON.object().add("version", 2).add("credentials", array).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.io.File file = this.f72670;
        java.io.File parentFile = file.getParentFile();
        if (bytes.length > 65536 || parentFile == null || (!parentFile.isDirectory() && !parentFile.mkdirs())) {
            throw new java.io.IOException("Cannot prepare MCP credential store");
        }
        java.io.File file2 = new java.io.File(parentFile, file.getName() + ".tmp");
        try {
            java.io.FileOutputStream fileOutputStream = new java.io.FileOutputStream(file2);
            fileOutputStream.write(bytes);
            fileOutputStream.getFD().sync();
            fileOutputStream.close();
            if (!file2.renameTo(file)) {
                throw new java.io.IOException("Cannot publish MCP credential store");
            }
        } finally {
            if (file2.exists()) {
                file2.delete();
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m30967(bin.mt.json.JSONObject jSONObject, java.lang.String... strArr) {
        if (jSONObject.size() == strArr.length) {
            java.util.HashSet hashSet = new java.util.HashSet(jSONObject.names());
            java.util.HashSet hashSet2 = new java.util.HashSet(strArr.length);
            for (java.lang.String str : strArr) {
                l.C24189.requireNonNull(str);
                if (!hashSet2.add(str)) {
                    throw new java.lang.IllegalArgumentException("duplicate element: " + ((java.lang.Object) str));
                }
            }
            if (hashSet.equals(l.C4838.unmodifiableSet(hashSet2))) {
                return;
            }
        }
        throw new java.io.IOException("Invalid MCP credential store fields");
    }
}
