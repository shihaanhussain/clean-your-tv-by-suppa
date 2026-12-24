package tv.suppa.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The kids' home (2.1.0): over all of Home, large tiles of only the apps you chose, and what's left of the day's TV time.
 * It stays, also after a restart, until a grown-up types the PIN. Home gives it every key ({@link #key}), so nothing of
 * Home's own can be reached; an app from anywhere else asks for the PIN ({@link KidLock#check}).
 */
final class KidsHome {
    /** px on a 1920 screen: the page's edge, the room between two tiles, the first tile's top. */
    private static final int EDGE = 96, GAP = 36, TOP = 262, LOW = 1010;

    private final HomeActivity act;
    private final FrameLayout host;
    private final float z = U.W / 1920f;
    private FrameLayout page;
    private ImageView art;
    private TextView left;
    private LinearLayout grid;
    private View out;
    /** The tile that had the highlight last. */
    private View last;
    private List<String> shown = new ArrayList<>();
    /** Home's own layers, back once it closes. */
    private final List<View> under = new ArrayList<>();
    private final List<ViewGroup> blocked = new ArrayList<>();
    private final List<Integer> was = new ArrayList<>();

    KidsHome(HomeActivity a, FrameLayout host) { act = a; this.host = host; }

    boolean isOpen() { return page != null; }

    private int px(float v) { return Math.round(v * z); }

    /** How many tiles go beside each other: up to three large ones, then four; twelve fit. */
    static int across(int apps) { return apps <= 3 ? 3 : 4; }

    /** A tile's width and height (px on a 1920 screen), so all of them and their names fit. */
    static int[] tile(int apps) {
        int n = across(apps), rows = Math.max(1, (apps + n - 1) / n), w = (1920 - 2 * EDGE - (n - 1) * GAP) / n;
        int h = Math.min(Math.round(w * 0.6f), (LOW - TOP - (rows - 1) * 22) / rows - 62);
        return new int[] {w, h};
    }

    void show(List<Apps.App> all, Bitmap picture) {
        if (!isOpen()) build(picture);
        fill(all);
        time();
        if (!page.hasFocus()) focus();
    }

    /** The highlight: where it was, else on the first app, else on the way out. */
    private void focus() {
        final View f = last != null && last.isAttachedToWindow() ? last : out;
        f.requestFocus();
        f.post(() -> { if (isOpen() && !page.hasFocus()) f.requestFocus(); }); // Android may still take it as the page comes back
    }

    private void build(Bitmap picture) {
        page = new FrameLayout(act);
        page.setClickable(true);
        page.setFocusable(false); // clickable alone lets it take the highlight itself, and then no tile has it
        page.setClipChildren(false);
        page.setBackgroundColor(0xFF000000 | V.BG);
        art = V.image(act, ImageView.ScaleType.CENTER_CROP);
        page.addView(art, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        picture(picture);
        View low = new View(act), high = new View(act);
        low.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[] {V.under(V.black ? 0xFF : 0xDC), V.under(0x90), V.under(0x24)}));
        high.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] {V.under(0xC4), V.under(0)}));
        page.addView(low, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        page.addView(high, U.flp(U.MATCH, px(400), Gravity.TOP));

        LinearLayout head = U.col(act);
        TextView t = V.text(act, Tr.s(R.string.kh_title), 31, 750, V.TEXT);
        t.setLetterSpacing(-0.02f);
        head.addView(t, new LinearLayout.LayoutParams(U.WRAP, U.WRAP));
        left = V.text(act, "", 14, 500, U.alpha(V.TEXT, 0.88f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(U.WRAP, U.WRAP);
        lp.topMargin = V.dp(6);
        head.addView(left, lp);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(U.WRAP, U.WRAP, Gravity.TOP | Gravity.START);
        hp.setMargins(px(EDGE), px(70), 0, 0);
        page.addView(head, hp);

        out = grownUps();
        FrameLayout.LayoutParams op = new FrameLayout.LayoutParams(U.WRAP, V.dp(36), Gravity.TOP | Gravity.END);
        op.setMargins(0, px(80), px(EDGE), 0);
        page.addView(out, op);

        grid = U.col(act);
        grid.setClipChildren(false);
        page.addView(grid);
        // above anything raised on Home
        float top = 0;
        for (int i = 0; i < host.getChildCount(); i++) {
            View v = host.getChildAt(i);
            top = Math.max(top, v.getZ());
            if (v instanceof ViewGroup) { // hidden isn't enough: Home still gives its first app the highlight when you come back
                blocked.add((ViewGroup) v);
                was.add(((ViewGroup) v).getDescendantFocusability());
                ((ViewGroup) v).setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            }
            if (v.getVisibility() != View.VISIBLE) continue;
            v.setVisibility(View.INVISIBLE); // nothing under it is drawn
            under.add(v);
        }
        page.setOutlineProvider(null);
        page.setTranslationZ(top + 4);
        host.addView(page, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
    }

    /** Home's photo behind it, also one that only comes now. */
    void picture(Bitmap b) { if (b != null && !b.isRecycled()) art.setImageBitmap(b); }

    /** The button out: small, at the far end, and only the PIN opens it. */
    private View grownUps() {
        final LinearLayout b = U.row(act);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(V.dp(16), 0, V.dp(18), 0);
        b.setFocusable(true);
        b.setFocusableInTouchMode(true);
        b.setDefaultFocusHighlightEnabled(false);
        b.setContentDescription(Tr.s(R.string.kh_out));
        Lock lock = new Lock(act);
        b.addView(lock, new LinearLayout.LayoutParams(V.dp(13), V.dp(15)));
        TextView t = V.text(act, Tr.s(R.string.kh_out), 12, 650, V.TEXT);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(U.WRAP, U.WRAP);
        tp.leftMargin = V.dp(9);
        b.addView(t, tp);
        final GradientDrawable idle = V.shape(0xB81A1816, 18, 0), on = V.shape(0xE62C2926, 18, 0);
        idle.setStroke(Math.max(1, V.dp(1)), 0x33FFFFFF);
        on.setStroke(Math.max(2, V.dp(2)), V.FOCUS);
        b.setBackground(idle);
        b.setOnFocusChangeListener((v, has) -> b.setBackground(has ? on : idle));
        b.setOnClickListener(v -> LockActivity.ask(act, act::leaveKidsHome));
        return b;
    }

    /** The apps you chose that are on this TV; the same ones as before: nothing changes under the highlight. */
    private void fill(List<Apps.App> all) {
        Set<String> chosen = KidLock.kids(act);
        List<Apps.App> apps = new ArrayList<>();
        List<String> now = new ArrayList<>();
        for (Apps.App a : all) if (chosen.contains(a.pkg) && !now.contains(a.pkg) && now.size() < KidLock.KIDS_MAX) { apps.add(a); now.add(a.pkg); }
        if (now.equals(shown) && grid.getChildCount() > 0) return;
        shown = now;
        grid.removeAllViews();
        final int n = across(apps.size());
        final int[] size = tile(apps.size());
        LinearLayout row = null;
        View first = null;
        for (int i = 0; i < apps.size(); i++) {
            if (i % n == 0) {
                row = U.row(act);
                row.setClipChildren(false);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(U.WRAP, U.WRAP);
                if (i > 0) rp.topMargin = px(22);
                grid.addView(row, rp);
            }
            View t = tile(apps.get(i), size, apps.size());
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(px(size[0]), U.WRAP);
            if (i % n > 0) p.leftMargin = px(GAP);
            row.addView(t, p);
            if (first == null) first = t;
        }
        // three or fewer stand in the middle of the screen's lower part, more fill it from the top
        FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(U.WRAP, U.WRAP, Gravity.TOP | Gravity.START);
        gp.setMargins(px(EDGE), px(apps.size() <= 3 ? 420 : TOP), 0, 0);
        grid.setLayoutParams(gp);
        last = first;
        focus();
    }

    private View tile(final Apps.App a, int[] size, int all) {
        final LinearLayout col = U.col(act);
        col.setClipChildren(false);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setFocusable(true);
        col.setFocusableInTouchMode(true);
        col.setDefaultFocusHighlightEnabled(false);
        col.setContentDescription(a.label);
        final Tile t = new Tile(act, a, px(size[0]), px(size[1]));
        col.addView(t, new LinearLayout.LayoutParams(px(size[0]), px(size[1])));
        final TextView name = V.text(act, a.label, all <= 3 ? 17 : 13.5f, 650, U.alpha(V.TEXT, 0.9f));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(U.WRAP, U.WRAP);
        np.topMargin = px(all <= 3 ? 24 : 12);
        col.addView(name, np);
        col.setOnFocusChangeListener((v, has) -> {
            t.on(has);
            if (has) last = v;
            name.setTextColor(has ? V.TEXT : U.alpha(V.TEXT, 0.9f));
            t.animate().scaleX(has ? 1.03f : 1f).scaleY(has ? 1.03f : 1f).setDuration(V.FOCUS_MS).start();
        });
        col.setOnClickListener(v -> Apps.launch(act, a, false));
        return col;
    }

    /** What's left of today; nothing when there is no limit. */
    void time() {
        if (!isOpen()) return;
        int min = KidLock.minutesLeft(KidLock.allowed(act), KidLock.used(act));
        left.setVisibility(min < 0 || min > 24 * 60 ? View.GONE : View.VISIBLE); // "the rest of today" was given: no limit either
        left.setText(min <= 0 ? Tr.s(R.string.kh_up) : Tr.n(R.plurals.kh_left, min));
    }

    /** What a key may do here: 1 the arrows and OK, on its own tiles; 0 the TV's own (sound, power, playing); -1 nothing. */
    static int allows(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER: return 1;
            case KeyEvent.KEYCODE_VOLUME_UP: case KeyEvent.KEYCODE_VOLUME_DOWN: case KeyEvent.KEYCODE_VOLUME_MUTE:
            case KeyEvent.KEYCODE_MUTE: case KeyEvent.KEYCODE_POWER: case KeyEvent.KEYCODE_SLEEP: return 0;
            default: return -1;
        }
    }

    boolean key(KeyEvent e) {
        int may = allows(e.getKeyCode());
        if (may == 0) return false; // the TV does it
        return may < 0 || act.getWindow().superDispatchKeyEvent(e); // an arrow no tile uses: Android moves the highlight
    }

    void close() {
        if (!isOpen()) return;
        host.removeView(page);
        page = null;
        shown = new ArrayList<>();
        for (View v : under) v.setVisibility(View.VISIBLE);
        under.clear();
        for (int i = 0; i < blocked.size(); i++) blocked.get(i).setDescendantFocusability(was.get(i));
        blocked.clear();
        was.clear();
    }

    /** An app's tile: its logo made for this size, on the row's dark glass. */
    private static final class Tile extends View {
        private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG), letter = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String name;
        private volatile AppLogo.Mark mark;
        private volatile boolean tried;
        private boolean on;

        Tile(Context c, final Apps.App a, final int w, final int h) {
            super(c);
            name = a.label;
            rim.setStyle(Paint.Style.STROKE);
            letter.setTypeface(V.font(c, 700));
            letter.setColor(V.TEXT);
            letter.setTextSize(h * 0.42f);
            letter.setTextAlign(Paint.Align.CENTER);
            final Context app = c.getApplicationContext();
            U.IMG.execute(() -> {
                try {
                    if (a.art == null) a.art = AppArt.of(app, a, Apps.hasCustomIcon(app, a.pkg));
                    mark = AppLogo.own(a.art, w, h);
                    postInvalidate();
                    AppLogo.Mark s = AppLogo.service(app, AppLogo.link(a.pkg), w, h);
                    if (s != null) { mark = s; postInvalidate(); }
                } catch (Throwable ignored) {}
                tried = true; // none: its first letter
                postInvalidate();
            });
        }

        void on(boolean v) { on = v; invalidate(); }

        @Override protected void onDraw(Canvas c) {
            final AppLogo.Mark m = mark;
            float w = getWidth(), h = getHeight(), r = Math.min(V.dpf(24), h * 0.18f), line = V.dpf(on ? 3f : 1f), in = line / 2;
            body.setColor(m != null && m.tile != 0 ? m.tile : on ? 0xEE2C2926 : 0xCC1A1816);
            c.drawRoundRect(0, 0, w, h, r, r, body);
            if (m != null) c.drawBitmap(m.bitmap, Math.round((w - m.bitmap.getWidth()) / 2f), Math.round((h - m.bitmap.getHeight()) / 2f), null);
            else if (tried && name != null && !name.isEmpty()) c.drawText(new String(Character.toChars(name.codePointAt(0))), w / 2, h * 0.65f, letter);
            rim.setColor(on ? V.FOCUS : 0x2EFFFFFF);
            rim.setStrokeWidth(line);
            c.drawRoundRect(in, in, w - in, h - in, r - in, r - in, rim);
        }
    }

    private static final class Lock extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Lock(Context c) { super(c); p.setColor(V.TEXT); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = w * 0.14f;
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(0, h * 0.44f, w, h, w * 0.2f, w * 0.2f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s);
            android.graphics.Path a = new android.graphics.Path();
            float x = w * 0.22f;
            a.moveTo(x, h * 0.5f);
            a.lineTo(x, h * 0.32f);
            a.arcTo(x, s / 2, w - x, s / 2 + w - 2 * x, 180, 180, false);
            a.lineTo(w - x, h * 0.5f);
            c.drawPath(a, p);
        }
    }
}
