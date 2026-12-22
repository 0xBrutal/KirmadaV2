package com.xbrutal.core.Download;

/**
 * Immutable view of a job, safe to hand from engine threads to the app.
 */
public final class DownloadSnapshot {
    private final String id;
    private final String groupId;
    private final String title;
    private final String chapterTitle;
    private final String chapterUrl;
    private final String provider;
    private final String providerName;
    private final DownloadState state;
    private final int pagesTotal;
    private final int pagesDone;
    private final long bytes;
    private final String error;
    private final String challengeUrl;

    DownloadSnapshot(DownloadJob job) {
        this.id = job.getId();
        this.groupId = job.getGroupId();
        this.title = job.getTitle();
        this.chapterTitle = job.getChapterTitle();
        this.chapterUrl = job.getChapterUrl();
        this.provider = job.getProvider();
        this.providerName = job.getProviderName();
        this.state = job.getState();
        this.pagesTotal = job.getPagesTotal();
        this.pagesDone = job.getPagesDone();
        this.bytes = job.getBytes();
        this.error = job.getError();
        this.challengeUrl = job.getChallengeUrl();
    }

    public static DownloadSnapshot of(DownloadJob job) {
        return new DownloadSnapshot(job);
    }

    public String getId() { return id; }
    public String getGroupId() { return groupId; }
    public String getTitle() { return title; }
    public String getChapterTitle() { return chapterTitle; }
    public String getChapterUrl() { return chapterUrl; }
    public String getProvider() { return provider; }
    public String getProviderName() { return providerName; }
    public DownloadState getState() { return state; }
    public int getPagesTotal() { return pagesTotal; }
    public int getPagesDone() { return pagesDone; }
    public long getBytes() { return bytes; }
    public String getError() { return error; }
    public String getChallengeUrl() { return challengeUrl; }

    public boolean isRunnable() {
        return state == DownloadState.QUEUED
                || state == DownloadState.RESOLVING
                || state == DownloadState.DOWNLOADING;
    }

    public boolean isFinished() {
        return state == DownloadState.COMPLETED
                || state == DownloadState.FAILED
                || state == DownloadState.NEEDS_VERIFICATION;
    }
}
