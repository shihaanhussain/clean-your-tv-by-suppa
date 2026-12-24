package tv.suppa.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

/**
 * SuppA's Depth picture: the picture, the time drawn over it, then the part of the picture that stands in front of the
 * time (its cut-out). One view, so all three fade together; the picture drifts, the time all but stands still in it. Positions are on a 1920 x 1080 picture.
 */
final class DepthImage extends ImageView {
    /** Where the time goes on one picture. x2 below 0: one line, "20:45", at x1. */
    static final class Spec {
        final float x1, x2, y, size;
        /** 0: light or dark, whichever reads on this picture. */
        final int color;
        /** One line that ends at x1 instead of starting there. */
        final boolean end;
        /** One line with its middle at x1. */
        boolean mid;
        /** Over the quiet row: thin digits on a soft shade of their own, with the weather and the date. */
        boolean row;
        /** The size of the line under it; 0: none, the time and the temperature are one small line. */
        float line;
        Spec(float x1, float x2, float y, float size, int color) { this(x1, x2, y, size, color, false); }
        Spec(float x1, float x2, float y, float size, int color, boolean end) {
            this.end = end;
            this.x1 = x1; this.x2 = x2; this.y = y; this.size = size; this.color = color;
        }

        /** For a picture that has none of its own: a smaller time, top left, in front. */
        static final Spec PLAIN = new Spec(92, -1, 236, 190, 0);

        /** On the wide page (2.0.0), whatever the picture: top left, above the apps. */
        static final Spec WIDE = new Spec(80, -1, 290, 270, 0);

        /** Over the quiet row, as chosen: {@code at} LEFT, RIGHT, CENTRE or TOP, {@code how} SMALL, BIG or TINY. */
        static Spec row(int at, int how) {
            float size = how == BIG ? 320 : how == TINY ? 40 : 150;
            float y = at == CENTRE ? (how == BIG ? 480 : 430) : how == BIG ? 284 : how == TINY ? 96 : 165;
            Spec s = new Spec(at == LEFT ? 88 : at == RIGHT ? 1832 : 960, -1, y, size, 0, at == RIGHT);
            s.mid = at == CENTRE || at == TOP;
            s.row = true;
            s.line = how == BIG ? 34 : how == TINY ? 0 : 28;
            return s;
        }

        /** Beside the list of names: small, top right. */
        static final Spec NAMES = new Spec(1828, -1, 188, 150, 0, true);

        /** "x1 x2 y size [aarrggbb]"; null when it isn't that. */
        static Spec parse(String s) {
            try {
                String[] p = s.trim().split("\\s+");
                float size = Float.parseFloat(p[3]);
                if (!(size >= 40 && size <= 900)) return null;
                return new Spec(Float.parseFloat(p[0]), Float.parseFloat(p[1]), Float.parseFloat(p[2]), size,
                        p.length > 4 ? (int) Long.parseLong(p[4], 16) : 0);
            } catch (Throwable notASpec) {
                return null;
            }
        }
    }

    /** Where the time stands over the quiet row (U.P_TIME_AT). AUTO: {@link TimeSpot} decides for each picture. */
    static final int AUTO = 0, LEFT = 1, RIGHT = 2, CENTRE = 3, TOP = 4;
    /** And how large (U.P_TIME_SIZE). TINY: one small line with the temperature. */
    static final int SMALL = 0, BIG = 1, TINY = 2;

    /** A stored choice from 0 to {@code last}; anything else (an edited backup): the first. */
    static int within(int v, int last) { return v < 0 || v > last ? 0 : v; }

    static final class Depth {
        final Spec spec;
        /** The part in front of the time; null: the time is in front of everything. */
        final Bitmap cut;
        final int color;
        /** 0 to 1: how dark the shade behind it is. */
        float shade;
        /** The same picture on the wide page; null: as this one. This one is Ambient's then. */
        Depth home;
        Depth(Spec spec, Bitmap cut, int color) { this.spec = spec; this.cut = cut; this.color = color; }
    }

    /** What the time covers on the wide page, on a 1920 x 1080 picture ("12:58" in Archivo, a little generous). */
    static final int WIDE_L = 80, WIDE_T = 88, WIDE_R = 756, WIDE_B = 294;

    /** More than 18 percent of that is behind the cut-out: the time wouldn't read there. {@code px}: the cut-out, w x h. */
    static boolean hides(int[] px, int w, int h) {
        if (px == null || w <= 0 || h <= 0) return false;
        int l = WIDE_L * w / 1920, t = WIDE_T * h / 1080, r = WIDE_R * w / 1920, b = WIDE_B * h / 1080, solid = 0;
        for (int y = t; y < b; y++) for (int x = l; x < r; x++) if ((px[y * w + x] >>> 24) > 127) solid++;
        return solid > 0.18 * (r - l) * (b - t);
    }

