package com.hutech.matching.service;

import com.hutech.matching.exception.ResourceNotFoundException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@Profile("test")
public class NoOpPhotoStorage implements PhotoStorage {

    public static final byte[] TEST_BYTES = new byte[] {1, 2, 3};

    @Override
    public String store(Long userId, MultipartFile file) {
        return PhotoUrls.MEDIA_PREFIX + "users/" + userId + "/test.jpg";
    }

    @Override
    public String storeBytes(Long userId, byte[] content, String contentType) {
        return PhotoUrls.MEDIA_PREFIX + "users/" + userId + "/test.jpg";
    }

    @Override
    public StoredPhoto load(String key) {
        if (!PhotoUrls.isAllowedKey(key)) {
            throw new ResourceNotFoundException("Photo not found");
        }
        return new StoredPhoto(TEST_BYTES, "image/jpeg");
    }

    @Override
    public void delete(String url) {
        // Tests do not talk to Floci.
    }
}
