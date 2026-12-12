
package com.smartinvest.chatBot.agent.controller;

import com.smartinvest.chatBot.agent.dto.ChatRequest;
import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.agent.service.ChatService;

import org.springframework.context.annotation.Profile;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("ai")
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {

        this.chatService = chatService;
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(
            @RequestBody ChatRequest request) {

        ChatResponse response =
                chatService.chat(
                        request.conversationId(),
                        request.message()
                );

        return switch (response.status()) {

            case BLOCKED ->
                    ResponseEntity.badRequest()
                            .body(response);

            case UNAVAILABLE ->
                    ResponseEntity
                            .status(HttpStatus.SERVICE_UNAVAILABLE)
                            .body(response);

            case OK, FALLBACK ->
                    ResponseEntity.ok(response);
        };
    }
}
