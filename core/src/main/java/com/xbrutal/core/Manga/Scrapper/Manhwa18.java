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
import com.xbrutal.core.Utils.CloudflareChallengeException;
import com.xbrutal.core.Utils.NetworkHelper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.jsoup.select.Elements;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Manhwa18 implements BaseScrapper{
    private static final ExecutorService threads = Executors.newFixedThreadPool(5);
    private static final String baseUrl = "https://manhwa18.net";

    @Override
    public void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                Document doc = NetworkHelper.getDocument(baseUrl);
                Element div = doc.selectFirst("div[data-page]");

                if(div == null) throw new NullPointerException("Scrapper Failed");

                String encodedJson = div.attr("data-page");
                String decodedJson = Parser.unescapeEntities(encodedJson, false);

                JsonObject data = JsonParser.parseString(decodedJson).getAsJsonObject().get("props").getAsJsonObject();

                if(!isUpdates) data  = data.get("topRank").getAsJsonObject();
                String selector = isUpdates ? "latestManhwaMain" : "day";
                String ratingSelector = isUpdates ? "rating_average" : "rating";

                JsonArray items = data.get(selector).getAsJsonArray();

                for(int i = 0; i < items.size(); i++){
                    JsonObject item = items.get(i).getAsJsonObject();

                    String title = item.get("name").getAsString();
                    String id = item.get("slug").getAsString();
                    String url = baseUrl + "/manga/" + id;
                    String cover = item.has("cover_url") ? item.get("cover_url").getAsString() : item.get("cover_image").getAsJsonObject().get("src").getAsString();

                    Manga manga = new Manga(id, title, url, cover, MangaSources.MANHWA18);

                    manga.setNSFW(true);
                    manga.setOFFLINE(false);
                    manga.setType(MangaType.MANHWA);

                    float rating = item.get(ratingSelector).getAsFloat();
                    manga.setRating(rating);

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch(Exception e){
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.MANHWA18);
                } else {
                    listener.onError(e.getMessage(), MangaSources.MANHWA18);
                }
            }
        });
    }

    @Override
    public void onHomePage(List<MangaGenre> genres, boolean isNSFW, ResultListener listener) {
        onHomePage(true, isNSFW, listener);
    }

    @Override
    public void onSearchResult(String text, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                String url = baseUrl + "/tim-kiem?q=" + URLEncoder.encode(text, StandardCharsets.UTF_8);
                Document doc = NetworkHelper.getDocument(url);

                Element div = doc.selectFirst("div[data-page]");

                if(div == null) throw new NullPointerException("Scrapper Failed");

                String encodedJson = div.attr("data-page");
                String decodedJson = Parser.unescapeEntities(encodedJson, false);

                JsonArray items = JsonParser.parseString(decodedJson).getAsJsonObject().get("props").getAsJsonObject().get("mangas").getAsJsonObject().get("data").getAsJsonArray();
                for(int i = 0; i < items.size(); i++){
                    JsonObject item = items.get(i).getAsJsonObject();

                    String title = item.get("name").getAsString();
                    String id = item.get("slug").getAsString();
                    String mangaUrl = baseUrl + "/manga/" + id;

                    JsonElement cover = item.get("cover_image");
                    if(cover.isJsonNull()) continue;

                    String coverUrl = cover.getAsJsonObject().get("src").getAsString();

                    Manga manga = new Manga(id, title, mangaUrl, coverUrl, MangaSources.MANHWA18);

                    manga.setNSFW(true);
                    manga.setOFFLINE(false);
                    manga.setType(MangaType.MANHWA);

                    float rating = item.get("rating_average").getAsFloat();
                    manga.setRating(rating);

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.MANHWA18);
                } else {
                    listener.onError(e.getMessage(), MangaSources.MANHWA18);
                }
            }
        });
    }

    @Override
    public void onMangaDetails(Manga manga, DetailsListener listener) {
        threads.execute(() -> {
            try{
                Document doc = NetworkHelper.getDocument(manga.getUrl());
                Element div = doc.selectFirst("div[data-page]");

                if(div == null) throw new NullPointerException("Scrapper Failed");

                String encodedJson = div.attr("data-page");
                String decodedJson = Parser.unescapeEntities(encodedJson, false);

                JsonObject item = JsonParser.parseString(decodedJson).getAsJsonObject().get("props").getAsJsonObject().get("manga").getAsJsonObject();

                String desc = Parser.unescapeEntities(item.get("pilot").getAsString(), false);
                desc = desc.replaceAll("</?p>", "");
                int statusId = item.get("status_id").getAsInt();
                String status = switch (statusId) {
                    case 1 -> "Completed";
                    case 2 -> "Dropped";
                    default -> "Ongoing";
                };
                List<MangaGenre> genres = Collections.emptyList();
                Map<String, String> scans = new HashMap<>();
                JsonArray authorsArray = item.get("artists").getAsJsonArray();
                List<String> authors = new ArrayList<>();
                for(int i = 0; i < authorsArray.size(); i++){
                    JsonObject author = authorsArray.get(i).getAsJsonObject();
                    String name = author.get("name").getAsString();
                    if(!authors.contains(name)) authors.add(name);
                }

                manga.setDescription(desc);
                manga.setStatus(MangaStatus.valueOf(status.toUpperCase()));
                manga.setGenres(genres);
                manga.setScanlators(scans);
                manga.setAuthor(authors);

                List<MangaChapter> chapters = new ArrayList<>();

                JsonArray items = JsonParser.parseString(decodedJson).getAsJsonObject().get("props").getAsJsonObject().get("chapters").getAsJsonArray();

                for (int i = 0; i < items.size(); i++){
                    item = items.get(i).getAsJsonObject();

                    String slug = item.get("slug").getAsString();
                    String name = item.get("name").getAsString();

                    MangaChapter ch = new MangaChapter(slug, MangaSources.MANHWA18.toString(), name, manga.getUrl() + "/" + slug);
                    chapters.add(ch);
                }

                manga.setChapters(chapters);
            } catch (Exception e){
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

                Document doc = NetworkHelper.getDocument(chUrl);
                Element div = doc.selectFirst("div[data-page]");

                if(div == null) throw new NullPointerException("Scrapper Failed");

                String encodedJson = div.attr("data-page");
                String decodedJson = Parser.unescapeEntities(encodedJson, false);

                String images = JsonParser.parseString(decodedJson).getAsJsonObject().get("props").getAsJsonObject().get("chapterContent").getAsString();
                doc = Jsoup.parse(images);
                Elements items = doc.select("img");
                for (int i = 0; i < items.size(); i++){
                    pages.put(i, items.get(i).attr("src"));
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
