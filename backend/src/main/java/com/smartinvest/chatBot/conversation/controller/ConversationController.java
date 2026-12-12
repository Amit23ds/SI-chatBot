
package com.smartinvest.chatBot.conversation.controller;

import com.smartinvest.chatBot.conversation.dto.ConversationDto;
import com.smartinvest.chatBot.conversation.dto.ConversationMessageDto;
import com.smartinvest.chatBot.conversation.service.ConversationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(
            ConversationService conversationService) {

        this.conversationService = conversationService;
    }

    @PostMapping
    public ResponseEntity<ConversationDto> createConversation() {

        ConversationDto conversation =
                conversationService.createConversation();

        URI location = URI.create(
                "/api/v1/conversations/" + conversation.id());

        return ResponseEntity
                .created(location)
                .body(conversation);
    }

    @GetMapping
    public List<ConversationDto> listConversations() {

        return conversationService.listConversations();
    }

    @GetMapping("/{conversationId}")
    public ConversationDto getConversation(
            @PathVariable UUID conversationId) {

        return conversationService.getConversation(
                conversationId);
    }

    @GetMapping("/{conversationId}/messages")
    public List<ConversationMessageDto> getMessages(
            @PathVariable UUID conversationId) {

        return conversationService.getHistory(
                conversationId);
    }

    @DeleteMapping("/{conversationId}")
    public ResponseEntity<Void> deleteConversation(
            @PathVariable UUID conversationId) {

        conversationService.deleteConversation(
                conversationId);

        return ResponseEntity.noContent().build();
    }
}
