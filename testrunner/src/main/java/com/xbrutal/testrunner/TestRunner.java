package com.xbrutal.testrunner;

import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.Scrapper.Atsu;
import com.xbrutal.core.Manga.Scrapper.BaseScrapper;
import com.xbrutal.core.Manga.Scrapper.MangaDot;
import com.xbrutal.core.Manga.Sources;

import java.util.List;

public class TestRunner {
    static void main() {
        BaseScrapper src = new MangaDot();
        System.out.println("Attaching debugger.... ");

        DetailsListener l = errorMessage -> System.err.println("Error: " + errorMessage);
        src.onMangaDetails(new Manga("69", "Test", "https://mangadot.net/manga/72808", "https://mangadot.net/manga/72808", Sources.MANGADOT), l);

        /*src.onHomePage(false, false, new ResultListener() {
            @Override
            public void onMangas(List<Manga> mangas) {
                System.out.println("Success! Fetched " + mangas.size() + " mangas:");
                src.onMangaDetails(mangas.get(0), l);
            }

            @Override
            public void onError(String errorMessage, Sources src) {
                System.err.println("Error from source " + src + ": " + errorMessage);
            }
        });*/

        // Wait for async execution thread
        try {
            Thread.sleep(5000);
        } catch (InterruptedException ignored) {}
    }
}
