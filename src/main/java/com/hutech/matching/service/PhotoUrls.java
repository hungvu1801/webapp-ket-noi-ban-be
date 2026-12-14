package com.hutech.matching.service;

import java.util.regex.Pattern;

/**
 * Turns a value stored on {@code Photo.url} into a path the browser can request
 * on this app. Floci stays on the server; the browser never calls port 4566.
 */
public final class PhotoUrls {

    public static final String MEDIA_PREFIX = "/media/";

    /** Matches {@code app.s3.public-base-url} so rows saved before this change still resolve. */
    static final String DEFAULT_PUBLIC_BASE = "http://localhost:4566/matching-photos";

    private static final Pattern KEY = Pattern.compile(
            "users/[0-9]+/[A-Za-z0-9][A-Za-z0-9-]{0,80}\\.(jpg|jpeg|png|webp)");

    private PhotoUrls() {
    }

    /** Browser path for a stored photo URL. Unrelated values are returned unchanged. */
    public static String browserPath(String stored) {
        String key = objectKey(stored, DEFAULT_PUBLIC_BASE);
        if (!isAllowedKey(key)) {
            return stored;
        }
        return MEDIA_PREFIX + key;
    }

    /**
     * Object key for a new {@code /media/...} path or an older Floci URL.
     * Returns null when {@code stored} is not one of those.
     */
    public static String objectKey(String stored, String publicBaseUrl) {
        if (stored == null || stored.isBlank()) {
            return null;
        }
        if (stored.startsWith(MEDIA_PREFIX)) {
            return stored.substring(MEDIA_PREFIX.length());
        }
        String base = stripTrailingSlash(publicBaseUrl);
        if (base != null && !base.isEmpty() && stored.startsWith(base + "/")) {
            return stored.substring(base.length() + 1);
        }
        int marker = stored.indexOf("/matching-photos/");
        if (marker >= 0) {
            return stored.substring(marker + "/matching-photos/".length());
        }
        return null;
    }

    /** True when {@code key} is {@code users/{id}/{file}} with a jpeg, png, or webp extension. */
    public static boolean isAllowedKey(String key) {
        return key != null && KEY.matcher(key).matches();
    }

    private static String stripTrailingSlash(String value) {
        if (value != null && value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }
}
