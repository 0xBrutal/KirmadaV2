package com.xbrutal.core.Manga;

public class MangaChapter {
    private final String provider;
    private final String title;
    private final String url;

    public MangaChapter(String provider, String title, String url) {
        this.provider = provider;
        this.title = title;
        this.url = url;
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