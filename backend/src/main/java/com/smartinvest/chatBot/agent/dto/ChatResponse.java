package com.smartinvest.chatBot.agent.dto;

public record ChatResponse(
        String message,
        Status status
) {

    public enum Status {
        OK,
        BLOCKED,
        FALLBACK,
        UNAVAILABLE
    }
}