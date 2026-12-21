package com.govassist.backend.controller;

import com.govassist.backend.dto.RagChatHistoryMessage;
import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.exception.RagServiceBadGatewayException;
import com.govassist.backend.exception.RagServiceNotConfiguredException;
import com.govassist.backend.exception.RagServiceUnavailableException;
import com.govassist.backend.support.AbstractApiTest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * POST /api/chat: validation, RAG forwarding, persistence of both messages,
 * continuing a conversation, ownership, failure handling and UTF-8.
 */
class ChatControllerTest extends AbstractApiTest {

    private static final String LADLI_ANSWER = "Ladli Behna pays Rs 1250 per month [1].";

    private RagChatRequest lastSentToRag() {
        ArgumentCaptor<RagChatRequest> captor = ArgumentCaptor.forClass(RagChatRequest.class);
        verify(ragClient, atLeastOnce()).chat(captor.capture());
        return captor.getValue();
    }

    // ------------------------------------------------------------ happy path

    @Test
    void chatReturnsAnswerAndSources_andStoresBothMessages() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.chat(any())).thenReturn(
                ragReply(LADLI_ANSWER, true, source(1, "Ladli Behna Yojana", "Madhya Pradesh")));

        MvcResult chat = postAs(user, "/api/chat", """
                {"question": "What is Ladli Behna Yojana?", "state": "Madhya Pradesh", "language": "en"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(LADLI_ANSWER))
                .andExpect(jsonPath("$.grounded").value(true))
                .andExpect(jsonPath("$.sources", hasSize(1)))
                .andExpect(jsonPath("$.sources[0].id").value(1))
                .andExpect(jsonPath("$.sources[0].scheme_name").value("Ladli Behna Yojana"))
                .andExpect(jsonPath("$.sources[0].state").value("Madhya Pradesh"))
                .andExpect(jsonPath("$.sources[0].verified_on").value("2026-12-01"))
                .andExpect(jsonPath("$.conversationId").exists())
                .andReturn();

        // What RAG received
        RagChatRequest sent = lastSentToRag();
        assertThat(sent.getQuestion()).isEqualTo("What is Ladli Behna Yojana?");
        assertThat(sent.getState()).isEqualTo("Madhya Pradesh");
        assertThat(sent.getLanguage()).isEqualTo("en");
        assertThat(sent.getHistory()).isEmpty();
        assertThat(sent.getConversationId()).isNull();

        // What was stored
        UUID conversationId = readId(chat, "$.conversationId");

        getAs(user, "/api/conversations/" + conversationId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("What is Ladli Behna Yojana?"))
                .andExpect(jsonPath("$.messages", hasSize(2)))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andExpect(jsonPath("$.messages[0].content").value("What is Ladli Behna Yojana?"))
                .andExpect(jsonPath("$.messages[0].grounded").value(nullValue()))
                .andExpect(jsonPath("$.messages[0].sources", hasSize(0)))
                .andExpect(jsonPath("$.messages[1].role").value("assistant"))
                .andExpect(jsonPath("$.messages[1].content").value(LADLI_ANSWER))
                .andExpect(jsonPath("$.messages[1].grounded").value(true))
                .andExpect(jsonPath("$.messages[1].sources", hasSize(1)))
                .andExpect(jsonPath("$.messages[1].sources[0].id").value(1))
                .andExpect(jsonPath("$.messages[1].sources[0].scheme_name").value("Ladli Behna Yojana"))
                .andExpect(jsonPath("$.messages[1].sources[0].state").value("Madhya Pradesh"))
                .andExpect(jsonPath("$.messages[1].sources[0].title").value("Official guidelines 1"))
                .andExpect(jsonPath("$.messages[1].sources[0].url").value("https://example.gov.in/scheme/1"))
                .andExpect(jsonPath("$.messages[1].sources[0].snippet").value("Snippet text 1"));

        getAs(user, "/api/conversations")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(conversationId.toString()))
                .andExpect(jsonPath("$[0].lastMessage").value(LADLI_ANSWER));
    }

    @Test
    void chatWorksWithJustAQuestion_asBefore() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.chat(any())).thenReturn(ragReply("answer", true));

        postAs(user, "/api/chat", "{\"question\": \"How do I apply for a ration card?\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("answer"))
                .andExpect(jsonPath("$.conversationId").exists());

        RagChatRequest sent = lastSentToRag();
        assertThat(sent.getState()).isNull();
        assertThat(sent.getLanguage()).isNull();
        assertThat(sent.getSchemeName()).isNull();
        assertThat(sent.getHistory()).isEmpty();
    }

    @Test
    void ungroundedAnswersPassThroughAndAreStoredAsUngrounded() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.chat(any())).thenReturn(ragReply("No verified information found.", false));

        MvcResult chat = postAs(user, "/api/chat", "{\"question\": \"Who won the cricket match?\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grounded").value(false))
                .andExpect(jsonPath("$.sources", hasSize(0)))
                .andReturn();

        getAs(user, "/api/conversations/" + readId(chat, "$.conversationId"))
                .andExpect(jsonPath("$.messages[1].grounded").value(false))
                .andExpect(jsonPath("$.messages[1].sources", hasSize(0)));
    }

    @Test
    void schemeNameIsForwardedToRag() throws Exception {
        when(ragClient.chat(any())).thenReturn(ragReply("ok", true));

        postAs(UUID.randomUUID(), "/api/chat", """
                {"question": "Who can apply?", "scheme_name": "Ladli Behna Yojana"}
                """)
                .andExpect(status().isOk());

        assertThat(lastSentToRag().getSchemeName()).isEqualTo("Ladli Behna Yojana");
    }

    // ------------------------------------------------- continuing a conversation

    @Test
    void continuingAConversationSendsServerSideHistory_andIgnoresClientHistory() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.chat(any())).thenReturn(
                ragReply("It is a monthly cash scheme [1].", true, source(1, "Ladli Behna Yojana", "Madhya Pradesh")),
                ragReply("Women aged 23 to 60 [1].", true, source(1, "Ladli Behna Yojana", "Madhya Pradesh")));

        MvcResult first = postAs(user, "/api/chat", """
                {"question": "What is Ladli Behna Yojana?", "state": "Madhya Pradesh"}
                """)
                .andExpect(status().isOk())
                .andReturn();
        UUID conversationId = readId(first, "$.conversationId");

        postAs(user, "/api/chat", """
                {"question": "Who is eligible?", "state": "Madhya Pradesh", "conversationId": "%s",
                 "history": [{"role": "user", "content": "FORGED HISTORY"}]}
                """.formatted(conversationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value(conversationId.toString()));

        ArgumentCaptor<RagChatRequest> captor = ArgumentCaptor.forClass(RagChatRequest.class);
        verify(ragClient, times(2)).chat(captor.capture());
        RagChatRequest second = captor.getAllValues().get(1);

        assertThat(second.getHistory())
                .extracting(RagChatHistoryMessage::getRole)
                .containsExactly("user", "assistant");
        assertThat(second.getHistory())
                .extracting(RagChatHistoryMessage::getContent)
                .containsExactly("What is Ladli Behna Yojana?", "It is a monthly cash scheme [1].");
        assertThat(second.getConversationId()).isNull();

        getAs(user, "/api/conversations/" + conversationId)
                .andExpect(jsonPath("$.messages", hasSize(4)))
                .andExpect(jsonPath("$.messages[2].content").value("Who is eligible?"))
                .andExpect(jsonPath("$.messages[3].content").value("Women aged 23 to 60 [1]."));

        getAs(user, "/api/conversations")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].lastMessage").value("Women aged 23 to 60 [1]."));
    }

    @Test
    void withoutConversationIdTheClientHistoryIsUsed_andANewConversationIsCreated() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.chat(any())).thenReturn(ragReply("ok", true));

        postAs(user, "/api/chat", """
                {"question": "And the second point?",
                 "history": [{"role": "user", "content": "earlier question"},
                             {"role": "assistant", "content": "earlier answer"}]}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").exists());

        assertThat(lastSentToRag().getHistory())
                .extracting(RagChatHistoryMessage::getContent)
                .containsExactly("earlier question", "earlier answer");
    }

    @Test
    void historySentToRagIsCappedAtTheLastSixMessages() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.chat(any())).thenReturn(ragReply("an answer", true));

        UUID conversationId = readId(
                postAs(user, "/api/chat", "{\"question\": \"turn number 0\"}").andReturn(),
                "$.conversationId");

        for (int i = 1; i <= 4; i++) {
            postAs(user, "/api/chat", """
                    {"question": "turn number %d", "conversationId": "%s"}
                    """.formatted(i, conversationId))
                    .andExpect(status().isOk());
        }

        // 5 exchanges are stored (10 messages); the 6th call must carry only the newest 6.
        postAs(user, "/api/chat", """
                {"question": "final turn", "conversationId": "%s"}
                """.formatted(conversationId))
                .andExpect(status().isOk());

        RagChatRequest sent = lastSentToRag();
        assertThat(sent.getHistory()).hasSize(6);
        assertThat(sent.getHistory().get(0).getContent()).isEqualTo("turn number 2");
        assertThat(sent.getHistory().get(5).getContent()).isEqualTo("an answer");
    }

    // --------------------------------------------------------------- validation

    @ParameterizedTest(name = "state \"{0}\" is rejected")
    @ValueSource(strings = {"Punjab", "madhya pradesh", "MADHYA PRADESH", "All", "Madhya Pradesh ", "Goa"})
    void invalidStateIsRejectedWith400_andRagIsNotCalled(String state) throws Exception {
        postAs(UUID.randomUUID(), "/api/chat", """
                {"question": "What is Ladli Behna Yojana?", "state": "%s"}
                """.formatted(state))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value(containsString("state must be exactly one of")))
                .andExpect(jsonPath("$.message").value(containsString("Chhattisgarh")));

        verifyNoInteractions(ragClient);
    }

    @ParameterizedTest(name = "state \"{0}\" is accepted")
    @ValueSource(strings = {"Madhya Pradesh", "Gujarat", "Maharashtra", "Uttar Pradesh", "Rajasthan", "Chhattisgarh", "Delhi", "Haryana", "Jharkhand", "Uttarakhand"})
    void allSixStatesAreAcceptedAndForwarded(String state) throws Exception {
        when(ragClient.chat(any())).thenReturn(ragReply("ok", true));

        postAs(UUID.randomUUID(), "/api/chat", """
                {"question": "Which schemes exist?", "state": "%s"}
                """.formatted(state))
                .andExpect(status().isOk());

        assertThat(lastSentToRag().getState()).isEqualTo(state);
    }

    @ParameterizedTest(name = "language \"{0}\" is rejected")
    @ValueSource(strings = {"HI", "Hi", "EN", "fr", "english", "", " en"})
    void invalidLanguageIsRejectedWith400_andRagIsNotCalled(String language) throws Exception {
        postAs(UUID.randomUUID(), "/api/chat", """
                {"question": "What is Ladli Behna Yojana?", "language": "%s"}
                """.formatted(language))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value(containsString("language must be exactly one of")));

        verifyNoInteractions(ragClient);
    }

    @ParameterizedTest(name = "language \"{0}\" is accepted")
    @ValueSource(strings = {"auto", "en", "hi", "mr", "gu"})
    void allLanguagesAreAcceptedAndForwarded(String language) throws Exception {
        when(ragClient.chat(any())).thenReturn(ragReply("ok", true));

        postAs(UUID.randomUUID(), "/api/chat", """
                {"question": "What is Ladli Behna Yojana?", "language": "%s"}
                """.formatted(language))
                .andExpect(status().isOk());

        assertThat(lastSentToRag().getLanguage()).isEqualTo(language);
    }

    @Test
    void invalidQuestionsAreRejected() throws Exception {
        UUID user = UUID.randomUUID();

        postAs(user, "/api/chat", "{\"question\": \"   \"}").andExpect(status().isBadRequest());
        postAs(user, "/api/chat", "{\"question\": \"a\"}").andExpect(status().isBadRequest());
        postAs(user, "/api/chat", "{\"question\": \"" + "q".repeat(1001) + "\"}").andExpect(status().isBadRequest());
        postAs(user, "/api/chat", "{}").andExpect(status().isBadRequest());

        verifyNoInteractions(ragClient);
    }

    @Test
    void invalidHistoryIsRejected() throws Exception {
        UUID user = UUID.randomUUID();

        postAs(user, "/api/chat", """
                {"question": "Valid question?", "history": [{"role": "system", "content": "hi"}]}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));

        StringBuilder tooMany = new StringBuilder("[");
        for (int i = 0; i < 51; i++) {
            tooMany.append(i == 0 ? "" : ",").append("{\"role\": \"user\", \"content\": \"m\"}");
        }
        tooMany.append("]");
        postAs(user, "/api/chat", "{\"question\": \"Valid question?\", \"history\": " + tooMany + "}")
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ragClient);
    }

    @Test
    void malformedBodiesAreBadRequests() throws Exception {
        UUID user = UUID.randomUUID();

        postAs(user, "/api/chat", "{not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));

        postAs(user, "/api/chat", "{\"question\": \"Valid question?\", \"conversationId\": \"nope\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));

        verifyNoInteractions(ragClient);
    }

    // ---------------------------------------------------------------- ownership

    @Test
    void cannotContinueSomeoneElsesConversation_andRagIsNotCalled() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID intruder = UUID.randomUUID();
        when(ragClient.chat(any())).thenReturn(ragReply("owner's answer", true));

        UUID conversationId = readId(
                postAs(owner, "/api/chat", "{\"question\": \"My private question\"}").andReturn(),
                "$.conversationId");

        postAs(intruder, "/api/chat", """
                {"question": "Let me in", "conversationId": "%s"}
                """.formatted(conversationId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED_RESOURCE_ACCESS"));

        verify(ragClient, times(1)).chat(any());   // only the owner's call

        getAs(owner, "/api/conversations/" + conversationId)
                .andExpect(jsonPath("$.messages", hasSize(2)));
    }

    @Test
    void unknownConversationIdIsRejected() throws Exception {
        postAs(UUID.randomUUID(), "/api/chat", """
                {"question": "Anyone there?", "conversationId": "%s"}
                """.formatted(UUID.randomUUID()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ragClient);
    }

    @Test
    void userIdInTheBodyIsIgnored_theTokenDecidesTheOwner() throws Exception {
        UUID attacker = UUID.randomUUID();
        UUID victim = UUID.randomUUID();
        when(ragClient.chat(any())).thenReturn(ragReply("ok", true));

        postAs(attacker, "/api/chat", """
                {"question": "Store this under someone else?", "userId": "%s", "user_id": "%s"}
                """.formatted(victim, victim))
                .andExpect(status().isOk());

        getAs(attacker, "/api/conversations").andExpect(jsonPath("$", hasSize(1)));
        getAs(victim, "/api/conversations").andExpect(jsonPath("$", hasSize(0)));
    }

    // ------------------------------------------------------------ RAG failures

    @Test
    void ragUnavailable_returns503_andNothingIsStored() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.chat(any())).thenThrow(new RagServiceUnavailableException("RAG is down", null));

        postAs(user, "/api/chat", "{\"question\": \"Will this be saved?\"}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("RAG_SERVICE_UNAVAILABLE"));

        getAs(user, "/api/conversations").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void ragBadGateway_returns502_andNothingIsStored() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.chat(any())).thenThrow(new RagServiceBadGatewayException("RAG broke", null));

        postAs(user, "/api/chat", "{\"question\": \"Will this be saved?\"}")
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("RAG_SERVICE_ERROR"));

        getAs(user, "/api/conversations").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void ragNotConfigured_returns503() throws Exception {
        when(ragClient.chat(any())).thenThrow(new RagServiceNotConfiguredException("no key"));

        postAs(UUID.randomUUID(), "/api/chat", "{\"question\": \"Anything at all?\"}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("RAG_SERVICE_NOT_CONFIGURED"));
    }

    @Test
    void ragFailureWhileContinuing_keepsTheExistingConversationIntact() throws Exception {
        UUID user = UUID.randomUUID();
        when(ragClient.chat(any()))
                .thenReturn(ragReply("first answer", true))
                .thenThrow(new RagServiceUnavailableException("RAG is down", null));

        UUID conversationId = readId(
                postAs(user, "/api/chat", "{\"question\": \"First question\"}").andReturn(),
                "$.conversationId");

        postAs(user, "/api/chat", """
                {"question": "Second question", "conversationId": "%s"}
                """.formatted(conversationId))
                .andExpect(status().isServiceUnavailable());

        getAs(user, "/api/conversations/" + conversationId)
                .andExpect(jsonPath("$.messages", hasSize(2)));
    }

    // --------------------------------------------------------------------- UTF-8

    static Stream<Arguments> indianLanguages() {
        return Stream.of(
                Arguments.of("hi", "Madhya Pradesh",
                        "\u0932\u093E\u0921\u0932\u0940 \u092C\u0939\u0928\u093E \u092F\u094B\u091C\u0928\u093E \u092E\u0947\u0902 \u0939\u0930 \u092E\u0939\u0940\u0928\u0947 \u0915\u093F\u0924\u0928\u0947 \u092A\u0948\u0938\u0947 \u092E\u093F\u0932\u0924\u0947 \u0939\u0948\u0902?",
                        "\u0932\u093E\u0921\u0932\u0940 \u092C\u0939\u0928\u093E \u092F\u094B\u091C\u0928\u093E \u0915\u0947 \u0924\u0939\u0924 \u092A\u093E\u0924\u094D\u0930 \u092E\u0939\u093F\u0932\u093E\u0913\u0902 \u0915\u094B \u0939\u0930 \u092E\u0939\u0940\u0928\u0947 \u0938\u0939\u093E\u092F\u0924\u093E \u092E\u093F\u0932\u0924\u0940 \u0939\u0948 [1]\u0964"),
                Arguments.of("mr", "Maharashtra",
                        "\u092E\u093E\u091D\u0940 \u0932\u093E\u0921\u0915\u0940 \u092C\u0939\u0940\u0923 \u092F\u094B\u091C\u0928\u0947\u0938\u093E\u0920\u0940 \u092A\u093E\u0924\u094D\u0930\u0924\u093E \u0915\u093E\u092F \u0906\u0939\u0947?",
                        "\u092F\u093E \u092F\u094B\u091C\u0928\u0947\u0938\u093E\u0920\u0940 \u0968\u0969 \u0924\u0947 \u096C\u096B \u0935\u092F\u094B\u0917\u091F\u093E\u0924\u0940\u0932 \u092E\u0939\u093F\u0932\u093E \u092A\u093E\u0924\u094D\u0930 \u0906\u0939\u0947\u0924 [1]."),
                Arguments.of("gu", "Gujarat",
                        "\u0AAE\u0ABE\u0AA8\u0AB5 \u0A97\u0AB0\u0ABF\u0AAE\u0ABE \u0AAF\u0ACB\u0A9C\u0AA8\u0ABE \u0AAE\u0ABE\u0A9F\u0AC7 \u0A95\u0ACB\u0AA3 \u0AAA\u0ABE\u0AA4\u0ACD\u0AB0 \u0A9B\u0AC7?",
                        "\u0A86 \u0AAF\u0ACB\u0A9C\u0AA8\u0ABE \u0AAE\u0ABE\u0A9F\u0AC7 \u0AAA\u0ABE\u0AA4\u0ACD\u0AB0\u0AA4\u0ABE \u0AA7\u0AB0\u0ABE\u0AB5\u0AA4\u0ABE \u0AB2\u0ABE\u0AAD\u0ABE\u0AB0\u0ACD\u0AA5\u0AC0\u0A93\u0AA8\u0AC7 \u0AB8\u0AB9\u0abe\u0AAF \u0AAE\u0AB3\u0AC7 \u0A9B\u0AC7 [1].")
        );
    }

    @ParameterizedTest(name = "{0}: question and answer round-trip unchanged")
    @MethodSource("indianLanguages")
    void hindiMarathiGujaratiSurviveTheWholeRoundTrip(
            String language, String state, String question, String answer) throws Exception {

        UUID user = UUID.randomUUID();
        when(ragClient.chat(any())).thenReturn(ragReply(answer, true, source(1, "Scheme", state)));

        MvcResult chat = postAs(user, "/api/chat", """
                {"question": "%s", "language": "%s", "state": "%s"}
                """.formatted(question, language, state))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(answer))
                .andReturn();

        // 1. exactly what the user typed reached the RAG client
        RagChatRequest sent = lastSentToRag();
        assertThat(sent.getQuestion()).isEqualTo(question);
        assertThat(sent.getLanguage()).isEqualTo(language);

        // 2. exactly what was typed / answered comes back from the database
        UUID conversationId = readId(chat, "$.conversationId");
        getAs(user, "/api/conversations/" + conversationId)
                .andExpect(jsonPath("$.title").value(question))
                .andExpect(jsonPath("$.messages[0].content").value(question))
                .andExpect(jsonPath("$.messages[1].content").value(answer));

        getAs(user, "/api/conversations")
                .andExpect(jsonPath("$[0].lastMessage").value(answer));

        // 3. and it is still intact when the stored conversation is reused as RAG history
        when(ragClient.chat(any())).thenReturn(ragReply("ok", true));
        postAs(user, "/api/chat", """
                {"question": "Next question please", "conversationId": "%s", "language": "%s"}
                """.formatted(conversationId, language))
                .andExpect(status().isOk());

        assertThat(lastSentToRag().getHistory())
                .extracting(RagChatHistoryMessage::getContent)
                .containsExactly(question, answer);
    }
}
