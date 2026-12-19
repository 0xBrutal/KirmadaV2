
package com.xbrutal.core.Manga.Utils;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class ComixTokenHelper {

    private ComixTokenHelper() {}

    private static final int[] K = {
            0x428a2f98,0x71374491,0xb5c0fbcf,0xe9b5dba5,0x3956c25b,0x59f111f1,0x923f82a4,0xab1c5ed5,
            0xd807aa98,0x12835b01,0x243185be,0x550c7dc3,0x72be5d74,0x80deb1fe,0x9bdc06a7,0xc19bf174,
            0xe49b69c1,0xefbe4786,0x0fc19dc6,0x240ca1cc,0x2de92c6f,0x4a7484aa,0x5cb0a9dc,0x76f988da,
            0x983e5152,0xa831c66d,0xb00327c8,0xbf597fc7,0xc6e00bf3,0xd5a79147,0x06ca6351,0x14292967,
            0x27b70a85,0x2e1b2138,0x4d2c6dfc,0x53380d13,0x650a7354,0x766a0abb,0x81c2c92e,0x92722c85,
            0xa2bfe8a1,0xa81a664b,0xc24b8b70,0xc76c51a3,0xd192e819,0xd6990624,0xf40e3585,0x106aa070,
            0x19a4c116,0x1e376c08,0x2748774c,0x34b0bcb5,0x391c0cb3,0x4ed8aa4a,0x5b9cca4f,0x682e6ff3,
            0x748f82ee,0x78a5636f,0x84c87814,0x8cc70208,0x90befffa,0xa4506ceb,0xbef9a3f7,0xc67178f2
    };

    private static final byte[] KEY = hex(
            "c1269ec1e3185876359e0ea2ef366a065578cec9692184f33cf0bf2cbf146170" +
                    "386974bee8d6a3d11c3da8a053a67e405bc513e9d290a5d1a90195c1dc31fe22"
    );

    /**
     * Automatically extracts the path and query parameters,
     * canonicalizes them, and generates the Comix token.
     *
     * Returns null for unsupported routes.
     */
    public static String generateToken(String input) {
        if (input == null || input.isBlank()) return null;

        try {
            String path;
            String query;

            if (input.startsWith("http://") || input.startsWith("https://")) {
                URI uri = URI.create(input.trim());
                path = uri.getRawPath();
                query = uri.getRawQuery();
            } else {
                String value = input.trim();

                int hash = value.indexOf('#');
                if (hash >= 0) value = value.substring(0, hash);

                int q = value.indexOf('?');

                path = q >= 0 ? value.substring(0, q) : value;
                query = q >= 0 ? value.substring(q + 1) : null;
            }

            if (path == null || path.isEmpty()) path = "/";

            if (!path.startsWith("/")) path = "/" + path;

            if (path.startsWith("/api/v1/")) {
                path = path.substring("/api/v1".length());
            } else if (path.equals("/api/v1")) {
                path = "";
            }

            boolean valid = path.equals("/manga")
                    || path.startsWith("/manga/")
                    || path.matches("/chapters/[^/]+")
                    || path.matches("/groups/[0-9]+/chapters");

            if (!valid) return null;

            String canonicalQuery = parseAndCanonicalize(query);

            String message = path;

            if (!canonicalQuery.isEmpty()) {
                message += "?" + canonicalQuery;
            }

            return "&_=s3e~" + sign("z|" + message);

        } catch (Exception e) {
            return null;
        }
    }

    // --------------------------------------------------
    // QUERY PARSING
    // --------------------------------------------------

    private static String parseAndCanonicalize(String query) {
        if (query == null || query.isEmpty()) return "";

        Map<String, Object> root = new TreeMap<>();

        for (String pair : query.split("&")) {
            if (pair.isEmpty()) continue;

            int separator = pair.indexOf('=');

            String rawKey = separator >= 0
                    ? pair.substring(0, separator)
                    : pair;

            String rawValue = separator >= 0
                    ? pair.substring(separator + 1)
                    : "";

            String key = decode(rawKey);
            String value = decode(rawValue);

            if (key.isEmpty()) continue;

            List<String> parts = splitKey(key);

            if (parts.isEmpty()) continue;

            // Ignore the top-level signing parameter.
            if (parts.get(0).equals("_")) continue;

            insert(root, parts, value);
        }

        List<String> result = new ArrayList<>();

        flatten(root, "", result);

        return String.join("&", result);
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    /**
     * Converts:
     * order[chapter_updated_at] -> [order, chapter_updated_at]
     * content_rating[]          -> [content_rating, ""]
     * items[0]                  -> [items, 0]
     */
    private static List<String> splitKey(String key) {
        List<String> parts = new ArrayList<>();

        int bracket = key.indexOf('[');

        if (bracket < 0) {
            parts.add(key);
            return parts;
        }

        parts.add(key.substring(0, bracket));

        int pos = bracket;

        while (pos < key.length()) {
            if (key.charAt(pos) != '[') return new ArrayList<>();

            int end = key.indexOf(']', pos);

            if (end < 0) return new ArrayList<>();

            parts.add(key.substring(pos + 1, end));

            pos = end + 1;
        }

        return parts;
    }

    // --------------------------------------------------
    // NESTED PARAMETER INSERTION
    // --------------------------------------------------

    @SuppressWarnings("unchecked")
    private static void insert(
            Map<String, Object> current,
            List<String> parts,
            String value
    ) {
        String key = parts.get(0);

        if (parts.size() == 1) {
            current.put(key, value);
            return;
        }

        String next = parts.get(1);

        Object child = current.get(key);

        if (child == null) {
            child = isArrayIndex(next)
                    ? new TreeMap<Integer, Object>()
                    : new TreeMap<String, Object>();

            current.put(key, child);
        }

        List<String> remaining = parts.subList(1, parts.size());

        if (child instanceof Map) {
            insert((Map<String, Object>) child, remaining, value);
        } else if (child instanceof TreeMap) {
            // Array represented by an integer-keyed TreeMap.
            insertArray((TreeMap<Integer, Object>) child, remaining, value);
        }
    }

    @SuppressWarnings("unchecked")
    private static void insertArray(
            TreeMap<Integer, Object> array,
            List<String> parts,
            String value
    ) {
        String index = parts.get(0);

        int position;

        if (index.isEmpty()) {
            position = array.isEmpty() ? 0 : array.lastKey() + 1;
        } else {
            if (!isArrayIndex(index)) return;
            position = Integer.parseInt(index);
        }

        if (parts.size() == 1) {
            array.put(position, value);
            return;
        }

        String next = parts.get(1);

        Object child = array.get(position);

        if (child == null) {
            child = isArrayIndex(next)
                    ? new TreeMap<Integer, Object>()
                    : new TreeMap<String, Object>();

            array.put(position, child);
        }

        List<String> remaining = parts.subList(1, parts.size());

        if (child instanceof Map) {
            insert((Map<String, Object>) child, remaining, value);
        } else if (child instanceof TreeMap) {
            insertArray((TreeMap<Integer, Object>) child, remaining, value);
        }
    }

    private static boolean isArrayIndex(String value) {
        return value.isEmpty() || value.matches("[0-9]+");
    }

    // --------------------------------------------------
    // CANONICALIZATION
    // --------------------------------------------------

    private static void flatten(
            Map<String, Object> map,
            String prefix,
            List<String> result
    ) {
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = entry.getKey();

            if (prefix.isEmpty() && key.equals("_")) continue;

            String fullKey = prefix.isEmpty()
                    ? key
                    : prefix + "[" + key + "]";

            flattenValue(entry.getValue(), fullKey, result);
        }
    }

    @SuppressWarnings("unchecked")
    private static void flattenValue(
            Object value,
            String key,
            List<String> result
    ) {
        if (value == null) return;

        if (value instanceof Map) {
            flatten((Map<String, Object>) value, key, result);
            return;
        }

        if (value instanceof TreeMap) {
            TreeMap<Integer, Object> array =
                    (TreeMap<Integer, Object>) value;

            for (Map.Entry<Integer, Object> entry : array.entrySet()) {
                flattenValue(
                        entry.getValue(),
                        key + "[" + entry.getKey() + "]",
                        result
                );
            }

            return;
        }

        if (value instanceof List) {
            List<?> list = (List<?>) value;

            for (int i = 0; i < list.size(); i++) {
                flattenValue(valueAt(list, i), key + "[" + i + "]", result);
            }

            return;
        }

        result.add(key + "=" + value);
    }

    private static Object valueAt(List<?> list, int index) {
        return list.get(index);
    }

    // --------------------------------------------------
    // SIGNATURE
    // --------------------------------------------------

    private static String sign(String message) {
        byte[] inner = shaContinue(
                KEY, 0,
                message.getBytes(StandardCharsets.UTF_8),
                64
        );

        byte[] outer = shaContinue(KEY, 32, inner, 64);

        byte[] first12 = new byte[12];

        System.arraycopy(outer, 0, first12, 0, 12);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(first12);
    }

    private static byte[] shaContinue(
            byte[] key,
            int offset,
            byte[] data,
            int prefixBytes
    ) {
        int paddedLength = ((data.length + 9 + 63) / 64) * 64;

        byte[] padded = new byte[paddedLength];

        System.arraycopy(data, 0, padded, 0, data.length);

        padded[data.length] = (byte) 0x80;

        long bitLength = ((long) prefixBytes + data.length) * 8L;

        for (int i = 0; i < 8; i++) {
            padded[paddedLength - 1 - i] =
                    (byte) (bitLength >>> (8 * i));
        }

        int[] state = new int[8];

        for (int i = 0; i < 8; i++) {
            int p = offset + i * 4;

            state[i] = ((key[p] & 255) << 24)
                    | ((key[p + 1] & 255) << 16)
                    | ((key[p + 2] & 255) << 8)
                    | (key[p + 3] & 255);
        }

        for (int block = 0; block < paddedLength; block += 64) {
            compress(state, padded, block);
        }

        byte[] result = new byte[32];

        for (int i = 0; i < 8; i++) {
            result[i * 4] = (byte) (state[i] >>> 24);
            result[i * 4 + 1] = (byte) (state[i] >>> 16);
            result[i * 4 + 2] = (byte) (state[i] >>> 8);
            result[i * 4 + 3] = (byte) state[i];
        }

        return result;
    }

    private static void compress(int[] state, byte[] block, int offset) {
        int[] w = new int[64];

        for (int i = 0; i < 16; i++) {
            int p = offset + i * 4;

            w[i] = ((block[p] & 255) << 24)
                    | ((block[p + 1] & 255) << 16)
                    | ((block[p + 2] & 255) << 8)
                    | (block[p + 3] & 255);
        }

        for (int i = 16; i < 64; i++) {
            int x = w[i - 15];
            int y = w[i - 2];

            int s0 = Integer.rotateRight(x, 7)
                    ^ Integer.rotateRight(x, 18)
                    ^ (x >>> 3);

            int s1 = Integer.rotateRight(y, 17)
                    ^ Integer.rotateRight(y, 19)
                    ^ (y >>> 10);

            w[i] = w[i - 16] + s0 + w[i - 7] + s1;
        }

        int a = state[0], b = state[1], c = state[2], d = state[3];
        int e = state[4], f = state[5], g = state[6], h = state[7];

        for (int i = 0; i < 64; i++) {
            int s1 = Integer.rotateRight(e, 6)
                    ^ Integer.rotateRight(e, 11)
                    ^ Integer.rotateRight(e, 25);

            int ch = (e & f) ^ (~e & g);

            int t1 = h + s1 + ch + K[i] + w[i];

            int s0 = Integer.rotateRight(a, 2)
                    ^ Integer.rotateRight(a, 13)
                    ^ Integer.rotateRight(a, 22);

            int maj = (a & b) ^ (a & c) ^ (b & c);

            int t2 = s0 + maj;

            h = g;
            g = f;
            f = e;
            e = d + t1;
            d = c;
            c = b;
            b = a;
            a = t1 + t2;
        }

        state[0] += a;
        state[1] += b;
        state[2] += c;
        state[3] += d;
        state[4] += e;
        state[5] += f;
        state[6] += g;
        state[7] += h;
    }

    private static byte[] hex(String value) {
        byte[] out = new byte[value.length() / 2];

        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(
                    value.substring(i * 2, i * 2 + 2), 16
            );
        }

        return out;
    }
}
