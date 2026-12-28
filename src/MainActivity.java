package id.nggr.gratisin;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.webkit.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    /** Saved settings belong to this address, so it keeps the old project name. */
    private static final String HOME = "https://freegames.invalid/";
    private static final String NOTIFY = "android.permission.POST_NOTIFICATIONS";
    /** Path in the page, then type and asset name. */
    private static final Map<String, String[]> FILES = new HashMap<>();
    static {
        FILES.put("", new String[]{"text/html", "index.html"});
        FILES.put("app.js", new String[]{"text/javascript", "app.js"});
        FILES.put("text.js", new String[]{"text/javascript", "text.js"});
        FILES.put("icons.js", new String[]{"text/javascript", "icons.js"});
        for (String f : new String[]{"Ubuntu.ttf", "Inter.ttf", "Atkinson.ttf", "Jakarta.ttf", "Cousine.ttf"}) FILES.put(f, new String[]{"font/ttf", f});
        for (String f : new String[]{"UFL.txt", "Inter-OFL.txt", "Atkinson-OFL.txt", "Jakarta-OFL.txt", "Cousine-OFL.txt"}) FILES.put(f, new String[]{"text/plain", f});
    }
    /** True while this screen is visible. */
    static volatile boolean front;
    private WebView web;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        int bg = Catalog.prefs(this).getInt("bg", 0xff17191c);
        Theme.bars(this, bg);
        web = new WebView(this);
        web.setBackgroundColor(bg);
        WebSettings prefs = web.getSettings();
        prefs.setJavaScriptEnabled(true);
        prefs.setDomStorageEnabled(true);
        prefs.setAllowFileAccess(false);
        prefs.setAllowContentAccess(false);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                Uri uri = req.getUrl();
                String url = uri.toString();
                try {
                    if (url.startsWith(HOME)) return local(uri);
                    String host = uri.getHost();
                    if (url.startsWith("https://www.gamerpower.com/offers/") ||
                        url.startsWith("https://cdn1.epicgames.com/") ||
                        url.startsWith("https://lh3.googleusercontent.com/") ||
                        ("https".equals(uri.getScheme()) && host != null && host.endsWith(".mzstatic.com"))) return null;
                } catch (Exception ignored) {}
                return new WebResourceResponse("text/plain", "UTF-8", null);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                Links.open(MainActivity.this, url);
                return true;
            }
        });
        setContentView(web);
        Updater.screen = new java.lang.ref.WeakReference<>(this);
        Catalog.schedule(this);
        web.loadUrl(HOME);
    }

    /** Runs on a WebView worker thread, so network calls are fine here. */
    private WebResourceResponse local(Uri uri) throws Exception {
        String path = uri.getPath() == null ? "" : uri.getPath().substring(1);
        String[] file = FILES.get(path);
        if (file != null) return new WebResourceResponse(file[0], file[0].startsWith("font") ? null : "UTF-8", getAssets().open(file[1]));
        String body;
        if (path.equals("feed")) body = Catalog.load(getApplicationContext(), false);
        else if (path.equals("translate")) body = Remote.translate(getApplicationContext(), uri.getQueryParameter("q"), "en".equals(uri.getQueryParameter("from")) ? "en" : "Autodetect");
        else if (path.equals("update")) body = Updater.check(getApplicationContext()).toString();
        else if (path.equals("report")) body = Remote.report(uri.getQueryParameter("q"));
        else throw new FileNotFoundException(path);
        return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(body.getBytes("UTF-8")));
    }

    public class Bridge {
        @JavascriptInterface public String version() { return Updater.installed(MainActivity.this); }
        @JavascriptInterface public void autoUpdate(boolean on) { Catalog.prefs(MainActivity.this).edit().putBoolean("autoUpdate", on).apply(); }
        /** False when Android first needs permission to install apps from Gratisin; its settings page then opens. */
        @JavascriptInterface public boolean install(String url, String digest) {
            if (!canInstall()) {
                runOnUiThread(() -> Links.start(MainActivity.this, new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))));
                return false;
            }
            Updater.install(getApplicationContext(), url, digest);
            return true;
        }
        @JavascriptInterface public boolean canInstall() {
            return Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls();
        }
        /** The APK or release page in the phone's own browser, for when installing from the app does not work. */
        @JavascriptInterface public void download(String url) {
            if (Updater.apk(url) || url.equals(String.format(Config.REPO, Config.NAMES[0]) + "/releases/latest"))
                runOnUiThread(() -> Links.browser(MainActivity.this, Uri.parse(url)));
        }
        @JavascriptInterface public String device() {
            return "Android " + Build.VERSION.RELEASE + " · " + Build.MANUFACTURER + " " + Build.MODEL;
        }
        @JavascriptInterface public boolean night() {
            return (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        }
        @JavascriptInterface public void colors(String bg, String accent) {
            int back = Color.parseColor(bg);
            Catalog.prefs(MainActivity.this).edit().putInt("bg", back).putInt("accent", Color.parseColor(accent)).apply();
            runOnUiThread(() -> { Theme.bars(MainActivity.this, back); web.setBackgroundColor(back); });
        }
        @JavascriptInterface public void language(boolean en) { Catalog.prefs(MainActivity.this).edit().putBoolean("en", en).apply(); }
        @JavascriptInterface public void buzz() { runOnUiThread(() -> web.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)); }
        /** Opens the email app with a filled-in message. */
        @JavascriptInterface public void mail(String to, String subject, String body) {
            Uri uri = Uri.parse("mailto:" + Uri.encode(to, "@") + "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body));
            runOnUiThread(() -> {
                if (!Links.start(MainActivity.this, new Intent(Intent.ACTION_SENDTO, uri))) web.evaluateJavascript("noMail()", null);
            });
        }
        @JavascriptInterface public void share(String text) {
            runOnUiThread(() -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)));
        }
        @JavascriptInterface public boolean enabled() { return Catalog.enabled(MainActivity.this); }
        @JavascriptInterface public void toggle(boolean on) { runOnUiThread(() -> { if (!on || granted(55)) update(on); }); }
        @JavascriptInterface public void test() { runOnUiThread(() -> { if (granted(56)) tested(); }); }
        /** True when Android already leaves Gratisin out of battery optimisation. */
        @JavascriptInterface public boolean unrestricted() {
            return ((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
        }
        @JavascriptInterface public void battery() {
            runOnUiThread(() -> {
                Uri me = Uri.parse("package:" + getPackageName());
                if (unrestricted() || !Links.start(MainActivity.this, new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, me)))
                    Links.start(MainActivity.this, new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            });
        }
    }
    void script(String js) { runOnUiThread(() -> web.evaluateJavascript(js, null)); }
    private boolean granted(int code) {
        if (Build.VERSION.SDK_INT < 33 || checkSelfPermission(NOTIFY) == 0) return true;
        requestPermissions(new String[]{NOTIFY}, code);
        return false;
    }
    private void update(boolean on) {
        Catalog.toggle(this, on);
        web.evaluateJavascript("syncNotice(" + on + ")", null);
    }
    private void tested() { web.evaluateJavascript("testResult(" + Catalog.test(this) + ")", null); }
    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 55) update(true);
        if (code == 56) tested();
    }
    @Override protected void onResume() {
        super.onResume();
        front = true;
        Updater.confirm(this, null);
        if (web != null) web.evaluateJavascript("window.resumed && resumed()", null);
    }
    @Override protected void onPause() { super.onPause(); front = false; }
    @Override public void onBackPressed() {
        web.evaluateJavascript("window.goBack && goBack()", result -> {
            if (!"true".equals(result)) finish();
        });
    }
}
