package com.xbrutal.core.Manga;

public class MangaChapter {
    private final String number;
    private final String provider;
    private final String title;
    private final String url;

    public MangaChapter(String number, String provider, String title, String url) {
        this.number = number;
        this.provider = provider;
        this.title = title;
        this.url = url;
    }

    public String getNumber(){
        return number;
    }

    public String getProvider() {
        return provider;
    }

    public String getTitle() {
        return title;
    }

    public String getUrl() {
        return url;
    }
}