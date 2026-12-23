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
 * One app on the wide page (2.0.0): its icon's colours across the panel, its logo on them, its name once it's open.
 * It draws itself at whatever width it has, so opening one asks for no layout.
 */
final class WidePanel extends View {
    /** px on a 1920 screen: a flat icon stays clear of the name; an app whose logo is its name may be larger. */
    private static final int LOGO_NAMED = 290, LOGO_FLAT = 240;

    private final AppArt art;
    private final String label;
    private final boolean showName;
    private final Drawable logo;
    private final float aspect;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Shader across;
    private final Paint over = new Paint(Paint.ANTI_ALIAS_FLAG), frost = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int kind = Finish.kind;
    private boolean snow;
    private final Matrix wide = new Matrix();
    private final float z = WideRowView.z();
    private CharSequence shown;
    private float open;

    WidePanel(Context c, AppArt art, String label, boolean showName) {
        super(c);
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
        final float h = WideRow.HEIGHT * z;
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
        frost.setShader(new LinearGradient(0, 0, 0, 46 * z, new int[] {0x8CF4F9FF, 0x3DE6F2FF, 0x00E6F2FF}, new float[] {0f, .4f, 1f}, Shader.TileMode.CLAMP));
        text.setTypeface(V.font(c, 700));
        text.setTextSize(44 * z);
        text.setLetterSpacing(-0.02f);
        text.setColor(AppArt.light(left) ? 0xFF10131A : 0xFFFFFFFF);
        setId(View.generateViewId());
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDefaultFocusHighlightEnabled(false);
        setContentDescription(label);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), WideRow.RADIUS * z); }
        });
        setClipToOutline(true);
        setElevation(8 * z);
    }

    /** An app's colour in the finish you chose: on Basalt darker and quieter, as if it were set in the stone. */
    static int made(int color, int finish) { return finish == Finish.BASALT ? AppArt.mix(color, 0xFF1B1D21, 0.5f) : color; }

    /** Snow lies along its top while it snows. */
    void snow(boolean on) {
        if (on == snow) return;
        snow = on;
        invalidate();
    }

    /** 0: narrow, 1: open. */
    void setOpen(float f) {
        if (f == open) return;
        open = f;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        wide.setScale(w, 1);
        across.setLocalMatrix(wide);
        c.drawRect(0, 0, w, h, fill);
        if (kind == Finish.BASALT) c.drawRect(0, 0, w, h, over);
        boolean named = showName && logo != null;
        if (logo != null) {
            int room = !showName ? AppArt.LOGO_OPEN : art.bleed > 1f ? LOGO_NAMED : LOGO_FLAT;
            float shut = AppArt.logoSize(art.logoPx, false), wideOpen = Math.min(room, AppArt.logoSize(art.logoPx, true));
            float s = (shut + (wideOpen - shut) * open) * z * art.bleed;
            float lw = aspect >= 1f ? s : s * aspect, lh = aspect >= 1f ? s / aspect : s;
            float cx = w / 2f, cy = h / 2f - (named ? 24 * z * open : 0);
            logo.setBounds(Math.round(cx - lw / 2), Math.round(cy - lh / 2), Math.round(cx + lw / 2), Math.round(cy + lh / 2));
            logo.draw(c);
        }
        if (showName && open > 0.6f) {
            float pad = 34 * z;
            if (shown == null) shown = TextUtils.ellipsize(label, text, WideRow.OPEN * z - 2 * pad, TextUtils.TruncateAt.END);
            text.setAlpha(Math.round(255 * (open - 0.6f) / 0.4f));
            c.drawText(shown, 0, shown.length(), pad, h - 36 * z, text);
        }
        if (kind == Finish.CRYSTAL) c.drawRect(0, 0, w, h, over);
        if (snow) c.drawRect(0, 0, w, 46 * z, frost);
        c.drawRoundRect(0, 0, w, h, WideRow.RADIUS * z, WideRow.RADIUS * z, rim);
    }
}
