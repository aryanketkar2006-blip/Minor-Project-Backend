package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Response of the RAG service's {@code /v1/chat}. Unknown properties are ignored. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RagChatResponse {

    private String answer;

    private List<RagSource> sources;

    private boolean grounded;

    public RagChatResponse() {
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public List<RagSource> getSources() {
        return sources;
    }

    public void setSources(List<RagSource> sources) {
        this.sources = sources;
    }

    public boolean isGrounded() {
        return grounded;
    }

    public void setGrounded(boolean grounded) {
        this.grounded = grounded;
    }
}
