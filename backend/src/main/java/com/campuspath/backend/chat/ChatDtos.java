package com.campuspath.backend.chat;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ChatDtos {

    private ChatDtos() { }

    public record StartDirectRequest(
            @NotNull(message = "Choose who to message") Integer userId) { }

    public record CreateGroupRequest(
            @NotBlank(message = "Group name is required")
            @Size(max = 200, message = "Group name must be at most 200 characters") String name,
            @NotEmpty(message = "Add at least one other person")
            @Size(max = 49, message = "A group can have at most 50 people") List<@NotNull Integer> memberIds) { }

    public record SendMessageRequest(
            @NotBlank(message = "Message can't be empty")
            @Size(max = 4000, message = "Message must be at most 4000 characters") String text) { }

    public record PersonResponse(Integer id, String fullName) { }

    public record MessageResponse(Integer id, Integer conversationId, PersonResponse sender, String text,
                                  Instant sentAt, Instant editedAt, boolean deleted, boolean mine) { }

    public record ChatSummary(Integer id, String type, String name, List<PersonResponse> members,
                              MessageResponse lastMessage, long unreadCount, Instant lastActivityAt) { }
}