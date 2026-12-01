package com.example.ytclient.engine;

import android.content.Context;

/** Picks an engine. More engines (e.g. GeckoView) get registered here and offered in Settings. */
public final class EngineFactory {
    private EngineFactory() {}

    public static BrowserEngine create(Context context, BrowserEngine.Host host) {
        return new SystemWebViewEngine(context, host);
    }
}
