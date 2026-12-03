package com.campuspath.backend.chat;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campuspath.backend.chat.ChatDtos.*;
import com.campuspath.backend.common.ApiException;
import com.campuspath.backend.user.CurrentUserService;
import com.campuspath.backend.user.User;
import com.campuspath.backend.user.UserRepository;

@Service
public class ChatService {

    static final int DEFAULT_PAGE = 50;
    static final int MAX_PAGE = 100;

    private final CurrentUserService currentUser;
    private final UserRepository users;
    private final ConversationRepository conversations;
    private final ConversationMemberRepository members;
    private final MessageRepository messages;

    public ChatService(CurrentUserService currentUser, UserRepository users, ConversationRepository conversations,
                       ConversationMemberRepository members, MessageRepository messages) {
        this.currentUser = currentUser;
        this.users = users;
        this.conversations = conversations;
        this.members = members;
        this.messages = messages;
    }


    @Transactional(readOnly = true)
    public List<PersonResponse> searchPeople(String sub, String query) {
        User me = currentUser.require(sub);
        String q = query == null ? "" : query.trim();
        if (q.length() < 2) {
            return List.of();
        }
        return users.findTop20ByUniversity_IdAndFullNameContainingIgnoreCaseOrderByFullNameAsc(me.getUniversity().getId(), q)
                .stream()
                .filter(u -> !u.getId().equals(me.getId()))
                .map(u -> new PersonResponse(u.getId(), u.getFullName()))
                .toList();
    }


    @Transactional(readOnly = true)
    public List<ChatSummary> list(String sub) {
        Integer me = currentUser.requireId(sub);
        return conversations.findActiveForUser(me).stream()
                .map(c -> summarize(c, me))
                .sorted(Comparator.comparing(ChatSummary::lastActivityAt).reversed())
                .toList();
    }

    @Transactional
    public ChatSummary startDirect(String sub, StartDirectRequest req) {
        User me = currentUser.require(sub);
        if (req.userId().equals(me.getId())) {
            throw ApiException.badRequest("You can't start a chat with yourself");
        }
        User other = requireClassmate(me, req.userId());

        Conversation chat = conversations
                .findByTypeAndDirectUser1AndDirectUser2(Conversation.DIRECT,
                        Math.min(me.getId(), other.getId()), Math.max(me.getId(), other.getId()))
                .orElseGet(() -> {
                    Conversation created = conversations.save(Conversation.direct(me.getId(), me.getId(), other.getId()));
                    members.save(new ConversationMember(created.getId(), me.getId(), ConversationMember.MEMBER));
                    members.save(new ConversationMember(created.getId(), other.getId(), ConversationMember.MEMBER));
                    return created;
                });
        return summarize(chat, me.getId());
    }

    @Transactional
    public ChatSummary createGroup(String sub, CreateGroupRequest req) {
        User me = currentUser.require(sub);
        String name = req.name().trim();

        Set<Integer> others = new LinkedHashSet<>(req.memberIds());
        others.remove(me.getId());
        if (others.isEmpty()) {
            throw ApiException.badRequest("Add at least one other person");
        }
        for (Integer id : others) {
            requireClassmate(me, id);
        }

        Conversation group = conversations.save(Conversation.group(me.getId(), name));
        members.save(new ConversationMember(group.getId(), me.getId(), ConversationMember.ADMIN));
        for (Integer id : others) {
            members.save(new ConversationMember(group.getId(), id, ConversationMember.MEMBER));
        }
        return summarize(group, me.getId());
    }

