package com.xbrutal.testrunner;

import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.Scrapper.Atsu;
import com.xbrutal.core.Manga.Scrapper.BaseScrapper;
import com.xbrutal.core.Manga.MangaSources;
import com.xbrutal.core.Manga.Scrapper.Manhwa18;

import java.util.List;

public class TestRunner {
    static void main() {
        BaseScrapper src = new Manhwa18();
        System.out.println("Attaching debugger.... ");

        DetailsListener l = errorMessage -> System.err.println("Error: " + errorMessage);
        //src.onMangaDetails(new Manga("852", "Test", "https://mangadot.net/manga/852", "https://mangadot.net/manga/72808", Sources.MANGADOT), l);

        ResultListener l1 = new ResultListener() {
            @Override
            public void onMangas(List<Manga> mangas) {
                System.out.println("Success! Fetched " + mangas.size() + " mangas:");
                src.onMangaDetails(mangas.getFirst(), l);
            }

            @Override
            public void onError(String errorMessage, MangaSources src) {
                System.err.println("Error from source " + src + ": " + errorMessage);
            }
        };

        //src.onHomePage(false, true, l1);
        src.onSearchResult("One", true, l1);

        // Wait for async execution thread
        try {
            Thread.sleep(5000);
        } catch (InterruptedException ignored) {}
    }
}
