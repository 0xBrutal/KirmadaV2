package com.xbrutal.core.Utils;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class CloudflareInterceptor implements Interceptor {

    private static final int PEEK_LIMIT_BYTES = 500 * 1024; // 500 KB peek

    @NotNull
    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        Response response = chain.proceed(request);

        int code = response.code();
        if (code == 403 || code == 503 || code == 429) {
            if (isCloudflareChallenge(response)) {
                String url = request.url().toString();
                String host = request.url().host();

                Map<String, String> requestHeaders = new HashMap<>();
                for (String name : request.headers().names()) {
                    requestHeaders.put(name, request.header(name));
                }

                throw new CloudflareChallengeException(
                        url,
                        "Cloudflare challenge detected (" + code + ") for " + host,
                        requestHeaders
                );
            }
        }

        return response;
    }

    private boolean isCloudflareChallenge(Response response) {
        String serverHeader = response.header("Server");
        boolean hasCloudflareHeader = (serverHeader != null && serverHeader.toLowerCase().contains("cloudflare"))
                || response.header("cf-ray") != null
                || response.header("cf-cache-status") != null;

        if (!hasCloudflareHeader) {
            return false;
        }

        // Cloudflare challenge pages are ALWAYS HTML responses.
        // Never inspect images, audio, or non-HTML data.
        String contentType = response.header("Content-Type");
        if (contentType != null) {
            String lowerType = contentType.toLowerCase();
            if (!lowerType.contains("text/html") && !lowerType.contains("application/xhtml+xml")) {
                return false;
            }
        }

        try {
            ResponseBody peekedBody = response.peekBody(PEEK_LIMIT_BYTES);
            String html = peekedBody.string();

            return html.contains("<title>Just a moment...</title>")
                    || html.contains("Attention Required! | Cloudflare")
                    || html.contains("challenges.cloudflare.com")
                    || html.contains("cf-turnstile")
                    || html.contains("_cf_chl_opt")
                    || html.contains("id=\"challenge-form\"");
        } catch (Exception ignored) {
        }

        return false;
    }
}
