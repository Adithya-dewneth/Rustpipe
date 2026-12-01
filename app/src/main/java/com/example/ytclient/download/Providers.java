package com.example.ytclient.download;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Registry of download providers. Earlier entries win. */
public final class Providers {
    private static final List<DownloadProvider> LIST = new CopyOnWriteArrayList<DownloadProvider>();

    static {
        LIST.add(new MyProvider());
        LIST.add(new DirectLinkProvider());
    }

    private Providers() {}

    /** Add your own provider at the front. */
    public static void register(DownloadProvider p) {
        LIST.add(0, p);
    }

    /**
     * @param forceDirect treat the link as a direct file link if no provider claims it
     *                    (used by the paste box on the Downloads screen).
     * @return null if nothing can handle the link
     */
    public static ResolvedDownload resolve(String url, boolean forceDirect) throws Exception {
        for (DownloadProvider p : LIST) {
            if (p.canHandle(url)) return p.resolve(url);
        }
        if (forceDirect) return new ResolvedDownload(url, DirectLinkProvider.fileNameFromUrl(url));
        return null;
    }
}
