
package com.smartinvest.chatBot.conversation.entity;

import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "conversation_messages")
public class ConversationMessage {

    public enum Role {
        USER,
        ASSISTANT
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_id", nullable = false,
            updatable = false)
    private UUID conversationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Status status;

    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;

    protected ConversationMessage() {
    }

    private ConversationMessage(
            UUID conversationId,
            Role role,
            String content,
            Status status) {

        this.conversationId = conversationId;
        this.role = role;
        this.content = content;
        this.status = status;
        this.createdAt = Instant.now();
    }

    public static ConversationMessage user(
            UUID conversationId,
            String content) {

        return new ConversationMessage(
                conversationId,
                Role.USER,
                content,
                null
        );
    }

    public static ConversationMessage assistant(
            UUID conversationId,
            String content,
            Status status) {

        return new ConversationMessage(
                conversationId,
                Role.ASSISTANT,
                content,
                Objects.requireNonNull(status)
        );
    }

    public Long getId() {
        return id;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public Role getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
