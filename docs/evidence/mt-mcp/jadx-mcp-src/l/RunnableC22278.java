package l;
/* compiled from: 27BS */
/* renamed from: l.᩸᩺ۛ  reason: contains not printable characters */
/* loaded from: classes2.dex */
public final class RunnableC22278 implements java.lang.Runnable {

    /* renamed from: ֫  reason: not valid java name and contains not printable characters */
    public final /* synthetic */ l.AbstractC7913 f76067;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public java.io.IOException f76068;

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public boolean f76069 = false;

    public RunnableC22278(l.AbstractC7913 abstractC7913) {
        this.f76067 = abstractC7913;
    }

    @Override // java.lang.Runnable
    public final void run() {
        java.net.InetSocketAddress inetSocketAddress;
        try {
            try {
                java.net.ServerSocket serverSocket = this.f76067.f26989;
                if (this.f76067.f26988 != null) {
                    l.AbstractC7913 abstractC7913 = this.f76067;
                    inetSocketAddress = new java.net.InetSocketAddress(abstractC7913.f26988, abstractC7913.f26987);
                } else {
                    inetSocketAddress = new java.net.InetSocketAddress(this.f76067.f26987);
                }
                serverSocket.bind(inetSocketAddress);
                this.f76069 = true;
                do {
                    try {
                        java.net.Socket accept = this.f76067.f26989.accept();
                        accept.setSoTimeout(com.alipay.sdk.app.OpenAuthTask.Duplex);
                        java.io.InputStream inputStream = accept.getInputStream();
                        l.AbstractC7913 abstractC79132 = this.f76067;
                        abstractC79132.f26990.mo1835(new l.RunnableC8631(abstractC79132, inputStream, accept));
                    } catch (java.io.IOException e) {
                        l.AbstractC7913.f26981.log(java.util.logging.Level.FINE, "Communication with the client broken", (java.lang.Throwable) e);
                    }
                } while (!this.f76067.f26989.isClosed());
            } catch (java.io.IOException e2) {
                this.f76068 = e2;
            }
        } catch (java.lang.Throwable th) {
            l.C15222.m23860("NanoHTTPD listener thread failed: port=" + this.f76067.f26987 + ", listeningPort=" + this.f76067.m14642(), th);
            if (th instanceof java.lang.Error) {
                throw ((java.lang.Error) th);
            }
            if (th instanceof java.lang.RuntimeException) {
                throw th;
            }
            throw new java.lang.RuntimeException(th);
        }
    }
}
