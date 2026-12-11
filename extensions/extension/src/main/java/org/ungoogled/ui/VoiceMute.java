package org.ungoogled.ui;

import android.content.Context;

import org.ungoogled.car.CarHubVoiceSettings;

/**
 * The quick mute tile under the zoom tiles in navigation, while Carhub reads the signs out: a tap mutes
 * or unmutes the voice alerts, without touching which signs are read. The icon shows the state.
 */
final class VoiceMute {
    private VoiceMute() {}

    /** Read on every navigation tick: shown while Carhub is the source and its voice is on. */
    static boolean button() {
        try {
            return CarHubVoiceSettings.muteButton(Shapes.appContext());
        } catch (Throwable t) {
            return false;
        }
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

    /** A speaker with sound waves, or with a cross when muted, drawn with the reset icon's stroke. */
    static final class SpeakerIcon extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint stroke = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint fill = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final float d;
        boolean muted;

        SpeakerIcon(float density, int colour) {
            d = density;
            stroke.setColor(colour);
            stroke.setStyle(android.graphics.Paint.Style.STROKE);
            stroke.setStrokeWidth(2.6f * density);
            stroke.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            stroke.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            fill.setColor(colour);
            fill.setStyle(android.graphics.Paint.Style.FILL);
        }

        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float cx = b.exactCenterX() - 4f * d, cy = b.exactCenterY();
            android.graphics.Path speaker = new android.graphics.Path();
            speaker.moveTo(cx - 8f * d, cy - 4f * d);
            speaker.lineTo(cx - 3f * d, cy - 4f * d);
            speaker.lineTo(cx + 3f * d, cy - 9.5f * d);
            speaker.lineTo(cx + 3f * d, cy + 9.5f * d);
            speaker.lineTo(cx - 3f * d, cy + 4f * d);
            speaker.lineTo(cx - 8f * d, cy + 4f * d);
            speaker.close();
            c.drawPath(speaker, fill);
            if (muted) {
                float x = cx + 7.5f * d, r = 4.5f * d;
                c.drawLine(x, cy - r, x + 2 * r, cy + r, stroke);
                c.drawLine(x, cy + r, x + 2 * r, cy - r, stroke);
            } else {
                for (float r : new float[]{6.5f * d, 12f * d}) {
                    android.graphics.RectF arc = new android.graphics.RectF(cx + 3f * d - r, cy - r, cx + 3f * d + r, cy + r);
                    c.drawArc(arc, -45f, 90f, false, stroke);
                }
            }
        }

        public void setAlpha(int alpha) { stroke.setAlpha(alpha); fill.setAlpha(alpha); }
        public void setColorFilter(android.graphics.ColorFilter cf) { stroke.setColorFilter(cf); fill.setColorFilter(cf); }
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }
}
