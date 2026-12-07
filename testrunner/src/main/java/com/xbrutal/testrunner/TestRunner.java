package com.xbrutal.testrunner;

import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.Scrapper.Atsu;
import com.xbrutal.core.Manga.Sources;

import java.util.List;

public class TestRunner {
    static void main(String[] args) {
        Atsu atsu = new Atsu();
        System.out.println("Calling Atsu.onHomePage for debugging...");

        DetailsListener l = new DetailsListener() {
            @Override
            public void onError(String errorMessage) {
                System.err.println("Error: " + errorMessage);
            }
        };

        atsu.onHomePage(false, false, new ResultListener() {
            @Override
            public void onMangas(List<Manga> mangas) {
                System.out.println("Success! Fetched " + mangas.size() + " mangas:");
                atsu.onMangaDetails(mangas.get(0), l);
            }

            @Override
            public void onError(String errorMessage, Sources src) {
                System.err.println("Error from source " + src + ": " + errorMessage);
            }
        });

        // Wait for async execution thread
        try {
            Thread.sleep(5000);
        } catch (InterruptedException ignored) {}
    }
}
