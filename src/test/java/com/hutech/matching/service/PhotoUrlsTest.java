package com.hutech.matching.service;

import com.hutech.matching.model.Photo;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhotoUrlsTest {

    private static final String KEY = "users/3/abc.jpg";
    private static final String FLOCI = "http://localhost:4566/matching-photos/" + KEY;

    @Test
    void browserPath_rewritesFlociUrl() {
        assertThat(PhotoUrls.browserPath(FLOCI)).isEqualTo("/media/" + KEY);
    }

    @Test
    void browserPath_rewritesAnyHostThatUsesTheBucketPath() {
        String stored = "http://203.0.113.10:4566/matching-photos/" + KEY;
        assertThat(PhotoUrls.browserPath(stored)).isEqualTo("/media/" + KEY);
    }

    @Test
    void browserPath_keepsAnAppPath() {
        assertThat(PhotoUrls.browserPath("/media/" + KEY)).isEqualTo("/media/" + KEY);
    }

    @Test
    void browserPath_leavesUnrelatedUrlsAlone() {
        assertThat(PhotoUrls.browserPath("/profileImage/a.jpg")).isEqualTo("/profileImage/a.jpg");
        assertThat(PhotoUrls.browserPath(null)).isNull();
        assertThat(PhotoUrls.browserPath("  ")).isEqualTo("  ");
    }

    @Test
    void photoGetter_rewritesWithoutRequiringADatabaseUpdate() {
        Photo photo = new Photo(FLOCI, true);
        assertThat(photo.getUrl()).isEqualTo("/media/" + KEY);
    }

    @Test
    void objectKey_readsACustomPublicBase() {
        String base = "https://cdn.example.com/files/";
        String stored = "https://cdn.example.com/files/" + KEY;
        assertThat(PhotoUrls.objectKey(stored, base)).isEqualTo(KEY);
    }

    @Test
    void allowedKeys_acceptJpegPngAndWebp() {
        assertThat(PhotoUrls.isAllowedKey("users/12/11111111-1111-1111-1111-111111111111.jpg")).isTrue();
        assertThat(PhotoUrls.isAllowedKey("users/1/test.png")).isTrue();
        assertThat(PhotoUrls.isAllowedKey("users/1/test.webp")).isTrue();
        assertThat(PhotoUrls.isAllowedKey("users/1/test.jpeg")).isTrue();
    }

    @Test
    void allowedKeys_rejectTraversalWrongTypeAndMissingIds() {
        assertThat(PhotoUrls.isAllowedKey("users/3/../secret.jpg")).isFalse();
        assertThat(PhotoUrls.isAllowedKey("users/3/a.jpg/extra")).isFalse();
        assertThat(PhotoUrls.isAllowedKey("users/abc/a.jpg")).isFalse();
        assertThat(PhotoUrls.isAllowedKey("users/3/a.gif")).isFalse();
        assertThat(PhotoUrls.isAllowedKey("other/3/a.jpg")).isFalse();
        assertThat(PhotoUrls.isAllowedKey(null)).isFalse();
        assertThat(PhotoUrls.isAllowedKey("")).isFalse();
    }
}
