package tv.suppa.home;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;

/**
 * What an app's wide panel is made of (2.0.0): the colours at its icon's left and right edge carry on across the panel,
 * and its logo stands on them. Read with the app list for the apps on the row, off the main thread.
 */
final class AppArt {
    static final int GREY = 0xFF2A2F3A;
    /** px on a 1920 screen: the logo's square on the open panel and on a closed one. */
    static final int LOGO_OPEN = 390, LOGO_CLOSED = 156;
    /** An adaptive icon's layers are 108 wide, of which the middle 72 are seen. */
    private static final float LAYER = 108f / 72f;

    /** The TV's own Settings: a grey gear on grey, hard to see from the sofa. It gets SuppA's gear. */
    private static final java.util.List<String> SETTINGS = java.util.Arrays.asList("com.android.tv.settings", "com.sony.dtv.settings");

    final int left, right;
    final Drawable logo;
    /** px: the logo's own size; 0: it's drawn, sharp at any size. */
    final int logoPx;
    /** How much larger than its square the logo is drawn: an adaptive icon's layer has empty room around it. */
    final float bleed;
    /** Dark words read better on it. */
    final boolean light;
    /** The quiet row's logo, once it's made ({@link AppLogo}); and where its service's logo is, while that's still to come. */
    volatile AppLogo.Mark mark;
    volatile String link;

    AppArt(int left, int right, Drawable logo, int logoPx, float bleed) {
        this.left = left;
        this.right = right;
        this.logo = logo;
        this.logoPx = logoPx;
        this.bleed = bleed;
        light = light(left) || light(right);
    }

    static AppArt of(Context c, Apps.App a, boolean custom) {
        if (!custom && !a.packed && SETTINGS.contains(a.pkg)) return new AppArt(0xFF4B5563, 0xFF2A313B, Icon.drawable(c, Icon.GEAR, 0xFFFFFFFF, 0.5f), 0, 1f);
        try {
            AppArt art = of(custom ? a.icon : sharpest(c, a));
            if (!custom && !a.packed) art.link = AppLogo.link(a.pkg);
            return art;
        } catch (Throwable t) { // a broken icon: the name on quiet grey
            return new AppArt(GREY, GREY, null, 0, 1f);
        }
    }

    static AppArt of(Drawable icon) {
        if (icon == null) return new AppArt(GREY, GREY, null, 0, 1f);
        if (icon instanceof AdaptiveIconDrawable) {
            Drawable front = ((AdaptiveIconDrawable) icon).getForeground(), back = ((AdaptiveIconDrawable) icon).getBackground();
            if (front != null && back != null) {
                int[] px = pixels(back);
                return new AppArt(edge(px, N, N, false), edge(px, N, N, true), front, Math.round(size(front) / LAYER), LAYER);
            }
        }
        int[] px = pixels(icon);
        return new AppArt(edge(px, N, N, false), edge(px, N, N, true), rounded(icon), size(icon), 1f);
    }

    /** The app's icon in the largest size it brings; the one the list has when that can't be had. */
    private static Drawable sharpest(Context c, Apps.App a) {
        try {
            PackageManager pm = c.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(a.pkg, 0);
            if (!a.packed && ai.icon != 0) {
                Drawable d = pm.getResourcesForApplication(ai).getDrawableForDensity(ai.icon, DisplayMetrics.DENSITY_XXXHIGH, null);
                if (d != null) return d;
            }
        } catch (Throwable ignored) {}
        return a.icon;
    }

    /** A flat icon with round corners: on its own colours nobody sees them, a photo looks cut with care. */
    private static Drawable rounded(Drawable d) {
        if (size(d) <= 0) return d;
        Bitmap b = ((BitmapDrawable) d).getBitmap();
        if (b.getConfig() == Bitmap.Config.HARDWARE) return d; // can't be drawn on here
        Bitmap out = Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG);
        p.setShader(new android.graphics.BitmapShader(b, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP));
        float r = Math.min(b.getWidth(), b.getHeight()) * 0.2f;
        new Canvas(out).drawRoundRect(0, 0, b.getWidth(), b.getHeight(), r, r, p);
        out.setHasMipMap(true); // drawn smaller on a closed panel
        return new BitmapDrawable(android.content.res.Resources.getSystem(), out);
    }

    /** {@code t} of the way from one opaque colour to another. */
    static int mix(int a, int b, float t) {
        int out = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) out |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s;
        return out;
    }

    /** The left and right colour of SuppA's own panels in a theme: its accent, deep enough for white words. */
    static int[] themed(int accent) { return new int[] {mix(accent, 0xFF12151C, 0.62f), mix(accent, 0xFF12151C, 0.84f)}; }

    private static int size(Drawable d) {
        return d instanceof BitmapDrawable && ((BitmapDrawable) d).getBitmap() != null
                ? Math.min(((BitmapDrawable) d).getBitmap().getWidth(), ((BitmapDrawable) d).getBitmap().getHeight()) : 0;
    }

    private static final int N = 24;

    private static int[] pixels(Drawable d) {
        Bitmap b = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888);
        android.graphics.Rect was = d.copyBounds();
        d.setBounds(0, 0, N, N);
        d.draw(new Canvas(b));
        d.setBounds(was);
        int[] px = new int[N * N];
        b.getPixels(px, 0, N, 0, 0, N, N);
        b.recycle();
        return px;
    }

    /** The colour an icon has along its left or right edge: of each middle row the first solid pixel from that side. */
    static int edge(int[] px, int w, int h, boolean right) {
        long r = 0, g = 0, b = 0;
        int n = 0;
        for (int y = h / 4; y < h - h / 4; y++) {
            for (int k = 0; k < w / 2; k++) {
                int p = px[y * w + (right ? w - 1 - k : k)];
                if ((p >>> 24) < 230) continue;
                r += p >> 16 & 255;
                g += p >> 8 & 255;
                b += p & 255;
                n++;
                break;
            }
        }
        return n == 0 ? GREY : 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    /** px on a 1920 screen: a logo is drawn at twice its own size at most, so it never looks blurry. */
    static int logoSize(int own, boolean open) {
        int room = open ? LOGO_OPEN : LOGO_CLOSED;
        return own <= 0 ? room : Math.min(room, own * 2);
    }

    /** White words wouldn't stand out on it: below 3 to 1. */
    static boolean light(int c) { return 1.05 / (luminance(c) + 0.05) < 3; }

    static double luminance(int c) {
        return 0.2126 * line(c >> 16 & 255) + 0.7152 * line(c >> 8 & 255) + 0.0722 * line(c & 255);
    }

    private static double line(int v) {
        double s = v / 255.0;
        return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
}
