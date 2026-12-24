package tv.suppa.home;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityEvent;

/**
 * The remote's buttons, as far as SuppA needs them. Android TV sends the Home key to the system's own
 * home screen; an accessibility service that filters key events is the one supported way to get it first.
 * It started from Veil's HomeButtonService (github.com/trbrnt/Veil, Copyright trbrnt, GPL-3.0), by way of
 * Horizon Home Kit.
 * This service asks for key events and for "a different window is now in front", nothing more: it can't read
 * what's on the screen (canRetrieveWindowContent is off in res/xml/home_button_service.xml).
 *
 * Home button: opens SuppA. Two quick presses open recent apps and holding it opens All apps, as on the
 * stock home screen (Android only does that itself when it gets the key, and here it never does). If the
 * stock home screen still comes up some other way (a system dialog), SuppA is put back in front. An update
 * of SuppA itself is caught when this service starts again (see onServiceConnected).
 *
 * "Ask who's watching on wake": when the screen turns on, or the TV is switched back on while this box stayed
 * awake (its HDMI comes back), Home comes to the front with the profile picker, unless a different app came up
 * with the wake (a cast from a phone). See Profiles.Wake.
 *
 * Netflix button: NVIDIA's system handles it before any app sees it. It starts Netflix, or, when Netflix
 * is switched off (Settings > Device & remote > Remote buttons > Disable Netflix button), opens
 * Netflix's Play Store page. In that second case this sends you straight back to the app you were in.
 */
public class HomeButtonService extends AccessibilityService {
    private static final String TAG = "SuppAKey";
    private static final String PLAY_STORE = "com.android.vending";
    /** Stock home screens to replace: package, and how the class name of its main screen ends. */
    private static final String[][] STOCK_HOME_SCREENS = {
            {"com.google.android.tvlauncher", "MainActivity"},        // Android TV
            {"com.google.android.apps.tv.launcherx", "HomeActivity"}, // Google TV
    };

    /** A second Home press starting this soon after the first one ended opens recent apps. */
    private static final long DOUBLE_PRESS_MS = 280;

    private long netflixKeyAt;          // when the Netflix button was last pressed (uptime ms)
    private int bounces;                // how often we've sent you back since that press
    private String netflixJob;          // the Netflix button's job at that press (null: none), 1.7.0
    private boolean netflixJobDone;     // and whether it has run over Netflix since
    private String lastApp, appAtPress; // the app in front now / when the Netflix button was pressed
    private String lastCls, clsAtPress; // and its screen (SuppA's Settings comes back as Settings)

