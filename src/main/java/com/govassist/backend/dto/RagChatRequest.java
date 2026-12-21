package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * Body of {@code POST /api/chat}. The same class is serialised (without
 * {@link #conversationId}) as the body sent to the RAG service's {@code /v1/chat}.
 *
 * <p>Unknown JSON properties are ignored on purpose, so a client can never
 * influence the server by sending extra fields such as {@code userId}: the
 * user is always taken from the verified JWT.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class RagChatRequest {

    @NotBlank(message = "Question cannot be empty.")
    @Size(
            min = 2,
            max = 1000,
            message = "Question must contain between 2 and 1000 characters."
    )
    private String question;

    @Size(
            max = 50,
            message = "Conversation history cannot contain more than 50 messages."
    )
    private List<@Valid RagChatHistoryMessage> history;

    @JsonProperty("scheme_name")
    @Size(max = 200, message = "scheme_name cannot exceed 200 characters.")
    private String schemeName;

    /**
     * Optional. Must be exactly one of: Madhya Pradesh, Gujarat, Maharashtra,
     * Uttar Pradesh, Rajasthan, Chhattisgarh, Delhi, Haryana, Jharkhand, Uttarakhand (case-sensitive). When omitted,
     * the RAG service answers across all states.
     */
    @Pattern(regexp = SupportedStates.REGEX, message = SupportedStates.MESSAGE)
    private String state;

    /**
     * Optional. One of: auto, en, hi, mr, gu (lowercase only). When omitted the
     * RAG service defaults to {@code auto}. Send {@code mr} explicitly for Marathi.
     */
    @Pattern(regexp = SupportedLanguages.REGEX, message = SupportedLanguages.MESSAGE)
    private String language;

    /**
     * Optional, inbound only. Continues an existing conversation that belongs to
     * the authenticated user; when omitted a new conversation is created.
     * {@code WRITE_ONLY} keeps this field out of the JSON forwarded to RAG.
     */
    @JsonProperty(value = "conversationId", access = JsonProperty.Access.WRITE_ONLY)
    private UUID conversationId;

    public RagChatRequest() {
    }
    public RagChatRequest(
            String question,
            List<RagChatHistoryMessage> history,
            String schemeName,
            String language) {

        this(question, history, schemeName, null, language);
    }

    public RagChatRequest(
            String question,
            List<RagChatHistoryMessage> history,
            String schemeName,
            String state,
            String language) {

        this.question = question;
        this.history = history;
        this.schemeName = schemeName;
        this.state = state;
        this.language = language;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public List<RagChatHistoryMessage> getHistory() {
        return history;
    }

    public void setHistory(List<RagChatHistoryMessage> history) {
        this.history = history;
    }

    public String getSchemeName() {
        return schemeName;
    }

    public void setSchemeName(String schemeName) {
        this.schemeName = schemeName;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public void setConversationId(UUID conversationId) {
        this.conversationId = conversationId;
    }
}
