package tv.suppa.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Folders of apps on the row (2.0.0). A folder stands in the row's saved order like an app, under a name no app can
 * have ("folder.1"), so moving, sorting and backups treat it as one. The list itself is one line of text (TV-wide):
 * folder.1|Movies|com.a,com.b;folder.2|Kids|com.c
 */
final class Folders {
    static final String P_LIST = "folders_v1", ID = "folder.";
    /** Three rows of four on the open folder. */
    static final int MAX = 12;

    static final class Folder {
        final String id;
        String name;
        final List<String> apps = new ArrayList<>();
        Folder(String id, String name) { this.id = id; this.name = name; }
    }

    private Folders() {}

    static boolean is(String pkg) { return pkg != null && pkg.matches("folder\\.[0-9]{1,6}"); }

    /** Anything damaged (an edited backup) is left out; an app is in one folder at most. */
    static List<Folder> parse(String saved) {
        List<Folder> out = new ArrayList<>();
        java.util.Set<String> ids = new LinkedHashSet<>(), taken = new LinkedHashSet<>();
        for (String one : (saved == null ? "" : saved).split(";")) {
            String[] f = one.split("\\|", -1);
            if (f.length != 3 || !is(f[0]) || clean(f[1]).isEmpty() || !ids.add(f[0])) continue;
            Folder d = new Folder(f[0], clean(f[1]));
            for (String p : f[2].split(",")) if (Apps.packageName(p) && !is(p) && d.apps.size() < MAX && taken.add(p)) d.apps.add(p);
            if (!d.apps.isEmpty()) out.add(d);
        }
        return out;
    }

    static String text(List<Folder> all) {
        StringBuilder sb = new StringBuilder();
        for (Folder f : all) {
            if (f.apps.isEmpty()) continue; // the last app went out: the folder goes too
            if (sb.length() > 0) sb.append(';');
            sb.append(f.id).append('|').append(clean(f.name)).append('|').append(String.join(",", f.apps));
        }
        return sb.toString();
    }

    /** A name fit to be kept: one line, without the signs that hold the list together. */
    static String clean(String name) {
        String s = name == null ? "" : name.replaceAll("[|;\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        return s.length() > 24 ? s.substring(0, 24).trim() : s;
    }

    static Folder find(List<Folder> all, String id) {
        for (Folder f : all) if (f.id.equals(id)) return f;
        return null;
    }

    /** A new one, under the first free number. */
    static Folder add(List<Folder> all, String name) {
        int n = 1;
        while (find(all, ID + n) != null) n++;
        Folder f = new Folder(ID + n, clean(name));
        all.add(f);
        return f;
    }

    /** Puts an app in, out of any other folder. False: it's full. */
    static boolean put(List<Folder> all, Folder into, String pkg) {
        if (into.apps.contains(pkg)) return true;
        if (into.apps.size() >= MAX) return false;
        for (Folder f : all) f.apps.remove(pkg);
        into.apps.add(pkg);
        return true;
    }

    /** The row after an app went into a folder: a new folder takes its place, one that's there already stays put. */
    static List<String> rowWith(List<String> row, String pkg, String id) {
        List<String> out = new ArrayList<>(row);
        int at = out.indexOf(pkg);
        if (!out.contains(id)) {
            if (at < 0) out.add(id);
            else out.set(at, id);
        }
        out.remove(pkg);
        return out;
    }

    /** The row after a folder was taken apart: its apps stand where it stood, as far as there's room. */
    static List<String> rowWithout(List<String> row, Folder f, int most) {
        List<String> out = new ArrayList<>(row);
        int at = out.indexOf(f.id);
        out.remove(f.id);
        if (at < 0) at = out.size();
        for (String p : f.apps) if (!out.contains(p) && out.size() < most) out.add(at++, p);
        return out;
    }

    // ------------------------------------------------------------------ on the TV

    static List<Folder> load(Context c) { return parse(U.prefs(c).getString(P_LIST, "")); }

    static void save(Context c, List<Folder> all) { U.prefs(c).edit().putString(P_LIST, text(all)).apply(); }

    private static final Map<String, Apps.App> MADE = new HashMap<>();
    private static final Map<String, String> MADE_OF = new HashMap<>();

    /** The folders as the row's own entries, each with a picture of its first four apps. One whose apps are all gone is left out. */
    static synchronized List<Apps.App> asApps(Context c, List<Apps.App> all) {
        List<Apps.App> out = new ArrayList<>();
        for (Folder f : load(c)) {
            List<Apps.App> in = in(f, all);
            if (in.isEmpty()) continue;
            StringBuilder key = new StringBuilder(f.name);
            for (Apps.App a : in) key.append('|').append(a.pkg).append(System.identityHashCode(a.icon));
            Apps.App made = MADE.get(f.id);
            if (made == null || !key.toString().equals(MADE_OF.get(f.id))) {
                made = new Apps.App();
                made.pkg = f.id;
                made.label = f.name;
                made.category = Apps.OTHER;
                made.icon = new BitmapDrawable(c.getResources(), picture(in, Math.round(192 * WideRowView.z()), .12f));
                made.art = new AppArt(0xFF3A3F49, 0xFF23262D, made.icon, 0, 1f);
                made.art.mark = new AppLogo.Mark(picture(in, Math.round(104 * WideRowView.z()), 0f), 0);
                MADE.put(f.id, made);
                MADE_OF.put(f.id, key.toString());
            }
            out.add(made);
        }
        return out;
    }

    /** The apps in a folder that are on this TV, in its order. */
    static List<Apps.App> in(Folder f, List<Apps.App> all) {
        List<Apps.App> out = new ArrayList<>();
        if (f != null) for (String p : f.apps) for (Apps.App a : all) if (a.pkg.equals(p)) { out.add(a); break; }
        return out;
    }

    /** Every app in some folder: Home reads their logos along with the row's. */
    static List<Apps.App> members(Context c, List<Apps.App> all) {
        List<Apps.App> out = new ArrayList<>();
        for (Folder f : load(c)) out.addAll(in(f, all));
        return out;
    }

    /** Where icon {@code i} of {@code n} goes in a square of 1 inside {@code margin}: {left, top, size}. One big, two side by side, more two by two. */
    static float[] spot(int n, int i, float margin) {
        final float room = 1f - 2 * margin, gap = room * .08f, one = n == 1 ? room * .74f : (room - gap) / 2f;
        if (n == 1) return new float[] {.5f - one / 2f, .5f - one / 2f, one};
        return new float[] {margin + (i % 2) * (one + gap), n == 2 ? .5f - one / 2f : margin + (i / 2) * (one + gap), one};
    }

    /** Up to four icons with round corners. */
    private static Bitmap picture(List<Apps.App> in, int size, float margin) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        final int n = Math.min(4, in.size());
        for (int i = 0; i < n; i++) {
            Drawable d = in.get(i).icon;
            if (d == null) continue;
            d = d.getConstantState() == null ? d : d.getConstantState().newDrawable().mutate(); // the app's own keeps its bounds
            float[] at = spot(n, i, margin);
            float x = at[0] * size, y = at[1] * size, one = at[2] * size;
            Path round = new Path();
            round.addRoundRect(x, y, x + one, y + one, one * .24f, one * .24f, Path.Direction.CW);
            c.save();
            c.clipPath(round);
            d.setBounds(Math.round(x), Math.round(y), Math.round(x + one), Math.round(y + one));
            d.draw(c);
            c.restore();
        }
        return b;
    }
}
