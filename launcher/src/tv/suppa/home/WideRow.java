package tv.suppa.home;

/**
 * Where the panels of SuppA's wide page stand (2.0.0), in px of a 1920 x 1080 screen: narrow side by side, the one
 * you're on open. They stay this big however many there are; a longer row slides sideways.
 */
final class WideRow {
    static final int LEFT = 86, TOP = 532, HEIGHT = 346, CLOSED = 206, OPEN = 588, GAP = 20, ROOM = 10, RADIUS = 40;
    /** The page's right margin; the open panel is always whole between the two margins. */
    static final int RIGHT = 1834;

    private WideRow() {}

    /** Each panel's left edge and width, before any sliding. */
    static int[][] place(int count, int open) {
        int[][] out = new int[Math.max(0, count)][];
        int x = LEFT;
        for (int i = 0; i < out.length; i++) {
            if (i > 0) x += GAP + (i == open || i - 1 == open ? ROOM : 0);
            int w = i == open ? OPEN : CLOSED;
            out[i] = new int[] {x, w};
            x += w;
        }
        return out;
    }

    /** How far the row slides left to have panel {@code open} whole on screen: no further than needed from {@code now}. */
    static int scroll(int count, int open, int now) {
        if (count <= 0) return 0;
        int[][] at = place(count, open);
        int end = Math.max(0, at[count - 1][0] + at[count - 1][1] - RIGHT);
        int to = now;
        if (open >= 0 && open < count) {
            to = Math.min(to, at[open][0] - LEFT);
            to = Math.max(to, at[open][0] + at[open][1] - RIGHT);
        }
        return Math.max(0, Math.min(to, end));
    }

    /** How thick the snow lies {@code x} along a panel's top (px at 1920): nothing at its ends, uneven between them. */
    static float drift(float x, float w, int seed) {
        float t = Math.max(0f, Math.min(1f, Math.min(x, w - x) / 56f));
        double wave = 0.5 + 0.3 * Math.sin(x / 47 + seed * 1.7) + 0.2 * Math.sin(x / 19 + seed * 2.9);
        return (float) (t * t * (3 - 2 * t) * (13 + 11 * wave));
    }

    /** Filled again with the same apps in another order: each one's place goes along with it. Null: they aren't the same. */
    static float[] carry(float[] now, java.util.List<Object> was, java.util.List<Object> is) {
        if (was.size() != is.size() || now.length == 0 || now.length % (is.size() + 1) != 0) return null;
        final int k = now.length / (is.size() + 1);
        float[] out = now.clone();
        for (int i = 0; i < is.size(); i++) {
            int j = was.indexOf(is.get(i));
            if (j < 0) return null;
            System.arraycopy(now, k * j, out, k * i, k);
        }
        return out;
    }
}
