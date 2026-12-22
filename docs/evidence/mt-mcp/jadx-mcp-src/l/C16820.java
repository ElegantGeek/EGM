package l;
/* compiled from: 26HN */
/* renamed from: l.ܽ۠᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C16820 extends l.AbstractC13453 {

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public final android.widget.ProgressBar f57098;

    /* renamed from: ۖ  reason: not valid java name and contains not printable characters */
    public final android.widget.TextView f57099;

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final android.widget.TextView f57100;

    /* renamed from: ۘ  reason: not valid java name and contains not printable characters */
    public final android.widget.TextView f57101;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final l.C22020 f57102;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C1738 f57103;

    /* renamed from: ۠  reason: not valid java name and contains not printable characters */
    public final l.C1738 f57104;

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public final int f57105;

    /* renamed from: ۧ  reason: not valid java name and contains not printable characters */
    public final android.widget.TextView f57106;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final android.widget.TextView f57107;

    /* renamed from: ۬  reason: not valid java name and contains not printable characters */
    public final android.widget.TextView f57108;

    /* renamed from: ܶ  reason: not valid java name and contains not printable characters */
    public final android.widget.TextView f57109;

    /* renamed from: ܽ  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ l.ActivityC15384 f57110;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final android.widget.TextView f57111;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public java.lang.String f57112;

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public final android.widget.ImageView f57113;

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public final android.view.View f57114;

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public l.C9259 f57115;

    /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
    public C16820(l.ActivityC15384 activityC15384, android.view.View view) {
        super(view);
        this.f57110 = activityC15384;
        this.f57108 = (android.widget.TextView) view.findViewById(bin.mt.plus.R.id.logTitle);
        this.f57113 = (android.widget.ImageView) view.findViewById(bin.mt.plus.R.id.MT_Protector_res_0x7f0a035b);
        this.f57098 = (android.widget.ProgressBar) view.findViewById(bin.mt.plus.R.id.MT_Protector_res_0x7f0a035d);
        this.f57100 = (android.widget.TextView) view.findViewById(bin.mt.plus.R.id.MT_Protector_res_0x7f0a0358);
        this.f57107 = (android.widget.TextView) view.findViewById(bin.mt.plus.R.id.logAppName);
        this.f57106 = (android.widget.TextView) view.findViewById(bin.mt.plus.R.id.logTarget);
        this.f57099 = (android.widget.TextView) view.findViewById(bin.mt.plus.R.id.logTool);
        this.f57101 = (android.widget.TextView) view.findViewById(bin.mt.plus.R.id.logStartTime);
        this.f57111 = (android.widget.TextView) view.findViewById(bin.mt.plus.R.id.MT_Protector_res_0x7f0a0353);
        this.f57103 = (l.C1738) view.findViewById(bin.mt.plus.R.id.MT_Protector_res_0x7f0a0352);
        this.f57104 = (l.C1738) view.findViewById(bin.mt.plus.R.id.logResult);
        this.f57109 = (android.widget.TextView) view.findViewById(bin.mt.plus.R.id.logTimings);
        this.f57102 = (l.C22020) view.findViewById(bin.mt.plus.R.id.MT_Protector_res_0x7f0a0356);
        android.view.View findViewById = view.findViewById(bin.mt.plus.R.id.logHeader);
        this.f57114 = findViewById;
        this.f57105 = l.C9489.m16418(view.getContext().getTheme(), 16842806).getDefaultColor();
        findViewById.setOnClickListener(new l.View$OnClickListenerC11776(2, this));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m25904(l.C9259 c9259) {
        java.lang.String string;
        int i;
        int i2;
        int i3;
        this.f57115 = c9259;
        int i4 = c9259.f31784;
        java.lang.String str = c9259.f31790;
        java.lang.String str2 = c9259.f31789;
        l.EnumC4949 enumC4949 = c9259.f31796;
        l.ActivityC15384 activityC15384 = this.f57110;
        if (i4 != 0) {
            string = activityC15384.getString(i4);
        } else {
            str2.getClass();
            char c = 65535;
            switch (str2.hashCode()) {
                case -2123511115:
                    if (str2.equals("mt_file_create_directory")) {
                        c = 0;
                        break;
                    }
                    break;
                case -1971780391:
                    if (str2.equals("mt_file_get_access_policy")) {
                        c = 1;
                        break;
                    }
                    break;
                case -1862022498:
                    if (str2.equals("mt_apk_dex_xref")) {
                        c = 2;
                        break;
                    }
                    break;
                case -1857179271:
                    if (str2.equals("mt_apk_patch_bytes")) {
                        c = 3;
                        break;
                    }
                    break;
                case -1763539933:
                    if (str2.equals("mt_file_transfer_cancel")) {
                        c = 4;
                        break;
                    }
                    break;
                case -1647468000:
                    if (str2.equals("mt_apk_resource_edit")) {
                        c = 5;
                        break;
                    }
                    break;
                case -1647254348:
                    if (str2.equals("mt_apk_resource_list")) {
                        c = 6;
                        break;
                    }
                    break;
                case -1647080020:
                    if (str2.equals("mt_apk_resource_read")) {
                        c = 7;
                        break;
                    }
                    break;
                case -1646888655:
                    if (str2.equals("mt_apk_resource_xref")) {
                        c = '\b';
                        break;
                    }
                    break;
                case -1490064415:
                    if (str2.equals("mt_apk_append_bytes")) {
                        c = '\t';
                        break;
                    }
                    break;
                case -1458504493:
                    if (str2.equals("mt_apk_native_disassemble")) {
                        c = '\n';
                        break;
                    }
                    break;
                case -1346956598:
                    if (str2.equals("mt_apk_list_entries")) {
                        c = 11;
                        break;
                    }
                    break;
                case -1286882008:
                    if (str2.equals("mt_device_get_info")) {
                        c = '\f';
                        break;
                    }
                    break;
                case -1274719382:
                    if (str2.equals("mt_apk_read_signature")) {
                        c = '\r';
                        break;
                    }
                    break;
                case -1274201585:
                    if (str2.equals("mt_crypto_aes_encrypt")) {
                        c = 14;
                        break;
                    }
                    break;
                case -1269838781:
                    if (str2.equals("mt_apk_create_bytes")) {
                        c = 15;
                        break;
                    }
                    break;
                case -1233394267:
                    if (str2.equals("mt_apk_replace_bytes")) {
                        c = 16;
                        break;
                    }
                    break;
                case -1193005555:
                    if (str2.equals("mt_crypto_hmac")) {
                        c = 17;
                        break;
                    }
                    break;
                case -1174937436:
                    if (str2.equals("mt_file_delete_directory")) {
                        c = 18;
                        break;
                    }
                    break;
                case -1132361204:
                    if (str2.equals("mt_apk_native_list_items")) {
                        c = 19;
                        break;
                    }
                    break;
                case -1070178551:
                    if (str2.equals("mt_file_patch_bytes")) {
                        c = 20;
                        break;
                    }
                    break;
                case -992889017:
                    if (str2.equals("mt_apk_edit_text")) {
                        c = 21;
                        break;
                    }
                    break;
                case -982194168:
                    if (str2.equals("mt_apk_native_xref")) {
                        c = 22;
                        break;
                    }
                    break;
                case -907410957:
                    if (str2.equals("mt_apk_build")) {
                        c = 23;
                        break;
                    }
                    break;
                case -894221867:
                    if (str2.equals("mt_apk_native_patch_string")) {
                        c = 24;
                        break;
                    }
                    break;
                case -862597646:
                    if (str2.equals("mt_codec_convert")) {
                        c = 25;
                        break;
                    }
                    break;
                case -839946443:
                    if (str2.equals("mt_file_replace_bytes")) {
                        c = 26;
                        break;
                    }
                    break;
                case -730820207:
                    if (str2.equals("mt_apk_edit_bytes")) {
                        c = 27;
                        break;
                    }
                    break;
                case -705433087:
                    if (str2.equals("mt_file_edit_bytes")) {
                        c = 28;
                        break;
                    }
                    break;
                case -467411567:
                    if (str2.equals("mt_apk_dex_read_pseudocode")) {
                        c = 29;
                        break;
                    }
                    break;
                case -462719868:
                    if (str2.equals("mt_apk_native_map_address")) {
                        c = 30;
                        break;
                    }
                    break;
                case -324644105:
                    if (str2.equals("mt_apk_append_text")) {
                        c = 31;
                        break;
                    }
                    break;
                case -308599703:
                    if (str2.equals("mt_apk_native_patch_instructions")) {
                        c = ' ';
                        break;
                    }
                    break;
                case -299333417:
                    if (str2.equals("mt_file_edit_text")) {
                        c = '!';
                        break;
                    }
                    break;
                case -283853312:
                    if (str2.equals("mt_zip_read_text")) {
                        c = '\"';
                        break;
                    }
                    break;
                case -240311493:
                    if (str2.equals("mt_apk_read_text")) {
                        c = '#';
                        break;
                    }
                    break;
                case -225549832:
                    if (str2.equals("mt_zip_read_bytes")) {
                        c = '$';
                        break;
                    }
                    break;
                case -224001040:
                    if (str2.equals("mt_apk_workspace_delete")) {
                        c = '%';
                        break;
                    }
                    break;
                case -22322168:
                    if (str2.equals("mt_apk_dex_list_classes")) {
                        c = '&';
                        break;
                    }
                    break;
                case 159903338:
                    if (str2.equals("mt_crypto_digest")) {
                        c = '\'';
                        break;
                    }
                    break;
                case 236872799:
                    if (str2.equals("mt_file_search_bytes")) {
                        c = '(';
                        break;
                    }
                    break;
                case 250516771:
                    if (str2.equals("mt_file_replace_text")) {
                        c = ')';
                        break;
                    }
                    break;
                case 317338069:
                    if (str2.equals("mt_apk_dex_read_class_outline")) {
                        c = '*';
                        break;
                    }
                    break;
                case 341208724:
                    if (str2.equals("mt_zip_list")) {
                        c = '+';
                        break;
                    }
                    break;
                case 341443208:
                    if (str2.equals("mt_zip_test")) {
                        c = ',';
                        break;
                    }
                    break;
                case 362854631:
                    if (str2.equals("mt_crypto_generate_random")) {
                        c = '-';
                        break;
                    }
                    break;
                case 386458560:
                    if (str2.equals("mt_file_copy")) {
                        c = '.';
                        break;
                    }
                    break;
                case 386721001:
                    if (str2.equals("mt_file_list")) {
                        c = '/';
                        break;
                    }
                    break;
                case 386756636:
                    if (str2.equals("mt_file_move")) {
                        c = '0';
                        break;
                    }
                    break;
                case 386939551:
                    if (str2.equals("mt_file_stat")) {
                        c = '1';
                        break;
                    }
                    break;
                case 408889875:
                    if (str2.equals("mt_apk_list_available_apks")) {
                        c = '2';
                        break;
                    }
                    break;
                case 453244107:
                    if (str2.equals("mt_file_read_text")) {
                        c = '3';
                        break;
                    }
                    break;
                case 462356615:
                    if (str2.equals("mt_file_append_text")) {
                        c = '4';
                        break;
                    }
                    break;
                case 475473129:
                    if (str2.equals("mt_apk_session_diff")) {
                        c = '5';
                        break;
                    }
                    break;
                case 505070749:
                    if (str2.equals("mt_apk_list_installed_apps")) {
                        c = '6';
                        break;
                    }
                    break;
                case 536886279:
                    if (str2.equals("mt_apk_native_inspect")) {
                        c = '7';
                        break;
                    }
                    break;
                case 714809027:
                    if (str2.equals("mt_apk_copy_entry")) {
                        c = '8';
                        break;
                    }
                    break;
                case 769908445:
                    if (str2.equals("mt_file_truncate_bytes")) {
                        c = '9';
                        break;
                    }
                    break;
                case 778136011:
                    if (str2.equals("mt_apk_resource_add")) {
                        c = ':';
                        break;
                    }
                    break;
                case 978779171:
                    if (str2.equals("mt_apk_workspace_list")) {
                        c = ';';
                        break;
                    }
                    break;
                case 978874831:
                    if (str2.equals("mt_apk_workspace_open")) {
                        c = '<';
                        break;
                    }
                    break;
                case 1011302619:
                    if (str2.equals("mt_file_transfer_create_upload")) {
                        c = com.alipay.sdk.m.p.a.h;
                        break;
                    }
                    break;
                case 1022272809:
                    if (str2.equals("mt_apk_search_text")) {
                        c = '>';
                        break;
                    }
                    break;
                case 1063038178:
                    if (str2.equals("mt_file_transfer_create_download")) {
                        c = '?';
                        break;
                    }
                    break;
                case 1067933269:
                    if (str2.equals("mt_apk_create_text")) {
                        c = '@';
                        break;
                    }
                    break;
                case 1124246557:
                    if (str2.equals("mt_apk_read_bytes")) {
                        c = 'A';
                        break;
                    }
                    break;
                case 1149633677:
                    if (str2.equals("mt_file_read_bytes")) {
                        c = 'B';
                        break;
                    }
                    break;
                case 1223284484:
                    if (str2.equals("mt_apk_resource_read_xml")) {
                        c = 'C';
                        break;
                    }
                    break;
                case 1234286962:
                    if (str2.equals("mt_zip_create")) {
                        c = 'D';
                        break;
                    }
                    break;
                case 1314084816:
                    if (str2.equals("mt_apk_native_analyze_control_flow")) {
                        c = 'E';
                        break;
                    }
                    break;
                case 1432121425:
                    if (str2.equals("mt_file_append_bytes")) {
                        c = 'F';
                        break;
                    }
                    break;
                case 1457927789:
                    if (str2.equals("mt_apk_truncate_bytes")) {
                        c = 'G';
                        break;
                    }
                    break;
                case 1495254575:
                    if (str2.equals("mt_apk_stat")) {
                        c = 'H';
                        break;
                    }
                    break;
                case 1569313483:
                    if (str2.equals("mt_zip_extract")) {
                        c = 'I';
                        break;
                    }
                    break;
                case 1583059936:
                    if (str2.equals("mt_apk_install")) {
                        c = 'J';
                        break;
                    }
                    break;
                case 1598557249:
                    if (str2.equals("mt_apk_resource_delete")) {
                        c = 'K';
                        break;
                    }
                    break;
                case 1609654255:
                    if (str2.equals("mt_apk_search_bytes")) {
                        c = 'L';
                        break;
                    }
                    break;
                case 1616901197:
                    if (str2.equals("mt_apk_search_structured")) {
                        c = 'M';
                        break;
                    }
                    break;
                case 1623298227:
                    if (str2.equals("mt_apk_replace_text")) {
                        c = 'N';
                        break;
                    }
                    break;
                case 1642795232:
                    if (str2.equals("mt_apk_session_create")) {
                        c = 'O';
                        break;
                    }
                    break;
                case 1652347059:
                    if (str2.equals("mt_file_create_bytes")) {
                        c = 'P';
                        break;
                    }
                    break;
                case 1747734847:
                    if (str2.equals("mt_zip_update")) {
                        c = 'Q';
                        break;
                    }
                    break;
                case 1809273529:
                    if (str2.equals("mt_file_search_text")) {
                        c = 'R';
                        break;
                    }
                    break;
                case 1853810852:
                    if (str2.equals("mt_apk_session_check")) {
                        c = 'S';
                        break;
                    }
                    break;
                case 1854933989:
                    if (str2.equals("mt_file_create_text")) {
                        c = 'T';
                        break;
                    }
                    break;
                case 1875599671:
                    if (str2.equals("mt_crypto_aes_decrypt")) {
                        c = 'U';
                        break;
                    }
                    break;
                case 1941193293:
                    if (str2.equals("mt_file_transfer_get")) {
                        c = 'V';
                        break;
                    }
                    break;
                case 1977596614:
                    if (str2.equals("mt_apk_delete")) {
                        c = 'W';
                        break;
                    }
                    break;
                case 2038747958:
                    if (str2.equals("mt_file_delete")) {
                        c = 'X';
                        break;
                    }
                    break;
            }
            switch (c) {
                case 0:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130779;
                    break;
                case 1:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13077e;
                    break;
                case 2:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130751;
                    break;
                case 3:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13075e;
                    break;
                case 4:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130787;
                    break;
                case 5:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130764;
                    break;
                case 6:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13073b;
                    break;
                case 7:
                case 'C':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130765;
                    break;
                case '\b':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130766;
                    break;
                case '\t':
                case 'F':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130776;
                    break;
                case '\n':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130757;
                    break;
                case 11:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130739;
                    break;
                case '\f':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130774;
                    break;
                case '\r':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130760;
                    break;
                case 14:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130770;
                    break;
                case 15:
                case 'P':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13076e;
                    break;
                case 16:
                case 26:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13078c;
                    break;
                case 17:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130773;
                    break;
                case 18:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13077c;
                    break;
                case 19:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130759;
                    break;
                case 20:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130781;
                    break;
                case 21:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130752;
                    break;
                case 22:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13075d;
                    break;
                case 23:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13074b;
                    break;
                case 24:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13075c;
                    break;
                case 25:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13076d;
                    break;
                case 27:
                case 28:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130775;
                    break;
                case 29:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130750;
                    break;
                case 30:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13075a;
                    break;
                case 31:
                case '4':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130777;
                    break;
                case ' ':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13075b;
                    break;
                case '!':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13077d;
                    break;
                case '\"':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130793;
                    break;
                case '#':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130761;
                    break;
                case '$':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130792;
                    break;
                case '%':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13076a;
                    break;
                case '&':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130738;
                    break;
                case '\'':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130771;
                    break;
                case '(':
                case com.tencent.mm.opensdk.modelmsg.WXMediaMessage.IMediaObject.TYPE_MUSIC_VIDEO /* 76 */:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13078d;
                    break;
                case ')':
                case 'N':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130784;
                    break;
                case '*':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13074f;
                    break;
                case '+':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130791;
                    break;
                case ',':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130794;
                    break;
                case com.tencent.mm.opensdk.modelmsg.WXMediaMessage.IMediaObject.TYPE_BUSINESS_CARD /* 45 */:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130772;
                    break;
                case '.':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130778;
                    break;
                case '/':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13077f;
                    break;
                case '0':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130780;
                    break;
                case '1':
                case 'H':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130786;
                    break;
                case '2':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130754;
                    break;
                case '3':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130783;
                    break;
                case '5':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13078e;
                    break;
                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish512Cipher.ROTATION_3_2 /* 54 */:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130755;
                    break;
                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_1_3 /* 55 */:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130758;
                    break;
                case '8':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13074c;
                    break;
                case '9':
                case 'G':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13078b;
                    break;
                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish256Cipher.ROTATION_6_0 /* 58 */:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130762;
                    break;
                case org.bouncycastle.crypto.engines.ThreefishEngine.Threefish1024Cipher.ROTATION_2_6 /* 59 */:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13076b;
                    break;
                case '<':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13076c;
                    break;
                case '=':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130789;
                    break;
                case '>':
                case 'R':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130785;
                    break;
                case '?':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130788;
                    break;
                case '@':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13074d;
                    break;
                case 'A':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13075f;
                    break;
                case 'B':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130782;
                    break;
                case 'D':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13078f;
                    break;
                case 'E':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130756;
                    break;
                case 'I':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130790;
                    break;
                case 'J':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130753;
                    break;
                case 'K':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130763;
                    break;
                case 'M':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130767;
                    break;
                case 'O':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130769;
                    break;
                case 'Q':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130795;
                    break;
                case com.google.android.material.slider.BaseSlider.DEFAULT_LABEL_ANIMATION_ENTER_DURATION /* 83 */:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f130768;
                    break;
                case 'T':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13077a;
                    break;
                case 'U':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13076f;
                    break;
                case org.bouncycastle.pqc.math.ntru.HRSS1373Polynomial.K /* 86 */:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13078a;
                    break;
                case com.google.android.material.textfield.TextInputLayout.DEFAULT_PLACEHOLDER_FADE_DURATION /* 87 */:
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13074e;
                    break;
                case 'X':
                    i3 = bin.mt.plus.R.string.MT_Protector_res_0x7f13077b;
                    break;
                default:
                    i3 = 0;
                    break;
            }
            string = i3 == 0 ? str2 : activityC15384.getString(i3);
        }
        this.f57108.setText(string);
        java.lang.String str3 = c9259.f31795;
        if (str3 == null) {
            str3 = "";
        }
        boolean isEmpty = str3.isEmpty();
        android.widget.TextView textView = this.f57107;
        if (!android.text.TextUtils.equals(textView.getText(), str3)) {
            textView.setText(str3);
            textView.requestLayout();
        }
        textView.setVisibility(!isEmpty ? 0 : 8);
        if (!isEmpty) {
            string = l.C13748.m21903(string, " · ", str3);
        }
        this.f57112 = string;
        android.widget.TextView textView2 = this.f57106;
        textView2.setText(str);
        textView2.setVisibility(str.isEmpty() ? 8 : 0);
        int[] iArr = l.C3893.f13487;
        int i5 = iArr[enumC4949.ordinal()];
        if (i5 == 1) {
            i = bin.mt.plus.R.color.MT_Protector_res_0x7f060322;
        } else if (i5 == 2) {
            i = bin.mt.plus.R.color.MT_Protector_res_0x7f060325;
        } else if (i5 == 3) {
            i = bin.mt.plus.R.color.MT_Protector_res_0x7f060323;
        } else if (i5 != 4) {
            throw new java.lang.IncompatibleClassChangeError();
        } else {
            i = bin.mt.plus.R.color.MT_Protector_res_0x7f060324;
        }
        int m32140 = l.C21999.m32140(activityC15384, i);
        boolean z = enumC4949 == l.EnumC4949.RUNNING;
        this.f57098.setVisibility(z ? 0 : 8);
        int i6 = z ? 8 : 0;
        android.widget.ImageView imageView = this.f57113;
        imageView.setVisibility(i6);
        int i7 = iArr[enumC4949.ordinal()];
        if (i7 == 1) {
            i2 = bin.mt.plus.R.drawable.MT_Protector_res_0x7f08014e;
        } else if (i7 == 2) {
            i2 = bin.mt.plus.R.drawable.MT_Protector_res_0x7f080150;
        } else if (i7 == 3) {
            i2 = 0;
        } else if (i7 != 4) {
            throw new java.lang.IncompatibleClassChangeError();
        } else {
            i2 = bin.mt.plus.R.drawable.MT_Protector_res_0x7f08014f;
        }
        imageView.setImageResource(i2);
        l.C12281.m20164(imageView, android.content.res.ColorStateList.valueOf(m32140));
        boolean z2 = c9259.f31787 == activityC15384.f52411;
        this.f57102.setVisibility(z2 ? 0 : 8);
        this.f57099.setText(str2);
        this.f57101.setText(activityC15384.getString(bin.mt.plus.R.string.MT_Protector_res_0x7f13071f, l.C12556.m20450(c9259.f31793)));
        int i8 = (!z2 || c9259.f31788.isEmpty()) ? 8 : 0;
        this.f57111.setVisibility(i8);
        l.C1738 c1738 = this.f57103;
        c1738.setVisibility(i8);
        l.C13948 c13948 = c9259.f31792;
        boolean z3 = i8 == 0;
        int i9 = this.f57105;
        c1738.m4023(c13948, i9, false, z3);
        l.EnumC4949 enumC49492 = l.EnumC4949.FAILED;
        if (enumC4949 != enumC49492) {
            m32140 = i9;
        }
        boolean m16176 = c9259.m16176();
        l.C1738 c17382 = this.f57104;
        if (m16176 || c9259.f31785.isEmpty()) {
            java.lang.String string2 = activityC15384.getString(c9259.m16176() ? enumC4949 == l.EnumC4949.WAITING ? bin.mt.plus.R.string.MT_Protector_res_0x7f1307b5 : bin.mt.plus.R.string.MT_Protector_res_0x7f130715 : enumC4949 == enumC49492 ? bin.mt.plus.R.string.MT_Protector_res_0x7f13066a : bin.mt.plus.R.string.MT_Protector_res_0x7f1306ec);
            l.C13948 c139482 = c17382.f5951;
            c17382.m4023((c139482 != null && c139482.f46710.isEmpty() && c17382.f5951.f46709.equals(string2)) ? c17382.f5951 : l.C13948.m22127(string2), m32140, false, z2);
        } else {
            c17382.m4023(c9259.f31798, m32140, str2.startsWith("mt_file_transfer_"), z2);
        }
        m25903(android.os.SystemClock.elapsedRealtime());
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m25903(long j) {
        long max;
        int i;
        java.lang.String str;
        l.C9259 c9259 = this.f57115;
        l.EnumC4949 enumC4949 = c9259.f31796;
        l.EnumC4949 enumC49492 = l.EnumC4949.WAITING;
        if (enumC4949 == enumC49492) {
            max = c9259.m16175(j);
        } else {
            max = java.lang.Math.max(0L, java.lang.Math.max(0L, (c9259.m16176() ? j : c9259.f31794) - c9259.f31797) - c9259.m16175(j));
        }
        l.EnumC4949 enumC49493 = this.f57115.f31796;
        l.ActivityC15384 activityC15384 = this.f57110;
        java.lang.String string = enumC49493 == enumC49492 ? activityC15384.getString(bin.mt.plus.R.string.MT_Protector_res_0x7f1307b3, l.ActivityC15384.m24065(activityC15384, max)) : l.ActivityC15384.m24065(activityC15384, max);
        android.widget.TextView textView = this.f57100;
        textView.setText(string);
        int i2 = l.C3893.f13487[this.f57115.f31796.ordinal()];
        if (i2 == 1) {
            i = bin.mt.plus.R.string.MT_Protector_res_0x7f13066a;
        } else if (i2 == 2) {
            i = bin.mt.plus.R.string.MT_Protector_res_0x7f1307b4;
        } else if (i2 == 3) {
            i = bin.mt.plus.R.string.MT_Protector_res_0x7f130714;
        } else if (i2 != 4) {
            throw new java.lang.IncompatibleClassChangeError();
        } else {
            i = bin.mt.plus.R.string.MT_Protector_res_0x7f130720;
        }
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        sb.append(this.f57112);
        sb.append(", ");
        sb.append(activityC15384.getString(i));
        if (this.f57115.f31790.isEmpty()) {
            str = "";
        } else {
            str = ", " + this.f57115.f31790;
        }
        sb.append(str);
        sb.append(", ");
        sb.append((java.lang.Object) textView.getText());
        this.f57114.setContentDescription(sb.toString());
        l.C9259 c92592 = this.f57115;
        if (c92592.f31787 == activityC15384.f52411) {
            long m16175 = c92592.m16175(j);
            l.C9259 c92593 = this.f57115;
            if (!c92593.m16176()) {
                j = c92593.f31794;
            }
            java.lang.String string2 = activityC15384.getString(bin.mt.plus.R.string.MT_Protector_res_0x7f130796, l.ActivityC15384.m24065(activityC15384, java.lang.Math.max(0L, j - c92593.f31797)));
            if (m16175 > 0) {
                string2 = activityC15384.getString(bin.mt.plus.R.string.MT_Protector_res_0x7f1307b3, l.ActivityC15384.m24065(activityC15384, m16175)) + " · " + string2;
            }
            this.f57109.setText(string2);
        }
    }
}
