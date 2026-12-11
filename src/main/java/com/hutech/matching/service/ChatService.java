package com.hutech.matching.service;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.ChatMessage;
import com.hutech.matching.model.Photo;
import com.hutech.matching.model.Role;
import com.hutech.matching.repository.ChatMessageRepository;
import com.hutech.matching.repository.MatchingRepository;
import com.hutech.matching.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    static final int MAX_BODY = 1000;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM");
    private static final DateTimeFormatter MATCHED_ON = DateTimeFormatter.ofPattern("d/M/yy");

    @Autowired
    private ChatMessageRepository messageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MatchingRepository matchingRepository;

    @Autowired
    private SimpMessagingTemplate messaging;

    @Transactional
    public ChatLine send(String username, Long recipientId, String body) {
        AppUser sender = requireUser(username);
        if (recipientId == null) {
            throw new BusinessException("Chỉ nhắn tin với người đã được ghép.");
        }
        AppUser recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new ResourceNotFoundException("Can not find User with id = " + recipientId));
        String text = requireBody(body);
        requirePair(sender, recipient);

        ChatMessage saved = new ChatMessage();
        saved.setSender(sender);
        saved.setRecipient(recipient);
        saved.setBody(text);
        saved.setSentAt(LocalDateTime.now());
        saved = messageRepository.save(saved);

        ChatLine line = toLine(saved);
        messaging.convertAndSendToUser(sender.getUsername(), "/queue/messages", line);
        messaging.convertAndSendToUser(recipient.getUsername(), "/queue/messages", line);
        return line;
    }

    public void notifyError(String username, String message) {
        messaging.convertAndSendToUser(username, "/queue/messages", ChatLine.error(message));
    }

    @Transactional
    public void removeUser(Long userId) {
        messageRepository.deleteInvolving(userId);
    }

    @Transactional(readOnly = true)
    public List<ChatThreadSummary> inbox(String username) {
        AppUser me = requireUser(username);
        List<ChatMessage> rows = messageRepository
                .findBySender_IdOrRecipient_IdOrderBySentAtDesc(me.getId(), me.getId());
        Map<Long, ChatThreadSummary> threads = new LinkedHashMap<>();
        for (ChatMessage row : rows) {
            AppUser other = row.getSender().getId().equals(me.getId()) ? row.getRecipient() : row.getSender();
            if (threads.containsKey(other.getId())) {
                continue;
            }
            threads.put(other.getId(), new ChatThreadSummary(
                    other.getId(), label(other), photoUrl(other), ChatGifs.preview(row.getBody()), format(row.getSentAt())));
        }
        return List.copyOf(threads.values());
    }

    @Transactional(readOnly = true)
    public ChatThreadView open(String username, Long otherId) {
        AppUser me = requireUser(username);
        AppUser other = userRepository.findById(otherId)
                .orElseThrow(() -> new ResourceNotFoundException("Can not find User with id = " + otherId));
        requirePair(me, other);
        List<ChatLine> lines = new ArrayList<>();
        for (ChatMessage row : messageRepository.findThread(me.getId(), other.getId())) {
            lines.add(toLine(row));
        }
        return new ChatThreadView(me.getId(), other.getId(), label(other), photoUrl(other),
                matchedOn(me.getId(), other.getId()), lines);
    }

    private void requirePair(AppUser sender, AppUser recipient) {
        if (sender.getId().equals(recipient.getId())) {
            throw new BusinessException("Không thể nhắn tin cho chính mình.");
        }
        if (isAdmin(sender) || isAdmin(recipient)) {
            throw new BusinessException("Tài khoản quản trị không tham gia chat.");
        }
        Long low = sender.getId() < recipient.getId() ? sender.getId() : recipient.getId();
        Long high = sender.getId() < recipient.getId() ? recipient.getId() : sender.getId();
        if (!matchingRepository.existsByUser1_IdAndUser2_Id(low, high)) {
            throw new BusinessException("Chỉ nhắn tin với người đã được ghép.");
        }
    }

    private static String requireBody(String body) {
        if (body == null || body.isBlank()) {
            throw new BusinessException("Tin nhắn không được để trống.");
        }
        String text = body.trim();
        if (ChatGifs.isToken(text)) {
            return text;
        }
        if (text.startsWith("gif:")) {
            throw new BusinessException("GIF không hợp lệ.");
        }
        if (text.length() > MAX_BODY) {
            throw new BusinessException("Tin nhắn tối đa 1000 ký tự.");
        }
        return text;
    }

    private AppUser requireUser(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("Can not find User " + username));
    }

    private static boolean isAdmin(AppUser user) {
        return user.getRole() != null && Role.ADMIN.equals(user.getRole().getName());
    }

    private static ChatLine toLine(ChatMessage message) {
        ChatLine line = new ChatLine();
        line.setId(message.getId());
        line.setSenderId(message.getSender().getId());
        line.setRecipientId(message.getRecipient().getId());
        line.setSenderName(label(message.getSender()));
        line.setBody(message.getBody());
        line.setSentAt(format(message.getSentAt()));
        return line;
    }

    private static String photoUrl(AppUser user) {
        Photo photo = user.getPrimaryPhoto();
        return photo == null ? null : photo.getUrl();
    }

    private static String label(AppUser user) {
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName();
        }
        return user.getUsername();
    }

    private String matchedOn(Long firstId, Long secondId) {
        Long low = firstId < secondId ? firstId : secondId;
        Long high = firstId < secondId ? secondId : firstId;
        return matchingRepository.findByUser1_IdAndUser2_Id(low, high)
                .map(match -> match.getCalculatedAt() == null ? "" : match.getCalculatedAt().format(MATCHED_ON))
                .orElse("");
    }

    private static String format(LocalDateTime time) {
        return time == null ? "" : time.format(TIME);
    }
}
