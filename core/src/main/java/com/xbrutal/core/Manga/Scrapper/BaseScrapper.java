package com.xbrutal.core.Manga.Scrapper;

import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.PageListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.MangaGenre;

import java.util.List;

public interface BaseScrapper {
    /* MUST DO*/

    /*
     These functions must implement the constructor, NSFW, offline, type, rating for appropriate working overall.
     */
    void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener);
    void onHomePage(List<MangaGenre> genres, boolean isNSFW, ResultListener listener);
    void onSearchResult(String text, boolean isNSFW, ResultListener listener);

    //authors, scans, status, genres, chapters, description
    void onMangaDetails(Manga manga, DetailsListener listener);

    //just pages
    void onPages(Manga manga, String chUrl, PageListener listener);
}