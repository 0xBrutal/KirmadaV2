package com.xbrutal.core.Manga;

public class MangaChapter {
    private final String number;
    private final String provider;
    private final String title;
    private final String url;
    /**
     * Optional upload time supplied by the source. Used when choosing the
     * newest scan for a chapter; null means the source did not expose it.
     */
    private final Long uploadedAt;
    /** Optional site-provided priority for a scanlator; higher wins. */
    private final Integer scanPriority;

    public MangaChapter(String number, String provider, String title, String url) {
        this(number, provider, title, url, null, null);
    }

    public MangaChapter(
            String number,
            String provider,
            String title,
            String url,
            Long uploadedAt,
            Integer scanPriority
    ) {
        this.number = number;
        this.provider = provider;
        this.title = title;
        this.url = url;
        this.uploadedAt = uploadedAt;
        this.scanPriority = scanPriority;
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

    public Long getUploadedAt() {
        return uploadedAt;
    }

    public Integer getScanPriority() {
        return scanPriority;
    }
}
