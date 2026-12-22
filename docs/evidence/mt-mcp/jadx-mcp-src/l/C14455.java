package l;
/* compiled from: 56G1 */
/* renamed from: l.ܳ֨᩻  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class C14455 {

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C13737 f48156;

    public C14455(l.C13737 c13737) {
        this.f48156 = c13737;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C21560 m22708(l.C18765 c18765) {
        l.C13737 c13737 = this.f48156;
        l.C12301 c12301 = c18765.f63597;
        try {
            l.C22990 m3393 = c13737.f46229.m3393(c12301.f41824, c12301.f41831, new l.C2245(this, c12301, c18765));
            c13737.m21898(c18765, (java.lang.String) m3393.f78272, m3393.f78268);
            return m22707(l.EnumC5039.OK, l.C2329.m5276(c13737.m21893(c12301), bin.mt.json.JSON.array()));
        } catch (l.C12385 e) {
            c13737.m21899(c18765, e);
            return m22707(m22706(e), bin.mt.json.JSON.object().add("ok", false).add(com.alipay.sdk.m.t.e.m, bin.mt.json.JSON.NULL).add(com.umeng.analytics.pro.d.O, c13737.m21893(c12301).getJSONObject(com.umeng.analytics.pro.d.O)).add("nextActions", bin.mt.json.JSON.array()));
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C15891 m22709(l.C18765 c18765) {
        long m21892;
        boolean z;
        java.io.InputStream inputStream;
        l.C12301 c12301 = c18765.f63597;
        l.C18659 m20107 = this.f48156.f46226.f35377.m20107(c12301.f41824);
        java.io.InputStream inputStream2 = null;
        try {
            this.f48156.m21896(c18765);
            m21892 = this.f48156.m21892(c12301.f41824, false, false);
            z = c18765.f63598.f67314 == l.EnumC14376.HEAD;
            if (!z) {
                synchronized (this.f48156) {
                    c12301.f41832 = m21892;
                }
            }
            if (!z) {
                inputStream2 = this.f48156.f46226.f35378.m15216(c12301.f41824).mo6762();
            }
            inputStream = inputStream2;
        } catch (java.lang.Throwable th) {
            th = th;
        }
        try {
            l.C15891 c15891 = new l.C15891(this, c18765, inputStream, m20107, m21892, z);
            c15891.m31486("Content-Length", java.lang.Long.toString(m21892));
            c15891.m31486("Cache-Control", "no-store");
            c15891.m31486("Accept-Ranges", "none");
            c15891.m31486("X-Content-Type-Options", "nosniff");
            java.lang.String str = c12301.f41824;
            java.lang.String substring = str.substring(str.lastIndexOf(47) + 1);
            c15891.m31486("Content-Disposition", "attachment; filename=\"download\"; filename*=UTF-8''" + l.C21845.encode(substring, com.alipay.sdk.m.w.a.D).replace(com.google.android.material.badge.BadgeDrawable.DEFAULT_EXCEED_MAX_BADGE_NUMBER_SUFFIX, "%20"));
            c15891.m31483();
            return c15891;
        } catch (java.lang.Throwable th2) {
            th = th2;
            inputStream2 = inputStream;
            if (inputStream2 != null) {
                try {
                    inputStream2.close();
                } finally {
                    m20107.close();
                }
            }
            throw th;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.EnumC5039 m22706(l.C12385 c12385) {
        java.lang.String str = c12385.f42061;
        str.getClass();
        char c = 65535;
        switch (str.hashCode()) {
            case -1000254618:
                if (str.equals("FILE_ALREADY_EXISTS")) {
                    c = 0;
                    break;
                }
                break;
            case -48717485:
                if (str.equals("FILE_ACCESS_DENIED")) {
                    c = 1;
                    break;
                }
                break;
            case 144799944:
                if (str.equals("TRANSFER_UNAUTHORIZED")) {
                    c = 2;
                    break;
                }
                break;
            case 407443330:
                if (str.equals("TRANSFER_NOT_FOUND")) {
                    c = 3;
                    break;
                }
                break;
            case 720077383:
                if (str.equals("TRANSFER_LIMIT")) {
                    c = 4;
                    break;
                }
                break;
            case 872704949:
                if (str.equals("TRANSFER_METHOD")) {
                    c = 5;
                    break;
                }
                break;
            case 1131320781:
                if (str.equals("TRANSFER_BUSY")) {
                    c = 6;
                    break;
                }
                break;
            case 1131463795:
                if (str.equals("TRANSFER_GONE")) {
                    c = 7;
                    break;
                }
                break;
            case 1428652586:
                if (str.equals("TRANSFER_REVOKED")) {
                    c = '\b';
                    break;
                }
                break;
            case 1481328772:
                if (str.equals("TRANSFER_LENGTH_REQUIRED")) {
                    c = '\t';
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
            case 4:
            case 6:
                return l.EnumC5039.CONFLICT;
            case 1:
            case '\b':
                return l.EnumC5039.FORBIDDEN;
            case 2:
                return l.EnumC5039.UNAUTHORIZED;
            case 3:
            case 7:
                return l.EnumC5039.NOT_FOUND;
            case 5:
                return l.EnumC5039.METHOD_NOT_ALLOWED;
            case '\t':
                return l.EnumC5039.LENGTH_REQUIRED;
            default:
                return c12385.f42058 ? l.EnumC5039.BAD_REQUEST : l.EnumC5039.INTERNAL_ERROR;
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C21560 m22707(l.EnumC5039 enumC5039, bin.mt.json.JSONObject jSONObject) {
        l.C21560 m14638 = l.AbstractC7913.m14638(enumC5039, "application/json; charset=utf-8", jSONObject.toString());
        m14638.m31486("Cache-Control", "no-store");
        m14638.m31483();
        return m14638;
    }
}
