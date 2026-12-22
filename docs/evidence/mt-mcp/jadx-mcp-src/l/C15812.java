package l;
/* compiled from: 27BS */
/* renamed from: l.ܶ᩺ۛ  reason: contains not printable characters */
/* loaded from: classes3.dex */
public final class C15812 implements l.InterfaceC0730 {

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final java.util.List f53855 = l.C3075.m6672();

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public long f53856;

    @Override // l.InterfaceC0730
    /* renamed from: ᩳ */
    public final void mo1836() {
        java.util.Iterator it = new java.util.ArrayList(this.f53855).iterator();
        while (it.hasNext()) {
            l.RunnableC8631 runnableC8631 = (l.RunnableC8631) it.next();
            l.AbstractC7913.m14635(runnableC8631.f29969);
            l.AbstractC7913.m14635(runnableC8631.f29968);
        }
    }

    @Override // l.InterfaceC0730
    /* renamed from: ᩳ */
    public final void mo1837(l.RunnableC8631 runnableC8631) {
        this.f53855.remove(runnableC8631);
    }

    @Override // l.InterfaceC0730
    /* renamed from: ۨ */
    public final void mo1835(l.RunnableC8631 runnableC8631) {
        this.f53856++;
        java.lang.Thread thread = new java.lang.Thread(runnableC8631);
        thread.setDaemon(true);
        thread.setName("NanoHttpd Request Processor (#" + this.f53856 + com.google.android.material.motion.MotionUtils.EASING_TYPE_FORMAT_END);
        this.f53855.add(runnableC8631);
        thread.start();
    }
}
