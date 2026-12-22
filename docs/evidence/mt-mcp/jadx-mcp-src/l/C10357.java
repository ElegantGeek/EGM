package l;
/* compiled from: P6HY */
/* renamed from: l.ۤ۠᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C10357 {
    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static boolean m17556(java.lang.String str) {
        if (str.startsWith("mt_file_") || str.startsWith("mt_apk_")) {
            return str.endsWith("_search_text") || str.endsWith("_search_bytes") || str.endsWith("_replace_text") || str.endsWith("_replace_bytes");
        }
        return false;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:901:0x1241  */
    /* JADX WARN: Removed duplicated region for block: B:902:0x1244  */
    /* JADX WARN: Type inference failed for: r0v228 */
    /* JADX WARN: Type inference failed for: r0v267 */
    /* JADX WARN: Type inference failed for: r0v268 */
    /* JADX WARN: Type inference failed for: r13v22 */
    /* JADX WARN: Type inference failed for: r13v23 */
    /* JADX WARN: Type inference failed for: r13v39 */
    /* JADX WARN: Type inference failed for: r13v7 */
    /* JADX WARN: Type inference failed for: r13v9, types: [int, boolean] */
    /* JADX WARN: Type inference failed for: r15v88 */
    /* JADX WARN: Type inference failed for: r15v89, types: [int, boolean] */
    /* JADX WARN: Type inference failed for: r15v90 */
    /* JADX WARN: Type inference failed for: r3v69 */
    /* JADX WARN: Type inference failed for: r3v70, types: [boolean] */
    /* JADX WARN: Type inference failed for: r3v71 */
    /* JADX WARN: Type inference failed for: r4v13 */
    /* JADX WARN: Type inference failed for: r4v14, types: [boolean] */
    /* JADX WARN: Type inference failed for: r4v15 */
    /* JADX WARN: Type inference failed for: r4v30 */
    /* JADX WARN: Type inference failed for: r4v31, types: [int, boolean] */
    /* JADX WARN: Type inference failed for: r4v39 */
    /* JADX WARN: Type inference failed for: r4v82 */
    /* JADX WARN: Type inference failed for: r4v99 */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static l.C13948 m17568(bin.mt.json.JSONObject r36, bin.mt.json.JSONObject r37, java.lang.String r38) {
        /*
            Method dump skipped, instructions count: 8516
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C10357.m17568(bin.mt.json.JSONObject, bin.mt.json.JSONObject, java.lang.String):l.ܰ۠᩻");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C13948 m17569(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        java.lang.Object obj;
        char c;
        char c2;
        char c3;
        java.lang.Object obj2;
        java.lang.Object obj3;
        java.lang.Object obj4;
        char c4;
        java.lang.String str2;
        bin.mt.json.JSONValue jSONValue;
        boolean z;
        java.lang.String m17565;
        java.lang.String str3;
        java.lang.String str4;
        java.lang.String str5;
        l.C16102 m23117;
        char c5 = 65535;
        if (m17556(str)) {
            obj2 = "mt_file_create_directory";
            c = 0;
        } else {
            switch (str.hashCode()) {
                case -2123511115:
                    obj = "mt_file_create_directory";
                    if (str.equals(obj)) {
                        c = 0;
                        c2 = 0;
                        break;
                    }
                    c = 0;
                    c2 = 65535;
                    break;
                case -1971780391:
                    c3 = 0;
                    if (str.equals("mt_file_get_access_policy")) {
                        c2 = 1;
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1862022498:
                    c3 = 0;
                    if (str.equals("mt_apk_dex_xref")) {
                        c2 = 2;
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1857179271:
                    if (str.equals("mt_apk_patch_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 3;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1763539933:
                    if (str.equals("mt_file_transfer_cancel")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 4;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1647468000:
                    if (str.equals("mt_apk_resource_edit")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 5;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1647254348:
                    if (str.equals("mt_apk_resource_list")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 6;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1647080020:
                    c3 = 0;
                    if (str.equals("mt_apk_resource_read")) {
                        c2 = 7;
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1646888655:
                    c3 = 0;
                    if (str.equals("mt_apk_resource_xref")) {
                        c2 = '\b';
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1490064415:
                    if (str.equals("mt_apk_append_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '\t';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1458504493:
                    if (str.equals("mt_apk_native_disassemble")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '\n';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1346956598:
                    if (str.equals("mt_apk_list_entries")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 11;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1286882008:
                    if (str.equals("mt_device_get_info")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '\f';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1274719382:
                    if (str.equals("mt_apk_read_signature")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '\r';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1274201585:
                    c3 = 0;
                    if (str.equals("mt_crypto_aes_encrypt")) {
                        c2 = 14;
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1269838781:
                    if (str.equals("mt_apk_create_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 15;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1193005555:
                    c3 = 0;
                    if (str.equals("mt_crypto_hmac")) {
                        c2 = 16;
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1174937436:
                    if (str.equals("mt_file_delete_directory")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 17;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1132361204:
                    if (str.equals("mt_apk_native_list_items")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 18;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -1070178551:
                    if (str.equals("mt_file_patch_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 19;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -992889017:
                    if (str.equals("mt_apk_edit_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 20;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -982194168:
                    c3 = 0;
                    if (str.equals("mt_apk_native_xref")) {
                        c2 = 21;
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -907410957:
                    if (str.equals("mt_apk_build")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 22;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -894221867:
                    if (str.equals("mt_apk_native_patch_string")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 23;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -862597646:
                    if (str.equals("mt_codec_convert")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 24;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -730820207:
                    if (str.equals("mt_apk_edit_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 25;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -705433087:
                    if (str.equals("mt_file_edit_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 26;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -467411567:
                    if (str.equals("mt_apk_dex_read_pseudocode")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 27;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -462719868:
                    c3 = 0;
                    if (str.equals("mt_apk_native_map_address")) {
                        c2 = 28;
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -324644105:
                    if (str.equals("mt_apk_append_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 29;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -308599703:
                    if (str.equals("mt_apk_native_patch_instructions")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 30;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -299333417:
                    if (str.equals("mt_file_edit_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 31;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -283853312:
                    if (str.equals("mt_zip_read_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = ' ';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -240311493:
                    if (str.equals("mt_apk_read_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '!';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -225549832:
                    if (str.equals("mt_zip_read_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '\"';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -224001040:
                    if (str.equals("mt_apk_workspace_delete")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '#';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case -22322168:
                    if (str.equals("mt_apk_dex_list_classes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '$';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 159903338:
                    c3 = 0;
                    if (str.equals("mt_crypto_digest")) {
                        c2 = '%';
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 317338069:
                    if (str.equals("mt_apk_dex_read_class_outline")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '&';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 341208724:
                    if (str.equals("mt_zip_list")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '\'';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 341443208:
                    if (str.equals("mt_zip_test")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '(';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 362854631:
                    c3 = 0;
                    if (str.equals("mt_crypto_generate_random")) {
                        c2 = ')';
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 386458560:
                    if (str.equals("mt_file_copy")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '*';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 386721001:
                    if (str.equals("mt_file_list")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '+';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 386756636:
                    if (str.equals("mt_file_move")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = ',';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 386939551:
                    if (str.equals("mt_file_stat")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '-';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 408889875:
                    if (str.equals("mt_apk_list_available_apks")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '.';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 453244107:
                    if (str.equals("mt_file_read_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '/';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 462356615:
                    if (str.equals("mt_file_append_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '0';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 475473129:
                    if (str.equals("mt_apk_session_diff")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '1';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 505070749:
                    if (str.equals("mt_apk_list_installed_apps")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '2';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 536886279:
                    if (str.equals("mt_apk_native_inspect")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '3';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 714809027:
                    if (str.equals("mt_apk_copy_entry")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '4';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 769908445:
                    if (str.equals("mt_file_truncate_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '5';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 778136011:
                    if (str.equals("mt_apk_resource_add")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '6';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 978779171:
                    if (str.equals("mt_apk_workspace_list")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '7';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 978874831:
                    if (str.equals("mt_apk_workspace_open")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '8';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1011302619:
                    c3 = 0;
                    if (str.equals("mt_file_transfer_create_upload")) {
                        c2 = '9';
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1063038178:
                    if (str.equals("mt_file_transfer_create_download")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = ':';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1067933269:
                    if (str.equals("mt_apk_create_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = ';';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1124246557:
                    if (str.equals("mt_apk_read_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '<';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1149633677:
                    if (str.equals("mt_file_read_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = com.alipay.sdk.m.p.a.h;
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1223284484:
                    if (str.equals("mt_apk_resource_read_xml")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '>';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1234286962:
                    c3 = 0;
                    if (str.equals("mt_zip_create")) {
                        c2 = '?';
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1314084816:
                    if (str.equals("mt_apk_native_analyze_control_flow")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = '@';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1432121425:
                    if (str.equals("mt_file_append_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'A';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1457927789:
                    if (str.equals("mt_apk_truncate_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'B';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1495254575:
                    if (str.equals("mt_apk_stat")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'C';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1569313483:
                    if (str.equals("mt_zip_extract")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'D';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1583059936:
                    if (str.equals("mt_apk_install")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'E';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1598557249:
                    if (str.equals("mt_apk_resource_delete")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'F';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1616901197:
                    if (str.equals("mt_apk_search_structured")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'G';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1642795232:
                    if (str.equals("mt_apk_session_create")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'H';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1652347059:
                    if (str.equals("mt_file_create_bytes")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'I';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1747734847:
                    c3 = 0;
                    if (str.equals("mt_zip_update")) {
                        c2 = 'J';
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1809273529:
                    if (str.equals("mt_file_search_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'K';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1853810852:
                    if (str.equals("mt_apk_session_check")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'L';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1854933989:
                    if (str.equals("mt_file_create_text")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'M';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1875599671:
                    c3 = 0;
                    if (str.equals("mt_crypto_aes_decrypt")) {
                        c2 = 'N';
                        obj = "mt_file_create_directory";
                        c = 0;
                        break;
                    }
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1941193293:
                    if (str.equals("mt_file_transfer_get")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'O';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 1977596614:
                    if (str.equals("mt_apk_delete")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'P';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                case 2038747958:
                    if (str.equals("mt_file_delete")) {
                        obj = "mt_file_create_directory";
                        c = 0;
                        c2 = 'Q';
                        break;
                    }
                    c3 = 0;
                    c = c3;
                    obj = "mt_file_create_directory";
                    c2 = 65535;
                    break;
                default:
                    obj = "mt_file_create_directory";
                    c = 0;
                    c2 = 65535;
                    break;
            }
            switch (c2) {
                case 0:
                case 1:
                case 2:
                case 3:
                case 4:
                case 5:
                case 6:
                case 7:
                case '\b':
                case '\t':
                case '\n':
                case 11:
                case '\f':
                case '\r':
                case 14:
                case 15:
                case 16:
                case 17:
                case 18:
                case 19:
                case 20:
                case 21:
                case 22:
                case 23:
                case 24:
                case 25:
                case 26:
                case 27:
                case 28:
                case 29:
                case 30:
                case 31:
                case ' ':
                case '!':
                case '\"':
                case '#':
                case '$':
                case '%':
                case '&':
                case '\'':
                case '(':
                case ')':
                case '*':
                case '+':
                case ',':
                case com.tencent.mm.opensdk.modelmsg.WXMediaMessage.IMediaObject.TYPE_BUSINESS_CARD /* 45 */:
                case '.':
                case '/':
                case '0':
                case '1':
                case '2':
                case '3':
                case '4':
                case '5':
                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish512Cipher.ROTATION_3_2 /* 54 */:
                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_1_3 /* 55 */:
                case '8':
                case '9':
                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish256Cipher.ROTATION_6_0 /* 58 */:
                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_2_6 /* 59 */:
                case '<':
                case '=':
                case '>':
                case '?':
                case '@':
                case 'A':
                case 'B':
                case 'C':
                case 'D':
                case 'E':
                case 'F':
                case 'G':
                case 'H':
                case 'I':
                case 'J':
                case 'K':
                case com.tencent.mm.opensdk.modelmsg.WXMediaMessage.IMediaObject.TYPE_MUSIC_VIDEO /* 76 */:
                case 'M':
                case 'N':
                case 'O':
                case 'P':
                case 'Q':
                    obj2 = obj;
                    break;
                default:
                    return l.C13948.m22127(l.C14666.m23115(jSONObject, 2048));
            }
        }
        if (str.equals("mt_device_get_info") || str.equals("mt_apk_workspace_list") || str.equals("mt_file_get_access_policy")) {
            return l.C13948.m22127("");
        }
        l.C13230 c13230 = new l.C13230(2048);
        boolean z2 = jSONObject.size() > 40;
        bin.mt.json.JSONObject m17560 = m17560(jSONObject);
        boolean z3 = z2;
        int m17550 = m17550(m17560, str);
        if (m17550 > 1) {
            int i = m17550 > 3 ? bin.mt.plus.R.string.MT_Protector_res_0x7f13063d : bin.mt.plus.R.string.MT_Protector_res_0x7f13063c;
            obj3 = "mt_apk_resource_read";
            java.lang.Object[] objArr = new java.lang.Object[1];
            objArr[c] = java.lang.Integer.valueOf(m17550);
            c13230.m21410(l.C17388.m26664(i, objArr), false);
        } else {
            obj3 = "mt_apk_resource_read";
        }
        switch (str.hashCode()) {
            case -2123511115:
                obj4 = obj3;
                if (str.equals(obj2)) {
                    c4 = 0;
                    break;
                }
                c4 = 65535;
                break;
            case -1862022498:
                obj4 = obj3;
                if (str.equals("mt_apk_dex_xref")) {
                    c4 = 1;
                    break;
                }
                c4 = 65535;
                break;
            case -1857179271:
                obj4 = obj3;
                if (str.equals("mt_apk_patch_bytes")) {
                    c4 = 2;
                    break;
                }
                c4 = 65535;
                break;
            case -1763539933:
                obj4 = obj3;
                if (str.equals("mt_file_transfer_cancel")) {
                    c4 = 3;
                    break;
                }
                c4 = 65535;
                break;
            case -1647468000:
                obj4 = obj3;
                if (str.equals("mt_apk_resource_edit")) {
                    c4 = 4;
                    break;
                }
                c4 = 65535;
                break;
            case -1647254348:
                obj4 = obj3;
                if (str.equals("mt_apk_resource_list")) {
                    c4 = 5;
                    break;
                }
                c4 = 65535;
                break;
            case -1647080020:
                obj4 = obj3;
                if (str.equals(obj4)) {
                    c4 = 6;
                    break;
                }
                c4 = 65535;
                break;
            case -1646888655:
                if (str.equals("mt_apk_resource_xref")) {
                    obj4 = obj3;
                    c4 = 7;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1490064415:
                if (str.equals("mt_apk_append_bytes")) {
                    obj4 = obj3;
                    c4 = '\b';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1458504493:
                if (str.equals("mt_apk_native_disassemble")) {
                    obj4 = obj3;
                    c4 = '\t';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1346956598:
                if (str.equals("mt_apk_list_entries")) {
                    obj4 = obj3;
                    c4 = '\n';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1274719382:
                if (str.equals("mt_apk_read_signature")) {
                    obj4 = obj3;
                    c4 = 11;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1274201585:
                if (str.equals("mt_crypto_aes_encrypt")) {
                    obj4 = obj3;
                    c4 = '\f';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1269838781:
                if (str.equals("mt_apk_create_bytes")) {
                    obj4 = obj3;
                    c4 = '\r';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1233394267:
                if (str.equals("mt_apk_replace_bytes")) {
                    obj4 = obj3;
                    c4 = 14;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1193005555:
                if (str.equals("mt_crypto_hmac")) {
                    obj4 = obj3;
                    c4 = 15;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1174937436:
                if (str.equals("mt_file_delete_directory")) {
                    obj4 = obj3;
                    c4 = 16;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1132361204:
                if (str.equals("mt_apk_native_list_items")) {
                    obj4 = obj3;
                    c4 = 17;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -1070178551:
                if (str.equals("mt_file_patch_bytes")) {
                    obj4 = obj3;
                    c4 = 18;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -992889017:
                if (str.equals("mt_apk_edit_text")) {
                    obj4 = obj3;
                    c4 = 19;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -982194168:
                if (str.equals("mt_apk_native_xref")) {
                    obj4 = obj3;
                    c4 = 20;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -907410957:
                if (str.equals("mt_apk_build")) {
                    obj4 = obj3;
                    c4 = 21;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -894221867:
                if (str.equals("mt_apk_native_patch_string")) {
                    obj4 = obj3;
                    c4 = 22;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -862597646:
                if (str.equals("mt_codec_convert")) {
                    obj4 = obj3;
                    c4 = 23;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -839946443:
                if (str.equals("mt_file_replace_bytes")) {
                    obj4 = obj3;
                    c4 = 24;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -730820207:
                if (str.equals("mt_apk_edit_bytes")) {
                    obj4 = obj3;
                    c4 = 25;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -705433087:
                if (str.equals("mt_file_edit_bytes")) {
                    obj4 = obj3;
                    c4 = 26;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -467411567:
                if (str.equals("mt_apk_dex_read_pseudocode")) {
                    obj4 = obj3;
                    c4 = 27;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -462719868:
                if (str.equals("mt_apk_native_map_address")) {
                    obj4 = obj3;
                    c4 = 28;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -324644105:
                if (str.equals("mt_apk_append_text")) {
                    obj4 = obj3;
                    c4 = 29;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -308599703:
                if (str.equals("mt_apk_native_patch_instructions")) {
                    obj4 = obj3;
                    c4 = 30;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -299333417:
                if (str.equals("mt_file_edit_text")) {
                    obj4 = obj3;
                    c4 = 31;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -283853312:
                if (str.equals("mt_zip_read_text")) {
                    obj4 = obj3;
                    c4 = ' ';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -240311493:
                if (str.equals("mt_apk_read_text")) {
                    obj4 = obj3;
                    c4 = '!';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -225549832:
                if (str.equals("mt_zip_read_bytes")) {
                    obj4 = obj3;
                    c4 = '\"';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -224001040:
                if (str.equals("mt_apk_workspace_delete")) {
                    obj4 = obj3;
                    c4 = '#';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case -22322168:
                if (str.equals("mt_apk_dex_list_classes")) {
                    obj4 = obj3;
                    c4 = '$';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 159903338:
                if (str.equals("mt_crypto_digest")) {
                    obj4 = obj3;
                    c4 = '%';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 236872799:
                if (str.equals("mt_file_search_bytes")) {
                    obj4 = obj3;
                    c4 = '&';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 250516771:
                if (str.equals("mt_file_replace_text")) {
                    obj4 = obj3;
                    c4 = '\'';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 317338069:
                if (str.equals("mt_apk_dex_read_class_outline")) {
                    obj4 = obj3;
                    c4 = '(';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 341208724:
                if (str.equals("mt_zip_list")) {
                    obj4 = obj3;
                    c4 = ')';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 341443208:
                if (str.equals("mt_zip_test")) {
                    obj4 = obj3;
                    c4 = '*';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 362854631:
                if (str.equals("mt_crypto_generate_random")) {
                    obj4 = obj3;
                    c4 = '+';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 386458560:
                if (str.equals("mt_file_copy")) {
                    obj4 = obj3;
                    c4 = ',';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 386721001:
                if (str.equals("mt_file_list")) {
                    obj4 = obj3;
                    c4 = '-';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 386756636:
                if (str.equals("mt_file_move")) {
                    obj4 = obj3;
                    c4 = '.';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 386939551:
                if (str.equals("mt_file_stat")) {
                    obj4 = obj3;
                    c4 = '/';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 408889875:
                if (str.equals("mt_apk_list_available_apks")) {
                    obj4 = obj3;
                    c4 = '0';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 453244107:
                if (str.equals("mt_file_read_text")) {
                    obj4 = obj3;
                    c4 = '1';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 462356615:
                if (str.equals("mt_file_append_text")) {
                    obj4 = obj3;
                    c4 = '2';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 475473129:
                if (str.equals("mt_apk_session_diff")) {
                    obj4 = obj3;
                    c4 = '3';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 505070749:
                if (str.equals("mt_apk_list_installed_apps")) {
                    obj4 = obj3;
                    c4 = '4';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 536886279:
                if (str.equals("mt_apk_native_inspect")) {
                    obj4 = obj3;
                    c4 = '5';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 714809027:
                if (str.equals("mt_apk_copy_entry")) {
                    obj4 = obj3;
                    c4 = '6';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 769908445:
                if (str.equals("mt_file_truncate_bytes")) {
                    obj4 = obj3;
                    c4 = '7';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 778136011:
                if (str.equals("mt_apk_resource_add")) {
                    obj4 = obj3;
                    c4 = '8';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 978874831:
                if (str.equals("mt_apk_workspace_open")) {
                    obj4 = obj3;
                    c4 = '9';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1011302619:
                if (str.equals("mt_file_transfer_create_upload")) {
                    obj4 = obj3;
                    c4 = ':';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1022272809:
                if (str.equals("mt_apk_search_text")) {
                    obj4 = obj3;
                    c4 = ';';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1063038178:
                if (str.equals("mt_file_transfer_create_download")) {
                    obj4 = obj3;
                    c4 = '<';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1067933269:
                if (str.equals("mt_apk_create_text")) {
                    obj4 = obj3;
                    c4 = com.alipay.sdk.m.p.a.h;
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1124246557:
                if (str.equals("mt_apk_read_bytes")) {
                    obj4 = obj3;
                    c4 = '>';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1149633677:
                if (str.equals("mt_file_read_bytes")) {
                    obj4 = obj3;
                    c4 = '?';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1223284484:
                if (str.equals("mt_apk_resource_read_xml")) {
                    obj4 = obj3;
                    c4 = '@';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1234286962:
                if (str.equals("mt_zip_create")) {
                    obj4 = obj3;
                    c4 = 'A';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1314084816:
                if (str.equals("mt_apk_native_analyze_control_flow")) {
                    obj4 = obj3;
                    c4 = 'B';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1432121425:
                if (str.equals("mt_file_append_bytes")) {
                    obj4 = obj3;
                    c4 = 'C';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1457927789:
                if (str.equals("mt_apk_truncate_bytes")) {
                    obj4 = obj3;
                    c4 = 'D';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1495254575:
                if (str.equals("mt_apk_stat")) {
                    obj4 = obj3;
                    c4 = 'E';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1569313483:
                if (str.equals("mt_zip_extract")) {
                    obj4 = obj3;
                    c4 = 'F';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1583059936:
                if (str.equals("mt_apk_install")) {
                    obj4 = obj3;
                    c4 = 'G';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1598557249:
                if (str.equals("mt_apk_resource_delete")) {
                    obj4 = obj3;
                    c4 = 'H';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1609654255:
                if (str.equals("mt_apk_search_bytes")) {
                    obj4 = obj3;
                    c4 = 'I';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1616901197:
                if (str.equals("mt_apk_search_structured")) {
                    obj4 = obj3;
                    c4 = 'J';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1623298227:
                if (str.equals("mt_apk_replace_text")) {
                    obj4 = obj3;
                    c4 = 'K';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1642795232:
                if (str.equals("mt_apk_session_create")) {
                    obj4 = obj3;
                    c4 = 'L';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1652347059:
                if (str.equals("mt_file_create_bytes")) {
                    obj4 = obj3;
                    c4 = 'M';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1747734847:
                if (str.equals("mt_zip_update")) {
                    obj4 = obj3;
                    c4 = 'N';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1809273529:
                if (str.equals("mt_file_search_text")) {
                    obj4 = obj3;
                    c4 = 'O';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1853810852:
                if (str.equals("mt_apk_session_check")) {
                    obj4 = obj3;
                    c4 = 'P';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1854933989:
                if (str.equals("mt_file_create_text")) {
                    obj4 = obj3;
                    c4 = 'Q';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1875599671:
                if (str.equals("mt_crypto_aes_decrypt")) {
                    obj4 = obj3;
                    c4 = 'R';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1941193293:
                if (str.equals("mt_file_transfer_get")) {
                    obj4 = obj3;
                    c4 = 'S';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 1977596614:
                if (str.equals("mt_apk_delete")) {
                    obj4 = obj3;
                    c4 = 'T';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            case 2038747958:
                if (str.equals("mt_file_delete")) {
                    obj4 = obj3;
                    c4 = 'U';
                    break;
                }
                obj4 = obj3;
                c4 = 65535;
                break;
            default:
                obj4 = obj3;
                c4 = 65535;
                break;
        }
        java.lang.Object obj5 = obj4;
        java.lang.String str6 = "recursive";
        java.lang.String str7 = "destinationPath";
        java.lang.String str8 = "sourcePath";
        switch (c4) {
            case 0:
            case 16:
            case '/':
            case 'E':
            case 'U':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b8, m17560, str6);
                break;
            case 1:
            case 7:
            case '(':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306bf, m17560, "methodResolution");
                c13230.m21402(m17552(m17560, "scopes"), bin.mt.plus.R.string.MT_Protector_res_0x7f1306c3);
                if (!str.equals("mt_apk_resource_xref")) {
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306ac, m17560, "view");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306c3, m17560, "members");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130689, m17560, "maxChars");
                    break;
                }
                break;
            case 2:
            case 18:
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                bin.mt.json.JSONArray m17552 = m17552(m17560, "patches");
                for (int i2 = 0; i2 < java.lang.Math.min(3, m17552.size()); i2++) {
                    bin.mt.json.JSONObject m17559 = m17559(m17552, i2);
                    c13230.m21397(i2, "");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306ad, m17559, "byteOffset");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130695, m17559, "expectedHex");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306bc, m17559, "replacementHex");
                }
                c13230.m21395(m17552.size());
                break;
            case 3:
            case com.google.android.material.slider.BaseSlider.DEFAULT_LABEL_ANIMATION_ENTER_DURATION /* 83 */:
                c13230.m21387(bin.mt.plus.R.string.mcp_log_l_transfer_id, m17560, "transferId");
                break;
            case 4:
            case 6:
            case '8':
                bin.mt.json.JSONArray m175522 = m17552(m17560, str.endsWith("_read") ? "reads" : str.endsWith("_edit") ? "edits" : "adds");
                int i3 = 0;
                while (i3 < java.lang.Math.min(3, m175522.size())) {
                    bin.mt.json.JSONObject m175592 = m17559(m175522, i3);
                    java.lang.Object obj6 = obj5;
                    if (str.equals(obj6)) {
                        c13230.m21391("");
                    } else {
                        c13230.m21397(i3, l.C14666.m23116(m175592, "kind"));
                    }
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306c0, m175592, "locator");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d6, m175592, "variant");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d5, m175592, "valueXml");
                    bin.mt.json.JSONArray m175523 = m17552(m175592, "values");
                    for (int i4 = 0; i4 < java.lang.Math.min(3, m175523.size()); i4++) {
                        bin.mt.json.JSONObject m175593 = m17559(m175523, i4);
                        c13230.m21391(m17567(l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f1306d6, new java.lang.Object[0]), " · ", m17554(l.C14666.m23116(m175593, "variant"))));
                        c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d5, m175593, "valueXml");
                    }
                    c13230.m21395(m175523.size());
                    i3++;
                    obj5 = obj6;
                }
                c13230.m21395(m175522.size());
                break;
            case 5:
                java.lang.String m23116 = l.C14666.m23116(m17560, "view");
                if (!m23116.equals("resource_table") && !m23116.equals("resource_table_variants")) {
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "view");
                }
                c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d3, m17562((int) bin.mt.plus.R.string.MT_Protector_res_0x7f13062e, l.C14666.m23116(m17560, "typeName")), false);
                c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d6, m17562((int) bin.mt.plus.R.string.MT_Protector_res_0x7f13062e, m17548(l.C14666.m23116(m17560, "variant"))), false);
                break;
            case '\b':
            case '\r':
            case 25:
            case 26:
            case 29:
            case '2':
            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_1_3 /* 55 */:
            case 'C':
            case 'D':
            case 'M':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21389(m17560);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13069c, m17560, "hex");
                c13230.m21380(bin.mt.plus.R.string.MT_Protector_res_0x7f130685, m17560, "writeText");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13069b, m17560, "size");
                bin.mt.json.JSONArray m175524 = m17552(m17560, "edits");
                for (int i5 = 0; i5 < java.lang.Math.min(3, m175524.size()); i5++) {
                    bin.mt.json.JSONObject m175594 = m17559(m175524, i5);
                    c13230.m21397(i5, "");
                    long m17557 = m17557(m175594, "byteOffset", 0L);
                    c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306c3, l.C19011.m28729(l.C8412.m15214("[", ", ", m17557), m17557(m175594, "deleteBytes", 0L) + m17557, com.google.android.material.motion.MotionUtils.EASING_TYPE_FORMAT_END), false);
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306bc, m175594, "replacementHex");
                }
                c13230.m21395(m175524.size());
                break;
            case '\t':
            case 17:
            case 20:
            case 22:
            case 28:
            case 30:
            case '5':
            case 'B':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a3, m17560, "itemKind");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130680, m17560, "addressKind");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13067f, m17560, "address");
                if (str.equals("mt_apk_native_xref") || str.equals("mt_apk_native_map_address")) {
                    bin.mt.json.JSONArray m175525 = m17552(m17560, "targets");
                    for (int i6 = 0; i6 < java.lang.Math.min(3, m175525.size()); i6++) {
                        bin.mt.json.JSONObject m175595 = m17559(m175525, i6);
                        c13230.m21383(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m175595, "address");
                        c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130680, m175595, "addressKind");
                    }
                    c13230.m21386(m175525.size());
                }
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13069f, m17560, "instructionMode");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306c1, m17560, "scanKind");
                c13230.m21402(m17552(m17560, "referenceKinds"), bin.mt.plus.R.string.MT_Protector_res_0x7f1306b9);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130695, m17560, "expectedHex");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130687, m17560, "replacementAssembly");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130697, m17560, "expectedText");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306bb, m17560, "replacementText");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b2, m17560, "paddingMode");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a8, m17560, "maxBytes");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306aa, m17560, "maxInstructions");
                break;
            case '\n':
            case '$':
                c13230.m21406(m17560, "prefix", bin.mt.plus.R.string.MT_Protector_res_0x7f1306b5, bin.mt.plus.R.string.MT_Protector_res_0x7f1307ae);
                break;
            case 11:
                c13230.m21387(bin.mt.plus.R.string.mcp_log_l_workspace_id, m17560, "workspaceId");
                break;
            case '\f':
            case 15:
            case 23:
            case '%':
            case '+':
            case 'R':
                if (m17560.size() <= 7) {
                    switch (str.hashCode()) {
                        case -1274201585:
                            if (str.equals("mt_crypto_aes_encrypt")) {
                                c5 = 0;
                                break;
                            }
                            break;
                        case -1193005555:
                            if (str.equals("mt_crypto_hmac")) {
                                c5 = 1;
                                break;
                            }
                            break;
                        case 159903338:
                            if (str.equals("mt_crypto_digest")) {
                                c5 = 2;
                                break;
                            }
                            break;
                        case 1875599671:
                            if (str.equals("mt_crypto_aes_decrypt")) {
                                c5 = 3;
                                break;
                            }
                            break;
                    }
                    switch (c5) {
                        case 0:
                        case 3:
                            c13230.m21410(m17565(m17560, "transformation", "AES/ECB/PKCS7Padding", "AES/ECB/NoPadding", "AES/CBC/PKCS7Padding", "AES/CBC/NoPadding", "AES/CTR/NoPadding", com.alipay.sdk.m.b0.a.f), false);
                            break;
                        case 1:
                            z = false;
                            m17565 = m17565(m17560, "algorithm", "HMAC-SHA1", "HMAC-SHA256", "HMAC-SHA512");
                            c13230.m21410(m17565, z);
                            break;
                        case 2:
                            m17565 = m17565(m17560, "algorithm", "MD5", "SHA-1", org.bouncycastle.pqc.crypto.xmss.XMSSKeyParameters.SHA_256, org.bouncycastle.pqc.crypto.xmss.XMSSKeyParameters.SHA_512);
                            z = false;
                            c13230.m21410(m17565, z);
                            break;
                    }
                    bin.mt.json.JSONValue jSONValue2 = m17560.get("input");
                    if (jSONValue2 == null || !jSONValue2.isObject() || jSONValue2.asObject().size() > 2) {
                        str2 = "";
                    } else {
                        bin.mt.json.JSONObject asObject = jSONValue2.asObject();
                        java.lang.String m175652 = m17565(asObject, "encoding", "utf8", "hex", "base64", "base64url");
                        bin.mt.json.JSONValue jSONValue3 = asObject.get(com.alipay.sdk.m.t.e.m);
                        str2 = (jSONValue3 == null || !jSONValue3.isString()) ? m175652 : m17567(m175652, " · ", l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130674, java.lang.Integer.valueOf(jSONValue3.asString().length())));
                    }
                    c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f130690, m17567(str2, " → ", m17565(m17560, "outputEncoding", "utf8", "hex", "base64", "base64url")), false);
                    if (str.equals("mt_crypto_generate_random") && (jSONValue = m17560.get("byteCount")) != null && jSONValue.isNumber()) {
                        try {
                            int m6903 = l.C3174.m6903(jSONValue);
                            if (m6903 >= 1 && m6903 <= 4096) {
                                c13230.m21410(l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f13071d, java.lang.Integer.toString(m6903)), false);
                                break;
                            }
                        } catch (java.lang.ArithmeticException | java.lang.NumberFormatException unused) {
                            break;
                        }
                    }
                }
                break;
            case 14:
            case 24:
            case '&':
            case '\'':
            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_2_6 /* 59 */:
            case 'I':
            case 'K':
            case 'O':
                bin.mt.json.JSONObject m17547 = m17547(m17560, "scope");
                bin.mt.json.JSONArray m175526 = m17552(m17547, "paths");
                for (int i7 = 0; i7 < java.lang.Math.min(3, m175526.size()); i7++) {
                    bin.mt.json.JSONValue jSONValue4 = m175526.get(i7);
                    if (jSONValue4.isString()) {
                        c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306c3, jSONValue4.asString(), false);
                    }
                }
                c13230.m21395(m175526.size());
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b8, m17547, str6);
                if (m17557(m17547, "minSize", -1L) >= 0) {
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306e3, m17547, "minSize");
                }
                if (m17557(m17547, "maxSize", -1L) >= 0) {
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306df, m17547, "maxSize");
                }
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306e2, m17547, "minModifiedAt");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306de, m17547, "maxModifiedAt");
                if (!l.C14666.m23116(m17547, "namePattern").isEmpty()) {
                    c13230.m21391(l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f1306e8, new java.lang.Object[0]));
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a1, m17547, "namePattern");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b4, m17547, "namePatternType");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a7, m17547, "nameMatchMode");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13068b, m17547, "nameCaseSensitive");
                }
                boolean contains = str.contains("_replace_");
                bin.mt.json.JSONObject m175472 = m17547(m17560, "query");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306ac, m17560, "mode");
                if (!l.C14666.m23116(m175472, str.endsWith("_text") ? "pattern" : "patternHex").isEmpty()) {
                    c13230.m21391(l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f13064e, new java.lang.Object[0]));
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a1, m175472, str.endsWith("_text") ? "pattern" : "patternHex");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b4, m175472, "patternType");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13068b, m175472, "caseSensitive");
                }
                if (contains) {
                    c13230.m21380(bin.mt.plus.R.string.MT_Protector_res_0x7f1306bb, m175472, str.endsWith("_text") ? "writeText" : "replacementHex");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306ba, m175472, "occurrence");
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306bd, m175472, "replacementSyntax");
                    bin.mt.json.JSONArray m175527 = m17552(m17560, "targets");
                    for (int i8 = 0; i8 < java.lang.Math.min(3, m175527.size()); i8++) {
                        bin.mt.json.JSONObject m175596 = m17559(m175527, i8);
                        c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m175596, str.startsWith("mt_apk_") ? "locator" : com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                        if (m17557(m175596, "expectedReplacements", -1L) >= 0) {
                            c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130696, m175596, "expectedReplacements");
                        }
                    }
                    c13230.m21395(m175527.size());
                    break;
                }
                break;
            case 19:
            case 31:
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                c13230.m21389(m17560);
                bin.mt.json.JSONArray m175528 = m17552(m17560, "edits");
                for (int i9 = 0; i9 < java.lang.Math.min(3, m175528.size()); i9++) {
                    bin.mt.json.JSONObject m175597 = m17559(m175528, i9);
                    c13230.m21397(i9, l.C14666.m23116(m175597, "mode"));
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a6, m175597, "matchText");
                    c13230.m21380(bin.mt.plus.R.string.MT_Protector_res_0x7f1306bb, m175597, "writeText");
                }
                c13230.m21395(m175528.size());
                break;
            case 21:
                c13230.m21387(bin.mt.plus.R.string.mcp_log_l_session_id, m17560, "editSessionId");
                c13230.m21406(m17560, "outputPath", bin.mt.plus.R.string.MT_Protector_res_0x7f1306ae, bin.mt.plus.R.string.MT_Protector_res_0x7f13063a);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306af, m17560, "overwrite");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306c8, m17560, "sign");
                break;
            case 27:
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306cd, m17560, "style");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a9, m17560, "maxChars");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13069e, m17560, "includeInners");
                bin.mt.json.JSONArray m175529 = m17552(m17560, "reads");
                for (int i10 = 0; i10 < java.lang.Math.min(3, m175529.size()); i10++) {
                    c13230.m21383(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17559(m175529, i10), "locator");
                }
                c13230.m21386(m175529.size());
                break;
            case ' ':
            case '1':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130691, m17560, "entryPath");
                c13230.m21382(m17560);
                c13230.m21389(m17560);
                break;
            case '!':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306cd, m17560, "style");
                c13230.m21382(m17560);
                break;
            case '\"':
            case '>':
            case '?':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130691, m17560, "entryPath");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306ad, m17560, "byteOffset");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a8, m17560, "maxBytes");
                break;
            case '#':
                c13230.m21387(bin.mt.plus.R.string.mcp_log_l_workspace_id, m17560, "workspaceId");
                break;
            case ')':
            case '*':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130691, m17560, "entryPath");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b8, m17560, str6);
                break;
            case ',':
            case '.':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306ca, m17560, str8);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13068e, m17560, str7);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306af, m17560, "overwrite");
                break;
            case com.tencent.mm.opensdk.modelmsg.WXMediaMessage.IMediaObject.TYPE_BUSINESS_CARD /* 45 */:
                bin.mt.json.JSONValue jSONValue5 = m17560.get(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                if (jSONValue5 != null && jSONValue5.isString() && jSONValue5.asString().isEmpty()) {
                    c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130652, new java.lang.Object[0]), false);
                } else {
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                }
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b8, m17560, str6);
                break;
            case '0':
                c13230.m21406(m17560, "prefix", bin.mt.plus.R.string.MT_Protector_res_0x7f1306b5, bin.mt.plus.R.string.MT_Protector_res_0x7f1307ae);
                break;
            case '3':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306ac, m17554(l.C14666.m23116(m17560, "format")), false);
                c13230.m21389(m17560);
                break;
            case '4':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a1, m17560, "query");
                c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f130684, m17551(l.C14666.m23116(m17560, "appType")), false);
                break;
            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish512Cipher.ROTATION_3_2 /* 54 */:
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130691, m17560, "locator");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a5, m17560, "localPath");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306af, m17560, "overwrite");
                break;
            case '9':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130682, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d1, m17560, "temporary");
                break;
            case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish256Cipher.ROTATION_6_0 /* 58 */:
            case '<':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21403(m17560);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306af, m17560, "overwrite");
                if (str.equals("mt_file_transfer_create_upload")) {
                    c13230.m21406(m17560, "sha256", bin.mt.plus.R.string.MT_Protector_res_0x7f1306c7, bin.mt.plus.R.string.MT_Protector_res_0x7f1306ec);
                    break;
                }
                break;
            case '=':
            case 'Q':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                c13230.m21389(m17560);
                c13230.m21380(bin.mt.plus.R.string.MT_Protector_res_0x7f1301f2, m17560, "writeText");
                break;
            case '@':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306c0, m17560, "locator");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d6, m17560, "variant");
                break;
            case 'A':
            case 'F':
            case 'N':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306ae, m17560, "outputPath");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a2, m17560, "level");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306af, m17560, "overwrite");
                boolean equals = str.equals("mt_zip_create");
                boolean equals2 = str.equals("mt_zip_update");
                bin.mt.json.JSONArray m1755210 = m17552(m17560, equals2 ? "operations" : equals ? "sources" : "entries");
                if (!equals2 && !m1755210.isEmpty()) {
                    c13230.m21391(equals ? l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f1306ca, new java.lang.Object[0]) + " → " + l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130691, new java.lang.Object[0]) : l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130691, new java.lang.Object[0]) + " → " + l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f13068e, new java.lang.Object[0]));
                }
                int i11 = 0;
                while (i11 < java.lang.Math.min(3, m1755210.size())) {
                    bin.mt.json.JSONObject m175598 = m17559(m1755210, i11);
                    if (equals2) {
                        c13230.m21397(i11, l.C14666.m23116(m175598, "type"));
                        str3 = str8;
                        c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306ca, m175598, str3);
                        c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f130691, m175598, "entryPath");
                        str4 = str7;
                        c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13068e, m175598, str4);
                        c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13068e, m175598, "newEntryPath");
                        java.lang.String m231162 = l.C14666.m23116(m175598, "type");
                        bin.mt.json.JSONValue jSONValue6 = m175598.get("entryPath");
                        if (m231162.equals("add")) {
                            c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306af, m175598, "overwrite");
                        } else if (jSONValue6 != null && jSONValue6.isString() && jSONValue6.asString().endsWith("/")) {
                            if (m231162.equals("delete")) {
                                str5 = str6;
                                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b8, m175598, str5);
                            } else {
                                str5 = str6;
                                if (m231162.equals("rename")) {
                                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306e0, m175598, "mergeDirectories");
                                }
                            }
                        }
                        str5 = str6;
                    } else {
                        java.lang.String m231163 = l.C14666.m23116(m175598, !equals ? str7 : str8);
                        java.lang.String m231164 = l.C14666.m23116(m175598, "entryPath");
                        bin.mt.json.JSONValue jSONValue7 = m175598.get("entryPath");
                        if (jSONValue7 != null && jSONValue7.isString() && m231164.isEmpty()) {
                            m231164 = l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130b49, new java.lang.Object[0]);
                        }
                        java.lang.String str9 = !equals ? m231164 : m231163;
                        if (equals) {
                            m231163 = m231164;
                        }
                        l.C16102 m231172 = l.C14666.m23117(220, str9, true);
                        c13230.m21410(m231172.f54642 + " → " + m23117.f54642, l.C14666.m23117(220, m231163, true).f54641);
                        str5 = str6;
                        str4 = str7;
                        str3 = str8;
                    }
                    i11++;
                    str8 = str3;
                    str7 = str4;
                    str6 = str5;
                }
                c13230.m21395(m1755210.size());
                break;
            case 'G':
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b3, m17560, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                break;
            case 'H':
                bin.mt.json.JSONArray m1755211 = m17552(m17560, "deletes");
                for (int i12 = 0; i12 < java.lang.Math.min(3, m1755211.size()); i12++) {
                    bin.mt.json.JSONObject m175599 = m17559(m1755211, i12);
                    if (m1755211.size() > 1) {
                        c13230.m21397(i12, l.C14666.m23116(m175599, "kind"));
                    }
                    if (l.C14666.m23116(m175599, "kind").equals("type_variant")) {
                        c13230.m21387(bin.mt.plus.R.string.mcp_log_l_package_id, m175599, "packageId");
                        c13230.m21387(bin.mt.plus.R.string.mcp_log_l_type_id, m175599, "typeId");
                        c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d6, m17548(l.C14666.m23116(m175599, "variant")), false);
                    } else {
                        c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17553(m175599), false);
                    }
                }
                c13230.m21395(m1755211.size());
                break;
            case 'J':
                java.lang.String m231165 = l.C14666.m23116(m17560, "target");
                if (m231165.equals("overview")) {
                    c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306c3, l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f1306ef, new java.lang.Object[0]), false);
                } else if (m17546(m231165) == 0) {
                    c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306c3, m17560, "target");
                }
                bin.mt.json.JSONObject m175473 = m17547(m17560, "query");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a1, m175473, "pattern");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306b4, m175473, "patternType");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306a7, m175473, "matchMode");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13068b, m175473, "caseSensitive");
                break;
            case com.tencent.mm.opensdk.modelmsg.WXMediaMessage.IMediaObject.TYPE_MUSIC_VIDEO /* 76 */:
                c13230.m21387(bin.mt.plus.R.string.mcp_log_l_workspace_id, m17560, "workspaceId");
                break;
            case 'P':
                c13230.m21387(bin.mt.plus.R.string.mcp_log_l_session_id, m17560, "editSessionId");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f13068a, m17560, "runChecks");
                break;
            case 'T':
                c13230.m21387(bin.mt.plus.R.string.mcp_log_l_session_id, m17560, "editSessionId");
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17560, "locator");
                break;
        }
        if (z3) {
            c13230.m21385();
        }
        return new l.C13948(c13230.f44738.toString(), c13230.f44737);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code restructure failed: missing block: B:422:0x0609, code lost:
        r24 = r11;
     */
    /* JADX WARN: Removed duplicated region for block: B:392:0x05a4  */
    /* JADX WARN: Removed duplicated region for block: B:437:0x0641  */
    /* JADX WARN: Removed duplicated region for block: B:441:0x064f  */
    /* JADX WARN: Removed duplicated region for block: B:445:0x065d  */
    /* JADX WARN: Removed duplicated region for block: B:449:0x066b  */
    /* JADX WARN: Removed duplicated region for block: B:453:0x0679  */
    /* JADX WARN: Removed duplicated region for block: B:457:0x0687  */
    /* JADX WARN: Removed duplicated region for block: B:461:0x0695  */
    /* JADX WARN: Removed duplicated region for block: B:465:0x06a3  */
    /* JADX WARN: Removed duplicated region for block: B:469:0x06b1  */
    /* JADX WARN: Removed duplicated region for block: B:473:0x06bf  */
    /* JADX WARN: Removed duplicated region for block: B:477:0x06cd  */
    /* JADX WARN: Removed duplicated region for block: B:481:0x06db  */
    /* JADX WARN: Removed duplicated region for block: B:485:0x06e9  */
    /* JADX WARN: Removed duplicated region for block: B:489:0x06f7  */
    /* JADX WARN: Removed duplicated region for block: B:493:0x0705  */
    /* JADX WARN: Removed duplicated region for block: B:497:0x0713  */
    /* JADX WARN: Removed duplicated region for block: B:501:0x0721  */
    /* JADX WARN: Removed duplicated region for block: B:505:0x072f  */
    /* JADX WARN: Removed duplicated region for block: B:509:0x073d  */
    /* JADX WARN: Removed duplicated region for block: B:513:0x074b  */
    /* JADX WARN: Removed duplicated region for block: B:517:0x0759  */
    /* JADX WARN: Removed duplicated region for block: B:521:0x0767  */
    /* JADX WARN: Removed duplicated region for block: B:525:0x0775  */
    /* JADX WARN: Removed duplicated region for block: B:529:0x0783  */
    /* JADX WARN: Removed duplicated region for block: B:533:0x0791  */
    /* JADX WARN: Removed duplicated region for block: B:537:0x079f  */
    /* JADX WARN: Removed duplicated region for block: B:541:0x07ad  */
    /* JADX WARN: Removed duplicated region for block: B:545:0x07bb  */
    /* JADX WARN: Removed duplicated region for block: B:549:0x07c7  */
    /* JADX WARN: Removed duplicated region for block: B:553:0x07d2  */
    /* JADX WARN: Removed duplicated region for block: B:557:0x07dd  */
    /* JADX WARN: Removed duplicated region for block: B:561:0x07e8  */
    /* JADX WARN: Removed duplicated region for block: B:565:0x07f1  */
    /* JADX WARN: Removed duplicated region for block: B:569:0x07fa  */
    /* JADX WARN: Removed duplicated region for block: B:573:0x0803  */
    /* JADX WARN: Removed duplicated region for block: B:577:0x080c  */
    /* JADX WARN: Removed duplicated region for block: B:581:0x0815  */
    /* JADX WARN: Removed duplicated region for block: B:584:0x081d  */
    /* JADX WARN: Removed duplicated region for block: B:587:0x082b  */
    /* JADX WARN: Removed duplicated region for block: B:588:0x0837  */
    /* JADX WARN: Removed duplicated region for block: B:596:0x0887  */
    /* JADX WARN: Removed duplicated region for block: B:597:0x088f  */
    /* JADX WARN: Removed duplicated region for block: B:602:0x08aa  */
    /* JADX WARN: Removed duplicated region for block: B:603:0x08b6  */
    /* JADX WARN: Removed duplicated region for block: B:607:0x08e6  */
    /* JADX WARN: Removed duplicated region for block: B:611:0x08fe  */
    /* JADX WARN: Removed duplicated region for block: B:615:0x0916  */
    /* JADX WARN: Removed duplicated region for block: B:616:0x0922  */
    /* JADX WARN: Removed duplicated region for block: B:624:0x094a  */
    /* JADX WARN: Removed duplicated region for block: B:625:0x095e  */
    /* JADX WARN: Removed duplicated region for block: B:626:0x0973  */
    /* JADX WARN: Removed duplicated region for block: B:632:0x099a  */
    /* JADX WARN: Removed duplicated region for block: B:633:0x09a5  */
    /* JADX WARN: Removed duplicated region for block: B:634:0x09b0  */
    /* JADX WARN: Removed duplicated region for block: B:638:0x09cc  */
    /* JADX WARN: Removed duplicated region for block: B:639:0x09ed  */
    /* JADX WARN: Removed duplicated region for block: B:644:0x0a01  */
    /* JADX WARN: Removed duplicated region for block: B:647:0x0a0b  */
    /* JADX WARN: Removed duplicated region for block: B:698:0x0609 A[SYNTHETIC] */
    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static java.lang.String m17570(bin.mt.json.JSONObject r25, java.lang.String r26) {
        /*
            Method dump skipped, instructions count: 3488
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C10357.m17570(bin.mt.json.JSONObject, java.lang.String):java.lang.String");
    }

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static int m17546(java.lang.String str) {
        str.getClass();
        char c = 65535;
        switch (str.hashCode()) {
            case -1314764988:
                if (str.equals("resource_table_values")) {
                    c = 0;
                    break;
                }
                break;
            case 3008534:
                if (str.equals("axml")) {
                    c = 1;
                    break;
                }
                break;
            case 30684557:
                if (str.equals("resource_table_file_paths")) {
                    c = 2;
                    break;
                }
                break;
            case 109548804:
                if (str.equals("smali")) {
                    c = 3;
                    break;
                }
                break;
            case 502040595:
                if (str.equals("dex_string_members")) {
                    c = 4;
                    break;
                }
                break;
            case 504389862:
                if (str.equals("resource_table_names")) {
                    c = 5;
                    break;
                }
                break;
            case 530115961:
                if (str.equals("overview")) {
                    c = 6;
                    break;
                }
                break;
            case 650757722:
                if (str.equals("dex_strings")) {
                    c = 7;
                    break;
                }
                break;
            case 813601370:
                if (str.equals("native_strings")) {
                    c = '\b';
                    break;
                }
                break;
            case 951922099:
                if (str.equals("native_symbols")) {
                    c = '\t';
                    break;
                }
                break;
            case 1523978528:
                if (str.equals("dex_names")) {
                    c = '\n';
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130749;
            case 1:
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130744;
            case 2:
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130748;
            case 3:
                return bin.mt.plus.R.string.MT_Protector_res_0x7f13074a;
            case 4:
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130741;
            case 5:
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130747;
            case 6:
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130767;
            case 7:
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130743;
            case '\b':
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130745;
            case '\t':
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130746;
            case '\n':
                return bin.mt.plus.R.string.MT_Protector_res_0x7f130742;
            default:
                return 0;
        }
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static int m17550(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        java.lang.String str2;
        str.getClass();
        char c = 65535;
        switch (str.hashCode()) {
            case -1857179271:
                if (str.equals("mt_apk_patch_bytes")) {
                    c = 0;
                    break;
                }
                break;
            case -1647468000:
                if (str.equals("mt_apk_resource_edit")) {
                    c = 1;
                    break;
                }
                break;
            case -1647080020:
                if (str.equals("mt_apk_resource_read")) {
                    c = 2;
                    break;
                }
                break;
            case -1233394267:
                if (str.equals("mt_apk_replace_bytes")) {
                    c = 3;
                    break;
                }
                break;
            case -1070178551:
                if (str.equals("mt_file_patch_bytes")) {
                    c = 4;
                    break;
                }
                break;
            case -992889017:
                if (str.equals("mt_apk_edit_text")) {
                    c = 5;
                    break;
                }
                break;
            case -839946443:
                if (str.equals("mt_file_replace_bytes")) {
                    c = 6;
                    break;
                }
                break;
            case -730820207:
                if (str.equals("mt_apk_edit_bytes")) {
                    c = 7;
                    break;
                }
                break;
            case -705433087:
                if (str.equals("mt_file_edit_bytes")) {
                    c = '\b';
                    break;
                }
                break;
            case -467411567:
                if (str.equals("mt_apk_dex_read_pseudocode")) {
                    c = '\t';
                    break;
                }
                break;
            case -299333417:
                if (str.equals("mt_file_edit_text")) {
                    c = '\n';
                    break;
                }
                break;
            case 250516771:
                if (str.equals("mt_file_replace_text")) {
                    c = 11;
                    break;
                }
                break;
            case 778136011:
                if (str.equals("mt_apk_resource_add")) {
                    c = '\f';
                    break;
                }
                break;
            case 1234286962:
                if (str.equals("mt_zip_create")) {
                    c = '\r';
                    break;
                }
                break;
            case 1569313483:
                if (str.equals("mt_zip_extract")) {
                    c = 14;
                    break;
                }
                break;
            case 1598557249:
                if (str.equals("mt_apk_resource_delete")) {
                    c = 15;
                    break;
                }
                break;
            case 1623298227:
                if (str.equals("mt_apk_replace_text")) {
                    c = 16;
                    break;
                }
                break;
            case 1747734847:
                if (str.equals("mt_zip_update")) {
                    c = 17;
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
            case 4:
                str2 = "patches";
                break;
            case 1:
            case 5:
            case 7:
            case '\b':
            case '\n':
                str2 = "edits";
                break;
            case 2:
            case '\t':
                str2 = "reads";
                break;
            case 3:
            case 6:
            case 11:
            case 16:
                str2 = "targets";
                break;
            case '\f':
                str2 = "adds";
                break;
            case '\r':
                str2 = "sources";
                break;
            case 14:
                str2 = "entries";
                break;
            case 15:
                str2 = "deletes";
                break;
            case 17:
                str2 = "operations";
                break;
            default:
                str2 = "";
                break;
        }
        if (str2.isEmpty()) {
            return 0;
        }
        return m17552(m17560(jSONObject), str2).size();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17564(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String str2) {
        bin.mt.json.JSONObject m17547 = m17547(jSONObject, com.alipay.sdk.m.t.e.m);
        if (str.equals("mt_device_get_info")) {
            bin.mt.json.JSONObject m175472 = m17547(m17547, com.alipay.sdk.m.t.e.p);
            java.lang.String m17567 = m17567(l.C14666.m23116(m175472, "manufacturer"), " · ", l.C14666.m23116(m175472, "model"));
            if (!m17567.isEmpty()) {
                return l.C14666.m23114(512, m17567);
            }
        }
        if (str.startsWith("mt_file_transfer_")) {
            bin.mt.json.JSONValue jSONValue = m17547.get(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
            java.lang.String m30083 = (jSONValue == null || !jSONValue.isString()) ? "" : l.C20261.m30083(47, 1, jSONValue.asString());
            if (!m30083.isEmpty()) {
                return l.C14666.m23114(512, m30083);
            }
        }
        if (str.equals("mt_apk_resource_read")) {
            bin.mt.json.JSONObject m17559 = m17559(m17552(m17547, "results"), 0);
            java.lang.String m175672 = m17567(l.C14666.m23116(m17559, "type"), "/", l.C14666.m23116(m17559, "name"));
            if (!m175672.isEmpty()) {
                return l.C14666.m23114(512, m17567(m175672, " · ", m17554(l.C14666.m23116(m17559, "variant"))));
            }
        }
        return str2;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17551(java.lang.String str) {
        str.getClass();
        char c = 65535;
        switch (str.hashCode()) {
            case -887328209:
                if (str.equals("system")) {
                    c = 0;
                    break;
                }
                break;
            case 96673:
                if (str.equals(org.bouncycastle.jcajce.provider.config.ProviderConfigurationPermission.ALL_STR)) {
                    c = 1;
                    break;
                }
                break;
            case 3599307:
                if (str.equals("user")) {
                    c = 2;
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
                return l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130637, new java.lang.Object[0]);
            case 1:
                return l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130634, new java.lang.Object[0]);
            case 2:
                return l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130638, new java.lang.Object[0]);
            default:
                return str;
        }
    }

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public static boolean m17571(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        return str.equals("mt_apk_install") && l.C14666.m23116(m17547(jSONObject, com.alipay.sdk.m.t.e.m), com.alipay.sdk.m.n.c.a).equals(com.alipay.sdk.m.y.k.j);
    }

    /* JADX WARN: Code restructure failed: missing block: B:12:0x0032, code lost:
        if (m17547(r4, com.umeng.analytics.pro.d.O).isEmpty() == false) goto L20;
     */
    /* JADX WARN: Code restructure failed: missing block: B:18:0x0050, code lost:
        if (l.C14666.m23116(r4, r9).isEmpty() == false) goto L20;
     */
    /* JADX WARN: Code restructure failed: missing block: B:19:0x0052, code lost:
        r5 = true;
     */
    /* JADX WARN: Code restructure failed: missing block: B:20:0x0054, code lost:
        r5 = false;
     */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static bin.mt.json.JSONArray m17558(bin.mt.json.JSONArray r8, java.lang.String r9) {
        /*
            bin.mt.json.JSONArray r0 = new bin.mt.json.JSONArray
            r0.<init>()
            r1 = 200(0xc8, float:2.8E-43)
            int r2 = r8.size()
            int r1 = java.lang.Math.min(r1, r2)
            r2 = 0
        L10:
            r3 = 2
            if (r2 >= r3) goto L64
            r3 = 0
        L14:
            if (r3 >= r1) goto L61
            int r4 = r0.size()
            r5 = 3
            if (r4 >= r5) goto L61
            bin.mt.json.JSONObject r4 = m17559(r8, r3)
            java.lang.String r5 = "error"
            boolean r6 = r9.equals(r5)
            r7 = 1
            if (r6 == 0) goto L35
            bin.mt.json.JSONObject r5 = m17547(r4, r5)
            boolean r5 = r5.isEmpty()
            if (r5 != 0) goto L54
            goto L52
        L35:
            java.lang.String r5 = "status"
            boolean r6 = r9.equals(r5)
            if (r6 == 0) goto L48
            java.lang.String r5 = l.C14666.m23116(r4, r5)
            java.lang.String r6 = "failed"
            boolean r5 = r5.equals(r6)
            goto L55
        L48:
            java.lang.String r5 = l.C14666.m23116(r4, r9)
            boolean r5 = r5.isEmpty()
            if (r5 != 0) goto L54
        L52:
            r5 = 1
            goto L55
        L54:
            r5 = 0
        L55:
            if (r2 != 0) goto L58
            goto L59
        L58:
            r7 = 0
        L59:
            if (r5 != r7) goto L5e
            r0.add(r4)
        L5e:
            int r3 = r3 + 1
            goto L14
        L61:
            int r2 = r2 + 1
            goto L10
        L64:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C10357.m17558(bin.mt.json.JSONArray, java.lang.String):bin.mt.json.JSONArray");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17566(java.lang.String str) {
        int indexOf = str.indexOf(58);
        if (indexOf >= 0) {
            java.lang.String substring = str.substring(0, indexOf);
            java.lang.String substring2 = str.substring(indexOf + 1);
            if (substring.equals("zip_entry") || substring.equals("axml") || substring.equals("resource")) {
                return substring2;
            }
            if (substring.equals("dex_class") || substring.equals("dex_method") || substring.equals("dex_field")) {
                int indexOf2 = substring2.indexOf(";->");
                if (indexOf2 >= 0) {
                    java.lang.StringBuilder sb = new java.lang.StringBuilder();
                    sb.append(substring2.substring(0, indexOf2));
                    sb.append(".");
                    substring2 = l.C24094.m34342(indexOf2 + 3, substring2, sb);
                } else if (substring2.endsWith(com.alipay.sdk.m.y.l.b)) {
                    substring2 = l.C5251.m10541(1, 0, substring2);
                }
                if (substring2.startsWith("L")) {
                    substring2 = substring2.substring(1);
                }
                return substring2.replace('/', '.');
            }
        }
        return str;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17567(java.lang.String str, java.lang.String str2, java.lang.String str3) {
        return str.isEmpty() ? str3 : str3.isEmpty() ? str : l.C13748.m21903(str, str2, str3);
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17553(bin.mt.json.JSONObject jSONObject) {
        return m17567("type_variant".equals(l.C14666.m23116(jSONObject, "kind")) ? m17567(l.C14666.m23116(jSONObject, "packageId"), "/", l.C14666.m23116(jSONObject, "typeId")) : m17566(l.C14666.m23116(jSONObject, "locator")), " · ", m17554(l.C14666.m23116(jSONObject, "variant")));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17561(int i, bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        int i2;
        java.lang.String m23116 = l.C14666.m23116(jSONObject, "code");
        if (m23116.isEmpty()) {
            m23116 = l.C14666.m23116(jSONObject, "errorCode");
        }
        if (i == 0) {
            m23116.getClass();
            char c = 65535;
            switch (m23116.hashCode()) {
                case -1711692763:
                    if (m23116.equals("INVALID_ARGUMENT")) {
                        c = 0;
                        break;
                    }
                    break;
                case -1324090901:
                    if (m23116.equals("ZIP_ENTRY_NOT_FOUND")) {
                        c = 1;
                        break;
                    }
                    break;
                case -1285732192:
                    if (m23116.equals("FILE_TARGET_VERSION_MISMATCH")) {
                        c = 2;
                        break;
                    }
                    break;
                case -1131400821:
                    if (m23116.equals("RESOURCE_VARIANT_NOT_FOUND")) {
                        c = 3;
                        break;
                    }
                    break;
                case -1031697144:
                    if (m23116.equals("RESOURCE_TYPE_VARIANT_NOT_FOUND")) {
                        c = 4;
                        break;
                    }
                    break;
                case -805696925:
                    if (m23116.equals("TARGET_VERSION_MISMATCH")) {
                        c = 5;
                        break;
                    }
                    break;
                case -415817381:
                    if (m23116.equals("FILE_PATCH_EXPECTED_MISMATCH")) {
                        c = 6;
                        break;
                    }
                    break;
                case -48717485:
                    if (m23116.equals("FILE_ACCESS_DENIED")) {
                        c = 7;
                        break;
                    }
                    break;
                case -8285211:
                    if (m23116.equals("RESOURCE_NOT_FOUND")) {
                        c = '\b';
                        break;
                    }
                    break;
                case 64217886:
                    if (m23116.equals("PATCH_EXPECTED_MISMATCH")) {
                        c = '\t';
                        break;
                    }
                    break;
                case 231469015:
                    if (m23116.equals("SMALI_COMPILE_FAILED_IN_SESSION")) {
                        c = '\n';
                        break;
                    }
                    break;
                case 346184659:
                    if (m23116.equals("FILE_NOT_FOUND")) {
                        c = 11;
                        break;
                    }
                    break;
                case 1545217417:
                    if (m23116.equals("EDIT_TEXT_PREPARE_FAILED_IN_SESSION")) {
                        c = '\f';
                        break;
                    }
                    break;
                case 1587818236:
                    if (m23116.equals("ARGUMENTS_TOO_COMPLEX")) {
                        c = '\r';
                        break;
                    }
                    break;
                case 1746683622:
                    if (m23116.equals("APK_ENTRY_NOT_FOUND")) {
                        c = 14;
                        break;
                    }
                    break;
                case 1894027322:
                    if (m23116.equals("RESOURCE_COMPILE_FAILED")) {
                        c = 15;
                        break;
                    }
                    break;
                case 2003789592:
                    if (m23116.equals("ZIP_NOT_FOUND")) {
                        c = 16;
                        break;
                    }
                    break;
            }
            switch (c) {
                case 0:
                case '\r':
                    i2 = bin.mt.plus.R.string.MT_Protector_res_0x7f13067c;
                    break;
                case 1:
                case 3:
                case 4:
                case '\b':
                case 14:
                    i2 = bin.mt.plus.R.string.MT_Protector_res_0x7f130725;
                    break;
                case 2:
                case 5:
                    i2 = bin.mt.plus.R.string.MT_Protector_res_0x7f1307b1;
                    break;
                case 6:
                case '\t':
                    i2 = bin.mt.plus.R.string.MT_Protector_res_0x7f13063f;
                    break;
                case 7:
                    i2 = bin.mt.plus.R.string.MT_Protector_res_0x7f13062b;
                    break;
                case '\n':
                case '\f':
                case 15:
                    i2 = bin.mt.plus.R.string.MT_Protector_res_0x7f130649;
                    break;
                case 11:
                case 16:
                    i2 = bin.mt.plus.R.string.MT_Protector_res_0x7f1306e4;
                    break;
                default:
                    i2 = bin.mt.plus.R.string.MT_Protector_res_0x7f130642;
                    break;
            }
        } else {
            i2 = i;
        }
        java.lang.String str2 = m23116.length() <= 80 ? m23116 : "";
        int i3 = 0;
        while (true) {
            if (i3 < str2.length()) {
                char charAt = str2.charAt(i3);
                if ((charAt < 'A' || charAt > 'Z') && ((charAt < '0' || charAt > '9') && charAt != '_')) {
                    str2 = "";
                } else {
                    i3++;
                }
            }
        }
        l.C13230 c13230 = new l.C13230(4096);
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        sb.append(l.C17388.m26664(i2, new java.lang.Object[0]));
        sb.append(str2.isEmpty() ? "" : l.C8305.m15136(" (", str2, com.google.android.material.motion.MotionUtils.EASING_TYPE_FORMAT_END));
        c13230.m21410(sb.toString(), false);
        if (m23116.equals("INVALID_ARGUMENT")) {
            bin.mt.json.JSONArray m17552 = m17552(jSONObject, "issues");
            int i4 = 0;
            for (int i5 = 3; i4 < java.lang.Math.min(i5, m17552.size()); i5 = 3) {
                bin.mt.json.JSONObject m17559 = m17559(m17552, i4);
                java.lang.String m231162 = l.C14666.m23116(m17559, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                if (m231162.length() <= 96 && !l.C14666.m23118(m231162)) {
                    if ("missing".equals(l.C14666.m23116(m17559, "code"))) {
                        c13230.m21410(l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f1306e5, m231162), false);
                    } else {
                        c13230.m21383(bin.mt.plus.R.string.MT_Protector_res_0x7f130686, m17559, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
                        c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d3, l.C14666.m23116(m17559, "code"), false);
                        java.lang.String m231163 = l.C14666.m23116(m17559, "message");
                        if (m231163.startsWith("Expected ") && m231163.length() < 256) {
                            c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f130681, m231163.substring(9), false);
                        }
                    }
                }
                i4++;
            }
            if (m17552.size() > 3 || m17549(jSONObject, "issuesTruncated")) {
                c13230.m21410("…", false);
            }
        }
        if (str.equals("mt_apk_resource_delete")) {
            bin.mt.json.JSONObject m17547 = m17547(jSONObject, "diagnostics");
            bin.mt.json.JSONObject m175472 = m17547(m17547, "target");
            long m17557 = m17557(m17547, "failedDeleteIndex", -1L);
            if (m17557 >= 0 && m17557 < 200) {
                c13230.m21397((int) m17557, l.C14666.m23116(m175472, "kind"));
            }
            java.lang.String m17553 = m17553(m175472);
            if (!m17553.isEmpty()) {
                c13230.m21398(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m17553, false);
            }
        }
        bin.mt.json.JSONObject m175473 = m17547(jSONObject, "diagnostics");
        if (m23116.equals("SMALI_COMPILE_FAILED_IN_SESSION") || m23116.equals("EDIT_TEXT_PREPARE_FAILED_IN_SESSION")) {
            bin.mt.json.JSONArray m175522 = m17552(m175473, "failures");
            for (int i6 = 0; i6 < java.lang.Math.min(3, m175522.size()); i6++) {
                bin.mt.json.JSONObject m175592 = m17559(m175522, i6);
                c13230.m21387(bin.mt.plus.R.string.MT_Protector_res_0x7f1306d0, m175592, "locator");
                c13230.m21392(bin.mt.plus.R.string.MT_Protector_res_0x7f1306cc, m175592, "line");
                c13230.m21392(bin.mt.plus.R.string.MT_Protector_res_0x7f130693, m175592, "column");
            }
            c13230.m21395(m175522.size());
            if (m17549(m175473, "overlaySaved")) {
                c13230.m21410(l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f13071a, new java.lang.Object[0]), false);
            }
        }
        c13230.m21405(m175473, str);
        return c13230.toString();
    }

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m17547(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        return (jSONValue == null || !jSONValue.isObject()) ? new bin.mt.json.JSONObject() : m17560(jSONValue.asObject());
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONArray m17552(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        return (jSONValue == null || !jSONValue.isArray()) ? new bin.mt.json.JSONArray() : jSONValue.asArray();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m17559(bin.mt.json.JSONArray jSONArray, int i) {
        return (i >= jSONArray.size() || !jSONArray.get(i).isObject()) ? new bin.mt.json.JSONObject() : m17560(jSONArray.get(i).asObject());
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static long m17557(bin.mt.json.JSONObject jSONObject, java.lang.String str, long j) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue != null && jSONValue.isNumber()) {
            try {
                return jSONValue.asLong();
            } catch (java.lang.NumberFormatException unused) {
            }
        }
        return j;
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public static boolean m17549(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        return jSONValue != null && jSONValue.isBoolean() && jSONValue.asBoolean();
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static boolean m17555(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        return (jSONValue == null || !jSONValue.isBoolean() || jSONValue.asBoolean()) ? false : true;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m17560(bin.mt.json.JSONObject jSONObject) {
        if (jSONObject.size() <= 40) {
            return jSONObject;
        }
        bin.mt.json.JSONObject jSONObject2 = new bin.mt.json.JSONObject();
        java.util.Iterator it = jSONObject.iterator();
        int i = 0;
        while (it.hasNext()) {
            bin.mt.json.JSONObject.Member member = (bin.mt.json.JSONObject.Member) it.next();
            int i2 = i + 1;
            if (i == 40) {
                break;
            }
            jSONObject2.put(member.getName(), member.getValue());
            i = i2;
        }
        return jSONObject2;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17565(bin.mt.json.JSONObject jSONObject, java.lang.String str, java.lang.String... strArr) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        if (jSONValue == null || !jSONValue.isString()) {
            return "";
        }
        for (java.lang.String str2 : strArr) {
            if (str2.equals(jSONValue.asString())) {
                return str2;
            }
        }
        return "";
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17562(int i, java.lang.String str) {
        if ("*".equals(str)) {
            return l.C17388.m26664(i, new java.lang.Object[0]);
        }
        return m17554(str);
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17548(java.lang.String str) {
        return str.startsWith("-") ? str.substring(1) : m17554(str);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17563(bin.mt.json.JSONArray jSONArray) {
        if (jSONArray.isEmpty() || jSONArray.size() > 200) {
            return "";
        }
        java.lang.String m23116 = l.C14666.m23116(m17559(jSONArray, 0), "kind");
        for (int i = 1; i < jSONArray.size(); i++) {
            if (!m23116.equals(l.C14666.m23116(m17559(jSONArray, i), "kind"))) {
                return "";
            }
        }
        return m23116;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m17554(java.lang.String str) {
        int i;
        str.getClass();
        char c = 65535;
        switch (str.hashCode()) {
            case -1844222469:
                if (str.equals("unchanged")) {
                    c = 0;
                    break;
                }
                break;
            case -1743438373:
                if (str.equals("symbols")) {
                    c = 1;
                    break;
                }
                break;
            case -1420669455:
                if (str.equals("write_target")) {
                    c = 2;
                    break;
                }
                break;
            case -1335458389:
                if (str.equals("delete")) {
                    c = 3;
                    break;
                }
                break;
            case -1281977283:
                if (str.equals(com.alipay.sdk.m.y.k.j)) {
                    c = 4;
                    break;
                }
                break;
            case -1248968420:
                if (str.equals("insert_after_match")) {
                    c = 5;
                    break;
                }
                break;
            case -1113584459:
                if (str.equals("read_only")) {
                    c = 6;
                    break;
                }
                break;
            case -962584979:
                if (str.equals("directory")) {
                    c = 7;
                    break;
                }
                break;
            case -934594754:
                if (str.equals("rename")) {
                    c = '\b';
                    break;
                }
                break;
            case -908829698:
                if (str.equals("dex_classes")) {
                    c = '\t';
                    break;
                }
                break;
            case -697996160:
                if (str.equals("type_variant")) {
                    c = '\n';
                    break;
                }
                break;
            case -608196048:
                if (str.equals("resource_table_variants")) {
                    c = 11;
                    break;
                }
                break;
            case -603137600:
                if (str.equals("not_attempted")) {
                    c = '\f';
                    break;
                }
                break;
            case -567445985:
                if (str.equals("contains")) {
                    c = '\r';
                    break;
                }
                break;
            case -430332880:
                if (str.equals("replaced")) {
                    c = 14;
                    break;
                }
                break;
            case -341064690:
                if (str.equals("resource")) {
                    c = 15;
                    break;
                }
                break;
            case -318184504:
                if (str.equals("preview")) {
                    c = 16;
                    break;
                }
                break;
            case -153875466:
                if (str.equals("read_write")) {
                    c = 17;
                    break;
                }
                break;
            case 96417:
                if (str.equals("add")) {
                    c = 18;
                    break;
                }
                break;
            case 96673:
                if (str.equals(org.bouncycastle.jcajce.provider.config.ProviderConfigurationPermission.ALL_STR)) {
                    c = 19;
                    break;
                }
                break;
            case 3005871:
                if (str.equals("auto")) {
                    c = 20;
                    break;
                }
                break;
            case 3029889:
                if (str.equals("both")) {
                    c = 21;
                    break;
                }
                break;
            case 3059181:
                if (str.equals("code")) {
                    c = 22;
                    break;
                }
                break;
            case 3076010:
                if (str.equals(com.alipay.sdk.m.t.e.m)) {
                    c = 23;
                    break;
                }
                break;
            case 3079692:
                if (str.equals("deny")) {
                    c = 24;
                    break;
                }
                break;
            case 3143036:
                if (str.equals("file")) {
                    c = 25;
                    break;
                }
                break;
            case 3387192:
                if (str.equals("none")) {
                    c = 26;
                    break;
                }
                break;
            case 64044235:
                if (str.equals("insert_before_match")) {
                    c = 27;
                    break;
                }
                break;
            case 93029230:
                if (str.equals("apply")) {
                    c = 28;
                    break;
                }
                break;
            case 96946943:
                if (str.equals("exact")) {
                    c = 29;
                    break;
                }
                break;
            case 97440432:
                if (str.equals("first")) {
                    c = 30;
                    break;
                }
                break;
            case 108386723:
                if (str.equals("ready")) {
                    c = 31;
                    break;
                }
                break;
            case 108392519:
                if (str.equals("regex")) {
                    c = ' ';
                    break;
                }
                break;
            case 182460591:
                if (str.equals("literal")) {
                    c = '!';
                    break;
                }
                break;
            case 236785797:
                if (str.equals("variant")) {
                    c = '\"';
                    break;
                }
                break;
            case 302817373:
                if (str.equals("resource_table")) {
                    c = '#';
                    break;
                }
                break;
            case 466165515:
                if (str.equals("virtual")) {
                    c = '$';
                    break;
                }
                break;
            case 851399026:
                if (str.equals("zip_entries")) {
                    c = '%';
                    break;
                }
                break;
            case 947936814:
                if (str.equals("sections")) {
                    c = '&';
                    break;
                }
                break;
            case 1402673274:
                if (str.equals("replace_match")) {
                    c = '\'';
                    break;
                }
                break;
            case 1544803905:
                if (str.equals("default")) {
                    c = '(';
                    break;
                }
                break;
            case 1922795702:
                if (str.equals("file_offset")) {
                    c = ')';
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306ea;
                break;
            case 1:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306cf;
                break;
            case 2:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1307b8;
                break;
            case 3:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130653;
                break;
            case 4:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f13066a;
                break;
            case 5:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130675;
                break;
            case 6:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306fa;
                break;
            case 7:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130662;
                break;
            case '\b':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306ff;
                break;
            case '\t':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130659;
                break;
            case '\n':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130705;
                break;
            case 11:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f13070b;
                break;
            case '\f':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306f6;
                break;
            case '\r':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f13064d;
                break;
            case 14:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306f9;
                break;
            case 15:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306c0;
                break;
            case 16:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306f7;
                break;
            case 17:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306fc;
                break;
            case 18:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f13062c;
                break;
            case 19:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130700;
                break;
            case 20:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f13063a;
                break;
            case 21:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130648;
                break;
            case 22:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130647;
                break;
            case 23:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130650;
                break;
            case 24:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1305fb;
                break;
            case 25:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f13066b;
                break;
            case 26:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306ec;
                break;
            case 27:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130676;
                break;
            case 28:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306f4;
                break;
            case 29:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130668;
                break;
            case 30:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130701;
                break;
            case 31:
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306f8;
                break;
            case ' ':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306fe;
                break;
            case '!':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306db;
                break;
            case '\"':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306d6;
                break;
            case '#':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f13070a;
                break;
            case '$':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1307b2;
                break;
            case '%':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1307bb;
                break;
            case '&':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f1306c5;
                break;
            case '\'':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130702;
                break;
            case '(':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f130651;
                break;
            case ')':
                i = bin.mt.plus.R.string.MT_Protector_res_0x7f13066d;
                break;
            default:
                i = 0;
                break;
        }
        return i == 0 ? str : l.C17388.m26664(i, new java.lang.Object[0]);
    }
}
