package tv.suppa.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import java.util.HashMap;
import java.util.Map;

/**
 * An app's logo for the quiet row (2.0.0), as the streaming services have it: only the logo on a dark tile, every one
 * as heavy as the next ({@link LogoFit}). A service's app has that service's logo; any other app its own icon's front,
 * without the colour behind it. One that is nothing without that colour, or wouldn't read on a dark tile keeps its whole icon, with round corners.
 */
final class AppLogo {
    /** On a dark tile: as it is, all in white, the whole icon, or with what is black in it turned white. */
    static final int SHOW = 0, WHITE = 1, TILE = 2, TURN = 3;

    /** The services' own apps, by {@link Streaming.Service#key}. */
    static final Map<String, String> SERVICES = new HashMap<>();
    static {
        for (String[] s : new String[][] {
                {"netflix", "com.netflix.ninja", "com.netflix.mediaclient"},
                {"appletv", "com.apple.atve.androidtv.appletv", "com.apple.atve.sony.appletv", "com.apple.atve.amazon.appletv"},
                {"prime", "com.amazon.amazonvideo.livingroom", "com.amazon.avod"},
                {"disney", "com.disney.disneyplus"},
                {"hulu", "com.hulu.livingroomplus", "com.hulu.plus"},
                {"max", "com.wbd.stream", "com.hbo.hbonow"},
                {"crunchyroll", "com.crunchyroll.crunchyroid"},
                {"crave", "ca.bellmedia.cravetv"},
                {"paramount", "com.cbs.ott", "com.cbs.ca", "com.cbs.app"},
                {"peacock", "com.peacocktv.peacockandroid"},
                {"pluto", "tv.pluto.android"},
                {"tubi", "com.tubitv"},
                {"mubi", "com.mubi"},
                {"discovery", "com.discovery.discoveryplus.androidtv"},
        }) for (int i = 1; i < s.length; i++) SERVICES.put(s[i], s[0]);
    }

    /** The service an app is ({@link Streaming.Service#key}); null: none. */
    static String service(String pkg) { return pkg == null ? null : SERVICES.get(pkg); }

    /** Where that service's logo is, as on its own tile on Home; null: the app is no service. */
    static String link(String pkg) {
        String key = service(pkg);
        if (key != null) for (Streaming.Service s : Streaming.ALL) if (s.key.equals(key)) return s.logo != null ? s.logo : s.cover;
        return null;
    }

    /** A logo at the size it is shown; the tile's own colour, when the logo came on one (0: dark glass). */
    static final class Mark {
        final Bitmap bitmap;
        final int tile;
        Mark(Bitmap bitmap, int tile) { this.bitmap = bitmap; this.tile = tile; }
    }

    private AppLogo() {}

    /** This close to an icon's own background is background. */
    private static final int SAME = 40;

    /**
     * The logo on a flat icon ({@code px}: ARGB, also one with round corners) without the colour it stands on: what can
     * be reached from outside goes, what the logo encloses stays. Null: it has no flat colour round a logo.
     */
    static int[] lift(int[] px, int w, int h) { return lift(px, w, h, false); }

