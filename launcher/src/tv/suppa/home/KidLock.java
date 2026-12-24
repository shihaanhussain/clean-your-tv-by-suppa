package tv.suppa.home;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Child lock (2.0.0): apps that open only with a PIN, and how long the TV may be watched a day. The rules and what's
 * kept; {@link HomeButtonService} sees which app is in front, {@link LockActivity} asks for the PIN.
 *
 * It keeps children out of apps. It isn't proof against someone who turns SuppA's Home button service off in Android's
 * settings, so Android's settings can be locked too. All of it lives in a file of its own: never in a backup, and a
 * restore leaves it as it is.
 */
final class KidLock {
    static final String FILE = "kidlock";
    private static final String PIN = "pin", APPS = "apps", LIMIT = "limit", DAY = "day", USED = "used", MORE = "more",
            TRIES = "tries", TRIED_AT = "tried_at";

    /** What an app in front gets: nothing, the PIN because it's locked, the PIN because the day's time is up. */
    static final int OPEN = 0, APP = 1, TIME = 2;
    static final int[] LIMITS = {0, 30, 60, 90, 120, 180, 240};
    static final int DIGITS = 4;
    private static final int TRIES_MAX = 5;
    private static final long WAIT_MS = 60_000, WARN_MS = 5 * 60_000L;

    /** Android's own screens: they can be locked, but they aren't TV time. */
    private static final Set<String> SYSTEM = new HashSet<>(Arrays.asList("com.android.tv.settings", "com.android.settings",
            "com.android.systemui", "com.google.android.apps.tv.launcherx", "com.google.android.tvlauncher",
            "com.google.android.tungsten.setupwraith", "com.google.android.permissioncontroller",
            "com.android.permissioncontroller", "com.google.android.packageinstaller", "com.android.packageinstaller"));

    private KidLock() {}

    // ------------------------------------------------------------------ the rules