    @Transactional
    public void markRead(String sub, Integer conversationId) {
        requireMembership(currentUser.requireId(sub), conversationId).markRead();
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> messages(String sub, Integer conversationId, Integer beforeId, Integer limit) {
        Integer me = currentUser.requireId(sub);
        requireMembership(me, conversationId);

        int size = limit == null ? DEFAULT_PAGE : Math.max(1, Math.min(limit, MAX_PAGE));
        PageRequest page = PageRequest.of(0, size);
        List<Message> newestFirst = beforeId == null
                ? messages.findByConversationIdOrderByIdDesc(conversationId, page)
                : messages.findByConversationIdAndIdLessThanOrderByIdDesc(conversationId, beforeId, page);

        List<Message> oldestFirst = new ArrayList<>(newestFirst);
        Collections.reverse(oldestFirst);
        Map<Integer, String> names = namesOf(oldestFirst.stream().map(Message::getSenderId).toList());
        return oldestFirst.stream().map(m -> toResponse(m, me, names)).toList();
    }

    @Transactional
    public MessageResponse send(String sub, Integer conversationId, SendMessageRequest req) {
        Integer me = currentUser.requireId(sub);
        ConversationMember membership = requireMembership(me, conversationId);

        Message saved = messages.save(new Message(conversationId, me, req.text().trim()));
        membership.markRead();
        return toResponse(saved, me, namesOf(List.of(me)));
    }

    @Transactional
    public MessageResponse edit(String sub, Integer conversationId, Integer messageId, SendMessageRequest req) {
        Integer me = currentUser.requireId(sub);
        Message message = requireOwnMessage(me, conversationId, messageId);
        Instant now = Instant.now();
        if (message.isDeleted()) {
            throw ApiException.badRequest("This message was deleted");
        }
        if (!message.canEdit(now)) {
            throw ApiException.badRequest("Messages can only be edited within 2 hours of sending");
        }
        message.edit(req.text().trim(), now);
        return toResponse(message, me, namesOf(List.of(me)));
    }

    @Transactional
    public void delete(String sub, Integer conversationId, Integer messageId) {
        Integer me = currentUser.requireId(sub);
        Message message = requireOwnMessage(me, conversationId, messageId);
        Instant now = Instant.now();
        if (message.isDeleted()) {
            return;
        }
        if (!message.canDelete(now)) {
            throw ApiException.badRequest("Messages can only be deleted within 1 hour of sending");
        }
        message.delete(now);
    }


    private ChatSummary summarize(Conversation chat, Integer me) {
        ConversationMember mine = requireMembership(me, chat.getId());
        List<ConversationMember> active = members.findByConversationIdAndLeftAtIsNull(chat.getId());
        Map<Integer, String> names = namesOf(active.stream().map(ConversationMember::getUserId).toList());

        List<PersonResponse> people = active.stream()
                .map(m -> new PersonResponse(m.getUserId(), names.get(m.getUserId())))
                .toList();

        String title = chat.isDirect()
                ? people.stream().filter(p -> !p.id().equals(me)).map(PersonResponse::fullName)
                        .findFirst().orElse("Direct message")
                : chat.getName();

        Optional<Message> last = messages.findFirstByConversationIdOrderByIdDesc(chat.getId());
        MessageResponse lastMessage = last
                .map(m -> toResponse(m, me, names.containsKey(m.getSenderId()) ? names : namesOf(List.of(m.getSenderId()))))
                .orElse(null);

        long unread = mine.getLastReadAt() == null
                ? messages.countByConversationIdAndSenderIdNotAndDeletedAtIsNull(chat.getId(), me)
                : messages.countByConversationIdAndSenderIdNotAndDeletedAtIsNullAndSentAtAfter(
                        chat.getId(), me, mine.getLastReadAt());

        Instant lastActivity = last.map(Message::getSentAt).orElse(chat.getCreatedAt());
        return new ChatSummary(chat.getId(), chat.getType(), title, people, lastMessage, unread, lastActivity);
    }

    private MessageResponse toResponse(Message m, Integer me, Map<Integer, String> names) {
        return new MessageResponse(
                m.getId(),
                m.getConversationId(),
                new PersonResponse(m.getSenderId(), names.getOrDefault(m.getSenderId(), "Former member")),
                m.isDeleted() ? null : m.getText(),
                m.getSentAt(),
                m.getEditedAt(),
                m.isDeleted(),
                m.getSenderId().equals(me));
    }

    private Map<Integer, String> namesOf(Collection<Integer> ids) {
        return users.findAllById(new HashSet<>(ids)).stream()
                .collect(Collectors.toMap(User::getId, User::getFullName, (a, b) -> a));
    }

    private ConversationMember requireMembership(Integer userId, Integer conversationId) {
        return members.findByConversationIdAndUserIdAndLeftAtIsNull(conversationId, userId)
                .orElseThrow(() -> ApiException.notFound("Chat not found"));
    }

    private Message requireOwnMessage(Integer me, Integer conversationId, Integer messageId) {
        requireMembership(me, conversationId);
        Message message = messages.findByIdAndConversationId(messageId, conversationId)
                .orElseThrow(() -> ApiException.notFound("Message not found"));
        if (!message.getSenderId().equals(me)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only change your own messages");
        }
        return message;
    }

    private User requireClassmate(User me, Integer userId) {
        User other = users.findById(userId)
                .orElseThrow(() -> ApiException.notFound("That student doesn't have a CampusPath profile"));
        if (!other.getUniversity().getId().equals(me.getUniversity().getId())) {
            throw ApiException.badRequest("You can only message students at your university");
        }
        return other;
    }
}