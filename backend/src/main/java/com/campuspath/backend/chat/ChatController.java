package com.campuspath.backend.chat;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.campuspath.backend.chat.ChatDtos.*;

@RestController
@RequestMapping("/api/chats")
public class ChatController {

    private final ChatService chats;

    public ChatController(ChatService chats) {
        this.chats = chats;
    }

    @GetMapping
    public List<ChatSummary> list(@AuthenticationPrincipal Jwt jwt) {
        return chats.list(jwt.getSubject());
    }

    @GetMapping("/people")
    public List<PersonResponse> searchPeople(@AuthenticationPrincipal Jwt jwt,
                                             @RequestParam(name = "q", required = false) String query) {
        return chats.searchPeople(jwt.getSubject(), query);
    }

    @PostMapping("/direct")
    public ChatSummary startDirect(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody StartDirectRequest req) {
        return chats.startDirect(jwt.getSubject(), req);
    }

    @PostMapping("/group")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatSummary createGroup(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateGroupRequest req) {
        return chats.createGroup(jwt.getSubject(), req);
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer id) {
        chats.markRead(jwt.getSubject(), id);
    }

    @GetMapping("/{id}/messages")
    public List<MessageResponse> messages(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer id,
                                          @RequestParam(name = "before", required = false) Integer before,
                                          @RequestParam(name = "limit", required = false) Integer limit) {
        return chats.messages(jwt.getSubject(), id, before, limit);
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse send(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer id,
                                @Valid @RequestBody SendMessageRequest req) {
        return chats.send(jwt.getSubject(), id, req);
    }

    @PatchMapping("/{id}/messages/{messageId}")
    public MessageResponse edit(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer id,
                                @PathVariable Integer messageId, @Valid @RequestBody SendMessageRequest req) {
        return chats.edit(jwt.getSubject(), id, messageId, req);
    }

    @DeleteMapping("/{id}/messages/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer id, @PathVariable Integer messageId) {
        chats.delete(jwt.getSubject(), id, messageId);
    }
}