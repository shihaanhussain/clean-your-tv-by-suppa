package tv.suppa.home;

import android.content.Context;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

/**
 * A line over whatever app is on screen (2.0.0). Android 13 and later drop an ordinary Toast from an app that isn't in
 * front and hasn't asked to send notifications ("Suppressing toast", seen on a BRAVIA), so where SuppA's Home button
 * service runs, the line is a small window of that service: it takes no keys, and needs no permission.
 */
final class Notice {
    private static final int SHOWN_MS = 6_000;
    private static View up;

    private Notice() {}

    static void show(Context c, String text) {
        U.MAIN.post(() -> {
            Context s = HomeButtonService.service();
            if (s == null || !banner(s, text)) Toast.makeText(c, text, Toast.LENGTH_LONG).show();
        });
    }

    private static boolean banner(Context s, String text) {
        try {
            V.init(s);
            final WindowManager wm = (WindowManager) s.getSystemService(Context.WINDOW_SERVICE);
            if (up != null) hide(wm, up); // the newest one only
            TextView t = V.text(s, text, 13f, 600, V.TEXT);
            t.setPadding(V.dp(20), V.dp(12), V.dp(20), V.dp(12));
            t.setMaxWidth(V.dp(420));
            t.setBackground(V.shape(V.raised(), 16, 0));
            WindowManager.LayoutParams at = new WindowManager.LayoutParams(U.WRAP, U.WRAP, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT);
            at.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            at.y = V.dp(28);
            wm.addView(t, at);
            up = t;
            U.MAIN.postDelayed(() -> { if (up == t) hide(wm, t); }, SHOWN_MS);
            return true;
        } catch (Throwable none) {
            android.util.Log.w("SuppANotice", "no banner: " + none);
            return false;
        }
    }

    private static void hide(WindowManager wm, View v) {
        up = null;
        try { wm.removeView(v); } catch (Throwable gone) { /* the service stopped, its windows with it */ }
    }
}
