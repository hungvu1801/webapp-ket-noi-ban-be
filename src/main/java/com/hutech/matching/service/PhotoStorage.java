package com.hutech.matching.service;

import org.springframework.web.multipart.MultipartFile;

public interface PhotoStorage {

    /** Upload the file and return the public URL stored on Photo.url. */
    String store(Long userId, MultipartFile file);

    /** Delete the object when the URL belongs to this bucket. Other URLs are ignored. */
    void delete(String url);
}
