package tv.suppa.home;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/**
 * The opening when the TV starts with SuppA as its home screen (2.0.0): a play sign stands up and turns into the A of
 * SUPPA, and the other letters come out from behind it. It's in place in about three seconds, holds a moment and then
 * fades into Home by itself: about five seconds in all, with nothing to press. A button skips it at once, and that
 * press goes no further than the opening. The profile picker, What's new and an update notice come after it.
 *
 * It has its own window over Home, so while it's up the TV draws only the logo. {@link Scene} says where everything
 * is at a given moment and {@link Frame} holds the answer (plain Java: the host checks run it); {@link Logo} paints it.
 */
final class Opening {
    private Opening() {}

    // ------------------------------------------------------------------ colours

    /** The A's gold, from its top left to its bottom right; the other letters; the warm light behind them. */
    static final int GOLD_LIGHT = 0xFFF4D7A3, GOLD = 0xFFD9A25A, GOLD_DEEP = 0xFFA9692F, LETTERS = 0xFFF7EFE3, GLOW = 0xFF4A2C14, GLINT = 0xFFFFFAEB;

    // ------------------------------------------------------------------ timing (ms from the start)

    static final int SIGN_IN_MS = 350, GROW_MS = 700;
    static final int TURN_AT = 700, TURN_MS = 650;
    static final int MOVE_AT = 1150, MOVE_MS = 900;
    static final int LEGS_AT = 1500, LEGS_MS = 600;
    static final int GLINT_AT = 2150, GLINT_MS = 750;
    static final int GLOW_AT = 200, GLOW_MS = 1800;
    /** Everything has arrived by then; after it nothing moves until it lifts off. */
    static final int BUILT_MS = 2900;
    /** With no button it holds the finished logo this long, then lifts off by itself over LIFT_MS: Home is there after about five seconds. */
    static final int HOLD_MS = 1500, LIFT_AT = BUILT_MS + HOLD_MS, LIFT_MS = 1000;
    /** A button skips it: it fades off from where it is, quicker than lifting by itself. */
    static final int SKIP_MS = 600;
    /** Reduced motion: everything fades in together, holds and fades out again; nothing moves, scales or twinkles. */
    static final int FADE_REDUCED_MS = 400, LIFT_REDUCED_AT = 2400, LIFT_REDUCED_MS = 400, SKIP_REDUCED_MS = 300;
    /** Home has to be in front within this of the TV starting: later (back from an app the TV woke into) it isn't the start any more. */
    static final long START_WINDOW_MS = 10_000;
    /** Once shown, not again for this long: Android can report one start twice (the screen, then the HDMI picture). */
    static final long AGAIN_AFTER_MS = 2 * 60_000L;
    /**
     * SuppA starting this soon after the box itself started is the TV starting, and gets the welcome. Later, a first
     * Home is Android starting SuppA again (or the box booted into an app): no welcome. Shorter than who's watching's
     * window ({@link Profiles.Wake#BOOT_WINDOW_MS}): an app the box started into can't get it when you go Home.
     */
    static final long BOOT_START_MS = 2 * 60_000L;
    /** The letters' size on a 1080-high screen, and the space before the A. */
    static final float TEXT = 300f, GAP = 6f;
    /** The A: its base for a height of 1, the roundness of its corners, and the opening between its legs. */
    static final float BASE = 0.98f, ROUND = 0.055f, LEGS_H = 0.46f, LEGS_W = 0.42f;

    /**
     * Whether this TV start gets the welcome: switched on, Home in front soon enough after the start ({@code wakeAt},
     * elapsedRealtime, 0 = none), and not shown in the last {@link #AGAIN_AFTER_MS} ({@code lastShownAt}, 0 = never).
     */
    static boolean due(boolean on, long wakeAt, long now, long lastShownAt) {
        if (!on || wakeAt <= 0 || now < wakeAt || now - wakeAt > START_WINDOW_MS) return false;
        return lastShownAt <= 0 || now < lastShownAt || now - lastShownAt > AGAIN_AFTER_MS;
    }

    /** Whether SuppA's first Home, {@code elapsed} ms after the box started, is the TV starting (see {@link #BOOT_START_MS}). */
    static boolean bootStart(long elapsed) {
        return elapsed >= 0 && elapsed <= BOOT_START_MS;
    }

