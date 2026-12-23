package tv.suppa.home;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

/**
 * Everything behind the apps and the rain: the picture with the time in it, and the shades over it. While you move about
 * it's painted once and shown again as it is, so a TV with a modest graphics chip only has the apps to draw.
 */
final class Backdrop extends FrameLayout {
    /** How long after the last button it's painted afresh again: the longest move, the shelves opening, and a little. */
    static final int HOLD_MS = 900;
    private boolean held;
    private final Runnable letGo = () -> hold(false);

    Backdrop(Context c) { super(c); }

    /** A button was pressed: something is about to move. */
    void stir() {
        removeCallbacks(letGo);
        hold(true);
        postDelayed(letGo, HOLD_MS);
    }

    boolean held() { return held; }

    private void hold(boolean on) {
        if (on == held) return;
        held = on;
        setLayerType(on ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE, null);
        for (int i = 0; i < getChildCount(); i++) if (getChildAt(i) instanceof HeroWall) ((HeroWall) getChildAt(i)).hold(on);
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(letGo);
        hold(false);
    }
}
