package com.xbrutal.core.Manga.Listener;

import com.xbrutal.core.Utils.CloudflareChallengeException;

public interface DetailsListener {
    void onError(String errorMessage);

    default void onCloudflareChallenge(CloudflareChallengeException challenge) {
        onError(challenge.getMessage());
    }
}
