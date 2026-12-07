package com.witchsalmanac.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Draws the widget in the Grimoire Noir style: the lunar-month wheel plus tonight's reading. */
public final class MoonRenderer {

    /* Grimoire Noir palette (night). Same meanings as the web app. */
    static final int BG = 0xFF0B0C22, BG_TOP = 0xFF1C1A44, LINE = 0xFF2D2A5C, LINE_SOFT = 0xFF1F1E46, LINE_2 = 0xFF4A4385;
    static final int INK = 0xFFECE4F6, INK_STRONG = 0xFFF7F2FF, DIM = 0xFFA99FC6, VIOLET = 0xFFB79CFF;
    static final int MOON_DARK = 0xFF1D1D45, MOON_EDGE = 0xFF34316A, MOON_LIT = 0xFFEBE3F5, MOON_LIT_HI = 0xFFFBF6EA, MOON_LIT_2 = 0xFFC9BDE6, MARIA = 0xFFA99CC9;
    static final int FULL = 0xFFF2E6C4, DARK_MOON = 0xFF9A86E0, SABBAT = 0xFFE0B85C, WAX = 0xFF9FD9B9, WANE = 0xFFEF7D96;

    private static Typeface display, body;

    static void loadFonts(Context c) {
        if (display != null) return;
        try {
            display = new Typeface.Builder(c.getAssets(), "fonts/GrenzeGotisch.ttf").setFontVariationSettings("'wght' 500").build();
            body = new Typeface.Builder(c.getAssets(), "fonts/CrimsonPro.ttf").setFontVariationSettings("'wght' 500").build();
        } catch (Exception e) {
            display = Typeface.create(Typeface.SERIF, Typeface.BOLD);
            body = Typeface.SERIF;
        }
        if (display == null) display = Typeface.create(Typeface.SERIF, Typeface.BOLD);
        if (body == null) body = Typeface.SERIF;
    }

    /** Everything the widget shows, worked out once. */
    public static final class Reading {
        public Astro.Day day;
        public String countdown;     // "Full moon in 4 days"
        public String countdownName; // "Beaver Moon"
        public boolean countdownIsFull;
        public String description;   // for TalkBack
    }

    public static Reading read(LocalDate today, ZoneId z, boolean south) {
        Reading r = new Reading();
        r.day = Astro.day(today, z, south);
        boolean fullNow = "full".equals(r.day.eventType);
        Astro.Day next = Astro.next(fullNow ? "new" : "full", fullNow ? today.plusDays(1) : today, z, south);
        r.countdownIsFull = !fullNow;
        if (next != null) {
            long n = ChronoUnit.DAYS.between(today, next.date);
            String when = n == 0 ? "today" : n == 1 ? "tomorrow" : "in " + n + " days";
            r.countdown = (fullNow ? "New moon " : "Full moon ") + when;
            r.countdownName = fullNow ? "in " + next.sign : next.eventName;
        }
        r.description = r.day.title() + ", " + Math.round(r.day.illum * 100) + "% lit, Moon in " + r.day.sign
                + ", day of " + r.day.ruler + (r.countdown != null ? ". " + r.countdown + (r.countdownName != null ? ", " + r.countdownName : "") : "") + ".";
        return r;
    }

    /**
     * @param wPx widget width in pixels
     * @param hPx widget height in pixels
     * @param density screen density, for dp → px
     * @param translucent see-through background (for glass-style home screens)
     */
    public static Bitmap render(Context c, Reading r, int wPx, int hPx, float density, boolean south, boolean translucent) {
        loadFonts(c);
        wPx = Math.max(wPx, 40); hPx = Math.max(hPx, 40);
        Bitmap bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        float dp = density;

        // Frame: navy page, soft glow from above, double rule.
        float radius = 24 * dp;
        RectF box = new RectF(0, 0, wPx, hPx);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int alpha = translucent ? 0xB8 : 0xFF;
        p.setShader(new LinearGradient(0, 0, 0, hPx, withAlpha(BG_TOP, alpha), withAlpha(BG, alpha), Shader.TileMode.CLAMP));
        cv.drawRoundRect(box, radius, radius, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1, dp));
        p.setColor(LINE);
        cv.drawRoundRect(inset(box, 5 * dp), radius - 5 * dp, radius - 5 * dp, p);
        p.setColor(LINE_SOFT);
        cv.drawRoundRect(inset(box, 9 * dp), radius - 9 * dp, radius - 9 * dp, p);

        float pad = 16 * dp;
        boolean wide = wPx >= hPx * 1.45f;
        Astro.Day d = r.day;
        int catColor = catColor(d.cat);

