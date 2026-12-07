package com.hutech.matching.service;

import org.springframework.web.multipart.MultipartFile;

public interface PhotoStorage {

    /** Upload the file and return the public URL stored on Photo.url. */
    String store(Long userId, MultipartFile file);

    /** Upload raw image bytes and return the public URL stored on Photo.url. */
    String storeBytes(Long userId, byte[] content, String contentType);

    /** Delete the object when the URL belongs to this bucket. Other URLs are ignored. */
    void delete(String url);
}
