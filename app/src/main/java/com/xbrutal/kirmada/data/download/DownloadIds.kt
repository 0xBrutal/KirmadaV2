package com.xbrutal.kirmada.data.download

import com.xbrutal.kirmada.utils.ChapterUtils
import java.security.MessageDigest

object DownloadIds {
    fun rawMangaId(mangaId: String): String {
        val clean = mangaId.removePrefix("offline:")
        return if (clean.contains(":")) clean.substringAfter(":") else clean
    }

    fun offlineMangaId(source: String, mangaId: String): String {
        val raw = rawMangaId(mangaId)
        return "offline:$source:$raw"
    }

    fun mangaKey(source: String, mangaId: String): String = "$source:${rawMangaId(mangaId)}"

    /**
     * One local version per chapter, independent of which scan is selected.
     * Switching scans replaces the chapter rather than creating duplicates.
     */
    fun chapterId(mangaKey: String, chapterNumber: Double?, title: String, url: String): String {
        val key = chapterNumber?.let { "n:${normalizeNumber(it)}" }
            ?: "u:${sha1(url.ifBlank { title })}"
        return "$mangaKey:$key"
    }

    fun chapterKey(chapterNumber: Double?, title: String, url: String): String {
        return chapterNumber?.let { "n:${normalizeNumber(it)}" } ?: "u:${sha1(url.ifBlank { title })}"
    }

    fun chapterKeyFromTitle(title: String, url: String): String {
        val number = ChapterUtils.parseChapterNumber(title)
        return chapterKey(number, title, url)
    }

    fun normalizeNumber(number: Double): String {
        val asLong = number.toLong()
        return if (number == asLong.toDouble()) asLong.toString() else number.toString()
    }

    fun fileSafe(value: String): String {
        return value.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
    }

    fun sha1(value: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }
}
