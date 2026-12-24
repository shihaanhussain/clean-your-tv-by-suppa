package tv.suppa.home;

import android.content.Context;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The shows you haven't finished, small at the bottom of the wide page (2.0.0): five pictures, and beside them the
 * name of the one you're on with what's left of it. Nothing at all when there are none.
 */
final class ShowStrip extends FrameLayout {
    static final int ON_SCREEN = 5;
    /** px on a 1920 screen: a card, the one you're on, the gap, the row's bottom. */
    private static final int W = 88, H = 92, ON_W = 104, ON_H = 112, GAP = 14, BOTTOM = 1040, RADIUS = 16;

    private final float z = WideRowView.z();
    private final List<Nuvio.Item> items = new ArrayList<>();
    private final List<ImageView> cards = new ArrayList<>();
    private final TextView title, line;
    private final Consumer<Nuvio.Item> open, menu;
    private final Function<Nuvio.Item, String> about;
    private final Runnable emptied;
    private final java.util.function.BooleanSupplier still;
    private int at;
    /** px on a 1920 screen: where the row starts. */
    private int left = WideRow.LEFT;
    private Runnable moved;

    void setLeft1920(int px) { left = px; place(false); }

    /** Told whenever one of the shows gets or loses the highlight. */
    void onMove(Runnable r) { moved = r; }

    /** {@code about}: the line under a show's name; {@code emptied}: takes focus away before the last card goes. */
    ShowStrip(Context c, Consumer<Nuvio.Item> open, Consumer<Nuvio.Item> menu, Function<Nuvio.Item, String> about, Runnable emptied,
            java.util.function.BooleanSupplier still) {
        super(c);
        this.open = open;
        this.menu = menu;
        this.about = about;
        this.emptied = emptied;
        this.still = still;
        setClipChildren(false);
        title = words(c, 38, 720);
        line = words(c, 30, 500);
        line.setTextColor(0xFFEEF1F6);
        addView(title, words(960));
        addView(line, words(1004));
        setVisibility(GONE);
    }

    private TextView words(Context c, int px, int weight) {
        TextView t = V.text(c, "", 10, weight, 0xFFFFFFFF);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px * z);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private LayoutParams words(int top) {
        LayoutParams p = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
        p.topMargin = Math.round(top * z);
        return p;
    }

    /** The first card on screen: the one you're on in the middle, the row's ends kept full. */
    static int first(int count, int at) { return Math.max(0, Math.min(count - ON_SCREEN, at - ON_SCREEN / 2)); }

    boolean has() { return !items.isEmpty(); }

    boolean holds(View f) { return f != null && f.getParent() == this; }

    /** The card you were last on. */
    View card() { return cards.get(at); }

    /** Focus to it. */
    boolean focus() { return has() && cards.get(at).requestFocus(); }

    /** One card along; false at the row's end. */
    boolean step(boolean right) {
        int to = at + (right ? 1 : -1);
        return to >= 0 && to < cards.size() && cards.get(to).requestFocus();
    }

    /** Filled again: the same show stays the one you're on, or the one in its place. */
    void fill(List<Nuvio.Item> next) {
        boolean had = holds(findFocus());
        String was = has() ? items.get(at).key() : null;
        items.clear();
        items.addAll(next);
        if (had && items.isEmpty()) emptied.run();
        List<String> keys = new ArrayList<>();
        for (Nuvio.Item it : items) keys.add(it.key());
        at = Math.max(0, HomeActivity.preservedIndex(keys, was, at));
        List<ImageView> old = new ArrayList<>(cards);
        cards.clear();
        for (int i = 0; i < items.size(); i++) cards.add(card(items.get(i), i));
        setVisibility(items.isEmpty() ? GONE : VISIBLE);
        if (had && !items.isEmpty()) cards.get(at).requestFocus(); // the new card has it before the old one goes
        for (ImageView v : old) removeViewAt(indexOfChild(v));
        place(false);
    }

