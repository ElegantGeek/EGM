package l;
/* compiled from: Y6IM */
/* renamed from: l.ܰ֨᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public final class C13737 implements java.io.Closeable {

    /* renamed from: ֫  reason: not valid java name and contains not printable characters */
    public boolean f46223;

    /* renamed from: ۚ  reason: not valid java name and contains not printable characters */
    public java.util.concurrent.ScheduledExecutorService f46225;

    /* renamed from: ۡ  reason: not valid java name and contains not printable characters */
    public final l.C10061 f46226;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public int f46227;

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public final l.C4632 f46228;

    /* renamed from: ᩷  reason: not valid java name and contains not printable characters */
    public final l.C1442 f46229;

    /* renamed from: ᩺  reason: not valid java name and contains not printable characters */
    public final java.security.SecureRandom f46230 = new java.security.SecureRandom();

    /* renamed from: ۙ  reason: not valid java name and contains not printable characters */
    public final java.util.LinkedHashMap f46224 = new java.util.LinkedHashMap();

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final synchronized l.C12301 m21887(java.lang.String str) {
        l.C12301 c12301;
        m21895();
        if (!this.f46223) {
            l.C5329 c5329 = (l.C5329) l.C5329.f18854.get();
            if (c5329 == null) {
                throw l.C12385.m20275("TRANSFER_CONTEXT_REQUIRED", "An authenticated HTTP request is required.");
            }
            c12301 = (l.C12301) this.f46224.get(str);
            if (c12301 != null && c12301.f41837.equals(c5329.f18856)) {
                long j = c12301.f41833;
                long j2 = c5329.f18858;
                if (j == j2 && this.f46228.m9561(j2, c5329.f18856)) {
                }
            }
            throw m21886("TRANSFER_NOT_FOUND", "No transfer ticket is available for this caller.");
        }
        throw m21886("TRANSFER_STOPPED", "The transfer service has stopped.");
        return c12301;
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final synchronized bin.mt.json.JSONObject m21888(java.lang.String str) {
        return m21893(m21887(str));
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final synchronized l.C18765 m21890(l.C19404 c19404) {
        l.C12301 m21894 = m21894(c19404);
        if (m21894.f41834 && "completed".equals(m21894.f41836)) {
            return null;
        }
        l.C18765 c18765 = new l.C18765(m21894, c19404, android.os.SystemClock.elapsedRealtime());
        m21894.f41838 = c18765;
        if (c19404.f67314 != l.EnumC14376.HEAD) {
            m21894.f41836 = m21894.f41834 ? "receiving" : "sending";
            m21894.f41829 = 0L;
            m21894.f41827 = "";
            m21894.f41826 = null;
            m21894.f41835 = -1L;
            m21894.f41825 = bin.mt.json.JSON.array();
        }
        this.f46227++;
        return c18765;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final synchronized void m21891(l.C18765 c18765) {
        l.C12301 c12301 = c18765.f63597;
        if (c12301.f41838 != c18765) {
            return;
        }
        if ("cancelling".equals(c12301.f41836)) {
            c12301.f41836 = "cancelled";
            c12301.f41835 = android.os.SystemClock.elapsedRealtime();
        }
        c12301.f41838 = null;
        this.f46227--;
        if (c18765.f63601 != null && java.lang.Thread.currentThread() == c18765.f63600) {
            java.lang.Thread.interrupted();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final synchronized bin.mt.json.JSONObject m21893(l.C12301 c12301) {
        bin.mt.json.JSONObject add;
        bin.mt.json.JSONObject jSONObject;
        add = bin.mt.json.JSON.object().add("transferId", c12301.f41839).add("direction", c12301.f41834 ? "upload" : "download").add(com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH, c12301.f41824).add("state", c12301.f41836).add("bytesTransferred", c12301.f41829).add("size", c12301.f41832).add("sha256", c12301.f41827).add("expiresAt", c12301.f41840).add("warnings", new bin.mt.json.JSONArray(c12301.f41825));
        jSONObject = c12301.f41826;
        return add.add(com.umeng.analytics.pro.d.O, jSONObject == null ? bin.mt.json.JSON.NULL : new bin.mt.json.JSONObject(jSONObject));
    }

    /* JADX WARN: Code restructure failed: missing block: B:31:0x008b, code lost:
        if (r11.f46228.m9561(r1.f41833, r1.f41837) == false) goto L98;
     */
    /* JADX WARN: Code restructure failed: missing block: B:33:0x0095, code lost:
        if ("expired".equals(r1.f41836) != false) goto L96;
     */
    /* JADX WARN: Code restructure failed: missing block: B:35:0x009f, code lost:
        if ("cancelled".equals(r1.f41836) != false) goto L96;
     */
    /* JADX WARN: Code restructure failed: missing block: B:36:0x00a1, code lost:
        r2 = r12.f67314;
     */
    /* JADX WARN: Code restructure failed: missing block: B:37:0x00a5, code lost:
        if (r1.f41834 == false) goto L91;
     */
    /* JADX WARN: Code restructure failed: missing block: B:39:0x00a9, code lost:
        if (r2 != l.EnumC14376.PUT) goto L89;
     */
    /* JADX WARN: Code restructure failed: missing block: B:42:0x00ae, code lost:
        if (r2 == l.EnumC14376.GET) goto L43;
     */
    /* JADX WARN: Code restructure failed: missing block: B:44:0x00b2, code lost:
        if (r2 != l.EnumC14376.HEAD) goto L89;
     */
    /* JADX WARN: Code restructure failed: missing block: B:47:0x00bd, code lost:
        throw m21886("TRANSFER_METHOD", "The HTTP method does not match this transfer.");
     */
    /* JADX WARN: Code restructure failed: missing block: B:49:0x00c6, code lost:
        if (r12.f67299.containsKey("content-encoding") != false) goto L87;
     */
    /* JADX WARN: Code restructure failed: missing block: B:51:0x00d0, code lost:
        if (r12.f67299.containsKey("transfer-encoding") != false) goto L87;
     */
    /* JADX WARN: Code restructure failed: missing block: B:53:0x00d4, code lost:
        if (r1.f41834 == false) goto L83;
     */
    /* JADX WARN: Code restructure failed: missing block: B:54:0x00d6, code lost:
        r12 = (java.lang.String) r12.f67299.get("content-length");
     */
    /* JADX WARN: Code restructure failed: missing block: B:55:0x00e0, code lost:
        if (r12 == null) goto L51;
     */
    /* JADX WARN: Code restructure failed: missing block: B:58:0x00ea, code lost:
        if (java.lang.Long.parseLong(r12) != r1.f41832) goto L78;
     */
    /* JADX WARN: Code restructure failed: missing block: B:60:0x00f4, code lost:
        if (com.alipay.sdk.m.y.k.j.equals(r1.f41836) != false) goto L76;
     */
    /* JADX WARN: Code restructure failed: missing block: B:63:0x00ff, code lost:
        throw m21886("TRANSFER_GONE", "This upload failed; query its result before creating a new ticket.");
     */
    /* JADX WARN: Code restructure failed: missing block: B:65:0x0105, code lost:
        throw new java.lang.NumberFormatException();
     */
    /* JADX WARN: Code restructure failed: missing block: B:67:0x010e, code lost:
        throw m21886("TRANSFER_LENGTH_MISMATCH", "Content-Length does not match the upload ticket.");
     */
    /* JADX WARN: Code restructure failed: missing block: B:69:0x0117, code lost:
        throw m21886("TRANSFER_LENGTH_REQUIRED", "Content-Length is required.");
     */
    /* JADX WARN: Code restructure failed: missing block: B:71:0x0128, code lost:
        if ("0".equals(l.C17723.getOrDefault(r12.f67299, "content-length", "0")) == false) goto L85;
     */
    /* JADX WARN: Code restructure failed: missing block: B:73:0x012c, code lost:
        if (r1.f41838 != null) goto L74;
     */
    /* JADX WARN: Code restructure failed: missing block: B:75:0x0131, code lost:
        if (r11.f46227 < 4) goto L72;
     */
    /* JADX WARN: Code restructure failed: missing block: B:77:0x0135, code lost:
        if (r1.f41834 == false) goto L70;
     */
    /* JADX WARN: Code restructure failed: missing block: B:79:0x013f, code lost:
        if ("completed".equals(r1.f41836) == false) goto L70;
     */
    /* JADX WARN: Code restructure failed: missing block: B:82:0x014a, code lost:
        throw m21886("TRANSFER_LIMIT", "Too many active file transfers.");
     */
    /* JADX WARN: Code restructure failed: missing block: B:86:0x0155, code lost:
        throw m21886("TRANSFER_BUSY", "This transfer is already active.");
     */
    /* JADX WARN: Code restructure failed: missing block: B:88:0x015e, code lost:
        throw m21886("TRANSFER_LENGTH_MISMATCH", "Download requests must not contain a body.");
     */
    /* JADX WARN: Code restructure failed: missing block: B:90:0x0167, code lost:
        throw m21886("TRANSFER_ENCODING", "Encoded request bodies are not supported.");
     */
    /* JADX WARN: Code restructure failed: missing block: B:92:0x0170, code lost:
        throw m21886("TRANSFER_GONE", "The transfer ticket is no longer usable.");
     */
    /* JADX WARN: Code restructure failed: missing block: B:94:0x0179, code lost:
        throw m21886("TRANSFER_REVOKED", "The creating credential is no longer valid.");
     */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public final synchronized l.C12301 m21894(l.C19404 r12) {
        /*
            Method dump skipped, instructions count: 399
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C13737.m21894(l.ᩴ᩺ۛ):l.۫֨᩻");
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final synchronized void m21896(l.C18765 c18765) {
        if (c18765.f63601 != null || java.lang.Thread.currentThread().isInterrupted()) {
            throw new java.io.IOException("File transfer interrupted");
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final synchronized void m21897(l.C18765 c18765, int i) {
        m21896(c18765);
        c18765.f63597.f41829 += i;
        c18765.f63599 = android.os.SystemClock.elapsedRealtime();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final synchronized void m21898(l.C18765 c18765, java.lang.String str, bin.mt.json.JSONArray jSONArray) {
        l.C12301 c12301 = c18765.f63597;
        java.lang.String str2 = c18765.f63601;
        if (str2 != null) {
            m21899(c18765, m21886(str2, "File transfer was interrupted."));
            return;
        }
        c12301.f41827 = str;
        c12301.f41825 = new bin.mt.json.JSONArray(jSONArray);
        c12301.f41836 = "completed";
        c12301.f41835 = android.os.SystemClock.elapsedRealtime();
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final synchronized void m21899(l.C18765 c18765, l.C12385 c12385) {
        l.C12301 c12301 = c18765.f63597;
        java.lang.String str = c18765.f63601;
        if (str != null) {
            c12385 = l.C12385.m20281(str, "TRANSFER_STALLED".equals(str) ? "File transfer stopped making progress." : "File transfer was cancelled.", true, "warning", null, c12385.f42057);
        }
        c12301.f41826 = m21885(c12385).getJSONObject(com.umeng.analytics.pro.d.O);
        c12301.f41836 = "TRANSFER_CANCELLED".equals(c18765.f63601) ? "cancelled" : com.alipay.sdk.m.y.k.j;
        c12301.f41835 = android.os.SystemClock.elapsedRealtime();
    }

    public C13737(l.C10061 c10061, l.C1442 c1442, l.C4632 c4632) {
        this.f46226 = c10061;
        this.f46229 = c1442;
        this.f46228 = c4632;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final long m21892(java.lang.String str, boolean z, boolean z2) {
        l.C10061 c10061 = this.f46226;
        l.C12406 m13862 = c10061.f35379.m13862();
        if (z) {
            l.C10061.m17178(m13862, str, com.google.android.material.motion.MotionUtils.EASING_TYPE_PATH);
        } else {
            m13862.m20315(str);
        }
        l.AbstractC11165 m15216 = c10061.f35378.m15216(str);
        c10061.m17186(m15216);
        l.C14756 m17183 = c10061.m17183(str);
        l.EnumC10447 enumC10447 = m17183.f50283;
        l.EnumC10447 enumC104472 = l.EnumC10447.REGULAR;
        if (enumC10447 != enumC104472 && (!z || enumC10447 != l.EnumC10447.MISSING)) {
            if (enumC10447 == l.EnumC10447.MISSING) {
                throw m21886("FILE_NOT_FOUND", "The file does not exist.");
            }
            if (enumC10447 == l.EnumC10447.DIRECTORY) {
                throw m21886("FILE_IS_DIRECTORY", "Only regular files can be transferred.");
            }
            throw l.C12385.m20275("FILE_UNSUPPORTED_TYPE", "Links and special files cannot be transferred.");
        }
        if (z) {
            if (!z2 && enumC10447 != l.EnumC10447.MISSING) {
                throw m21886("FILE_ALREADY_EXISTS", "The destination exists and overwrite is false.");
            }
            java.lang.String parent = m15216.getParent();
            if (parent == null) {
                throw m21886("FILE_PARENT_NOT_FOUND", "The destination has no parent.");
            }
            m13862.m20317(parent);
            l.EnumC10447 enumC104473 = c10061.m17183(parent).f50283;
            if (enumC104473 == l.EnumC10447.MISSING) {
                throw m21886("FILE_PARENT_NOT_FOUND", "The destination parent does not exist.");
            }
            if (enumC104473 == enumC104472) {
                throw m21886("FILE_NOT_DIRECTORY", "The parent is not a directory.");
            }
            if (enumC104473 != l.EnumC10447.DIRECTORY) {
                throw l.C12385.m20275("FILE_NOT_DIRECTORY", "The parent is not a directory.");
            }
        }
        long j = m17183.f50283 == l.EnumC10447.MISSING ? 0L : m17183.f50284;
        if (j < 0 || j > 9007199254740991L) {
            throw m21886("FILE_SIZE_OUT_OF_RANGE", "The file size cannot be represented exactly.");
        }
        return j;
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final bin.mt.json.JSONObject m21889(java.lang.String str) {
        bin.mt.json.JSONObject m21893;
        synchronized (this) {
            l.C12301 m21887 = m21887(str);
            l.C18765 c18765 = m21887.f41838;
            if (!"publishing".equals(m21887.f41836) && (c18765 == null || !"completed".equals(m21887.f41836))) {
                if (c18765 == null) {
                    if (!m21887.f41834 || "ready".equals(m21887.f41836)) {
                        m21887.f41836 = "cancelled";
                        m21887.f41835 = android.os.SystemClock.elapsedRealtime();
                    }
                    return m21893(m21887);
                }
                c18765.f63601 = "TRANSFER_CANCELLED";
                m21887.f41836 = "cancelling";
                c18765.f63600.interrupt();
                l.C19404 c19404 = c18765.f63598;
                l.RunnableC0642 runnableC0642 = c19404.f67302;
                if (runnableC0642 != null) {
                    runnableC0642.run();
                } else {
                    l.AbstractC7913.m14635(c19404.f67315);
                }
                synchronized (this) {
                    m21893 = m21893(c18765.f63597);
                }
                return m21893;
            }
            return m21893(m21887);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m21886(java.lang.String str, java.lang.String str2) {
        return l.C12385.m20281(str, str2, true, "warning", null, null);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m21895() {
        long elapsedRealtime = android.os.SystemClock.elapsedRealtime();
        java.util.Iterator it = this.f46224.values().iterator();
        while (it.hasNext()) {
            l.C12301 c12301 = (l.C12301) it.next();
            if (c12301.f41838 == null) {
                long j = c12301.f41835;
                if (j >= 0 && elapsedRealtime - j >= 600000) {
                    it.remove();
                } else if (elapsedRealtime >= c12301.f41828 && ("ready".equals(c12301.f41836) || (!c12301.f41834 && ("completed".equals(c12301.f41836) || com.alipay.sdk.m.y.k.j.equals(c12301.f41836))))) {
                    c12301.f41836 = "expired";
                    c12301.f41835 = android.os.SystemClock.elapsedRealtime();
                }
            }
        }
    }

    @Override // java.io.Closeable, java.lang.AutoCloseable
    public final void close() {
        java.util.ArrayList arrayList = new java.util.ArrayList();
        synchronized (this) {
            this.f46223 = true;
            java.util.concurrent.ScheduledExecutorService scheduledExecutorService = this.f46225;
            if (scheduledExecutorService != null) {
                scheduledExecutorService.shutdownNow();
            }
            for (l.C12301 c12301 : this.f46224.values()) {
                if (c12301.f41838 != null && !"publishing".equals(c12301.f41836)) {
                    l.C18765 c18765 = c12301.f41838;
                    c18765.f63601 = "TRANSFER_CANCELLED";
                    c18765.f63600.interrupt();
                    arrayList.add(c12301.f41838);
                }
            }
            this.f46224.clear();
        }
        java.util.Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            l.C19404 c19404 = ((l.C18765) it.next()).f63598;
            l.RunnableC0642 runnableC0642 = c19404.f67302;
            if (runnableC0642 != null) {
                runnableC0642.run();
            } else {
                l.AbstractC7913.m14635(c19404.f67315);
            }
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static bin.mt.json.JSONObject m21885(l.C12385 c12385) {
        bin.mt.json.JSONObject jSONObject = c12385.f42057;
        bin.mt.json.JSONObject object = bin.mt.json.JSON.object();
        bin.mt.json.JSONValue jSONValue = jSONObject.get("changed");
        if (jSONValue == null) {
            jSONValue = bin.mt.json.JSON.NULL;
        }
        bin.mt.json.JSONObject add = object.add("changed", jSONValue);
        bin.mt.json.JSONValue jSONValue2 = jSONObject.get("stateKnown");
        if (jSONValue2 == null) {
            jSONValue2 = bin.mt.json.JSON.NULL;
        }
        return l.C2329.m5279(c12385, add.add("stateKnown", jSONValue2).add("warnings", jSONObject.getJSONArray("warnings") == null ? bin.mt.json.JSON.array() : new bin.mt.json.JSONArray(jSONObject.getJSONArray("warnings"))), bin.mt.json.JSON.array());
    }
}
