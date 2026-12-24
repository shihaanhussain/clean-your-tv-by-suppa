package tv.suppa.home;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;

/**
 * The page's apps (2.0.0): {@link WidePanel}s where {@link AppPage} puts them in the layout you chose, over the whole
 * screen. One animator moves them all, and the white ring with them. The one you were last on stays open while you're
 * elsewhere on the page.
 */
final class WideRowView extends LinearLayout {
    static final long MOVE_MS = 340;
    static final PathInterpolator EASE = new PathInterpolator(.16f, 1f, .3f, 1f);

    /** px of this screen for one of a 1920 wide one: the page fills the screen whatever the interface size. */
    static float z() { return U.W / 1920f; }

    private final float z = z();
    private final int page;
    /** Logos without tiles: only the one you're on has one. */
    private final boolean bare;
    /** px on a 1920 screen: the ring's width, how far outside the panel it runs, its corners. */
    private final int thick, around, round;
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Under the tile you're on in the quiet row. */
    private final android.text.TextPaint name = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    /** Each panel's left, top, width and height now, then the ring's (px at 1920); where they came from and where they go. */
    private float[] now = {}, from = {}, to = {};
    private int slid, openAt;
    private Object openTag, movingTag;
    /** The panels {@link #now} is about, by their tags. */
    private java.util.List<Object> tags = new java.util.ArrayList<>();
    private boolean snow;
    private ValueAnimator run;

    WideRowView(Context c, int page) {
        super(c);
        this.page = page;
        bare = U.bare(c);
        thick = page == AppPage.WIDE ? 7 : page == AppPage.QUIET ? 5 : 6;
        around = page == AppPage.WIDE ? 14 : page == AppPage.QUIET ? 9 : 13;
        round = (page == AppPage.WIDE ? WideRow.RADIUS : page == AppPage.NAMES ? AppPage.LOGO_R : AppPage.TILE_R) + around - (page == AppPage.WIDE ? 1 : 0);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(thick * z);
        name.setTypeface(V.font(c, 650));
        name.setTextSize(38 * z);
        name.setLetterSpacing(-0.01f);
        name.setTextAlign(Paint.Align.CENTER);
        name.setColor(0xFFFFFFFF);
        name.setShadowLayer(10 * z, 0, z, 0x99000000);
        // lit from above, blue in its own shade, with a soft edge: it also shows on a white panel
        flakes.setShader(new android.graphics.LinearGradient(0, -6 * z, 0, 22 * z, 0xFFFFFFFF, 0xFFC9DCF0, android.graphics.Shader.TileMode.CLAMP));
        flakes.setShadowLayer(5 * z, 0, 3 * z, 0x66122436);
        setClipChildren(false);
    }

    /** The app you were last on, by its tag; and the one to start on, when the page was built again. */
    Object openTag() { return openTag; }
    void start(Object tag) { openTag = tag; }

    /** The panel you're on, or were on last; the first one after the app has gone. Null when there are none yet. */
    View openPanel() {
        find();
        return getChildCount() == 0 ? null : getChildAt(openAt);
    }

    /** The panel that got focus opens, the one before closes. */
    void open(View panel, boolean animate) {
        openTag = panel.getTag();
        aim(animate);
    }

    /** The app being moved ({@code tag}; null: none): its ring is in the accent colour, wherever focus is. */
    void moving(Object tag) { movingTag = tag; invalidate(); }

    /** While it snows it lies on every panel. */
    void snow(boolean on) {
        if (on == snow) return;
        snow = on;
        invalidate();
    }

    private final Paint flakes = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Path heap = new android.graphics.Path();

    /** The snow on one panel: a little above its top, a little over its front, round its corners. */
    private void heap(Canvas c, float x, float y0, float w, int seed) {
        final float r = round - around - (page == AppPage.WIDE ? 0 : 1);
        heap.rewind();
        for (int pass = 0; pass < 2; pass++) for (float k = 0; k <= w; k += 6) {
            float px = pass == 0 ? k : w - k, in = Math.min(px, w - px), corner = in >= r ? 0 : r - (float) Math.sqrt(r * r - (r - in) * (r - in));
            float d = WideRow.drift(px, w, seed), y = corner + (pass == 0 ? -0.25f * d : 0.75f * d);
            if (pass == 0 && k == 0) heap.moveTo(px * z, y * z);
            else heap.lineTo(px * z, y * z);
        }
        heap.close();
        c.save();
        c.translate(x * z, y0 * z);
        c.drawPath(heap, flakes);
        c.restore();
    }

    private void find() {
        int n = getChildCount();
        for (int i = 0; i < n; i++) if (openTag != null && openTag.equals(getChildAt(i).getTag())) { openAt = i; return; }
        openAt = Math.max(0, Math.min(openAt, n - 1));
    }

