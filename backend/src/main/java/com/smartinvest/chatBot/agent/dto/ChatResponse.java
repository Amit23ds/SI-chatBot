package com.smartinvest.chatBot.agent.dto;

import java.util.UUID;

public record ChatResponse(
        String message,
        Status status,
        UUID conversationId
) {

    public ChatResponse(String message, Status status) {
        this(message, status, null);
    }

    public enum Status {
        OK,
        BLOCKED,
        FALLBACK,
        UNAVAILABLE
    }
}