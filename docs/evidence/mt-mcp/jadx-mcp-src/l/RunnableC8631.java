package l;
/* compiled from: 27BS */
/* renamed from: l.۠᩺ۛ  reason: contains not printable characters */
/* loaded from: classes4.dex */
public final class RunnableC8631 implements java.lang.Runnable {

    /* renamed from: ֫  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ l.AbstractC7913 f29967;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public final java.net.Socket f29968;

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public final java.io.InputStream f29969;

    public RunnableC8631(l.AbstractC7913 abstractC7913, java.io.InputStream inputStream, java.net.Socket socket) {
        this.f29967 = abstractC7913;
        this.f29969 = inputStream;
        this.f29968 = socket;
    }

    @Override // java.lang.Runnable
    public final void run() {
        java.lang.Throwable th;
        java.io.OutputStream outputStream;
        java.lang.Exception e;
        java.io.InputStream inputStream = this.f29969;
        l.AbstractC7913 abstractC7913 = this.f29967;
        java.net.Socket socket = this.f29968;
        try {
            try {
                outputStream = socket.getOutputStream();
                try {
                    abstractC7913.f26991.getClass();
                    l.C19404 c19404 = new l.C19404(abstractC7913, new l.C10785(), this.f29969, outputStream, socket.getInetAddress());
                    c19404.f67302 = new l.RunnableC0642(2, this);
                    while (!socket.isClosed()) {
                        c19404.m29127();
                    }
                } catch (java.lang.Exception e2) {
                    e = e2;
                    if ((!(e instanceof java.net.SocketException) || !"NanoHttpd Shutdown".equals(e.getMessage())) && !(e instanceof java.net.SocketTimeoutException)) {
                        l.AbstractC7913.f26981.log(java.util.logging.Level.SEVERE, "Communication with the client broken, or an bug in the handler code", (java.lang.Throwable) e);
                    }
                    l.AbstractC7913.m14635(outputStream);
                    l.AbstractC7913.m14635(inputStream);
                    l.AbstractC7913.m14635(socket);
                    abstractC7913.f26990.mo1837(this);
                }
            } catch (java.lang.Throwable th2) {
                th = th2;
                l.AbstractC7913.m14635((java.lang.Object) null);
                l.AbstractC7913.m14635(inputStream);
                l.AbstractC7913.m14635(socket);
                abstractC7913.f26990.mo1837(this);
                throw th;
            }
        } catch (java.lang.Exception e3) {
            outputStream = null;
            e = e3;
        } catch (java.lang.Throwable th3) {
            th = th3;
            l.AbstractC7913.m14635((java.lang.Object) null);
            l.AbstractC7913.m14635(inputStream);
            l.AbstractC7913.m14635(socket);
            abstractC7913.f26990.mo1837(this);
            throw th;
        }
        l.AbstractC7913.m14635(outputStream);
        l.AbstractC7913.m14635(inputStream);
        l.AbstractC7913.m14635(socket);
        abstractC7913.f26990.mo1837(this);
    }
}
