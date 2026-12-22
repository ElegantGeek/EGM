package l;
/* compiled from: S4VX */
/* renamed from: l.ܶ᩹ۘ  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C15790 implements l.InterfaceC11166 {
    @Override // l.InterfaceC11166
    /* renamed from: ᩳ */
    public void mo966(l.C3434 c3434) {
        int m34368 = ((l.C24095) c3434.m7485()).m34368();
        java.util.Random random = new java.util.Random();
        java.lang.StringBuilder sb = new java.lang.StringBuilder(m34368);
        sb.append(((random.nextInt() & 255) % 9) + 1);
        for (int i = 1; i < m34368; i++) {
            sb.append((random.nextInt() & 255) % 10);
        }
        l.C24095 c24095 = new l.C24095();
        c24095.m34390(sb.toString());
        c3434.m7487(c24095);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code restructure failed: missing block: B:95:0x0148, code lost:
        if (r9.equals("mt_file_move") == false) goto L40;
     */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static bin.mt.json.JSONObject m24466(java.lang.String r9, l.C12385 r10) {
        /*
            Method dump skipped, instructions count: 678
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C15790.m24466(java.lang.String, l.۫ۘ᩻):bin.mt.json.JSONObject");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m24468(l.C8048 c8048, l.C2808 c2808, l.C6379 c6379) {
        if (c8048.m14794()) {
            return true;
        }
        if (c8048.m14798()) {
            return l.C24189.equals(c6379.f22272.m6208(), c2808.m6208());
        }
        return l.C24189.equals(c6379.f22272.f9659.m8016(), c2808.f9659.m8016());
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code restructure failed: missing block: B:137:0x01d0, code lost:
        if (r2.equals("deletedDirectories") == false) goto L159;
     */
    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static bin.mt.json.JSONObject m24464(java.lang.String r8) {
        /*
            Method dump skipped, instructions count: 884
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C15790.m24464(java.lang.String):bin.mt.json.JSONObject");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.util.ArrayList m24467(java.lang.String str) {
        java.util.ArrayList arrayList;
        java.util.List unmodifiableList;
        int i = 0;
        java.lang.Object[] objArr = {com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH};
        java.util.ArrayList arrayList2 = new java.util.ArrayList(1);
        java.lang.Object obj = objArr[0];
        java.util.ArrayList arrayList3 = new java.util.ArrayList(l.C3106.m6703(obj, arrayList2, obj, arrayList2));
        char c = 65535;
        switch (str.hashCode()) {
            case -2123511115:
                if (str.equals("mt_file_create_directory")) {
                    c = 0;
                    break;
                }
                break;
            case -1174937436:
                if (str.equals("mt_file_delete_directory")) {
                    c = 1;
                    break;
                }
                break;
            case -1070178551:
                if (str.equals("mt_file_patch_bytes")) {
                    c = 2;
                    break;
                }
                break;
            case -705433087:
                if (str.equals("mt_file_edit_bytes")) {
                    c = 3;
                    break;
                }
                break;
            case -299333417:
                if (str.equals("mt_file_edit_text")) {
                    c = 4;
                    break;
                }
                break;
            case 386458560:
                if (str.equals("mt_file_copy")) {
                    c = 5;
                    break;
                }
                break;
            case 386721001:
                if (str.equals("mt_file_list")) {
                    c = 6;
                    break;
                }
                break;
            case 386756636:
                if (str.equals("mt_file_move")) {
                    c = 7;
                    break;
                }
                break;
            case 386939551:
                if (str.equals("mt_file_stat")) {
                    c = '\b';
                    break;
                }
                break;
            case 453244107:
                if (str.equals("mt_file_read_text")) {
                    c = '\t';
                    break;
                }
                break;
            case 462356615:
                if (str.equals("mt_file_append_text")) {
                    c = '\n';
                    break;
                }
                break;
            case 769908445:
                if (str.equals("mt_file_truncate_bytes")) {
                    c = 11;
                    break;
                }
                break;
            case 1149633677:
                if (str.equals("mt_file_read_bytes")) {
                    c = '\f';
                    break;
                }
                break;
            case 1432121425:
                if (str.equals("mt_file_append_bytes")) {
                    c = '\r';
                    break;
                }
                break;
            case 1652347059:
                if (str.equals("mt_file_create_bytes")) {
                    c = 14;
                    break;
                }
                break;
            case 1854933989:
                if (str.equals("mt_file_create_text")) {
                    c = 15;
                    break;
                }
                break;
            case 2038747958:
                if (str.equals("mt_file_delete")) {
                    c = 16;
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
                java.lang.Object[] objArr2 = {"changed", "operationMode", "stateKnown", "warnings", "createdDirectories", "deepestCreatedPath", "failedPath", "failureStage", "safeToRetry"};
                arrayList = new java.util.ArrayList(9);
                while (i < 9) {
                    java.lang.Object obj2 = objArr2[i];
                    i = l.C20959.m30804(obj2, arrayList, obj2, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            case 1:
                java.lang.Object[] objArr3 = {"changed", "operationMode", "stateKnown", "warnings", "deletedFiles", "deletedDirectories", "failedPath", "failureStage", "safeToRetry"};
                arrayList = new java.util.ArrayList(9);
                while (i < 9) {
                    java.lang.Object obj3 = objArr3[i];
                    i = l.C20959.m30804(obj3, arrayList, obj3, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            case 2:
                java.lang.String[] strArr = {"changed", "warnings", "expectedTargetVersion", "actualTargetVersion", "failedPatchIndex", "conflictingPatchIndex", "byteOffset", "endByteOffset", "size", "limit", "actual", "expectedHex", "actualHex"};
                java.util.ArrayList arrayList4 = new java.util.ArrayList(13);
                while (i < 13) {
                    java.lang.String str2 = strArr[i];
                    l.C24189.requireNonNull(str2);
                    arrayList4.add(str2);
                    i++;
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList4);
                break;
            case 3:
            case 14:
            case 15:
                java.lang.Object[] objArr4 = {"changed", "warnings", "expectedTargetVersion", "actualTargetVersion", "limit", "actual"};
                arrayList = new java.util.ArrayList(6);
                while (i < 6) {
                    java.lang.Object obj4 = objArr4[i];
                    i = l.C20959.m30804(obj4, arrayList, obj4, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            case 4:
                java.lang.Object[] objArr5 = {"changed", "warnings", "expectedTargetVersion", "actualTargetVersion", "failedEditIndex", "conflictingEditIndex", "limit", "actual"};
                arrayList = new java.util.ArrayList(8);
                while (i < 8) {
                    java.lang.Object obj5 = objArr5[i];
                    i = l.C20959.m30804(obj5, arrayList, obj5, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            case 5:
                java.lang.Object[] objArr6 = {"targetPath", "changed", "operationMode", "stateKnown", "warnings"};
                arrayList = new java.util.ArrayList(5);
                while (i < 5) {
                    java.lang.Object obj6 = objArr6[i];
                    i = l.C20959.m30804(obj6, arrayList, obj6, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            case 6:
            case '\b':
                unmodifiableList = java.util.Collections.EMPTY_LIST;
                break;
            case 7:
                java.lang.Object[] objArr7 = {"targetPath", "changed", "operationMode", "stateKnown", "warnings"};
                arrayList = new java.util.ArrayList(5);
                while (i < 5) {
                    java.lang.Object obj7 = objArr7[i];
                    i = l.C20959.m30804(obj7, arrayList, obj7, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            case '\t':
                java.lang.Object[] objArr8 = {"expectedTargetVersion", "actualTargetVersion", "finalLine", "finalColumn"};
                arrayList = new java.util.ArrayList(4);
                while (i < 4) {
                    java.lang.Object obj8 = objArr8[i];
                    i = l.C20959.m30804(obj8, arrayList, obj8, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            case '\n':
            case 11:
            case '\r':
                java.lang.Object[] objArr9 = {"changed", "warnings", "expectedTargetVersion", "actualTargetVersion", "limit", "actual"};
                arrayList = new java.util.ArrayList(6);
                while (i < 6) {
                    java.lang.Object obj9 = objArr9[i];
                    i = l.C20959.m30804(obj9, arrayList, obj9, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            case '\f':
                java.lang.Object[] objArr10 = {"expectedTargetVersion", "actualTargetVersion", "byteOffset", "size"};
                arrayList = new java.util.ArrayList(4);
                while (i < 4) {
                    java.lang.Object obj10 = objArr10[i];
                    i = l.C20959.m30804(obj10, arrayList, obj10, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            case 16:
                java.lang.Object[] objArr11 = {"changed", "warnings"};
                arrayList = new java.util.ArrayList(2);
                while (i < 2) {
                    java.lang.Object obj11 = objArr11[i];
                    i = l.C20959.m30804(obj11, arrayList, obj11, i, 1);
                }
                unmodifiableList = l.C4838.unmodifiableList(arrayList);
                break;
            default:
                throw new java.lang.IllegalArgumentException("Unknown file tool: ".concat(str));
        }
        arrayList3.addAll(unmodifiableList);
        return arrayList3;
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static byte[] m24465(java.lang.String str) {
        byte[] bArr = new byte[str.length() + 1];
        java.lang.System.arraycopy(str.getBytes(l.C15093.f51634), 0, bArr, 0, str.length());
        return bArr;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static boolean m24463(java.lang.String str) {
        return (str == null || str.trim().isEmpty()) ? false : true;
    }
}
