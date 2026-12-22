package l;
/* compiled from: 1761 */
/* renamed from: l.ܺۤ᩻  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C16165 {
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m24856(l.C9069 c9069, java.lang.String str, long j, l.C14833 c14833, java.lang.String str2, int i, java.lang.String str3, java.lang.String str4, int i2, int i3, boolean z, java.util.List list, l.C10420 c10420, boolean z2, bin.mt.json.JSONValue jSONValue, bin.mt.json.JSONValue jSONValue2, bin.mt.json.JSONValue jSONValue3) {
        java.lang.String str5;
        bin.mt.json.JSONObject add;
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        java.lang.String str6 = c9069.f31216;
        int i4 = c9069.f31215;
        long j2 = c9069.f31208;
        bin.mt.json.JSONObject add2 = object.add("locator", str6).add("resolvedInstructionMode", str).add("effectiveAddress", m24859(j)).add("mapping", m24857(c14833));
        if (!c10420.f36386) {
            bin.mt.json.JSONObject add3 = bin.mt.json.JSON.object().add("requested", c10420.f36389).add("applied", false).add("endReached", false).add("name", "").add("demangledName", "");
            bin.mt.json.JSONValue jSONValue4 = bin.mt.json.JSON.NULL;
            add = add3.add("startVirtualAddress", jSONValue4).add("endVirtualAddressExclusive", jSONValue4).add("offset", jSONValue4).add("size", 0);
            str5 = "";
        } else {
            str5 = "";
            add = l.C16085.m24756("requested", "applied", true, true).add("endReached", c10420.f36383).add("name", c10420.f36382).add("demangledName", c10420.f36384).add("startVirtualAddress", m24859(c10420.f36387)).add("endVirtualAddressExclusive", m24859(c10420.f36385)).add("offset", m24859(c10420.f36381)).add("size", c10420.f36388);
        }
        int i5 = (j2 > 0L ? 1 : (j2 == 0L ? 0 : -1));
        bin.mt.json.JSONObject add4 = add2.add("symbolBoundary", add).add("rangeBoundary", bin.mt.json.JSON.object().add("endVirtualAddressExclusive", m24859(j2)).add("endReached", i5 >= 0 && j + ((long) i3) == j2).add("trailingByteCount", 0)).add("arch", str2).add("archBits", i).add("instructionSet", str3).add("instructionWidth", str4).add("bytesRead", i2).add("bytesConsumed", i3).add("incompleteInstructionAtEnd", z);
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        java.util.Iterator it = list.iterator();
        while (it.hasNext()) {
            l.C2519 c2519 = (l.C2519) it.next();
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(l.C17369.m26624(c2519.f8873));
            sb.append(": ");
            sb.append(c2519.f8871);
            sb.append(' ');
            sb.append(c2519.f8872);
        }
        bin.mt.json.JSONObject add5 = add4.add("disassemblyText", sb.toString()).add("hasMore", z2);
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        if (z2) {
            array.add(l.C14647.m23066("mt_apk_native_disassemble", "continue", "Read the next contiguous instruction window", bin.mt.json.JSON.object().add("workspaceId", c9069.f31210).add("editSessionId", c9069.f31213).add("locator", str6).add("addressKind", jSONValue).add("address", jSONValue2).add("instructionMode", jSONValue3).add("endVirtualAddressExclusive", i5 < 0 ? str5 : l.C17369.m26624(j2)).add("targetVersion", str5).add("stopAtSymbolBoundary", c9069.f31206).add("maxBytes", i5 < 0 ? i4 : (int) java.lang.Math.min(i4, (j2 - j) - i3)).add("maxInstructions", c9069.f31211)));
        }
        return l.C2329.m5276(add5, array);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code restructure failed: missing block: B:206:0x07e1, code lost:
        if (r2.equals(r13) == false) goto L150;
     */
    /* JADX WARN: Code restructure failed: missing block: B:50:0x019f, code lost:
        if (r1.f52639 > r10) goto L225;
     */
    /* JADX WARN: Code restructure failed: missing block: B:53:0x01a4, code lost:
        if (r1.f52640 > r11) goto L225;
     */
    /* JADX WARN: Code restructure failed: missing block: B:56:0x01a9, code lost:
        if (r1.f52638 > r12) goto L225;
     */
    /* JADX WARN: Code restructure failed: missing block: B:57:0x01ab, code lost:
        r40 = true;
     */
    /* JADX WARN: Removed duplicated region for block: B:213:0x07ef A[LOOP:5: B:190:0x0790->B:213:0x07ef, LOOP_END] */
    /* JADX WARN: Removed duplicated region for block: B:251:0x07f8 A[SYNTHETIC] */
    /* JADX WARN: Type inference failed for: r4v39, types: [java.lang.Object, java.util.function.ToLongFunction] */
    /* JADX WARN: Type inference failed for: r5v45, types: [java.lang.Object, java.util.function.ToLongFunction] */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static bin.mt.json.JSONObject m24854(l.C4759 r42, java.lang.String r43, long r44, l.C14833 r46, java.lang.String r47, int r48, java.lang.String r49, java.lang.String r50, l.C8011 r51) {
        /*
            Method dump skipped, instructions count: 2208
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C16165.m24854(l.ۙ۬᩻, java.lang.String, long, l.ܳܰ᩵, java.lang.String, int, java.lang.String, java.lang.String, l.۠֫᩵):bin.mt.json.JSONObject");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m24862(l.C12385 c12385, boolean z, boolean z2) {
        bin.mt.json.JSONValue jSONValue;
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        boolean z3 = false;
        boolean z4 = z && jSONObject.get("requiredMaxChars") != null;
        if (z2 && l.C21681.m31626(c12385)) {
            z3 = true;
        }
        if (!z4 && !z3) {
            return bin.mt.json.JSON.NULL;
        }
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        if (z) {
            object.add("budget", z4 ? bin.mt.json.JSON.object().add("reason", jSONObject.getString("reason")).add("requiredMaxChars", jSONObject.get("requiredMaxChars")) : bin.mt.json.JSON.NULL);
        }
        if (z2) {
            if (z3) {
                jSONValue = bin.mt.json.JSON.object().add("reason", jSONObject.getString("reason")).add("message", jSONObject.getString("addressModeHint"));
            } else {
                jSONValue = bin.mt.json.JSON.NULL;
            }
            object.add("instructionMode", jSONValue);
        }
        return object;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static void m24844(l.C14833 c14833) {
        boolean z = c14833.f50883;
        boolean z2 = c14833.f50879;
        boolean z3 = c14833.f50878;
        if (!z) {
            if (z3 || z2) {
                throw m24864();
            }
        } else if (z2 && !z3) {
            throw m24864();
        } else {
            if (c14833.f50881 >= 0 && c14833.f50887 >= 0) {
                long j = c14833.f50888;
                if (j >= 0) {
                    long j2 = c14833.f50877;
                    if (j2 >= 0 && j <= j2) {
                        return;
                    }
                }
            }
            throw m24843();
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static void m24848(l.C14833 c14833) {
        l.C16269 c16269 = c14833.f50885;
        boolean z = c16269.f55434;
        long j = c16269.f55431;
        long j2 = c16269.f55432;
        long j3 = c16269.f55437;
        java.lang.String str = c16269.f55436;
        java.lang.String str2 = c16269.f55435;
        java.lang.String str3 = c16269.f55433;
        if (!z) {
            if (!str2.isEmpty() || !str.isEmpty() || !str3.isEmpty() || j3 != 0 || c16269.f55438 != 0 || j2 != 0 || j != 0) {
                throw m24864();
            }
        } else if (!c14833.f50883 || str2.isEmpty() || str3.isEmpty() || (!(str3.isEmpty() || "auto".equals(str3) || "arm".equals(str3) || "thumb".equals(str3) || "unknown".equals(str3)) || j3 < 0 || j2 < 0 || j <= 0 || j2 >= j || j3 > l.C2679.FOREVER_NS - j || j3 + j2 != c14833.f50881 || str.length() > 4096)) {
            throw m24864();
        }
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m24843() {
        return l.C12385.m20275("NATIVE_INVALID_ELF_MAPPING", "ELF address mapping is invalid.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m24864() {
        return l.C12385.m20275("NATIVE_ANALYZER_INVALID_RESULT", "Native ELF analysis returned an inconsistent result.");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m24860(bin.mt.json.JSONObject jSONObject) {
        java.util.Iterator it = jSONObject.iterator();
        while (it.hasNext()) {
            if (!((bin.mt.json.JSONObject.Member) it.next()).getValue().isNull()) {
                return jSONObject;
            }
        }
        return bin.mt.json.JSON.NULL;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONArray m24853(bin.mt.json.JSONArray jSONArray) {
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        java.util.Iterator it = jSONArray.iterator();
        while (it.hasNext()) {
            bin.mt.json.JSONObject asObject = ((bin.mt.json.JSONValue) it.next()).asObject();
            if ("mt_apk_workspace_open".equals(asObject.getString("tool", null))) {
                array.add(new bin.mt.json.JSONObject(asObject));
            }
        }
        return array;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m24842(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        return (jSONValue == null || !jSONValue.isString()) ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(jSONValue.asString());
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m24861(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        return (jSONValue == null || !jSONValue.isNumber()) ? bin.mt.json.JSON.NULL : jSONValue;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m24847(bin.mt.json.JSONObject jSONObject, java.lang.String str) {
        bin.mt.json.JSONValue jSONValue = jSONObject.get(str);
        return (jSONValue == null || !jSONValue.isString()) ? "" : jSONValue.asString();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m24855(l.InterfaceC5496 interfaceC5496) {
        if (interfaceC5496 instanceof l.C21299) {
            return bin.mt.json.JSON.object().add("name", ((l.C21299) interfaceC5496).f73097);
        }
        if (interfaceC5496 instanceof l.C1187) {
            l.C1187 c1187 = (l.C1187) interfaceC5496;
            return bin.mt.json.JSON.object().add("name", c1187.f4422).add("type", c1187.f4424).add("arch", c1187.f4423).add("virtualAddress", m24859(c1187.f4420)).add("fileOffset", m24859(c1187.f4417)).add("size", c1187.f4425).add("virtualSize", c1187.f4416).add("permissions", c1187.f4418).add("flags", c1187.f4419).add(com.alipay.sdk.m.t.e.m, c1187.f4421).add("segment", c1187.f4426);
        } else if (interfaceC5496 instanceof l.C1905) {
            l.C1905 c1905 = (l.C1905) interfaceC5496;
            return bin.mt.json.JSON.object().add("name", c1905.f6504).add("demangledName", c1905.f6498).add("library", c1905.f6496).add("bind", c1905.f6501).add("type", c1905.f6502).add("className", c1905.f6499).add("descriptor", c1905.f6500).add("ordinal", c1905.f6503).add("inSectionHeader", c1905.f6497).add("imported", true);
        } else if (interfaceC5496 instanceof l.C17346) {
            l.C17346 c17346 = (l.C17346) interfaceC5496;
            return bin.mt.json.JSON.object().add("name", c17346.f59146).add("demangledName", c17346.f59142).add("className", c17346.f59139).add("library", c17346.f59137).add("bind", c17346.f59143).add("type", c17346.f59140).add("imported", c17346.f59138).add("virtualAddress", m24859(c17346.f59136)).add("fileOffset", m24859(c17346.f59145)).add("size", c17346.f59144).add("symbolBits", c17346.f59141);
        } else if (interfaceC5496 instanceof l.C23453) {
            l.C23453 c23453 = (l.C23453) interfaceC5496;
            return bin.mt.json.JSON.object().add("arrayName", c23453.f80808).add("arrayIndex", c23453.f80810).add("slotVirtualAddress", m24859(c23453.f80806)).add("slotFileOffset", m24859(c23453.f80809)).add("targetVirtualAddress", m24859(c23453.f80811)).add("targetFileOffset", m24859(c23453.f80812)).add("targetInstructionMode", c23453.f80805).add("pointerSize", c23453.f80807);
        } else if (interfaceC5496 instanceof l.C22735) {
            l.C22735 c22735 = (l.C22735) interfaceC5496;
            return bin.mt.json.JSON.object().add("name", c22735.f77471).add("demangledName", c22735.f77473).add("library", c22735.f77472).add("type", c22735.f77478).add("numericType", c22735.f77480).add("virtualAddress", m24859(c22735.f77474)).add("fileOffset", m24859(c22735.f77479)).add("addend", c22735.f77477).add("additive", c22735.f77475).add("ifunc", c22735.f77476);
        } else {
            throw new java.lang.IllegalArgumentException("Unsupported native item type");
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m24850(java.lang.String str, java.util.List list) {
        java.util.Iterator it = list.iterator();
        int i = 0;
        while (it.hasNext()) {
            if (str.equals(((l.C23812) it.next()).f81828)) {
                i++;
            }
        }
        return i;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static int m24845(java.lang.String str, java.util.List list) {
        java.util.Iterator it = list.iterator();
        int i = 0;
        while (it.hasNext()) {
            if (str.equals(((l.C0110) it.next()).f1065)) {
                i++;
            }
        }
        return i;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C23812 m24867(l.C8011 c8011) {
        java.util.List<l.C23812> list = c8011.f27290;
        if (list.isEmpty()) {
            return null;
        }
        long j = c8011.f27294.f32261;
        for (l.C23812 c23812 : list) {
            if (c23812.f81829 == j) {
                return c23812;
            }
        }
        return (l.C23812) list.get(0);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m24868(java.util.ArrayList arrayList, java.util.HashSet hashSet, l.C23812 c23812) {
        if (c23812 == null || arrayList.size() >= 8 || !hashSet.add(java.lang.Long.valueOf(c23812.f81829))) {
            return;
        }
        arrayList.add(c23812);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONArray m24852(int i, java.lang.String str) {
        bin.mt.json.JSONArray array = bin.mt.json.JSON.array();
        if (!str.isEmpty() && i > 0) {
            int i2 = 0;
            while (array.size() < i && i2 < str.length()) {
                int indexOf = str.indexOf(10, i2);
                if (indexOf < 0) {
                    array.add(str.substring(i2));
                    return array;
                }
                array.add(str.substring(i2, indexOf));
                i2 = indexOf + 1;
            }
        }
        return array;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static java.lang.String m24863(java.lang.String str) {
        if ("complete".equals(str)) {
            return "All statically resolvable direct control flow within the selected function boundary was explored.";
        }
        if ("max_analysis_bytes_reached".equals(str)) {
            return "Reachable work remains, but maxAnalysisBytes prevented decoding another instruction. Use the CFG restart action to replace this partial graph when present; no restart action means the public byte-budget limit has been reached.";
        }
        if ("max_blocks_reached".equals(str)) {
            return "Reachable block targets remain, but maxBlocks prevented scheduling another candidate. Use the CFG restart action to replace this partial graph when present; no restart action means the public block-budget limit has been reached.";
        }
        if ("max_instructions_reached".equals(str)) {
            return "Reachable work remains, but maxInstructions prevented decoding another instruction. Use the CFG restart action to replace this partial graph when present; no restart action means the public instruction-budget limit has been reached.";
        }
        if ("invalid_instruction".equals(str)) {
            return "At least one reachable path stopped because an instruction could not be decoded.";
        }
        if ("unresolved_indirect_flow".equals(str)) {
            return "At least one reachable indirect jump target could not be resolved statically.";
        }
        if ("invalid_control_flow_target".equals(str)) {
            return "At least one reachable target was non-executable, overlapping, misaligned, or required a different instruction mode.";
        }
        return null;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C15447 m24866(l.C4759 c4759, java.lang.String str) {
        int i = c4759.f16785;
        long j = i;
        long j2 = c4759.f16784;
        long j3 = c4759.f16780;
        if ("max_analysis_bytes_reached".equals(str)) {
            j = i * 2;
        } else if ("max_blocks_reached".equals(str)) {
            j2 *= 2;
        } else if ("max_instructions_reached".equals(str)) {
            j3 *= 2;
        }
        return m24865(c4759, j, j2, j3);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static long m24851(double d) {
        if (java.lang.Double.isInfinite(d) || java.lang.Double.isNaN(d) || d <= 0.0d) {
            return 0L;
        }
        double d2 = d * 1.25d;
        return d2 >= 9.223372036854776E18d ? l.C2679.FOREVER_NS : (long) java.lang.Math.ceil(d2);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C15447 m24865(l.C4759 c4759, long j, long j2, long j3) {
        return new l.C15447((int) java.lang.Math.min(65536, java.lang.Math.max(c4759.f16785, j)), (int) java.lang.Math.min(4096, java.lang.Math.max(c4759.f16784, j2)), (int) java.lang.Math.min(10000, java.lang.Math.max(c4759.f16780, j3)), j > 65536 || j2 > com.tencent.mm.opensdk.constants.ConstantsAPI.AppSupportContentFlag.MMAPP_SUPPORT_PDF || j3 > 10000);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m24857(l.C14833 c14833) {
        m24844(c14833);
        if (c14833.f50883) {
            return bin.mt.json.JSON.object().add("sectionName", c14833.f50886).add("virtualAddress", m24859(c14833.f50881)).add("fileOffset", m24859(c14833.f50887)).add("rangeOffset", m24859(c14833.f50888)).add("size", c14833.f50877).add("isLoaded", c14833.f50878).add("isExecutable", c14833.f50879).add("segment", c14833.f50882);
        }
        bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("sectionName", "");
        bin.mt.json.JSONValue jSONValue = bin.mt.json.JSON.NULL;
        return add.add("virtualAddress", jSONValue).add("fileOffset", jSONValue).add("rangeOffset", jSONValue).add("size", 0).add("isLoaded", false).add("isExecutable", false).add("segment", false);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONValue m24859(long j) {
        if (j < 0) {
            return bin.mt.json.JSON.NULL;
        }
        return bin.mt.json.JSON.value(l.C17369.m26624(j));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m24858(boolean z, boolean z2) {
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        if (z) {
            object.add("budget", l.C23286.m33516(l.C23286.m33523(bin.mt.json.JSON.object().add("reason", l.C23286.m33529("Fixed metadata exceeds the budget, or adding the next complete record does.", "fixed_body_too_large", "record_too_large")).add("requiredMaxChars", l.C23286.m33517("integer", "Necessary page metadata plus the next unread record, or metadata alone when none is pending; not the record size alone.")), "Body budget failure.")));
        }
        if (z2) {
            object.add("instructionMode", l.C23286.m33516(m24846()));
        }
        return l.C23286.m33523(object, "Null when no applicable diagnostic exists. Copy recovery parameters from nextActions.");
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m24846() {
        return l.C8305.m15133(bin.mt.json.JSON.object().add("reason", l.C23286.m33529("Reason a mode must be selected.", "arm32_mode_required", "arm32_thumb_address_conflict")), "string", "Mode limitation; successful decoding alone does not establish the correct mode.", "message", "Target-dependent instruction-mode limitation. Candidate actions are alternatives, not a sequence to execute.");
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m24849() {
        return bin.mt.json.JSON.object().add("sectionName", l.C23286.m33517("string", "Section or segment name, or empty string on miss.")).add("virtualAddress", l.C23286.m33520("string", "Mapped virtual address, or null.")).add("fileOffset", l.C23286.m33520("string", "Mapped ELF file offset within the zip_entry bytes, or null.")).add("rangeOffset", l.C23286.m33520("string", "Offset inside mapped range, or null.")).add("size", l.C23286.m33517("integer", "Mapped range size, or 0 on miss.")).add("isLoaded", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this file-backed mapping belongs to a loaded ELF range. false means do not treat it as a runtime address; true does not make virtual-only bytes outside file backing mappable.")).add("isExecutable", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether this loaded mapping is executable; do not disassemble when false.")).add("segment", l.C23286.m33517(org.simpleframework.xml.transform.ClassTransform.BOOLEAN, "Whether the mapping came from a segment; this does not mean the address is loaded."));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static boolean m24869(java.lang.String str, boolean z) {
        if (str != null) {
            if ((!z || !str.isEmpty()) && str.length() <= 1024) {
                try {
                    java.nio.charset.CharsetEncoder newEncoder = java.nio.charset.StandardCharsets.UTF_8.newEncoder();
                    java.nio.charset.CodingErrorAction codingErrorAction = java.nio.charset.CodingErrorAction.REPORT;
                    return newEncoder.onMalformedInput(codingErrorAction).onUnmappableCharacter(codingErrorAction).encode(java.nio.CharBuffer.wrap(str)).remaining() <= 1024;
                } catch (java.nio.charset.CharacterCodingException unused) {
                    return false;
                }
            }
            return false;
        }
        return false;
    }
}