    /**
     * When the welcome last showed, as this TV notes it ("boot elapsed", in a file of its own: not in a backup, and
     * kept when Android restarts SuppA). A note from an earlier start of the box doesn't count (0): its clock has
     * started again. {@code boot} is the box's start count ({@link CrashGuard#bootId}), -1 when it can't be read.
     * <p>
     * Unknown on both sides counts as the same start, on purpose (RC5-RC6 review, P3-4; kept for 1.6.1). Android has
     * the count from 7.0 and SuppA needs 8.0, so it's unknown only where the firmware hides it. There, a welcome from
     * the start before can make this start skip its welcome (when it showed earlier in that start's clock and less
     * than {@link #AGAIN_AFTER_MS} before now). Telling starts apart there would take the wall clock, which jumps
     * when a box without a clock battery sets its time, and then one start can get two welcomes: worse than a
     * missed one.
     */
    static long lastShown(String note, long boot, long now) {
        if (note == null) return 0;
        String[] p = note.trim().split(" ");
        if (p.length != 2) return 0;
        try {
            long b = Long.parseLong(p[0]), at = Long.parseLong(p[1]);
            return b == boot && at > 0 && at <= now ? at : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static String shownNote(long boot, long at) {
        return boot + " " + at;
    }

    static int liftAt(boolean reduced) { return reduced ? LIFT_REDUCED_AT : LIFT_AT; }
    static int liftMs(boolean reduced) { return reduced ? LIFT_REDUCED_MS : LIFT_MS; }
    static int skipMs(boolean reduced) { return reduced ? SKIP_REDUCED_MS : SKIP_MS; }

    /**
     * How far it has lifted off Home, from 0 (not yet) to 1 (gone), {@code t} ms after it started and {@code skipT}
     * ms after a button skipped it (less than 0: none). Lifting by itself and a skip both count: whichever is further.
     */
    static float lifted(boolean reduced, float t, float skipT) {
        float self = (t - liftAt(reduced)) / liftMs(reduced);
        float skip = skipT < 0 ? 0f : skipT / skipMs(reduced);
        return clamp01(Math.max(self, skip));
    }

    /** When it has lifted off completely (uptime ms): started at {@code startAt}, skipped at {@code skipAt} (less than 0: not). */
    static long goneAt(boolean reduced, long startAt, long skipAt) {
        long self = startAt + liftAt(reduced) + liftMs(reduced);
        return skipAt < 0 ? self : Math.min(self, skipAt + skipMs(reduced));
    }

    /**
     * The buttons pressed during the welcome, while they're held (Codex, RC4 and RC5): the welcome takes their presses,
     * but when it has gone before a button is let go, its repeats and its release would reach Home and move the focus.
     * The welcome notes each press with {@link #took}; Home drops what {@link #swallow} says is one of them. Each one
     * ends only with its own release, so a second button, a second remote or a new press on Home doesn't let an older
     * held one through; a new press itself (a new down time) always goes through.
     */
    static final class KeyGate {
        /** Presses kept at once; past that the oldest goes (four buttons held together is already more than a remote does). */
        static final int MAX = 4;
        private final int[] codes = new int[MAX], devices = new int[MAX];
        private final long[] downs = new long[MAX], order = new long[MAX];
        private long count;

        KeyGate() { clear(); }

        void took(int code, int device, long downTime) {
            if (find(code, device, downTime) >= 0) return; // its repeats: already noted
            int slot = 0;
            for (int i = 0; i < MAX; i++) {
                if (downs[i] < 0) { slot = i; break; }
                if (order[i] < order[slot]) slot = i; // all taken: the oldest makes room
            }
            codes[slot] = code;
            devices[slot] = device;
            downs[slot] = downTime;
            order[slot] = ++count;
        }

        void clear() { java.util.Arrays.fill(downs, -1L); }

        /**
         * A key while the welcome is up, wherever it arrived: its own window, or Home's before the welcome's window
         * had the focus (the RC5-RC6 review). Volume and mute aren't the welcome's (false). Anything else is (true):
         * a press is noted (it skips the welcome), and a noted press's repeats and release are taken with it.
         */
        boolean take(int action, int code, int device, long downTime) {
            if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_VOLUME_MUTE) return false;
            if (action == KeyEvent.ACTION_DOWN) took(code, device, downTime);
            else swallow(action, code, device, downTime); // let go while it's still up
            return true;
        }

        boolean holding() {
            for (long d : downs) if (d >= 0) return true;
            return false;
        }

        /** True for a noted press's repeats and its release (which ends it); false for anything else. */
        boolean swallow(int action, int code, int device, long downTime) {
            int i = find(code, device, downTime);
            if (i < 0) return false;
            if (action == KeyEvent.ACTION_UP) downs[i] = -1; // its release (a cancelled press ends with one too)
            return true;
        }

        private int find(int code, int device, long downTime) {
            if (downTime < 0) return -1;
            for (int i = 0; i < MAX; i++) {
                if (downs[i] == downTime && codes[i] == code && devices[i] == device) return i;
            }
            return -1;
        }
    }

    // ------------------------------------------------------------------ easing

    static float clamp01(float v) { return v < 0f ? 0f : v > 1f ? 1f : v; }
    /** How far {@code t} is through a part that starts at {@code at} and takes {@code ms}: 0 to 1. */
    static float part(float t, float at, float ms) { return clamp01((t - at) / ms); }
    static float out(float p) { float q = 1f - p; return 1f - q * q * q * q; }
    static float inOut(float p) { float q = 2f - 2f * p; return p < 0.5f ? 8f * p * p * p * p : 1f - q * q * q * q / 2f; }
    static float mix(float a, float b, float k) { return a + (b - a) * k; }

    // ------------------------------------------------------------------ the scene (plain Java)

    /** Where the logo stands on this screen. {@code wordW} and {@code cap}: the width of "SUPP" and the height of its letters. */
    static final class Scene {
        final float w, h, u, cap, wordX, baseline, signX;
        final boolean reduced;

        Scene(float w, float h, float wordW, float cap, boolean reduced) {
            this.w = w;
            this.h = h;
            this.cap = cap;
            this.reduced = reduced;
            u = unit(w, h);
            float a = cap * BASE;
            wordX = (w - wordW - GAP * u - a) / 2f;
            signX = wordX + wordW + GAP * u + a / 2f;
            baseline = h / 2f + cap / 2f;
        }

        /** One 1080th of the screen's height, less on a screen narrower than 16:9. */
        static float unit(float w, float h) { return Math.min(h / 1080f, w / 1920f); }

        /** The moment {@code t} ms after it started, {@code skipT} ms after a button skipped it (less than 0: none). */
        void fill(Frame f, float t, float skipT) {
            float gone = lifted(reduced, t, skipT);
            f.all = 1f - gone * gone * (3f - 2f * gone);
            f.scale = reduced ? 1f : 1f + 0.05f * gone;
            float in = reduced ? clamp01(t / FADE_REDUCED_MS) : 1f;
            float at = reduced ? BUILT_MS : t; // reduced motion: the finished logo, fading in
            float move = inOut(part(at, MOVE_AT, MOVE_MS));
            f.glow = in * part(at, GLOW_AT, GLOW_MS);
            f.sign = in * part(at, 0, SIGN_IN_MS);
            f.size = cap * mix(0.6f, 1f, out(part(at, 0, GROW_MS))) * mix(1.55f, 1f, move);
            f.turn = inOut(part(at, TURN_AT, TURN_MS));
            f.legs = out(part(at, LEGS_AT, LEGS_MS));
            f.x = mix(w / 2f, signX, move);
            f.letters = in * part(move, 0.25f, 0.65f);
            f.lettersX = mix(wordX + 170f * u, wordX, move);
            f.lettersTo = f.x - f.size * 0.275f; // they come out from behind the sign
            f.glint = at > GLINT_AT && at < GLINT_AT + GLINT_MS ? inOut(part(at, GLINT_AT, GLINT_MS)) : -1f;
        }
    }

    /** One moment of it: alphas 0..1, positions and sizes in pixels. */
    static final class Frame {
        /** The whole opening (lifting off Home: down to 0) and its scale about the middle. */
        float all, scale;
        float glow;
        /** The play sign: there (0..1), its middle, its height, lying (0) to standing (1), the opening between the legs (0..1). */
        float sign, x, size, turn, legs;
        float letters, lettersX, lettersTo;
        /** The light passing over the A: 0..1 across it, -1 when there's none. */
        float glint;
    }

    static int alpha(int color, float a) {
        int v = Math.round(((color >>> 24) & 0xFF) * clamp01(a));
        return (v << 24) | (color & 0x00FFFFFF);
    }

    // ------------------------------------------------------------------ painting (Android)

    /** The A standing up, for a height of 1 about its middle, without the opening between its legs (its stroke rounds it). */
    static Path sign() {
        Path p = new Path();
        p.moveTo(0, -0.5f + ROUND);
        p.lineTo(BASE / 2f - ROUND * 1.3f, 0.5f - ROUND);
        p.lineTo(-BASE / 2f + ROUND * 1.3f, 0.5f - ROUND);
        p.close();
        return p;
    }

    static final class Logo extends View {
        private static final String WORD = "SUPP";
        private final boolean reduced;
        private Scene scene;
        private final Frame frame = new Frame();
        private final Paint back = new Paint(), glow = new Paint(Paint.DITHER_FLAG), layer = new Paint();
        private final Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG), legs = new Paint(Paint.ANTI_ALIAS_FLAG), glint = new Paint();
        private final Paint word = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path sign = sign(), between = new Path();
        /** Uptime when it started, and when a button skipped it (-1: none). */
        long startAt, skipAt = -1;

        Logo(Context c, boolean reduced) {
            super(c);
            this.reduced = reduced;
            word.setTypeface(V.font(c, 800));
            word.setLetterSpacing(-0.02f);
            gold.setStyle(Paint.Style.FILL_AND_STROKE);
            gold.setStrokeWidth(2 * ROUND);
            gold.setStrokeJoin(Paint.Join.ROUND);
            gold.setShader(new LinearGradient(-BASE / 2f, -0.5f, BASE / 2f, 0.5f, new int[] {GOLD_LIGHT, GOLD, GOLD_DEEP}, null, Shader.TileMode.CLAMP));
            legs.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
            glint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
            glint.setShader(new LinearGradient(-120, 0, 120, 60, new int[] {alpha(GLINT, 0f), alpha(GLINT, 0.85f), alpha(GLINT, 0f)}, null, Shader.TileMode.CLAMP));
            between.moveTo(0, -LEGS_H);
            between.lineTo(LEGS_W / 2f, 0.015f);
            between.lineTo(-LEGS_W / 2f, 0.015f);
            between.close();
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            if (w <= 0 || h <= 0) return;
            word.setTextSize(TEXT * Scene.unit(w, h));
            android.graphics.Rect p = new android.graphics.Rect();
            word.getTextBounds("P", 0, 1, p);
            scene = new Scene(w, h, word.measureText(WORD), -p.top, reduced);
            glow.setShader(new RadialGradient(w / 2f, h / 2f, 900f * scene.u, alpha(GLOW, 0.5f), alpha(GLOW, 0f), Shader.TileMode.CLAMP));
        }

        @Override protected void onDraw(Canvas c) {
            if (scene == null) return;
            long now = SystemClock.uptimeMillis();
            float t = now - startAt, st = skipAt < 0 ? -1f : now - skipAt;
            scene.fill(frame, t, st);
            paint(c, scene, frame);
            // Drawing only shows it: lifting off and ending are timed by the window (Intro), not by frames
            if (getWindowToken() == null || frame.all <= 0f) return;
            int lift = liftAt(reduced), built = reduced ? FADE_REDUCED_MS : BUILT_MS;
            if (st >= 0 || t < built + 50 || t >= lift - 20) postInvalidateOnAnimation();
            else postInvalidateDelayed(Math.max(16, (long) (lift - 20 - t))); // it stands still until it lifts off
        }

        private void paint(Canvas c, Scene s, Frame f) {
            back.setColor(alpha(0xFF000000, f.all));
            c.drawRect(0, 0, s.w, s.h, back);
            glow.setAlpha(Math.round(255 * f.glow * f.all));
            c.drawRect(0, 0, s.w, s.h, glow);
            final float cy = s.h / 2f;
            c.save();
            c.scale(f.scale, f.scale, s.w / 2f, cy);
            if (f.letters > 0f) {
                c.save();
                c.clipRect(0, 0, f.lettersTo, s.h);
                word.setColor(alpha(LETTERS, f.letters * f.all));
                c.drawText(WORD, f.lettersX, s.baseline, word);
                c.restore();
            }
            // the A in a layer of its own: the opening is cut out of it, and the light falls on it alone
            final float r = f.size * 0.75f;
            layer.setAlpha(Math.round(255 * f.sign * f.all));
            c.saveLayer(f.x - r, cy - r, f.x + r, cy + r, layer);
            c.save();
            c.translate(f.x, cy);
            c.rotate(90f * (1f - f.turn));
            c.scale(f.size, f.size);
            c.drawPath(sign, gold);
            if (f.legs > 0f) {
                c.translate(0, 0.5f);
                c.scale(f.legs, f.legs);
                c.drawPath(between, legs);
            }
            c.restore();
            if (f.glint >= 0f) {
                float far = s.cap * BASE + 200f * s.u;
                c.translate(f.x + mix(-far, far, f.glint), cy);
                c.scale(s.u, s.u);
                c.drawRect(-160, -400, 160, 400, glint);
            }
            c.restore();
            c.restore();
        }
    }

