package l;
/* compiled from: KILI */
/* renamed from: l.ۛ᩵᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C6386 {

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public static final l.C7105 f22306 = new l.C7105(new bin.mt.json.JSONObject());

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C12132 f22307;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C7105 f22308;

    public C6386(bin.mt.json.JSONObject jSONObject, l.C12132 c12132) {
        this.f22308 = new l.C7105(jSONObject);
        this.f22307 = c12132;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m12364(bin.mt.json.JSONObject jSONObject) {
        l.C4970 c4970;
        l.C17877 c17877 = new l.C17877(this, jSONObject);
        c17877.m27290(this.f22308, jSONObject, "", 0);
        java.util.Iterator it = this.f22307.f41452.iterator();
        while (true) {
            boolean hasNext = it.hasNext();
            c4970 = c17877.f60765;
            if (!hasNext) {
                break;
            }
            l.C18596 c18596 = (l.C18596) it.next();
            if (c4970.m10073()) {
                break;
            }
            boolean z = true;
            for (java.lang.String str : c18596.f63053) {
                if (!c17877.m27291(str)) {
                    z = false;
                }
            }
            if (z) {
                try {
                    c18596.f63055.mo3362(jSONObject, null);
                } catch (l.C12385 e) {
                    if (!e.f42063) {
                        throw e;
                    }
                    c17877.m27289(c18596.f63054, "conflict", c18596.f63052);
                }
            }
        }
        if (c4970.f17600.isEmpty()) {
            return;
        }
        throw new l.C12385("Correct the reported issues and retry. Additional issues may become apparent after correction.", true, "INVALID_ARGUMENT", true, "warning", null, bin.mt.json.JSON.object().add("issues", c4970.f17600).add("issuesTruncated", c4970.f17599), null);
    }
}
