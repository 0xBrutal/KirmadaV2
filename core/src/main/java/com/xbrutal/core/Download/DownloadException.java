package com.xbrutal.core.Download;

/**
 * A classified download failure. The classification lets the UI decide whether
 * to retry automatically, ask for free space, or send the user to verification.
 */
public class DownloadException extends Exception {
    public enum Type {
        NETWORK,
        VERIFICATION,
        NOT_FOUND,
        STORAGE,
        SOURCE,
        UNKNOWN
    }

    private final Type type;
    private final String challengeUrl;

    public DownloadException(Type type, String message) {
        this(type, message, null, null);
    }

    public DownloadException(Type type, String message, Throwable cause) {
        this(type, message, null, cause);
    }

    public DownloadException(Type type, String message, String challengeUrl, Throwable cause) {
        super(message, cause);
        this.type = type;
        this.challengeUrl = challengeUrl;
    }

    public Type getType() {
        return type;
    }

    public String getChallengeUrl() {
        return challengeUrl;
    }

    public boolean isRetryable() {
        return type == Type.NETWORK;
    }
}
