package id.freegames.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.net.*;

public class MainActivity extends Activity {
    private WebView web;
    private static final String HOME = "https://freegames.invalid/";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(0xff101416);
        WebSettings prefs = web.getSettings();
        prefs.setJavaScriptEnabled(true);
        prefs.setDomStorageEnabled(true);
        prefs.setAllowFileAccess(false);
        prefs.setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                String url = req.getUrl().toString();
                try {
                    if (url.equals(HOME))
                        return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));
                    if (url.equals(HOME+"feed")) {
                        HttpURLConnection c = (HttpURLConnection)new URL("https://www.gamerpower.com/api/giveaways?platform=pc").openConnection();
                        c.setConnectTimeout(10000);
                        c.setReadTimeout(15000);
                        c.setUseCaches(false);
                        try {
                            ByteArrayOutputStream out = new ByteArrayOutputStream();
                            try (InputStream in = c.getInputStream()) {
                                byte[] buf = new byte[8192];
                                int count;
                                while ((count=in.read(buf))!=-1) {
                                    out.write(buf,0,count);
                                    if(out.size()>5000000) throw new IOException();
                                }
                            }
                            return new WebResourceResponse("application/json","UTF-8",new ByteArrayInputStream(out.toByteArray()));
                        } finally { c.disconnect(); }
                    }
                    if(url.startsWith("https://www.gamerpower.com/offers/")) return null;
                } catch(IOException ignored) {}
                return new WebResourceResponse("text/plain","UTF-8",null);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v,String url) {
                if(url.startsWith("https://www.gamerpower.com/")) {
                    try {startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
                    catch(android.content.ActivityNotFoundException e) {
                        Toast.makeText(MainActivity.this,"Browser tidak tersedia",Toast.LENGTH_SHORT).show();
                    }
                }
                return true;
            }
        });
        setContentView(web);
        web.loadUrl(HOME);
    }
    @Override public void onBackPressed() {
        web.evaluateJavascript("window.goBack && goBack()", result -> {
            if(!"true".equals(result)) finish();
        });
    }
}
