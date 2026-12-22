package l;
/* compiled from: A6XJ */
/* renamed from: l.ۢۘ᩻  reason: contains not printable characters */
/* loaded from: classes.dex */
public class ServiceC9512 extends android.app.Service {

    /* renamed from: ۙ  reason: not valid java name and contains not printable characters */
    public static l.ServiceC9512 f32422;

    /* renamed from: ᩷  reason: not valid java name and contains not printable characters */
    public static volatile l.C7485 f32423;

    /* renamed from: ᩹  reason: not valid java name and contains not printable characters */
    public static volatile boolean f32424;

    /* renamed from: ֫  reason: not valid java name and contains not printable characters */
    public java.util.concurrent.ScheduledExecutorService f32425;

    /* renamed from: ۚ  reason: not valid java name and contains not printable characters */
    public android.os.PowerManager.WakeLock f32426;

    /* renamed from: ۡ  reason: not valid java name and contains not printable characters */
    public android.net.wifi.WifiManager.WifiLock f32427;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public boolean f32428;

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public l.C19780 f32429;

    /* renamed from: ᩺  reason: not valid java name and contains not printable characters */
    public l.C23094 f32430;

    @Override // android.app.Service
    public final android.os.IBinder onBind(android.content.Intent intent) {
        return null;
    }

    /* JADX WARN: Type inference failed for: r1v2, types: [java.lang.Object, java.util.concurrent.ThreadFactory] */
    /* renamed from: ۗ  reason: not valid java name and contains not printable characters */
    public final synchronized void m16443() {
        java.util.concurrent.ScheduledExecutorService scheduledExecutorService = this.f32425;
        if (scheduledExecutorService == null || scheduledExecutorService.isShutdown()) {
            java.util.concurrent.ScheduledExecutorService newSingleThreadScheduledExecutor = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(new java.lang.Object());
            this.f32425 = newSingleThreadScheduledExecutor;
            newSingleThreadScheduledExecutor.scheduleWithFixedDelay(new l.RunnableC15762(9, this), 0L, net.zetetic.database.sqlcipher.SQLiteConnectionPool.CONNECTION_POOL_BUSY_MILLIS, java.util.concurrent.TimeUnit.MILLISECONDS);
        }
    }

    /* renamed from: ᩵  reason: not valid java name and contains not printable characters */
    public static boolean m16441() {
        l.C7485 c7485 = f32423;
        return (f32424 || c7485 == null || !c7485.m14641()) ? false : true;
    }

    /* renamed from: ֡  reason: not valid java name and contains not printable characters */
    public static void m16438() {
        android.app.Application m26650 = l.C17388.m26650();
        l.C21999.m32144(m26650, new android.content.Intent(m26650, l.ServiceC9512.class));
    }

    /* renamed from: ۢ  reason: not valid java name and contains not printable characters */
    public static void m16439() {
        if (m16441()) {
            android.app.Application m26650 = l.C17388.m26650();
            m26650.startService(new android.content.Intent(m26650, l.ServiceC9512.class).setAction("bin.mt.mcp.ACTION_REFRESH_FLOAT_WINDOW"));
        }
    }

    /* renamed from: ᩶  reason: not valid java name and contains not printable characters */
    public static int m16442() {
        l.C7485 c7485 = f32423;
        if (c7485 == null || !c7485.m14641()) {
            return l.C15257.f52083;
        }
        return c7485.f25790;
    }

