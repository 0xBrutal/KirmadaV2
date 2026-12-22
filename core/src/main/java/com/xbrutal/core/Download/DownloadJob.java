package com.xbrutal.core.Download;

/**
 * Mutable job owned by the engine. The host creates one when restoring or
 * queuing work and observes state through {@link DownloadSnapshot}.
 */
public final class DownloadJob {
    private final String id;
    private final String groupId;
    private final String title;
    private final String chapterTitle;
    private final String chapterUrl;
    private final String provider;
    private final String providerName;
    private final long createdAt;

    private volatile DownloadState state;
    private volatile int pagesTotal;
    private volatile int pagesDone;
    private volatile long bytes;
    private volatile String error;
    private volatile String challengeUrl;

    public DownloadJob(
            String id,
            String groupId,
            String title,
            String chapterTitle,
            String chapterUrl,
            String provider,
            String providerName,
            DownloadState state,
            long createdAt
    ) {
        this.id = id;
        this.groupId = groupId;
        this.title = title;
        this.chapterTitle = chapterTitle;
        this.chapterUrl = chapterUrl;
        this.provider = provider;
        this.providerName = providerName;
        this.state = state == null ? DownloadState.QUEUED : state;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getGroupId() { return groupId; }
    public String getTitle() { return title; }
    public String getChapterTitle() { return chapterTitle; }
    public String getChapterUrl() { return chapterUrl; }
    public String getProvider() { return provider; }
    public String getProviderName() { return providerName; }
    public long getCreatedAt() { return createdAt; }
    public DownloadState getState() { return state; }
    public int getPagesTotal() { return pagesTotal; }
    public int getPagesDone() { return pagesDone; }
    public long getBytes() { return bytes; }
    public String getError() { return error; }
    public String getChallengeUrl() { return challengeUrl; }

    DownloadSnapshot snapshot() {
        return new DownloadSnapshot(this);
    }

    void setState(DownloadState state) { this.state = state; }
    void setPagesTotal(int pagesTotal) { this.pagesTotal = pagesTotal; }
    void setPagesDone(int pagesDone) { this.pagesDone = pagesDone; }
    void setBytes(long bytes) { this.bytes = bytes; }
    void setError(String error) { this.error = error; }
    void setChallengeUrl(String challengeUrl) { this.challengeUrl = challengeUrl; }
}