    /** The PIN as it's kept: a salt, and what the two make together. */
    static String sealed(String pin, String salt) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest((salt + ":" + pin).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder(salt).append(':');
            for (byte x : h) b.append(String.format(java.util.Locale.ROOT, "%02x", x));
            return b.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e); // every Android has both
        }
    }

    static boolean opens(String kept, String pin) {
        int at = kept == null ? -1 : kept.indexOf(':');
        return at > 0 && pin != null && kept.equals(sealed(pin, kept.substring(0, at)));
    }

    static Set<String> apps(String text) {
        Set<String> out = new LinkedHashSet<>();
        for (String p : (text == null ? "" : text).split(",")) if (!p.trim().isEmpty()) out.add(p.trim());
        return out;
    }

    static String text(Set<String> apps) { return String.join(",", apps); }

    /** How long today: no limit, the day's, or up to where time was added. */
    static long allowed(int limitMin, long moreMs) { return limitMin <= 0 ? Long.MAX_VALUE : Math.max(limitMin * 60_000L, moreMs); }

    static boolean system(String pkg) { return SYSTEM.contains(pkg); }

    /** Whether an app in front is TV time. */
    static boolean counts(String pkg, String own) { return pkg != null && !pkg.equals(own) && !system(pkg); }

    /** {@code open}: the app the PIN was given for, while it stays in front. */
    static int verdict(String pkg, Set<String> locked, String open, long allowedMs, long usedMs) {
        if (!system(pkg) && usedMs >= allowedMs) return TIME;
        return locked.contains(pkg) && !pkg.equals(open) ? APP : OPEN;
    }

    /** A TV that just started may still think it's 1970: that isn't another day. */
    static boolean newDay(int stored, int today) { return today != stored && today > 20250101; }

    static boolean warn(long before, long after, long allowedMs) {
        return allowedMs != Long.MAX_VALUE && allowedMs - before > WARN_MS && allowedMs - after <= WARN_MS;
    }

    static long waitMs(int tries, long lastAt, long now) {
        return tries < TRIES_MAX ? 0 : Math.max(0, Math.min(WAIT_MS, lastAt + WAIT_MS - now));
    }

    // ------------------------------------------------------------------ this TV's

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }

    static boolean on(Context c) { return !prefs(c).getString(PIN, "").isEmpty(); }

    static void setPin(Context c, String pin) {
        String salt = Long.toHexString(new java.security.SecureRandom().nextLong());
        prefs(c).edit().putString(PIN, sealed(pin, salt)).remove(TRIES).apply();
        HomeButtonService.kidChanged();
    }

    /** Off: the PIN, the locked apps and the limit are gone. */
    static void clear(Context c) {
        prefs(c).edit().clear().apply();
        HomeButtonService.kidChanged();
    }

    static long waitMs(Context c) {
        SharedPreferences p = prefs(c);
        return waitMs(p.getInt(TRIES, 0), p.getLong(TRIED_AT, 0), System.currentTimeMillis());
    }

    static boolean tryPin(Context c, String pin) {
        SharedPreferences p = prefs(c);
        if (waitMs(c) > 0) return false;
        if (opens(p.getString(PIN, ""), pin)) {
            p.edit().remove(TRIES).apply();
            return true;
        }
        int n = p.getInt(TRIES, 0);
        p.edit().putInt(TRIES, n >= TRIES_MAX ? 1 : n + 1).putLong(TRIED_AT, System.currentTimeMillis()).apply();
        return false;
    }

    // ---- the kids' home (2.1.0): on until the PIN turns it off, and which apps it has

    static final int KIDS_MAX = 12;
    private static final String KIDS = "kids_apps", KIDS_ON = "kids_home";

    /** The apps on the kids' home as it is now: the child's own, in a child's profile. */
    static Set<String> kids(Context c) {
        return kids(c, watching(c));
    }

    /** {@code child}: that profile's; null: the kids' home without one. */
    static Set<String> kids(Context c, String child) { return apps(prefs(c).getString(child == null ? KIDS : CHILD + child, "")); }

    /** For a profile this also makes it a child's. */
    static void setKids(Context c, String child, Set<String> apps) { prefs(c).edit().putString(child == null ? KIDS : CHILD + child, text(apps)).apply(); }

    /** Only with a PIN: without one nobody could be kept in, or get out. */
    static boolean kidsHome(Context c) {
        return on(c) && (prefs(c).getBoolean(KIDS_ON, false) || prefs(c).contains(CHILD + Profiles.activeId(c)));
    }

    // ---- a child's own profile (2.1.0): choosing it opens the kids' home with its apps; at a start the others ask for the PIN

    private static final String CHILD = "child_", ASKING = "asking";

    static boolean child(Context c, String id) { return on(c) && prefs(c).contains(CHILD + id); }

    static boolean anyChild(Context c) { return children(c, true).size() > 0; }

    static List<Profiles.Profile> grownUps(Context c) { return children(c, false); }

    static List<Profiles.Profile> children(Context c, boolean which) {
        List<Profiles.Profile> out = new ArrayList<>();
        for (Profiles.Profile p : Profiles.list(c)) if (child(c, p.id) == which) out.add(p);
        return out;
    }

    /** No child's profile, or not any more. */
    static void grownUp(Context c, String id) {
        prefs(c).edit().remove(CHILD + id).remove(timeKey(USED, id)).remove(timeKey(MORE, id)).apply();
    }

    private static final String[] ANIMALS = {"panda", "bunny", "penguin", "bear", "cat", "fox"};

    /** The avatar of the {@code n}th child, from 0. */
    static String animal(int n) { return "icon:" + ANIMALS[n % ANIMALS.length]; }

    /** {@code name}, or "Kids 2" when there's one already. */
    static String nextName(String name, List<String> taken) {
        String out = name;
        for (int n = 2; has(taken, out); n++) out = name + " " + n;
        return out;
    }

    private static boolean has(List<String> names, String name) {
        for (String s : names) if (s.trim().equalsIgnoreCase(name)) return true;
        return false;
    }

    // Each child's minutes are their own (2.1.1); without a child's profile in use the TV has one count.

    static String timeKey(String what, String child) { return child == null ? what : what + "_" + child; }

    /** Counted from midnight: every child's minutes, and the time added. */
    static boolean ofTheDay(String key) {
        return key.equals(USED) || key.equals(MORE) || key.startsWith(USED + "_") || key.startsWith(MORE + "_");
    }

    /** The child whose profile is in use, or null. */
    private static String watching(Context c) {
        String id = Profiles.activeId(c);
        return child(c, id) ? id : null;
    }

    /** "Who's watching?" waits for an answer that needs the PIN. Written down: Android may restart SuppA meanwhile. */
    static void setAsking(Context c, boolean on) { if (prefs(c).getBoolean(ASKING, false) != on) prefs(c).edit().putBoolean(ASKING, on).commit(); }

    static boolean asking(Context c) { return prefs(c).getBoolean(ASKING, false) && anyChild(c); }

    /** Only what's on the kids' home may open; while it asks who's watching, nothing. */
    static boolean kept(Context c) { return kidsHome(c) || asking(c); }

    private static Set<String> theirs(Context c) { return kidsHome(c) ? kids(c) : new LinkedHashSet<>(); }

    /** Whether what's watched now is TV time: with a child's profile only what the child watches. Pure. */
    static boolean timed(boolean anyChild, boolean kidsHome) { return !anyChild || kidsHome; }

    static boolean timed(Context c) { return timed(anyChild(c), kidsHome(c)); }

    static void setKidsHome(Context c, boolean on) { prefs(c).edit().putBoolean(KIDS_ON, on).commit(); } // written: it must hold after the plug is pulled

    /** One you can choose for them: it has a name of its own, and isn't the TV's settings. */
    static boolean forKids(String pkg, String name) { return !name.matches("[a-z]\\w*(\\.\\w+){2,}") && !pkg.endsWith(".settings"); }

    /**
     * The shop, or a tool of the TV's {@code maker} or its chip's: updates, calibration, notices. What plays something
     * (the player for a USB stick, a maker's own game app) isn't one. Pure.
     */
    static boolean tvsOwn(String pkg, String maker) {
        if (pkg.equals("com.android.vending")) return true;
        if (Apps.watchPlayOrListen(pkg) || pkg.matches(".*(player|photo|album|gallery|video|music|game).*")) return false;
        List<String> parts = Arrays.asList(pkg.split("\\."));
        return parts.contains("mediatek") || parts.contains("sdmc") || maker != null && parts.contains(maker.toLowerCase(java.util.Locale.ROOT));
    }

    /** Google's own home, and the side panel that is a part of it. */
    static boolean googles(String pkg) { return "com.google.android.apps.tv.launcherx".equals(pkg) || "com.google.android.tvlauncher".equals(pkg); }

    /** Buttons that lead out of the kids' home: Google's side panel, the last apps, all apps, another person's profile. */
    static boolean held(int key) {
        return key == android.view.KeyEvent.KEYCODE_SETTINGS || key == android.view.KeyEvent.KEYCODE_APP_SWITCH
                || key == android.view.KeyEvent.KEYCODE_ALL_APPS || key == 288; // KEYCODE_PROFILE_SWITCH, since Android 10
    }

    /** An app that isn't theirs. {@code opens}: it's one a person can open, not a part of the TV itself. */
    static boolean outside(String pkg, boolean kidsHome, Set<String> kids, boolean opens) {
        return kidsHome && opens && !kids.contains(pkg);
    }

    static final int LOOK = 101, BACK = 102;

    /**
     * SuppA's Home isn't in front any more. Android nearly always says what is; when it doesn't (a BRAVIA didn't for its
     * Settings, open since before SuppA was updated), {@code lastApp} is still SuppA. LOOK: at the app SuppA {@code opened}
     * itself; BACK: to the kids' home; OPEN: nothing to do. Pure.
     */
    static int missed(String lastApp, String lastCls, String own, String opened, boolean kidsHome) {
        boolean ours = own.equals(lastApp);
        if (lastApp != null && !ours || ours && LockActivity.class.getName().equals(lastCls)) return OPEN;
        if (opened != null) return LOOK;
        return kidsHome && (!ours || HomeActivity.class.getName().equals(lastCls)) ? BACK : OPEN;
    }

    /** Whole minutes of today's time that are left, a started one counts; -1: no limit. */
    static int minutesLeft(long allowedMs, long usedMs) {
        return allowedMs >= Long.MAX_VALUE - 1 ? -1 : (int) Math.max(0, (allowedMs - usedMs + 59_999) / 60_000);
    }

    /** One a person can open: it has an entry among the apps, or is the TV's settings. Not a home screen: SuppA is over that at once. */
    private static boolean opens(Context c, String pkg) {
        if (pkg.endsWith(".tv.settings") || pkg.equals("com.android.settings")) return true;
        if (system(pkg)) return false;
        android.content.pm.PackageManager pm = c.getPackageManager();
        return pm.getLeanbackLaunchIntentForPackage(pkg) != null || pm.getLaunchIntentForPackage(pkg) != null;
    }

    static Set<String> apps(Context c) { return apps(prefs(c).getString(APPS, "")); }

    static void setApps(Context c, Set<String> apps) { prefs(c).edit().putString(APPS, text(apps)).apply(); }

    static int limit(Context c) { return prefs(c).getInt(LIMIT, 0); }

    static void setLimit(Context c, int min) {
        SharedPreferences.Editor e = prefs(c).edit().putInt(LIMIT, min);
        for (String k : prefs(c).getAll().keySet()) if (k.equals(MORE) || k.startsWith(MORE + "_")) e.remove(k); // a new limit is the limit
        e.apply();
        HomeButtonService.kidChanged();
    }

    private static int today() {
        Calendar d = Calendar.getInstance();
        return d.get(Calendar.YEAR) * 10_000 + (d.get(Calendar.MONTH) + 1) * 100 + d.get(Calendar.DAY_OF_MONTH);
    }

    private static void turnDay(SharedPreferences p) {
        int t = today();
        if (!newDay(p.getInt(DAY, 0), t)) return;
        SharedPreferences.Editor e = p.edit().putInt(DAY, t);
        for (String k : p.getAll().keySet()) if (ofTheDay(k)) e.remove(k);
        e.apply();
    }

    static long used(Context c) { return used(c, watching(c)); }

    static long used(Context c, String child) {
        turnDay(prefs(c));
        return prefs(c).getLong(timeKey(USED, child), 0);
    }

    static long allowed(Context c) {
        SharedPreferences p = prefs(c);
        turnDay(p);
        return allowed(p.getInt(LIMIT, 0), p.getLong(timeKey(MORE, watching(c)), 0));
    }

    static void count(Context c, long ms) { setUsed(c, used(c) + ms); }

    static void setUsed(Context c, long ms) {
        turnDay(prefs(c));
        prefs(c).edit().putLong(timeKey(USED, watching(c)), ms).apply();
    }

    /** More time, counted from now; {@code min} 0 = the rest of today. */
    static void give(Context c, int min) { prefs(c).edit().putLong(timeKey(MORE, watching(c)), min == 0 ? Long.MAX_VALUE - 1 : used(c) + min * 60_000L).apply(); }

    static int check(Context c, String pkg, String open) {
        if (!on(c)) return OPEN;
        int v = verdict(pkg, apps(c), open, timed(c) ? allowed(c) : Long.MAX_VALUE, used(c));
        return v == OPEN && !pkg.equals(open) && kept(c) && outside(pkg, true, theirs(c), opens(c, pkg)) ? APP : v;
    }
}
