package tv.suppa.home;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;

/**
 * The wide page's apps (2.0.0): {@link WidePanel}s side by side, where {@link WideRow} puts them. One animator moves
 * them all, and the white ring with them. The panel you were last on stays open while you're elsewhere on the page.
 */
final class WideRowView extends LinearLayout {
    static final long MOVE_MS = 340;
    static final PathInterpolator EASE = new PathInterpolator(.16f, 1f, .3f, 1f);
    /** px on a 1920 screen: the ring's width, how far outside the panel it runs, the room the view keeps for it. */
    private static final int RING = 7, AROUND = 14, ROOM = 24;

    /** px of this screen for one of a 1920 wide one: the page fills the screen whatever the interface size. */
    static float z() { return U.W / 1920f; }

    private final float z = z();
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Each panel's left and width now, then the ring's (px at 1920); where they came from and where they go. */
    private float[] now = {}, from = {}, to = {};
    private int slid, openAt;
    private Object openTag, movingTag;
    /** The panels {@link #now} is about, by their tags. */
    private java.util.List<Object> tags = new java.util.ArrayList<>();
    private boolean snow;
    private ValueAnimator run;

    WideRowView(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(RING * z);
        // lit from above, blue in its own shade, with a soft edge: it also shows on a white panel
        flakes.setShader(new android.graphics.LinearGradient(0, (ROOM - 6) * z, 0, (ROOM + 22) * z, 0xFFFFFFFF, 0xFFC9DCF0, android.graphics.Shader.TileMode.CLAMP));
        flakes.setShadowLayer(5 * z, 0, 3 * z, 0x66122436);
        setClipChildren(false);
    }

    /** Where the view goes on the page, and its height: px of this screen. */
    static int top() { return Math.round((WideRow.TOP - ROOM) * z()); }
    static int height() { return Math.round((WideRow.HEIGHT + 2 * ROOM) * z()); }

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
    private void heap(Canvas c, float x, float w, int seed) {
        final float r = 39;
        heap.rewind();
        for (int pass = 0; pass < 2; pass++) for (float k = 0; k <= w; k += 6) {
            float px = pass == 0 ? k : w - k, in = Math.min(px, w - px), corner = in >= r ? 0 : r - (float) Math.sqrt(r * r - (r - in) * (r - in));
            float d = WideRow.drift(px, w, seed), y = ROOM + corner + (pass == 0 ? -0.25f * d : 0.75f * d);
            if (pass == 0 && k == 0) heap.moveTo((x + px) * z, y * z);
            else heap.lineTo((x + px) * z, y * z);
        }
        heap.close();
        c.drawPath(heap, flakes);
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
        slid = WideRow.scroll(n, openAt, slid);
        int[][] at = WideRow.place(n, openAt);
        float[] goal = new float[2 * n + 2];
        for (int i = 0; i < n; i++) {
            goal[2 * i] = at[i][0] - slid;
            goal[2 * i + 1] = at[i][1];
        }
        if (n > 0) {
            goal[2 * n] = goal[2 * openAt];
            goal[2 * n + 1] = goal[2 * openAt + 1];
        }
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
        int top = Math.round(ROOM * z), bottom = top + Math.round(WideRow.HEIGHT * z);
        for (int i = 0; i < getChildCount() && 2 * i + 1 < now.length; i++) {
            View v = getChildAt(i);
            v.setLeft(Math.round(now[2 * i] * z));
            v.setRight(Math.round((now[2 * i] + now[2 * i + 1]) * z));
            v.setTop(top);
            v.setBottom(bottom);
            v.invalidateOutline();
            if (v instanceof WidePanel) ((WidePanel) v).setOpen((now[2 * i + 1] - WideRow.CLOSED) / (WideRow.OPEN - WideRow.CLOSED));
        }
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(Math.round(WideRow.OPEN * z), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(WideRow.HEIGHT * z), MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(U.W, height());
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (now.length != 2 * getChildCount() + 2 || run == null || !run.isRunning()) aim(false);
        else show();
    }

    @Override protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        int n = getChildCount();
        if (n == 0 || now.length != 2 * n + 2) return;
        if (snow) for (int i = 0; i < n; i++) {
            Object tag = getChildAt(i).getTag();
            heap(c, now[2 * i] + getChildAt(i).getTranslationX() / z, now[2 * i + 1], tag == null ? i : tag.hashCode() & 7);
        }
        View on = getChildAt(openAt);
        boolean moved = movingTag != null && movingTag.equals(on.getTag());
        if (!moved && !on.isFocused()) return;
        ring.setColor(moved ? V.accent() : 0xFFFFFFFF);
        float x = now[2 * n] * z + on.getTranslationX(), out = (AROUND - RING / 2f) * z, r = (53 - RING / 2f) * z;
        c.drawRoundRect(x - out, ROOM * z - out, x + now[2 * n + 1] * z + out, (ROOM + WideRow.HEIGHT) * z + out, r, r, ring);
    }
}
