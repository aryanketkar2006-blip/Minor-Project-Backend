
package com.govassist.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RagChatHistoryMessage {

    @NotBlank(message = "Message role cannot be empty.")
    @Pattern(
            regexp = "user|assistant",
            message = "Role must be user or assistant."
    )
    private String role;

    @NotBlank(message = "Message content cannot be empty.")
    @Size(max = 4000, message = "Message cannot exceed 4000 characters.")
    private String content;

    public RagChatHistoryMessage() {
    }

    public RagChatHistoryMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
