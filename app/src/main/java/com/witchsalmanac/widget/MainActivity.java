package com.witchsalmanac.widget;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * The Witch's Almanac app: the web app from assets/www, shown full screen and working offline.
 * Spells and location are saved inside the app (WebView localStorage).
 */
public class MainActivity extends Activity {

    private static final String HOME = "file:///android_asset/www/index.html";
    private WebView web;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        web.setBackgroundColor(0xFF0B0C22);
        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.setBackgroundColor(0xFF0A0B20);
        root.addView(web, new android.widget.FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        // Keep the page clear of the status bar and navigation bar on every Android version.
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom, left, right;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = bars.top; bottom = bars.bottom; left = bars.left; right = bars.right;
            } else {
                top = insets.getSystemWindowInsetTop(); bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft(); right = insets.getSystemWindowInsetRight();
            }
            v.setPadding(left, top, right, bottom);
            return insets;
        });

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);           // saved spells, location and theme
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMediaPlaybackRequiresUserGesture(true);

        web.addJavascriptInterface(new Bridge(getApplicationContext()), "AlmanacBridge");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if ("file".equals(u.getScheme())) return false; // stay inside the app
                startActivity(new Intent(Intent.ACTION_VIEW, u)); // anything else opens in the browser
                return true;
            }
        });

        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl(HOME + hashFrom(getIntent()));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String hash = hashFrom(intent);
        if (!hash.isEmpty()) web.evaluateJavascript("location.hash=" + quote(hash.substring(1)) + ";", null);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onPause() {
        web.onPause();
        super.onPause();
        MoonWidgetProvider.updateAll(this); // keep the widget in step with anything changed in the app
    }

    /** Back closes an open sheet first, then steps back through the tabs, then leaves the app. */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        web.evaluateJavascript("(function(){try{if(openEl){closeSheet();return 1}}catch(e){}return 0})()", result -> {
            if ("1".equals(result)) return;
            if (web.canGoBack()) web.goBack();
            else MainActivity.super.onBackPressed();
        });
    }

    private static String hashFrom(Intent i) {
        String v = i == null ? null : i.getStringExtra("view");
        return v == null || v.isEmpty() ? "" : "#" + v;
    }

    private static String quote(String s) { return "'" + s.replaceAll("[^a-z]", "") + "'"; }

    /** What the web page may ask of the phone. */
    static final class Bridge {
        private final Context ctx;
        Bridge(Context c) { ctx = c; }

        /** The page reports its location's hemisphere so the widget mirrors the moon the same way. */
        @JavascriptInterface
        public void setSouth(boolean south) {
            Prefs p = new Prefs(ctx);
            if (p.south() != south) { p.setSouth(south); MoonWidgetProvider.updateAll(ctx); }
        }

        @JavascriptInterface
        public boolean canPinWidget() {
            AppWidgetManager m = ctx.getSystemService(AppWidgetManager.class);
            return m != null && m.isRequestPinAppWidgetSupported();
        }

        /** Asks the home screen to place the moon widget (the phone shows its own confirmation). */
        @JavascriptInterface
        public void pinWidget() {
            AppWidgetManager m = ctx.getSystemService(AppWidgetManager.class);
            if (m != null && m.isRequestPinAppWidgetSupported())
                m.requestPinAppWidget(new ComponentName(ctx, MoonWidgetProvider.class), null, null);
        }
    }
}