    /** About as wide as the screen: anything else (a poster) is cropped, and the time goes by the screen then. */
    static boolean wide(int w, int h) { return h > 0 && Math.abs(w * 9f / (h * 16f) - 1f) < 0.06f; }

    /** The part of a picture {@code w} x {@code h} the screen shows, its middle: left, top, right, bottom. */
    static int[] seen(int w, int h) {
        int cw = Math.min(w, Math.round(h * 16f / 9f)), ch = Math.min(h, Math.round(w * 9f / 16f));
        int l = (w - cw) / 2, t = (h - ch) / 2;
        return new int[] {l, t, l + cw, t + ch};
    }

    /** That part, small: enough to tell where it's light. One as wide as the screen is itself. */
    static Bitmap onScreen(Bitmap b) {
        if (wide(b.getWidth(), b.getHeight())) return b;
        int[] s = seen(b.getWidth(), b.getHeight());
        Bitmap out = Bitmap.createBitmap(480, 270, Bitmap.Config.ARGB_8888);
        new Canvas(out).drawBitmap(b, new android.graphics.Rect(s[0], s[1], s[2], s[3]), new RectF(0, 0, 480, 270), new Paint(Paint.FILTER_BITMAP_FLAG));
        return out;
    }

    /**
     * The time on the page: behind the picture's cut-out ({@code cut}, may be null) unless that hides too much of it.
     * Beside the names it's small, on that corner's own shade: white, in front of everything.
     */
    static Depth home(Bitmap cut, Bitmap picture, int page, int at, int how) {
        if (!wide(picture.getWidth(), picture.getHeight())) {
            cut = null;
            picture = onScreen(picture);
        }
        if (page == AppPage.NAMES) return new Depth(Spec.NAMES, null, LIGHT);
        if (page == AppPage.QUIET) return row(cut, picture, at, how);
        if (cut != null) {
            Bitmap s = Bitmap.createScaledBitmap(cut, 192, 108, true);
            int[] px = new int[192 * 108];
            s.getPixels(px, 0, 192, 0, 0, 192, 108);
            if (hides(px, 192, 108)) cut = null;
        }
        float k = picture.getWidth() / 1920f;
        android.graphics.Rect r = new android.graphics.Rect(Math.round(WIDE_L * k), Math.round(WIDE_T * k), Math.round(WIDE_R * k), Math.round(WIDE_B * k));
        if (!r.intersect(0, 0, picture.getWidth(), picture.getHeight())) return null;
        return new Depth(Spec.WIDE, cut, inkFor(Wallpapers.luma(picture, r)));
    }

    /** Over the quiet row. Only the big time goes behind who stands in the picture, and shows through them. */
    private static Depth row(Bitmap cut, Bitmap picture, int at, int how) {
        Bitmap s = Bitmap.createBitmap(TimeSpot.W, TimeSpot.H, Bitmap.Config.ARGB_8888);
        new Canvas(s).drawBitmap(picture, null, new RectF(0, 0, TimeSpot.W, TimeSpot.H), new Paint(Paint.FILTER_BITMAP_FLAG));
        int[] px = new int[TimeSpot.W * TimeSpot.H];
        s.getPixels(px, 0, TimeSpot.W, 0, 0, TimeSpot.W, TimeSpot.H);
        s.recycle();
        final int place = place(px, at, how);
        Depth d = new Depth(Spec.row(place, how), how == BIG ? cut : null, LIGHT);
        d.shade = shade(TimeSpot.light(px, d.spec));
        return d;
    }

    /** AUTO decided for this picture; the others as they are. */
    static int place(int[] px, int at, int how) {
        if (at != AUTO) return at;
        int spot = TimeSpot.of(px, how == BIG);
        return spot == TimeSpot.LEFT ? LEFT : spot == TimeSpot.RIGHT ? RIGHT : TOP;
    }

    /** As dark as white digits need on a place this light (0 to 1), hardly anything on a dark one. */
    static float shade(float light) { return Math.max(0.10f, Math.min(0.62f, 0.10f + (light - 0.18f) * 1.1f)); }

    static final int LIGHT = 0xFFFFFFFF, DARK = 0xFF0D1B28;
    /** A match that's on: the same warm light on every picture. The theme's colour can follow a grey one, and got lost. */
    static final int ON = 0xFFF0B160;
    /** How far the time moves while the picture drifts, in picture pixels: enough to be kind to an OLED. */
    private static final float SWAY = 10f;
    private final android.graphics.Matrix still = new android.graphics.Matrix();

