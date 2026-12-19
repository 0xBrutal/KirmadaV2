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
import com.xbrutal.core.Manga.MangaType;
import com.xbrutal.core.Manga.MangaSources;
import com.xbrutal.core.Manga.Utils.Validator;
import com.xbrutal.core.Utils.CloudflareChallengeException;
import com.xbrutal.core.Utils.NetworkHelper;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class Atsu implements BaseScrapper{
    private static final ExecutorService threads = Executors.newFixedThreadPool(5);
    private static final String baseUrl = "https://atsu.moe";
    private static final String cdnUrl = "https://cdn.atsu.moe";

    @Override
    public void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener) {
       threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();
                String url = baseUrl + "/api/home2/";
                url += isUpdates ? "hotUpdates?" : "popular?timeframe=daily&";
                url += "offset=0&limit=40&contentRatings=";
                url += isNSFW ? "Safe,Pornographic,Suggestive,Erotica" : "safe";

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

                    Manga manga = new Manga(id, title, itemUrl, poster, MangaSources.ATSU);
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
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.ATSU);
                } else {
                    listener.onError(e.getMessage(), MangaSources.ATSU);
                }
            }
        });
    }

    @Override
    public void onHomePage(List<MangaGenre> genres, boolean isNSFW, ResultListener listener) {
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

                    Manga manga = new Manga(id, title, itemUrl, poster, MangaSources.ATSU);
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
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.ATSU);
                } else {
                    listener.onError(e.getMessage(), MangaSources.ATSU);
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
                        + "/collections/manga/documents/search"
                        + "?q=" + URLEncoder.encode(text, StandardCharsets.UTF_8)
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

                    Manga manga = new Manga(id, title, itemUrl, poster, MangaSources.ATSU);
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
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.ATSU);
                } else {
                    listener.onError(e.getMessage(), MangaSources.ATSU);
                }
            }
        });
    }

    @Override
    public void onMangaDetails(Manga manga, DetailsListener listener) {
        threads.execute(() -> {
            try{
                Document doc = NetworkHelper.getDocument(manga.getUrl());
                Element script = doc.selectFirst("script:containsData(window.mangaPage)");
                assert script != null;
                String data = script.data().replace("window.mangaPage = ", "");
                data = data.replace(";", "");

                JsonObject page = JsonParser.parseString(data).getAsJsonObject().get("mangaPage").getAsJsonObject();

                String medium = page.get("medium").getAsString();
                String status = page.get("status").getAsString();
                String desc = page.get("synopsis").getAsString();

                if(Objects.equals(medium, "Novel")) manga.setType(MangaType.NOVEL);
                manga.setStatus(MangaStatus.valueOf(status.toUpperCase()));
                manga.setDescription(desc);

                JsonArray authorsArray = page.get("authors").getAsJsonArray();
                List<String> authors = new ArrayList<>();
                for(int i = 0; i < authorsArray.size(); i++){
                    JsonObject author = authorsArray.get(i).getAsJsonObject();
                    String name = author.get("name").getAsString();
                    if(!authors.contains(name)) authors.add(name);
                }
                manga.setAuthor(authors);

                JsonArray scanlatorsArray = page.get("scanlators").getAsJsonArray();
                Map<String, String> scans = new HashMap<>();
                for(int i = 0; i < scanlatorsArray.size(); i++){
                    JsonObject scan = scanlatorsArray.get(i).getAsJsonObject();
                    String id = scan.get("id").getAsString();
                    String name = scan.get("name").getAsString();
                    if(!scans.containsKey(id)) scans.put(id, name);
                }
                manga.setScanlators(scans);

                JsonArray genreArray = page.get("genres").getAsJsonArray();
                List<MangaGenre> genre = new ArrayList<>();
                for(int i = 0; i < genreArray.size(); i++){
                    JsonObject gen = genreArray.get(i).getAsJsonObject();
                    String id = gen.get("id").getAsString();
                    String name = gen.get("name").getAsString();
                    genre.add(new MangaGenre(id, name, name));
                }
                manga.setGenres(genre);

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

    @Override
    public void onPages(Manga manga, String chUrl, PageListener listener) {
        threads.execute(() -> {
            try {
                boolean isNovel = manga.getType() == MangaType.NOVEL;

                String endpoint = isNovel ? "novelChapter" : "chapter";
                String responseKey = isNovel ? "readNovelChapter" : "readChapter";
                String arrayKey = isNovel ? "paragraphs" : "pages";

                String url = baseUrl + "/api/read/" + endpoint
                        + "?mangaId=" + manga.getId()
                        + "&chapterId=" + chUrl;

                String json = NetworkHelper.getResponseJson(url);

                JsonArray pagesArray = JsonParser.parseString(json)
                        .getAsJsonObject()
                        .getAsJsonObject(responseKey)
                        .getAsJsonArray(arrayKey);

                Map<Integer, String> pages = new TreeMap<>();

                for (int i = 0; i < pagesArray.size(); i++) {
                    JsonElement element = pagesArray.get(i);

                    if (element.isJsonPrimitive()) {
                        pages.put(i + 1, element.getAsString());
                    } else if (element.isJsonObject()) {
                        JsonObject item = element.getAsJsonObject();

                        String pageUrl = item.get("image").getAsString();
                        String page = pageUrl.startsWith("https://")
                                ? pageUrl
                                : cdnUrl + pageUrl;

                        int number = item.get("number").getAsInt() + 1;
                        pages.put(number, page);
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

    private void getChapters(Manga manga, DetailsListener listener){
        threads.execute(() -> {
            try{
                List<MangaChapter> chapters = new ArrayList<>();

                String url = baseUrl + "/api/manga/allChapters?mangaId=" + manga.getId();
                String json = NetworkHelper.getResponseJson(url);
                JsonArray items = JsonParser.parseString(json).getAsJsonObject().get("chapters").getAsJsonArray();

                for (int i = 0; i < items.size(); i++){
                    JsonObject item = items.get(i).getAsJsonObject();
                    String number = item.get("number").getAsString();
                    String provider = item.get("scanlationMangaId").getAsString();
                    String title = item.get("title").getAsString();
                    String chId = item.get("id").getAsString(); //we are taking id for easy use in getPages
                    chapters.add(new MangaChapter(number, provider, title, chId));
                }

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

    public String genreUrlBuilder(List<MangaGenre> genres, boolean isNSFW){
        String url = baseUrl + "/collections/manga/documents/search";

        String genreFilter = genres.stream()
                .map(MangaGenre::getId)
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
