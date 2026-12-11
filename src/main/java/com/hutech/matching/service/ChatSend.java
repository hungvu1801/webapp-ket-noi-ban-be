package com.hutech.matching.service;

/** Nội dung client gửi lên /app/chat.send. */
public class ChatSend {

    private Long recipientId;
    private String body;

    public Long getRecipientId() { return recipientId; }
    public void setRecipientId(Long recipientId) { this.recipientId = recipientId; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
}
