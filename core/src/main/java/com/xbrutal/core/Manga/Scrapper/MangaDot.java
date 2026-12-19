package com.xbrutal.core.Manga.Scrapper;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xbrutal.core.Manga.Listener.DetailsListener;
import com.xbrutal.core.Manga.Listener.PageListener;
import com.xbrutal.core.Manga.Listener.ResultListener;
import com.xbrutal.core.Manga.Manga;
import com.xbrutal.core.Manga.MangaChapter;
import com.xbrutal.core.Manga.MangaGenre;
import com.xbrutal.core.Manga.MangaStatus;
import com.xbrutal.core.Manga.MangaSources;
import com.xbrutal.core.Manga.Utils.Validator;
import com.xbrutal.core.Utils.CloudflareChallengeException;
import com.xbrutal.core.Utils.NetworkHelper;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class MangaDot implements BaseScrapper{
    private static final ExecutorService threads = Executors.newFixedThreadPool(5);
    private static final String baseUrl = "https://mangadot.net";

    @Override
    public void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                String url = baseUrl
                        + "/api/manga/section?id="
                        + (isUpdates ? "latest_updates" : "trending")
                        + "&limit=40&adult="
                        + (isNSFW ? 1 : 0);

                String json = NetworkHelper.getResponseJson(url);
                JsonObject result = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = result.getAsJsonArray("items");
                for (int i = 0; i < items.size(); i++) {
                    JsonObject item = items.get(i).getAsJsonObject();
                    String id = item.get("id").getAsString();
                    String title = item.get("title").getAsString();
                    String itemUrl = baseUrl + "/manga/" + id;
                    String poster = baseUrl + item.get("photo").getAsString();

                    Manga manga = new Manga(id, title, itemUrl, poster, MangaSources.MANGADOT);
                    manga.setOFFLINE(false);

                    JsonElement ele;

                    ele = item.get("is_blurworthy");
                    boolean nsfwFlag = !ele.isJsonNull() && ele.getAsBoolean();

                    ele = item.get("country_of_origin");
                    String type = !ele.isJsonNull() ? ele.getAsString() : "KR";

                    ele = item.get("avg_rating");
                    float rate = !ele.isJsonNull() ? ele.getAsFloat() : 0f;

                    manga.setNSFW(nsfwFlag);
                    manga.setRating(rate);
                    manga.setType(Validator.parseTypeByCountry(type));

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.MANGADOT);
                } else {
                    listener.onError(e.getMessage(), MangaSources.MANGADOT);
                }
            }
        });
    }


    @Override
    public void onHomePage(List<MangaGenre> genres, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                String url = genreUrlBuilder(genres);

                String json = NetworkHelper.getResponseJson(url);
                JsonObject result = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = result.getAsJsonArray("manga_list");
                for (int i = 0; i < items.size(); i++) {
                    JsonObject item = items.get(i).getAsJsonObject();
                    String id = item.get("id").getAsString();
                    String title = item.get("title").getAsString();
                    String itemUrl = baseUrl + "/manga/" + id;
                    String poster = baseUrl + item.get("photo").getAsString();

                    Manga manga = new Manga(id, title, itemUrl, poster, MangaSources.MANGADOT);
                    manga.setOFFLINE(false);

                    JsonElement ele;

                    ele = item.get("is_blurworthy");
                    boolean nsfwFlag = !ele.isJsonNull() && ele.getAsBoolean();

                    ele = item.get("country_of_origin");
                    String type = !ele.isJsonNull() ? ele.getAsString() : "KR";

                    ele = item.get("avg_rating");
                    float rate = !ele.isJsonNull() ? ele.getAsFloat() : 0f;

                    manga.setNSFW(nsfwFlag);
                    manga.setRating(rate);
                    manga.setType(Validator.parseTypeByCountry(type));

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.MANGADOT);
                } else {
                    listener.onError(e.getMessage(), MangaSources.MANGADOT);
                }
            }
        });
    }

    @Override
    public void onSearchResult(String text, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                String url = baseUrl
                        + "/api/search?search="
                        + URLEncoder.encode(text, StandardCharsets.UTF_8)
                        + "&limit=40";

                String json = NetworkHelper.getResponseJson(url);
                JsonObject result = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = result.getAsJsonArray("manga_list");
                for (int i = 0; i < items.size(); i++) {
                    JsonObject item = items.get(i).getAsJsonObject();
                    String id = item.get("id").getAsString();
                    String title = item.get("title").getAsString();
                    String itemUrl = baseUrl + "/manga/" + id;
                    String poster = baseUrl + item.get("photo").getAsString();

                    Manga manga = new Manga(id, title, itemUrl, poster, MangaSources.MANGADOT);
                    manga.setOFFLINE(false);

                    JsonElement ele;

                    ele = item.get("is_blurworthy");
                    boolean nsfwFlag = !ele.isJsonNull() && ele.getAsBoolean();

                    ele = item.get("country_of_origin");
                    String type = !ele.isJsonNull() ? ele.getAsString() : "KR";

                    ele = item.get("avg_rating");
                    float rate = !ele.isJsonNull() ? ele.getAsFloat() : 0f;

                    manga.setNSFW(nsfwFlag);
                    manga.setRating(rate);
                    manga.setType(Validator.parseTypeByCountry(type));

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.MANGADOT);
                } else {
                    listener.onError(e.getMessage(), MangaSources.MANGADOT);
                }
            }
        });
    }

    @Override
    public void onMangaDetails(Manga manga, DetailsListener listener) {
        threads.execute(() -> {
            try{
                Document doc = NetworkHelper.getDocument(manga.getUrl());

                Element descElement = Objects.requireNonNull(doc.selectFirst("div.max-w-3xl")).selectFirst("p");
                String desc = descElement == null ? "" : descElement.text();

                Element statusElement = doc.selectFirst("span.inline-flex.items-center.gap-1\\.5");
                String status = statusElement == null ? "UNKNOWN" : statusElement.text();

                manga.setStatus(MangaStatus.valueOf(status.toUpperCase()));
                manga.setDescription(desc);

                Element authorElement = doc.selectFirst("a[href*=/search?author=]");
                List<String> authors = authorElement == null ? Collections.emptyList() : Collections.singletonList(authorElement.text());
                manga.setAuthor(authors);

                Elements genresElements = doc.select("div.flex.flex-wrap.items-center.gap-1\\.5").get(1).select("a");
                List<MangaGenre> genres = new ArrayList<>();
                for(Element ele : genresElements){
                    genres.add(new MangaGenre("0", ele.text(), ele.text()));
                }
                manga.setGenres(genres);

                getChapters(manga, listener);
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

    private void getChapters(Manga manga, DetailsListener listener){
        threads.execute(() -> {
            try{
                String url = baseUrl + "/api/manga/" + manga.getId() + "/chapters/list";

                Map<String, String> scanlators = new HashMap<>();
                List<MangaChapter> chapters = new ArrayList<>();

                String json = NetworkHelper.getResponseJson(url);
                JsonArray chaptersArray = JsonParser.parseString(json).getAsJsonArray();

                for(int i = 0; i < chaptersArray.size(); i++){
                    JsonObject chapter = chaptersArray.get(i).getAsJsonObject();

                    String lang = chapter.get("language").getAsString();
                    if(!lang.equals("en")) continue;

                    String scanId = chapter.get("group_id").getAsString();
                    JsonElement scanItem = chapter.get("group_name");
                    String scanName = scanItem.isJsonNull() ? "None" : scanItem.getAsString();
                    if(!scanlators.containsKey(scanId)) scanlators.put(scanId, scanName);

                    String chNo = chapter.get("chapter_number").getAsString();
                    String chId = chapter.get("id").getAsString();
                    JsonElement chItem = chapter.get("chapter_title");
                    String chName = chItem.isJsonNull() ? "None" : chItem.getAsString();
                    chapters.add(new MangaChapter(chNo, scanName, chName, chId));
                }

                manga.setScanlators(scanlators);
                manga.setChapters(chapters);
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
            try{
                Map<Integer, String> pages = new TreeMap<>();
                String url = baseUrl + "/api/uploads/" + chUrl + "/images";

                String json = NetworkHelper.getResponseJson(url);
                JsonArray images = JsonParser.parseString(json).getAsJsonObject().get("images").getAsJsonArray();

                for(int i = 0; i< images.size(); i++){
                    JsonObject img = images.get(i).getAsJsonObject();
                    pages.put(i + 1, baseUrl + img.get("url").getAsString());
                }

                listener.onPages(pages);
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
        String url = baseUrl + "/api/search";

        String genreFilter = genres.stream()
                .map(MangaGenre::getName)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.joining(","));

        return url
                + "?genres=" + URLEncoder.encode(genreFilter, StandardCharsets.UTF_8)
                + "&sortBy=latest"
                + "&sortOrder=desc"
                + "&limit=40";
    }
}
