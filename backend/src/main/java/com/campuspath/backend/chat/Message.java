package com.campuspath.backend.chat;

import java.time.Duration;
import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "messages", schema = "public")
public class Message {

    public static final Duration EDIT_WINDOW = Duration.ofMinutes(120);
    public static final Duration DELETE_WINDOW = Duration.ofMinutes(60);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "message_id")
    private Integer id;

    @Column(name = "conversation_id", nullable = false)
    private Integer conversationId;

    @Column(name = "sender_id", nullable = false)
    private Integer senderId;

    @Column(name = "message_text")
    private String text;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    @Column(name = "edited_at")
    private Instant editedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected Message() { }

    public Message(Integer conversationId, Integer senderId, String text) {
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.text = text;
        this.sentAt = Instant.now();
    }

    public Integer getId() { return id; }
    public Integer getConversationId() { return conversationId; }
    public Integer getSenderId() { return senderId; }
    public String getText() { return text; }
    public Instant getSentAt() { return sentAt; }
    public Instant getEditedAt() { return editedAt; }
    public Instant getDeletedAt() { return deletedAt; }
    public boolean isDeleted() { return deletedAt != null; }

    public boolean canEdit(Instant now) {
        return !isDeleted() && !now.isAfter(sentAt.plus(EDIT_WINDOW));
    }

    public boolean canDelete(Instant now) {
        return !isDeleted() && !now.isAfter(sentAt.plus(DELETE_WINDOW));
    }

    public void edit(String newText, Instant now) {
        this.text = newText;
        this.editedAt = now;
    }

    public void delete(Instant now) {
        this.deletedAt = now;
    }
}