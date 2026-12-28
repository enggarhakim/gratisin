package id.nggr.gratisin;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import java.util.*;

/** Opens a link in the store's own app when it is installed, otherwise in the built-in browser. */
final class Links {
    private Links() {}

    static void open(Activity a, String url) {
        Uri uri = Uri.parse(url);
        if (!"https".equals(uri.getScheme()) || uri.getHost() == null) return;
        if (!inApp(a, uri)) a.startActivity(new Intent(a, BrowserActivity.class).setData(uri));
    }

    static boolean inApp(Activity a, Uri uri) {
        String host = uri.getHost() == null ? "" : uri.getHost();
        String app = host.equals("play.google.com") ? "com.android.vending"
            : host.equals("store.steampowered.com") ? "com.valvesoftware.android.steam.community" : null;
        if (app != null && start(a, view(uri).setPackage(app))) return true;
        if (Build.VERSION.SDK_INT >= 30)
            return start(a, view(uri).addFlags(Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER));
        PackageManager pm = a.getPackageManager();
        Set<String> browsers = new HashSet<>();
        for (ResolveInfo r : pm.queryIntentActivities(view(Uri.parse("https://example.com/")), PackageManager.MATCH_ALL))
            browsers.add(r.activityInfo.packageName);
        for (ResolveInfo r : pm.queryIntentActivities(view(uri), PackageManager.MATCH_ALL))
            if (!browsers.contains(r.activityInfo.packageName) && start(a, view(uri).setPackage(r.activityInfo.packageName)))
                return true;
        return false;
    }

    /** Any browser the person has installed. */
    static boolean outside(Activity a, Uri uri) { return start(a, view(uri)); }

    /** Only a browser: store or GitHub apps also claim web links, but do not download files. */
    static boolean browser(Activity a, Uri uri) {
        Intent i = view(uri), any = view(Uri.fromParts("https", "", null));
        i.setSelector(any);
        return start(a, i) || outside(a, uri);
    }

    static boolean start(Activity a, Intent i) {
        try { a.startActivity(i); return true; }
        catch (ActivityNotFoundException | SecurityException e) { return false; }
    }

    private static Intent view(Uri uri) {
        return new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
