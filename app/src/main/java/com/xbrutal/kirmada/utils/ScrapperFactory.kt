package com.xbrutal.kirmada.utils

import com.xbrutal.core.Manga.Scrapper.Atsu
import com.xbrutal.core.Manga.Scrapper.BaseScrapper
import com.xbrutal.core.Manga.Scrapper.Hentai20
import com.xbrutal.core.Manga.Scrapper.MangaDot
import com.xbrutal.core.Manga.Scrapper.Manhwa18
import com.xbrutal.core.Manga.MangaSources
import com.xbrutal.core.Manga.Scrapper.MangaBall

object ScrapperFactory {
    fun getScrapper(source: MangaSources?): BaseScrapper {
        return when (source) {
            MangaSources.MANGADOT -> MangaDot()
            MangaSources.MANHWA18 -> Manhwa18()
            MangaSources.HENTAI20 -> Hentai20()
            MangaSources.MANGABALL -> MangaBall()
            else -> Atsu()
        }
    }
}
