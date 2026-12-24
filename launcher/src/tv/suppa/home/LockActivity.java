package tv.suppa.home;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.PowerManager;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Child lock's PIN (2.0.0): over a locked app, over any app when the day's time is up, and in Settings. */
public class LockActivity extends Activity {
    private static final int SET = 3, CHECK = 4; // besides KidLock.APP and KidLock.TIME
    private static final String MODE = "mode", PKG = "pkg";
    /** What Settings does once the PIN is right; Settings and this screen live and go together. */
    private static Runnable then;

    private int mode;
    private String pkg, typed = "", first;
    private LinearLayout page, dots;
    private TextView title, line;

    /** Over the app in front, in a task of its own: gone, the app is there again as it was. */
    static void show(Context c, int verdict, String pkg) {
        c.startActivity(new Intent(c, LockActivity.class).putExtra(MODE, verdict).putExtra(PKG, pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }

    /** From Settings: the PIN, or a new one while there is none. */
    static void ask(Activity a, Runnable ok) { start(a, KidLock.on(a) ? CHECK : SET, ok); }

    static void change(Activity a, Runnable ok) { start(a, SET, ok); }

    private static void start(Activity a, int mode, Runnable ok) {
        then = ok;
        a.startActivity(new Intent(a, LockActivity.class).putExtra(MODE, mode));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        U.init(this);
        V.init(this);
        mode = getIntent().getIntExtra(MODE, CHECK);
        pkg = getIntent().getStringExtra(PKG);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000 | V.BG);
        page = U.col(this);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setClipChildren(false);
        root.setClipChildren(false);
        root.addView(page, U.flp(U.WRAP, U.WRAP, Gravity.CENTER));
        setContentView(root);
        if (overApp()) {
            try {
                ImageView icon = new ImageView(this);
                icon.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
                V.round(icon, 12);
                page.addView(icon, U.llp(V.dp(48), V.dp(48), 0, 0, 0, 26));
            } catch (Throwable gone) { /* its name is enough */ }
        }
        title = V.text(this, "", 22, 700, V.TEXT);
        line = V.text(this, "", 13, 500, U.alpha(V.TEXT, 0.7f));
        page.addView(title, U.llp(U.WRAP, U.WRAP));
        page.addView(line, U.llp(U.WRAP, U.WRAP, 0, 14, 0, 34));
        dots = U.row(this);
        for (int i = 0; i < KidLock.DIGITS; i++) dots.addView(new View(this), U.llp(V.dp(12), V.dp(12), 7, 0, 7, 0));
        page.addView(dots, U.llp(U.WRAP, U.WRAP, 0, 0, 0, 36));
        pad();
        title.setText(mode == KidLock.APP ? Tr.s(R.string.kl_app, Apps.labelOf(this, pkg))
                : mode == KidLock.TIME ? Tr.s(R.string.kl_time) : Tr.s(R.string.sec_child_lock));
        ready();
    }

    private boolean overApp() { return (mode == KidLock.APP || mode == KidLock.TIME) && pkg != null; }

    private void ready() {
        typed = "";
        drawDots();
        long wait = mode == SET ? 0 : KidLock.waitMs(this);
        line.setText(wait > 0 ? Tr.s(R.string.kl_wait) : mode != SET ? Tr.s(R.string.kl_enter) : first == null ? Tr.s(R.string.kl_new) : Tr.s(R.string.kl_again));
        U.MAIN.removeCallbacks(again);
        if (wait > 0) U.MAIN.postDelayed(again, wait + 50);
    }

    private final Runnable again = this::ready;

    private void pad() {
        View five = null;
        for (int r = 0; r < 4; r++) {
            LinearLayout row = U.row(this);
            row.setClipChildren(false);
            for (int i = 0; i < 3; i++) {
                final int n = r * 3 + i + 1; // 10 = delete, 11 = 0, 12 = cancel
                String label = n == 10 ? Tr.s(R.string.kl_delete) : n == 11 ? "0" : n == 12 ? Tr.s(R.string.cancel) : String.valueOf(n);
                View k = key(label, n == 10 || n == 12 ? 11.5f : 18, n == 10 ? this::delete : n == 12 ? this::cancel : () -> digit(n == 11 ? 0 : n));
                row.addView(k, U.llp(V.dp(88), V.dp(46), 5, 5, 5, 5));
                if (n == 5) five = k;
            }
            page.addView(row, U.llp(U.WRAP, U.WRAP));
        }
        final View start = five;
        start.post(start::requestFocus);
    }

    private TextView key(String label, float size, Runnable onOk) {
        final TextView k = V.text(this, label, size, 600, V.TEXT);
        k.setGravity(Gravity.CENTER);
        k.setSingleLine(true);
        k.setFocusable(true);
        k.setFocusableInTouchMode(true);
        k.setBackground(V.cinemaSurface(false, 14));
        k.setOnFocusChangeListener((v, has) -> {
            v.setBackground(V.cinemaSurface(has, 14));
            v.animate().scaleX(has ? 1.05f : 1f).scaleY(has ? 1.05f : 1f).setDuration(V.FOCUS_MS).start();
        });
        k.setOnClickListener(v -> onOk.run());
        return k;
    }

    private void drawDots() {
        for (int i = 0; i < dots.getChildCount(); i++) {
            dots.getChildAt(i).setBackground(i < typed.length() ? V.shape(V.themeAccent, 6, 0) : V.shape(0x33FFFFFF, 6, 0));
        }
    }

    private void digit(int n) {
        if (typed.length() >= KidLock.DIGITS || mode != SET && KidLock.waitMs(this) > 0) return;
        typed += n;
        drawDots();
        if (typed.length() == KidLock.DIGITS) U.MAIN.postDelayed(this::entered, 140); // the last dot is seen
    }

    private void delete() {
        if (typed.isEmpty() || typed.length() == KidLock.DIGITS) return;
        typed = typed.substring(0, typed.length() - 1);
        drawDots();
    }

    private void entered() {
        if (isFinishing() || typed.length() != KidLock.DIGITS) return;
        String pin = typed;
        if (mode == SET) {
            if (first == null) {
                first = pin;
                ready();
            } else if (first.equals(pin)) {
                KidLock.setPin(this, pin);
                done();
            } else {
                first = null;
                ready();
                line.setText(Tr.s(R.string.kl_differ));
            }
        } else if (!KidLock.tryPin(this, pin)) {
            ready();
            if (KidLock.waitMs(this) == 0) line.setText(Tr.s(R.string.kl_wrong));
        } else if (mode == KidLock.TIME) {
            moreTime();
        } else {
            done();
        }
    }

    /** The PIN was right and the day's time is up: how much more? */
    private void moreTime() {
        while (page.getChildCount() > 0 && page.getChildAt(page.getChildCount() - 1) != line) page.removeViewAt(page.getChildCount() - 1);
        line.setText(Tr.s(R.string.kl_more));
        String[] texts = {Tr.s(R.string.kl_15), Tr.s(R.string.kl_60), Tr.s(R.string.kl_day)};
        int[] mins = {15, 60, 0};
        for (int i = 0; i < texts.length; i++) {
            final int min = mins[i];
            View k = key(texts[i], 14, () -> {
                KidLock.give(this, min);
                done();
            });
            page.addView(k, U.llp(V.dp(260), V.dp(46), 0, 5, 0, 5));
            if (i == 0) k.requestFocus();
        }
    }

    private void done() {
        if (overApp()) HomeButtonService.kidOpened(pkg);
        Runnable next = mode == SET || mode == CHECK ? then : null;
        then = null;
        finish();
        overridePendingTransition(0, 0);
        if (next != null) U.MAIN.post(next);
    }

    private void cancel() {
        then = null;
        if (overApp()) {
            startActivity(HomeActivity.homeIntent(this).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        }
        finish();
    }

    @Override public void onBackPressed() { cancel(); }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (U.isNetflixButton(e)) return true;
        int c = e.getKeyCode();
        int n = c >= KeyEvent.KEYCODE_0 && c <= KeyEvent.KEYCODE_9 ? c - KeyEvent.KEYCODE_0
                : c >= KeyEvent.KEYCODE_NUMPAD_0 && c <= KeyEvent.KEYCODE_NUMPAD_9 ? c - KeyEvent.KEYCODE_NUMPAD_0 : -1;
        if (n < 0 && c != KeyEvent.KEYCODE_DEL) return super.dispatchKeyEvent(e);
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0 && title != null && dots.getParent() != null) {
            if (n >= 0) digit(n);
            else delete();
        }
        return true;
    }

    /** You went elsewhere: nothing of it stays behind. The TV going off keeps it, or the app would be there when it's on again. */
    @Override protected void onStop() {
        super.onStop();
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (overApp() && (pm == null || pm.isInteractive())) finish();
    }

    @Override protected void onDestroy() {
        U.MAIN.removeCallbacks(again);
        super.onDestroy();
    }
}
