package l;
/* compiled from: KIND */
/* renamed from: l.۫۫᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C12639 extends l.AbstractC18849 {

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C8731 f42768;

    @Override // l.AbstractC18849
    /* renamed from: ۗ */
    public final java.lang.String mo610() {
        return "mt_apk_create_text";
    }

    @Override // l.AbstractC18849
    /* renamed from: ܿ */
    public final java.lang.String mo613() {
        return "Create one missing dex_class, axml, or ordinary text zip_entry in an existing APK edit session. An existing target is a conflict even when contents match or its type differs; a target deleted in this session may be created again. Smali and XML must compile successfully before the change is saved. Use mt_apk_edit_text for existing text and mt_apk_resource_add for resource-table additions.";
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo614() {
        return l.C16085.m24756("readOnlyHint", "destructiveHint", false, false);
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩶ */
    public final java.lang.String mo618() {
        return "Create APK Text";
    }

    public C12639(l.C8731 c8731) {
        this.f42768 = c8731;
    }

    @Override // l.AbstractC18849
    /* renamed from: ۜ */
    public final void mo9707() {
        l.C24088.m34340();
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩻ */
    public final bin.mt.json.JSONObject mo619() {
        bin.mt.json.JSONObject jSONObject = l.C14647.m23061().getJSONObject("properties");
        jSONObject.remove("failedEditIndex");
        jSONObject.remove("conflictingEditIndex");
        jSONObject.remove("currentTargetVersion");
        return l.C23286.m33526("Result for mt_apk_create_text.", l.C14647.m23069(true), l.C23286.m33518(l.C23286.m33523(jSONObject, "Text creation diagnostics.")), l.C14647.m23064());
    }

    @Override // l.AbstractC18849
    /* renamed from: ۛ */
    public final bin.mt.json.JSONObject mo611() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id returned by mt_apk_workspace_open.")).add("editSessionId", l.C23286.m33517("string", "Non-empty existing edit session id returned by mt_apk_session_create.")).add("locator", l.C23286.m33517("string", "Missing target: dex_class:Lcom/example/Foo;, axml:res/layout/new.xml, or zip_entry:assets/new.txt. Individual methods, fields, and resources.arsc are unsupported.")).add("encoding", l.C23286.m33517("string", "Explicit encoding for ordinary text; use utf-8 for Smali and AXML.")), "string", "Complete target text. Smali must contain exactly one .class matching the locator; AXML requires complete XML source. Ordinary ZIP text may be empty; it preserves the supplied newlines and uses the explicit encoding, including when recreating a deleted entry. Encoded ZIP text is limited to 10485760 bytes (10 MiB).", "writeText", "Arguments for mt_apk_create_text.");
    }

    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    public final bin.mt.json.JSONObject mo615(l.C12385 c12385) {
        bin.mt.json.JSONObject m23057 = l.C14647.m23057(c12385);
        m23057.remove("failedEditIndex");
        m23057.remove("conflictingEditIndex");
        m23057.remove("currentTargetVersion");
        return l.C2329.m5279(c12385, m23057, l.C14647.m23060(c12385));
    }

    /* JADX WARN: Removed duplicated region for block: B:5:0x002c  */
    /* JADX WARN: Type inference failed for: r13v3, types: [java.lang.Object, l.ܶۧ᩻] */
    @Override // l.AbstractC18849
    /* renamed from: ᩳ */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public final l.C1611 mo616(bin.mt.json.JSONObject r13) {
        /*
            r12 = this;
            l.C24088.m34340()
            l.֫ۘ᩻ r0 = new l.֫ۘ᩻
            java.lang.String[] r1 = l.C11603.f39895
            java.lang.String r1 = "workspaceId"
            java.lang.String r2 = "editSessionId"
            java.lang.String r3 = "locator"
            java.lang.String r4 = "encoding"
            java.lang.String r5 = "writeText"
            java.lang.String[] r6 = new java.lang.String[]{r1, r2, r3, r4, r5}
            java.util.List r6 = java.util.Arrays.asList(r6)
            java.util.LinkedHashSet r7 = new java.util.LinkedHashSet
            r7.<init>()
            java.util.List r8 = r13.names()
            java.util.Iterator r8 = r8.iterator()
        L26:
            boolean r9 = r8.hasNext()
            if (r9 == 0) goto L52
            java.lang.Object r9 = r8.next()
            java.lang.String r9 = (java.lang.String) r9
            boolean r10 = r6.contains(r9)
            if (r10 == 0) goto L3f
            boolean r10 = r7.add(r9)
            if (r10 == 0) goto L3f
            goto L26
        L3f:
            bin.mt.json.JSONValue r13 = r13.get(r9)
            bin.mt.json.JSONArray r0 = bin.mt.json.JSON.array()
            bin.mt.json.JSONObject r1 = bin.mt.json.JSON.object()
            java.lang.String r2 = "Invalid create_text argument"
            l.۫ۘ᩻ r13 = l.C12385.m20279(r2, r9, r13, r0, r1)
            throw r13
        L52:
            java.lang.String r6 = l.C11603.m19286(r13, r1)
            java.lang.String r7 = l.C11603.m19286(r13, r2)
            java.lang.String r1 = l.C11603.m19285(r13)
            l.᩹ܰ᩻ r1 = l.C11603.m19290(r1)
            java.lang.String r2 = "smali_method"
            java.lang.String r8 = r1.f77481
            boolean r2 = r2.equals(r8)
            java.lang.String r11 = "zip_entry"
            if (r2 != 0) goto Lc9
            l.ᩳ᩺᩻ r2 = new l.ᩳ᩺᩻
            java.lang.String r3 = r1.f77481
            java.lang.String r9 = r1.f77482
            java.lang.String r10 = l.C11603.m19369(r13, r5)
            r5 = r2
            r8 = r3
            r5.<init>(r6, r7, r8, r9, r10)
            java.lang.String r1 = l.C11603.m19286(r13, r4)
            r2.f63372 = r1
            boolean r1 = r3.equals(r11)
            if (r1 != 0) goto Lab
            java.lang.String r1 = r2.f63372
            java.lang.String r3 = "utf-8"
            boolean r1 = r1.equals(r3)
            if (r1 == 0) goto L94
            goto Lab
        L94:
            bin.mt.json.JSONValue r13 = r13.get(r4)
            java.lang.String[] r0 = new java.lang.String[]{r3}
            bin.mt.json.JSONArray r0 = bin.mt.json.JSON.array(r0)
            bin.mt.json.JSONObject r1 = bin.mt.json.JSON.object()
            java.lang.String r2 = "Virtual text uses utf-8"
            l.۫ۘ᩻ r13 = l.C12385.m20279(r2, r4, r13, r0, r1)
            throw r13
        Lab:
            l.ܶۧ᩻ r13 = new l.ܶۧ᩻
            r13.<init>()
            l.ۡ֫᩻ r1 = r12.f42768
            r1.getClass()
            l.ܳ֫᩻ r3 = new l.ܳ֫᩻
            r3.<init>()
            java.lang.Object r13 = r1.m15553(r3)
            l.ᩳۚ᩻ r13 = (l.C18172) r13
            r1 = 1
            bin.mt.json.JSONObject r13 = l.C14647.m23068(r13, r1)
            r0.<init>(r13)
            return r0
        Lc9:
            bin.mt.json.JSONValue r13 = r13.get(r3)
            java.lang.String r0 = "dex_class"
            java.lang.String r1 = "axml"
            java.lang.String[] r0 = new java.lang.String[]{r0, r1, r11}
            bin.mt.json.JSONArray r0 = bin.mt.json.JSON.array(r0)
            bin.mt.json.JSONObject r1 = bin.mt.json.JSON.object()
            java.lang.String r2 = "Unsupported creation locator"
            l.۫ۘ᩻ r13 = l.C12385.m20279(r2, r3, r13, r0, r1)
            throw r13
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C12639.mo616(bin.mt.json.JSONObject):l.֫ۘ᩻");
    }
}
