package tv.suppa.home;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.PixelFormat;
import android.view.View;
import android.view.WindowManager;

/**
 * Black over Google's home while SuppA loads after a restart (2.0.0): a TV that has just started is so busy that SuppA
 * needs about three seconds, and Google's home was on screen all that time (seen on the Epson, 24 Dec). A window of the
 * Home button service, like {@link Notice}: it takes no keys, and lifts when SuppA is on screen.
 */
final class Cover {
    /** It lifts by itself after this, whatever happens to Home. */
    private static final int MOST_MS = 8_000;
    private static View up;

    private Cover() {}

    static void up(AccessibilityService s) {
        if (up != null) return;
        try {
            final WindowManager wm = (WindowManager) s.getSystemService(Context.WINDOW_SERVICE);
            View v = new View(s);
            v.setBackgroundColor(0xFF000000);
            WindowManager.LayoutParams all = new WindowManager.LayoutParams(U.MATCH, U.MATCH, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.OPAQUE);
            wm.addView(v, all);
            up = v;
            U.MAIN.postDelayed(Cover::lift, MOST_MS);
        } catch (Throwable none) {
            android.util.Log.w("SuppACover", "no cover: " + none); // Google's home shows a moment, as before
        }
    }

    static void lift() {
        View v = up;
        if (v == null) return;
        up = null;
        try {
            ((WindowManager) v.getContext().getSystemService(Context.WINDOW_SERVICE)).removeView(v);
        } catch (Throwable gone) { /* the service stopped, its windows with it */ }
    }
}
