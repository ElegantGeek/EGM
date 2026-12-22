package l;
/* compiled from: 51FV */
/* renamed from: l.ۡ۠᩵  reason: contains not printable characters */
/* loaded from: classes.dex */
public final /* synthetic */ class C8919 implements l.InterfaceC17746, bin.mt.plugin.api.util.Consumer, l.InterfaceC1813, l.InterfaceC22063, l.InterfaceC19907, l.InterfaceC24044, l.InterfaceC11585, l.InterfaceC6050 {

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ java.lang.Object f30799;

    public /* synthetic */ C8919(java.lang.Object obj) {
        this.f30799 = obj;
    }

    @Override // bin.mt.plugin.api.util.Consumer
    public void accept(java.lang.Object obj) {
        ((bin.mt.plugin.api.ui.PluginProgressBar) this.f30799).setProgress(((java.lang.Integer) obj).intValue());
    }

    @Override // l.InterfaceC24044
    /* renamed from: ۜ */
    public java.lang.String mo13424() {
        l.C21447 c21447 = (l.C21447) this.f30799;
        return c21447.m31329(c21447.f73588, c21447.f73579);
    }

    @Override // l.InterfaceC19907
    /* renamed from: ۜ */
    public void mo753(java.lang.Object obj) {
        l.C8454 c8454 = (l.C8454) this.f30799;
        c8454.f29458.scrollToPosition(0);
        l.C20664 c20664 = c8454.f29455;
        c20664.f71393 = true;
        c20664.notifyDataSetChanged();
    }

    @Override // l.InterfaceC11585
    /* renamed from: ۨ */
    public java.lang.Object mo1001(java.lang.Object obj) {
        java.lang.String str = (java.lang.String) obj;
        return ((l.C22760) this.f30799).f77549.m27925(str, str);
    }

    @Override // l.InterfaceC1813
    /* renamed from: ᩳ */
    public java.lang.CharSequence mo2966(l.C23361 c23361) {
        l.C12848 c12848 = (l.C12848) this.f30799;
        c12848.getClass();
        int m2228 = l.C0954.m2228();
        android.content.Context context = c12848.f80356;
        java.lang.String[] m31702 = l.C21784.m31702(context);
        java.util.ArrayList arrayList = new java.util.ArrayList();
        for (int i = 0; i < 3; i++) {
            if (((1 << i) & m2228) != 0) {
                arrayList.add(m31702[i]);
            }
        }
        return arrayList.isEmpty() ? context.getString(bin.mt.plus.R.string.MT_Protector_res_0x7f130d38) : android.text.TextUtils.join(", ", arrayList);
    }

    @Override // l.InterfaceC22063
    /* renamed from: ᩳ */
    public void mo754(int i) {
        ((l.InterfaceC1736) this.f30799).mo525(((int) (i * 0.9f)) + 10);
    }

    @Override // l.InterfaceC17746
    /* renamed from: ᩳ */
    public void mo884(java.lang.Object obj) {
        l.C6171 c6171 = (l.C6171) this.f30799;
        ((l.InterfaceC11874) obj).mo1064(c6171.f21708, c6171.f21703);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public l.C1611 m15738(bin.mt.json.JSONObject jSONObject, int i) {
        l.C1611 m8763;
        l.C4125 c4125 = (l.C4125) this.f30799;
        bin.mt.json.JSONObject m13100 = l.C6935.m13100(jSONObject);
        java.lang.String string = m13100.getString("workspaceId", "");
        java.lang.String string2 = m13100.getString("editSessionId", "");
        l.C8731 c8731 = c4125.f14978;
        l.C13314 m13104 = l.C6935.m13104(jSONObject, "native_xref", string, string2, c8731);
        if (m13104 == null) {
            l.C11624 c11624 = null;
            try {
                bin.mt.json.JSONObject m131002 = l.C6935.m13100(jSONObject);
                m131002.remove("targetVersion");
                m131002.remove("maxChars");
                l.C11624 m26628 = l.C17369.m26628(m131002, true);
                try {
                    m8763 = c4125.m8763(m26628, false, jSONObject.get("cursor"), jSONObject, i);
                    c8731.m15556(m26628.f39981);
                    int i2 = l.C16904.f57784;
                } catch (java.lang.Throwable th) {
                    th = th;
                    c11624 = m26628;
                    if (c11624 != null) {
                        c8731.m15556(c11624.f39981);
                    }
                    int i3 = l.C16904.f57784;
                    throw th;
                }
            } catch (java.lang.Throwable th2) {
                th = th2;
            }
        } else {
            bin.mt.json.JSONObject m131003 = l.C6935.m13100(jSONObject);
            m131003.remove("targetVersion");
            m131003.remove("maxChars");
            l.C11624 m266282 = l.C17369.m26628(m131003, true);
            bin.mt.json.JSONObject add = bin.mt.json.JSON.object().add("locator", m266282.f39957);
            bin.mt.json.JSONArray jSONArray = m266282.f39969;
            l.C6935.m13105(add.add("targets", jSONArray).add("instructionMode", m266282.f39979).add("scanKind", m266282.f39972).add("referenceKindMask", m266282.f39973), m13104);
            java.lang.String string3 = jSONObject.getString("workspaceId", "");
            jSONObject.getString("editSessionId", "");
            try {
                java.lang.String m8760 = l.C4125.m8760(m13104, "locator", jSONObject.get("cursor"));
                bin.mt.json.JSONObject jSONObject2 = m13104.f44941;
                bin.mt.json.JSONObject jSONObject3 = m13104.f44942;
                if (!m8760.startsWith("zip_entry:") || m8760.length() == 10) {
                    throw l.C4125.m8761(jSONObject.get("cursor"));
                }
                try {
                    m266282.f39967 = jSONObject2.getInt("phaseIndex", -1);
                    m266282.f39975 = jSONObject2.getInt("rangeIndex", -1);
                    m266282.f39976 = l.C4125.m8759(jSONObject2, jSONObject.get("cursor"), "byteOffsetInRange");
                    m266282.f39959 = jSONObject2.getInt("relocationIndex", -1);
                    m266282.f39960 = l.C4125.m8759(jSONObject3, jSONObject.get("cursor"), "entrySize");
                    m266282.f39962 = l.C4125.m8759(jSONObject3, jSONObject.get("cursor"), "entryCrc");
                    m266282.f39966 = l.C4125.m8760(m13104, "resolvedInstructionMode", jSONObject.get("cursor"));
                    bin.mt.json.JSONValue jSONValue = jSONObject.get("cursor");
                    try {
                        int i4 = jSONObject3.getInt("bits", -1);
                        if (i4 >= 0) {
                            m266282.f39963 = i4;
                            m266282.f39968 = l.C4125.m8760(m13104, "arch", jSONObject.get("cursor"));
                            m266282.f39974 = jSONObject3.getJSONArray("resolvedTargets");
                            bin.mt.json.JSONArray jSONArray2 = jSONObject3.getJSONArray("targetAddresses");
                            bin.mt.json.JSONArray jSONArray3 = jSONObject3.getJSONArray("thumbTargets");
                            if (m266282.f39974.size() != jSONArray.size() || jSONArray2.size() != jSONArray.size() || jSONArray3.size() != jSONArray.size()) {
                                throw l.C4125.m8761(jSONObject.get("cursor"));
                            }
                            m266282.f39978 = new long[jSONArray2.size()];
                            m266282.f39971 = new boolean[jSONArray2.size()];
                            for (int i5 = 0; i5 < jSONArray2.size(); i5++) {
                                m266282.f39978[i5] = jSONArray2.get(i5).asLong();
                                m266282.f39971[i5] = jSONArray3.get(i5).asBoolean();
                            }
                            l.C4125.m8762(m266282, jSONObject.get("cursor"));
                            m8763 = c4125.m8763(m266282, true, jSONObject.get("cursor"), jSONObject, i);
                        } else {
                            throw l.C4125.m8761(jSONValue);
                        }
                    } catch (java.lang.RuntimeException unused) {
                        throw l.C4125.m8761(jSONValue);
                    }
                } catch (java.lang.RuntimeException unused2) {
                    throw l.C4125.m8761(jSONObject.get("cursor"));
                }
            } finally {
                if (!string3.isEmpty()) {
                    c8731.m15556(string3);
                }
                int i6 = l.C16904.f57784;
            }
        }
        bin.mt.json.JSONObject jSONObject4 = m8763.f5644;
        l.C6935.m13106(m8763, "mt_apk_native_xref", jSONObject);
        l.C4674.m9596(jSONObject4.getJSONArray("nextActions"), jSONObject4.getJSONObject(com.alipay.sdk.m.t.e.m).getString("targetVersion"));
        return m8763;
    }

    @Override // l.InterfaceC6050
    /* renamed from: ᩳ */
    public void mo3267(java.lang.String str) {
        l.C3177 c3177 = (l.C3177) this.f30799;
        if (c3177.f10842 == Integer.MAX_VALUE) {
            throw new java.io.IOException("Too many strings in DEX container");
        }
        c3177.f10839.m14415(c3177.f10838.f26561);
        c3177.f10838.writeInt(str.length());
        for (int i = 0; i < str.length(); i++) {
            c3177.f10838.m14414(str.charAt(i));
        }
        c3177.f10842++;
    }
}
