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
import com.xbrutal.core.Manga.MangaSources;
import com.xbrutal.core.Manga.MangaStatus;
import com.xbrutal.core.Manga.MangaType;
import com.xbrutal.core.Utils.CloudflareChallengeException;
import com.xbrutal.core.Utils.NetworkHelper;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MangaBall implements BaseScrapper{
    private static final ExecutorService threads = Executors.newFixedThreadPool(5);
    private static final String baseUrl = "https://mangaball.net";
    private static final String apiUrl = "https://api.mangaball.net";

    @Override
    public void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();
                String url = apiUrl + "/api/v1/title/";
                url += isUpdates ? "search-advanced?sort_by=lastupdate&sort_order=desc&page=1" : "top-views?period=today&section_key=sidebar_ranking";
                url += "&limit=40&adult_mode=";
                url += isNSFW ? "all" : "no_18";

                String json = NetworkHelper.getResponseJson(url);

                JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = obj.get("data").getAsJsonArray();

                for(int i = 0; i < items.size(); i++){
                    JsonObject item = items.get(i).getAsJsonObject();

                    String id = item.get("id").getAsString();
                    String title = item.get("name").getAsString();
                    JsonObject image = item.get("image").getAsJsonObject();
                    String coverText = image.has("cover") ? image.get("cover").getAsJsonObject().get("path").getAsString() : "NONE";
                    String coverUrl = "https://bulbasaur.poke-black-and-white.net/covers/" + coverText;
                    String itemUrl = baseUrl + "/title_detail/" + id;

                    Manga manga = new Manga(id, title, itemUrl, coverUrl, MangaSources.MANGABALL);
                    manga.setOFFLINE(false);

                    boolean nsfwFlag = item.get("is18plus").getAsBoolean();
                    float rate = item.has("rating") ? item.get("rating").getAsFloat() : 0f;

                    manga.setNSFW(nsfwFlag);
                    manga.setRating(rate);
                    manga.setType(MangaType.OTHER);

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.MANGABALL);
                } else {
                    listener.onError(e.getMessage(), MangaSources.MANGABALL);
                }
            }
        });
    }

    @Override
    public void onHomePage(List<MangaGenre> genres, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();
                StringBuilder urlBuilder = new StringBuilder(apiUrl + "/api/v1/title/search-advanced?sort_by=lastupdate&sort_order=desc&adult_mode=");
                urlBuilder.append(isNSFW ? "all" : "no_18");
                urlBuilder.append("&tag_mode=AND");

                if (genres != null && !genres.isEmpty()) {
                    List<String> tags = new ArrayList<>();
                    for (MangaGenre genre : genres) {
                        if (genre.getId() != null && !genre.getId().isEmpty()) {
                            tags.add(genre.getId());
                        }
                    }
                    if (!tags.isEmpty()) {
                        urlBuilder.append("&included_tags=").append(String.join(",", tags));
                    }
                }
                urlBuilder.append("&use_user_settings=true&page=1&limit=40&user_id=demo_user");

                String json = NetworkHelper.getResponseJson(urlBuilder.toString());

                JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = obj.get("data").getAsJsonArray();

                for(int i = 0; i < items.size(); i++){
                    JsonObject item = items.get(i).getAsJsonObject();

                    String id = item.get("id").getAsString();
                    String title = item.get("name").getAsString();
                    String coverUrl = "https://bulbasaur.poke-black-and-white.net/covers/" + item.get("image").getAsJsonObject().get("cover").getAsJsonObject().get("path").getAsString();
                    String itemUrl = baseUrl + "/title_detail/" + id;

                    Manga manga = new Manga(id, title, itemUrl, coverUrl, MangaSources.MANGABALL);
                    manga.setOFFLINE(false);

                    boolean nsfwFlag = item.get("is18plus").getAsBoolean();
                    float rate = item.has("rating") ? item.get("rating").getAsFloat() : 0f;

                    manga.setNSFW(nsfwFlag);
                    manga.setRating(rate);
                    manga.setType(MangaType.OTHER);

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.MANGABALL);
                } else {
                    listener.onError(e.getMessage(), MangaSources.MANGABALL);
                }
            }
        });
    }

    @Override
    public void onSearchResult(String text, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                String url = apiUrl + "/api/v1/title/search-advanced?keyword=" + URLEncoder.encode(text, StandardCharsets.UTF_8);
                url += "&sort_by=views&sort_order=desc&page=1&limit=40&adult_mode=";
                url += isNSFW ? "all" : "no_18";

                String json = NetworkHelper.getResponseJson(url);

                JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
                JsonArray items = obj.get("data").getAsJsonArray();

                for(int i = 0; i < items.size(); i++){
                    JsonObject item = items.get(i).getAsJsonObject();

                    String id = item.get("id").getAsString();
                    String title = item.get("name").getAsString();
                    String coverUrl = "https://bulbasaur.poke-black-and-white.net/covers/" + item.get("image").getAsJsonObject().get("cover").getAsJsonObject().get("path").getAsString();
                    String itemUrl = baseUrl + "/title_detail/" + id;

                    Manga manga = new Manga(id, title, itemUrl, coverUrl, MangaSources.MANGABALL);
                    manga.setOFFLINE(false);

                    boolean nsfwFlag = item.get("is18plus").getAsBoolean();
                    float rate = item.has("rating") ? item.get("rating").getAsFloat() : 0f;

                    manga.setNSFW(nsfwFlag);
                    manga.setRating(rate);
                    manga.setType(MangaType.OTHER);

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.MANGABALL);
                } else {
                    listener.onError(e.getMessage(), MangaSources.MANGABALL);
                }
            }
        });
    }

    @Override
    public void onMangaDetails(Manga manga, DetailsListener listener) {
        threads.execute(() -> {
            try{
                String url = apiUrl + "/api/v1/title/detail/" + manga.getId();

                String json = NetworkHelper.getResponseJson(url);
                JsonObject obj = JsonParser.parseString(json).getAsJsonObject().get("data").getAsJsonObject();

                String desc = obj.get("description").getAsJsonArray().get(0).getAsString();
                String status = obj.get("status").getAsString();

                manga.setStatus(MangaStatus.valueOf(status.toUpperCase()));
                manga.setDescription(desc);


                JsonArray genreArray = obj.get("tags").getAsJsonArray();
                List<MangaGenre> genres = new ArrayList<>();
                for(int i = 0; i < genreArray.size(); i++){
                    JsonObject gen = genreArray.get(i).getAsJsonObject();
                    String group = gen.get("group").getAsString();
                    if(!group.equals("genre")) continue;
                    String id = gen.get("id").getAsString();
                    String name = gen.get("name").getAsString();
                    String slug = gen.get("slug").getAsString();
                    genres.add(new MangaGenre(id, name, slug));
                }
                manga.setGenres(genres);

                JsonArray authorsArray = obj.get("author").getAsJsonArray();
                List<String> authors = new ArrayList<>();
                for(int i = 0; i < authorsArray.size(); i++){
                    JsonObject author = authorsArray.get(i).getAsJsonObject();
                    String name = author.get("name").getAsString();
                    if(!authors.contains(name)) authors.add(name);
                }
                manga.setAuthor(authors);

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
        try{
            List<MangaChapter> chapters = new ArrayList<>();
            Map<String, String> scans = new HashMap<>();

            int page = 1;
            String url = apiUrl + "/api/v1/title/chapter-listing?title_id=" + manga.getId() + "&page=" + page + "&limit=999&group_by=chapter_number&sort_order=desc";
            String json = NetworkHelper.getResponseJson(url);
            parseChapters(json, chapters, scans);

            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            int maxPage = 1;
            if (root.has("pagination") && !root.get("pagination").isJsonNull()) {
                maxPage = root.getAsJsonObject("pagination").get("total_pages").getAsInt();
            }

            while (page < maxPage){
                url = apiUrl + "/api/v1/title/chapter-listing?title_id=" + manga.getId() + "&page=" + ++page + "&limit=999&group_by=chapter_number&sort_order=desc";
                json = NetworkHelper.getResponseJson(url);
                parseChapters(json, chapters, scans);
            }

            manga.setScanlators(scans);
            manga.setChapters(chapters);
        } catch (Exception e) {
            CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
            if (cfe != null) {
                listener.onCloudflareChallenge(cfe);
            } else {
                listener.onError(e.getMessage());
            }
        }
    }

    private void parseChapters(String json, List<MangaChapter> chapters, Map<String, String> scans) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!root.has("data") || root.get("data").isJsonNull()) return;

        JsonArray items = root.getAsJsonArray("data");

        for(int i = 0; i < items.size(); i++){
            JsonObject item = items.get(i).getAsJsonObject();
            String lang = item.get("lang").getAsString();
            if(!lang.equals("en")) continue;

            String chNo = item.has("number") && !item.get("number").isJsonNull() ? item.get("number").getAsString() : "0";
            
            String grpName = "Unknown";
            String grpId = "0";

            if (item.has("group_name") && !item.get("group_name").isJsonNull()) {
                grpName = item.get("group_name").getAsString();
            } else if (item.has("group") && item.get("group").isJsonObject()) {
                JsonObject grp = item.get("group").getAsJsonObject();
                if (grp.has("name") && !grp.get("name").isJsonNull()) {
                    grpName = grp.get("name").getAsString();
                }
            }

            if (item.has("group_id") && !item.get("group_id").isJsonNull()) {
                grpId = item.get("group_id").getAsString();
            } else if (item.has("group") && item.get("group").isJsonObject()) {
                JsonObject grp = item.get("group").getAsJsonObject();
                if (grp.has("id") && !grp.get("id").isJsonNull()) {
                    grpId = grp.get("id").getAsString();
                }
            }

            JsonElement nameEle = item.get("name");
            String chName = (nameEle != null && !nameEle.isJsonNull()) ? nameEle.getAsString() : chNo;
            String chUrl = item.has("id") && !item.get("id").isJsonNull() ? item.get("id").getAsString() : "";

            if(!scans.containsKey(grpId)) scans.put(grpId, grpName);
            chapters.add(new MangaChapter(chNo, grpId, chName, chUrl));
        }
    }

    @Override
    public void onPages(Manga manga, String chUrl, PageListener listener) {
        threads.execute(() -> {
            try{
                Map<Integer, String> pages = new TreeMap<>();

                String url = apiUrl + "/api/v1/chapter-detail?chapter_id=" + chUrl;
                String json = NetworkHelper.getResponseJson(url);

                JsonObject root = JsonParser.parseString(json).getAsJsonObject();
                if (root.has("data") && !root.get("data").isJsonNull()) {
                    JsonObject data = root.getAsJsonObject("data");
                    if (data.has("chapter") && !data.get("chapter").isJsonNull()) {
                        JsonObject chapter = data.getAsJsonObject("chapter");
                        if (chapter.has("pages") && !chapter.get("pages").isJsonNull()) {
                            JsonArray items = chapter.getAsJsonArray("pages");
                            for(int i = 0; i < items.size(); i++){
                                pages.put(i, items.get(i).getAsString());
                            }
                        }
                    }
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
}