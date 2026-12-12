package com.smartinvest.chatBot.agent.dto;

import java.util.UUID;

public record ChatRequest(
        String message,
        UUID conversationId
) {
}