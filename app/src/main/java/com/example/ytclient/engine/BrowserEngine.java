package com.example.ytclient.engine;

import android.view.View;

/** Everything the app needs from a rendering engine. Each engine (System WebView, GeckoView...) implements this. */
public interface BrowserEngine {

    /** Callbacks from the engine up to the host activity. */
    interface Host {
        void onShowCustomView(View view, Runnable onHidden);
        void onHideCustomView();
        void onProgress(int percent);
        void onPageStarted(String url);
        void onPageFinished(String url);
        void onUrlChanged(String url);
    }

    String name();
    View getView();

    void load(String url);
    String getUrl();
    boolean canGoBack();
    void goBack();
    void reload();
    void evaluateJs(String js);

    /** mode: mobile | device | desktop | custom */
    void setUserAgentMode(String mode, String customUa);
    void setTextZoom(int percent);
    void setBlockImages(boolean block);
    /** mode: auto | hardware | software */
    void setRenderMode(String mode);

    void clearCache();
    void clearCookies();
    void clearAllData();
    void flushCookies();

    /** JSON of the sign-in related cookies (used by the cookie vault). */
    String exportCookies();
    void importCookies(String json);

    void pause();
    void resume();
    void destroy();
}
