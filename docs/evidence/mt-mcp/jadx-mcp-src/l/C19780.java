package l;
/* compiled from: I5VL */
/* renamed from: l.᩵ۨ֡  reason: contains not printable characters */
/* loaded from: classes2.dex */
public class C19780 extends com.google.android.material.floatingactionbutton.FloatingActionButton {

    /* renamed from: ܽᩳ  reason: not valid java name and contains not printable characters */
    public static final /* synthetic */ int f68473 = 0;

    /* renamed from: ֡ᩳ  reason: not valid java name and contains not printable characters */
    public final float f68474;

    /* renamed from: ֨  reason: not valid java name and contains not printable characters */
    public int f68475;

    /* renamed from: ֫  reason: not valid java name and contains not printable characters */
    public float f68476;

    /* renamed from: ۗᩳ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f68477;

    /* renamed from: ۘᩳ  reason: not valid java name and contains not printable characters */
    public final android.view.WindowManager f68478;

    /* renamed from: ۙ  reason: not valid java name and contains not printable characters */
    public final l.HandlerC17198 f68479;

    /* renamed from: ۚ  reason: not valid java name and contains not printable characters */
    public android.animation.ValueAnimator f68480;

    /* renamed from: ۛᩳ  reason: not valid java name and contains not printable characters */
    public float f68481;

    /* renamed from: ۜᩳ  reason: not valid java name and contains not printable characters */
    public float f68482;

    /* renamed from: ۟  reason: not valid java name and contains not printable characters */
    public int f68483;

    /* renamed from: ۠ᩳ  reason: not valid java name and contains not printable characters */
    public final android.view.VelocityTracker f68484;

    /* renamed from: ۡ  reason: not valid java name and contains not printable characters */
    public boolean f68485;

    /* renamed from: ۢᩳ  reason: not valid java name and contains not printable characters */
    public final float f68486;

    /* renamed from: ۧᩳ  reason: not valid java name and contains not printable characters */
    public final int f68487;

    /* renamed from: ۨᩳ  reason: not valid java name and contains not printable characters */
    public boolean f68488;

    /* renamed from: ۫  reason: not valid java name and contains not printable characters */
    public boolean f68489;

    /* renamed from: ܰ  reason: not valid java name and contains not printable characters */
    public float f68490;

    /* renamed from: ܿᩳ  reason: not valid java name and contains not printable characters */
    public final java.lang.String f68491;

    /* renamed from: ᩳᩳ  reason: not valid java name and contains not printable characters */
    public final android.graphics.Point f68492;

    /* renamed from: ᩵ᩳ  reason: not valid java name and contains not printable characters */
    public android.animation.AnimatorSet f68493;

    /* renamed from: ᩶ᩳ  reason: not valid java name and contains not printable characters */
    public boolean f68494;

    /* renamed from: ᩷  reason: not valid java name and contains not printable characters */
    public final int f68495;

    /* renamed from: ᩸  reason: not valid java name and contains not printable characters */
    public android.view.WindowManager.LayoutParams f68496;

    /* renamed from: ᩹  reason: not valid java name and contains not printable characters */
    public float f68497;

    /* renamed from: ᩺  reason: not valid java name and contains not printable characters */
    public boolean f68498;

    /* renamed from: ᩻ᩳ  reason: not valid java name and contains not printable characters */
    public boolean f68499;

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static int m29507(float f, int i) {
        if (f < 0.0f) {
            f = 0.0f;
        } else {
            float f2 = i;
            if (f > f2) {
                f = f2;
            }
        }
        return (int) f;
    }

    /* JADX WARN: Type inference failed for: r2v0, types: [l.ۧ᩷᩵, java.lang.Object] */
    public C19780(android.content.Context context, java.lang.String str, android.view.WindowManager windowManager, int i) {
        super(context);
        android.graphics.Point point = new android.graphics.Point();
        this.f68492 = point;
        this.f68497 = 1.0f;
        this.f68479 = new l.HandlerC17198(this, new java.lang.Object());
        this.f68484 = android.view.VelocityTracker.obtain();
        this.f68491 = "fbpx:".concat(str);
        this.f68477 = "fbpy:".concat(str);
        this.f68478 = windowManager;
        this.f68487 = i;
        l.C24189.requireNonNull(windowManager);
        windowManager.getDefaultDisplay().getSize(point);
        android.view.ViewConfiguration viewConfiguration = android.view.ViewConfiguration.get(context);
        float scaledTouchSlop = viewConfiguration.getScaledTouchSlop();
        this.f68474 = scaledTouchSlop * scaledTouchSlop;
        this.f68495 = viewConfiguration.getScaledMaximumFlingVelocity();
        this.f68486 = viewConfiguration.getScaledMinimumFlingVelocity() * 8;
        setCompatElevation(0.0f);
        setAlpha(0.85f);
        setSize(1);
    }

