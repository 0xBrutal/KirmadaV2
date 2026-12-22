package com.xbrutal.core.Download;

import java.util.List;

/**
 * Media-specific adapter. The engine only needs the files that make up the
 * selected item; it does not know about manga, episodes or scrapers.
 *
 * Implementations may invoke the callback from any thread, exactly once.
 */
public interface DownloadResolver {
    void resolve(DownloadJob job, Callback callback);

    interface Callback {
        void onResolved(List<DownloadUnit> units);

        void onError(DownloadException error);
    }
}
