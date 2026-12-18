package com.xbrutal.core.Utils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.util.Map;

import okhttp3.Headers;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class NetworkHelper {
    /*** Constants ***/
    private static OkHttpClient getClient() {
        if (Client.client == null) {
            Client.GenHttpClient(DNSOptions.SYSTEM);
        }
        return Client.client;
    }

    //Document
    public static Document getDocument(String url) throws Exception{
        Request request = new Request.Builder().url(url).build();
        Response response = getClient().newCall(request).execute();

        return Jsoup.parse(response.body().string());
    }

    public static Document getDocument(String url, String headerKey, String headerValue) throws Exception{
        Request request = new Request.Builder().url(url).header(headerKey, headerValue).build();
        Response response = getClient().newCall(request).execute();

        return Jsoup.parse(response.body().string());
    }

    public static Document getDocument(String url, Map<String, String> headers) throws Exception{
        Headers.Builder head = new Headers.Builder();
        for(Map.Entry<String, String> pair : headers.entrySet()) head.add(pair.getKey(), pair.getValue());

        Request request = new Request.Builder().url(url).headers(head.build()).build();
        Response response = getClient().newCall(request).execute();

        return Jsoup.parse(response.body().string());
    }

    //Response Json
    public static String getResponseJson(String url) throws Exception{
        Request request = new Request.Builder().url(url).build();
        Response response = getClient().newCall(request).execute();

        return response.body().string();
    }

    public static String getResponseJson(String url, String headerKey, String headerValue) throws Exception{
        Request request = new Request.Builder().url(url).header(headerKey, headerValue).build();
        Response response = getClient().newCall(request).execute();

        return response.body().string();
    }

    public static String getResponseJson(String url, Map<String, String> headers) throws Exception{
        Headers.Builder head = new Headers.Builder();
        for(Map.Entry<String, String> pair : headers.entrySet()) head.add(pair.getKey(), pair.getValue());

        Request request = new Request.Builder().url(url).headers(head.build()).build();
        Response response = getClient().newCall(request).execute();

        return response.body().string();
    }

    public static String getResponseJsonWithPost(String url, String post) throws Exception{
        RequestBody body = RequestBody.create(post, MediaType.parse("application/json; charset=utf-8"));

        Request request = new Request.Builder().url(url).post(body).build();
        Response response = getClient().newCall(request).execute();

        return response.body().string();
    }

    public static CloudflareChallengeException findCloudflareException(Throwable t) {
        Throwable current = t;
        while (current != null) {
            if (current instanceof CloudflareChallengeException) {
                return (CloudflareChallengeException) current;
            }
            current = current.getCause();
        }
        return null;
    }
}
