package l;
/* compiled from: L2RA */
/* renamed from: l.ܳ۠֡  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C14647 {

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static boolean f48768;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean f48769;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static void m23058() {
        if (android.os.Looper.getMainLooper() != android.os.Looper.myLooper()) {
            throw new java.lang.IllegalStateException("Must be called from the main thread.");
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m23072(android.graphics.Bitmap bitmap) {
        if (f48768) {
            m23059(bitmap);
            return;
        }
        try {
            m23062(bitmap);
        } catch (java.lang.Exception unused) {
            f48768 = true;
            m23059(bitmap);
        }
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static void m23059(android.graphics.Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        float[] fArr = new float[131];
        int i = 0;
        float f = 0.0f;
        for (int i2 = -65; i2 <= 65; i2++) {
            float exp = (float) (java.lang.Math.exp((-(i2 * i2)) / 2112.5f) * (1.0d / (java.lang.Math.sqrt(6.283185307179586d) * 32.5f)));
            fArr[i] = exp;
            f += exp;
            i++;
        }
        for (int i3 = 0; i3 < 131; i3++) {
            fArr[i3] = fArr[i3] / f;
        }
        int[] iArr = new int[width * height];
        bitmap.getPixels(iArr, 0, width, 0, 0, width, height);
        for (int i4 = 0; i4 < height; i4++) {
            for (int i5 = 0; i5 < width; i5++) {
                int i6 = i5 - 65;
                int i7 = i5 + 65;
                float f2 = 0.0f;
                float f3 = 0.0f;
                float f4 = 0.0f;
                int i8 = 0;
                while (i6 <= i7) {
                    int i9 = iArr[(i4 * width) + (i6 >= width ? width - 1 : i6 < 0 ? 0 : i6)];
                    f2 += fArr[i8] * android.graphics.Color.red(i9);
                    f3 += fArr[i8] * android.graphics.Color.green(i9);
                    f4 += fArr[i8] * android.graphics.Color.blue(i9);
                    i8++;
                    i6++;
                }
                iArr[(i4 * width) + i5] = android.graphics.Color.rgb((int) f2, (int) f3, (int) f4);
            }
        }
        for (int i10 = 0; i10 < width; i10++) {
            for (int i11 = 0; i11 < height; i11++) {
                int i12 = i11 - 65;
                int i13 = i11 + 65;
                float f5 = 0.0f;
                float f6 = 0.0f;
                float f7 = 0.0f;
                int i14 = 0;
                while (i12 <= i13) {
                    int i15 = iArr[((i12 >= height ? height - 1 : i12 < 0 ? 0 : i12) * width) + i10];
                    f5 += fArr[i14] * android.graphics.Color.red(i15);
                    f6 += fArr[i14] * android.graphics.Color.green(i15);
                    f7 += fArr[i14] * android.graphics.Color.blue(i15);
                    i14++;
                    i12++;
                }
                iArr[(i11 * width) + i10] = android.graphics.Color.rgb((int) f5, (int) f6, (int) f7);
            }
        }
        bitmap.setPixels(iArr, 0, width, 0, 0, width, height);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m23063(int[] iArr, int i, l.C3160 c3160, java.lang.CharSequence charSequence, int i2) {
        int i3 = 0;
        if (i == 1 || i == 2) {
            boolean z = i == 2;
            int i4 = c3160.f10788 - i2;
            while (i3 < iArr.length) {
                if (i3 >= i4) {
                    c3160.f10790 = true;
                    return -1;
                }
                char charAt = charSequence.charAt(i2 + i3);
                int i5 = iArr[i3];
                if (i5 != charAt) {
                    if (i5 != (z ? l.C0346.m1159((int) charAt) : l.C19680.m29416(charAt))) {
                    }
                }
                if (c3160.m6887()) {
                    return -2;
                }
                i3++;
            }
            return i2 + iArr.length;
        } else if (i != 3 && i != 4 && i != 5) {
            throw new java.lang.IllegalArgumentException(l.C8305.m15134(i, "Unknown regex literal type: "));
        } else {
            int i6 = c3160.f10788;
            while (i3 < iArr.length) {
                if (i2 >= i6) {
                    c3160.f10790 = true;
                    return -1;
                }
                int codePointAt = java.lang.Character.codePointAt(charSequence, i2);
                int i7 = iArr[i3];
                if (i7 != codePointAt) {
                    if (i != 3) {
                        if (i7 != (i == 5 ? l.C0346.m1159(codePointAt) : l.C19680.m29416(codePointAt))) {
                        }
                    }
                }
                i2 += java.lang.Character.charCount(codePointAt);
                if (i2 > i6) {
                    c3160.f10790 = true;
                    return -1;
                } else if (c3160.m6887()) {
                    return -2;
                } else {
                    i3++;
                }
            }
            return i2;
        }
        return -1;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m23066(java.lang.String str, java.lang.String str2, java.lang.String str3, bin.mt.json.JSONObject jSONObject) {
        return l.C4963.m10062("tool", str, "purpose", str2).add("description", str3).add("arguments", jSONObject);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m23065(bin.mt.json.JSONObject jSONObject, boolean z) {
        return bin.mt.json.JSON.object().add("content", bin.mt.json.JSON.array().add(bin.mt.json.JSON.object().add("type", org.bouncycastle.i18n.TextBundle.TEXT_ENTRY).add(org.bouncycastle.i18n.TextBundle.TEXT_ENTRY, jSONObject.toString()))).add("structuredContent", jSONObject).add("isError", z);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m23068(l.C18172 c18172, boolean z) {
        boolean booleanValue;
        bin.mt.json.JSONValue jSONValue;
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("locator", l.C11603.m19311(c18172.f61631, c18172.f61634));
        long j = c18172.f61629;
        bin.mt.json.JSONObject add2 = add.add("size", j < 0 ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(j)).add("targetVersion", c18172.f61642).add("encoding", c18172.f61632);
        if (z) {
            booleanValue = true;
        } else {
            java.lang.Boolean bool = c18172.f61637;
            if (bool == null) {
                jSONValue = bin.mt.json.JSON.NULL;
                return l.C2329.m5276(add2.add("changed", jSONValue).add("warnings", bin.mt.json.JSON.array()), bin.mt.json.JSON.array());
            }
            booleanValue = bool.booleanValue();
        }
        jSONValue = bin.mt.json.JSON.value(booleanValue);
        return l.C2329.m5276(add2.add("changed", jSONValue).add("warnings", bin.mt.json.JSON.array()), bin.mt.json.JSON.array());
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m23067(l.C16735 c16735) {
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("changed", c16735.f56845);
        java.util.ArrayList arrayList = c16735.f56844;
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            l.C10990 c10990 = (l.C10990) it.next();
            array.add(bin.mt.json.JSON.object().add("index", c10990.f38074).add("locator", l.C11603.m19344("resource", (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, (java.lang.String) null, c10990.f38075)).add("variant", c10990.f38072).add("changed", c10990.f38076).add("targetVersion", c10990.f38073));
        }
        return l.C2329.m5276(add.add("results", array), bin.mt.json.JSON.array());
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static void m23062(android.graphics.Bitmap bitmap) {
        int[] iArr;
        int[] iArr2;
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int i = width * height;
        int[] iArr3 = new int[i];
        bitmap.getPixels(iArr3, 0, width, 0, 0, width, height);
        int i2 = width - 1;
        int i3 = height - 1;
        int[] iArr4 = new int[i];
        int[] iArr5 = new int[i];
        int[] iArr6 = new int[i];
        int[] iArr7 = new int[java.lang.Math.max(width, height)];
        int[] iArr8 = new int[1115136];
        int i4 = 0;
        for (int i5 = 0; i5 < 1115136; i5++) {
            iArr8[i5] = i5 / com.umeng.analytics.pro.o.a.o;
        }
        int i6 = 131;
        int[][] iArr9 = (int[][]) java.lang.reflect.Array.newInstance(java.lang.Integer.TYPE, 131, 3);
        int i7 = 0;
        int i8 = 0;
        int i9 = 0;
        while (i7 < height) {
            int i10 = 0;
            int i11 = 0;
            int i12 = 0;
            int i13 = 0;
            int i14 = 0;
            int i15 = 0;
            int i16 = 0;
            int i17 = 0;
            int i18 = 0;
            int i19 = height;
            int i20 = i6;
            int i21 = -65;
            for (int i22 = 65; i21 <= i22; i22 = 65) {
                int i23 = iArr3[java.lang.Math.min(i2, java.lang.Math.max(i21, i4)) + i8];
                int[] iArr10 = iArr9[i21 + 65];
                iArr10[i4] = (i23 & 16711680) >> 16;
                iArr10[1] = (i23 & 65280) >> 8;
                iArr10[2] = i23 & 255;
                int abs = 66 - java.lang.Math.abs(i21);
                int i24 = iArr10[i4];
                i10 = (i24 * abs) + i10;
                int i25 = iArr10[1];
                i11 = (i25 * abs) + i11;
                int i26 = iArr10[2];
                i12 = (abs * i26) + i12;
                if (i21 > 0) {
                    i16 += i24;
                    i17 += i25;
                    i18 += i26;
                } else {
                    i13 += i24;
                    i14 += i25;
                    i15 += i26;
                }
                i21++;
            }
            int i27 = 65;
            int i28 = 0;
            int i29 = i20;
            while (i28 < width) {
                iArr4[i8] = iArr8[i10];
                iArr5[i8] = iArr8[i11];
                iArr6[i8] = iArr8[i12];
                int i30 = i10 - i13;
                int i31 = i11 - i14;
                int i32 = i12 - i15;
                int[] iArr11 = iArr9[(i27 + 66) % i29];
                int i33 = i13 - iArr11[0];
                int i34 = i14 - iArr11[1];
                int i35 = i15 - iArr11[2];
                if (i7 == 0) {
                    iArr2 = iArr8;
                    iArr7[i28] = java.lang.Math.min(i28 + 66, i2);
                } else {
                    iArr2 = iArr8;
                }
                int i36 = iArr3[iArr7[i28] + i9];
                int i37 = (i36 & 16711680) >> 16;
                iArr11[0] = i37;
                int i38 = (i36 & 65280) >> 8;
                iArr11[1] = i38;
                int i39 = i36 & 255;
                iArr11[2] = i39;
                int i40 = i16 + i37;
                int i41 = i17 + i38;
                int i42 = i18 + i39;
                i10 = i30 + i40;
                i11 = i31 + i41;
                i12 = i32 + i42;
                i27 = (i27 + 1) % 131;
                int[] iArr12 = iArr9[i27 % 131];
                int i43 = iArr12[0];
                i13 = i33 + i43;
                int i44 = iArr12[1];
                i14 = i34 + i44;
                int i45 = iArr12[2];
                i15 = i35 + i45;
                i16 = i40 - i43;
                i17 = i41 - i44;
                i18 = i42 - i45;
                i8++;
                i28++;
                i29 = 131;
                iArr8 = iArr2;
            }
            i9 += width;
            i7++;
            i4 = 0;
            i6 = 131;
            height = i19;
        }
        int[] iArr13 = iArr8;
        int i46 = height;
        int i47 = 0;
        while (i47 < width) {
            int i48 = (-65) * width;
            int i49 = 0;
            int i50 = 0;
            int i51 = 0;
            int i52 = 0;
            int i53 = 0;
            int i54 = 0;
            int i55 = 0;
            int i56 = 0;
            int i57 = 0;
            for (int i58 = -65; i58 <= 65; i58++) {
                int max = java.lang.Math.max(0, i48) + i47;
                int[] iArr14 = iArr9[i58 + 65];
                iArr14[0] = iArr4[max];
                iArr14[1] = iArr5[max];
                iArr14[2] = iArr6[max];
                int abs2 = 66 - java.lang.Math.abs(i58);
                i49 = (iArr4[max] * abs2) + i49;
                i50 = (iArr5[max] * abs2) + i50;
                i51 = (iArr6[max] * abs2) + i51;
                if (i58 > 0) {
                    i55 += iArr14[0];
                    i56 += iArr14[1];
                    i57 += iArr14[2];
                } else {
                    i52 += iArr14[0];
                    i53 += iArr14[1];
                    i54 += iArr14[2];
                }
                if (i58 < i3) {
                    i48 += width;
                }
            }
            int i59 = 0;
            int i60 = 65;
            int i61 = i46;
            int i62 = i47;
            while (i59 < i61) {
                iArr3[i62] = (iArr3[i62] & (-16777216)) | (iArr13[i49] << 16) | (iArr13[i50] << 8) | iArr13[i51];
                int i63 = i49 - i52;
                int i64 = i50 - i53;
                int i65 = i51 - i54;
                int i66 = i61;
                int[] iArr15 = iArr9[(i60 + 66) % 131];
                int i67 = i52 - iArr15[0];
                int i68 = i53 - iArr15[1];
                int i69 = i54 - iArr15[2];
                if (i47 == 0) {
                    iArr = iArr3;
                    iArr7[i59] = java.lang.Math.min(i59 + 66, i3) * width;
                } else {
                    iArr = iArr3;
                }
                int i70 = iArr7[i59] + i47;
                int i71 = iArr4[i70];
                iArr15[0] = i71;
                int i72 = iArr5[i70];
                iArr15[1] = i72;
                int i73 = iArr6[i70];
                iArr15[2] = i73;
                int i74 = i55 + i71;
                int i75 = i56 + i72;
                int i76 = i57 + i73;
                i49 = i63 + i74;
                i50 = i64 + i75;
                i51 = i65 + i76;
                i60 = (i60 + 1) % 131;
                int[] iArr16 = iArr9[i60];
                int i77 = iArr16[0];
                i52 = i67 + i77;
                int i78 = iArr16[1];
                i53 = i68 + i78;
                int i79 = iArr16[2];
                i54 = i69 + i79;
                i55 = i74 - i77;
                i56 = i75 - i78;
                i57 = i76 - i79;
                i62 += width;
                i59++;
                i61 = i66;
                iArr3 = iArr;
            }
            i47++;
            i46 = i61;
        }
        bitmap.setPixels(iArr3, 0, width, 0, 0, width, i46);
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m23057(l.C12385 c12385) {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONObject add = l.C3075.m6669(jSONObject, "currentTargetVersion", l.C3075.m6669(jSONObject, "editSessionId", l.C3075.m6669(jSONObject, "workspaceId", object, "workspaceId"), "editSessionId").add("locator", m23071(c12385)), "currentTargetVersion").add("failedEditIndex", m23070(jSONObject.get("failedEditIndex"))).add("conflictingEditIndex", m23070(jSONObject.get("conflictingEditIndex")));
        bin.mt.json.JSONArray jSONArray = jSONObject.getJSONArray("failures");
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        if (jSONArray != null) {
            java.util.Iterator it = jSONArray.iterator();
            while (it.hasNext()) {
                bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
                bin.mt.json.JSONValue jSONValue = asObject.get("line");
                bin.mt.json.JSONValue jSONValue2 = asObject.get("column");
                bin.mt.json.JSONValue m9752 = l.C4806.m9752(asObject);
                java.lang.String string = asObject.getString("className", null);
                java.lang.String string2 = asObject.getString("errorCode", null);
                java.util.Iterator it2 = it;
                java.lang.String string3 = asObject.getString("message", null);
                bin.mt.json.JSONObject jSONObject2 = add;
                java.lang.Integer valueOf = (jSONValue == null || jSONValue.isNull()) ? null : java.lang.Integer.valueOf(asObject.getInt("line", -1));
                java.lang.Integer valueOf2 = (jSONValue2 == null || jSONValue2.isNull()) ? null : java.lang.Integer.valueOf(asObject.getInt("column", -1));
                array.add(bin.mt.json.JSON.object().add("locator", m9752).add("className", string).add("errorCode", string2).add("message", string3).add("line", valueOf == null ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(valueOf.intValue())).add("column", valueOf2 == null ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(valueOf2.intValue())));
                it = it2;
                add = jSONObject2;
            }
        }
        return add.add("failures", array);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m23069(boolean z) {
        return l.C23286.m33523(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Normalized written locator.")).add("size", l.C23286.m33520("integer", "Raw byte size after writing; null when unknown or virtual.")).add("targetVersion", l.C23286.m33517("string", z ? "Opaque version of the created target; copy unchanged for subsequent edits." : "Version after editing. missing means the original target no longer exists; do not pass missing to edit_text. Otherwise copy unchanged.")).add("encoding", l.C23286.m33517("string", "Encoding for subsequent text operations; utf-8 for virtual text.")).add("changed", l.C23286.m33520(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, z ? "Always true for creation." : "Whether content changed; null if not determined. A successful result with null does not require retry.")).add("warnings", l.C23286.m33519("Write warnings; empty when none.")), "Text write result.");
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m23061() {
        return l.C23286.m33523(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33520("string", "Workspace id, or null.")).add("editSessionId", l.C23286.m33520("string", "Edit session id to keep using when fixing current failures, or null.")).add("locator", l.C23286.m33520("string", "Rejected text target locator, or null.")).add("currentTargetVersion", l.C23286.m33520("string", "On TARGET_VERSION_MISMATCH, the observed version for the same target and editSessionId. Follow the read action when available. \"missing\" means the target is absent and is invalid as an edit version. Null for other errors.")).add("conflictingEditIndex", l.C23286.m33520("integer", "0-based index of the edit overlapping failedEditIndex, or null.")).add("failedEditIndex", l.C23286.m33520("integer", "0-based edits[] index for runtime failures tied to one edit, or JSON null for parameter errors, stale targetVersion, and compilation failures.")).add("failures", l.C4963.m10062("type", "array", "description", "Compilation errors in the rejected text from this request; this text was not saved. Empty when no compilation errors are available.").add("items", l.C13213.m21354(bin.mt.json.JSON.object().add("locator", l.C23286.m33520("string", "Failure text locator. Smali compile failures use dex_class because line and column are class-smali coordinates.")).add("className", l.C23286.m33520("string", "Dex class descriptor.")).add("errorCode", l.C23286.m33520("string", "Failure code.")).add("message", l.C23286.m33520("string", "Compiler error message.")).add("line", l.C23286.m33520("integer", "0-based line in the failed text, or null.")), "integer", "0-based column in the failed text, or null.", "column", "One text compilation error."))), "edit_text diagnostics.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m23064() {
        return l.C23286.m33528("Edit success emits no follow-up actions; errors may return retry or workspace verification actions.", l.C23286.m33524(l.C3937.m8485(), "mt_apk_workspace_open", "retry"), l.C23286.m33524(l.C3937.m8466(), "mt_apk_read_text", "retry"), l.C23286.m33524(l.C3937.m8483(), "mt_apk_read_bytes", "retry"), l.C23286.m33524(l.C3937.m8469(), "mt_apk_list_entries", "verify_workspace"), l.C23286.m33524(l.C3937.m8471(), "mt_apk_dex_list_classes", "verify_workspace"), l.C23286.m33524(l.C3937.m8473(), "mt_apk_resource_list", "verify_workspace"), l.C23286.m33524(l.C3937.m8484(), "mt_apk_dex_read_class_outline", "verify_workspace"));
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONArray m23060(l.C12385 c12385) {
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = c12385.f42059.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            java.lang.String string = asObject.getString("tool", null);
            if ("mt_apk_workspace_open".equals(string) || "mt_apk_read_text".equals(string) || "mt_apk_read_bytes".equals(string) || "mt_apk_list_entries".equals(string) || "mt_apk_dex_list_classes".equals(string) || "mt_apk_resource_list".equals(string) || "mt_apk_dex_read_class_outline".equals(string)) {
                array.add(new bin.mt.json.JSONObject(asObject));
            }
        }
        return array;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m23070(bin.mt.json.JSONValue jSONValue) {
        if (jSONValue == null || jSONValue.isNull()) {
            return bin.mt.json.JSON.NULL;
        }
        return jSONValue.isNumber() ? jSONValue : bin.mt.json.JSON.NULL;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m23071(l.C12385 c12385) {
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONValue jSONValue = jSONObject.get("locator");
        if (jSONValue != null && !jSONValue.isNull()) {
            return l.C3174.m6902(jSONValue);
        }
        return l.C11603.m19311(jSONObject.getString("targetType", null), jSONObject.getString("target", null));
    }
}
