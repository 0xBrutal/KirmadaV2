package com.xbrutal.core.Manga;

import java.util.List;
import java.util.Map;

public class Manga {
    public interface MangaChangeListener {
        void onChange(Manga manga);
    }

    private final String id;
    private final String title;
    private final String url;
    private final String coverUrl;
    private final MangaSources src;
    private transient MangaChangeListener changeListener;

    public Manga(String id, String title, String url, String coverUrl, MangaSources src){
        this.id = id;
        this.title = title;
        this.url = url;
        this.coverUrl = coverUrl;
        this.src = src;
    }

    public void setChangeListener(MangaChangeListener listener) {
        this.changeListener = listener;
    }

    private void notifyChange() {
        if (changeListener != null) {
            changeListener.onChange(this);
        }
    }

    public String getId() {
        return id;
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

    public MangaSources getSrc() {
        return src;
    }

    private MangaType type;
    private MangaStatus status;
    private String description;
    private List<String> author;
    private Map<String, String> scanlators;
    private float rating;
    private List<MangaGenre> genres;
    private boolean isNSFW;
    private boolean isOFFLINE;
    private List<MangaChapter> chapters;

    public MangaType getType() {
        return type;
    }

    public void setType(MangaType type) {
        this.type = type;
        notifyChange();
    }

    public MangaStatus getStatus() {
        return status;
    }

    public void setStatus(MangaStatus status) {
        this.status = status;
        notifyChange();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        notifyChange();
    }

    public List<String> getAuthor() {
        return author;
    }

    public void setAuthor(List<String> author) {
        this.author = author;
        notifyChange();
    }

    public Map<String, String> getScanlators() {
        return scanlators;
    }

    public void setScanlators(Map<String, String> scanlators) {
        this.scanlators = scanlators;
        notifyChange();
    }

    public float getRating() {
        return rating;
    }

    public void setRating(float rating) {
        this.rating = rating;
        notifyChange();
    }

    public List<MangaGenre> getGenres() {
        return genres;
    }

    public void setGenres(List<MangaGenre> genres) {
        this.genres = genres;
        notifyChange();
    }

    public boolean isNSFW() {
        return isNSFW;
    }

    public void setNSFW(boolean NSFW) {
        isNSFW = NSFW;
        notifyChange();
    }

    public boolean isOFFLINE() {
        return isOFFLINE;
    }

    public void setOFFLINE(boolean OFFLINE) {
        isOFFLINE = OFFLINE;
        notifyChange();
    }

    public List<MangaChapter> getChapters() {
        return chapters;
    }

    public void setChapters(List<MangaChapter> chapters) {
        this.chapters = chapters;
        notifyChange();
    }
}
