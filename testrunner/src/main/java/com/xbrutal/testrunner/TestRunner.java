package com.xbrutal.testrunner;

import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.Scrapper.Atsu;
import com.xbrutal.core.Manga.Scrapper.BaseScrapper;
import com.xbrutal.core.Manga.Scrapper.Hentai20;
import com.xbrutal.core.Manga.Scrapper.Manhwa18;
import com.xbrutal.core.Manga.Sources;

import java.util.List;

public class TestRunner {
    static void main() {
        BaseScrapper src = new Hentai20();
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
            public void onError(String errorMessage, Sources src) {
                System.err.println("Error from source " + src + ": " + errorMessage);
            }
        };

        //src.onSearchResult("Secret Class", true, l1);

        //src.onPages(null, "https://hentai20.io/secret-class-chapter-232/", null);

        // Wait for async execution thread
        try {
            Thread.sleep(5000);
        } catch (InterruptedException ignored) {}
    }
}