    private final Handler main = new Handler(Looper.getMainLooper());
    private String appAtSleep;          // the app in front when the screen (or the TV) went off
    private long tvOffAt, lastAskAt;    // elapsedRealtime: HDMI went away / we last asked who's watching
    private boolean screenRxOn, hdmiRxOn;
    /** Context.RECEIVER_NOT_EXPORTED (API 33); SuppA compiles against an older SDK. */
    private static final int RECEIVER_NOT_EXPORTED_FLAG = 0x4;
    /** Android's (hidden) HDMI hotplug broadcast, sticky, extra "state": the TV on the other end on or off. */
    private static final String ACTION_HDMI_PLUGGED = "android.intent.action.HDMI_PLUGGED";
    private final BroadcastReceiver screenRx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) {
                main.removeCallbacks(wakeAsk);
                appAtSleep = lastApp;
                kidOpen = null; // child lock: on again, it asks again
                if (volumeHold != null) volumeHold.stop(); // no volume steps in the dark (1.9.0)
            } else if (Intent.ACTION_SCREEN_ON.equals(a)) {
                main.removeCallbacks(wakeAsk);
                if (askOnWake()) main.postDelayed(wakeAsk, Profiles.Wake.WAKE_SETTLE_MS);
                kidSeen(lastApp, lastCls); // the app you left it in is in front again, without an event
            } else if (Intent.ACTION_DREAMING_STARTED.equals(a) || Intent.ACTION_DREAMING_STOPPED.equals(a)) {
                dreaming = Intent.ACTION_DREAMING_STARTED.equals(a);
            } else if (ACTION_HDMI_PLUGGED.equals(a) && !isInitialStickyBroadcast()) {
                long now = SystemClock.elapsedRealtime();
                if (!i.getBooleanExtra("state", true)) {
                    // The TV went off (or to another input). If this box stays awake, it's back when HDMI is.
                    if (screenOn()) appAtSleep = lastApp;
                    tvOffAt = now;
                    main.removeCallbacks(wakeAsk);
                } else {
                    boolean wake = screenOn() && askOnWake() && Profiles.Wake.tvOnCountsAsWake(tvOffAt, now, lastAskAt);
                    tvOffAt = 0;
                    if (wake) {
                        android.util.Log.i(TAG, "TV back on while awake");
                        main.removeCallbacks(wakeAsk);
                        main.postDelayed(wakeAsk, Profiles.Wake.WAKE_SETTLE_MS);
                    }
                }
            }
        }
    };
    /** Shortly after the screen comes on: Home + "Who's watching?", unless something new came up meanwhile. */
    private final Runnable wakeAsk = () -> {
        if (!askOnWake()) return;
        if (!Profiles.Wake.takeOverOnWake(appAtSleep, lastApp, getPackageName())) {
            android.util.Log.i(TAG, "woke into another app: who's watching waits for Home");
            return;
        }
        android.util.Log.i(TAG, "woke: who's watching");
        lastAskAt = SystemClock.elapsedRealtime();
        openSuppA(false, true);
    };
    private boolean homeWaitingSecond;  // waiting briefly after a single Home press for a second press
    private boolean homeIsSecond;       // the Home press going on is the second of two quick presses
    private boolean homeHeld;           // ... and has been held long enough to open All apps
    private final Runnable pendingHome = () -> {
        homeWaitingSecond = false;
        openSuppA(false);
    };
    private final Runnable onHomeHeld = () -> {
        homeHeld = true;
        homeWaitingSecond = false;
        main.removeCallbacks(pendingHome);
        openSuppA(!KidLock.kept(HomeButtonService.this)); // no list of all apps for the kids
    };

    /** Where Home notes whether it is on screen (its own small file, so Home's settings listener never sees it). */
    private static final String STATE = "home_state", K_IN_FRONT = "home_in_front";
    /** How soon after an update this service must be back for it to count as "the update just stopped Home". */
    static final long REOPEN_WINDOW_MS = 30_000;

    /** Called by Home from onResume (true) and onPause (false). An update stops SuppA without an onPause. */
    static void noteHomeInFront(Context c, boolean inFront) {
        if (inFront) homeSeen = true;
        c.getSharedPreferences(STATE, Context.MODE_PRIVATE).edit().putBoolean(K_IN_FRONT, inFront).apply();
    }

    /** When Settings handed an update to Android's installer (1-click update), so Home comes back after it. */
    private static final String K_SELF_UPDATE_AT = "self_update_at";
    /** How long after "Install now" the update may land and still count as that one (time to confirm Android's dialog). */
    static final long SELF_UPDATE_WINDOW_MS = 15 * 60_000L;

    static void noteSelfUpdate(Context c) {
        c.getSharedPreferences(STATE, Context.MODE_PRIVATE).edit().putLong(K_SELF_UPDATE_AT, System.currentTimeMillis()).apply();
    }

    /** Home was on screen when SuppA was updated, and that update was just now. */
    static boolean reopenAfterUpdate(boolean homeWasInFront, long updatedAtMs, long nowMs) {
        return reopenAfterUpdate(homeWasInFront, 0L, updatedAtMs, nowMs);
    }

    /**
     * The update was just now, and either Home was on screen or the update is the one SuppA's own
     * "Install now" started (from Settings, so Home wasn't on screen, but that's where you want to land).
     */
    static boolean reopenAfterUpdate(boolean homeWasInFront, long selfUpdateAtMs, long updatedAtMs, long nowMs) {
        long since = nowMs - updatedAtMs;
        if (since < 0 || since >= REOPEN_WINDOW_MS) return false;
        if (homeWasInFront) return true;
        long asked = updatedAtMs - selfUpdateAtMs;
        return selfUpdateAtMs > 0 && asked >= 0 && asked < SELF_UPDATE_WINDOW_MS;
    }

    /** The start of the TV SuppA was last opened for ({@link CrashGuard#bootId}). */
    private static final String K_OPENED_BOOT = "opened_boot";

    /**
     * The TV itself just started (2.0.0): Android puts Google's home in front before this service listens, so nothing
     * tells it. After an update in the night, with the screen off, Google's home then stayed there until the TV was
     * switched on (seen on the Epson, 24 Dec). Done in onCreate: a TV that has just started connects the service five
     * seconds after making it, and draws Google's home in between. Once per start: Android may start it again.
     */
    static boolean openAfterStart(long elapsed, long boot, long openedBoot) {
        return Opening.bootStart(elapsed) && boot != CrashGuard.UNKNOWN_BOOT && boot != openedBoot;
    }

    private boolean openedAtStart;
    /** Home has been on screen since this process started. */
    private static boolean homeSeen;

    /** This service while Android runs it; null while it's switched off. */
    private static volatile HomeButtonService live;

    /** The running service, for a window of its own ({@link Notice}); null while it is off. */
    static Context service() { return live; }

    /** Whether {@link #turnOff} can work here: Android 9 and later let the service do it. */
    static boolean canTurnOff() { return live != null && Build.VERSION.SDK_INT >= 28; }

    /** Puts the device to sleep (Android calls it locking the screen), and the TV with it. Only when you asked for it. */
    static boolean turnOff() {
        HomeButtonService s = live;
        return s != null && Build.VERSION.SDK_INT >= 28 && s.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }

    /**
     * Whether {@link #recents} has something to open: Android TV's own recent apps screen, as on a Shield (seen there,
     * 3 Dec). Google's Android TV 14 image has none, and then nothing happens (seen in the emulator, 16 Dec).
     */
    static boolean hasRecents(Context c) {
        if (live == null) return false;
        try {
            c.getPackageManager().getActivityInfo(new ComponentName("com.android.systemui", "com.android.systemui.recents.tv.RecentsTvActivity"), 0);
            return true;
        } catch (PackageManager.NameNotFoundException none) {
            return false;
        }
    }

    /** Recent apps, as two quick presses of Home open them. */
    static boolean recents() {
        HomeButtonService s = live;
        return s != null && s.performGlobalAction(GLOBAL_ACTION_RECENTS);
    }

    @Override public void onCreate() {
        super.onCreate();
        try {
            android.content.SharedPreferences st = getSharedPreferences(STATE, MODE_PRIVATE);
            long boot = CrashGuard.bootId(this);
            if (openAfterStart(SystemClock.elapsedRealtime(), boot, st.getLong(K_OPENED_BOOT, CrashGuard.UNKNOWN_BOOT))) {
                st.edit().putLong(K_OPENED_BOOT, boot).apply();
                android.util.Log.i(TAG, "the TV started: SuppA over its own home");
                openedAtStart = true;
                openSuppA();
            }
        } catch (Throwable ignored) {
            // the stock home stays until the next Home press
        }
    }

    @Override protected void onServiceConnected() {
        android.util.Log.i(TAG, "connected");
        live = this;
        if (Screens.shown() == 0) homeLeft(); // back with an app in front: that one was never announced (2.1.0)
        loadRemap();
        try {
            U.prefs(this).registerOnSharedPreferenceChangeListener(remapChanged);
        } catch (Throwable ignored) {}
        if (!screenRxOn) {
            try {
                IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
                f.addAction(Intent.ACTION_SCREEN_OFF);
                f.addAction(Intent.ACTION_DREAMING_STARTED);
                f.addAction(Intent.ACTION_DREAMING_STOPPED);
                registerReceiver(screenRx, f);
                screenRxOn = true;
            } catch (Throwable ignored) {}
        }
        if (!hdmiRxOn) {
            // On its own: HDMI_PLUGGED is a hidden action. Where a ROM doesn't list it as a system-only broadcast,
            // Android 14+ refuses an unflagged registration, and that must not cost the screen on/off one above.
            // Not exported: only Android itself (and SuppA) can send it to us.
            try {
                IntentFilter f = new IntentFilter(ACTION_HDMI_PLUGGED);
                if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenRx, f, RECEIVER_NOT_EXPORTED_FLAG);
                else registerReceiver(screenRx, f);
                hdmiRxOn = true;
            } catch (Throwable t) {
                android.util.Log.w(TAG, "no HDMI events: " + t.getClass().getSimpleName());
            }
        }
        // An update stops SuppA, and Android puts its own home screen in front about a second before this
        // service is running again, so the "stock home came up" event below is missed and the TV stays there.
        // If Home was on screen when the update came, or SuppA's own "Install now" started it, put Home back.
        try {
            android.content.SharedPreferences st = getSharedPreferences(STATE, MODE_PRIVATE);
            boolean wasInFront = st.getBoolean(K_IN_FRONT, false);
            long selfUpdateAt = st.getLong(K_SELF_UPDATE_AT, 0L);
            if (selfUpdateAt != 0L) st.edit().remove(K_SELF_UPDATE_AT).apply(); // counts for one update only
            long updatedAt = getPackageManager().getPackageInfo(getPackageName(), 0).lastUpdateTime;
            if (reopenAfterUpdate(wasInFront, selfUpdateAt, updatedAt, System.currentTimeMillis())) {
                android.util.Log.i(TAG, wasInFront ? "updated while Home was on screen: back to Home"
                        : "updated from SuppA's Install now: back to Home");
                openSuppA();
            }
            if (openedAtStart && !homeSeen) openSuppA(); // Google's home came after it all the same
        } catch (Throwable ignored) {
            // Never take the service down over this; the next Home press still brings SuppA.
        }
        kidWatch();
        PhoneRemote.sync(this);
        watchKeys();
        Sleep.arm(this); // after a restart of a TV where SuppA isn't the home app
    }

    @Override public void onDestroy() {
        if (live == this) live = null;
        PhoneRemote.stop();
        try {
            U.prefs(this).unregisterOnSharedPreferenceChangeListener(remapChanged);
        } catch (Throwable ignored) {}
        Remap.current = java.util.Collections.emptyMap();
        main.removeCallbacks(onHomeHeld);
        main.removeCallbacks(pendingHome);
        main.removeCallbacks(wakeAsk);
        main.removeCallbacks(kidTick);
        if (volumeHold != null) volumeHold.stop();
        if (screenRxOn || hdmiRxOn) {
            // One receiver for both registrations: unregistering it removes both.
            screenRxOn = false;
            hdmiRxOn = false;
            try { unregisterReceiver(screenRx); } catch (Throwable ignored) {}
        }
        super.onDestroy();
    }

    /**
     * SuppA: Android hands this service the remote's keys only while a button has a job or Settings asks for one. On a
     * BRAVIA, a service that sees the keys makes a held Volume move one step per press. Home comes through the TV's own
     * home screen instead (onAccessibilityEvent).
     */
    static void watchKeys() {
        HomeButtonService s = live;
        if (s == null) return;
        try {
            android.accessibilityservice.AccessibilityServiceInfo i = s.getServiceInfo();
            if (i == null) return;
            int bit = android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            int want = needsKeys(ask != null, Remap.current.size(), U.isShield()) ? i.flags | bit : i.flags & ~bit;
            want = PhoneRemote.on(s) ? want | PhoneRemote.FLAG_TYPE : want & ~PhoneRemote.FLAG_TYPE; // the phone's keyboard
            if (want == i.flags) return;
            i.flags = want;
            s.setServiceInfo(i);
        } catch (Throwable t) {
            android.util.Log.w(TAG, "keys: " + t);
        }
    }

    static boolean needsKeys(boolean asking, int jobs, boolean shield) { return asking || jobs > 0 || shield; }

    @Override public boolean onKeyEvent(KeyEvent e) {
        watchVolume(e); // never takes the key: every event below still goes where it went before
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_HOME:
                onHomeKey(e);
                return true; // the system never sees Home, so its own home screen can't start
            case KeyEvent.KEYCODE_BUTTON_12: // the Netflix button on the SHIELD remote; elsewhere a button like any other
                if (!U.isShield()) return otherKey(e);
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                    // NVIDIA's system may act on it whatever we do: what it opens in the next 4 s answers this press
                    // (onAccessibilityEvent). Settings asking which button: Netflix coming up is undone, back to it.
                    netflixKeyAt = SystemClock.uptimeMillis();
                    bounces = 0;
                    appAtPress = lastApp;
                    clsAtPress = lastCls;
                    netflixJob = Remap.netflixJobAtPress(ask != null, screenOn(), Remap.current.get(KeyEvent.KEYCODE_BUTTON_12));
                    netflixJobDone = false;
                }
                // Like any button (1.7.0): a job fires, Settings' question gets its answer, no job passes untouched
                return otherKey(e);
            default:
                return otherKey(e);
        }
    }

    // ------------------------------------------------------------------ held volume (1.9.0, GitHub #19 and #5)

    private VolumeHold volumeHold;

    /** Holding Volume where Android loses the repeats of keys this service sees: see {@link VolumeHold}. */
    private void watchVolume(KeyEvent e) {
        try {
            if (volumeHold == null) volumeHold = makeVolumeHold();
            // the screen asked only when a hold starts or steps, not at every button press
            volumeHold.key(e.getKeyCode(), e.getAction() == KeyEvent.ACTION_DOWN, e.getRepeatCount(), this::screenOn);
        } catch (Throwable t) { // never at the cost of the key itself
            try {
                if (volumeHold != null) volumeHold.stop();
            } catch (Throwable ignored) {}
            volumeHold = null;
        }
    }

    private VolumeHold makeVolumeHold() {
        final android.media.AudioManager am = (android.media.AudioManager) getSystemService(AUDIO_SERVICE);
        final int music = android.media.AudioManager.STREAM_MUSIC;
        VolumeHold.Audio audio = new VolumeHold.Audio() {
            @Override public int volume() { return am.getStreamVolume(music); }
            @Override public int max() { return am.getStreamMaxVolume(music); }
            @Override public boolean fixed() { return am.isVolumeFixed(); }
            @Override public void step(int dir) {
                am.adjustStreamVolume(music, dir > 0 ? android.media.AudioManager.ADJUST_RAISE
                        : android.media.AudioManager.ADJUST_LOWER, android.media.AudioManager.FLAG_SHOW_UI);
            }
            @Override public void steppingHere() { // once per service start: this TV loses the repeats
                android.util.Log.i(TAG, "held volume: no repeats reach Android here, stepping it");
            }
        };
        VolumeHold.Clock clock = new VolumeHold.Clock() {
            @Override public long now() { return SystemClock.uptimeMillis(); }
            @Override public void after(Runnable r, long ms) { main.postDelayed(r, ms); }
            @Override public void cancel(Runnable r) { main.removeCallbacks(r); }
        };
        return new VolumeHold(audio, clock, ViewConfiguration.getKeyRepeatTimeout(), ViewConfiguration.getKeyRepeatDelay());
    }

    // ------------------------------------------------------------------ remote buttons with a job (1.7.0)

    /** Settings asking which button to give a job: the next press is the answer, and no app sees that press. */
    interface KeyAsk { void pressed(int keyCode); }

    static volatile KeyAsk ask;
    /** What each key event gets: a press taken for {@link #ask}, a job, or nothing (see {@link Remap.Gate}). */
    private final Remap.Gate gate = new Remap.Gate();
    /**
     * Settings changes the list; a restore replaces every setting, also when the backup has no list at all. Then
     * Android names no key (a cleared file, from Android 11) or none of ours (before), but a restore always moves
     * the profile counter on, as does a profile switch.
     */
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener remapChanged = (p, key) -> {
        if (key == null || Remap.P_MAP.equals(key) || U.P_PROFILE_REV.equals(key)) loadRemap();
    };

    private void loadRemap() {
        try {
            Remap.current = Remap.parse(U.prefs(this).getString(Remap.P_MAP, ""), U.isShield());
        } catch (Throwable t) {
            Remap.current = java.util.Collections.emptyMap();
        }
        watchKeys(); // a button got its first job, or gave back its last
    }

    /**
     * Any button but Home and the Netflix button. One without a job passes untouched (that's every button, until
     * you give one a job in Settings); see {@link Remap#decide}.
     */
    private boolean otherKey(KeyEvent e) {
        if (KidLock.held(e.getKeyCode()) && KidLock.kept(this)) return true; // 2.1.0
        final int code = e.getKeyCode();
        final boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        final KeyAsk a = ask;
        final java.util.Map<Integer, String> map = Remap.current;
        int verdict = gate.key(map, code, down, e.getRepeatCount(), a != null, this::screenOn);
        if (verdict == Remap.ANSWER) {
            ask = null;
            try {
                a.pressed(code);
            } catch (Throwable ignored) {}
        } else if (verdict == Remap.FIRE) {
            doJob(code, map.get(code));
        }
        return verdict != Remap.PASS;
    }

    private void doJob(int code, String job) {
        try {
            String pkg = Remap.appOf(job);
            if (pkg != null) {
                if (!Apps.launchPackage(this, pkg)) {
                    // uninstalled, or turned off: say so, or the button just seems broken
                    Notice.show(this, Tr.s(R.string.remote_app_cant_open,
                            Remap.buttonName(code, KeyEvent.keyCodeToString(code), U.isShield())));
                }
            } else if (Remap.ALL_APPS.equals(job)) {
                openSuppA(true);
            } else if (Remap.HOME.equals(job)) {
                openSuppA();
            } else if (Remap.GUIDE.equals(job)) {
                // "Live TV" opens what Live TV on Home opens (1.7.0): the app chosen for it, else SuppA's guide
                String app = Apps.liveTvApp(this);
                if (app == null || !Apps.launchPackage(this, app)) Apps.start(this, new Intent(this, GuideActivity.class));
            } else if (Remap.SETTINGS.equals(job)) {
                // the open one if there is one: pressed again, it never piles up a second Settings
                Apps.start(this, new Intent(this, SettingsActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP));
            } // Remap.NOTHING: the press is swallowed, that's all
        } catch (Throwable ignored) {
            // never take the service down over a button
        }
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (e.getPackageName() == null || e.getClassName() == null) return;
        String pkg = e.getPackageName().toString(), cls = e.getClassName().toString();

        if (netflixKeyAt != 0) {
            int after = Remap.afterNetflixButton(pkg, SystemClock.uptimeMillis() - netflixKeyAt, netflixJob, netflixJobDone,
                    bounces, quietNetflix());
            if (after == Remap.AFTER_JOB) { // Netflix came up anyway: the button's job, over it, once
                netflixJobDone = true;
                if (Remap.NOTHING.equals(netflixJob)) bounceBack(appAtPress, clsAtPress);
                else doJob(KeyEvent.KEYCODE_BUTTON_12, netflixJob);
                return;
            }
            if (after == Remap.AFTER_BACK) {
                bounces++;
                bounceBack(appAtPress, clsAtPress);
                return;
            }
        }
        if (isActivity(pkg, cls)) {
            lastApp = pkg;
            lastCls = cls;
            kidSeen(pkg, cls);
        }
        if (isStockHomeScreen(pkg, cls)) openSuppA();
    }

    @Override public void onInterrupt() {}

    // ------------------------------------------------------------------ the phone as remote (2.0.0)

    /** Settings turned the phone remote on or off, or gave it another address. */
    static void phoneChanged() {
        HomeButtonService s = live;
        if (s == null) return;
        PhoneRemote.sync(s);
        watchKeys();
    }

    /** The phone's Home button. */
    static boolean home() {
        HomeButtonService s = live;
        return s != null && s.main.post(s::openSuppA);
    }

    // ------------------------------------------------------------------ child lock and TV time (2.0.0)

    private static final long KID_TICK_MS = 30_000;
    private String kidOpen;   // the app the PIN was given for, while it stays in front
    private boolean dreaming; // the screensaver is on: nobody is watching
    private long kidAt;       // elapsedRealtime of the last count
    private final Runnable kidTick = this::kidCount;

    static void kidOpened(String pkg) {
        HomeButtonService s = live;
        if (s != null) s.kidOpen = pkg;
    }

    /** Settings changed the PIN or the limit. */
    static void kidChanged() {
        HomeButtonService s = live;
        if (s != null) s.main.post(s::kidWatch);
    }

    /** An app came to the front: the PIN over it when it's locked or the day's time is up. */
    private void kidSeen(String pkg, String cls) {
        try {
            if (pkg == null || !KidLock.on(this)) return;
            if (pkg.equals(getPackageName())) {
                if (!LockActivity.class.getName().equals(cls)) kidOpen = null;
                return;
            }
            if (KidLock.googles(pkg) && KidLock.kept(this)) { // its side panel, or its home (2.1.0)
                openSuppA();
                return;
            }
            int v = KidLock.check(this, pkg, kidOpen);
            if (v != KidLock.OPEN) LockActivity.show(this, v, pkg);
            else if (!KidLock.system(pkg) && !pkg.equals(kidOpen)) kidOpen = null; // you went on to another app
        } catch (Throwable t) { // never take the remote's buttons down with it
            android.util.Log.w(TAG, "child lock: " + t);
        }
    }

    private static final long KID_MISSED_MS = 1200; // by then Android has said what is in front
    private String opened; // the app SuppA opened just now
    private final Runnable kidMissed = this::kidMissed;

    /** SuppA opens this app: the child lock looks at it even when Android doesn't say it came up (2.1.0). */
    static void opening(String pkg) {
        HomeButtonService s = live;
        if (s == null || pkg == null || !KidLock.on(s)) return;
        s.opened = pkg;
        homeLeft();
    }

    static void opening(Context c, Intent i) {
        ComponentName to = live == null ? null : i.resolveActivity(c.getPackageManager());
        if (to != null) opening(to.getPackageName());
    }

    /** Home isn't on screen any more. */
    static void homeLeft() {
        HomeButtonService s = live;
        if (s == null || !KidLock.on(s)) return;
        s.main.removeCallbacks(s.kidMissed);
        s.main.postDelayed(s.kidMissed, KID_MISSED_MS);
    }

    static void homeBack() {
        HomeButtonService s = live;
        if (s == null) return;
        s.main.removeCallbacks(s.kidMissed);
        s.opened = null;
    }

    private void kidMissed() {
        String opened = this.opened;
        this.opened = null;
        if (!screenOn() || dreaming) return;
        int what = KidLock.missed(lastApp, lastCls, getPackageName(), opened, KidLock.kept(this));
        if (what == KidLock.OPEN) return;
        android.util.Log.i(TAG, "child lock: nobody said what came up" + (opened == null ? "" : ", it's " + opened));
        if (what == KidLock.BACK) {
            openSuppA();
            return;
        }
        lastApp = opened;
        lastCls = null;
        kidSeen(opened, null);
    }

    private void kidWatch() {
        main.removeCallbacks(kidTick);
        kidAt = SystemClock.elapsedRealtime();
        if (KidLock.on(this) && KidLock.limit(this) > 0) main.postDelayed(kidTick, KID_TICK_MS);
    }

    private void kidCount() {
        try {
            long passed = Math.min(SystemClock.elapsedRealtime() - kidAt, 2 * KID_TICK_MS); // asleep in between: not watched
            if (screenOn() && !dreaming && KidLock.timed(this) && KidLock.counts(lastApp, getPackageName())) {
                long before = KidLock.used(this), all = KidLock.allowed(this);
                KidLock.count(this, passed);
                if (KidLock.warn(before, before + passed, all)) {
                    Notice.show(this, Tr.s(R.string.kl_left));
                }
                if (before + passed >= all) kidSeen(lastApp, lastCls);
            }
        } catch (Throwable t) {
            android.util.Log.w(TAG, "tv time: " + t);
        }
        kidWatch();
    }

    /**
     * One press: SuppA. Two quick presses: recent apps (without flashing SuppA first). Hold: All apps.
     */
    private void onHomeKey(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            if (e.getRepeatCount() != 0) return;
            main.removeCallbacks(pendingHome);
            main.removeCallbacks(onHomeHeld);
            homeHeld = false;
            if (homeWaitingSecond) {
                homeWaitingSecond = false;
                homeIsSecond = true;
            } else {
                homeIsSecond = false;
                main.postDelayed(onHomeHeld, ViewConfiguration.getLongPressTimeout());
            }
            return;
        }
        if (e.getAction() != KeyEvent.ACTION_UP) return;
        main.removeCallbacks(onHomeHeld);
        if (e.isCanceled() || homeHeld) {
            homeWaitingSecond = false;
            homeIsSecond = false;
        } else if (homeIsSecond) {
            homeIsSecond = false;
            homeWaitingSecond = false; // a third quick press starts over
            if (KidLock.kept(this) || !performGlobalAction(GLOBAL_ACTION_RECENTS)) openSuppA(false);
        } else {
            homeWaitingSecond = true;
            main.postDelayed(pendingHome, DOUBLE_PRESS_MS);
        }
    }

    private boolean screenOn() {
        try {
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
            return pm == null || pm.isInteractive();
        } catch (Throwable t) {
            return true;
        }
    }

    private boolean askOnWake() {
        try {
            return U.prefs(this).getBoolean(U.P_PROFILE_WAKE, false) && Profiles.isMultiProfile(this);
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean quietNetflix() {
        return U.prefs(this).getBoolean(U.P_QUIET_NETFLIX, true);
    }

    /** Only the stock home screen itself, not its other screens such as its app list. */
    private static boolean isStockHomeScreen(String pkg, String cls) {
        for (String[] home : STOCK_HOME_SCREENS) {
            if (pkg.equals(home[0]) && cls.endsWith(home[1])) return true;
        }
        return false;
    }

    private boolean isActivity(String pkg, String cls) {
        try {
            getPackageManager().getActivityInfo(new ComponentName(pkg, cls), 0);
            return true;
        } catch (Throwable notAnActivity) { // dialogs, keyboards and other windows
            return false;
        }
    }

    /** Brings back the app that was in front, as it was (like picking it on a launcher). */
    private void bounceBack(String pkg, String cls) {
        android.util.Log.i(TAG, "netflix button: back to " + pkg);
        if (pkg != null && pkg.equals(getPackageName()) && SettingsActivity.class.getName().equals(cls)) {
            try { // SuppA's own Settings, as it was (Press the button waits there for an answer)
                startActivity(new Intent(this, SettingsActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
                return;
            } catch (Throwable t) {
                // Home, below
            }
        }
        if (pkg == null || pkg.equals(PLAY_STORE) || pkg.equals(Remap.NETFLIX_APP) || pkg.equals(getPackageName())) { openSuppA(); return; }
        try {
            PackageManager pm = getPackageManager();
            Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
            if (i == null) i = pm.getLaunchIntentForPackage(pkg);
            if (i == null) { performGlobalAction(GLOBAL_ACTION_BACK); return; }
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        } catch (Throwable t) {
            openSuppA();
        }
    }

    private void openSuppA() {
        openSuppA(false);
    }

    private void openSuppA(boolean allApps) {
        openSuppA(allApps, false);
    }

    /** Brings Home to the front; with allApps, opens All apps on top of it; with wakePicker, asks who's watching. */
    private void openSuppA(boolean allApps, boolean wakePicker) {
        try {
            // The HOME intent with our package, not an explicit class: only then does Android reuse the real
            // home-screen task. An explicit start opens a second, ordinary copy of Home next to it.
            Intent i = HomeActivity.homeIntent(this).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            if (allApps) i.putExtra(HomeActivity.EXTRA_ALL_APPS, true);
            if (wakePicker) i.putExtra(HomeActivity.EXTRA_WAKE_PICKER, true);
            startActivity(i);
        } catch (Throwable ignored) {
            // If this fails the stock home screen simply stays; never take the service down with it.
        }
    }
}
