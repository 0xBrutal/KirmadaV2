package com.xbrutal.core.Manga.Scrapper;

import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.PageListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;

import java.util.List;

public interface BaseScrapper {
    void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener);
    void onHomePage(List<String> genres, boolean isNSFW, ResultListener listener);
    void onSearchResult(String text, boolean isNSFW, ResultListener listener);
    void onMangaDetails(Manga manga, DetailsListener listener);
    void onPages(Manga manga, String chUrl, PageListener listener);
}