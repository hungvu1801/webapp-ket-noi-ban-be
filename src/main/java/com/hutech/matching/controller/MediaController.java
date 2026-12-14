package com.hutech.matching.controller;

import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.service.PhotoStorage;
import com.hutech.matching.service.PhotoUrls;
import com.hutech.matching.service.StoredPhoto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MediaController {

    private final PhotoStorage photoStorage;

    public MediaController(PhotoStorage photoStorage) {
        this.photoStorage = photoStorage;
    }

    @GetMapping("/media/**")
    public ResponseEntity<byte[]> show(HttpServletRequest request) {
        String key = PhotoUrls.objectKey(requestPath(request), null);
        if (!PhotoUrls.isAllowedKey(key)) {
            return ResponseEntity.notFound().build();
        }
        try {
            StoredPhoto photo = photoStorage.load(key);
            return ResponseEntity.ok().contentType(mediaType(photo.contentType())).body(photo.content());
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    private static String requestPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String context = request.getContextPath();
        if (context != null && !context.isEmpty() && uri.startsWith(context)) {
            return uri.substring(context.length());
        }
        return uri;
    }

    private static MediaType mediaType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (IllegalArgumentException ex) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
