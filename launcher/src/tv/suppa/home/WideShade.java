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
 * quiet row: its bottom. The names: the left side (what's behind the time is under it, in {@link DepthImage}), and the bottom while the shows are there.
 */
final class WideShade extends View {
    static final int NONE = 0xFF101218;
    private static final int N = 12;
    private final Paint down = new Paint(), corner = new Paint(), side = new Paint();
    private final int page;
    /** The names: how much of the bottom's shade is there. */
    private float low;
    private boolean lowOn;
    private ValueAnimator lowRun;
    private int tone = NONE;
    private ValueAnimator run;

    /** No tiles under the logos: their part of the picture is darker. */
    private final boolean bare;

    WideShade(Context c, int page, boolean bare) { super(c); this.page = page; this.bare = bare; color(NONE); }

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
        side.setColorFilter(new PorterDuffColorFilter(c, PorterDuff.Mode.SRC_IN));
        invalidate();
    }

    private static int black(float a) { return Math.round(255 * a) << 24; }

    /**
     * How dark it gets going down, and where (parts of the height). On true black (2.1.0) it is all black from where the
     * apps stand; otherwise a little of the picture is left even there.
     */
    static float[][] fall(int page, boolean bare, boolean black) {
        if (page == AppPage.WIDE) return new float[][] {{0, black ? .70f : .62f, black ? 1f : .93f}, {.34f, black ? .58f : .60f, black ? .80f : .88f}};
        if (black) return new float[][] {{0, bare ? .72f : .6f, 1f}, {bare ? .42f : .46f, .62f, .74f}};
        return new float[][] {{0, bare ? .72f : .5f, bare ? .92f : .88f}, {bare ? .44f : .48f, .74f, .96f}};
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (w == 0 || h == 0) return;
        final Shader.TileMode end = Shader.TileMode.CLAMP;
        final float[][] f = fall(page, bare, V.black);
        down.setShader(new LinearGradient(0, 0, 0, h, new int[] {black(f[0][0]), black(f[0][1]), black(f[0][2])}, f[1], end));
        if (page == AppPage.WIDE) {
            corner.setShader(new RadialGradient(w, 0, w * .34f, black(.72f), 0, end));
        } else {
            side.setShader(new LinearGradient(0, 0, w, 0, new int[] {black(V.black ? 1f : .93f), black(.86f), black(.6f), black(.24f), 0}, new float[] {0, .18f, .32f, .46f, .60f}, end));
        }
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        boolean names = page == AppPage.NAMES;
        down.setAlpha(names ? Math.round(255 * low) : 255);
        if (!names || low > 0) c.drawRect(0, h * .34f, w, h, down);
        if (names) c.drawRect(0, 0, w * .6f, h, side);
        if (page == AppPage.WIDE) c.drawRect(w * .56f, 0, w, w * .44f, corner);
    }
}
