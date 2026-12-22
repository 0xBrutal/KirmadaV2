package com.xbrutal.kirmada.data.download

import com.xbrutal.core.Download.DownloadException
import com.xbrutal.core.Download.DownloadJob
import com.xbrutal.core.Download.DownloadResolver
import com.xbrutal.core.Download.DownloadUnit
import com.xbrutal.core.Manga.Listener.PageListener
import com.xbrutal.core.Manga.Manga
import com.xbrutal.core.Manga.MangaType
import com.xbrutal.core.Utils.CloudflareChallengeException
import com.xbrutal.kirmada.utils.ScrapperFactory
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Bridges the callback scraper API to the generic download engine. Image
 * chapters become binary page units; novel paragraphs become inline or remote
 * text units.
 */
class MangaDownloadResolver(private val repository: DownloadRepository) : DownloadResolver {
    override fun resolve(job: DownloadJob, callback: DownloadResolver.Callback) {
        try {
            val entity = runBlocking { repository.getMangaEntity(job.groupId) }
            if (entity == null) {
                callback.onError(DownloadException(
                    DownloadException.Type.SOURCE,
                    "Downloaded manga metadata is missing"
                ))
                return
            }
            val manga = repository.offlineManga(entity)
            manga.isOFFLINE = false
            val finished = AtomicBoolean(false)

            ScrapperFactory.getScrapper(manga.src).onPages(manga, job.chapterUrl, object : PageListener {
                override fun onPages(pages: MutableMap<Int, String>?) {
                    if (!finished.compareAndSet(false, true)) return
                    try {
                        val units = toUnits(manga, pages.orEmpty())
                        if (units.isEmpty()) {
                            callback.onError(DownloadException(
                                DownloadException.Type.SOURCE,
                                "No pages were returned for this chapter"
                            ))
                        } else {
                            callback.onResolved(units)
                        }
                    } catch (error: DownloadException) {
                        callback.onError(error)
                    } catch (error: Exception) {
                        callback.onError(DownloadException(
                            DownloadException.Type.SOURCE,
                            error.message ?: "Could not read chapter pages",
                            error
                        ))
                    }
                }

                override fun onError(errorMessage: String?) {
                    if (!finished.compareAndSet(false, true)) return
                    callback.onError(DownloadException(
                        DownloadException.Type.NETWORK,
                        errorMessage?.takeIf { it.isNotBlank() } ?: "Could not fetch chapter pages"
                    ))
                }

                override fun onCloudflareChallenge(challenge: CloudflareChallengeException) {
                    if (!finished.compareAndSet(false, true)) return
                    callback.onError(DownloadException(
                        DownloadException.Type.VERIFICATION,
                        "Verification is required for this source",
                        challenge.url,
                        challenge
                    ))
                }
            })
        } catch (challenge: CloudflareChallengeException) {
            callback.onError(DownloadException(
                DownloadException.Type.VERIFICATION,
                "Verification is required for this source",
                challenge.url,
                challenge
            ))
        } catch (error: Exception) {
            callback.onError(DownloadException(
                DownloadException.Type.SOURCE,
                error.message ?: "Could not start chapter resolution",
                error
            ))
        }
    }

    private fun toUnits(manga: Manga, pages: Map<Int, String>): List<DownloadUnit> {
        val entries = pages.entries.sortedBy { it.key }
        val novel = manga.type == MangaType.NOVEL
        val units = ArrayList<DownloadUnit>()
        var pageNumber = 0
        for ((_, value) in entries) {
            if (value.isEmpty()) continue
            pageNumber++
            if (novel) {
                val trimmed = value.trim()
                if (isHttpUrl(trimmed)) {
                    units.add(DownloadUnit.remote(pageNumber, trimmed, DownloadUnit.Kind.TEXT))
                } else {
                    units.add(DownloadUnit.inlineText(pageNumber, value))
                }
            } else {
                val url = resolveUrl(value, manga.url)
                    ?: throw DownloadException(
                        DownloadException.Type.SOURCE,
                        "Page $pageNumber has an unsupported URL"
                    )
                units.add(DownloadUnit.remote(pageNumber, url, DownloadUnit.Kind.IMAGE))
            }
        }
        return units
    }

    private fun isHttpUrl(value: String): Boolean =
        (value.startsWith("http://") || value.startsWith("https://")) && !value.contains(" ")

    private fun resolveUrl(raw: String, mangaUrl: String): String? {
        val value = raw.trim()
        if (isHttpUrl(value)) return value
        if (value.startsWith("//")) return "https:$value"
        if (value.startsWith("/")) {
            val base = mangaUrl.toHttpUrlOrNull() ?: return null
            return "${base.scheme}://${base.host}:${base.port}$value"
        }
        return null
    }
}