    @Override // android.app.Service
    public final void onCreate() {
        super.onCreate();
        setTheme(l.C22904.m32990().f73676);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            ((android.app.NotificationManager) getSystemService("notification")).createNotificationChannel(new android.app.NotificationChannel("MT_APK_MCP", getString(bin.mt.plus.R.string.MT_Protector_res_0x7f1305f3), 3));
        }
        l.C12320.m20208(this, 1008, m16447(), -1);
        l.RunnableC6639 runnableC6639 = new l.RunnableC6639(0, this);
        this.f32430 = new l.C23094(this, runnableC6639, runnableC6639);
    }

    @Override // android.app.Service
    public final int onStartCommand(android.content.Intent intent, int i, int i2) {
        l.C7485 c7485;
        l.C12320.m20208(this, 1008, m16447(), -1);
        if (intent != null && "bin.mt.mcp.ACTION_STOP".equals(intent.getAction())) {
            stopSelf();
            return 2;
        } else if (intent != null && "bin.mt.mcp.ACTION_REFRESH_FLOAT_WINDOW".equals(intent.getAction())) {
            if (m16441()) {
                m16449();
                return 1;
            }
            stopSelf();
            return 2;
        } else if (f32424) {
            f32422 = this;
            return 1;
        } else if (m16441()) {
            try {
                m16445();
                m16449();
                m16443();
                l.C17388.m26669(new android.content.Intent("bin.mt.mcp.ACTION_STARTED"));
                return 1;
            } catch (java.lang.Exception e) {
                m16446();
                m16440(e);
                stopSelf();
                return 2;
            }
        } else {
            l.C7485 c74852 = f32423;
            if (c74852 != null && !c74852.m14641() && (c7485 = f32423) != null && !f32424) {
                f32424 = true;
                new java.lang.Thread(new l.RunnableC18130(0, c7485), "MT MCP Stop").start();
            }
            if (f32424) {
                f32422 = this;
                return 1;
            }
            try {
                l.AbstractC11165 m23887 = l.C15257.m23887();
                if (!m23887.mo6729()) {
                    try {
                        m23887.m18826();
                        l.C18301.m27825();
                    } catch (java.lang.Exception unused) {
                    }
                }
                l.C7485 c74853 = new l.C7485(l.C15257.f52083);
                f32423 = c74853;
                c74853.m14640();
                m16445();
                m16449();
                l.C12320.m20208(this, 1008, m16447(), -1);
                m16443();
                l.C17388.m26669(new android.content.Intent("bin.mt.mcp.ACTION_STARTED"));
                java.util.concurrent.ExecutorService executorService = l.C2627.f9166;
                executorService.execute(new l.RunnableC23306(1));
                executorService.execute(new l.RunnableC3047(0));
                return 1;
            } catch (java.lang.Exception e2) {
                m16446();
                m16440(e2);
                stopSelf();
                return 2;
            }
        }
    }

    @Override // android.app.Service
    public final void onDestroy() {
        l.C15222.m23858("MT MCP service onDestroy");
        this.f32428 = true;
        l.C23094 c23094 = this.f32430;
        if (c23094 != null) {
            c23094.m33316();
            this.f32430 = null;
        }
        if (f32422 == this) {
            f32422 = null;
        }
        m16446();
        l.C12320.m20206(this, 1008);
        if (!f32424) {
            l.C17388.m26669(new android.content.Intent("bin.mt.mcp.ACTION_STOPPED"));
        }
        super.onDestroy();
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final void m16446() {
        synchronized (this) {
            java.util.concurrent.ScheduledExecutorService scheduledExecutorService = this.f32425;
            this.f32425 = null;
            if (scheduledExecutorService != null) {
                scheduledExecutorService.shutdownNow();
            }
        }
        m16444();
        l.C7485 c7485 = f32423;
        if (c7485 != null && !f32424) {
            f32424 = true;
            new java.lang.Thread(new l.RunnableC18130(0, c7485), "MT MCP Stop").start();
        }
        android.net.wifi.WifiManager.WifiLock wifiLock = this.f32427;
        if (wifiLock != null) {
            if (wifiLock.isHeld()) {
                this.f32427.release();
            }
            this.f32427 = null;
        }
        android.os.PowerManager.WakeLock wakeLock = this.f32426;
        if (wakeLock != null) {
            if (wakeLock.isHeld()) {
                this.f32426.release();
            }
            this.f32426 = null;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:59:0x00ee  */
    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public final void m16448() {
        /*
            Method dump skipped, instructions count: 418
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.ServiceC9512.m16448():void");
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final void m16445() {
        android.os.PowerManager.WakeLock wakeLock = this.f32426;
        if (wakeLock == null || !wakeLock.isHeld()) {
            this.f32426 = null;
            android.os.PowerManager.WakeLock newWakeLock = ((android.os.PowerManager) getSystemService("power")).newWakeLock(1, getPackageName() + ":Mcp");
            this.f32426 = newWakeLock;
            newWakeLock.setReferenceCounted(false);
            this.f32426.acquire();
        }
        android.net.wifi.WifiManager.WifiLock wifiLock = this.f32427;
        if (wifiLock == null || !wifiLock.isHeld()) {
            this.f32427 = null;
            android.net.wifi.WifiManager.WifiLock createWifiLock = ((android.net.wifi.WifiManager) getApplicationContext().getSystemService("wifi")).createWifiLock(3, getPackageName() + ":Mcp");
            this.f32427 = createWifiLock;
            createWifiLock.setReferenceCounted(false);
            this.f32427.acquire();
        }
    }

    /* renamed from: ᩻  reason: not valid java name and contains not printable characters */
    public final void m16449() {
        if (!m16441() || !l.C15257.f52087) {
            m16444();
            return;
        }
        try {
            if (!l.C8844.m15676(this)) {
                m16444();
                return;
            }
            if (this.f32429 == null) {
                l.C19780 m29508 = l.C19780.m29508(this, "mcp");
                m29508.setImageDrawable(l.C9440.m16373(getResources(), bin.mt.plus.R.drawable.MT_Protector_res_0x7f08014d, getTheme()));
                m29508.setOnClickListener(new l.View$OnClickListenerC5920(0, this));
                this.f32429 = m29508;
            }
            int m23894 = l.C15257.m23894(getApplicationContext(), l.C15257.m23893(l.ApplicationC17431.f59466.getInt("amfbc", 0)));
            this.f32429.setBackgroundTintList(android.content.res.ColorStateList.valueOf(m23894));
            this.f32429.setImageTintList(android.content.res.ColorStateList.valueOf(l.C2500.m5518(m23894) > 220 ? -12895429 : -1));
            if (this.f32429.m29510()) {
                this.f32429.show();
            } else {
                this.f32429.m29513();
            }
        } catch (java.lang.RuntimeException e) {
            l.C15222.m23860("Failed to show MT MCP floating window", e);
            m16444();
        }
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final void m16444() {
        l.C19780 c19780 = this.f32429;
        if (c19780 == null) {
            return;
        }
        try {
            if (c19780.getParent() != null) {
                c19780.f68478.removeView(c19780);
            }
            this.f32429 = null;
        } catch (java.lang.RuntimeException e) {
            l.C15222.m23860("Failed to remove MT MCP floating window", e);
        }
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static void m16440(java.lang.Exception exc) {
        java.lang.String obj;
        android.content.Intent intent = new android.content.Intent("bin.mt.mcp.ACTION_FAILED_TO_START");
        if (exc instanceof java.net.BindException) {
            obj = l.C17388.m26664((int) bin.mt.plus.R.string.MT_Protector_res_0x7f130bc0, java.lang.Integer.valueOf(l.C15257.f52083));
        } else {
            obj = exc.getMessage() == null ? exc.toString() : exc.getMessage();
        }
        intent.putExtra(com.umeng.analytics.pro.d.O, obj);
        l.C17388.m26669(intent);
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final l.C16209 m16447() {
        android.content.Intent intent = new android.content.Intent(this, l.ActivityC15128.class);
        android.content.Intent action = new android.content.Intent(this, l.ServiceC9512.class).setAction("bin.mt.mcp.ACTION_STOP");
        int m16442 = m16442();
        l.C16209 c16209 = new l.C16209(this, "MT_APK_MCP");
        c16209.f55168.icon = bin.mt.plus.R.drawable.MT_Protector_res_0x7f080159;
        c16209.f55161 = l.C16209.m24906(getString(bin.mt.plus.R.string.MT_Protector_res_0x7f1305f3));
        c16209.f55176 = android.app.PendingIntent.getActivity(this, 0, intent, 201326592);
        c16209.m24909(2, true);
        c16209.f55174 = false;
        c16209.m24908(17301533, getString(bin.mt.plus.R.string.MT_Protector_res_0x7f130d42), android.app.PendingIntent.getService(this, 1, action, 201326592));
        l.C20319.m30143(c16209, l.C14698.m23149(m16442), l.C14698.m23147(m16442, "127.0.0.1"), null);
        return c16209;
    }
}
