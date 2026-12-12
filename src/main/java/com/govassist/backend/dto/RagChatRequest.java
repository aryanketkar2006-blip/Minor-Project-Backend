
package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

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
    private String schemeName;

    private String language;

    public RagChatRequest() {
    }

    public RagChatRequest(
            String question,
            List<RagChatHistoryMessage> history,
            String schemeName,
            String language) {

        this.question = question;
        this.history = history;
        this.schemeName = schemeName;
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

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }
}
