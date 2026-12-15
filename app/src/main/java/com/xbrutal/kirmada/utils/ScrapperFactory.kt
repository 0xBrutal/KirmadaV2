package com.xbrutal.kirmada.utils

import com.xbrutal.core.Manga.Scrapper.Atsu
import com.xbrutal.core.Manga.Scrapper.BaseScrapper
import com.xbrutal.core.Manga.Scrapper.Hentai20
import com.xbrutal.core.Manga.Scrapper.MangaDot
import com.xbrutal.core.Manga.Scrapper.Manhwa18
import com.xbrutal.core.Manga.Sources

object ScrapperFactory {
    fun getScrapper(source: Sources?): BaseScrapper {
        return when (source) {
            Sources.MANGADOT -> MangaDot()
            Sources.MANHWA18 -> Manhwa18()
            Sources.HENTAI20 -> Hentai20()
            else -> Atsu()
        }
    }
}
