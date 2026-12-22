package l;
/* compiled from: JIO4 */
/* renamed from: l.ܽۡۢ  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final /* synthetic */ class C16829 implements l.InterfaceC6619, l.InterfaceC5819, l.InterfaceC13758, l.InterfaceC21006, l.InterfaceC13830 {

    /* renamed from: ֫  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ java.lang.Object f57130;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ int f57131;

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ java.lang.Object f57132;

    public /* synthetic */ C16829(int i, java.lang.Object obj, java.lang.Object obj2) {
        this.f57131 = i;
        this.f57132 = obj;
        this.f57130 = obj2;
    }

    @Override // l.InterfaceC5819
    public java.lang.Object get() {
        l.C13002 c13002 = (l.C13002) this.f57132;
        java.lang.String str = (java.lang.String) this.f57130;
        c13002.getClass();
        try {
            return new l.C1404(c13002, c13002.m21111(str));
        } catch (l.C19129 e) {
            throw new java.io.IOException(e.getMessage(), e);
        }
    }

    @Override // l.InterfaceC21006
    public l.C24386 onApplyWindowInsets(android.view.View view, l.C24386 c24386) {
        l.C17920 c17920 = c24386.f83461;
        l.ActivityC7484 activityC7484 = (l.ActivityC7484) this.f57132;
        l.C20477 c20477 = (l.C20477) this.f57130;
        int[] iArr = l.ActivityC7484.f25656;
        int i = android.os.Build.VERSION.SDK_INT;
        if (i >= 28) {
            activityC7484.f25770 = c17920.mo27356();
            boolean z = l.ApplicationC17431.f59466.getBoolean("ins", false);
            if (activityC7484.f25770 != null && !z) {
                l.ApplicationC17431.f59466.edit().putBoolean("ins", true).apply();
                c20477.setVisibility(0);
                if (c20477.isChecked()) {
                    c20477.setChecked(false);
                } else {
                    activityC7484.m14012();
                }
            } else if (z) {
                l.C17388.m26672(new l.RunnableC6639(11, activityC7484));
            }
        }
        l.C10062 mo3274 = c17920.mo3274(2);
        if (i >= 30) {
            l.C10062 mo32742 = c17920.mo3274(64);
            if ((mo3274.f35384 <= 0 || mo32742.f35384 <= 0) && ((mo3274.f35382 <= 0 || mo32742.f35382 <= 0) && (mo3274.f35381 <= 0 || mo32742.f35381 <= 0))) {
                mo3274 = l.C10062.f35380;
            }
        }
        if (!activityC7484.f25716.equals(mo3274)) {
            activityC7484.f25716 = mo3274;
            activityC7484.m14010(false);
        }
        return c24386;
    }

    @Override // l.InterfaceC6619
    /* renamed from: onMenuItemClick */
    public boolean mo27899onMenuItemClick(android.view.MenuItem menuItem) {
        int i = this.f57131;
        java.lang.Object obj = this.f57130;
        java.lang.Object obj2 = this.f57132;
        switch (i) {
            case 1:
                l.View$OnClickListenerC21266 view$OnClickListenerC21266 = (l.View$OnClickListenerC21266) obj2;
                l.AbstractC21730 abstractC21730 = (l.AbstractC21730) obj;
                l.ActivityC22702 activityC22702 = view$OnClickListenerC21266.f72965;
                int itemId = menuItem.getItemId();
                if (itemId == bin.mt.plus.R.string.MT_Protector_res_0x7f13081d) {
                    l.C9055 c9055 = new l.C9055(view$OnClickListenerC21266, activityC22702, abstractC21730);
                    c9055.f63509.setText(bin.mt.plus.R.string.MT_Protector_res_0x7f13081d);
                    java.lang.String mo9346 = abstractC21730.mo9346();
                    l.C23831 c23831 = c9055.f63510;
                    c23831.mo31887((java.lang.CharSequence) mo9346);
                    c9055.m28392();
                    c23831.m34096();
                    c9055.m28399(true);
                } else if (itemId == bin.mt.plus.R.string.MT_Protector_res_0x7f1307ed) {
                    l.C8581 buildDialog = activityC22702.buildDialog();
                    l.C3090 c3090 = buildDialog.f29837;
                    c3090.setTitle(bin.mt.plus.R.string.MT_Protector_res_0x7f130f07);
                    c3090.setMessage(activityC22702.getString(bin.mt.plus.R.string.MT_Protector_res_0x7f130afa, abstractC21730.mo9348()));
                    c3090.setPositiveButton(bin.mt.plus.R.string.MT_Protector_res_0x7f130933, new l.DialogInterface$OnClickListenerC15152(1, view$OnClickListenerC21266, abstractC21730));
                    c3090.setNegativeButton(bin.mt.plus.R.string.MT_Protector_res_0x7f130163, (android.content.DialogInterface.OnClickListener) null);
                    buildDialog.m15414();
                } else if (itemId == bin.mt.plus.R.string.MT_Protector_res_0x7f130d6f) {
                    if (!l.C22295.m32409()) {
                        l.C10735.m18258((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130981);
                        new l.View$OnClickListenerC17160(activityC22702);
                    } else if (!l.C22295.m32400()) {
                        l.C10735.m18258((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130435);
                    } else {
                        l.RunnableC4565 runnableC4565 = new l.RunnableC4565(2, view$OnClickListenerC21266, abstractC21730);
                        int i2 = l.ActivityC22702.f77389;
                        activityC22702.m32808(abstractC21730, runnableC4565);
                    }
                } else if (itemId == bin.mt.plus.R.string.MT_Protector_res_0x7f130370) {
                    if (!l.C22295.m32409()) {
                        l.C10735.m18258((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130981);
                        new l.View$OnClickListenerC17160(activityC22702);
                    } else if (!l.C22295.m32400()) {
                        l.C10735.m18258((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130435);
                    } else {
                        l.RunnableC15242 runnableC15242 = new l.RunnableC15242(2, view$OnClickListenerC21266, abstractC21730);
                        int i3 = l.ActivityC22702.f77389;
                        activityC22702.m32808(abstractC21730, runnableC15242);
                    }
                } else if (itemId == bin.mt.plus.R.string.MT_Protector_res_0x7f130371) {
                    if (!l.C22295.m32409()) {
                        l.C10735.m18258((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130981);
                        new l.View$OnClickListenerC17160(activityC22702);
                    } else if (!l.C22295.m32400()) {
                        l.C10735.m18258((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130435);
                    } else {
                        l.RunnableC13253 runnableC13253 = new l.RunnableC13253(1, view$OnClickListenerC21266, abstractC21730);
                        int i4 = l.ActivityC22702.f77389;
                        activityC22702.m32808(abstractC21730, runnableC13253);
                    }
                }
                return true;
            default:
                ((l.C9622) obj2).m16554(((l.EnumC16803[]) obj)[menuItem.getItemId()]);
                return true;
        }
    }

    @Override // l.InterfaceC13758
    /* renamed from: ᩳ */
    public java.lang.Object mo7604(l.C15194 c15194, l.C16250 c16250) {
        l.C4336 c4336 = (l.C4336) this.f57132;
        l.C13673 m21813 = l.C13673.m21813(c4336.f15614);
        java.lang.String str = c4336.f15616;
        c16250.m25111(c15194, str, m21813, ((bin.mt.json.JSONObject) this.f57130).getString("targetVersion", null));
        bin.mt.json.JSONObject m27041 = l.C17707.m27041(c16250.m25142(c15194, c4336));
        java.lang.String m25099 = c16250.m25099(c15194, str, m21813);
        m27041.getJSONObject(com.alipay.sdk.m.t.e.m).add("targetVersion", m25099);
        java.util.Iterator it = m27041.getJSONArray("nextActions").iterator();
        while (it.hasNext()) {
            ((bin.mt.json.JSONValue) it.next()).asObject().getJSONObject("arguments").put("targetVersion", m25099);
        }
        return new l.C1611(m27041);
    }

    @Override // l.InterfaceC13830
    /* renamed from: ᩳ */
    public void mo2970(l.C10767 c10767, java.util.List list, boolean z) {
        c10767.m18320((java.util.List) this.f57132, (l.C22260) this.f57130, null, list, z);
    }
}
