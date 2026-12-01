package com.example.ytclient.download;

/** Something that can turn a link into a direct file URL. See docs/DOWNLOAD_PROVIDERS.md. */
public interface DownloadProvider {
    String name();

    /** Quick check, runs on the main thread. Do not do network work here. */
    boolean canHandle(String url);

    /** Runs on a background thread. Return the direct file to download, or throw an Exception with a readable message. */
    ResolvedDownload resolve(String url) throws Exception;
}
