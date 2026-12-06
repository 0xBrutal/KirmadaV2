package com.xbrutal.core.Manga.Utils;

import com.xbrutal.core.Manga.MangaType;

import java.util.Locale;

public class Validator {
    public static MangaType parseType(String text) {
        try {
            return MangaType.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            return MangaType.MANHWA;
        }
    }
}