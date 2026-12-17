package com.govassist.backend.controller;

import com.govassist.backend.support.AbstractApiTest;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ConversationControllerTest extends AbstractApiTest {

    private UUID createConversation(UUID user, String title) throws Exception {
        String body = title == null ? "{}" : "{\"title\": \"" + title + "\"}";
        MvcResult result = postAs(user, "/api/conversations", body)
                .andExpect(status().isCreated())
                .andReturn();
        return readId(result, "$.id");
    }

    @Test
    void createReturns201WithLocationAndTitle() throws Exception {
        UUID user = UUID.randomUUID();

        MvcResult result = postAs(user, "/api/conversations", "{\"title\": \"Farmer schemes\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("Farmer schemes"))
                .andExpect(jsonPath("$.lastUpdated").exists())
                .andReturn();

        UUID id = readId(result, "$.id");
        assertThat(result.getResponse().getHeader("Location"))
                .isEqualTo("/api/conversations/" + id);
    }

    @Test
    void createWithoutBodyOrTitleUsesDefaultTitle() throws Exception {
        UUID user = UUID.randomUUID();

        mvc.perform(post("/api/conversations").with(asUser(user)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("New conversation"));

        postAs(user, "/api/conversations", "{\"title\": \"   \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("New conversation"));
    }

    @Test
    void createRejectsTooLongTitle() throws Exception {
        postAs(UUID.randomUUID(), "/api/conversations", "{\"title\": \"" + "t".repeat(201) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    void listReturnsOnlyTheCallersConversations() throws Exception {
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();

        UUID aliceConversation = createConversation(alice, "Alice's chat");
        createConversation(bob, "Bob's chat");

        getAs(alice, "/api/conversations")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceConversation.toString()))
                .andExpect(jsonPath("$[0].title").value("Alice's chat"));

        getAs(bob, "/api/conversations")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Bob's chat"));
    }

    @Test
    void listIgnoresTheOldUserIdQueryParameter() throws Exception {
        UUID alice = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();
        createConversation(alice, "Private");

        // Before this change, ?userId= let anyone read anyone's conversations.
        getAs(attacker, "/api/conversations?userId=" + alice)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void listRespectsLimit() throws Exception {
        UUID user = UUID.randomUUID();
        createConversation(user, "one");
        createConversation(user, "two");
        createConversation(user, "three");

        getAs(user, "/api/conversations?limit=2").andExpect(jsonPath("$", hasSize(2)));
        getAs(user, "/api/conversations?limit=0").andExpect(jsonPath("$", hasSize(1)));
        getAs(user, "/api/conversations").andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void getReturnsConversationWithMessagesList() throws Exception {
        UUID user = UUID.randomUUID();
        UUID id = createConversation(user, "Details");

        getAs(user, "/api/conversations/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.title").value("Details"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.messages", hasSize(0)));

        getAs(user, "/api/conversations/" + id + "/messages")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void otherUsersCannotReadAConversation() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID intruder = UUID.randomUUID();
        UUID id = createConversation(owner, "Secret");

        getAs(intruder, "/api/conversations/" + id)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED_RESOURCE_ACCESS"));

        getAs(intruder, "/api/conversations/" + id + "/messages")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownConversationLooksExactlyLikeSomeoneElsesConversation() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID intruder = UUID.randomUUID();
        UUID real = createConversation(owner, "Real");

        String forRealButNotOwned = getAs(intruder, "/api/conversations/" + real)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String forUnknown = getAs(intruder, "/api/conversations/" + UUID.randomUUID())
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        // Same status, same code, same message: IDs cannot be probed.
        assertThat(forRealButNotOwned.replaceAll("\"timestamp\":\"[^\"]*\",", ""))
                .isEqualTo(forUnknown.replaceAll("\"timestamp\":\"[^\"]*\",", ""));
    }

    @Test
    void ownerCanDelete_andItIsGoneAfterwards() throws Exception {
        UUID user = UUID.randomUUID();
        UUID id = createConversation(user, "To delete");

        deleteAs(user, "/api/conversations/" + id).andExpect(status().isNoContent());

        getAs(user, "/api/conversations/" + id).andExpect(status().isUnauthorized());
        getAs(user, "/api/conversations").andExpect(jsonPath("$", hasSize(0)));
        deleteAs(user, "/api/conversations/" + id).andExpect(status().isUnauthorized());
    }

    @Test
    void otherUsersCannotDeleteAConversation() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID intruder = UUID.randomUUID();
        UUID id = createConversation(owner, "Keep me");

        deleteAs(intruder, "/api/conversations/" + id).andExpect(status().isUnauthorized());

        getAs(owner, "/api/conversations/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Keep me"));
    }

    @Test
    void nonUuidPathIsABadRequest() throws Exception {
        getAs(UUID.randomUUID(), "/api/conversations/not-a-uuid")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }

    @Test
    void conversationEndpointsNeverCallTheRagService() throws Exception {
        UUID user = UUID.randomUUID();
        UUID id = createConversation(user, "No RAG");
        getAs(user, "/api/conversations").andExpect(status().isOk());
        getAs(user, "/api/conversations/" + id).andExpect(status().isOk());
        deleteAs(user, "/api/conversations/" + id).andExpect(status().isNoContent());

        verifyNoInteractions(ragClient);
    }

    @Test
    void locationHeaderIsPresentOnCreate() throws Exception {
        postAs(UUID.randomUUID(), "/api/conversations", "{}")
                .andExpect(header().exists("Location"));
    }
}
