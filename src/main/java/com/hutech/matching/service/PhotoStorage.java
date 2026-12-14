package com.hutech.matching.service;

import org.springframework.web.multipart.MultipartFile;

public interface PhotoStorage {

    /** Upload the file and return the app path stored on Photo.url. */
    String store(Long userId, MultipartFile file);

    /** Upload raw image bytes and return the app path stored on Photo.url. */
    String storeBytes(Long userId, byte[] content, String contentType);

    /** Read an object previously stored under {@code key}. */
    StoredPhoto load(String key);

    /** Delete the object when the URL belongs to this bucket. Other URLs are ignored. */
    void delete(String url);
}
