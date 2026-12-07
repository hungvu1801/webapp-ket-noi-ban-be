package com.hutech.matching.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@Profile("test")
public class NoOpPhotoStorage implements PhotoStorage {

    @Override
    public String store(Long userId, MultipartFile file) {
        return "http://localhost:4566/matching-photos/users/" + userId + "/test.jpg";
    }

    @Override
    public String storeBytes(Long userId, byte[] content, String contentType) {
        return "http://localhost:4566/matching-photos/users/" + userId + "/test.jpg";
    }

    @Override
    public void delete(String url) {
        // Tests do not talk to Floci.
    }
}
