package tv.suppa.home;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.view.View;

/**
 * The page's shade (2.0.0): where words and icons stand the picture sinks into a dark tone of its own, so they read on
 * any picture, and the rest of it stays as it is. The panels: the lower half, and the top right corner a little. The
 * quiet row: its bottom, and softly behind the time. The names: the left side (the time's corner is under the time, in {@link DepthImage}), and the bottom while the shows are there.
 */
final class WideShade extends View {
    static final int NONE = 0xFF101218;
    private static final int N = 12;
    private final Paint down = new Paint(), corner = new Paint(), side = new Paint(), clock = new Paint();
    private final int page;
    /** The names: how much of the bottom's shade is there. */
    private float low;
    private boolean lowOn;
    private ValueAnimator lowRun;
    private int tone = NONE;
    private ValueAnimator run;

    WideShade(Context c, int page) { super(c); this.page = page; color(NONE); }

    /** The shows come up beside the names, or go. */
    void low(boolean on, int ms) {
        if (on == lowOn) return;
        lowOn = on;
        if (lowRun != null) lowRun.cancel();
        lowRun = ValueAnimator.ofFloat(low, on ? 1f : 0f);
        lowRun.setDuration(Math.max(0, ms));
        lowRun.addUpdateListener(a -> { low = (Float) a.getAnimatedValue(); invalidate(); });
        lowRun.start();
    }

    /** A picture's dark tone: its average colour, kept quiet and near black. */
    static int tone(int[] px) {
        if (px == null || px.length == 0) return NONE;
        double r = 0, g = 0, b = 0;
        for (int p : px) { r += p >> 16 & 255; g += p >> 8 & 255; b += p & 255; }
        r /= px.length; g /= px.length; b /= px.length;
        double top = Math.max(r, Math.max(g, b)), grey = (r + g + b) / 3;
        if (top < 1) return NONE;
        // two thirds of its colour, the brightest part at 32 of 255
        r = grey + (r - grey) * 0.67; g = grey + (g - grey) * 0.67; b = grey + (b - grey) * 0.67;
        double f = 32 / Math.max(1, Math.max(r, Math.max(g, b)));
        return 0xFF000000 | (int) Math.round(r * f) << 16 | (int) Math.round(g * f) << 8 | (int) Math.round(b * f);
    }

    /** The tone of a picture's lower half. Quick: 144 pixels of it. */
    static int tone(Bitmap picture) {
        Bitmap s = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888);
        new Canvas(s).drawBitmap(picture, new Rect(0, picture.getHeight() / 2, picture.getWidth(), picture.getHeight()), new Rect(0, 0, N, N), new Paint(Paint.FILTER_BITMAP_FLAG));
        int[] px = new int[N * N];
        s.getPixels(px, 0, N, 0, 0, N, N);
        s.recycle();
        return tone(px);
    }

    void to(int next, int ms) {
        if (run != null) run.cancel();
        if (ms <= 0 || !isShown()) { color(next); return; }
        run = ValueAnimator.ofObject(new ArgbEvaluator(), tone, next);
        run.setDuration(ms);
        run.addUpdateListener(a -> color((Integer) a.getAnimatedValue()));
        run.start();
    }

    private void color(int c) {
        tone = c;
        down.setColorFilter(new PorterDuffColorFilter(c, PorterDuff.Mode.SRC_IN));
        corner.setColorFilter(new PorterDuffColorFilter(c, PorterDuff.Mode.SRC_IN));
        clock.setColorFilter(new PorterDuffColorFilter(c, PorterDuff.Mode.SRC_IN));
        side.setColorFilter(new PorterDuffColorFilter(c, PorterDuff.Mode.SRC_IN));
        invalidate();
    }

    private static int black(float a) { return Math.round(255 * a) << 24; }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (w == 0 || h == 0) return;
        final Shader.TileMode end = Shader.TileMode.CLAMP;
        if (page == AppPage.WIDE) {
            down.setShader(new LinearGradient(0, 0, 0, h, new int[] {0, black(.62f), black(.93f)}, new float[] {.34f, .60f, .88f}, end));
            corner.setShader(new RadialGradient(w, 0, w * .34f, black(.72f), 0, end));
        } else {
            down.setShader(new LinearGradient(0, 0, 0, h, new int[] {0, black(.5f), black(.88f)}, new float[] {.48f, .74f, .96f}, end));
            RadialGradient soft = new RadialGradient(0, 0, 1, new int[] {black(.66f), black(.5f), 0}, new float[] {0, .45f, 1f}, end);
            android.graphics.Matrix oval = new android.graphics.Matrix(); // 1050 x 560 of 1920 x 1080, round the time's middle
            oval.setScale(w * .547f, h * .519f);
            oval.postTranslate(w * .08f, h * .10f);
            soft.setLocalMatrix(oval);
            clock.setShader(soft);
            side.setShader(new LinearGradient(0, 0, w, 0, new int[] {black(.93f), black(.86f), black(.6f), black(.24f), 0}, new float[] {0, .18f, .32f, .46f, .60f}, end));
        }
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        boolean names = page == AppPage.NAMES;
        down.setAlpha(names ? Math.round(255 * low) : 255);
        if (!names || low > 0) c.drawRect(0, h * .34f, w, h, down);
        if (names) c.drawRect(0, 0, w * .6f, h, side);
        if (page == AppPage.QUIET) c.drawRect(0, 0, w * .63f, h * .62f, clock);
        else if (!names) c.drawRect(w * .56f, 0, w, w * .44f, corner);
    }
}
