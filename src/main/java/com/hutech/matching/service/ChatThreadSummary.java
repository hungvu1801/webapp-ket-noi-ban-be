package com.hutech.matching.service;

/** Một cuộc trò chuyện trong danh sách tin nhắn. */
public class ChatThreadSummary {

    private final Long userId;
    private final String name;
    private final String photoUrl;
    private final String lastBody;
    private final String sentAt;

    public ChatThreadSummary(Long userId, String name, String photoUrl, String lastBody, String sentAt) {
        this.userId = userId;
        this.name = name;
        this.photoUrl = photoUrl;
        this.lastBody = lastBody;
        this.sentAt = sentAt;
    }

    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public String getPhotoUrl() { return photoUrl; }
    public String getLastBody() { return lastBody; }
    public String getSentAt() { return sentAt; }
}
