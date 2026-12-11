package org.ungoogled.ui;

import android.content.Context;

import org.ungoogled.car.CarHubVoiceSettings;

/**
 * The quick mute tile under the zoom tiles in navigation, while Carhub reads the signs out: a tap mutes
 * or unmutes the voice alerts, without touching which signs are read. The icon shows the state.
 */
public final class VoiceMute {
    private VoiceMute() {}

    /** Read on every navigation tick: shown whenever Carhub is the source. */
    static boolean button() {
        try {
            return CarHubVoiceSettings.muteButton(Shapes.appContext());
        } catch (Throwable t) {
            return false;
        }
    }

    private static java.lang.ref.WeakReference<android.app.Activity> front;
    private static android.view.View floating;
    private static final android.os.Handler MAIN = new android.os.Handler(android.os.Looper.getMainLooper());
    private static final Runnable TICK = VoiceMute::refresh;

    /**
     * Maps' main screen in front: outside navigation the tile floats at the left edge of the map, so the voice
     * can be muted whether or not a route is being followed. In navigation the tile column carries it instead.
     */
    public static void attach(android.app.Activity a) {
        front = new java.lang.ref.WeakReference<>(a);
        refresh();
    }

    public static void detach(android.app.Activity a) {
        android.app.Activity current = front == null ? null : front.get();
        if (current != a) return;
        front = null;
        removeFloating();
        MAIN.removeCallbacks(TICK);
    }

    private static void refresh() {
        MAIN.removeCallbacks(TICK);
        android.app.Activity a = front == null ? null : front.get();
        if (a == null) { removeFloating(); return; }
        try {
            boolean navigating = (android.os.SystemClock.uptimeMillis() - Shapes.navCamAt) < 3000L;
            boolean show = button() && !navigating;
            android.view.ViewGroup decor = (android.view.ViewGroup) a.getWindow().getDecorView();
            if (!show) removeFloating();
            else if (floating == null || floating.getParent() != decor) {
                removeFloating();
                float d = a.getResources().getDisplayMetrics().density;
                android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                        Shapes.tileSide(a), Shapes.tileSide(a));
                lp.gravity = android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL;
                lp.leftMargin = Math.round(16f * d) - Shapes.tilePad(a);
                floating = tile(a);
                decor.addView(floating, lp);
            }
        } catch (Throwable t) {
            removeFloating();
        }
        MAIN.postDelayed(TICK, 500L);
    }

    private static void removeFloating() {
        android.view.View v = floating;
        floating = null;
        if (v != null && v.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) v.getParent()).removeView(v);
    }

    static android.view.View tile(Context ctx) {
        android.view.View t = Shapes.tile(ctx, "", 0f);
        int colour = Shapes.navDarkScheme() ? 0xFFFFFFFF : 0xFF1F1F1F;
        SpeakerIcon icon = new SpeakerIcon(ctx.getResources().getDisplayMetrics().density, colour);
        icon.muted = CarHubVoiceSettings.muted(ctx);
        t.setForeground(icon);
        describe(t, icon.muted);
        t.setOnClickListener(new Toggle(icon));
        return t;
    }

    private static void describe(android.view.View t, boolean muted) {
        t.setContentDescription(Vi.t(muted ? "Unmute voice alerts" : "Mute voice alerts"));
    }

    /** Named class, not anonymous: d8 NPEs on anonymous classes in this build. */
    static final class Toggle implements android.view.View.OnClickListener {
        private final SpeakerIcon icon;

        Toggle(SpeakerIcon icon) {
            this.icon = icon;
        }

        public void onClick(android.view.View v) {
            boolean muted = !CarHubVoiceSettings.muted(v.getContext());
            CarHubVoiceSettings.setMuted(v.getContext(), muted);
            icon.muted = muted;
            icon.invalidateSelf();
            describe(v, muted);
            android.widget.Toast.makeText(v.getContext(), Vi.t(muted ? "Voice alerts muted" : "Voice alerts on"),
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Not Maps' own speaker: a speaker inside a red ring like a sign's, so it reads as the sign voice. Muted, the
     * ring turns grey and a slash crosses it.
     */
    static final class SpeakerIcon extends android.graphics.drawable.Drawable {
        private static final int RED = 0xFFE53935, GREY = 0xFF9AA0A6;
        private final android.graphics.Paint ring = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint fill = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final float d;
        boolean muted;

        SpeakerIcon(float density, int colour) {
            d = density;
            ring.setStyle(android.graphics.Paint.Style.STROKE);
            ring.setStrokeWidth(2.6f * density);
            ring.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            fill.setColor(colour);
            fill.setStyle(android.graphics.Paint.Style.FILL);
        }

        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float cx = b.exactCenterX(), cy = b.exactCenterY(), r = 13f * d;
            ring.setColor(muted ? GREY : RED);
            c.drawCircle(cx, cy, r, ring);
            // the speaker, a little left of centre so it and its waves sit in the middle
            float sx = cx - 2.5f * d;
            android.graphics.Path speaker = new android.graphics.Path();
            speaker.moveTo(sx - 6f * d, cy - 3f * d);
            speaker.lineTo(sx - 2f * d, cy - 3f * d);
            speaker.lineTo(sx + 3f * d, cy - 7.5f * d);
            speaker.lineTo(sx + 3f * d, cy + 7.5f * d);
            speaker.lineTo(sx - 2f * d, cy + 3f * d);
            speaker.lineTo(sx - 6f * d, cy + 3f * d);
            speaker.close();
            fill.setAlpha(muted ? 0x8A : 0xFF);
            c.drawPath(speaker, fill);
            fill.setAlpha(0xFF);
            if (muted) {
                float k = r * 0.7071f;
                c.drawLine(cx - k, cy - k, cx + k, cy + k, ring);
            } else {
                ring.setColor(fill.getColor());
                ring.setStrokeWidth(2f * d);
                float w = 5f * d;
                c.drawArc(new android.graphics.RectF(sx + 3f * d - w, cy - w, sx + 3f * d + w, cy + w), -50f, 100f, false, ring);
                ring.setStrokeWidth(2.6f * d);
            }
        }

        public void setAlpha(int alpha) { ring.setAlpha(alpha); fill.setAlpha(alpha); }
        public void setColorFilter(android.graphics.ColorFilter cf) { ring.setColorFilter(cf); fill.setColorFilter(cf); }
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }
}
