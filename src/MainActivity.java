package id.freegames.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;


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
        web.addJavascriptInterface(new Options(),"Android");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                String url = req.getUrl().toString();
                try {
                    if (url.equals(HOME))
                        return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));
                    if(url.equals(HOME+"ubuntu.ttf"))
                        return new WebResourceResponse("font/ttf",null,getAssets().open("Ubuntu.ttf"));
                    if(url.equals(HOME+"license"))
                        return new WebResourceResponse("text/plain","UTF-8",getAssets().open("UFL.txt"));
                    if(url.equals(HOME+"feed"))
                        return new WebResourceResponse("application/json","UTF-8",new ByteArrayInputStream(Catalog.load(getApplicationContext(),false).getBytes("UTF-8")));
                    if(url.startsWith(HOME+"category/")){
                        String pkg=url.substring((HOME+"category/").length());
                        if(pkg.length()<=220&&pkg.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")){
                            String html=Catalog.get("https://play.google.com/store/apps/details?id="+pkg+"&hl=id&gl=ID");
                            String category=Catalog.process(6,html);
                            if(category!=null)return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(category.getBytes("UTF-8")));
                        }
                    }
                    String host=req.getUrl().getHost();
                    if(url.startsWith("https://www.gamerpower.com/offers/")||
                       url.startsWith("https://lh3.googleusercontent.com/")||
                       ("https".equals(req.getUrl().getScheme())&&host!=null&&host.endsWith(".mzstatic.com"))) return null;
                } catch(Exception ignored) {}
                return new WebResourceResponse("text/plain","UTF-8",null);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v,String url) {
                if(url.equals("https://www.exchangerate-api.com")||url.equals("mailto:enggar.hakim@gmail.com")||url.startsWith("https://www.gamerpower.com/")||
                   url.startsWith("https://play.google.com/store/apps/details?")||url.startsWith("https://apps.apple.com/id/app/id")||
                   url.equals("https://www.app-sales.net/nowfree/")||url.equals("https://www.cheapcharts.com/us/itunes/apps/currently-free")) {
                    try {startActivity(new Intent(url.startsWith("mailto:")?Intent.ACTION_SENDTO:Intent.ACTION_VIEW,Uri.parse(url)));}
                    catch(android.content.ActivityNotFoundException e) {
                        Toast.makeText(MainActivity.this,"Aplikasi tidak tersedia",Toast.LENGTH_SHORT).show();
                    }
                }
                return true;
            }
        });
        setContentView(web);
        web.loadUrl(HOME);
    }
    public class Options {
        @JavascriptInterface public boolean enabled(){return Catalog.enabled(MainActivity.this);}
        @JavascriptInterface public void language(boolean en){Catalog.prefs(MainActivity.this).edit().putBoolean("en",en).apply();}
        @JavascriptInterface public void toggle(boolean on){
            runOnUiThread(()->{
                if(on&&android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},55);
                }else update(on);
            });
        }
    }
    private void update(boolean on){
        Catalog.toggle(this,on);
        web.evaluateJavascript("syncNotice("+on+")",null);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==55) update(true);
    }
    @Override protected void onResume(){
        super.onResume();
        if(web!=null)web.evaluateJavascript("window.syncNotice && syncNotice(false)",null);
    }
    @Override public void onBackPressed() {
        web.evaluateJavascript("window.goBack && goBack()", result -> {
            if(!"true".equals(result)) finish();
        });
    }
}
