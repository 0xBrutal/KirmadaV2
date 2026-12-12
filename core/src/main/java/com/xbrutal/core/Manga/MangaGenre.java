package com.xbrutal.core.Manga;

public class MangaGenre {
    private final String id; //for Scrapper
    private final String name; //for Ui
    private final String tag; //for Scrapper

    public MangaGenre(String id, String name, String tag) {
        this.id = id;
        this.name = name;
        this.tag = tag;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getTag() {
        return tag;
    }
}