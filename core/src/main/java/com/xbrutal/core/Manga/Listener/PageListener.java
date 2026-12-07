package com.xbrutal.core.Manga.Listener;

import java.util.Map;

public interface PageListener {
    void onPages(Map<Integer, String> pages);
    void onError(String errorMessage);
}
