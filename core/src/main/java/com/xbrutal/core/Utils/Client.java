package com.xbrutal.core.Utils;

import java.util.concurrent.TimeUnit;
import okhttp3.Dns;
import okhttp3.OkHttpClient;
import okhttp3.Request;

public class Client {
    private static final long TIMEOUT = 3000;
    public static OkHttpClient client;
    public static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/148.0.0.0 Mobile Safari/537.36";

    public static void GenHttpClient(DNSOptions choice){
        Dns dns;
        if (choice == null) {
            dns = DNSBuilder.GOOGLE_DNS;
        } else {
            dns = switch (choice) {
                case GOOGLE -> DNSBuilder.GOOGLE_DNS;
                case CLOUDFLARE -> DNSBuilder.CLOUDFLARE_DNS;
                case SYSTEM -> DNSBuilder.SYSTEM_DNS;
            };
        }

        client = new OkHttpClient.Builder()
            .dns(dns)
            .connectTimeout(TIMEOUT, TimeUnit.MILLISECONDS)
            .addInterceptor(chain -> {
                Request re = chain.request().newBuilder().header("User-Agent", USER_AGENT).build();
                return chain.proceed(re);
            })
            .build();
    }
}
