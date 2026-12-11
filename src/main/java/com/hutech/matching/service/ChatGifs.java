package com.hutech.matching.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Bộ GIF có sẵn trong ứng dụng. Tin nhắn GIF chỉ được trỏ vào các file này. */
public final class ChatGifs {

    public static final class Item {
        private final String url;
        private final String label;

        public Item(String url, String label) {
            this.url = url;
            this.label = label;
        }

        public String getUrl() { return url; }
        public String getLabel() { return label; }
        public String getToken() { return "gif:" + url; }
    }

    private static final List<Item> ALL = List.of(
            new Item("/gif/smile.gif", "Cười"),
            new Item("/gif/laugh.gif", "Cười lớn"),
            new Item("/gif/love.gif", "Tim"),
            new Item("/gif/kiss.gif", "Hôn"),
            new Item("/gif/cry.gif", "Khóc"),
            new Item("/gif/angry.gif", "Giận"),
            new Item("/gif/thumb.gif", "Thích"),
            new Item("/gif/party.gif", "Ăn mừng"),
            new Item("/gif/fire.gif", "Lửa"),
            new Item("/gif/wave.gif", "Vẫy tay"),
            new Item("/gif/wow.gif", "Ngạc nhiên"),
            new Item("/gif/cool.gif", "Ngầu")
    );

    private static final Set<String> TOKENS = ALL.stream()
            .map(Item::getToken)
            .collect(Collectors.toUnmodifiableSet());

    private ChatGifs() { }

    public static List<Item> all() { return ALL; }

    public static boolean isToken(String body) {
        return body != null && TOKENS.contains(body);
    }

    public static String url(String body) {
        return isToken(body) ? body.substring(4) : null;
    }

    public static String preview(String body) {
        return isToken(body) ? "GIF" : body;
    }
}
