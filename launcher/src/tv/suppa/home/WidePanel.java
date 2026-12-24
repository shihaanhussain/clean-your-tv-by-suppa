package tv.suppa.home;

import android.content.Context;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewOutlineProvider;

/**
 * One app on the page (2.0.0): its icon's colours across the panel, its logo on them, its name once it's open; in the
 * quiet row only its logo on a dark tile, in the list its name, with the icon before it once you're on it. It draws itself at
 * whatever size it has, so opening one asks for no layout.
 */
final class WidePanel extends View {
    /** px on a 1920 screen: a flat icon stays clear of the name; an app whose logo is its name may be larger. */
    private static final int LOGO_NAMED = 290, LOGO_FLAT = 240;
    /** The quiet row's dark glass, as the buttons at the top have it; and with the highlight on it. */
    private static final int GLASS = 0xC41A1816, GLASS_ON = 0xDB2C2926;

    private final int page;
    /** Only the logo, until you're on it. */
    private final boolean bare;
    private final AppArt art;
    private final String label;
    private final boolean showName;
    private final Drawable logo;
    private final float aspect;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG), body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Shader across;
    private final Paint over = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int kind = Finish.kind;
    private final Matrix wide = new Matrix();
    private final float z = WideRowView.z();
    private CharSequence shown, shownOn;
    /** The list: its larger words, and the app's icon as a tile, made once. */
    private TextPaint large;
    private Paint tile;
    private float open;

    WidePanel(Context c, int page, AppArt art, String label, boolean showName) {
        super(c);
        this.page = page;
        bare = page == AppPage.QUIET && U.bare(c);
        this.art = art;
        this.label = label;
        this.showName = showName || art.logo == null;
        Drawable d = art.logo;
        if (d != null && d.getConstantState() != null) d = d.getConstantState().newDrawable(c.getResources()).mutate();
        logo = d; // a copy: the same icon may be on screen elsewhere, in another size
        int iw = d == null ? 0 : d.getIntrinsicWidth(), ih = d == null ? 0 : d.getIntrinsicHeight();
        aspect = iw > 0 && ih > 0 ? iw / (float) ih : 1f;
        int left = made(art.left, kind), right = made(art.right, kind);
        across = new LinearGradient(0, 0, 1, 0, left, right, Shader.TileMode.CLAMP);
        fill.setShader(across);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(4 * z); // half of it falls outside the panel
        rim.setColor(0x29FFFFFF);
        final float h = (page == AppPage.WIDE ? WideRow.HEIGHT : page == AppPage.NAMES ? AppPage.LOGO : AppPage.TILE) * z;
        if (kind == Finish.CRYSTAL) { // light over thick glass: a bright top edge, a clear middle, a glow below
            over.setShader(new LinearGradient(0, 0, 0, h, new int[] {0x4DFFFFFF, 0x14FFFFFF, 0x00FFFFFF, 0x1FFFFFFF},
                    new float[] {0f, .30f, .62f, 1f}, Shader.TileMode.CLAMP));
            rim.setStrokeWidth(5 * z);
            rim.setColor(0xFFFFFFFF);
            rim.setShader(new LinearGradient(0, 0, h * .5f, h, new int[] {0xD1FFFFFF, 0x57FFFFFF, 0x47FFFFFF, 0x99FFFFFF},
                    new float[] {0f, .38f, .66f, 1f}, Shader.TileMode.CLAMP));
        } else if (kind == Finish.BASALT) { // matte stone: its grain, hardly an edge
            over.setShader(new BitmapShader(Finish.grain(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
            rim.setColor(0x1CFFFFFF);
        }
        text.setTypeface(V.font(c, 700));
        text.setTextSize(44 * z);
        text.setLetterSpacing(-0.02f);
        text.setColor(AppArt.light(left) ? 0xFF10131A : 0xFFFFFFFF);
        if (page == AppPage.NAMES) {
            text.setTypeface(V.font(c, 550));
            text.setTextSize(AppPage.WORDS_PX * z);
            large = new TextPaint(text);
            large.setTypeface(V.font(c, 700));
            large.setTextSize(AppPage.WORDS_ON_PX * z);
        }
        if (page == AppPage.QUIET) logo(c.getApplicationContext());
        setId(View.generateViewId());
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDefaultFocusHighlightEnabled(false);
        setContentDescription(label);
        if (page == AppPage.NAMES) return; // words on the picture: no edges, no shadow
        if (page == AppPage.QUIET) return; // it draws its own round corners
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius()); }
        });
        setClipToOutline(true);
        setElevation(8 * z);
    }

    /** The quiet row's logo: the app's own at once, its service's as soon as that has come. */
    private void logo(final Context app) {
        if (art.mark == null) art.mark = AppLogo.own(art);
        rim.setStrokeWidth((kind == Finish.CRYSTAL ? 2.5f : 2) * z);
        if (kind == Finish.FROST) rim.setColor(0x1FFFFFFF);
        if (art.link != null) U.IMG.execute(() -> { if (AppLogo.fromService(app, art)) postInvalidate(); });
    }

    /** An app's colour in the finish you chose: on Basalt darker and quieter, as if it were set in the stone. */
    static int made(int color, int finish) {
        if (finish != Finish.BASALT) return color;
        int stone = color;
        for (float t = 0.5f; t < 1f; t += 0.02f) { // a white app would be a grey slab at half: darker until it's stone too
            stone = AppArt.mix(color, 0xFF1B1D21, t);
            if (AppArt.luminance(stone) <= 0.055) break;
        }
        return stone;
    }

    /** 0: narrow, 1: open. */
    void setOpen(float f) {
        if (f == open) return;
        open = f;
        invalidate();
    }

    private float radius() { return (page == AppPage.WIDE ? WideRow.RADIUS : page == AppPage.NAMES ? AppPage.LOGO_R : AppPage.TILE_R) * z; }

    @Override protected void onFocusChanged(boolean gain, int direction, android.graphics.Rect from) {
        super.onFocusChanged(gain, direction, from);
        if (page != AppPage.WIDE) invalidate(); // its words are quieter while you're elsewhere, its tile darker
    }

    @Override protected void onDraw(Canvas c) {
        if (page == AppPage.NAMES) line(c);
        else if (page == AppPage.QUIET) glass(c, getWidth(), getHeight());
        else panel(c, getWidth(), getHeight());
    }

    private void back(Canvas c, float w, float h) {
        wide.setScale(w, 1);
        across.setLocalMatrix(wide);
        c.drawRect(0, 0, w, h, fill);
        if (kind == Finish.BASALT) c.drawRect(0, 0, w, h, over);
    }

    private void edge(Canvas c, float w, float h) {
        if (kind == Finish.CRYSTAL) c.drawRect(0, 0, w, h, over);
        c.drawRoundRect(0, 0, w, h, radius(), radius(), rim);
    }

    /** The logo in a square of {@code s} px, its middle at {@code cx}, {@code cy}. */
    private void logo(Canvas c, float s, float cx, float cy) {
        s *= art.bleed;
        if (kind == Finish.BASALT && art.bleed <= 1f && art.logoPx > 0) s *= 0.8f; // its own square shows here: a tile set in the stone
        float lw = aspect >= 1f ? s : s * aspect, lh = aspect >= 1f ? s / aspect : s;
        logo.setBounds(Math.round(cx - lw / 2), Math.round(cy - lh / 2), Math.round(cx + lw / 2), Math.round(cy + lh / 2));
        logo.draw(c);
    }

    /** The list: only its icon, as large as the tile; one without: the first letter of its name. */
    private void icon(Canvas c, float w, float h) {
        back(c, w, h);
        if (logo != null) logo(c, AppPage.icon(art.logoPx, AppPage.LOGO) * z, w / 2f, h / 2f);
        else letter(c, w, h);
        edge(c, w, h);
    }

    private void letter(Canvas c, float w, float h) {
        if (label == null || label.isEmpty()) return;
        String first = new String(Character.toChars(label.codePointAt(0)));
        Paint p = new Paint(text);
        p.setTextSize(h * 0.5f);
        c.drawText(first, (w - p.measureText(first)) / 2f, h * 0.675f, p);
    }

    /** The quiet row: a dark tile, its logo in the middle of it, a fine line round it. */
    private void glass(Canvas c, float w, float h) {
        final AppLogo.Mark m = art.mark;
        final float r = radius(), in = rim.getStrokeWidth() / 2f;
        final boolean tiled = !bare || isFocused();
        if (tiled) {
            body.setColor(m != null && m.tile != 0 ? m.tile : isFocused() ? GLASS_ON : GLASS); // its logo brings that colour along: lighter, a box would show round it
            c.drawRoundRect(0, 0, w, h, r, r, body);
            if (kind != Finish.FROST) c.drawRoundRect(0, 0, w, h, r, r, over);
        }
        if (m == null) letter(c, w, h);
        else c.drawBitmap(m.bitmap, Math.round((w - m.bitmap.getWidth()) / 2f), Math.round((h - m.bitmap.getHeight()) / 2f), null); // on whole pixels: sharp
        if (tiled) c.drawRoundRect(in, in, w - in, h - in, r - in, r - in, rim);
    }

    /** A line of the list: its name; the one you're on large and white, its icon before it. */
    private void line(Canvas c) {
        final float mid = getHeight() / 2f, x = (AppPage.WORDS - AppPage.LEFT + (AppPage.WORDS_ON - AppPage.WORDS) * open) * z;
        if (open > 0.02f) {
            if (tile == null) tile = tile();
            float s = AppPage.LOGO * z;
            tile.setAlpha(Math.round(255 * open));
            c.save();
            c.translate(0, mid - s / 2);
            c.drawRoundRect(0, 0, s, s, radius(), radius(), tile);
            c.restore();
        }
        final boolean big = open > 0.5f;
        TextPaint p = big ? large : text;
        float px = (AppPage.WORDS_PX + (AppPage.WORDS_ON_PX - AppPage.WORDS_PX) * open) * z;
        if (shown == null) shown = cut(text, AppPage.WORDS);
        if (big && shownOn == null) shownOn = cut(large, AppPage.WORDS_ON);
        CharSequence s = big ? shownOn : shown;
        p.setTextSize(px);
        p.setColor(AppArt.mix(0xFFC3CAD3, 0xFFFFFFFF, isFocused() ? open : 0f));
        c.drawText(s, 0, s.length(), x, mid + px * 0.35f, p);
    }

    /** Its name as it fits from {@code left} on, at the size {@code p} has at rest. */
    private CharSequence cut(TextPaint p, int left) {
        p.setTextSize((p == large ? AppPage.WORDS_ON_PX : AppPage.WORDS_PX) * z);
        return TextUtils.ellipsize(label, p, (AppPage.LEFT + AppPage.LIST_WIDTH - left) * z, TextUtils.TruncateAt.END);
    }

    /** The app's icon with its colours, light and edge, as a paint: round corners stay smooth at every step of its fade. */
    private Paint tile() {
        int s = Math.max(1, Math.round(AppPage.LOGO * z));
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888);
        icon(new Canvas(b), s, s);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setShader(new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        return p;
    }

    private void panel(Canvas c, float w, float h) {
        back(c, w, h);
        boolean named = showName && logo != null;
        if (logo != null) {
            int room = !showName ? AppArt.LOGO_OPEN : art.bleed > 1f ? LOGO_NAMED : LOGO_FLAT;
            float shut = AppArt.logoSize(art.logoPx, false), wideOpen = Math.min(room, AppArt.logoSize(art.logoPx, true));
            logo(c, (shut + (wideOpen - shut) * open) * z, w / 2f, h / 2f - (named ? 24 * z * open : 0));
        }
        if (showName && open > 0.6f) {
            float pad = 34 * z;
            if (shown == null) shown = TextUtils.ellipsize(label, text, WideRow.OPEN * z - 2 * pad, TextUtils.TruncateAt.END);
            text.setAlpha(Math.round(255 * (open - 0.6f) / 0.4f));
            c.drawText(shown, 0, shown.length(), pad, h - 36 * z, text);
        }
        edge(c, w, h);
    }
}
