package com.xbrutal.core.Download;

/**
 * Lifecycle of a queued chapter download. The state is persisted by the host app
 * so a stopped process can restore and continue the same work.
 */
public enum DownloadState {
    QUEUED,
    RESOLVING,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    NEEDS_VERIFICATION
}
