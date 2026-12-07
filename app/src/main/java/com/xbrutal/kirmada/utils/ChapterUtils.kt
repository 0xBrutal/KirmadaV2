package com.xbrutal.kirmada.utils

import com.xbrutal.core.Manga.MangaChapter

object ChapterUtils {

    /**
     * Parses a chapter number from a title string.
     * Handles formats like "Chapter 118", "Ch. 118.5", "118", etc.
     * Returns null for announcements or unparseable titles.
     */
    fun parseChapterNumber(title: String): Double? {
        if (title.isBlank()) return null

        // Primary regex: Look for explicit chapter indicators
        val primaryRegex = Regex("""(?i)(?:chapter|ch|c)\.?\s*(\d+(?:\.\d+)?)""")
        primaryRegex.find(title)?.groupValues?.get(1)?.toDoubleOrNull()?.let { return it }

        // Secondary regex: Lone number at word boundaries
        // Only use this if the title doesn't contain common announcement keywords
        val lowerTitle = title.lowercase()
        val isAnnouncement = lowerTitle.contains("announcement") ||
                lowerTitle.contains("notice") ||
                lowerTitle.contains("hiatus") ||
                lowerTitle.contains("disclaimer")

        if (!isAnnouncement) {
            val loneNumRegex = Regex("""\b(\d+(?:\.\d+)?)\b""")
            return loneNumRegex.find(title)?.groupValues?.get(1)?.toDoubleOrNull()
        }

        return null
    }

    /**
     * Finds the next unique chapter by number.
     * Skips duplicate scans of the same chapter and non-numeric entries.
     */
    fun findNextChapter(
        chapters: List<MangaChapter>?,
        currentUrl: String,
        currentTitle: String
    ): MangaChapter? {
        if (chapters.isNullOrEmpty()) return null

        val currentIndex = chapters.indexOfFirst { it.url == currentUrl || it.title == currentTitle }
        val currentChapter = chapters.getOrNull(currentIndex)

        // Determine current numeric value
        val currentNum = currentChapter?.let { parseChapterNumber(it.title) }
            ?: parseChapterNumber(currentTitle)

        // If we can't determine current number, fall back to linear next
        if (currentNum == null) {
            return if (currentIndex >= 0 && currentIndex + 1 < chapters.size) {
                chapters[currentIndex + 1]
            } else null
        }

        // Find ALL chapters with a strictly higher number
        val candidates = chapters.mapNotNull { ch ->
            val num = parseChapterNumber(ch.title)
            if (num != null && num > currentNum) ch to num else null
        }

        if (candidates.isEmpty()) {
            // No higher numbered chapter found; fallback to linear next
            return if (currentIndex >= 0 && currentIndex + 1 < chapters.size) {
                chapters[currentIndex + 1]
            } else null
        }

        // Get the minimum next number (e.g., if current=118, find 119 even if 120 exists)
        val minNextNum = candidates.minOf { it.second }
        val nextChapters = candidates.filter { it.second == minNextNum }.map { it.first }

        // Prefer same provider/scanlator for consistency, otherwise take first available
        val currentProvider = currentChapter?.provider
        return nextChapters.firstOrNull { it.provider == currentProvider }
            ?: nextChapters.firstOrNull()
    }

    /**
     * Finds the previous unique chapter by number.
     * Skips duplicate scans of the same chapter and non-numeric entries.
     */
    fun findPreviousChapter(
        chapters: List<MangaChapter>?,
        currentUrl: String,
        currentTitle: String
    ): MangaChapter? {
        if (chapters.isNullOrEmpty()) return null

        val currentIndex = chapters.indexOfFirst { it.url == currentUrl || it.title == currentTitle }
        val currentChapter = chapters.getOrNull(currentIndex)

        val currentNum = currentChapter?.let { parseChapterNumber(it.title) }
            ?: parseChapterNumber(currentTitle)

        if (currentNum == null) {
            return if (currentIndex > 0) chapters[currentIndex - 1] else null
        }

        // Find ALL chapters with a strictly lower number
        val candidates = chapters.mapNotNull { ch ->
            val num = parseChapterNumber(ch.title)
            if (num != null && num < currentNum) ch to num else null
        }

        if (candidates.isEmpty()) {
            return if (currentIndex > 0) chapters[currentIndex - 1] else null
        }

        // Get the maximum previous number
        val maxPrevNum = candidates.maxOf { it.second }
        val prevChapters = candidates.filter { it.second == maxPrevNum }.map { it.first }

        val currentProvider = currentChapter?.provider
        return prevChapters.firstOrNull { it.provider == currentProvider }
            ?: prevChapters.firstOrNull()
    }
}