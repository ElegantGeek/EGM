package l;
/* compiled from: 6434 */
/* renamed from: l.ۘۤ֡  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C3937 {
    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static boolean m8472(int i) {
        return i < 8192 ? i == 169 || i == 174 : i == 8252 || i == 8265 || i == 8482 || i == 8505 || (i >= 8596 && i <= 8601) || i == 8617 || i == 8618 || i == 8986 || i == 8987 || i == 9000 || i == 9096 || i == 9167 || ((i >= 9193 && i <= 9203) || ((i >= 9208 && i <= 9210) || i == 9410 || i == 9642 || i == 9643 || i == 9654 || i == 9664 || ((i >= 9723 && i <= 9726) || ((i >= 9728 && i <= 9733) || ((i >= 9735 && i <= 9746) || ((i >= 9748 && i <= 9861) || ((i >= 9872 && i <= 9989) || ((i >= 9992 && i <= 10002) || i == 10004 || i == 10006 || i == 10013 || i == 10017 || i == 10024 || i == 10035 || i == 10036 || i == 10052 || i == 10055 || i == 10060 || i == 10062 || ((i >= 10067 && i <= 10069) || i == 10071 || ((i >= 10083 && i <= 10087) || ((i >= 10133 && i <= 10135) || i == 10145 || i == 10160 || i == 10175 || i == 10548 || i == 10549 || ((i >= 11013 && i <= 11015) || i == 11035 || i == 11036 || i == 11088 || i == 11093 || i == 12336 || i == 12349 || i == 12951 || i == 12953 || ((i >= 126976 && i <= 127231) || ((i >= 127245 && i <= 127247) || i == 127279 || ((i >= 127340 && i <= 127345) || i == 127358 || i == 127359 || i == 127374 || ((i >= 127377 && i <= 127386) || ((i >= 127405 && i <= 127461) || ((i >= 127489 && i <= 127503) || i == 127514 || i == 127535 || ((i >= 127538 && i <= 127546) || ((i >= 127548 && i <= 127551) || ((i >= 127561 && i <= 127994) || ((i >= 128000 && i <= 128317) || ((i >= 128326 && i <= 128591) || ((i >= 128640 && i <= 128767) || ((i >= 128884 && i <= 128895) || ((i >= 128981 && i <= 129023) || ((i >= 129036 && i <= 129039) || ((i >= 129096 && i <= 129103) || ((i >= 129114 && i <= 129119) || ((i >= 129160 && i <= 129167) || ((i >= 129198 && i <= 129279) || ((i >= 129292 && i <= 129338) || ((i >= 129340 && i <= 129349) || ((i >= 129351 && i <= 129791) || (i >= 130048 && i <= 131069)))))))))))))))))))))))))))))))))));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.AbstractC11165 m8477(l.AbstractC11165 abstractC11165, java.lang.String str) {
        l.AbstractC11165 abstractC111652;
        java.lang.String substring;
        java.lang.String str2;
        if (str == null || str.isEmpty()) {
            throw new java.lang.IllegalArgumentException("Relative path can not be empty.");
        }
        if (str.startsWith("/") || str.endsWith("/")) {
            throw new java.lang.IllegalArgumentException("Relative path can not start or end with '/': ".concat(str));
        }
        int lastIndexOf = str.lastIndexOf(47);
        int i = -1;
        if (lastIndexOf != -1) {
            java.lang.String substring2 = str.substring(0, lastIndexOf);
            if (substring2 != null && !substring2.isEmpty()) {
                if (substring2.startsWith("/") || substring2.endsWith("/")) {
                    throw new java.lang.IllegalArgumentException("Relative path can not start or end with '/': ".concat(substring2));
                }
                if (abstractC11165.mo6729()) {
                    int indexOf = substring2.indexOf(47);
                    int i2 = -1;
                    while (indexOf != -1) {
                        l.AbstractC11165 m8476 = m8476(substring2.substring(i2 + 1, indexOf), abstractC11165.mo6740(true));
                        if (m8476 == null) {
                            break;
                        }
                        i2 = indexOf;
                        indexOf = substring2.indexOf(47, indexOf + 1);
                        abstractC11165 = m8476;
                    }
                    java.lang.String substring3 = substring2.substring(i2 + 1);
                    int indexOf2 = substring3.indexOf(47);
                    if (indexOf2 == -1) {
                        l.AbstractC11165 m84762 = m8476(substring3, abstractC11165.mo6740(true));
                        if (m84762 == null) {
                            m84762 = abstractC11165.m18804(substring3);
                            while (m84762.mo6729()) {
                                java.lang.StringBuilder m16106 = l.C9223.m16106(substring3, "-");
                                indexOf2++;
                                m16106.append(indexOf2);
                                m84762 = abstractC11165.m18804(m16106.toString());
                            }
                        }
                        abstractC11165 = m84762;
                    } else {
                        java.lang.String substring4 = substring3.substring(0, indexOf2);
                        java.lang.String substring5 = substring3.substring(indexOf2 + 1);
                        l.AbstractC11165 m84763 = m8476(substring4, abstractC11165.mo6740(true));
                        if (m84763 == null) {
                            m84763 = abstractC11165.m18804(substring4);
                            int i3 = -1;
                            while (m84763.mo6729()) {
                                java.lang.StringBuilder m161062 = l.C9223.m16106(substring4, "-");
                                i3++;
                                m161062.append(i3);
                                m84763 = abstractC11165.m18804(m161062.toString());
                            }
                        }
                        abstractC11165 = m84763.m18804(substring5);
                    }
                } else {
                    abstractC11165 = abstractC11165.m18804(substring2);
                }
            }
            str = str.substring(lastIndexOf + 1);
        }
        java.util.Iterator it = abstractC11165.mo6740(true).iterator();
        while (true) {
            if (!it.hasNext()) {
                abstractC111652 = null;
                break;
            }
            abstractC111652 = (l.AbstractC11165) it.next();
            if (abstractC111652.mo6738()) {
                java.lang.String name = abstractC111652.getName();
                if (!name.equals(str)) {
                    int lastIndexOf2 = name.lastIndexOf(46);
                    if (lastIndexOf2 > 0) {
                        int lastIndexOf3 = name.lastIndexOf(46, lastIndexOf2 - 1);
                        if (lastIndexOf3 == -1) {
                            if (m8482(lastIndexOf2 + 1, name.length(), name) && name.substring(0, lastIndexOf2).equals(str)) {
                                break;
                            }
                        } else if (m8482(lastIndexOf3 + 1, lastIndexOf2, name)) {
                            if ((name.substring(0, lastIndexOf3) + name.substring(lastIndexOf2)).equals(str)) {
                                break;
                            }
                        } else {
                            continue;
                        }
                    } else {
                        continue;
                    }
                } else {
                    break;
                }
            }
        }
        if (abstractC111652 == null) {
            l.AbstractC11165 m18804 = abstractC11165.m18804(str);
            int lastIndexOf4 = str.lastIndexOf(46);
            if (lastIndexOf4 == -1) {
                str2 = str.concat(".");
                substring = "";
            } else {
                java.lang.String substring6 = str.substring(0, lastIndexOf4 + 1);
                substring = str.substring(lastIndexOf4);
                str2 = substring6;
            }
            while (m18804.mo6729()) {
                java.lang.StringBuilder m11202 = l.C5718.m11202(str2);
                i++;
                m11202.append(i);
                m11202.append(substring);
                m18804 = abstractC11165.m18804(m11202.toString());
            }
            return m18804;
        }
        return abstractC111652;
    }

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8485() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, l.C23286.m33517("string", "mt_apk_workspace_open.path value. Use mt://current-apk for the current APK, data.items[i].path (mt://workspace/<workspaceId>) returned by mt_apk_workspace_list with temporary=false to reopen an existing non-temporary workspace, data.items[i].path returned by mt_apk_list_available_apks, an allowed absolute APK path, or a path already present in nextActions[].arguments. File URIs and other URI schemes are not accepted.")), org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Set true for one-time generated, candidate, comparison, or diagnostic APK workspaces that may be inspected, edited, built, then deleted as a whole. Set false when the same workspace may need to be reused, reopened, kept long-term, or revisited later.", "temporary", "Arguments for mt_apk_workspace_open.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m8480(java.lang.String str, boolean z) {
        if (!z) {
            throw new java.lang.IllegalArgumentException(str);
        }
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8469() {
        return m8475(m8474().add("prefix", l.C23286.m33517("string", "ZIP entry path prefix such as res/layout/. Pass an empty string for all entries.")), "mt_apk_list_entries");
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8471() {
        return m8475(m8474().add("prefix", l.C23286.m33517("string", "DEX descriptor or Java class/package prefix such as Lcom/example/ or com.example. Pass an empty string for all classes.")), "mt_apk_dex_list_classes");
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8473() {
        return m8475(m8474().add("view", l.C23286.m33529("resource_table returns one row per resource ID, with a locator and value preview. resource_table_variants returns one row per package, type and configuration, including empty configurations; these rows have no resource locator.", "resource_table", "resource_table_variants")).add("typeName", l.C23286.m33517("string", "Exact case-sensitive resource type name, such as string or drawable. Pass * for all types.")).add("variant", l.C23286.m33517("string", "Pass * for all configurations, default for no qualifiers, or an exact variant such as -zh-rCN or -land. You can copy a returned variant. No fallback matching; a concrete variant includes only resources or configurations that match it.")), "mt_apk_resource_list");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8474() {
        return bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id returned by mt_apk_workspace_open.")).add("editSessionId", l.C23286.m33517("string", "Non-empty edit session id for edited content; pass an empty string for the base APK."));
    }

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8484() {
        new l.C18426(null);
        return l.C10085.m17226(true);
    }

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8466() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id.")).add("editSessionId", l.C23286.m33517("string", "Edit session id to inspect; empty string reads the base workspace.")).add("targetVersion", l.C23286.m33517("string", "Empty starts a read; continuation copies the returned version.")).add("encoding", l.C23286.m33517("string", "See mt_apk_read_text.")).add("locator", l.C23286.m33517("string", "Text locator.")).add("limit", l.C23286.m33517("integer", "Line limit.")).add("maxChars", l.C23286.m33517("integer", "Maximum returned text characters.")).add("startLine", l.C23286.m33517("integer", "0-based first line within this read target; dex_method and dex_field use member-relative lines. Smali .line N directives are original Java source debug lines, not read_text positions. edit_text does not accept line coordinates.")), "integer", "0-based code point column within startLine.", "startColumn", "Arguments for mt_apk_read_text.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.AbstractC11165 m8476(java.lang.String str, java.util.List list) {
        int lastIndexOf;
        java.util.Iterator it = list.iterator();
        while (it.hasNext()) {
            l.AbstractC11165 abstractC11165 = (l.AbstractC11165) it.next();
            if (abstractC11165.mo6746()) {
                java.lang.String name = abstractC11165.getName();
                if (name.equals(str) || ((lastIndexOf = name.lastIndexOf(45)) != -1 && m8482(lastIndexOf + 1, name.length(), name) && name.substring(0, lastIndexOf).equals(str))) {
                    return abstractC11165;
                }
            }
        }
        return null;
    }

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8483() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id.")).add("editSessionId", l.C23286.m33517("string", "Edit session id to inspect; empty string reads the base workspace.")).add("targetVersion", l.C23286.m33517("string", "Empty starts a read; continuation copies the returned version.")).add("locator", l.C23286.m33517("string", "ZIP entry locator.")).add("byteOffset", l.C23286.m33517("integer", "Byte offset.")), "integer", "Maximum bytes.", "maxBytes", "Arguments for mt_apk_read_bytes.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8475(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        jSONObject.add("limit", l.C23286.m33517("integer", "Page size, 1..1000; recommended value is 200."));
        return l.C6935.m13102(l.C23286.m33523(jSONObject, "Arguments for " + str + "."));
    }

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8470() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id.")).add("editSessionId", l.C23286.m33517("string", "Edit session id to inspect; empty string reads the base workspace.")).add("reads", l.C4963.m10062("type", "array", "description", "Resource reads. Runtime accepts 1..200 items.").add("items", l.C8305.m15133(bin.mt.json.JSON.object().add("locator", l.C23286.m33517("string", "Resource locator string such as resource:0x7f010000. The resource: prefix is required; hex input is case-insensitive and output is lowercase.")), "string", "Exact public resource variant to read, such as default; not wildcard *.", "variant", "One resource value read."))).add("maxValueChars", l.C23286.m33517("integer", "Maximum chars per decoded value summary; suggested value is 4096.")).add("maxValueXmlChars", l.C23286.m33517("integer", "Maximum chars for complete valueXml; suggested value is 32768.")).add("maxItemsPerValue", l.C23286.m33517("integer", "Maximum item_list children per top-level value; suggested value is 50.")).add("resolveReferences", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Pass false normally. true resolves one reference level using the source variant, then default, then the first available variant; no recursive or device-configuration resolution.")).add("maxChars", l.C23624.m33953(32768, "resourceNamePolicy, variantSets and results")), "string", "Empty string starts; copy continue arguments.", "cursor", "Arguments for mt_apk_resource_read.");
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8468() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id.")).add("editSessionId", l.C23286.m33517("string", "Edit session id. Empty string reads the base APK; otherwise copy the id from the edited session.")).add("targetVersion", l.C23286.m33517("string", "Empty for an independent read; copy the returned version for related windows.")).add("locator", l.C23286.m33517("string", "ZIP entry locator for the native ELF.")).add("addressKind", l.C23286.m33529("Address kind: virtual or file_offset.", "virtual", "file_offset")).add("address", l.C23286.m33517("string", "Unsigned address string to pass as mt_apk_native_disassemble.address. Interpret it using this action's addressKind, and copy both values unchanged.")).add("instructionMode", l.C23286.m33529("Instruction mode: auto, arm, or thumb.", "auto", "arm", "thumb")).add("endVirtualAddressExclusive", l.C23286.m33517("string", "Exclusive ELF virtual end, or empty string for no explicit bound.")).add("stopAtSymbolBoundary", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether to stop at the containing best-effort sized ELF symbol boundary when available.")).add("maxBytes", l.C23286.m33517("integer", "Maximum bytes to read for this instruction window.")), "integer", "Maximum instructions to include in disassemblyText.", "maxInstructions", "Arguments for mt_apk_native_disassemble.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m8479(java.lang.Object obj, java.lang.String str) {
        if (obj == null) {
            throw new java.lang.NullPointerException(str);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m8482(int i, int i2, java.lang.String str) {
        if (i >= i2) {
            return false;
        }
        while (i < i2) {
            char charAt = str.charAt(i);
            if (charAt < '0' || charAt > '9') {
                return false;
            }
            i++;
        }
        return true;
    }

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m8467() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("workspaceId", l.C23286.m33517("string", "Workspace id.")).add("editSessionId", l.C23286.m33517("string", "Edit session id. Empty string reads the base APK; otherwise copy the id from the edited session.")).add("maxChars", l.C23624.m33953(32768, "data fields except locator")).add("cursor", l.C23286.m33517("string", "Empty starts a new graph; copy continue arguments unchanged except maxChars.")).add("targetVersion", l.C23286.m33517("string", "Empty starts an independent analysis; copy the preceding native result version.")).add("locator", l.C23286.m33517("string", "ZIP entry locator for the native ELF.")).add("addressKind", l.C23286.m33529("Address kind: virtual or file_offset.", "virtual", "file_offset")).add("address", l.C23286.m33517("string", "Unsigned address string for a function symbol or an address inside the function candidate.")).add("instructionMode", l.C23286.m33529("Instruction mode: auto, arm, or thumb.", "auto", "arm", "thumb")).add("outputMode", l.C23286.m33529("summary returns previews and whole-analysis counts with empty detail arrays; full pages all observed graph records. Analysis completeness is reported separately.", "full", org.bouncycastle.i18n.ErrorBundle.SUMMARY_ENTRY)).add("maxAnalysisBytes", l.C23286.m33517("integer", "Unique successfully decoded instruction-byte budget.")).add("maxBlocks", l.C23286.m33517("integer", "Candidate basic-block start budget.")), "integer", "Unique successfully decoded instruction budget.", "maxInstructions", "Arguments for mt_apk_native_analyze_control_flow.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m8478(int i) {
        if (i < 0) {
            throw new java.lang.IllegalArgumentException();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m8481(l.InterfaceC4220 interfaceC4220, l.AbstractC18520 abstractC18520) {
        int i = 0;
        l.AbstractC18520 abstractC185202 = abstractC18520;
        while (abstractC185202 != null) {
            l.AbstractC18520 abstractC185203 = abstractC185202.f62872;
            int mo2252 = abstractC185203 != null ? abstractC185203.mo2252() : 0;
            l.AbstractC18520 m28104 = abstractC185202.m28104();
            interfaceC4220.mo8955(abstractC185202, i);
            if (abstractC185203 != null && abstractC185202.f62872 == null) {
                if (mo2252 == abstractC185203.mo2252()) {
                    abstractC185202 = (l.AbstractC18520) abstractC185203.mo2262().get(abstractC185202.f62873);
                } else if (m28104 == null) {
                    i--;
                    abstractC185202 = abstractC185203;
                } else {
                    abstractC185202 = m28104;
                }
            }
            if (abstractC185202.mo2252() <= 0) {
                while (abstractC185202.m28104() == null && i > 0) {
                    interfaceC4220.mo8956(abstractC185202, i);
                    abstractC185202 = abstractC185202.f62872;
                    i--;
                }
                interfaceC4220.mo8956(abstractC185202, i);
                if (abstractC185202 == abstractC18520) {
                    return;
                }
                abstractC185202 = abstractC185202.m28104();
            } else {
                abstractC185202 = (l.AbstractC18520) abstractC185202.mo2262().get(0);
                i++;
            }
        }
    }
}
