package com.xbrutal.core.Utils;

import java.io.IOException;
import java.net.URL;
import java.util.Map;

public class CloudflareChallengeException extends IOException {
    private final String url;
    private final String domain;
    private final Map<String, String> headers;

    public CloudflareChallengeException(String url, String domain, String message) {
        this(url, domain, message, null);
    }

    public CloudflareChallengeException(String url, String domain, String message, Map<String, String> headers) {
        super(message);
        this.url = url;
        this.domain = domain;
        this.headers = headers;
    }

    public String getUrl() {
        return url;
    }

    public String getDomain() {
        return domain;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public String getWebsiteUrl() {
        if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
            try {
                URL parsed = new URL(url);
                return parsed.getProtocol() + "://" + parsed.getHost() + "/";
            } catch (Exception ignored) {
            }
        }
        if (domain != null && !domain.isEmpty()) {
            return "https://" + domain + "/";
        }
        return url;
    }
}
