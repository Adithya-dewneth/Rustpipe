package com.example.ytclient.download;

import java.util.Map;

public class ResolvedDownload {
    public final String url;
    public final String fileName;
    /** Optional extra request headers (may be null). */
    public final Map<String, String> headers;

    public ResolvedDownload(String url, String fileName) {
        this(url, fileName, null);
    }

    public ResolvedDownload(String url, String fileName, Map<String, String> headers) {
        this.url = url;
        this.fileName = fileName;
        this.headers = headers;
    }
}
