package com.xbrutal.core.Download;

/**
 * One page or media file to store. A resolver normally returns remote files;
 * inline text lets text sources (for example novels) use the same engine
 * without pretending paragraphs are downloadable URLs.
 */
public final class DownloadUnit {
    public enum Kind {
        IMAGE,
        VIDEO,
        BINARY,
        TEXT,
        INLINE_TEXT
    }

    private final int index;
    private final Kind kind;
    private final String url;
    private final String inlineText;

    private DownloadUnit(int index, Kind kind, String url, String inlineText) {
        this.index = index;
        this.kind = kind;
        this.url = url;
        this.inlineText = inlineText;
    }

    public static DownloadUnit remote(int index, String url, Kind kind) {
        if (kind == Kind.INLINE_TEXT) {
            throw new IllegalArgumentException("Inline text must use DownloadUnit.inlineText");
        }
        return new DownloadUnit(index, kind, url, null);
    }

    public static DownloadUnit inlineText(int index, String text) {
        return new DownloadUnit(index, Kind.INLINE_TEXT, null, text);
    }

    public int getIndex() {
        return index;
    }

    public Kind getKind() {
        return kind;
    }

    public String getUrl() {
        return url;
    }

    public String getInlineText() {
        return inlineText;
    }

    public boolean isInline() {
        return kind == Kind.INLINE_TEXT;
    }
}
