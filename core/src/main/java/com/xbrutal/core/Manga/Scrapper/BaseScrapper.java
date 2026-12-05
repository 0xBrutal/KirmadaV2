package com.xbrutal.core.Manga.Scrapper;

import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;

public interface BaseScrapper {
    void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener);
    void onSearchResult(String text, boolean isNSFW, ResultListener listener);
    void onMangaDetails(Manga manga, DetailsListener listener);
    void onPages(String chUrl);//TODO: make a listener
}