package com.hutech.matching.config;

import com.hutech.matching.model.Photo;
import com.hutech.matching.repository.PhotoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rewrites stored photo URLs to the configured public base URL.
 * Existing rows may still point at http://localhost:4566 after a local seed.
 */
@Component
@Profile("prod")
@Order(1)
public class PhotoUrlNormalizer implements CommandLineRunner {

    private static final String MARKER = "/matching-photos/";

    private final PhotoRepository photoRepository;
    private final String publicBaseUrl;

    public PhotoUrlNormalizer(PhotoRepository photoRepository,
                              @Value("${app.s3.public-base-url}") String publicBaseUrl) {
        this.photoRepository = photoRepository;
        this.publicBaseUrl = stripTrailingSlash(publicBaseUrl);
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (Photo photo : photoRepository.findAll()) {
            String url = photo.getUrl();
            if (url == null) {
                continue;
            }
            int markerAt = url.indexOf(MARKER);
            if (markerAt < 0) {
                continue;
            }
            String key = url.substring(markerAt + MARKER.length());
            String normalized = publicBaseUrl + "/" + key;
            if (!normalized.equals(url)) {
                photo.setUrl(normalized);
            }
        }
    }

    private static String stripTrailingSlash(String value) {
        if (value != null && value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }
}
