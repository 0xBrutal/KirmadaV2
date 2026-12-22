package com.xbrutal.kirmada.data.download

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.xbrutal.core.Download.DownloadFileStore
import com.xbrutal.core.Download.DownloadJob
import com.xbrutal.core.Download.DownloadSnapshot
import com.xbrutal.core.Download.DownloadState
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaType
import com.xbrutal.core.Utils.Client
import com.xbrutal.kirmada.data.db.DownloadChapterEntity
import com.xbrutal.kirmada.data.db.DownloadDao
import com.xbrutal.kirmada.data.db.DownloadDatabase
import com.xbrutal.kirmada.data.db.DownloadedMangaEntity
import com.xbrutal.kirmada.data.db.MangaSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

data class LocalPages(
    val pages: Map<Int, String>,
    val isText: Boolean
)

class DownloadRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    val gson: Gson = Gson()
    val database: DownloadDatabase = DownloadDatabase.getInstance(appContext)
    val dao: DownloadDao = database.downloadDao()
    val store = DownloadFileStore(File(appContext.filesDir, "downloads/chapters"))
    private val coversDir = File(appContext.filesDir, "downloads/covers").apply { mkdirs() }

    val allManga: Flow<List<DownloadedMangaEntity>> = dao.observeAllManga()
    val allChapters: Flow<List<DownloadChapterEntity>> = dao.observeAllChapters()

    fun observeManga(mangaKey: String): Flow<DownloadedMangaEntity?> = dao.observeManga(mangaKey)
    fun observeChaptersForManga(mangaKey: String): Flow<List<DownloadChapterEntity>> =
        dao.observeChaptersForManga(mangaKey)

    suspend fun getMangaEntity(mangaKey: String): DownloadedMangaEntity? = dao.getManga(mangaKey)

    fun offlineManga(entity: DownloadedMangaEntity): Manga = entity.toManga(gson, offline = true)

    suspend fun ensureMangaSnapshot(manga: Manga): DownloadedMangaEntity {
        val key = DownloadIds.mangaKey(manga.src.name, manga.id)
        val now = System.currentTimeMillis()
        val existing = dao.getManga(key)
        val entity = DownloadedMangaEntity(
            mangaKey = key,
            mangaId = manga.id,
            title = manga.title,
            src = manga.src.name,
            coverUrl = manga.coverUrl,
            coverPath = existing?.coverPath,
            mangaJson = gson.toJson(MangaSnapshot.fromManga(manga)),
            addedAt = existing?.addedAt ?: now,
            updatedAt = now
        )
        dao.upsertManga(entity)
        return entity
    }

    suspend fun getCompletedChapter(mangaKey: String, chapterTitle: String, chapterUrl: String): DownloadChapterEntity? {
        if (chapterUrl.isNotBlank()) {
            dao.getCompletedChapterByUrl(mangaKey, chapterUrl)?.let { return it }
        }
        // The catalog URL can differ from the URL chosen when the chapter was
        // queued (for example after the site changed a chapter id). Fall back
        // to the stable chapter number.
        val wanted = DownloadIds.chapterKeyFromTitle(chapterTitle, chapterUrl)
        return dao.getChaptersSnapshot(mangaKey).firstOrNull {
            it.state == DownloadState.COMPLETED.name &&
                DownloadIds.chapterKeyFromTitle(it.chapterTitle, it.chapterUrl) == wanted
        }
    }

    suspend fun loadLocalPages(chapter: DownloadChapterEntity, isNovel: Boolean): LocalPages? =
        withContext(Dispatchers.IO) {
            if (chapter.state != DownloadState.COMPLETED.name) return@withContext null
            val files = store.listPageFiles(chapter.id)
            if (files.isEmpty()) return@withContext null
            if (chapter.pagesTotal > 0 && files.size < chapter.pagesTotal) return@withContext null
            val pages = LinkedHashMap<Int, String>()
            files.forEachIndexed { index, file ->
                if (isNovel) {
                    if (file.exists()) pages[index + 1] = file.readText()
                } else {
                    pages[index + 1] = Uri.fromFile(file).toString()
                }
            }
            if (pages.isEmpty()) null else LocalPages(pages, isNovel)
        }

    fun toCoreJob(entity: DownloadChapterEntity): DownloadJob = DownloadJob(
        entity.id,
        entity.mangaKey,
        entity.mangaTitle,
        entity.chapterTitle,
        entity.chapterUrl,
        entity.provider,
        entity.providerName,
        DownloadState.QUEUED,
        entity.createdAt
    )

    suspend fun applySnapshot(snapshot: DownloadSnapshot) {
        val existing = dao.getChapter(snapshot.id) ?: return
        val updated = existing.copy(
            chapterTitle = snapshot.chapterTitle,
            chapterUrl = snapshot.chapterUrl,
            provider = snapshot.provider,
            providerName = snapshot.providerName,
            state = snapshot.state.name,
            pagesTotal = snapshot.pagesTotal,
            pagesDone = snapshot.pagesDone,
            bytes = snapshot.bytes,
            error = snapshot.error,
            challengeUrl = snapshot.challengeUrl,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertChapter(updated)
    }

    suspend fun nextSessionId(): Long {
        return dao.currentRunnableSession()?.takeIf { it > 0L } ?: System.currentTimeMillis()
    }

    /**
     * Best-effort poster download. A missing poster never blocks chapters.
     */
    suspend fun downloadCoverIfNeeded(mangaKey: String, coverUrl: String?) = withContext(Dispatchers.IO) {
        val url = coverUrl?.takeIf { it.startsWith("http://") || it.startsWith("https://") } ?: return@withContext
        val current = dao.getManga(mangaKey) ?: return@withContext
        if (!current.coverPath.isNullOrBlank() && File(current.coverPath).exists()) return@withContext
        val file = File(coversDir, "${DownloadIds.fileSafe(mangaKey)}.img")
        val temp = File(coversDir, "${file.name}.part")
        try {
            val request = Request.Builder().url(url).build()
            Client.getHttpClient().newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.startsWith("text/") || contentType.contains("json")) return@withContext
                val body = response.body ?: return@withContext
                FileOutputStream(temp).use { output ->
                    body.byteStream().use { input -> input.copyTo(output) }
                    output.fd.sync()
                }
                if (temp.length() <= 0L) return@withContext
                try {
                    Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } catch (_: Exception) {
                    Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
                dao.updateCover(mangaKey, file.absolutePath, System.currentTimeMillis())
            }
        } catch (_: Exception) {
            // Ignore cover failures; chapter content remains usable.
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    fun deleteCover(coverPath: String?) {
        if (!coverPath.isNullOrBlank()) runCatching { File(coverPath).delete() }
    }

    suspend fun chapterKeyFor(manga: Manga, chapterTitle: String, chapterUrl: String): String =
        DownloadIds.chapterKeyFromTitle(chapterTitle, chapterUrl)

    companion object {
        @Volatile
        private var INSTANCE: DownloadRepository? = null

        fun get(context: Context): DownloadRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DownloadRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
