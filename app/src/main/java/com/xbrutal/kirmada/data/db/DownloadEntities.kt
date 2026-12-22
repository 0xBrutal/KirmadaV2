package com.xbrutal.kirmada.data.db

import android.net.Uri
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaChapter
import com.xbrutal.core.Manga.MangaGenre
import com.xbrutal.core.Manga.MangaSources
import com.xbrutal.core.Manga.MangaStatus
import com.xbrutal.core.Manga.MangaType
import java.io.File

/**
 * Source-independent metadata snapshot. It is copied at download time and is
 * not tied to history (history continues to own "where I stopped reading").
 */
data class MangaSnapshot(
    val id: String,
    val title: String,
    val url: String,
    val coverUrl: String?,
    val src: String,
    val isNSFW: Boolean,
    val type: String?,
    val status: String?,
    val description: String?,
    val authors: List<String>,
    val genres: List<MangaGenre>,
    val scanlators: Map<String, String>,
    val rating: Float,
    val chapters: List<MangaChapter>
) {
    fun toManga(): Manga {
        val source = runCatching { MangaSources.valueOf(src) }.getOrDefault(MangaSources.ATSU)
        val manga = Manga(id, title, url, coverUrl.orEmpty(), source)
        manga.isNSFW = isNSFW
        type?.let { runCatching { manga.type = MangaType.valueOf(it) } }
        status?.let { runCatching { manga.status = MangaStatus.valueOf(it) } }
        manga.description = description
        manga.author = authors
        manga.genres = genres
        manga.scanlators = scanlators
        manga.rating = rating
        manga.chapters = chapters
        return manga
    }

    companion object {
        fun fromManga(manga: Manga): MangaSnapshot = MangaSnapshot(
            id = manga.id,
            title = manga.title,
            url = manga.url,
            coverUrl = manga.coverUrl,
            src = manga.src.name,
            isNSFW = manga.isNSFW,
            type = manga.type?.name,
            status = manga.status?.name,
            description = manga.description,
            authors = manga.author.orEmpty(),
            genres = manga.genres.orEmpty(),
            scanlators = manga.scanlators.orEmpty(),
            rating = manga.rating,
            chapters = manga.chapters.orEmpty()
        )
    }
}

@Entity(tableName = "downloaded_manga")
data class DownloadedMangaEntity(
    @PrimaryKey val mangaKey: String,
    val mangaId: String,
    val title: String,
    val src: String,
    val coverUrl: String?,
    val coverPath: String? = null,
    val mangaJson: String,
    val addedAt: Long,
    val updatedAt: Long
) {
    fun toManga(gson: Gson, offline: Boolean, completedChapters: List<DownloadChapterEntity>? = null): Manga {
        val snapshot = runCatching { gson.fromJson(mangaJson, MangaSnapshot::class.java) }.getOrNull()
        val base = snapshot?.toManga() ?: Manga(
            mangaId,
            title,
            "",
            coverUrl.orEmpty(),
            runCatching { MangaSources.valueOf(src) }.getOrDefault(MangaSources.ATSU)
        )
        val effectiveId = if (offline) {
            com.xbrutal.kirmada.data.download.DownloadIds.offlineMangaId(base.src.name, base.id)
        } else {
            com.xbrutal.kirmada.data.download.DownloadIds.rawMangaId(base.id)
        }
        val effectiveTitle = if (offline && !base.title.endsWith("(Offline)")) "${base.title} (Offline)" else base.title
        val localCover = coverPath?.takeIf { it.isNotBlank() && File(it).exists() }
        val cover = if (localCover != null) Uri.fromFile(File(localCover)).toString() else base.coverUrl

        val manga = Manga(effectiveId, effectiveTitle, base.url, cover, base.src).also { copy ->
            copy.isNSFW = base.isNSFW
            copy.type = base.type
            copy.status = base.status
            copy.description = base.description
            copy.author = base.author
            copy.genres = base.genres
            copy.scanlators = base.scanlators
            copy.rating = base.rating
            copy.chapters = base.chapters
        }
        manga.isOFFLINE = offline
        if (completedChapters != null) {
            val completedUrls = completedChapters.map { it.chapterUrl }.toSet()
            val completedKeys = completedChapters.map { com.xbrutal.kirmada.data.download.DownloadIds.chapterKeyFromTitle(it.chapterTitle, it.chapterUrl) }.toSet()
            val filtered = manga.chapters?.filter { ch ->
                ch.url in completedUrls || com.xbrutal.kirmada.data.download.DownloadIds.chapterKeyFromTitle(ch.title, ch.url) in completedKeys
            }
            val finalChapters = if (!filtered.isNullOrEmpty()) {
                filtered
            } else {
                completedChapters.map { c ->
                    MangaChapter(c.chapterTitle, c.provider, c.chapterTitle, c.chapterUrl)
                }
            }
            manga.chapters = finalChapters
        }
        return manga
    }
}

@Entity(
    tableName = "download_chapters",
    indices = [
        Index(value = ["mangaKey"]),
        Index(value = ["mangaKey", "chapterUrl"])
    ]
)
data class DownloadChapterEntity(
    @PrimaryKey val id: String,
    val mangaKey: String,
    val mangaId: String,
    val src: String,
    val mangaTitle: String,
    val chapterTitle: String,
    val chapterUrl: String,
    val provider: String,
    val providerName: String,
    val state: String,
    val pagesTotal: Int = 0,
    val pagesDone: Int = 0,
    val bytes: Long = 0L,
    val error: String? = null,
    val challengeUrl: String? = null,
    val sessionId: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
