package com.hutech.matching.service;

import java.util.List;

/** Trang một cuộc trò chuyện: đối phương và các tin đã lưu. */
public class ChatThreadView {

    private final Long meId;
    private final Long otherId;
    private final String otherName;
    private final String otherPhotoUrl;
    private final String matchedOn;
    private final List<ChatLine> lines;

    public ChatThreadView(Long meId, Long otherId, String otherName, String otherPhotoUrl,
                          String matchedOn, List<ChatLine> lines) {
        this.meId = meId;
        this.otherId = otherId;
        this.otherName = otherName;
        this.otherPhotoUrl = otherPhotoUrl;
        this.matchedOn = matchedOn;
        this.lines = lines;
    }

    public Long getMeId() { return meId; }
    public Long getOtherId() { return otherId; }
    public String getOtherName() { return otherName; }
    public String getOtherPhotoUrl() { return otherPhotoUrl; }
    public String getMatchedOn() { return matchedOn; }
    public List<ChatLine> getLines() { return lines; }
}
