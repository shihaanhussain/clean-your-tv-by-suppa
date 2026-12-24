package tv.suppa.home;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

/**
 * Receives setup values pushed over ADB (protected by android.permission.DUMP so ordinary apps
 * on the device cannot overwrite API keys, NextDNS profile IDs, or the Live TV server URL).
 */
public class ConfigReceiver extends BroadcastReceiver {
    private static final String TAG = "SuppAConfig";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        // Before anything is read: this one has to work when saved settings are what's wrong.
        String guard = intent.getStringExtra("crash_guard");
        if (guard != null) {
            CrashGuard.fromAdb(context, guard);
            return;
        }
        String notice = intent.getStringExtra("update_notice"); // 1.6.0: test Home's update notice
        if (notice != null) {
            Updater.fromAdb(context, notice);
            return;
        }
        if ("import".equals(intent.getStringExtra("pictures"))) { // SuppA: the pictures put in its folder over adb
            final Context app = context.getApplicationContext();
            final PendingResult done = goAsync();
            U.IO.execute(() -> {
                try {
                    SharedPreferences.Editor e = U.prefs(app).edit().putString(Wallpapers.P_MODE, Wallpapers.MODE_PHOTOS);
                    if (!U.prefs(app).contains(U.P_AMBIENT_MIN)) e.putInt(U.P_AMBIENT_MIN, 3); // kind to an OLED, until you choose
                    e.apply();
                    Log.i(TAG, "pictures taken in: " + Wallpapers.importFolder(app));
                } finally {
                    if (done != null) done.finish();
                }
            });
            return;
        }
        String show = intent.getStringExtra("picture"); // SuppA: put one of the pictures up now, 1 being the first in Pictures
        if (show != null) {
            if (show.matches("\\d{1,2}")) HomeActivity.showPicture(Integer.parseInt(show));
            return;
        }
        if ("clear".equals(intent.getStringExtra("kid_pin"))) { // SuppA: the child lock's PIN was forgotten
            KidLock.clear(context);
            Log.i(TAG, "child lock off");
            return;
        }
        String watched = intent.getStringExtra("kid_used"); // SuppA: test TV time: so many minutes watched today
        if (watched != null) {
            if (watched.matches("\\d{1,4}")) KidLock.setUsed(context, Integer.parseInt(watched) * 60_000L);
            return;
        }
        SharedPreferences.Editor ed = U.prefs(context).edit();
        boolean changed = false;

        String nid = intent.getStringExtra("nextdns_id");
        if (nid != null) {
            nid = nid.trim();
            if (nid.isEmpty() || U.isValidNextDnsId(nid)) {
                ed.putString("nextdns_id", nid);
                changed = true;
            } else {
                Log.w(TAG, "Ignored invalid nextdns_id");
            }
        }
        String nkey = intent.getStringExtra("nextdns_key");
        if (nkey != null) {
            ed.putString("nextdns_key", nkey.trim());
            changed = true;
        }
        String tk = intent.getStringExtra("tmdb");
        if (tk != null) {
            ed.putString("tmdb_key", tk.trim());
            changed = true;
        }
        String nm = intent.getStringExtra("name");
        if (nm != null) {
            ed.putString(U.P_NAME, nm.trim());
            changed = true;
        }
        String lt = intent.getStringExtra("livetv");
        if (lt != null) {
            String norm = PhoneSetup.normalizeLiveTvUrl(lt);
            if (norm != null) {
                ed.putString(GuideActivity.P_SRC, norm);
                changed = true;
            } else {
                Log.w(TAG, "Ignored non-HTTPS livetv URL");
            }
        }
        String np = intent.getStringExtra("nuvio_pkg");
        if (np != null) {
            np = np.trim();
            if (np.isEmpty() || U.isValidPackageName(np)) {
                ed.putString(U.P_NUVIO_PKG, np);
                changed = true;
            }
        }
        String dk = intent.getStringExtra("dock");
        if (dk != null) {
            java.util.List<String> pkgs = new java.util.ArrayList<>();
            for (String raw : dk.split(",")) pkgs.add(raw.trim());
            Apps.saveDock(context, pkgs); // keeps valid package names, at most Apps.DOCK_MAX
        }
        if (changed) ed.apply();
    }
}
