package com.campuspath.backend.chat;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ChatFlowTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    private Integer aliceId;
    private Integer bobId;
    private Integer carolId;

    private static RequestPostProcessor as(String sub) {
        return jwt().jwt(j -> j.subject(sub).claim("email", sub + "@my.unt.edu"));
    }

    private Integer createStudent(String sub, String name, String euid) throws Exception {
        String body = mvc.perform(post("/api/users/me").with(as(sub))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"universityId": 1, "fullName": "%s", "euid": "%s", "acceptedTerms": true}
                                """.formatted(name, euid)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private Integer startDirect(String sub, Integer otherId) throws Exception {
        String body = mvc.perform(post("/api/chats/direct").with(as(sub))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": " + otherId + "}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private Integer send(String sub, Integer chatId, String text) throws Exception {
        String body = mvc.perform(post("/api/chats/" + chatId + "/messages").with(as(sub))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"" + text + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @BeforeEach
    void students() throws Exception {
        aliceId = createStudent("chat-alice", "Alice Chat", "ac0001");
        bobId = createStudent("chat-bob", "Bob Chat", "bc0002");
        carolId = createStudent("chat-carol", "Carol Chat", "cc0003");
    }

    @Test
    void noTokenIs401() throws Exception {
        mvc.perform(get("/api/chats")).andExpect(status().isUnauthorized());
    }

    @Test
    void directChatIsCreatedOnceAndReusedFromEitherSide() throws Exception {
        Integer first = startDirect("chat-alice", bobId);
        Integer again = startDirect("chat-alice", bobId);
        Integer fromBob = startDirect("chat-bob", aliceId);

        org.assertj.core.api.Assertions.assertThat(again).isEqualTo(first);
        org.assertj.core.api.Assertions.assertThat(fromBob).isEqualTo(first);

        mvc.perform(get("/api/chats").with(as("chat-alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("direct"))
                .andExpect(jsonPath("$[0].name").value("Bob Chat"))
                .andExpect(jsonPath("$[0].members.length()").value(2));
    }

    @Test
    void cantChatWithYourself() throws Exception {
        mvc.perform(post("/api/chats/direct").with(as("chat-alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": " + aliceId + "}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void messagesShowUpAsUnreadUntilRead() throws Exception {
        Integer chat = startDirect("chat-alice", bobId);
        send("chat-alice", chat, "Hey Bob");

        mvc.perform(get("/api/chats").with(as("chat-bob")))
                .andExpect(jsonPath("$[0].unreadCount").value(1))
                .andExpect(jsonPath("$[0].lastMessage.text").value("Hey Bob"))
                .andExpect(jsonPath("$[0].lastMessage.sender.fullName").value("Alice Chat"));

        mvc.perform(get("/api/chats").with(as("chat-alice")))
                .andExpect(jsonPath("$[0].unreadCount").value(0));

        mvc.perform(get("/api/chats/" + chat + "/messages").with(as("chat-bob")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].text").value("Hey Bob"))
                .andExpect(jsonPath("$[0].mine").value(false));

        mvc.perform(post("/api/chats/" + chat + "/read").with(as("chat-bob")))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/chats").with(as("chat-bob")))
                .andExpect(jsonPath("$[0].unreadCount").value(0));
    }

    @Test
    void messagesComeBackOldestFirstAndPage() throws Exception {
        Integer chat = startDirect("chat-alice", bobId);
        send("chat-alice", chat, "one");
        send("chat-bob", chat, "two");
        Integer third = send("chat-alice", chat, "three");

        mvc.perform(get("/api/chats/" + chat + "/messages").with(as("chat-alice")))
                .andExpect(jsonPath("$[0].text").value("one"))
                .andExpect(jsonPath("$[2].text").value("three"));

        mvc.perform(get("/api/chats/" + chat + "/messages?before=" + third + "&limit=1").with(as("chat-alice")))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].text").value("two"));
    }

    @Test
    void outsidersCantSeeOrPostInAChat() throws Exception {
        Integer chat = startDirect("chat-alice", bobId);

        mvc.perform(get("/api/chats/" + chat + "/messages").with(as("chat-carol")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/chats/" + chat + "/messages").with(as("chat-carol"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"let me in\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyTheSenderCanEditOrDelete() throws Exception {
        Integer chat = startDirect("chat-alice", bobId);
        Integer message = send("chat-alice", chat, "typo hre");

        mvc.perform(patch("/api/chats/" + chat + "/messages/" + message).with(as("chat-bob"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"hacked\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/chats/" + chat + "/messages/" + message).with(as("chat-alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"typo here\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("typo here"))
                .andExpect(jsonPath("$.editedAt").exists());

        mvc.perform(delete("/api/chats/" + chat + "/messages/" + message).with(as("chat-alice")))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/chats/" + chat + "/messages").with(as("chat-bob")))
                .andExpect(jsonPath("$[0].deleted").value(true))
                .andExpect(jsonPath("$[0].text").doesNotExist());
    }

    @Test
    void emptyMessageIs400() throws Exception {
        Integer chat = startDirect("chat-alice", bobId);
        mvc.perform(post("/api/chats/" + chat + "/messages").with(as("chat-alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.text").exists());
    }

    @Test
    void groupChatNeedsANameAndOtherPeople() throws Exception {
        mvc.perform(post("/api/chats/group").with(as("chat-alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"memberIds\": [" + bobId + "]}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/chats/group").with(as("chat-alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Study group\", \"memberIds\": [" + aliceId + "]}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/chats/group").with(as("chat-alice"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"  Study group  \", \"memberIds\": [" + bobId + ", " + carolId + "]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("group"))
                .andExpect(jsonPath("$.name").value("Study group"))
                .andExpect(jsonPath("$.members.length()").value(3));
    }

    @Test
    void peopleSearchFindsClassmatesButNotYou() throws Exception {
        mvc.perform(get("/api/chats/people?q=chat").with(as("chat-alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.fullName == 'Bob Chat')]").exists())
                .andExpect(jsonPath("$[?(@.fullName == 'Alice Chat')]").doesNotExist());

        mvc.perform(get("/api/chats/people?q=a").with(as("chat-alice")))
                .andExpect(jsonPath("$.length()").value(0));
    }
}