    /* renamed from: ۜ  reason: not valid java name and contains not printable characters */
    public final boolean m29510() {
        return this.f68489 || getParent() != null;
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public static l.C19780 m29508(android.app.Service service, java.lang.String str) {
        return new l.C19780(service, str, (android.view.WindowManager) service.getApplicationContext().getSystemService("window"), android.os.Build.VERSION.SDK_INT >= 26 ? 2038 : 2003);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m29514(float f) {
        if (f < 0.0f || f > 1.0f || java.lang.Float.isNaN(f)) {
            throw new java.lang.IllegalArgumentException("Opacity must be between 0 and 1");
        }
        android.animation.AnimatorSet animatorSet = this.f68493;
        if (animatorSet != null) {
            animatorSet.cancel();
            this.f68493 = null;
        }
        this.f68497 = f;
        setAlpha((this.f68494 ? 0.35f : 0.8f) * f);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m29513() {
        if (this.f68496 == null) {
            android.view.WindowManager.LayoutParams layoutParams = new android.view.WindowManager.LayoutParams();
            this.f68496 = layoutParams;
            layoutParams.type = this.f68487;
            layoutParams.format = 1;
            layoutParams.gravity = 8388659;
            layoutParams.flags = 40;
            layoutParams.width = -2;
            layoutParams.height = -2;
        }
        android.graphics.Point point = this.f68492;
        measure(android.view.View.MeasureSpec.makeMeasureSpec(point.x, Integer.MIN_VALUE), android.view.View.MeasureSpec.makeMeasureSpec(point.y, Integer.MIN_VALUE));
        this.f68482 = l.ApplicationC17431.f59466.getFloat(this.f68491, 1.0f);
        this.f68481 = l.ApplicationC17431.f59466.getFloat(this.f68477, Float.NaN);
        m29515(getMeasuredWidth(), getMeasuredHeight());
        this.f68478.addView(this, this.f68496);
    }

    /* renamed from: ᩳ  reason: not valid java name and contains not printable characters */
    public final void m29515(int i, int i2) {
        android.graphics.Point point = this.f68492;
        int max = java.lang.Math.max(0, point.x - i);
        int max2 = java.lang.Math.max(0, point.y - i2);
        this.f68496.x = m29507(java.lang.Math.round(this.f68482 * max), max);
        this.f68496.y = m29507(java.lang.Float.isNaN(this.f68481) ? point.y / 3 : java.lang.Math.round(this.f68481 * max2), max2);
    }

    /* renamed from: ܿ  reason: not valid java name and contains not printable characters */
    public final void m29512() {
        if (!this.f68488 || this.f68496 == null) {
            return;
        }
        android.graphics.Point point = this.f68492;
        int max = java.lang.Math.max(0, point.x - getWidth());
        int max2 = java.lang.Math.max(0, point.y - getHeight());
        this.f68482 = max == 0 ? 0.0f : m29507(this.f68496.x, max) / max;
        this.f68481 = max2 != 0 ? m29507(this.f68496.y, max2) / max2 : 0.0f;
        l.ApplicationC17431.f59466.edit().putFloat(this.f68491, this.f68482).putFloat(this.f68477, this.f68481).apply();
        this.f68488 = false;
    }

    @Override // com.google.android.material.floatingactionbutton.FloatingActionButton
    public final void hide() {
        setVisibility(8);
        this.f68479.removeMessages(0);
        m29511();
    }

    @Override // com.google.android.material.floatingactionbutton.FloatingActionButton
    public final void show() {
        setVisibility(0);
        m29509();
        float alpha = getAlpha();
        setAlpha(0.0f);
        android.animation.ObjectAnimator.ofFloat(this, "alpha", 0.0f, alpha).setDuration(200L).start();
    }

    /* renamed from: ۛ  reason: not valid java name and contains not printable characters */
    public final void m29509() {
        android.animation.AnimatorSet animatorSet = this.f68493;
        if (animatorSet != null) {
            animatorSet.cancel();
            this.f68493 = null;
        }
        if (this.f68494 || getTranslationX() != 0.0f) {
            this.f68494 = false;
            setAlpha(this.f68497 * 0.8f);
            setTranslationX(0.0f);
        }
        l.HandlerC17198 handlerC17198 = this.f68479;
        handlerC17198.removeMessages(0);
        if (l.ApplicationC17431.f59466.getBoolean("floating_button_stick_to_edge", true)) {
            handlerC17198.sendEmptyMessageDelayed(0, com.alipay.sdk.m.y.c.a);
        }
    }

    /* renamed from: ۨ  reason: not valid java name and contains not printable characters */
    public final void m29511() {
        android.animation.ValueAnimator valueAnimator = this.f68480;
        if (valueAnimator != null) {
            valueAnimator.cancel();
            this.f68480 = null;
        }
        m29512();
    }

    @Override // android.view.View
    public final void onLayout(boolean z, int i, int i2, int i3, int i4) {
        if (this.f68485) {
            this.f68485 = false;
            m29515(i3 - i, i4 - i2);
            this.f68478.updateViewLayout(this, this.f68496);
        }
    }

    @Override // com.google.android.material.floatingactionbutton.FloatingActionButton, android.widget.ImageView, android.view.View
    public final void onAttachedToWindow() {
        super.onAttachedToWindow();
        this.f68489 = true;
        this.f68485 = true;
        m29509();
    }

    @Override // com.google.android.material.floatingactionbutton.FloatingActionButton, android.widget.ImageView, android.view.View
    public final void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        this.f68489 = false;
        this.f68479.removeMessages(0);
        android.animation.AnimatorSet animatorSet = this.f68493;
        if (animatorSet != null) {
            animatorSet.cancel();
            this.f68493 = null;
        }
        m29511();
    }

    @Override // android.view.View
    public final void onConfigurationChanged(android.content.res.Configuration configuration) {
        m29511();
        android.view.WindowManager windowManager = this.f68478;
        windowManager.getDefaultDisplay().getSize(this.f68492);
        if (this.f68489) {
            m29515(getWidth(), getHeight());
            windowManager.updateViewLayout(this, this.f68496);
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:17:0x0042, code lost:
        if (r0 != 3) goto L19;
     */
    @Override // com.google.android.material.floatingactionbutton.FloatingActionButton, android.view.View
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public final boolean onTouchEvent(android.view.MotionEvent r14) {
        /*
            Method dump skipped, instructions count: 386
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: l.C19780.onTouchEvent(android.view.MotionEvent):boolean");
    }
}
