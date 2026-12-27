package id.freegames.app;

import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Build;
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

    static JSONObject check(Context c) throws Exception {
        JSONObject release = new JSONObject(Remote.project(Config.RELEASE));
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
        return out;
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

    static void install(Context c, String url, String digest) {
        new Thread(() -> {
            PackageInstaller installer = c.getPackageManager().getPackageInstaller();
            int id = -1;
            try {
                if (!ours(url)) throw new IOException("Unexpected address");
                if (digest == null || !digest.matches("sha256:[0-9a-f]{64}"))
                    throw new IOException("Missing or invalid APK checksum");
                PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                params.setAppPackageName(c.getPackageName());
                id = installer.createSession(params);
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
                            if (percent / 5 != shown / 5) report("download", shown = percent);
                        }
                        session.fsync(out);
                    } finally { http.disconnect(); }
                    StringBuilder hex = new StringBuilder("sha256:");
                    for (byte b : sha.digest()) hex.append(String.format("%02x", b));
                    if (!digest.equals(hex.toString())) throw new IOException("Damaged download");
                    report("confirm", 0);
                    session.commit(PendingIntent.getBroadcast(c, 44, new Intent(c, Updater.class),
                        PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0)).getIntentSender());
                }
            } catch (Exception e) {
                android.util.Log.w("Gratisin", "Update failed: " + e);
                if (id >= 0) try { installer.abandonSession(id); } catch (Exception ignored) {}
                report("failed", 0);
            }
        }).start();
    }

    /** Result from Android's installer. Not exported, so only the system can reach it through our PendingIntent. */
    @Override public void onReceive(Context c, Intent i) {
        int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) c.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } else if (status != PackageInstaller.STATUS_SUCCESS) {
            android.util.Log.w("Gratisin", "Installer: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
            report(status == PackageInstaller.STATUS_FAILURE_ABORTED ? "canceled" : "failed", 0);
        }
    }
    private static void report(String state, int percent) {
        MainActivity a = screen.get();
        if (a != null) a.script("updateState('" + state + "'," + percent + ")");
    }
}
