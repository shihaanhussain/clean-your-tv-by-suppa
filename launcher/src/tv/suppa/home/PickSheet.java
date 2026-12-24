package tv.suppa.home;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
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

/**
 * Pick for me's two questions (2.1.0): a film or a series, and the mood. The first answer of each is "whichever", so OK
 * twice picks anything. Back goes to the first question again, then away.
 */
final class PickSheet {
    interface Done { void picked(int kind, int mood); }

    private final Activity act;
    private final FrameLayout host;
    private final Done done;
    private final List<ViewGroup> blocked = new ArrayList<>();
    private final List<Integer> was = new ArrayList<>();
    private FrameLayout overlay;
    private LinearLayout page;
    private View back;
    private int kind;
    private boolean second;

    PickSheet(Activity a, FrameLayout host, Done done) { act = a; this.host = host; this.done = done; }

    boolean isOpen() { return overlay != null; }

    void show() {
        if (isOpen()) return;
        back = act.getCurrentFocus();
        for (int i = 0; i < host.getChildCount(); i++) {
            if (!(host.getChildAt(i) instanceof ViewGroup)) continue;
            ViewGroup v = (ViewGroup) host.getChildAt(i);
            blocked.add(v);
            was.add(v.getDescendantFocusability());
            v.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        }
        overlay = new FrameLayout(act);
        overlay.setClickable(true);
        overlay.setClipChildren(false);
        overlay.setBackgroundColor(0xFF000000 | V.BG);
        Bitmap b = Glass.latestBlurred();
        if (b != null) {
            ImageView art = V.image(act, ImageView.ScaleType.CENTER_CROP);
            art.setImageBitmap(b);
            overlay.addView(art, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        }
        View veil = new View(act);
        veil.setBackgroundColor(V.under(0xA6));
        overlay.addView(veil, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        overlay.setAlpha(0f);
        host.addView(overlay, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        overlay.bringToFront();
        overlay.animate().alpha(1f).setDuration(200).start();
        ask(false, PickForMe.ANY);
    }

    private void ask(boolean mood, int on) {
        second = mood;
        final LinearLayout old = page;
        page = U.col(act);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setClipChildren(false);
        page.addView(V.caps(act, Tr.s(R.string.pk_step, mood ? 2 : 1, 2), 10f, V.accent()), new LinearLayout.LayoutParams(U.WRAP, U.WRAP));
        TextView q = V.text(act, mood ? Tr.s(R.string.pk_mood) : Tr.s(R.string.pk_what), 36, 750, V.TEXT);
        q.setLetterSpacing(-0.025f);
        q.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(U.WRAP, U.WRAP);
        qp.topMargin = V.dp(12);
        page.addView(q, qp);
        LinearLayout row = U.row(act);
        row.setClipChildren(false);
        String[][] t = mood ? new String[][] {{Tr.s(R.string.pk_any), Tr.s(R.string.pk_any_sub)}, {Tr.s(R.string.pk_light), Tr.s(R.string.pk_light_sub)},
                        {Tr.s(R.string.pk_grip), Tr.s(R.string.pk_grip_sub)}}
                : new String[][] {{Tr.s(R.string.pk_either), Tr.s(R.string.pk_either_sub)}, {Tr.s(R.string.film), Tr.s(R.string.pk_film_sub)},
                        {Tr.s(R.string.one_series), Tr.s(R.string.pk_series_sub)}};
        View first = null;
        for (int i = 0; i < t.length; i++) {
            View tile = tile(i, t.length, t[i][0], t[i][1]);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(V.dp(V.still(220)), V.dp(V.still(110)));
            if (i > 0) p.leftMargin = V.dp(14);
            row.addView(tile, p);
            if (i == on) first = tile;
        }
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(U.WRAP, U.WRAP);
        rp.topMargin = V.dp(30);
        page.addView(row, rp);
        TextView hint = V.text(act, mood ? " " : Tr.s(R.string.pk_hint), 12, 400, U.alpha(V.TEXT, 0.62f));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(U.WRAP, U.WRAP);
        hp.topMargin = V.dp(28);
        page.addView(hint, hp);
        overlay.addView(page, U.flp(U.WRAP, U.WRAP, Gravity.CENTER));
        V.unclipAll(page);
        if (old != null) overlay.removeView(old);
        page.setAlpha(0f);
        page.animate().alpha(1f).setDuration(220).start();
        first.requestFocus();
    }

    private View tile(final int at, final int all, String name, String sub) {
        final LinearLayout t = U.col(act);
        t.setGravity(Gravity.CENTER);
        t.setPadding(V.dp(10), 0, V.dp(10), 0);
        t.setFocusable(true);
        t.setFocusableInTouchMode(true);
        t.setDefaultFocusHighlightEnabled(false);
        t.setContentDescription(name);
        TextView n = V.text(act, name, 19, 700, V.TEXT);
        n.setGravity(Gravity.CENTER);
        n.setMaxLines(2);
        t.addView(n);
        TextView s = V.text(act, sub, 11.5f, 400, U.alpha(V.TEXT, 0.68f));
        s.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(U.WRAP, U.WRAP);
        sp.topMargin = V.dp(6);
        t.addView(s, sp);
        final GradientDrawable idle = V.shape(V.over(0xCC), 20, 0), on = V.shape(U.mix(0xFF000000 | V.BG, 0xFFFFFFFF, 0.13f), 20, 0);
        idle.setStroke(Math.max(1, V.dp(1)), 0x2BFFFFFF);
        on.setStroke(Math.max(2, V.dp(2.5f)), V.FOCUS);
        t.setBackground(idle);
        t.setOnFocusChangeListener((v, has) -> {
            t.setBackground(has ? on : idle);
            t.animate().scaleX(has ? 1.04f : 1f).scaleY(has ? 1.04f : 1f).setDuration(V.FOCUS_MS).start();
        });
        // the ends of the row, and nothing above or below it
        t.setOnKeyListener((v, code, e) -> code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
                || code == KeyEvent.KEYCODE_DPAD_LEFT && at == 0 || code == KeyEvent.KEYCODE_DPAD_RIGHT && at == all - 1);
        t.setOnClickListener(v -> {
            if (!second) { kind = at; ask(true, PickForMe.ANY); return; }
            dismiss(true);
            done.picked(kind, at);
        });
        return t;
    }

    boolean handleBack() {
        if (!isOpen()) return false;
        if (second) ask(false, kind);
        else dismiss(true);
        return true;
    }

    /** {@code focus}: back to the button it came from. */
    void dismiss(boolean focus) {
        if (!isOpen()) return;
        final View gone = overlay;
        overlay = null;
        page = null;
        for (int i = 0; i < blocked.size(); i++) blocked.get(i).setDescendantFocusability(was.get(i));
        blocked.clear();
        was.clear();
        if (focus && back != null && back.isAttachedToWindow()) back.requestFocus(); // before it goes: focus never lands anywhere else
        back = null;
        gone.animate().alpha(0f).setDuration(200).withEndAction(() -> host.removeView(gone)).start();
    }
}
