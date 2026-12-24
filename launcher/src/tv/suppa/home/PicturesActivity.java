package tv.suppa.home;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Set;

/** SuppA: every picture on this TV. Turn one on or off, remove it, choose how often they change, add more from a phone. */
public class PicturesActivity extends Activity {
    private static final int COLS = 4;
    private SharedPreferences prefs;
    private LinearLayout grid;
    private GlassMenu glassMenu;
    private TextView add;
    private int seen = -1, gen;

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (U.isNetflixButton(e)) return true;
        return super.dispatchKeyEvent(e);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        U.init(this);
        V.init(this);
        prefs = U.prefs(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000 | V.BG);
        LinearLayout col = U.col(this);
        int edge = V.px(V.edge(this));
        col.setPadding(edge, V.dp(28), edge, 0);
        LinearLayout head = U.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = V.text(this, Tr.s(R.string.pic_title), 34, 700, V.TEXT);
        title.setLetterSpacing(-0.02f);
        head.addView(title, new LinearLayout.LayoutParams(0, U.WRAP, 1));
        final TextView every = pill(), shuffle = pill(), all = pill();
        add = pill();
        every.setOnClickListener(v -> {
            int now = prefs.getInt(Wallpapers.P_EVERY, Wallpapers.EVERY_DEFAULT);
            prefs.edit().putInt(Wallpapers.P_EVERY, nextEvery(now)).apply();
            every.setText(Tr.s(R.string.pic_every, nextEvery(now)));
        });
        every.setText(Tr.s(R.string.pic_every, prefs.getInt(Wallpapers.P_EVERY, Wallpapers.EVERY_DEFAULT)));
        shuffle.setText(prefs.getBoolean(Wallpapers.P_SHUFFLE, true) ? Tr.s(R.string.pic_shuffle_on) : Tr.s(R.string.pic_shuffle_off));
        shuffle.setOnClickListener(v -> {
            boolean on = !prefs.getBoolean(Wallpapers.P_SHUFFLE, true);
            prefs.edit().putBoolean(Wallpapers.P_SHUFFLE, on).apply();
            shuffle.setText(on ? Tr.s(R.string.pic_shuffle_on) : Tr.s(R.string.pic_shuffle_off));
        });
        add.setText(Tr.s(R.string.pic_add));
        add.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_PHONE_SETUP, true)));
        all.setText(Tr.s(R.string.wall_remove_all_yes));
        all.setOnClickListener(v -> removeAll());
        for (TextView p : new TextView[] {every, shuffle, all, add}) {
            LinearLayout.LayoutParams lp = U.llp(U.WRAP, U.WRAP);
            lp.leftMargin = V.dp(9);
            head.addView(p, lp);
        }
        col.addView(head, U.llp(U.MATCH, U.WRAP));
        TextView help = V.text(this, Tr.s(R.string.pic_help), 12.5f, 500, 0xCCFFFFFF);
        LinearLayout.LayoutParams hp = U.llp(U.WRAP, U.WRAP);
        hp.topMargin = V.dp(4);
        col.addView(help, hp);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        sv.setVerticalFadingEdgeEnabled(true); // rows fade out under the title
        sv.setFadingEdgeLength(V.dp(18));
        grid = U.col(this);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);
        grid.setPadding(V.dp(20), V.dp(16), V.dp(20), V.dp(30)); // room for the ring around the first and last in a row
        sv.addView(grid, new FrameLayout.LayoutParams(U.MATCH, U.WRAP));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(U.MATCH, 0, 1);
        sp.leftMargin = sp.rightMargin = -V.dp(14);
        col.setClipToPadding(false);
        col.addView(sv, sp);
        root.addView(col, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        glassMenu = new GlassMenu(this, root);
        setContentView(root);
    }

    static int nextEvery(int now) {
        for (int m : Wallpapers.EVERY) if (m > now) return m;
        return Wallpapers.EVERY[0];
    }

    @Override protected void onResume() {
        super.onResume();
        int rev = prefs.getInt(Wallpapers.P_REV, 0);
        if (rev != seen) fill(0); // new ones came from the phone meanwhile
    }

    @Override public void onBackPressed() {
        if (glassMenu != null && glassMenu.isOpen()) glassMenu.dismiss(true);
        else super.onBackPressed();
    }

    private TextView pill() {
        TextView t = V.text(this, "", 14, 600, V.TEXT);
        t.setPadding(V.dp(16), V.dp(9), V.dp(16), V.dp(9));
        t.setFocusable(true);
        t.setFocusableInTouchMode(true);
        t.setBackground(V.cinemaSurface(false, 13));
        t.setOnFocusChangeListener((v, has) -> {
            t.setBackground(V.cinemaSurface(has, 13));
        });
        return t;
    }

    private void removeAll() {
        final int n = Wallpapers.count(this);
        if (n == 0) return;
        glassMenu.confirmDanger(Tr.n(R.plurals.wall_remove_all_q, n), Tr.s(R.string.wall_remove_text), Tr.s(R.string.wall_remove_all_yes), () -> {
            final android.content.Context app = getApplicationContext();
            U.IO.execute(() -> {
                Wallpapers.removeAll(app);
                U.MAIN.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    fill(0);
                    add.requestFocus();
                });
            });
        });
    }

    private void fill(int focus) {
        seen = prefs.getInt(Wallpapers.P_REV, 0);
        final int g = ++gen;
        grid.removeAllViews();
        List<String> ids = Wallpapers.ids(this);
        Set<String> off = Wallpapers.off(this);
        LinearLayout row = null;
        int gap = V.dp(13), w = (U.W - 2 * V.px(V.edge(this)) - V.dp(12) - gap * (COLS - 1)) / COLS;
        for (int i = 0; i < ids.size(); i++) {
            if (i % COLS == 0) {
                row = U.row(this);
                row.setClipChildren(false);
                LinearLayout.LayoutParams rp = U.llp(U.MATCH, U.WRAP);
                rp.bottomMargin = gap;
                grid.addView(row, rp);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, w * 9 / 16);
            if (i % COLS > 0) lp.leftMargin = gap;
            View card = card(ids.get(i), !off.contains(ids.get(i)), i, g);
            row.addView(card, lp);
            if (i == Math.min(focus, ids.size() - 1)) card.post(card::requestFocus);
        }
    }

    private View card(final String id, boolean isOn, final int index, final int g) {
        final boolean[] on = {isOn};
        final FrameLayout f = new FrameLayout(this);
        f.setFocusable(true);
        f.setFocusableInTouchMode(true);
        final ImageView im = V.image(this, ImageView.ScaleType.CENTER_CROP);
        im.setBackgroundColor(0x33FFFFFF);
        V.round(im, 13);
        im.setAlpha(on[0] ? 1f : 0.42f);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(U.MATCH, U.MATCH);
        ip.setMargins(V.dp(4), V.dp(4), V.dp(4), V.dp(4));
        f.addView(im, ip);
        final View tick = new View(this);
        tick.setBackground(dot(on[0]));
        f.addView(tick, U.flp(V.dp(18), V.dp(18), Gravity.TOP | Gravity.END, 0, 12, 12, 0));
        final TextView dark = V.text(this, Tr.s(R.string.pic_dark), 11.5f, 700, DepthImage.DARK);
        dark.setPadding(V.dp(9), V.dp(4), V.dp(9), V.dp(4));
        dark.setBackground(V.shape(0xFFFFD27A, 9, 0));
        dark.setVisibility(View.GONE);
        f.addView(dark, U.flp(U.WRAP, U.WRAP, Gravity.BOTTOM | Gravity.START, 12, 0, 0, 12));
        f.setOnFocusChangeListener((v, has) -> {
            GradientDrawable ring = V.shape(0, 17, 0);
            ring.setStroke(V.dp(3), 0xFFFFFFFF);
            f.setForeground(has ? ring : null);
            f.animate().scaleX(has ? 1.04f : 1f).scaleY(has ? 1.04f : 1f).setDuration(160).start();
        });
        f.setOnClickListener(v -> {
            if (on[0] && Wallpapers.on(this).size() <= 1) {
                Toast.makeText(this, Tr.s(R.string.pic_last), Toast.LENGTH_SHORT).show();
                return;
            }
            on[0] = !on[0];
            Wallpapers.setOff(this, id, !on[0]);
            seen = prefs.getInt(Wallpapers.P_REV, 0);
            im.animate().alpha(on[0] ? 1f : 0.42f).setDuration(160).start();
            tick.setBackground(dot(on[0]));
        });
        f.setOnLongClickListener(v -> {
            glassMenu.confirmDanger(Tr.s(R.string.pic_remove_q), Tr.s(R.string.pic_remove_text), Tr.s(R.string.pic_remove_yes), () -> {
                Wallpapers.remove(this, id);
                fill(index);
            });
            return true;
        });
        U.IO.execute(() -> {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 4;
            java.io.File file = Wallpapers.file(this, id);
            final Bitmap bm = file == null ? null : BitmapFactory.decodeFile(file.getPath(), o);
            if (bm == null) return;
            final boolean tooDark = Wallpapers.luma(bm, null) < Wallpapers.TOO_DARK;
            U.MAIN.post(() -> {
                if (g != gen || isDestroyed()) return;
                im.setImageBitmap(bm);
                dark.setVisibility(tooDark ? View.VISIBLE : View.GONE);
            });
        });
        return f;
    }

    /** On: a white dot with a dark centre. Off: an empty ring. */
    private static GradientDrawable dot(boolean on) {
        GradientDrawable d = V.shape(on ? DepthImage.DARK : 0x40000000, 9, 0);
        d.setStroke(V.dp(on ? 5 : 2), 0xFFFFFFFF);
        return d;
    }
}
