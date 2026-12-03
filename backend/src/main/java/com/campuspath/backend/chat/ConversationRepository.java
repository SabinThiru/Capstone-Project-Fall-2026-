package com.campuspath.backend.chat;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, Integer> {

    Optional<Conversation> findByTypeAndDirectUser1AndDirectUser2(String type, Integer directUser1, Integer directUser2);

    @Query("""
            SELECT c FROM Conversation c
            WHERE c.id IN (SELECT m.conversationId FROM ConversationMember m
                           WHERE m.userId = :userId AND m.leftAt IS NULL)
            """)
    List<Conversation> findActiveForUser(@Param("userId") Integer userId);
}