package com.xbrutal.core.Download;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Chooses one scan per chapter for a batch. Ranking is per chapter: the newest
 * upload wins, then an explicit source priority, then the later entry in the
 * source's listing. The latter keeps the behavior deterministic on sources
 * that do not publish upload dates.
 */
public final class SourceSelector {
    private static final Comparator<SourceCandidate> NEWEST_FIRST =
            Comparator.comparing((SourceCandidate c) -> c.getUploadedAt() == null ? Long.MIN_VALUE : c.getUploadedAt())
                    .thenComparingInt(SourceCandidate::getScanPriority)
                    .thenComparingInt(SourceCandidate::getSourceOrder);

    private SourceSelector() {}

    public static Map<String, SourceCandidate> selectNewestPerChapter(List<SourceCandidate> candidates) {
        Map<String, SourceCandidate> selected = new LinkedHashMap<>();
        for (SourceCandidate candidate : candidates) {
            String key = candidate.getChapterKey();
            SourceCandidate current = selected.get(key);
            if (current == null || NEWEST_FIRST.compare(candidate, current) > 0) {
                selected.put(key, candidate);
            }
        }
        return selected;
    }

    public static List<SourceCandidate> candidatesForChapter(
            List<SourceCandidate> candidates,
            String chapterKey
    ) {
        List<SourceCandidate> result = new ArrayList<>();
        for (SourceCandidate candidate : candidates) {
            if (candidate.getChapterKey().equals(chapterKey)) result.add(candidate);
        }
        result.sort(NEWEST_FIRST.reversed());
        return result;
    }
}
