package id.freegames.app;

import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.*;
import org.json.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.security.MessageDigest;

/** Finds new releases on GitHub and hands the APK to Android's installer, which asks the person to confirm. */
public final class Updater extends BroadcastReceiver {
    private static boolean ours(String url) {
        for (String name : Config.NAMES)
            if (url.startsWith(String.format(Config.REPO, name) + "/releases/download/")) return true;
        return false;
    }
    static WeakReference<MainActivity> screen = new WeakReference<>(null);

    static String installed(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Exception e) { return ""; }
    }

    /** True when version a is later than b. "3.2.0" and "3.2" are equal. */
    static boolean later(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int d = number(x, i) - number(y, i);
            if (d != 0) return d > 0;
        }
        return false;
    }
    private static int number(String[] parts, int i) {
        try { return i < parts.length ? Integer.parseInt(parts[i]) : 0; }
        catch (NumberFormatException e) { return 0; }
    }

    /** An APK in this project's own releases. */
    static boolean apk(String url) { return ours(url) && url.matches("[\\w:/.-]+\\.apk"); }

    private static JSONObject release() throws Exception {
        try { return new JSONObject(Remote.project(Config.RELEASE)); }
        catch (Exception e) {
            android.util.Log.w("Gratisin", "Release API unavailable: " + e);
            return new JSONObject(Remote.project(Config.UPDATE + "?t=" + System.currentTimeMillis() / 300000));
        }
    }

    static JSONObject check(Context c) throws Exception {
        JSONObject release = release();
        String tag = release.getString("tag_name");
        String version = tag.replaceFirst("^v", "").replaceFirst("^(\\d+\\.\\d+)\\.0$", "$1");
        JSONObject out = new JSONObject().put("version", version).put("newer", false);
        for (String name : Config.NAMES) {
            String repo = String.format(Config.REPO, name);
            if (release.optString("html_url").startsWith(repo + "/")) out.put("repo", repo);
        }
        JSONArray assets = release.getJSONArray("assets");
        for (int i = 0; i < assets.length(); i++) {
            JSONObject file = assets.getJSONObject(i);
            String url = file.getString("browser_download_url");
            if (ours(url) && url.endsWith(".apk") && out.has("repo")
                    && url.startsWith(out.getString("repo") + "/releases/download/" + tag + "/"))
                return out.put("url", url).put("digest", file.optString("digest")).put("newer", later(version, installed(c)));
        }
        // Published, but its APK is still being built.
        return out.put("pending", later(version, installed(c)));
    }

    /** Called by the background job. Each version is announced once. */
    static void announce(Context c) {
        SharedPreferences p = Catalog.prefs(c);
        if (!p.getBoolean("autoUpdate", true)) return;
        try {
            JSONObject u = check(c);
            String version = u.getString("version");
            if (!u.getBoolean("newer") || version.equals(p.getString("announced", ""))) return;
            boolean en = p.getBoolean("en", false);
            if (Catalog.allowed(c) && Catalog.post(c, 44, en ? "Version " + version + " is available. Open Gratisin to update." : "Versi " + version + " sudah tersedia. Buka Gratisin untuk memperbarui."))
                p.edit().putString("announced", version).apply();
        } catch (Exception ignored) {}
    }

    private static final java.util.concurrent.atomic.AtomicBoolean BUSY = new java.util.concurrent.atomic.AtomicBoolean();

    static void install(Context c, String url, String digest) {
        if (!BUSY.compareAndSet(false, true)) return;
        waiting = null;
        new Thread(() -> {
            try {
                // Mobile connections drop often, so an interrupted download starts again.
                for (int left = 2; !attempt(c, url, digest, left == 0) && left > 0; left--) SystemClock.sleep(2000);
            } finally { BUSY.set(false); }
        }).start();
    }

    /** False when the download failed and may be tried again. */
    private static boolean attempt(Context c, String url, String digest, boolean last) {
        String reason = "other";
        PackageInstaller installer = c.getPackageManager().getPackageInstaller();
        int id = -1;
        try {
            if (!apk(url)) throw new SecurityException("Unexpected address");
            reason = "checksum";
            if (digest == null || !digest.matches("sha256:[0-9a-f]{64}"))
                throw new SecurityException("Missing or invalid APK checksum");
            reason = "other";
            PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(c.getPackageName());
            id = installer.createSession(params);
            reason = "network";
            try (PackageInstaller.Session session = installer.openSession(id)) {
                HttpURLConnection http = Remote.connect(url);
                MessageDigest sha = MessageDigest.getInstance("SHA-256");
                try (InputStream in = http.getInputStream(); OutputStream out = session.openWrite("gratisin.apk", 0, -1)) {
                    long size = http.getContentLength(), done = 0;
                    byte[] buf = new byte[32768];
                    int n, shown = -1;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        sha.update(buf, 0, n);
                        done += n;
                        int percent = size > 0 ? (int) (done * 100 / size) : 0;
                        if (percent / 5 != shown / 5) report("download", shown = percent, "");
                    }
                    session.fsync(out);
                } finally { http.disconnect(); }
                StringBuilder hex = new StringBuilder("sha256:");
                for (byte b : sha.digest()) hex.append(String.format("%02x", b));
                if (!digest.equals(hex.toString())) { reason = "checksum"; throw new IOException("Damaged download"); }
                reason = "other";
                report("confirm", 100, "");
                session.commit(PendingIntent.getBroadcast(c, 44, new Intent(c, Updater.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0)).getIntentSender());
            }
        } catch (Exception e) {
            android.util.Log.w("Gratisin", "Update failed: " + e);
            if (id >= 0) try { installer.abandonSession(id); } catch (Exception ignored) {}
            if (!last && e instanceof IOException && !reason.equals("other")) return false;
            report("failed", 0, reason);
        }
        return true;
    }

    /** Android's confirmation screen, kept while Gratisin is in the background because Android would not show it then. */
    private static Intent waiting;
    static synchronized void confirm(Context c, Intent screen) {
        if (screen != null) waiting = screen;
        if (waiting == null || !MainActivity.front) return;
        Intent i = waiting;
        waiting = null;
        c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Result from Android's installer. Not exported, so only the system can reach it through our PendingIntent. */
    @Override public void onReceive(Context c, Intent i) {
        int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) confirm(c, confirm);
        } else if (status != PackageInstaller.STATUS_SUCCESS) {
            android.util.Log.w("Gratisin", "Installer: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
            report(status == PackageInstaller.STATUS_FAILURE_ABORTED ? "canceled" : "failed", 0,
                status == PackageInstaller.STATUS_FAILURE_STORAGE ? "storage"
                : status == PackageInstaller.STATUS_FAILURE_CONFLICT || status == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ? "signature"
                : status == PackageInstaller.STATUS_FAILURE_BLOCKED ? "blocked" : "other");
        }
    }
    private static void report(String state, int percent, String reason) {
        MainActivity a = screen.get();
        if (a != null) a.script("updateState('" + state + "'," + percent + ",'" + reason + "')");
    }
}
