package l;
/* compiled from: J7AM */
/* renamed from: l.ۡ֫᩻  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class C8731 {

    /* renamed from: ܽ  reason: not valid java name and contains not printable characters */
    public static final java.util.concurrent.locks.ReentrantLock f30170 = new java.util.concurrent.locks.ReentrantLock(true);

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public final l.C11814 f30171;

    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final l.C13040 f30172;

    /* renamed from: ۘ  reason: not valid java name and contains not printable characters */
    public final l.C0935 f30173;

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public volatile boolean f30174;

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C0112 f30175;

    /* renamed from: ۠  reason: not valid java name and contains not printable characters */
    public final l.C3301 f30176;

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public final l.C20942 f30177;

    /* renamed from: ۧ  reason: not valid java name and contains not printable characters */
    public final l.C24025 f30178;

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.C16250 f30179;

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final l.C22821 f30180;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.InterfaceC21934 f30181;

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public final l.C4421 f30182;

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public final l.C2266 f30183;

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public final l.C5071 f30184;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m15543(l.AbstractC11165 abstractC11165) {
        new l.C10061(l.C5097.f18052).m17186(abstractC11165);
        try {
            l.EnumC10447 enumC10447 = abstractC11165.mo6743().mo18194().f50283;
            if (enumC10447 == l.EnumC10447.MISSING) {
                throw l.C12385.m20276("PATH_NOT_FOUND", "Path does not exist");
            }
            if (enumC10447 == l.EnumC10447.REGULAR) {
                return;
            }
            throw l.C12385.m20275("PATH_NOT_FILE", "APK source must be a regular file: " + enumC10447.name());
        } catch (l.C15474 e) {
            l.EnumC16910 enumC16910 = l.EnumC16910.PERMISSION_DENIED;
            l.EnumC16910 enumC169102 = e.f52732;
            java.lang.String str = enumC169102 == enumC16910 ? "FILE_ACCESS_DENIED" : "PATH_READ_FAILED";
            throw l.C12385.m20276(str, "Cannot access APK source: " + enumC169102.name());
        }
    }

    /* JADX WARN: Type inference failed for: r0v1, types: [l.ܶܳ֡, java.lang.Object] */
    /* JADX WARN: Type inference failed for: r0v9, types: [l.᩸ۧ᩻, java.lang.Object] */
    /* JADX WARN: Type inference failed for: r2v0, types: [l.ۤ֫᩻, java.lang.Object] */
    /* JADX WARN: Type inference failed for: r7v0, types: [java.lang.Object, l.ܿܺ᩻] */
    /* JADX WARN: Type inference failed for: r8v0, types: [l.ᩳܽ᩻, java.lang.Object] */
    public C8731() {
        l.C0935 c0935 = new l.C0935();
        ?? obj = new java.lang.Object();
        ?? obj2 = new java.lang.Object();
        this.f30184 = new l.C5071(8, this);
        this.f30173 = c0935;
        ?? obj3 = new java.lang.Object();
        ?? obj4 = new java.lang.Object();
        l.C10589 c10589 = new l.C10589();
        l.C16250 c16250 = new l.C16250(obj4, c10589, obj);
        this.f30179 = c16250;
        l.C13040 c13040 = new l.C13040(c0935, obj);
        this.f30172 = c13040;
        l.C22821 c22821 = new l.C22821(obj4, obj3, new l.C5071(8, this));
        this.f30180 = c22821;
        obj4.f62850 = c22821;
        this.f30177 = new l.C20942(c0935, obj, c13040, c22821, c10589);
        this.f30175 = new l.C0112(c0935);
        this.f30183 = new l.C2266(c0935, obj4, c16250, c10589);
        this.f30182 = new l.C4421(c16250, c10589);
        this.f30176 = new l.C3301(obj4, c16250, c10589, obj2);
        this.f30178 = new l.C24025(obj4, c16250);
        this.f30171 = new l.C11814(c16250, c10589);
        l.AbstractC22336.m32446();
        this.f30181 = new java.lang.Object();
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final l.C16017 m15544(java.lang.String str) {
        m15538();
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        l.C22906.m32999(reentrantLock);
        try {
            m15555();
            l.C15194 m30787 = this.f30177.m30787(str);
            this.f30176.getClass();
            java.lang.String str2 = m30787.f51912;
            l.C17791 c17791 = m30787.f51932;
            boolean z = c17791.f60408;
            boolean z2 = false;
            boolean z3 = z && c17791.f60406 > 0;
            if (z && c17791.f60407 > 0) {
                z2 = true;
            }
            return new l.C16017(str2, z3, z2, m30787.f51927.f4683);
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final void m15547(java.lang.String str) {
        m15538();
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        l.C22906.m32999(reentrantLock);
        try {
            m15555();
            this.f30177.m30787(str);
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final int m15548(java.lang.String str, java.lang.String str2) {
        m15538();
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        l.C22906.m32999(reentrantLock);
        try {
            m15555();
            return this.f30179.m25103(this.f30177.m30787(str), str2);
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.lang.Object m15549(java.lang.String str, java.lang.String str2, java.lang.String str3, l.InterfaceC1548 interfaceC1548) {
        m15538();
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        l.C22906.m32999(reentrantLock);
        try {
            m15555();
            int m25103 = this.f30179.m25103(this.f30177.m30787(str), str2);
            if (str3 != null) {
                l.C10441.m17786(m25103, str3, str, str2);
            }
            return interfaceC1548.mo3630(m25103);
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.lang.Object m15550(java.lang.String str, l.InterfaceC12322 interfaceC12322) {
        m15538();
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        l.C22906.m32999(reentrantLock);
        try {
            m15555();
            return interfaceC12322.mo1512(this.f30177.m30787(str), this.f30179);
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.lang.Object m15551(java.lang.String str, l.InterfaceC13758 interfaceC13758) {
        m15538();
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        l.C22906.m32999(reentrantLock);
        try {
            m15555();
            return interfaceC13758.mo7604(this.f30177.m30787(str), this.f30179);
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.lang.Object m15553(l.InterfaceC18786 interfaceC18786) {
        m15538();
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        l.C22906.m32999(reentrantLock);
        try {
            m15555();
            return interfaceC18786.run();
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final java.lang.Object m15552(l.C18391 c18391) {
        m15538();
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        l.C22906.m32999(reentrantLock);
        try {
            m15555();
            return c18391.m27935();
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public static void m15538() {
        try {
            l.AbstractC22336.m32446().mo4717();
        } catch (java.lang.InterruptedException unused) {
            java.lang.Thread.currentThread().interrupt();
            throw l.C12385.m20275("MCP_SERVER_STOPPING", "MCP server is stopping");
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m15555() {
        if (this.f30174 && f30170.getHoldCount() == 1) {
            throw l.C12385.m20275("MCP_SERVER_STOPPING", "MCP server is stopping");
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m15542(l.C3977 c3977, java.util.function.Supplier supplier) {
        l.C20942 c20942;
        l.C15194 m30789;
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        reentrantLock.lock();
        try {
            l.C8731 c8731 = (l.C8731) supplier.get();
            if (c8731 != null) {
                c8731.f30177.m30791(c3977.f14537);
            }
            new l.C0935();
            l.C0935.m2185(c3977.f14540);
            l.C18301.m27825();
            if (c8731 != null && (m30789 = (c20942 = c8731.f30177).m30789(c3977.f14537)) != null) {
                m30789.f51931 = true;
                c20942.f72087.m32912(m30789);
            }
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m15541(l.C12385 c12385, java.lang.String str, java.lang.String str2, java.lang.String str3) {
        if ("EDIT_SESSION_STORAGE_FAILED".equals(c12385.f42061)) {
            return l.C12385.m20281(c12385.f42061, "Edit session storage failed.", false, c12385.f42062, bin.mt.json.JSON.array(), bin.mt.json.JSON.object().add("workspaceId", str).add("editSessionId", str2 == null ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(str2)).add("entryName", str3).add("backendReason", c12385.f42057.getString("backendReason", "workspace_storage_failure")));
        }
        return c12385;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m15556(java.lang.String str) {
        try {
            java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
            l.C22906.m32999(reentrantLock);
            if (!this.f30174) {
                l.C15194 c15194 = (l.C15194) this.f30177.f72085.get(str);
                c15194 = (c15194 == null || c15194.f51931) ? null : null;
                if (c15194 != null && !c15194.f51931 && !c15194.f51913) {
                    this.f30180.m32918(c15194);
                }
            }
            reentrantLock.unlock();
        } catch (java.lang.Exception e) {
            l.C15222.m23860("MT MCP smali cache activation failed, workspaceId=" + str, e);
        }
    }

    /* JADX WARN: Type inference failed for: r1v2, types: [java.lang.Object, l.ܰܽ᩻] */
    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final l.InterfaceC14201 m15546() {
        final l.C22821 c22821 = this.f30180;
        synchronized (c22821.f77748) {
            if (c22821.f77743) {
                return new java.lang.Object();
            }
            c22821.f77732++;
            boolean z = false;
            while (true) {
                int i = c22821.f77744;
                if (i <= 0 || c22821.f77738 >= i) {
                    break;
                }
                try {
                    c22821.f77748.wait();
                } catch (java.lang.InterruptedException unused) {
                    z = true;
                }
            }
            if (z) {
                java.lang.Thread.currentThread().interrupt();
            }
            return new l.InterfaceC14201() { // from class: l.᩺ܽ᩻
                @Override // java.lang.AutoCloseable
                public final void close() {
                    java.lang.Thread[] threadArr;
                    l.C22821 c228212 = l.C22821.this;
                    synchronized (c228212.f77748) {
                        int i2 = c228212.f77732;
                        if (i2 > 0) {
                            c228212.f77732 = i2 - 1;
                        }
                        threadArr = null;
                        if (c228212.f77732 == 0) {
                            l.C15194 c15194 = c228212.f77735;
                            if (c15194 != null) {
                                l.C15194 c151942 = c228212.f77736;
                                if (!(c151942 != null)) {
                                    c228212.f77735 = null;
                                    threadArr = c228212.m32917(c15194);
                                } else if (c15194 == c151942) {
                                    c228212.f77735 = null;
                                } else {
                                    c228212.f77741 = true;
                                    c228212.f77746 = true;
                                }
                            }
                            c228212.f77748.notifyAll();
                        }
                    }
                    c228212.m32914(threadArr);
                }
            };
        }
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final void m15545() {
        boolean z;
        l.C22821 c22821 = this.f30180;
        synchronized (c22821.f77748) {
            c22821.f77743 = true;
            c22821.f77741 = true;
            c22821.f77746 = true;
            c22821.f77735 = null;
            c22821.f77732 = 0;
            c22821.f77748.notifyAll();
            z = false;
            while (true) {
                if (!(c22821.f77736 != null)) {
                    break;
                }
                try {
                    c22821.f77748.wait();
                } catch (java.lang.InterruptedException unused) {
                    z = true;
                }
            }
        }
        if (z) {
            java.lang.Thread.currentThread().interrupt();
        }
        l.C20942 c20942 = this.f30177;
        l.C24189.requireNonNull(c20942);
        java.util.concurrent.locks.ReentrantLock reentrantLock = f30170;
        reentrantLock.lock();
        try {
            for (l.C15194 c15194 : c20942.f72085.values()) {
                c15194.m23834();
            }
        } finally {
            reentrantLock.unlock();
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m15540(l.C12385 c12385, java.lang.String str, java.lang.Boolean bool) {
        return l.C12385.m20281(c12385.f42061, c12385.getMessage(), false, c12385.f42062, bin.mt.json.JSON.array(), new bin.mt.json.JSONObject(c12385.f42057).put("workspaceId", str).put("temporary", bool == null ? bin.mt.json.JSON.NULL : bin.mt.json.JSON.value(bool.booleanValue())));
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C12385 m15539(l.C12385 c12385) {
        bin.mt.json.JSONArray jSONArray = new bin.mt.json.JSONArray(c12385.f42059);
        jSONArray.add(l.C14647.m23066("mt_apk_list_available_apks", "inspect", "List APK targets that mt_apk_workspace_open can open", bin.mt.json.JSON.object().add("prefix", "").add("limit", 50).put("cursor", "")));
        if (!c12385.f42058) {
            return l.C12385.m20281(c12385.f42061, c12385.getMessage(), false, c12385.f42062, jSONArray, c12385.f42057);
        }
        return l.C12385.m20281(c12385.f42061, c12385.getMessage(), true, c12385.f42062, jSONArray, c12385.f42057);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final l.C5962 m15554(l.C15194 c15194) {
        java.lang.String str = c15194.f51912;
        boolean z = c15194.f51913;
        java.lang.String str2 = c15194.f51934;
        if (str2 == null || str2.isEmpty() || str2.endsWith("/")) {
            str2 = null;
        } else {
            int lastIndexOf = str2.lastIndexOf(47);
            if (lastIndexOf >= 0) {
                str2 = str2.substring(lastIndexOf + 1);
            }
        }
        java.lang.String str3 = str2;
        l.AbstractC11165 m23831 = c15194.m23831();
        this.f30172.getClass();
        try {
            java.io.InputStream mo6762 = m23831.mo6762();
            int i = 65536;
            l.C18907 c18907 = new l.C18907(65536);
            byte[] bArr = new byte[8192];
            while (i > 0) {
                int read = mo6762.read(bArr, 0, java.lang.Math.min(8192, i));
                if (read == -1) {
                    break;
                }
                c18907.write(bArr, 0, read);
                i -= read;
            }
            byte[] bArr2 = c18907.f64020;
            int i2 = c18907.f64021;
            java.security.MessageDigest m4099 = l.C1782.m4099();
            m4099.update(bArr2, 0, i2);
            l.C1782.m4102(m4099.digest());
            if (mo6762 != null) {
                mo6762.close();
            }
        } catch (java.lang.Exception unused) {
        }
        java.util.ArrayList arrayList = c15194.f51908;
        java.util.ArrayList arrayList2 = c15194.f51911;
        l.C5413 c5413 = c15194.f51928;
        l.C17791 c17791 = c15194.f51932;
        l.C1273 c1273 = c15194.f51927;
        java.util.Iterator it = arrayList.iterator();
        int i3 = 0;
        while (it.hasNext()) {
            if (((l.C23814) it.next()).f81838.toLowerCase(java.util.Locale.ROOT).endsWith(".xml")) {
                i3++;
            }
        }
        l.C17791 c177912 = c15194.f51932;
        boolean z2 = c177912.f60408;
        return new l.C5962(str, z, str3, arrayList, arrayList2, c5413, c17791, c1273, i3, z2 && c177912.f60406 > 0, z2 && c177912.f60407 > 0, l.C9766.m16708(c15194.m23831()));
    }
}