    // ------------------------------------------------------------------ the window over Home

    /**
     * The welcome's window: full screen, see-through where it has faded, no animation of its own. It lifts off
     * by itself ({@link #goneAt}); a button skips it (volume keys still work), and so does the remote's Home, through
     * {@link #skip()}. Its end is timed by the main thread, not by frames: a TV that stops drawing it still gets Home.
     */
    static final class Intro {
        private final Activity act;
        private final Runnable onGone;
        private final Logo logo;
        private final boolean reduced;
        private final KeyGate keys;
        private final Runnable finish = this::finish;
        private Dialog dialog;
        private boolean done;

        /**
         * {@code onGone} runs once it has lifted off Home (not when it's taken away with {@link #dismissNow()}).
         * {@code keys} hears of the button that skips it, for Home to drop that button's repeats and release.
         */
        Intro(Activity act, boolean reduced, KeyGate keys, Runnable onGone) {
            this.act = act;
            this.onGone = onGone;
            this.reduced = reduced;
            this.keys = keys;
            logo = new Logo(act, reduced);
        }

        boolean show() {
            try {
                dialog = new Dialog(act, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen) {
                    @Override public boolean dispatchKeyEvent(KeyEvent e) {
                        if (!keys.take(e.getAction(), e.getKeyCode(), e.getDeviceId(), e.getDownTime())) {
                            return super.dispatchKeyEvent(e); // volume and mute
                        }
                        if (e.getAction() == KeyEvent.ACTION_DOWN) skip();
                        return true; // the press only skips the welcome: it doesn't go on to Home
                    }
                    @Override public void onWindowFocusChanged(boolean has) {
                        super.onWindowFocusChanged(has);
                        if (has) Cover.lift();
                    }
                };
                dialog.setCancelable(false);
                Window win = dialog.getWindow();
                if (win != null) {
                    win.setWindowAnimations(0);
                    win.setBackgroundDrawable(new ColorDrawable(0));
                    win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                    win.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
                }
                logo.startAt = SystemClock.uptimeMillis();
                dialog.setContentView(logo);
                dialog.show();
                U.MAIN.postAtTime(finish, goneAt(reduced, logo.startAt, -1));
                return true;
            } catch (Throwable e) {
                done = true;
                close();
                return false;
            }
        }

        boolean isShowing() { return dialog != null && !done; }

        /** A button, or the remote's Home: it fades off from where it is, quicker than lifting by itself. */
        void skip() {
            if (done || logo.skipAt >= 0) return;
            logo.skipAt = SystemClock.uptimeMillis();
            U.MAIN.removeCallbacks(finish);
            U.MAIN.postAtTime(finish, goneAt(reduced, logo.startAt, logo.skipAt));
            logo.invalidate();
        }

        /** It has lifted off: gone, then what comes after it (once, and never after {@link #dismissNow()}). */
        private void finish() {
            if (done) return;
            done = true;
            close();
            if (onGone != null) onGone.run();
        }

        /** Takes it away at once, without onGone: Home is going away (the TV sleeps, Home is rebuilt). */
        void dismissNow() {
            done = true;
            U.MAIN.removeCallbacks(finish);
            close();
        }

        private void close() {
            try {
                if (dialog != null) dialog.dismiss();
            } catch (Throwable ignored) {}
            dialog = null;
        }
    }
}
