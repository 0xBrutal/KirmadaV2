package com.xbrutal.core.Utils;

import java.net.InetAddress;

import okhttp3.Dns;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.dnsoverhttps.DnsOverHttps;

public class DNSBuilder {
    public static final Dns SYSTEM_DNS = Dns.SYSTEM;
    public static final Dns GOOGLE_DNS = createDns("https://dns.google/dns-query");
    public static final Dns CLOUDFLARE_DNS = createDns("https://cloudflare-dns.com/dns-query");

    //create Custom Dns
    private static Dns createDns(String url){
        try{
            return new DnsOverHttps.Builder()
                    .client(new OkHttpClient())
                    .url(HttpUrl.get(url))
                    .bootstrapDnsHosts(
                            InetAddress.getByAddress(new byte[]{1, 0, 0, 1}),
                            InetAddress.getByAddress(new byte[]{1, 1, 1, 1}),
                            InetAddress.getByAddress(new byte[]{8, 8, 8, 8}),
                            InetAddress.getByAddress(new byte[]{8, 8, 4, 4})
                    ).build();
        }catch (Exception err){
            throw new RuntimeException(err); //Runtime gets ignored for compilation
        }
    }
}