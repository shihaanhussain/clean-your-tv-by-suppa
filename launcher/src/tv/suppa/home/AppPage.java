package tv.suppa.home;

/**
 * The ways SuppA's page can show your apps (2.0.0), and where each has them, in px of a 1920 x 1080 screen: one quiet
 * row of logos on dark tiles, just their names in a list, or the wide panels ({@link WideRow}). Pure.
 */
final class AppPage {
    /** Stored under U.P_PAGE. ICONS: not this page but the dock's row of icons, with the spotlight above it. */
    static final int ICONS = 0, QUIET = 1, NAMES = 2, WIDE = 3;
    /** As Settings lists them. */
    static final int[] ALL = {QUIET, NAMES, WIDE, ICONS};

    /** The quiet row: a tile's width and height (as the streaming services' tiles), the gap, its top and corners. The name of the one you're on stands under it. */
    static final int LEFT = 88, TILE_W = 228, TILE = 128, GAP = 22, TOP = 836, TILE_R = 24;
    /** The list: its first line, a line and the one you're on, how far down that one may stand, and its logo's tile. */
    static final int LIST_TOP = 132, LINE = 98, LINE_ON = 142, LIST_END = 960, LOGO = 116, LOGO_R = 28;
    /** The list's words: where they stand and how large they are; for the one you're on after the slash. */
    static final int WORDS = 92, WORDS_ON = 236, WORDS_PX = 52, WORDS_ON_PX = 92;
    /** How wide the list is; a longer name ends in dots. */
    static final int LIST_WIDTH = 1080;
    /** The quiet row goes up this far for the shows; beside the names they start here. */
    static final int UP = 150, SHOWS_LEFT = 640;

    private AppPage() {}

    static int of(int stored) { return stored >= ICONS && stored <= WIDE ? stored : QUIET; }

    /** Where the button at the top goes: back and forth between the two quiet ones. */
    static int other(int now) { return now == QUIET ? NAMES : QUIET; }

    /** Left, top, width and height of every app, then of the ring (in the list: the logo's tile), slid along by {@code slid}. */
    static float[] place(int page, int count, int open, int slid) {
        float[] out = new float[4 * Math.max(0, count) + 4];
        int[][] wide = page == WIDE ? WideRow.place(count, open) : null;
        for (int i = 0; i < count; i++) {
            if (page == WIDE) put(out, i, wide[i][0] - slid, WideRow.TOP, wide[i][1], WideRow.HEIGHT);
            else if (page == NAMES) put(out, i, LEFT, LIST_TOP + i * LINE + (i > open ? LINE_ON - LINE : 0) - slid, LIST_WIDTH, i == open ? LINE_ON : LINE);
            else put(out, i, LEFT + i * (TILE_W + GAP) - slid, TOP, TILE_W, TILE);
        }
        if (open < 0 || open >= count) return out;
        if (page == NAMES) put(out, count, LEFT, out[4 * open + 1] + (LINE_ON - LOGO) / 2f, LOGO, LOGO);
        else System.arraycopy(out, 4 * open, out, 4 * count, 4);
        return out;
    }

    private static void put(float[] out, int i, float l, float t, float w, float h) {
        out[4 * i] = l;
        out[4 * i + 1] = t;
        out[4 * i + 2] = w;
        out[4 * i + 3] = h;
    }

    /** How far it slides to have {@code open} whole on screen: no further than needed from {@code now}. */
    static int slide(int page, int count, int open, int now) {
        if (page == WIDE) return WideRow.scroll(count, open, now);
        if (count <= 0) return 0;
        boolean list = page == NAMES;
        int step = list ? LINE : TILE_W + GAP, size = list ? LINE_ON : TILE_W, room = list ? LIST_END - LIST_TOP : WideRow.RIGHT - LEFT;
        int to = Math.max(Math.min(now, open * step), open * step + size - room);
        return Math.max(0, Math.min(to, Math.max(0, (count - 1) * step + size - room)));
    }

    /** 0: as the others, 1: the one you're on. The quiet row's never grow. */
    static float opened(int page, float w, float h) {
        return page == QUIET ? 0f : page == NAMES ? (h - LINE) / (LINE_ON - LINE) : (w - WideRow.CLOSED) / (WideRow.OPEN - WideRow.CLOSED);
    }

    /** px: an app's icon on a tile this large. At most twice its own size, so it never looks blurry; a drawn one is sharp anyway. */
    static float icon(int own, int tile) { return own <= 0 ? tile : Math.min(tile, own * 2); }
}
