package com.xbrutal.core.Manga.Scrapper;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.PageListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.MangaGenre;
import com.xbrutal.core.Manga.MangaSources;
import com.xbrutal.core.Manga.Utils.ComixTokenHelper;
import com.xbrutal.core.Manga.Utils.Validator;
import com.xbrutal.core.Utils.CloudflareChallengeException;
import com.xbrutal.core.Utils.NetworkHelper;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class Comix implements BaseScrapper {

    private static final ExecutorService threads = Executors.newFixedThreadPool(5);
    private static final String baseUrl = "https://comix.st";

    @Override
    public void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try {
                List<Manga> mangas = new ArrayList<>();

                String selector = isUpdates ? "chapter_updated_at" : "views_7d";
                /*String url = baseUrl + "/api/v1";
                String rawUrl = "/manga?order[" + selector + "]=desc&page=1&limit=28&types[]=manga&types[]=manhwa&types[]=manhua&types[]=other";
                rawUrl += isNSFW ? "&content_rating[]=safe&content_rating[]=suggestive&content_rating[]=erotica&content_rating[]=pornographic" : "&content_rating[]=safe";
                url += rawUrl + ComixTokenHelper.generateToken(rawUrl);
                */

                //https://comix.st/api/v1/manga?order%5Bchapter_updated_at%5D=desc&page=1&limit=28&content_rating%5B%5D=safe&_=s3e~GGxeROTI2odrETbT
                String url = "https://comix.st/api/v1/manga?order%5Bchapter_updated_at%5D=desc&page=1&limit=28&content_rating%5B%5D=safe" + ComixTokenHelper.generateToken("/manga?order%5Bchapter_updated_at%5D=desc&page=1&limit=28&content_rating%5B%5D=safe");
                String json = NetworkHelper.getResponseJson(url);

                JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = obj.get("result").getAsJsonObject().get("items").getAsJsonArray();

                for(int i = 0; i < items.size(); i++){
                    JsonObject item = items.get(i).getAsJsonObject();

                    String id = item.get("hid").getAsString();
                    String title = item.get("title").getAsString();
                    String itemUrl = baseUrl + item.get("url").getAsString();
                    String coverUrl = item.get("poster").getAsJsonObject().get("medium").getAsString();

                    Manga manga = new Manga(id, title, itemUrl, coverUrl, MangaSources.COMIX);

                    String type = item.get("type").getAsString();
                    String contentRating = item.get("contentRating").getAsString();
                    float rating = item.get("ratedAvg").getAsFloat();

                    manga.setOFFLINE(false);
                    manga.setType(Validator.parseType(type));
                    manga.setNSFW(!contentRating.equals("safe"));
                    manga.setRating(rating);

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.COMIX);
                } else {
                    listener.onError(e.getMessage(), MangaSources.COMIX);
                }
            }
        });
    }

    @Override
    public void onHomePage(List<MangaGenre> genres, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try {
                List<Manga> mangas = new ArrayList<>();

                String url = genreUrlBuilder(genres);

                // TODO: Parse json = NetworkHelper.getResponseJson(url);

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.COMIX);
                } else {
                    listener.onError(e.getMessage(), MangaSources.COMIX);
                }
            }
        });
    }

    @Override
    public void onSearchResult(String text, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try {
                List<Manga> mangas = new ArrayList<>();

                String url = baseUrl + "/api/v1/manga?search=" + URLEncoder.encode(text, StandardCharsets.UTF_8);

                // TODO: Parse json = NetworkHelper.getResponseJson(url);

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.COMIX);
                } else {
                    listener.onError(e.getMessage(), MangaSources.COMIX);
                }
            }
        });
    }

    @Override
    public void onMangaDetails(Manga manga, DetailsListener listener) {
        threads.execute(() -> {
            try {
                // TODO: Write your Comix details & chapters parsing logic here

            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe);
                } else {
                    listener.onError(e.getMessage());
                }
            }
        });
    }

    @Override
    public void onPages(Manga manga, String chUrl, PageListener listener) {
        threads.execute(() -> {
            try {
                // TODO: Write your Comix chapter pages / images parsing logic here

            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe);
                } else {
                    listener.onError(e.getMessage());
                }
            }
        });
    }

    public String genreUrlBuilder(List<MangaGenre> genres) {
        String url = baseUrl + "/api/v1/manga";

        String genreFilter = genres.stream()
                .map(MangaGenre::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.joining(","));

        return url + "?genres=" + URLEncoder.encode(genreFilter, StandardCharsets.UTF_8);
    }
}
