package tv.suppa.home;

/**
 * Where a small time spoils a picture least: at the top in the middle when nothing is there, otherwise on the calmer
 * side. It looks for edges, light and faces' colours where the time would stand.
 */
final class TimeSpot {
    static final int MID = 0, LEFT = 1, RIGHT = 2;
    /** The size it looks at. */
    static final int W = 192, H = 108;
    /** The middle is empty enough below this, however much calmer a side is. */
    private static final float EMPTY = 32f;

    private TimeSpot() {}

    /** {@code px}: the picture, W x H; {@code big}: the large time. */
    static int of(int[] px, boolean big) {
        float mid = lively(px, MID, big), left = lively(px, LEFT, big), right = lively(px, RIGHT, big);
        if (mid <= Math.min(left, right) || mid < EMPTY) return MID;
        return left <= right ? LEFT : RIGHT;
    }

    /** How much there is to spoil at a place: 0 is an even, dark surface. */
    static float lively(int[] px, int place, boolean big) {
        final int wide = big ? 72 : 42, top = 5, bottom = big ? 36 : 22; // what the time and the line under it cover
        final int from = place == LEFT ? 8 : place == RIGHT ? 184 - wide : 96 - wide / 2;
        double sum = 0, squares = 0, edges = 0;
        int skin = 0, n = 0;
        for (int y = top; y < bottom; y++) for (int x = from; x < from + wide; x++) {
            int p = px[y * W + x];
            double l = light(p);
            sum += l;
            squares += l * l;
            edges += Math.abs(l - light(px[y * W + x + 1])) + Math.abs(l - light(px[(y + 1) * W + x]));
            if (skin(p)) skin++;
            n++;
        }
        double mean = sum / n, spread = Math.sqrt(Math.max(0, squares / n - mean * mean));
        return (float) (spread + 2 * edges / n + 0.6 * Math.max(0, mean - 150) + 60.0 * skin / n);
    }

    /** How light the picture is where the time stands, 0 to 1. */
    static float light(int[] px, DepthImage.Spec s) {
        int from = Math.round(DepthImage.start(s, s.size * 2.7f) / 10), wide = Math.round(s.size * 0.27f);
        int top = Math.round((s.y - s.size * 0.75f) / 10), bottom = Math.round((s.y + 50) / 10);
        double sum = 0;
        int n = 0;
        for (int y = Math.max(0, top); y < Math.min(H, bottom); y++) for (int x = Math.max(0, from); x < Math.min(W, from + wide); x++) { sum += light(px[y * W + x]); n++; }
        return n == 0 ? 0f : (float) (sum / n / 255);
    }

    private static double light(int p) { return 0.299 * (p >> 16 & 255) + 0.587 * (p >> 8 & 255) + 0.114 * (p & 255); }

    private static boolean skin(int p) {
        int r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
        return r > 70 && r > g && g > b && r - b > r / 5 && r - b < r * 3 / 4 && g - b < (r - b) * 2 / 3;
    }
}
