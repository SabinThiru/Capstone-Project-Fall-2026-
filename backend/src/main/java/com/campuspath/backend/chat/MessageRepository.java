package com.campuspath.backend.chat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, Integer> {

    List<Message> findByConversationIdOrderByIdDesc(Integer conversationId, Pageable page);

    List<Message> findByConversationIdAndIdLessThanOrderByIdDesc(Integer conversationId, Integer beforeId, Pageable page);

    Optional<Message> findFirstByConversationIdOrderByIdDesc(Integer conversationId);

    Optional<Message> findByIdAndConversationId(Integer id, Integer conversationId);

    long countByConversationIdAndSenderIdNotAndDeletedAtIsNull(Integer conversationId, Integer senderId);

    long countByConversationIdAndSenderIdNotAndDeletedAtIsNullAndSentAtAfter(Integer conversationId, Integer senderId, Instant after);
}