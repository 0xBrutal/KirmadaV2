package com.xbrutal.core.Manga.Scrapper;

import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.Sources;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Atsu implements BaseScrapper{

    private static final ExecutorService threads = Executors.newFixedThreadPool(3);

    @Override
    public void onHomePage(ResultListener listener) {
       threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                //WORK

                listener.onMangas(mangas);
            } catch (Exception e) {
                listener.onError(e.getMessage(), Sources.ATSU);
            }
        });
    }

    @Override
    public void onSearchResult(String text, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                //WORK

                listener.onMangas(mangas);
            } catch (Exception e) {
                listener.onError(e.getMessage(), Sources.ATSU);
            }
        });
    }

    @Override
    public void onMangaDetails(Manga manga, DetailsListener listener) {
        threads.execute(() -> {
            try{
                //TODO
            } catch (Exception e) {
                listener.onError(e.getMessage());
            }
        });
    }

    @Override
    public void onPages(String chUrl) {
        threads.execute(() -> {
            try{
                //TODO
            } catch (Exception e) {
                //TODO: Make Listener
            }
        });
    }
}