        if (wide) {
            float side = hPx - 2 * pad + 8 * dp;
            float wheelCx = pad - 4 * dp + side / 2, wheelCy = hPx / 2f;
            drawWheel(cv, wheelCx, wheelCy, side / 2, d.E, south);
            float x = pad + side + 6 * dp, colW = wPx - x - pad;
            if (colW < 60 * dp) return bmp;
            // Text block, vertically centred.
            float sEye = 11 * dp, sTitle = Math.min(32 * dp, hPx * 0.2f), sLine = 14.5f * dp, sSmall = 13.5f * dp;
            TextPaint eye = text(body, sEye, catColor); eye.setLetterSpacing(0.14f);
            TextPaint title = text(display, sTitle, INK_STRONG);
            fitSize(title, d.title(), colW, 18 * dp);
            TextPaint line = text(body, sLine, INK);
            TextPaint small = text(body, sSmall, r.countdownIsFull ? FULL : DARK_MOON);
            float gap = 3 * dp;
            float total = sEye + gap + title.getTextSize() * 1.05f + gap * 2 + sLine * 2 + gap + (r.countdown != null ? sSmall * 2 + gap : 0);
            float y = hPx / 2f - total / 2;
            y += sEye; drawFit(cv, Astro.eyebrow(d.cat).toUpperCase(), x, y, colW, eye);
            y += gap + title.getTextSize() * 1.02f; drawFit(cv, d.title(), x, y, colW, title);
            y += gap * 2 + sLine; drawFit(cv, Math.round(d.illum * 100) + "% lit · Moon in " + d.sign, x, y, colW, line);
            y += sLine + gap * 0.5f; TextPaint dim = text(body, sLine, DIM);
            drawFit(cv, Astro.glyph(d.ruler) + " Day of " + d.ruler, x, y, colW, dim);
            if (r.countdown != null) {
                y += gap * 2 + sSmall; drawFit(cv, r.countdown, x, y, colW, small);
                if (r.countdownName != null) { y += sSmall + gap * 0.5f; TextPaint nm = text(body, sSmall, DIM); drawFit(cv, r.countdownName, x, y, colW, nm); }
            }
        } else {
            // Square or tall: wheel on top, name and % beneath when there is room.
            float textH = hPx > 150 * dp ? 46 * dp : 0;
            float side = Math.min(wPx - 2 * pad + 12 * dp, hPx - 2 * pad - textH + 12 * dp);
            float cx = wPx / 2f, cy = pad - 6 * dp + side / 2 + (hPx - 2 * pad - textH - side + 12 * dp) / 2;
            drawWheel(cv, cx, cy, side / 2, d.E, south);
            if (textH > 0) {
                float colW = wPx - 2 * pad;
                TextPaint title = text(display, 24 * dp, INK_STRONG);
                title.setTextAlign(Paint.Align.CENTER);
                fitSize(title, d.title(), colW, 15 * dp);
                float y = hPx - pad - 18 * dp;
                drawFit(cv, d.title(), cx, y, colW, title);
                TextPaint line = text(body, 13.5f * dp, catColor);
                line.setTextAlign(Paint.Align.CENTER);
                drawFit(cv, Math.round(d.illum * 100) + "% · Moon in " + d.sign, cx, y + 17 * dp, colW, line);
            }
        }
        return bmp;
    }

    /* ---------- The wheel of the lunar month (same geometry as the app, viewBox 18..282) ---------- */
    static void drawWheel(Canvas cv, float cx, float cy, float half, double E, boolean south) {
        float s = half / 132f; // one unit of the web app's SVG
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // halo
        p.setShader(new RadialGradient(cx, cy, 120 * s, new int[]{0x00B79CFF, 0x00B79CFF, 0x38B79CFF, 0x00B79CFF}, new float[]{0f, 0.45f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, 120 * s, p);
        p.setShader(null);

        p.setStyle(Paint.Style.STROKE);
        p.setColor(LINE_2); p.setStrokeWidth(1 * s);
        cv.drawCircle(cx, cy, 92 * s, p);
        p.setColor(LINE); p.setStrokeWidth(1.2f * s); p.setPathEffect(new DashPathEffect(new float[]{1 * s, 5 * s}, 0));
        cv.drawCircle(cx, cy, 104 * s, p);
        p.setPathEffect(null); p.setStrokeWidth(0.9f * s);
        cv.drawCircle(cx, cy, 117 * s, p);

        // progress through the month: new moon at the top, clockwise
        if (E >= 0.5) {
            p.setColor(E < 180 ? WAX : WANE); p.setStrokeWidth(2.2f * s); p.setStrokeCap(Paint.Cap.ROUND);
            cv.drawArc(new RectF(cx - 104 * s, cy - 104 * s, cx + 104 * s, cy + 104 * s), -90, (float) E, false, p);
        }

        // main moon (radius 46 in a 160-unit box → 73.6 units)
        drawMoon(cv, cx, cy, 73.6f * s, E, south, true);

        // eight phases around the ring
        for (int i = 0; i < 8; i++) {
            double e = i * 45;
            float x = cx + (float) (117 * Math.sin(e * Astro.RAD)) * s, y = cy - (float) (117 * Math.cos(e * Astro.RAD)) * s;
            boolean near = Math.abs(((E - e + 540) % 360) - 180) < 22.5;
            drawSmallMoon(cv, x, y, 10.1f * s, e, south, near);
        }

        // gold pointer at tonight's place in the cycle
        cv.save();
        cv.rotate((float) E, cx, cy);
        Path ptr = new Path();
        ptr.moveTo(cx, cy - 98 * s); ptr.lineTo(cx + 4 * s, cy - 92 * s); ptr.lineTo(cx, cy - 86 * s); ptr.lineTo(cx - 4 * s, cy - 92 * s); ptr.close();
        Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG); gp.setColor(SABBAT);
        cv.drawPath(ptr, gp);
        cv.restore();
    }

    /** The lit part of the moon, matching the app's SVG path exactly. Null when the moon is dark. */
    static Path litPath(float cx, float cy, float r, double E) {
        double k = Math.cos(E * Astro.RAD), illum = (1 - k) / 2;
        if (illum <= 0.005) return null;
        float rx = (float) (Math.abs(k) * r);
        RectF disc = new RectF(cx - r, cy - r, cx + r, cy + r);
        RectF term = new RectF(cx - rx, cy - r, cx + rx, cy + r);
        Path path = new Path();
        path.moveTo(cx, cy - r);
        if (E < 180) {
            path.arcTo(disc, -90, 180);                       // right limb, top → bottom
            path.arcTo(term, 90, illum < 0.5 ? -180 : 180);    // terminator back to the top
        } else {
            path.arcTo(disc, -90, -180);                      // left limb, top → bottom
            path.arcTo(term, 90, illum < 0.5 ? 180 : -180);
        }
        path.close();
        return path;
    }

    static void drawMoon(Canvas cv, float cx, float cy, float r, double E, boolean south, boolean textured) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(MOON_DARK);
        cv.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, r * 0.012f)); p.setColor(MOON_EDGE);
        cv.drawCircle(cx, cy, r, p);
        Path lit = litPath(cx, cy, r, E);
        if (lit == null) return;
        cv.save();
        if (south) cv.scale(-1, 1, cx, cy); // the moon looks mirrored south of the equator
        Paint lp = new Paint(Paint.ANTI_ALIAS_FLAG);
        lp.setShader(new RadialGradient(cx - 0.16f * r, cy - 0.24f * r, 1.4f * r, new int[]{MOON_LIT_HI, MOON_LIT, MOON_LIT_2}, new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        cv.drawPath(lit, lp);
        if (textured) {
            cv.clipPath(lit);
            Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG); mp.setColor(MARIA); mp.setAlpha(72);
            float u = r / 46f; // maria positions from the app (moon box 0..100, centre 50)
            float[][] maria = {{38, 36, 9}, {58, 30, 6}, {64, 54, 10}, {42, 62, 5}, {55, 74, 4}, {30, 52, 4}};
            for (float[] m : maria) cv.drawCircle(cx + (m[0] - 50) * u, cy + (m[1] - 50) * u, m[2] * u, mp);
        }
        cv.restore();
    }

    static void drawSmallMoon(Canvas cv, float cx, float cy, float r, double E, boolean south, boolean near) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(MOON_DARK);
        cv.drawCircle(cx, cy, r, p);
        Path lit = litPath(cx, cy, r, E);
        if (lit != null) {
            cv.save();
            if (south) cv.scale(-1, 1, cx, cy);
            p.setColor(MOON_LIT);
            cv.drawPath(lit, p);
            cv.restore();
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.11f); p.setColor(near ? SABBAT : 0xFF3A3570);
        cv.drawCircle(cx, cy, r, p);
    }

    /* ---------- helpers ---------- */
    static int catColor(String cat) {
        switch (cat) {
            case "waxing": return WAX;
            case "waning": return WANE;
            case "full": return FULL;
            default: return DARK_MOON;
        }
    }
    static int withAlpha(int color, int a) { return (color & 0x00FFFFFF) | (a << 24); }
    static RectF inset(RectF r, float d) { return new RectF(r.left + d, r.top + d, r.right - d, r.bottom - d); }
    static TextPaint text(Typeface tf, float size, int color) {
        TextPaint t = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        t.setTypeface(tf); t.setTextSize(size); t.setColor(color);
        return t;
    }
    static void fitSize(TextPaint t, String s, float maxW, float minSize) {
        while (t.getTextSize() > minSize && t.measureText(s) > maxW) t.setTextSize(t.getTextSize() - 1);
    }
    static void drawFit(Canvas cv, String s, float x, float y, float maxW, TextPaint t) {
        cv.drawText(TextUtils.ellipsize(s, t, maxW, TextUtils.TruncateAt.END).toString(), x, y, t);
    }
}
