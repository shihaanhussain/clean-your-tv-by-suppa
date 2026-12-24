package tv.suppa.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** How a film opens in the style chosen (2.1.0): on Home's own picture, words and buttons only as bars. */
final class ShowSample extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path clip = new Path();
    private final float r;

    ShowSample(Context c, float r) { super(c); this.r = r; }

    @Override protected void onDraw(Canvas c) {
        final float w = getWidth(), h = getHeight();
        final boolean big = DetailsSheet.fills(U.prefs(getContext()).getInt(U.P_SHOW_PAGE, DetailsSheet.BIG));
        clip.reset();
        clip.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        picture(c, 0, 0, w, h);
        float x = w * .05f, low = h * .92f;
        if (big) {
            shade(c, 0, 0, w * .7f, 0, w, h);
            shade(c, 0, h, 0, h * .5f, w, h);
        } else {
            c.drawColor(V.under(0xC2));
            final float l = w * .09f, t = h * .1f;
            clip.reset();
            clip.addRoundRect(l, t, w - l, h - t, r * .6f, r * .6f, Path.Direction.CW);
            c.clipPath(clip);
            c.drawColor(V.raised());
            p.setAlpha(60);
            picture(c, l, t, w - l, h - t);
            x = l + w * .04f;
            low = h * .56f;
            p.setColor(0x40FFFFFF);
            for (int i = 0; i < 4; i++) c.drawCircle(x + w * (.03f + i * .085f), h * .74f, w * .028f, p);
            for (int i = 0; i < 4; i++) c.drawRoundRect(w * (.5f + i * .095f), h * .65f, w * (.575f + i * .095f), h * .84f, r * .15f, r * .15f, p);
        }
        final float u = h * .01f;
        bar(c, x, low - 34 * u, w * .3f, 7 * u, 0xFFF4F5F7);
        bar(c, x, low - 22 * u, w * .22f, 2.2f * u, 0xB3F4F5F7);
        bar(c, x, low - 17 * u, w * .38f, 2.2f * u, 0x80F4F5F7);
        bar(c, x, low - 13 * u, w * .34f, 2.2f * u, 0x80F4F5F7);
        bar(c, x, low - 7 * u, w * .1f, 7 * u, 0xFFF4F5F7);
        bar(c, x + w * .12f, low - 7 * u, w * .13f, 7 * u, 0x40FFFFFF);
        c.restore();
    }

    private void picture(Canvas c, float l, float t, float r, float b) {
        Bitmap art = HomeActivity.picture();
        if (art == null || art.isRecycled()) { if (p.getAlpha() == 255) c.drawColor(0xFF000000 | V.BG); return; }
        float s = Math.max((r - l) / art.getWidth(), (b - t) / art.getHeight()), cx = (l + r) / 2, cy = (t + b) / 2;
        float aw = art.getWidth() * s / 2, ah = art.getHeight() * s / 2;
        c.drawBitmap(art, null, new RectF(cx - aw, cy - ah, cx + aw, cy + ah), p);
        p.setAlpha(255);
    }

    private void shade(Canvas c, float x0, float y0, float x1, float y1, float w, float h) {
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(x0, y0, x1, y1, V.under(0xEC), V.under(0), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
    }

    private void bar(Canvas c, float x, float y, float w, float h, int color) {
        p.setColor(color);
        c.drawRoundRect(x, y, x + w, y + h, h / 2, h / 2, p);
        p.setColor(0xFF000000);
    }
}
