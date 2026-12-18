package com.xbrutal.core.Manga.Listener;

import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.Sources;
import com.xbrutal.core.Utils.CloudflareChallengeException;

import java.util.List;

public interface ResultListener {
    void onMangas(List<Manga> mangas);
    void onError(String errorMessage, Sources src);

    default void onCloudflareChallenge(CloudflareChallengeException challenge, Sources src) {
        onError(challenge.getMessage(), src);
    }
}
