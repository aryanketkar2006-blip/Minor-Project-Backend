package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Size;

/** Optional body of {@code POST /api/conversations}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CreateConversationRequest {

    @Size(max = 200, message = "title cannot exceed 200 characters.")
    private String title;

    public CreateConversationRequest() {
    }

    public CreateConversationRequest(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
