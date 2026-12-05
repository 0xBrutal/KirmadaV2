package com.xbrutal.core.Manga.Listener;

import com.xbrutal.core.Manga.Manga;

public interface DetailsListener {
    void onDetails(Manga manga);
    void onError(String errorMessage);
}