package com.xbrutal.kirmada.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaType
import com.xbrutal.core.Manga.MangaSources

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey
    val mangaId: String,
    val title: String,
    val url: String,
    val coverUrl: String?,
    val src: String,
    val isNSFW: Boolean = false,
    val isOFFLINE: Boolean = false,
    val type: String? = null,
    val rating: Float? = null,
    // History specific fields
    val lastReadTime: Long = System.currentTimeMillis(),
    val lastTotalChapters: Int = 0,
    val lastReadChapterTitle: String = "",
    val lastReadChapterUrl: String = "",
    val progress: Float = 0f
)

fun HistoryEntity.toManga(): Manga {
    val sourceEnum = try {
        MangaSources.valueOf(src)
    } catch (_: Exception) {
        MangaSources.ATSU
    }
    val effectiveId = if (isOFFLINE) {
        com.xbrutal.kirmada.data.download.DownloadIds.offlineMangaId(src, mangaId)
    } else {
        com.xbrutal.kirmada.data.download.DownloadIds.rawMangaId(mangaId)
    }
    val manga = Manga(effectiveId, title, url, coverUrl ?: "", sourceEnum)
    manga.isNSFW = isNSFW
    manga.isOFFLINE = isOFFLINE
    rating?.let { manga.setRating(it) }
    type?.let {
        try {
            manga.type = MangaType.valueOf(it)
        } catch (_: Exception) {}
    }
    return manga
}
