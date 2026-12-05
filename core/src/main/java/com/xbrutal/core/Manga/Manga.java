package com.xbrutal.core.Manga;

import java.util.List;
import java.util.Map;

public class Manga {
    private final String title;
    private final String url;
    private final String coverUrl;
    private final Sources src;

    public Manga(String title, String url, String coverUrl, Sources src){
        this.title = title;
        this.url = url;
        this.coverUrl = coverUrl;
        this.src = src;
    }

    public String getTitle() {
        return title;
    }

    public String getUrl() {
        return url;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public Sources getSrc() {
        return src;
    }

    private MangaType type;
    private MangaStatus status;
    private String description;
    private String author;
    private String rating;
    private List<String> genres;
    private boolean isNSFW;
    private boolean isOFFLINE;
    private Map<String, String> chapters;

    public MangaType getType() {
        return type;
    }

    public void setType(MangaType type) {
        this.type = type;
    }

    public MangaStatus getStatus() {
        return status;
    }

    public void setStatus(MangaStatus status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getRating() {
        return rating;
    }

    public void setRating(String rating) {
        this.rating = rating;
    }

    public List<String> getGenres() {
        return genres;
    }

    public void setGenres(List<String> genres) {
        this.genres = genres;
    }

    public boolean isNSFW() {
        return isNSFW;
    }

    public void setNSFW(boolean NSFW) {
        isNSFW = NSFW;
    }

    public boolean isOFFLINE() {
        return isOFFLINE;
    }

    public void setOFFLINE(boolean OFFLINE) {
        isOFFLINE = OFFLINE;
    }

    public Map<String, String> getChapters() {
        return chapters;
    }

    public void setChapters(Map<String, String> chapters) {
        this.chapters = chapters;
    }
}