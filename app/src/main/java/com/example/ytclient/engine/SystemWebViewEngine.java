package com.example.ytclient.engine;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.CookieSyncManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;

public class SystemWebViewEngine implements BrowserEngine {

    private static final String UA_MOBILE =
            "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/120.0.0.0 Mobile Safari/537.36";
    private static final String UA_DESKTOP =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/120.0.0.0 Safari/537.36";

    private final Context context;
    private final Host host;
    private final WebView webView;

    @SuppressLint("SetJavaScriptEnabled")
    @SuppressWarnings("deprecation")
    public SystemWebViewEngine(Context ctx, Host h) {
        this.context = ctx;
        this.host = h;

        if (Build.VERSION.SDK_INT < 21) {
            CookieSyncManager.createInstance(ctx);
        }
        if ((ctx.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        webView = new WebView(ctx);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= 21) {
            cm.setAcceptThirdPartyCookies(webView, true);
        }

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                Uri u = Uri.parse(url);
                String scheme = u.getScheme();
                if (scheme == null || !(scheme.equals("http") || scheme.equals("https"))) {
                    return true; // ignore intent:, market: and other schemes
                }
                String h = u.getHost();
                if (h != null && (h.endsWith("youtube.com") || h.endsWith("youtu.be")
                        || h.endsWith("google.com") || h.endsWith("gstatic.com")
                        || h.endsWith("ytimg.com") || h.endsWith("googlevideo.com"))) {
                    return false; // stay in app
                }
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, u);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(i);
                } catch (Exception ignored) {
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                host.onPageStarted(url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                host.onPageFinished(url);
            }

            @Override
            public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
                host.onUrlChanged(url);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, final CustomViewCallback callback) {
                host.onShowCustomView(view, new Runnable() {
                    @Override
                    public void run() {
                        callback.onCustomViewHidden();
                    }
                });
            }

            @Override
            public void onHideCustomView() {
                host.onHideCustomView();
            }

            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                host.onProgress(newProgress);
            }

            @Override
            public Bitmap getDefaultVideoPoster() {
                return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
            }
        });

        setUserAgentMode("mobile", "");
    }

    @Override public String name() { return "System WebView"; }
    @Override public View getView() { return webView; }
    @Override public void load(String url) { webView.loadUrl(url); }
    @Override public String getUrl() { return webView.getUrl(); }
    @Override public boolean canGoBack() { return webView.canGoBack(); }
    @Override public void goBack() { webView.goBack(); }
    @Override public void reload() { webView.reload(); }

    @Override
    public void evaluateJs(String js) {
        webView.evaluateJavascript(js, null); // API 19+
    }

    @Override
    public void setUserAgentMode(String mode, String customUa) {
        WebSettings s = webView.getSettings();
        String ua;
        boolean desktop = false;
        if ("device".equals(mode)) {
            ua = WebSettings.getDefaultUserAgent(context);
        } else if ("desktop".equals(mode)) {
            ua = UA_DESKTOP;
            desktop = true;
        } else if ("custom".equals(mode) && customUa != null && customUa.trim().length() > 0) {
            ua = customUa.trim();
        } else {
            ua = UA_MOBILE;
        }
        s.setUserAgentString(ua);
        s.setUseWideViewPort(desktop);
        s.setLoadWithOverviewMode(desktop);
    }

    @Override
    public void setTextZoom(int percent) {
        webView.getSettings().setTextZoom(percent);
    }

    @Override
    public void setBlockImages(boolean block) {
        WebSettings s = webView.getSettings();
        s.setLoadsImagesAutomatically(!block);
        s.setBlockNetworkImage(block);
    }

    @Override
    public void setRenderMode(String mode) {
        int type = View.LAYER_TYPE_NONE;
        if ("software".equals(mode)) type = View.LAYER_TYPE_SOFTWARE;
        else if ("hardware".equals(mode)) type = View.LAYER_TYPE_HARDWARE;
        webView.setLayerType(type, null);
    }

    @Override
    public void clearCache() {
        webView.clearCache(false);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void clearCookies() {
        CookieManager cm = CookieManager.getInstance();
        if (Build.VERSION.SDK_INT >= 21) {
            cm.removeAllCookies(null);
        } else {
            cm.removeAllCookie();
        }
        flushCookies();
    }

    @Override
    public void clearAllData() {
        webView.clearCache(true);
        webView.clearHistory();
        webView.clearFormData();
        WebStorage.getInstance().deleteAllData();
        clearCookies();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void flushCookies() {
        if (Build.VERSION.SDK_INT >= 21) {
            CookieManager.getInstance().flush();
        } else {
            CookieSyncManager.getInstance().sync();
        }
    }

    private static final String[] COOKIE_URLS = {"https://www.youtube.com", "https://m.youtube.com",
            "https://music.youtube.com", "https://accounts.google.com", "https://www.google.com"};

    @Override
    public String exportCookies() {
        JSONObject o = new JSONObject();
        CookieManager cm = CookieManager.getInstance();
        try {
            for (String u : COOKIE_URLS) {
                String c = cm.getCookie(u);
                if (c != null && c.length() > 0) o.put(u, c);
            }
        } catch (JSONException ignored) {
        }
        return o.toString();
    }

    @Override
    public void importCookies(String json) {
        try {
            JSONObject o = new JSONObject(json);
            CookieManager cm = CookieManager.getInstance();
            Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String u = it.next();
                String domain = u.contains("youtube.com") ? ".youtube.com" : ".google.com";
                for (String pair : o.getString(u).split(";")) {
                    pair = pair.trim();
                    if (pair.indexOf('=') <= 0) continue;
                    cm.setCookie(u, pair + "; Domain=" + domain + "; Path=/; Secure; Max-Age=31536000");
                }
            }
            flushCookies();
        } catch (JSONException ignored) {
        }
    }

    @Override public void pause() { webView.onPause(); flushCookies(); }
    @Override public void resume() { webView.onResume(); }

    @Override
    public void destroy() {
        webView.stopLoading();
        webView.destroy();
    }
}