    /** How much of the big time shows through who stands before it. */
    private static final float THROUGH = 0.52f;
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG), words = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final android.graphics.Typeface bold, thin, plain;
    /** Beside the names: the dark corner the small time stands on, under it. */
    private final Paint corner = new Paint();
    /** Over the quiet row: a soft shade across the picture at the time's height, under it and under who stands before it. */
    private final Paint soft = new Paint();
    private Spec softFor;
    private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF full = new RectF(0, 0, 1920, 1080);
    private Depth depth;
    private String hours = "", minutes = "", half = "", under = "", warm = "", score = "", when = "";
    private boolean live;
    private float level = 1f, shift;

    DepthImage(Context c) {
        super(c);
        bold = V.font(c, 700);
        thin = V.font(c, 300);
        plain = V.font(c, 500);
        corner.setShader(new android.graphics.RadialGradient(1920, 0, 845, 0xCC101218, 0x00101218, android.graphics.Shader.TileMode.CLAMP));
    }

    /** Dark digits only on a really bright place: white is the look, and it stays readable at this size up to here. */
    static int inkFor(float luma) { return luma > 0.80f ? DARK : LIGHT; }

    void setDepth(Depth d) {
        depth = d;
        if (d != null && d.spec.row && d.spec != softFor) soft(softFor = d.spec);
        invalidate();
    }
    Depth depth() { return depth; }

    /** Dark at the time's height, gone well before the apps: a band right across, so no patch shows in a bright sky. */
    private void soft(Spec s) {
        final int[] c = {0xFF101218, 0xC0101218, 0x4D101218, 0x00101218};
        final float[] at = {0, .38f, .72f, 1f};
        final float low = s.y + s.size * 1.1f + 90;
        if (s.y < 400) { soft.setShader(new android.graphics.LinearGradient(0, 0, 0, low, c, at, android.graphics.Shader.TileMode.CLAMP)); return; }
        final float middle = s.y - s.size * .3f, reach = s.size * .9f + 150;
        soft.setShader(new android.graphics.LinearGradient(0, middle, 0, middle + reach, c, at, android.graphics.Shader.TileMode.MIRROR));
    }

    /** {@code half}: AM or PM; empty on a 24-hour clock. */
    void setTime(String h, String m, String half) {
        if (h.equals(hours) && m.equals(minutes) && half.equals(this.half)) return;
        hours = h;
        minutes = m;
        this.half = half;
        if (depth != null) invalidate();
    }

    /** Over the quiet row: the weather and the date; and the temperature alone, empty when it isn't known. */
    void setLine(String line, String temp) {
        if (line.equals(under) && temp.equals(warm)) return;
        under = line;
        warm = temp;
        if (depth != null && depth.spec.row) invalidate();
    }

    /** Under that: today's match, and its minute (with a dot while it's {@code live}), kick-off or "FT". Empty: none. */
    void setScore(String line, String when, boolean live) {
        if (line.equals(score) && when.equals(this.when) && live == this.live) return;
        score = line;
        this.when = when;
        this.live = live;
        if (depth != null && depth.spec.row) invalidate();
    }

    void setLevel(float l) {
        if (l == level) return;
        level = l;
        if (depth != null) invalidate();
    }

    /** 0 to 1: how far along its drift the picture is. */
    void setShift(float s) {
        if (depth == null) return;
        shift = s;
        invalidate();
    }

    @Override public void setImageDrawable(Drawable d) {
        if (d == null) depth = null; // the picture goes, its cut-out's memory goes with it
        shift = 0f;
        super.setImageDrawable(d);
    }

    /** 1920 x 1080 from here on: over the picture, or over the screen when the picture is another shape. */
    private void fit(Canvas c, Drawable d) {
        int w = d.getIntrinsicWidth(), h = d.getIntrinsicHeight();
        if (!wide(w, h)) {
            c.scale(getWidth() / 1920f, getHeight() / 1080f);
            return;
        }
        c.concat(getImageMatrix());
        c.scale(w / 1920f, h / 1080f);
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        Drawable d = getDrawable();
        if (depth == null || d == null || level <= 0.01f || d.getIntrinsicWidth() <= 0) return;
        c.save();
        if (getMatrix().invert(still)) c.concat(still); // where the view would be without its drift
        fit(c, d);
        Spec s = depth.spec;
        text.setTypeface(!s.row ? bold : s.line == 0 ? plain : thin);
        text.setLetterSpacing(!s.row ? -0.045f : s.line == 0 ? 0f : -0.03f);
        text.setTextSize(s.size);
        text.setColor(depth.color);
        text.setAlpha(Math.round(255 * level));
        text.setColorFilter(getColorFilter());
        if (depth.cut == null && depth.color == LIGHT) text.setShadowLayer(s.size * 0.10f, 0, s.size * 0.015f, 0x66000000);
        else text.clearShadowLayer();
        float dx = SWAY * shift;
        if (s.row) {
            soft.setAlpha(Math.round(255 * level * depth.shade));
            final float middle = s.y - s.size * .3f, reach = s.size * .9f + 150;
            if (s.y < 400) c.drawRect(0, 0, 1920, s.y + s.size * 1.1f + 90, soft);
            else c.drawRect(0, middle - reach, 1920, middle + reach, soft);
        }
        if (s.end) {
            corner.setAlpha(Math.round(255 * level));
            c.drawRect(1075, 0, 1920, 845, corner);
        }
        if (s.x2 < 0) {
            time(c, s, dx);
            if (depth.cut == null) lines(c, s, dx);
        } else {
            // "8" on a 12-hour clock stands where the last digit of "20" does
            float pad = hours.length() == 1 ? text.measureText("00") - text.measureText(hours) : 0f;
            c.drawText(hours, s.x1 + pad + dx, s.y, text);
            // wide minutes ("00") stay clear of the right edge, whatever the picture
            float x2 = Math.min(s.x2, 1920 - 44 - text.measureText(minutes));
            c.drawText(minutes, x2 + dx, s.y, text);
        }
        c.restore();
        if (depth.cut == null || depth.cut.isRecycled()) return;
        c.save(); // the cut-out moves with the picture it was cut from
        c.concat(getImageMatrix());
        c.scale(d.getIntrinsicWidth() / 1920f, d.getIntrinsicHeight() / 1080f);
        pic.setColorFilter(getColorFilter());
        c.drawBitmap(depth.cut, null, full, pic);
        c.restore();
        if (!s.row) return;
        c.save();
        if (getMatrix().invert(still)) c.concat(still);
        fit(c, d);
        text.setAlpha(Math.round(255 * level * THROUGH));
        time(c, s, dx);
        text.setAlpha(Math.round(255 * level));
        lines(c, s, dx);
        c.restore();
    }

    /** Where something {@code w} wide starts. */
    static float start(Spec s, float w) { return s.mid ? s.x1 - w / 2f : s.end ? s.x1 - w : s.x1; }

    /** One line: the time, and AM or PM small behind it. */
    private void time(Canvas c, Spec s, float dx) {
        String time = hours + ":" + minutes;
        if (s.row && s.line == 0) { // all in one line
            if (!half.isEmpty()) time += " " + half;
            if (!warm.isEmpty()) time += "   \u00b7   " + warm;
            c.drawText(time, start(s, text.measureText(time)) + dx, s.y, text);
            return;
        }
        words.setColor(text.getColor());
        words.setColorFilter(text.getColorFilter());
        words.setTypeface(s.row ? plain : bold);
        if (s.row && depth.cut == null) words.setShadowLayer(8, 0, 1, 0x66000000);
        else words.clearShadowLayer();
        words.setTextSize(s.size * (s.row ? 0.22f : 0.26f));
        final float digits = text.measureText(time), gap = half.isEmpty() ? 0 : s.size * 0.07f, all = digits + gap + (half.isEmpty() ? 0 : words.measureText(half));
        final float x = start(s, all) + dx;
        c.drawText(time, x, s.y, text);
        if (!half.isEmpty()) c.drawText(half, x + digits + gap, s.y, words);
    }

    /** What belongs under the time over the quiet row: the weather and the date, and today's match. Always in front. */
    private void lines(Canvas c, Spec s, float dx) {
        if (!s.row) return;
        words.setColor(text.getColor());
        words.setColorFilter(text.getColorFilter());
        words.setTypeface(plain);
        words.setShadowLayer(8, 0, 1, 0x66000000);
        if (s.line > 0 && !under.isEmpty()) {
            words.setTextSize(s.line);
            words.setAlpha(Math.round(words.getAlpha() * 0.86f));
            c.drawText(under, start(s, words.measureText(under)) + dx, s.y + s.line * 1.75f, words);
        }
        if (s.line > 0) score(c, s, dx, s.line, s.y + s.line * 3.2f);
        else score(c, s, dx, 28, s.y + 50);
    }

    /** Today's match in one line, its minute in bronze while it's on. */
    private void score(Canvas c, Spec s, float dx, float size, float y) {
        if (score.isEmpty()) return;
        words.setTextSize(size);
        words.setColorFilter(text.getColorFilter());
        words.setColor(text.getColor());
        final int alpha = words.getAlpha();
        final float names = words.measureText(score), gap = size * .5f, dot = live ? size * .62f : 0;
        final float x = start(s, names + gap + dot + words.measureText(when)) + dx;
        c.drawText(score, x, y, words);
        if (live) {
            words.setColor(ON);
            words.setAlpha(alpha);
            c.drawCircle(x + names + gap + size * .17f, y - size * .35f, size * .17f, words);
        } else {
            words.setAlpha(Math.round(alpha * 0.86f));
        }
        c.drawText(when, x + names + gap + dot, y, words);
    }
}
