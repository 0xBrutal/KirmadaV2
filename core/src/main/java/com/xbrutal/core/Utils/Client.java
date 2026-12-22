package com.xbrutal.core.Utils;

import java.util.concurrent.TimeUnit;
import okhttp3.CookieJar;
import okhttp3.Dns;
import okhttp3.OkHttpClient;
import okhttp3.Request;

public class Client {
    private static final long TIMEOUT = 10000;
    public static OkHttpClient client;
    private static CookieJar customCookieJar;
    private static DNSOptions currentDnsOption = DNSOptions.SYSTEM;
    public static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Mobile Safari/537.36";

    public static void setCookieJar(CookieJar cookieJar) {
        customCookieJar = cookieJar;
        if (client != null) {
            client = client.newBuilder().cookieJar(cookieJar).build();
        }
    }

    public static synchronized OkHttpClient getHttpClient() {
        if (client == null) {
            GenHttpClient(DNSOptions.SYSTEM);
        }
        return client;
    }

    public static void GenHttpClient(DNSOptions choice) {
        if (choice != null) {
            currentDnsOption = choice;
        }

        Dns dns = switch (currentDnsOption) {
            case GOOGLE -> DNSBuilder.GOOGLE_DNS;
            case CLOUDFLARE -> DNSBuilder.CLOUDFLARE_DNS;
            case SYSTEM -> DNSBuilder.SYSTEM_DNS;
        };

        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .dns(dns)
                .connectTimeout(TIMEOUT, TimeUnit.MILLISECONDS)
                .readTimeout(TIMEOUT, TimeUnit.MILLISECONDS)
                .addInterceptor(new CloudflareInterceptor())
                .addInterceptor(chain -> {
                    Request re = chain.request().newBuilder().header("User-Agent", USER_AGENT).build();
                    return chain.proceed(re);
                });

        if (customCookieJar != null) {
            builder.cookieJar(customCookieJar);
        }

        client = builder.build();
    }
}
