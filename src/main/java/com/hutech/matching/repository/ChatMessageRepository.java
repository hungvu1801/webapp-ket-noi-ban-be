package com.hutech.matching.repository;

import com.hutech.matching.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("""
            select m from ChatMessage m
            where (m.sender.id = :a and m.recipient.id = :b)
               or (m.sender.id = :b and m.recipient.id = :a)
            order by m.sentAt asc, m.id asc
            """)
    List<ChatMessage> findThread(@Param("a") Long a, @Param("b") Long b);

    List<ChatMessage> findBySender_IdOrRecipient_IdOrderBySentAtDesc(Long senderId, Long recipientId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from ChatMessage m where m.sender.id = :id or m.recipient.id = :id")
    void deleteInvolving(@Param("id") Long id);
}
