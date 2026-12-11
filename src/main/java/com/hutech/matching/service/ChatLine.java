package com.hutech.matching.service;

/** Một dòng tin nhắn gửi xuống trang và qua socket. */
public class ChatLine {

    private Long id;
    private Long senderId;
    private Long recipientId;
    private String senderName;
    private String body;
    private String sentAt;
    private String error;

    public static ChatLine error(String message) {
        ChatLine line = new ChatLine();
        line.error = message;
        return line;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSenderId() { return senderId; }
    public void setSenderId(Long senderId) { this.senderId = senderId; }
    public Long getRecipientId() { return recipientId; }
    public void setRecipientId(Long recipientId) { this.recipientId = recipientId; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public boolean isGif() { return ChatGifs.isToken(body); }
    public String getGifUrl() { return ChatGifs.url(body); }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getSentAt() { return sentAt; }
    public void setSentAt(String sentAt) { this.sentAt = sentAt; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
}