    /** {@code all}: also what the logo encloses, where it's that colour (the inside of an "a" on a service's cover). */
    static int[] lift(int[] px, int w, int h, boolean all) {
        int left = AppArt.edge(px, w, h, false), right = AppArt.edge(px, w, h, true);
        if (apart(left, right) > SAME) return null;
        int[] todo = new int[w * h];
        boolean[] gone = new boolean[w * h];
        int n = 0;
        for (int i = 0; i < w * h; i++) {
            int x = i % w, y = i / w;
            if ((all || x == 0 || y == 0 || x == w - 1 || y == h - 1) && back(px[i], left)) { gone[i] = true; todo[n++] = i; }
        }
        for (int k = 0; k < n; k++) {
            int i = todo[k], x = i % w, y = i / w;
            for (int d = 0; d < 4; d++) {
                int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), ny = y + (d == 2 ? 1 : d == 3 ? -1 : 0), j = ny * w + nx;
                if (nx < 0 || ny < 0 || nx >= w || ny >= h || gone[j] || !back(px[j], left)) continue;
                gone[j] = true;
                todo[n++] = j;
            }
        }
        int[] out = px.clone();
        int ink = 0;
        for (int i = 0; i < w * h; i++) {
            if (gone[i]) { out[i] = 0; continue; }
            if ((px[i] >>> 24) < 24) continue;
            ink++;
            if (!beside(gone, i, w, h)) continue;
            // the logo's own edge is mixed with the background: its colour from further in, only as much of it as was there
            int x = i % w, y = i / w, own = px[i], far = apart(own, left);
            for (int ny = Math.max(0, y - 3); ny <= Math.min(h - 1, y + 3); ny++) for (int nx = Math.max(0, x - 3); nx <= Math.min(w - 1, x + 3); nx++) {
                int q = px[ny * w + nx];
                if (!gone[ny * w + nx] && apart(q, left) > far) { far = apart(q, left); own = q; }
            }
            int a = Math.min(255, Math.round(255f * apart(px[i], left) / Math.max(1, far)));
            out[i] = a << 24 | (own & 0xFFFFFF);
        }
        return ink < 0.02f * w * h || ink > 0.7f * w * h ? null : out;
    }

    private static boolean back(int p, int ref) { return (p >>> 24) < 24 || apart(p, ref) <= SAME; }

    private static boolean beside(boolean[] gone, int i, int w, int h) {
        int x = i % w, y = i / w;
        return x > 0 && gone[i - 1] || x < w - 1 && gone[i + 1] || y > 0 && gone[i - w] || y < h - 1 && gone[i + w];
    }

    /** How far two colours are apart in the channel they differ most. */
    private static int apart(int a, int b) {
        return Math.max(Math.abs((a >> 16 & 255) - (b >> 16 & 255)), Math.max(Math.abs((a >> 8 & 255) - (b >> 8 & 255)), Math.abs((a & 255) - (b & 255))));
    }

    /** Dark all over: it can't be read on anything dark. */
    static boolean lost(int[] px) {
        int ink = 0, dim = 0;
        for (int p : px) {
            if ((p >>> 24) < 128) continue;
            ink++;
            if (AppArt.luminance(p) < 0.11) dim++;
        }
        return dim > 0.9f * ink;
    }

    /** A film's logo for the dark show page: white when it's {@link #lost} there, unless it's a whole block. */
    static Bitmap onDark(Bitmap b) {
        int w = 96, h = Math.max(1, Math.min(96, Math.round(96f * b.getHeight() / b.getWidth())));
        int[] px = new int[w * h];
        Bitmap s = Bitmap.createScaledBitmap(b, w, h, true);
        s.getPixels(px, 0, w, 0, 0, w, h);
        return lost(px) && !square(px, w, h) ? white(b) : b;
    }

    /** How a logo ({@code px}: ARGB) reads on a dark tile. */
    static int reads(int[] px) {
        int ink = 0, dark = 0;
        for (int p : px) {
            if ((p >>> 24) < 128) continue;
            ink++;
            if (AppArt.luminance(p) < 0.03) dark++;
        }
        if (ink == 0) return TILE;
        float share = dark / (float) ink;
        return lost(px) ? WHITE : share < 0.35f ? SHOW : TURN;
    }

    /** Black and dark grey the other way round, any colour as it is. */
    static int turned(int p) {
        int r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255, most = Math.max(r, Math.max(g, b));
        return most >= 110 || most - Math.min(r, Math.min(g, b)) >= 40 ? p : p & 0xFF000000 | 255 - r << 16 | 255 - g << 8 | 255 - b;
    }

    /** The icon is a whole square (or a round one) with something on it, not a logo with room round it. */
    static boolean square(int[] px, int w, int h) {
        int x0 = w, y0 = h, x1 = -1, y1 = -1, ink = 0;
        for (int i = 0; i < w * h; i++) {
            if ((px[i] >>> 24) < 128) continue;
            ink++;
            x0 = Math.min(x0, i % w); x1 = Math.max(x1, i % w);
            y0 = Math.min(y0, i / w); y1 = Math.max(y1, i / w);
        }
        float box = (x1 - x0 + 1f) * (y1 - y0 + 1f);
        return ink > 0 && box > 0.6f * w * h && ink > 0.7f * box;
    }

    private static int w() { return Math.round(AppPage.TILE_W * WideRowView.z()); }
    private static int h() { return Math.round(AppPage.TILE * WideRowView.z()); }

    /** Off the main thread, with the app list: the service's logo if the TV has it already, else the app's own. */
    static void prepare(Context app, AppArt art) {
        try {
            if (art.link != null && Img.file(app, art.link).exists() && fromService(app, art)) return;
        } catch (Exception ignored) {} // no place for pictures: its own
        art.mark = own(art);
    }

    /** Off the main thread: the service's logo, fetched when it must be. False: it couldn't be had. */
    static boolean fromService(Context app, AppArt art) {
        final String link = art.link;
        if (link == null) return true; // another one of its tiles had it first
        Mark m = service(app, link, w(), h());
        if (m == null) return false;
        art.mark = m;
        art.link = null; // it's there
        return true;
    }

    /** Off the main thread: a service's logo for a tile of that size; null: none, or it couldn't be had. */
    static Mark service(Context app, String link, int tileW, int tileH) {
        LogoFit.Art a = link == null ? null : LogoFit.load(app, link, tileW, tileH);
        if (a == null || !a.trimmed) return null;
        int[] px = new int[a.bitmap.getWidth() * a.bitmap.getHeight()];
        a.bitmap.getPixels(px, 0, a.bitmap.getWidth(), 0, 0, a.bitmap.getWidth(), a.bitmap.getHeight());
        int w = a.bitmap.getWidth(), h = a.bitmap.getHeight(), bg = a.bg;
        int[] off = bg == 0 ? null : lift(px, w, h, true); // cut from a cover: without the cover's colour, on the same tile as the rest
        if (off != null) { px = off; bg = 0; }
        return new Mark(bg != 0 ? a.bitmap : readable(off == null ? a.bitmap : Bitmap.createBitmap(off, w, h, Bitmap.Config.ARGB_8888), reads(px)), bg);
    }

    /** The app's own logo; null: it has none (its first letter then). */
    static Mark own(AppArt art) { return own(art, w(), h()); }

    static Mark own(AppArt art, int tileW, int tileH) {
        if (art.logo == null) return null;
        Drawable d = art.logo.getConstantState() == null ? art.logo : art.logo.getConstantState().newDrawable().mutate(); // the same icon may be on screen elsewhere
        final int n = 432, boxW = Math.round(tileW * LogoFit.BOX_W), boxH = Math.round(tileH * LogoFit.BOX_H);
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        draw(new Canvas(b), d, n * art.bleed, n / 2f, n / 2f);
        int[] px = new int[n * n];
        b.getPixels(px, 0, n, 0, 0, n, n);
        LogoFit.Fit f = LogoFit.measure(px, n, n);
        boolean lifted = square(px, n, n);
        if (lifted) {
            px = lift(px, n, n);
            if (px == null) { b.recycle(); return new Mark(whole(art, d, boxH), 0); } // a picture: all of it
            b.setPixels(px, 0, n, 0, 0, n, n);
            f = LogoFit.measure(px, n, n);
        }
        int how = f.picture || f.bg != 0 ? TILE : reads(px);
        if (how == TILE) { b.recycle(); return new Mark(whole(art, d, boxH), 0); }
        int[] size = LogoFit.size(f.w, f.h, boxW, boxH);
        float k = size[0] / (float) f.w; // of the measured picture to the one shown; never more than twice the icon's own size
        if (art.logoPx > 0) k = Math.min(k, 2f * art.logoPx / n);
        int ow = Math.max(1, Math.round(f.w * k)), oh = Math.max(1, Math.round(f.h * k));
        // drawn at twice the size and halved: every edge is an average, never a step
        Bitmap two = Bitmap.createBitmap(ow * 2, oh * 2, Bitmap.Config.ARGB_8888);
        if (lifted) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            new Canvas(two).drawBitmap(b, new android.graphics.Rect(f.x, f.y, f.x + f.w, f.y + f.h), new android.graphics.Rect(0, 0, ow * 2, oh * 2), p);
        } else draw(new Canvas(two), d, n * art.bleed * k * 2, (n / 2f - f.x) * k * 2, (n / 2f - f.y) * k * 2);
        b.recycle();
        return new Mark(readable(half(two), how), 0);
    }

    /** {@code d} in a square of {@code s} px round {@code cx}, {@code cy}. */
    private static void draw(Canvas c, Drawable d, float s, float cx, float cy) {
        int iw = d.getIntrinsicWidth(), ih = d.getIntrinsicHeight();
        float aspect = iw > 0 && ih > 0 ? iw / (float) ih : 1f, dw = aspect >= 1f ? s : s * aspect, dh = aspect >= 1f ? s / aspect : s;
        d.setFilterBitmap(true);
        d.setBounds(Math.round(cx - dw / 2), Math.round(cy - dh / 2), Math.round(cx + dw / 2), Math.round(cy + dh / 2));
        d.draw(c);
    }

    /** The whole icon on its own colours, {@code s} px, with round corners. */
    private static Bitmap whole(AppArt art, Drawable d, int s) {
        int n = s * 2;
        Bitmap flat = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888), two = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(flat);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setShader(new LinearGradient(0, 0, n, 0, art.left, art.right, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, n, n, p);
        draw(c, d, n * art.bleed, n / 2f, n / 2f);
        p.setShader(new BitmapShader(flat, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        new Canvas(two).drawRoundRect(0, 0, n, n, n * 0.22f, n * 0.22f, p);
        flat.recycle();
        return half(two);
    }

    private static Bitmap half(Bitmap two) {
        Bitmap out = Bitmap.createScaledBitmap(two, two.getWidth() / 2, two.getHeight() / 2, true);
        if (out != two) two.recycle();
        return out;
    }

    /** {@code b} as {@link #reads} found it reads best. */
    private static Bitmap readable(Bitmap b, int how) {
        if (how == WHITE) return white(b);
        if (how != TURN) return b;
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        for (int i = 0; i < px.length; i++) px[i] = turned(px[i]);
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    private static Bitmap white(Bitmap b) {
        Bitmap out = b.copy(Bitmap.Config.ARGB_8888, true);
        Paint p = new Paint();
        p.setColor(0xFFFFFFFF);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        new Canvas(out).drawRect(0, 0, out.getWidth(), out.getHeight(), p);
        return out;
    }
}
