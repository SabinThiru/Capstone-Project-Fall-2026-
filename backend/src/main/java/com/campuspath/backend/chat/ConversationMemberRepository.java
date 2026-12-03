package com.campuspath.backend.chat;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationMemberRepository extends JpaRepository<ConversationMember, ConversationMemberId> {

    Optional<ConversationMember> findByConversationIdAndUserIdAndLeftAtIsNull(Integer conversationId, Integer userId);

    List<ConversationMember> findByConversationIdAndLeftAtIsNull(Integer conversationId);
}