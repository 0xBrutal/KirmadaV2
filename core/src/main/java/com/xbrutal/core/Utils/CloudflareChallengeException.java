package com.xbrutal.core.Utils;

import java.io.IOException;
import java.net.URL;
import java.util.Map;

public class CloudflareChallengeException extends IOException {
    private final String url;
    private final Map<String, String> headers;

    public CloudflareChallengeException(String url, String message) {
        this(url, message, null);
    }

    public CloudflareChallengeException(String url, String message, Map<String, String> headers) {
        super(message);
        this.url = url;
        this.headers = headers;
    }

    public String getUrl() {
        return url;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }
}
