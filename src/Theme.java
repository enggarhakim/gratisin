package id.nggr.gratisin;

import android.app.Activity;
import android.os.Build;
import android.view.View;

final class Theme {
    private Theme() {}
    static boolean light(int bg) { return (bg >> 8 & 255) > 127; }
    static void bars(Activity a, int bg) {
        boolean light = light(bg);
        a.getWindow().setStatusBarColor(bg);
        a.getWindow().setNavigationBarColor(light && Build.VERSION.SDK_INT < 26 ? 0xff1d1c1a : bg);
        int flags = light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0;
        if (light && Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        a.getWindow().getDecorView().setSystemUiVisibility(flags);
    }
}
