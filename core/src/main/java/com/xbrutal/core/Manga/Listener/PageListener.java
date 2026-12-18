package com.xbrutal.core.Manga.Listener;

import com.xbrutal.core.Utils.CloudflareChallengeException;

import java.util.Map;

public interface PageListener {
    void onPages(Map<Integer, String> pages);
    void onError(String errorMessage);

    default void onCloudflareChallenge(CloudflareChallengeException challenge) {
        onError(challenge.getMessage());
    }
}
