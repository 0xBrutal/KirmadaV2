package com.xbrutal.core.Download;

/**
 * One available scanlation for a chapter. {@code uploadedAt} is optional because
 * not every source exposes it; {@code sourceOrder} is the position in the
 * source's own chapter list and is used as a deterministic fallback.
 */
public final class SourceCandidate {
    private final Object payload;
    private final String chapterKey;
    private final String provider;
    private final String providerName;
    private final Long uploadedAt;
    private final int scanPriority;
    private final int sourceOrder;

    public SourceCandidate(
            Object payload,
            String chapterKey,
            String provider,
            String providerName,
            Long uploadedAt,
            int scanPriority,
            int sourceOrder
    ) {
        this.payload = payload;
        this.chapterKey = chapterKey;
        this.provider = provider;
        this.providerName = providerName;
        this.uploadedAt = uploadedAt;
        this.scanPriority = scanPriority;
        this.sourceOrder = sourceOrder;
    }

    public Object getPayload() { return payload; }
    public String getChapterKey() { return chapterKey; }
    public String getProvider() { return provider; }
    public String getProviderName() { return providerName; }
    public Long getUploadedAt() { return uploadedAt; }
    public int getScanPriority() { return scanPriority; }
    public int getSourceOrder() { return sourceOrder; }
}
