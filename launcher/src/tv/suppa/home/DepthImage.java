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
        Spec(float x1, float x2, float y, float size, int color) { this(x1, x2, y, size, color, false); }
        Spec(float x1, float x2, float y, float size, int color, boolean end) {
            this.end = end;
            this.x1 = x1; this.x2 = x2; this.y = y; this.size = size; this.color = color;
        }

        /** For a picture that has none of its own: a smaller time, top left, in front. */
        static final Spec PLAIN = new Spec(92, -1, 236, 190, 0);

        /** On the wide page (2.0.0), whatever the picture: top left, above the apps. */
        static final Spec WIDE = new Spec(80, -1, 290, 270, 0);

        /** Over the quiet row: the same place, on a soft shade of its own. */
        static final Spec QUIET = new Spec(80, -1, 290, 270, 0);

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

    static final class Depth {
        final Spec spec;
        /** The part in front of the time; null: the time is in front of everything. */
        final Bitmap cut;
        final int color;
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

    /** About as wide as the screen: anything else (a poster) is cropped, and the time's corner with it. */
    static boolean wide(int w, int h) { return h > 0 && Math.abs(w * 9f / (h * 16f) - 1f) < 0.06f; }

    /**
     * The time on the page: behind the picture's cut-out ({@code cut}, may be null) unless that hides too much of it.
     * Beside the names it's small, on that corner's own shade: white, in front of everything.
     */
    static Depth home(Bitmap cut, Bitmap picture, int page) {
        if (!wide(picture.getWidth(), picture.getHeight())) return null;
        if (page == AppPage.NAMES) return new Depth(Spec.NAMES, null, LIGHT);
        if (cut != null) {
            Bitmap s = Bitmap.createScaledBitmap(cut, 192, 108, true);
            int[] px = new int[192 * 108];
            s.getPixels(px, 0, 192, 0, 0, 192, 108);
            if (hides(px, 192, 108)) cut = null;
        }
        float k = picture.getWidth() / 1920f;
        android.graphics.Rect r = new android.graphics.Rect(Math.round(WIDE_L * k), Math.round(WIDE_T * k), Math.round(WIDE_R * k), Math.round(WIDE_B * k));
        if (!r.intersect(0, 0, picture.getWidth(), picture.getHeight())) return null;
        return page == AppPage.QUIET ? new Depth(Spec.QUIET, cut, LIGHT) : new Depth(Spec.WIDE, cut, inkFor(Wallpapers.luma(picture, r)));
    }

    static final int LIGHT = 0xFFFFFFFF, DARK = 0xFF0D1B28;
    /** How far the time moves while the picture drifts, in picture pixels: enough to be kind to an OLED. */
    private static final float SWAY = 10f;
    private final android.graphics.Matrix still = new android.graphics.Matrix();

    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    /** Beside the names: the dark corner the small time stands on, under it. */
    private final Paint corner = new Paint();
    /** Over the quiet row: the soft shade behind the time, under it and under who stands before it. */
    private final Paint soft = new Paint();
    private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF full = new RectF(0, 0, 1920, 1080);
    private Depth depth;
    private String hours = "", minutes = "";
    private float level = 1f, shift;

    DepthImage(Context c) {
        super(c);
        text.setTypeface(V.font(c, 700));
        text.setLetterSpacing(-0.045f);
        android.graphics.RadialGradient round = new android.graphics.RadialGradient(0, 0, 1, new int[] {0xA8101218, 0x80101218, 0x00101218}, new float[] {0, .45f, 1f}, android.graphics.Shader.TileMode.CLAMP);
        android.graphics.Matrix oval = new android.graphics.Matrix(); // 1050 x 560, round the time's middle
        oval.setScale(1050, 560);
        oval.postTranslate(154, 108);
        round.setLocalMatrix(oval);
        soft.setShader(round);
        corner.setShader(new android.graphics.RadialGradient(1920, 0, 845, 0xCC101218, 0x00101218, android.graphics.Shader.TileMode.CLAMP));
    }

    /** Dark digits only on a really bright place: white is the look, and it stays readable at this size up to here. */
    static int inkFor(float luma) { return luma > 0.80f ? DARK : LIGHT; }

    void setDepth(Depth d) { depth = d; invalidate(); }
    Depth depth() { return depth; }

    void setTime(String h, String m) {
        if (h.equals(hours) && m.equals(minutes)) return;
        hours = h;
        minutes = m;
        if (depth != null) invalidate();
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

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        Drawable d = getDrawable();
        if (depth == null || d == null || level <= 0.01f || d.getIntrinsicWidth() <= 0) return;
        c.save();
        if (getMatrix().invert(still)) c.concat(still); // where the view would be without its drift
        c.concat(getImageMatrix());
        c.scale(d.getIntrinsicWidth() / 1920f, d.getIntrinsicHeight() / 1080f);
        Spec s = depth.spec;
        text.setTextSize(s.size);
        text.setColor(depth.color);
        text.setAlpha(Math.round(255 * level));
        text.setColorFilter(getColorFilter());
        if (depth.cut == null && depth.color == LIGHT) text.setShadowLayer(s.size * 0.10f, 0, s.size * 0.015f, 0x66000000);
        else text.clearShadowLayer();
        float dx = SWAY * shift;
        soft.setAlpha(Math.round(255 * level));
        if (s == Spec.QUIET) c.drawRect(0, 0, 1210, 670, soft);
        if (s.end) {
            corner.setAlpha(Math.round(255 * level));
            c.drawRect(1075, 0, 1920, 845, corner);
        }
        if (s.x2 < 0) {
            String time = hours + ":" + minutes;
            c.drawText(time, s.x1 + dx - (s.end ? text.measureText(time) : 0f), s.y, text);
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
    }
}
