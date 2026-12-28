package id.nggr.gratisin;

import android.app.Activity;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.webkit.*;
import android.widget.*;

/** Browser for store and giveaway pages. It never receives the app's JavaScript bridge. */
public class BrowserActivity extends Activity {
    private WebView web;
    private TextView title, host;
    private ProgressBar progress;
    private int ink, muted;
    private boolean en;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Uri start = getIntent().getData();
        if (start == null || !"https".equals(start.getScheme())) { finish(); return; }
        SharedPreferences p = Catalog.prefs(this);
        en = p.getBoolean("en", false);
        int bg = p.getInt("bg", 0xff17191c);
        boolean light = Theme.light(bg);
        ink = light ? 0xff1d1c1a : 0xffe8e9eb;
        muted = light ? 0xff625f59 : 0xffa3a8ae;
        Theme.bars(this, bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(button("ic_close", en ? "Close" : "Tutup", v -> finish()));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        title = label(14, ink);
        host = label(12, muted);
        names.addView(title);
        names.addView(host);
        bar.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(button("ic_refresh", en ? "Reload" : "Muat ulang", v -> web.reload()));
        bar.addView(button("ic_more", en ? "More" : "Lainnya", this::menu));
        root.addView(bar, new LinearLayout.LayoutParams(-1, dp(52)));
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.getProgressDrawable().setColorFilter(p.getInt("accent", 0xff91d8b6), PorterDuff.Mode.SRC_IN);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(2)));

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setGeolocationEnabled(false);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        // Store sign-in pages keep their session in a frame on another domain.
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String scheme = String.valueOf(u.getScheme());
                // Gratisin's own APK goes through the updater, which checks it and opens Android's installer.
                if (r.isForMainFrame() && Updater.apk(u.toString()) && Updater.screen.get() != null) {
                    Updater.screen.get().script("fromGithub('" + u + "')");
                    finish();
                    return true;
                }
                if (scheme.equals("https") || scheme.equals("http"))
                    return r.isForMainFrame() && "play.google.com".equals(u.getHost()) && Links.inApp(BrowserActivity.this, u);
                if (r.isForMainFrame() && (r.hasGesture() || r.isRedirect())) launch(u);
                return true;
            }
            @Override public void onPageStarted(WebView v, String url, Bitmap icon) { where(url); }
            @Override public void doUpdateVisitedHistory(WebView v, String url, boolean reload) { where(url); }
            @Override public void onPageFinished(WebView v, String url) { where(url); }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int n) {
                progress.setProgress(n);
                progress.setVisibility(n < 100 ? View.VISIBLE : View.INVISIBLE);
            }
            @Override public void onReceivedTitle(WebView v, String t) { title.setText(t); }
        });
        web.setDownloadListener((url, agent, disposition, mime, size) -> {
            Uri u = Uri.parse(url);
            if (!"https".equals(u.getScheme()) || !Links.browser(this, u)) outside(u);
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        title.setText(start.getHost());
        web.loadUrl(start.toString());
    }

    /** intent://, market:// and similar links. Pages may only reach activities meant for the web. */
    private void launch(Uri u) {
        if (!"intent".equals(u.getScheme())) {
            if (!Links.outside(this, u)) missing();
            return;
        }
        try {
            Intent i = Intent.parseUri(u.toString(), Intent.URI_INTENT_SCHEME);
            String fallback = i.getStringExtra("browser_fallback_url");
            i.addCategory(Intent.CATEGORY_BROWSABLE);
            i.setComponent(null);
            i.setSelector(null);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (Links.start(this, i)) return;
            if (fallback != null && fallback.startsWith("https://")) web.loadUrl(fallback);
            else missing();
        } catch (java.net.URISyntaxException e) { missing(); }
    }

    private void menu(View anchor) {
        PopupMenu m = new PopupMenu(this, anchor);
        m.getMenu().add(0, 1, 0, en ? "Open in another browser" : "Buka di browser lain");
        m.getMenu().add(0, 2, 1, en ? "Copy link" : "Salin tautan");
        m.getMenu().add(0, 3, 2, en ? "Share" : "Bagikan");
        m.setOnMenuItemClickListener(item -> {
            String url = web.getUrl();
            if (url == null) return true;
            if (item.getItemId() == 1) outside(Uri.parse(url));
            else if (item.getItemId() == 2) {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("link", url));
                Toast.makeText(this, en ? "Link copied" : "Tautan disalin", Toast.LENGTH_SHORT).show();
            } else startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url), null));
            return true;
        });
        m.show();
    }

    private void outside(Uri u) {
        if ("https".equals(u.getScheme()) || "http".equals(u.getScheme())) {
            if (!Links.outside(this, u)) missing();
        }
    }
    private void missing() {
        Toast.makeText(this, en ? "App not available" : "Aplikasi tidak tersedia", Toast.LENGTH_SHORT).show();
    }
    private void where(String url) {
        Uri u = Uri.parse(url);
        if (u.getHost() != null) host.setText("https".equals(u.getScheme()) ? u.getHost() : (en ? "Not secure · " : "Tidak aman · ") + u.getHost());
    }
    private TextView label(int size, int color) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }
    private ImageButton button(String icon, String name, View.OnClickListener action) {
        ImageButton b = new ImageButton(this);
        b.setImageResource(getResources().getIdentifier(icon, "drawable", getPackageName()));
        b.setColorFilter(ink);
        b.setBackgroundColor(0);
        b.setContentDescription(name);
        b.setOnClickListener(action);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(48), -1));
        return b;
    }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else finish();
    }
    @Override protected void onPause() { super.onPause(); if (web != null) web.onPause(); }
    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); }
    @Override protected void onDestroy() {
        if (web != null) { CookieManager.getInstance().flush(); ((ViewGroup) web.getParent()).removeView(web); web.destroy(); }
        super.onDestroy();
    }
}
