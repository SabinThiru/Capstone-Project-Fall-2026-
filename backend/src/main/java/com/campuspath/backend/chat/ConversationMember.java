package com.campuspath.backend.chat;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "conversation_members", schema = "public")
@IdClass(ConversationMemberId.class)
public class ConversationMember {

    public static final String ADMIN = "admin";
    public static final String MEMBER = "member";

    @Id
    @Column(name = "conversation_id")
    private Integer conversationId;

    @Id
    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "member_role", nullable = false, length = 10)
    private String role;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @Column(name = "last_read_at")
    private Instant lastReadAt;

    @Column(name = "left_at")
    private Instant leftAt;

    protected ConversationMember() { }

    public ConversationMember(Integer conversationId, Integer userId, String role) {
        this.conversationId = conversationId;
        this.userId = userId;
        this.role = role;
        this.joinedAt = Instant.now();
    }

    public Integer getConversationId() { return conversationId; }
    public Integer getUserId() { return userId; }
    public String getRole() { return role; }
    public Instant getJoinedAt() { return joinedAt; }
    public Instant getLastReadAt() { return lastReadAt; }
    public Instant getLeftAt() { return leftAt; }

    public void markRead() {
        Instant now = Instant.now();
        this.lastReadAt = now.isBefore(joinedAt) ? joinedAt : now;
    }
}