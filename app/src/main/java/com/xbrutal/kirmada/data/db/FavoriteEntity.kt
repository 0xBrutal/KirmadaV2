package com.xbrutal.kirmada.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaType
import com.xbrutal.core.Manga.MangaSources

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val url: String,
    val coverUrl: String?,
    val src: String,
    val isNSFW: Boolean = false,
    val isOFFLINE: Boolean = false,
    val type: String? = null,
    val rating: Float? = null,
    val addedAt: Long = System.currentTimeMillis()
)

fun FavoriteEntity.toManga(): Manga {
    val sourceEnum = try {
        MangaSources.valueOf(src)
    } catch (_: Exception) {
        MangaSources.ATSU
    }
    val manga = Manga(id, title, url, coverUrl ?: "", sourceEnum)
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

fun Manga.toFavoriteEntity(addedAt: Long = System.currentTimeMillis()): FavoriteEntity {
    return FavoriteEntity(
        id = id,
        title = title,
        url = url,
        coverUrl = coverUrl,
        src = src.name,
        isNSFW = isNSFW,
        isOFFLINE = isOFFLINE,
        type = type?.name,
        rating = if (rating > 0f) rating else null,
        addedAt = addedAt
    )
}
