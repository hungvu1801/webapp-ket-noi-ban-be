package com.hutech.matching.service;

/** Image bytes read back from photo storage. */
public record StoredPhoto(byte[] content, String contentType) {
}
