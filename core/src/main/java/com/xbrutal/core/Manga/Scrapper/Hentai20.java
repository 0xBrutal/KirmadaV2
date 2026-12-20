package com.xbrutal.core.Manga.Scrapper;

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


public class Hentai20 implements BaseScrapper{
    private static final ExecutorService threads = Executors.newFixedThreadPool(5);
    private static final String baseUrl = "https://hentai20.io";

    @Override
    public void onHomePage(boolean isUpdates, boolean isNSFW, ResultListener listener) {
        threads.execute(() -> {
            try{
                List<Manga> mangas = new ArrayList<>();

                String url = baseUrl;
                String selector = "div.popconslide";
                if(isUpdates){
                    url += "/manga/?order=update";
                    selector = "div.listupd";
                }

                Document doc = NetworkHelper.getDocument(url);

                Elements items = Objects.requireNonNull(doc.selectFirst(selector)).select("div[class=\"bs\"]");

                for(Element item : items){
                    Element a = item.selectFirst("a");

                    if(a == null) throw new NullPointerException("Scrapper Failed");

                    String title = a.attr("title");
                    String itemUrl = a.attr("href");
                    String coverUrl = Objects.requireNonNull(item.selectFirst("img")).attr("src");

                    Manga manga = new Manga(itemUrl, title, itemUrl, coverUrl, MangaSources.HENTAI20);

                    String rateString = Objects.requireNonNull(item.selectFirst("div.numscore")).text();
                    float rating = Float.parseFloat(rateString);

                    manga.setType(MangaType.MANHWA);
                    manga.setNSFW(true);
                    manga.setOFFLINE(false);
                    manga.setRating(rating);

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.HENTAI20);
                } else {
                    listener.onError(e.getMessage(), MangaSources.HENTAI20);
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

                String url = baseUrl + "/?s=" + URLEncoder.encode(text, StandardCharsets.UTF_8);
                Document doc = NetworkHelper.getDocument(url);

                Elements items = Objects.requireNonNull(doc.selectFirst("div.listupd")).select("div.bsx");

                for(Element item : items){
                    Element a = item.selectFirst("a");

                    if(a == null) throw new NullPointerException("Scrapper Failed");

                    String title = a.attr("title");
                    String itemUrl = a.attr("href");
                    String coverUrl = Objects.requireNonNull(item.selectFirst("img")).attr("src");

                    Manga manga = new Manga(itemUrl, title, itemUrl, coverUrl, MangaSources.HENTAI20);

                    String rateString = Objects.requireNonNull(item.selectFirst("div.numscore")).text();
                    float rating = Float.parseFloat(rateString);

                    manga.setType(MangaType.MANHWA);
                    manga.setNSFW(true);
                    manga.setOFFLINE(false);
                    manga.setRating(rating);

                    mangas.add(manga);
                }

                listener.onMangas(mangas);
            } catch (Exception e) {
                CloudflareChallengeException cfe = NetworkHelper.findCloudflareException(e);
                if (cfe != null) {
                    listener.onCloudflareChallenge(cfe, MangaSources.HENTAI20);
                } else {
                    listener.onError(e.getMessage(), MangaSources.HENTAI20);
                }
            }
        });
    }

    @Override
    public void onMangaDetails(Manga manga, DetailsListener listener) {
        threads.execute(() -> {
            try{
                Document doc = NetworkHelper.getDocument(manga.getUrl());

                String desc = Objects.requireNonNull(Objects.requireNonNull(doc.selectFirst("div[itemprop=\"description\"]")).selectFirst("p")).text();
                String status = Objects.requireNonNull(doc.selectFirst("table.infotable")).select("td").get(1).text();

                List<MangaGenre> genres = Collections.emptyList();
                List<String> authors = Collections.emptyList();
                Map<String, String> scans = new HashMap<>();

                manga.setDescription(desc);
                manga.setStatus(MangaStatus.valueOf(status.toUpperCase()));
                manga.setGenres(genres);
                manga.setScanlators(scans);
                manga.setAuthor(authors);

                List<MangaChapter> chapters = new ArrayList<>();

                Elements items = Objects.requireNonNull(doc.selectFirst("div.eplister")).select("li");

                for(Element item : items){
                    String number = item.attr("data-num");
                    String url = Objects.requireNonNull(item.selectFirst("a")).attr("href");

                    MangaChapter ch = new MangaChapter(number, MangaSources.HENTAI20.toString(), number, url);
                    chapters.add(ch);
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

    @Override
    public void onPages(Manga manga, String chUrl, PageListener listener) {
        threads.execute(() -> {
            try{
                Map<Integer, String> pages = new TreeMap<>();

                Document doc = NetworkHelper.getDocument(chUrl);
                Elements images = Objects.requireNonNull(doc.selectFirst("div[id=\"readerarea\"]")).select("img");

                int i = 1;
                for(Element img : images) pages.put(i++, img.attr("src"));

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