    private void aim(boolean animate) {
        find();
        int n = getChildCount();
        java.util.List<Object> is = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) is.add(getChildAt(i).getTag());
        if (!is.equals(tags)) {
            float[] moved = WideRow.carry(now, tags, is);
            now = moved != null ? moved : new float[0];
            tags = is;
            to = new float[0]; // what was running was for the old order
        }
        slid = AppPage.slide(page, n, openAt, slid);
        float[] goal = AppPage.place(page, n, openAt, slid);
        if (run != null && run.isRunning() && java.util.Arrays.equals(goal, to)) return;
        if (run != null) run.cancel();
        to = goal;
        if (!animate || now.length != goal.length) {
            now = goal.clone();
            show();
            return;
        }
        from = now.clone();
        run = ValueAnimator.ofFloat(0f, 1f);
        run.setDuration(MOVE_MS);
        run.setInterpolator(EASE);
        run.addUpdateListener(a -> {
            float f = (Float) a.getAnimatedValue();
            if (now.length != to.length || from.length != to.length) return;
            for (int i = 0; i < now.length; i++) now[i] = from[i] + (to[i] - from[i]) * f;
            show();
        });
        run.start();
    }

    private void show() {
        for (int i = 0; i < getChildCount() && 4 * i + 7 < now.length; i++) {
            View v = getChildAt(i);
            float l = now[4 * i], t = now[4 * i + 1], w = now[4 * i + 2], h = now[4 * i + 3];
            // whole, not edge by edge: Android passes OK only to a view that was laid out, and takes the highlight off
            // one that's narrower than nothing, even for a moment
            v.layout(Math.round(l * z), Math.round(t * z), Math.round((l + w) * z), Math.round((t + h) * z));
            v.invalidateOutline();
            if (v instanceof WidePanel) ((WidePanel) v).setOpen(AppPage.opened(page, w, h));
        }
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        for (int i = 0; i < getChildCount(); i++) { // they draw themselves at whatever size show() gives them
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(Math.round(WideRow.OPEN * z), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(WideRow.HEIGHT * z), MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(U.W, U.H);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (now.length != 4 * getChildCount() + 4 || run == null || !run.isRunning()) aim(false);
        else show();
    }

    @Override protected void dispatchDraw(Canvas c) {
        if (page != AppPage.NAMES) { row(c); return; }
        c.save(); // a long list ends below the small clock and the buttons
        c.clipRect(0, (AppPage.LIST_TOP - 6) * z, getWidth(), getHeight());
        row(c);
        c.restore();
    }

    private void row(Canvas c) {
        super.dispatchDraw(c);
        final int n = getChildCount(), k = 4 * n;
        if (n == 0 || now.length != k + 4) return;
        View on = getChildAt(openAt);
        if (snow && page == AppPage.NAMES) heap(c, now[k] + on.getTranslationX() / z, now[k + 1], now[k + 2], seed(on, openAt)); // on its logo
        else if (snow) for (int i = 0; i < n; i++) if (!bare || getChildAt(i).isFocused()) heap(c, now[4 * i] + getChildAt(i).getTranslationX() / z, now[4 * i + 1], now[4 * i + 2], seed(getChildAt(i), i));
        boolean moved = movingTag != null && movingTag.equals(on.getTag());
        if (!moved && !on.isFocused()) return;
        if (page == AppPage.QUIET) name(c, on);
        if (!moved && page == AppPage.NAMES) return; // its size says it
        ring.setColor(moved ? V.accent() : 0xFFFFFFFF);
        float x = now[k] * z + on.getTranslationX(), y = now[k + 1] * z, out = (around - thick / 2f) * z, r = (round - thick / 2f) * z;
        c.drawRoundRect(x - out, y - out, x + now[k + 2] * z + out, y + now[k + 3] * z + out, r, r, ring);
    }

    private static int seed(View v, int i) { return v.getTag() == null ? i : v.getTag().hashCode() & 7; }

    /** The quiet row: the name of the one you're on, under its middle, whole on screen. */
    private void name(Canvas c, View on) {
        final int k = 4 * getChildCount();
        CharSequence s = on.getContentDescription();
        if (s == null) return;
        s = android.text.TextUtils.ellipsize(s, name, 620 * z, android.text.TextUtils.TruncateAt.END);
        float half = name.measureText(s, 0, s.length()) / 2f, edge = (AppPage.LEFT - around) * z;
        float x = Math.max(edge + half, Math.min((WideRow.RIGHT - 20) * z - half, (now[k] + now[k + 2] / 2) * z));
        c.drawText(s, 0, s.length(), x, (now[k + 1] + now[k + 3] + 56) * z, name);
    }
}
