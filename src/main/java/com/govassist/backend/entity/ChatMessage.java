package com.govassist.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    public static final String ROLE_USER = "user";
    public static final String ROLE_ASSISTANT = "assistant";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @Column(nullable = false, length = 20)
    private String role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /**
     * Assistant messages only: whether RAG reported the answer as grounded in
     * verified sources. Nullable (user messages, and rows from before this column).
     */
    @Column(name = "grounded")
    private Boolean grounded;

    /** Assistant messages only: the citations that accompanied the answer, in RAG order. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "chat_message_sources",
            joinColumns = @JoinColumn(name = "message_id")
    )
    @OrderColumn(name = "source_order")
    @BatchSize(size = 50)
    private List<ChatMessageSource> sources = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ChatMessage() {
    }

    @PrePersist
    protected void onCreate() {
        // An explicit timestamp (set by the chat flow to keep user/assistant order
        // deterministic) wins; otherwise stamp the insert time as before.
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public void setConversation(Conversation conversation) {
        this.conversation = conversation;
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

    public Boolean getGrounded() {
        return grounded;
    }

    public void setGrounded(Boolean grounded) {
        this.grounded = grounded;
    }

    public List<ChatMessageSource> getSources() {
        return sources;
    }

    public void setSources(List<ChatMessageSource> sources) {
        this.sources = sources == null ? new ArrayList<>() : new ArrayList<>(sources);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
