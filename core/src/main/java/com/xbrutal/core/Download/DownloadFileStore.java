package com.xbrutal.core.Download;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DownloadFileStore {
    private static final String PAGE_PREFIX = "page_";
    private static final Pattern PAGE_PATTERN = Pattern.compile("^page_(\\d+)\\.(img|txt)$");
    private final File root;

    public DownloadFileStore(File root) {
        this.root = root;
        if (root != null && !root.exists()) {
            //noinspection ResultOfMethodCallIgnored
            root.mkdirs();
        }
    }

    public File getRoot() {
        return root;
    }

    public File getJobDir(String jobId) {
        return new File(root, sha256(jobId).substring(0, 32));
    }

    public File pageFile(String jobId, int index, DownloadUnit.Kind kind) {
        return new File(getJobDir(jobId), fileName(index, kind));
    }

    public File findPageFile(String jobId, int index) {
        File dir = getJobDir(jobId);
        File image = new File(dir, fileName(index, DownloadUnit.Kind.IMAGE));
        if (image.exists()) return image;
        File text = new File(dir, fileName(index, DownloadUnit.Kind.TEXT));
        return text.exists() ? text : null;
    }

    public boolean hasPage(String jobId, int index) {
        File file = findPageFile(jobId, index);
        return file != null && file.length() > 0;
    }

    public File tempFile(String jobId, int index) throws IOException {
        File dir = getJobDir(jobId);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create download directory " + dir);
        }
        return new File(dir, String.format("page_%05d.part", index));
    }

    public void commit(File temp, String jobId, int index, DownloadUnit.Kind kind) throws IOException {
        File target = pageFile(jobId, index, kind);
        try {
            Files.move(temp.toPath(), target.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException atomicFailure) {
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public void writeTextPage(String jobId, int index, String text) throws IOException {
        File dir = getJobDir(jobId);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create download directory " + dir);
        }
        File temp = tempFile(jobId, index);
        byte[] bytes = (text == null ? "" : text).getBytes(StandardCharsets.UTF_8);
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(bytes);
            out.getFD().sync();
        }
        commit(temp, jobId, index, DownloadUnit.Kind.INLINE_TEXT);
    }

    public int countPages(String jobId) {
        return listPageFiles(jobId).size();
    }

    public int readPageCount(String jobId) {
        File marker = new File(getJobDir(jobId), ".pagecount");
        if (!marker.exists()) return 0;
        try {
            return Integer.parseInt(new String(Files.readAllBytes(marker.toPath()), StandardCharsets.UTF_8).trim());
        } catch (Exception ignored) {
            return 0;
        }
    }

    public void writePageCount(String jobId, int count) throws IOException {
        File dir = getJobDir(jobId);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create download directory " + dir);
        }
        File marker = new File(dir, ".pagecount");
        File temp = new File(dir, ".pagecount.part");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(Integer.toString(count).getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        try {
            Files.move(temp.toPath(), marker.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException atomicFailure) {
            Files.move(temp.toPath(), marker.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public List<File> listPageFiles(String jobId) {
        File dir = getJobDir(jobId);
        File[] files = dir.listFiles();
        if (files == null) return Collections.emptyList();
        List<File> pages = new ArrayList<>();
        for (File file : files) {
            if (PAGE_PATTERN.matcher(file.getName()).matches()) {
                pages.add(file);
            }
        }
        pages.sort(Comparator.comparingInt(DownloadFileStore::pageIndex));
        return pages;
    }

    public void deletePages(String jobId) {
        File dir = getJobDir(jobId);
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            String name = file.getName();
            if (name.startsWith(PAGE_PREFIX)) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }

    public void deleteJob(String jobId) {
        deleteRecursively(getJobDir(jobId));
    }

    public static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    public static String fileName(int index, DownloadUnit.Kind kind) {
        boolean text = kind == DownloadUnit.Kind.TEXT || kind == DownloadUnit.Kind.INLINE_TEXT;
        return String.format("page_%05d.%s", index, text ? "txt" : "img");
    }

    public static int pageIndex(File file) {
        Matcher matcher = PAGE_PATTERN.matcher(file.getName());
        if (!matcher.matches()) return Integer.MAX_VALUE;
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ignored) {
            return Integer.MAX_VALUE;
        }
    }

    public static boolean isTextPage(File file) {
        return file.getName().endsWith(".txt");
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte b : hash) builder.append(String.format("%02x", b));
            return builder.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