    private ImageView card(final Nuvio.Item it, final int i) {
        final Card v = new Card(getContext(), it.progress());
        v.setId(View.generateViewId());
        v.setTag("show:" + it.key());
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        v.setBackgroundColor(0xFF2A2F3A);
        v.setFocusable(true);
        v.setFocusableInTouchMode(true);
        v.setDefaultFocusHighlightEnabled(false);
        v.setContentDescription(it.title);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View o, Outline out) { out.setRoundRect(0, 0, o.getWidth(), o.getHeight(), RADIUS * z); }
        });
        v.setClipToOutline(true);
        v.setPivotX(0);
        v.setPivotY(ON_H * z);
        v.setOnFocusChangeListener((x, has) -> {
            if (has) at = i;
            place(true);
            if (moved != null) moved.run();
        });
        v.setOnClickListener(x -> open.accept(it));
        v.setOnLongClickListener(x -> { menu.accept(it); return true; });
        LayoutParams p = new LayoutParams(Math.round(ON_W * z), Math.round(ON_H * z), Gravity.TOP | Gravity.START);
        p.topMargin = Math.round((BOTTOM - ON_H) * z);
        addView(v, p);
        paint(v, it);
        return v;
    }

    private void paint(final ImageView v, Nuvio.Item it) {
        String art = Img.sized(it.cardArt(), "w500");
        if (!TextUtils.isEmpty(art)) Img.load(getContext(), art, Math.round(ON_H * z * 16 / 9), b -> { if (b != null) v.setImageBitmap(b); });
    }

    /** The cards you're not on: a little greyer and darker. */
    private final ColorMatrixColorFilter quiet = quiet();

    /** The accent colour changed with the picture. */
    void recolour() { for (ImageView v : cards) v.invalidate(); }

    /** A show's picture, with how far you are along its bottom. */
    private static final class Card extends ImageView {
        private final float done, z = WideRowView.z();
        private final android.graphics.Paint bar = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        Card(Context c, float done) { super(c); this.done = done; }

        @Override protected void onDraw(android.graphics.Canvas c) {
            super.onDraw(c);
            if (done <= 0f) return;
            float l = 14 * z, r = getWidth() - 14 * z, b = getHeight() - 13 * z, t = b - 7 * z, x = 3.5f * z;
            bar.setColor(0x8C000000);
            c.drawRoundRect(l, t, r, b, x, x, bar);
            bar.setColor(V.accent());
            c.drawRoundRect(l, t, l + Math.max(7 * z, (r - l) * done), b, x, x, bar);
        }
    }

    private static ColorMatrixColorFilter quiet() {
        ColorMatrix m = new ColorMatrix(), dim = new ColorMatrix();
        m.setSaturation(0.6f);
        dim.setScale(0.86f, 0.86f, 0.86f, 1f);
        m.postConcat(dim);
        return new ColorMatrixColorFilter(m);
    }

    private boolean held;

    /** On: the cards stay as they are, wherever focus goes. Off: they're where they belong, at once. */
    void hold(boolean on) {
        held = on;
        if (!on) place(false);
    }

    private void place(boolean animate) {
        if (held) return;
        int n = cards.size(), first = first(n, at);
        float x = this.left;
        for (int i = 0; i < n; i++) {
            ImageView v = cards.get(i);
            boolean shown = i >= first && i < first + ON_SCREEN, on = i == at && v.isFocused();
            float w = on ? ON_W : W, h = on ? ON_H : H;
            v.setColorFilter(on ? null : quiet);
            GradientDrawable ring = null;
            if (on) {
                ring = new GradientDrawable();
                ring.setCornerRadius(RADIUS * z);
                ring.setStroke(Math.round(5 * z), 0xFFFFFFFF);
            }
            v.setForeground(ring);
            v.animate().cancel();
            float tx = shown || i > first ? x : this.left, a = shown ? 1f : 0f;
            if (animate && !still.getAsBoolean()) {
                v.animate().translationX(tx * z).scaleX(w / ON_W).scaleY(h / ON_H).alpha(a).setDuration(300).setInterpolator(WideRowView.EASE).start();
            } else {
                v.setTranslationX(tx * z);
                v.setScaleX(w / ON_W);
                v.setScaleY(h / ON_H);
                v.setAlpha(a);
            }
            if (shown) x += w + GAP;
        }
        int words = Math.round((x + 16) * z);
        for (TextView t : new TextView[] {title, line}) {
            t.setMaxWidth(Math.round(WideRow.RIGHT * z) - words);
            t.setTranslationX(words);
        }
        refresh();
    }

    /** The name and the line again: when it ends moves with the clock. */
    void refresh() {
        if (!has()) return;
        for (int i = 0; i < cards.size(); i++) if (cards.get(i).getDrawable() == null) paint(cards.get(i), items.get(i)); // no answer last time
        Nuvio.Item it = items.get(at);
        title.setText(it.title);
        line.setText(about.apply(it));
    }
}
