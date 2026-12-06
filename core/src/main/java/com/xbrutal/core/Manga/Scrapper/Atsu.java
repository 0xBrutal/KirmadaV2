package com.xbrutal.core.Manga.Scrapper;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.Sources;
import com.xbrutal.core.Manga.Utils.AtsuGenreFetcher;
import com.xbrutal.core.Manga.Utils.Validator;
import com.xbrutal.core.Utils.NetworkHelper;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class Atsu implements BaseScrapper{

    private static final ExecutorService threads = Executors.newFixedThreadPool(3);
    private static final String baseUrl = "https://atsu.moe";

    @Override
    public void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener) {
       threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();
                String url = baseUrl;
                url += isUpdates ? "/api/home2/hotUpdates?offset=0&limit=40&contentRatings=" : "/api/home2/popular?timeframe=daily&offset=0&limit=40&contentRatings=";
                url += isNSFW ? "Safe%2CPornographic%2CSuggestive%2CErotica" : "safe";

                String json = NetworkHelper.getResponseJson(url);
                JsonObject result = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = result.getAsJsonArray("items");
                for (int i = 0; i < items.size(); i++) {
                    JsonObject item = items.get(i).getAsJsonObject();
                    String id = item.get("id").getAsString();
                    String title = item.get("title").getAsString();
                    String itemUrl = baseUrl + "/manga/" + id;
                    String semiPoster = item.get("image").getAsString();
                    String poster = baseUrl + "/static/" + semiPoster;

                    Manga manga = new Manga(id, title, itemUrl, poster, Sources.ATSU);
                    manga.setOFFLINE(false);

                    boolean nsfwFlag = item.get("isAdult").getAsBoolean();
                    String type = item.get("type").getAsString();
                    float rate = item.has("mbRating") ? item.get("mbRating").getAsFloat() : 0f;

                    manga.setNSFW(nsfwFlag);
                    manga.setRating(rate);
                    manga.setType(Validator.parseType(type));

                    mangas.add(manga);
                }
                listener.onMangas(mangas);
            } catch (Exception e) {
                listener.onError(e.getMessage(), Sources.ATSU);
            }
        });
    }

    @Override
    public void onHomePage(List<String> genres, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                String url = genreUrlBuilder(genres, isNSFW);
                String json = NetworkHelper.getResponseJson(url);
                JsonObject result = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = result.getAsJsonArray("hits");
                for (int i = 0; i < items.size(); i++) {
                    JsonObject item = items.get(i).getAsJsonObject().get("document").getAsJsonObject();
                    String id = item.get("id").getAsString();
                    String title = item.get("title").getAsString();
                    String itemUrl = baseUrl + "/manga/" + id;
                    String semiPoster = item.get("poster").getAsString();
                    String poster = baseUrl + semiPoster;

                    Manga manga = new Manga(id, title, itemUrl, poster, Sources.ATSU);
                    manga.setOFFLINE(false);

                    boolean nsfwFlag = item.get("isAdult").getAsBoolean();
                    String type = item.get("type").getAsString();
                    float rate = item.has("mbRating") ? item.get("mbRating").getAsFloat() : 0f;

                    manga.setNSFW(nsfwFlag);
                    manga.setRating(rate);
                    manga.setType(Validator.parseType(type));

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                listener.onError(e.getMessage(), Sources.ATSU);
            }
        });
    }

    @Override
    public void onSearchResult(String text, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                String url = baseUrl
                        + "/collections/manga/documents/search"
                        + "?q=" + URLEncoder.encode(text)
                        + "&query_by=title,englishTitle,otherNames,authors,acronyms"
                        + "&include_fields=id,title,poster,type,isAdult,mbRating"
                        + "&filter_by=isAdult:=" + isNSFW
                        + "&page=1"
                        + "&per_page=40";

                String json = NetworkHelper.getResponseJson(url);
                JsonObject result = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = result.getAsJsonArray("hits");
                for (int i = 0; i < items.size(); i++) {
                    JsonObject item = items.get(i).getAsJsonObject().get("document").getAsJsonObject();
                    String id = item.get("id").getAsString();
                    String title = item.get("title").getAsString();
                    String itemUrl = baseUrl + "/manga/" + id;
                    String semiPoster = item.get("poster").getAsString();
                    String poster = baseUrl + semiPoster;

                    Manga manga = new Manga(id, title, itemUrl, poster, Sources.ATSU);
                    manga.setOFFLINE(false);

                    boolean nsfwFlag = item.get("isAdult").getAsBoolean();
                    String type = item.get("type").getAsString();
                    float rate = item.has("mbRating") ? item.get("mbRating").getAsFloat() : 0f;

                    manga.setNSFW(nsfwFlag);
                    manga.setRating(rate);
                    manga.setType(Validator.parseType(type));

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                listener.onError(e.getMessage(), Sources.ATSU);
            }
        });
    }

    @Override
    public void onMangaDetails(Manga manga, DetailsListener listener) {
        threads.execute(() -> {
            try{
                //TODO
            } catch (Exception e) {
                listener.onError(e.getMessage());
            }
        });
    }

    @Override
    public void onPages(String chUrl) {
        threads.execute(() -> {
            try{
                //TODO
            } catch (Exception e) {
                //TODO: Make Listener
            }
        });
    }

    public String genreUrlBuilder(List<String> genres, boolean isNSFW){
        String url = baseUrl + "/collections/manga/documents/search";

        String genreFilter = genres.stream()
                .map(AtsuGenreFetcher::getId)
                .filter(Objects::nonNull)
                .distinct()
                .map(id -> "genreIds:=`" + id + "`")
                .collect(Collectors.joining(" && "));

        String filter = "isAdult:=" + isNSFW;

        if (!genreFilter.isEmpty()) {
            filter = genreFilter + " && " + filter;
        }

        return url
                + "?q=*"
                + "&include_fields=id,title,poster,type,isAdult,mbRating"
                + "&filter_by=" + filter.replace(" ", "+")
                + "&page=1"
                + "&per_page=40";
    }

}
