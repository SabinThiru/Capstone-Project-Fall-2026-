package com.campuspath.backend.chat;

import java.io.Serializable;
import java.util.Objects;

public class ConversationMemberId implements Serializable {

    private Integer conversationId;
    private Integer userId;

    public ConversationMemberId() { }

    public ConversationMemberId(Integer conversationId, Integer userId) {
        this.conversationId = conversationId;
        this.userId = userId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ConversationMemberId other)) return false;
        return Objects.equals(conversationId, other.conversationId) && Objects.equals(userId, other.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(conversationId, userId);
    }
}