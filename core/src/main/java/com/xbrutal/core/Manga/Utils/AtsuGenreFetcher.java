package com.xbrutal.core.Manga.Utils;

import java.util.Locale;
import java.util.Map;

public final class AtsuGenreFetcher {

    private AtsuGenreFetcher() {}

    public static final int ACTION = 39;
    public static final int ADULT = 46;
    public static final int ADVENTURE = 37;
    public static final int BOYS_LOVE = 180;
    public static final int COMEDY = 6;
    public static final int DRAMA = 31;
    public static final int FANTASY = 36;
    public static final int GIRLS_LOVE = 4;
    public static final int HENTAI = 10;
    public static final int HISTORICAL = 45;
    public static final int HORROR = 44;
    public static final int MARTIAL_ARTS = 29;
    public static final int MYSTERY = 32;
    public static final int PSYCHOLOGICAL = 18;
    public static final int ROMANCE = 9;
    public static final int SCI_FI = 1;
    public static final int SLICE_OF_LIFE = 7;
    public static final int SMUT = 41;
    public static final int SUPERNATURAL = 22;
    public static final int THRILLER = 19;
    public static final int TRAGEDY = 5;

    private static final Map<String, Integer> LOOKUP = Map.ofEntries(
            Map.entry("action", ACTION),
            Map.entry("adult", ADULT),
            Map.entry("adventure", ADVENTURE),
            Map.entry("boys love", BOYS_LOVE),
            Map.entry("comedy", COMEDY),
            Map.entry("drama", DRAMA),
            Map.entry("fantasy", FANTASY),
            Map.entry("girls love", GIRLS_LOVE),
            Map.entry("hentai", HENTAI),
            Map.entry("historical", HISTORICAL),
            Map.entry("horror", HORROR),
            Map.entry("martial arts", MARTIAL_ARTS),
            Map.entry("mystery", MYSTERY),
            Map.entry("psychological", PSYCHOLOGICAL),
            Map.entry("romance", ROMANCE),
            Map.entry("sci-fi", SCI_FI),
            Map.entry("slice of life", SLICE_OF_LIFE),
            Map.entry("smut", SMUT),
            Map.entry("supernatural", SUPERNATURAL),
            Map.entry("thriller", THRILLER),
            Map.entry("tragedy", TRAGEDY)
    );

    public static Integer getId(String name) {
        if (name == null) return null;
        return LOOKUP.get(name.trim().toLowerCase(Locale.ROOT));
    }
}
