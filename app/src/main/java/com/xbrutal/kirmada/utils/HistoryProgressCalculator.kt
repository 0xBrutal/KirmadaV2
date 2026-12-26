package com.xbrutal.kirmada.utils

import com.xbrutal.core.Manga.MangaChapter
import kotlin.math.ceil

data class ChapterSnapshot(
    val latestChapterNumber: Double?,
    val latestChapterTitle: String,
    val chaptersLeft: Int?
)

/**
 * Computes chapter counts using chapter numbers rather than raw list size so
 * duplicate scanlations and special/non-numeric entries do not skew the result.
 */
object HistoryProgressCalculator {

    fun chapterNumber(chapter: MangaChapter): Double? {
        return chapter.number.trim().toDoubleOrNull()
            ?: ChapterUtils.parseChapterNumber(chapter.title)
            ?: ChapterUtils.parseChapterNumber(chapter.number)
    }

    fun parseLastReadNumber(
        chapters: List<MangaChapter>?,
        lastReadTitle: String,
        lastReadUrl: String
    ): Double? {
        ChapterUtils.parseChapterNumber(lastReadTitle)?.let { return it }
        val matched = chapters?.firstOrNull {
            (lastReadUrl.isNotBlank() && it.url == lastReadUrl) ||
                (lastReadTitle.isNotBlank() && it.title == lastReadTitle)
        }
        return matched?.let { chapterNumber(it) }
    }

    fun fromChapters(
        chapters: List<MangaChapter>?,
        lastReadTitle: String,
        lastReadUrl: String
    ): ChapterSnapshot {
        if (chapters.isNullOrEmpty()) {
            return ChapterSnapshot(null, "", null)
        }

        val parsed = chapters.mapNotNull { chapter ->
            chapterNumber(chapter)?.let { chapter to it }
        }
        val latest = parsed.maxByOrNull { it.second }
        val latestNumber = latest?.second
        val latestTitle = latest?.first?.title?.takeIf { it.isNotBlank() }
            ?: chapters.firstOrNull()?.title.orEmpty()
        val lastReadNumber = parseLastReadNumber(chapters, lastReadTitle, lastReadUrl)

        val left = when {
            latestNumber != null && lastReadNumber != null -> {
                parsed.map { it.second }
                    .distinct()
                    .count { it > lastReadNumber + 1e-9 }
            }
            lastReadNumber != null -> null
            else -> {
                val matchesLatest = latest?.first?.let { ch ->
                    (lastReadUrl.isNotBlank() && ch.url == lastReadUrl) ||
                        (lastReadTitle.isNotBlank() && ch.title == lastReadTitle)
                } == true
                if (matchesLatest) 0 else null
            }
        }

        return ChapterSnapshot(latestNumber, latestTitle, left)
    }

    fun computeLeftFromLatest(
        latestNumber: Double?,
        lastReadTitle: String,
        lastReadUrl: String
    ): Int? {
        if (latestNumber == null) return null
        val lastReadNumber = ChapterUtils.parseChapterNumber(lastReadTitle) ?: return null
        return ceil(latestNumber - lastReadNumber)
            .toInt()
            .coerceAtLeast(0)
    }
}
