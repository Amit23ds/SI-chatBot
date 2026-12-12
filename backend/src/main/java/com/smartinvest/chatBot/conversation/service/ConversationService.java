
package com.smartinvest.chatBot.conversation.service;

import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;

import com.smartinvest.chatBot.common.exception.ConversationNotFoundException;

import com.smartinvest.chatBot.conversation.dto.ConversationDto;
import com.smartinvest.chatBot.conversation.dto.ConversationMessageDto;

import com.smartinvest.chatBot.conversation.entity.Conversation;
import com.smartinvest.chatBot.conversation.entity.ConversationMessage;

import com.smartinvest.chatBot.conversation.repository.ConversationRepository;
import com.smartinvest.chatBot.conversation.repository.ConversationMessageRepository;

import com.smartinvest.chatBot.guardrail.FinancialGuardrails;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ConversationService {

    private static final String DEFAULT_TITLE =
            "New Conversation";

    private static final int MAX_TITLE_LENGTH = 80;

    private final ConversationRepository conversationRepository;
    private final ConversationMessageRepository messageRepository;
    private final FinancialGuardrails guardrails;

    public ConversationService(
            ConversationRepository conversationRepository,
            ConversationMessageRepository messageRepository,
            FinancialGuardrails guardrails) {

        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.guardrails = guardrails;
    }

    @Transactional
    public ConversationDto createConversation() {

        Conversation conversation =
                new Conversation(DEFAULT_TITLE);

        return ConversationDto.from(
                conversationRepository.save(conversation));
    }

    public ConversationDto getConversation(UUID conversationId) {

        return ConversationDto.from(
                findConversation(conversationId));
    }

    public List<ConversationDto> listConversations() {

        return conversationRepository
                .findAllByOrderByUpdatedAtDescIdAsc()
                .stream()
                .map(ConversationDto::from)
                .toList();
    }

    public List<ConversationMessageDto> getHistory(
            UUID conversationId) {

        findConversation(conversationId);

        return messageRepository
                .findByConversationIdOrderByIdAsc(
                        conversationId)
                .stream()
                .map(ConversationMessageDto::from)
                .toList();
    }

    public List<ConversationMessageDto> getRecentHistory(
            UUID conversationId) {

        findConversation(conversationId);

        List<ConversationMessage> messages =
                new ArrayList<>(
                        messageRepository
                                .findTop20ByConversationIdOrderByIdDesc(
                                        conversationId));

        Collections.reverse(messages);

        return messages.stream()
                .map(ConversationMessageDto::from)
                .toList();
    }

    @Transactional
    public void saveTurn(
            UUID conversationId,
            String userMessage,
            ChatResponse assistantResponse) {

        validateTurn(userMessage, assistantResponse);

        Conversation conversation =
                findConversation(conversationId);

        if (messageRepository.countByConversationId(
                conversationId) == 0) {

            conversation.rename(
                    generateTitle(userMessage));

        } else {

            conversation.touch();
        }

        messageRepository.saveAll(List.of(

                ConversationMessage.user(
                        conversationId,
                        userMessage.strip()),

                ConversationMessage.assistant(
                        conversationId,
                        assistantResponse.message(),
                        assistantResponse.status())
        ));
    }

    @Transactional
    public void deleteConversation(UUID conversationId) {

        Conversation conversation =
                findConversation(conversationId);

        conversationRepository.delete(conversation);
    }

    private Conversation findConversation(
            UUID conversationId) {

        if (conversationId == null) {

            throw new IllegalArgumentException(
                    "Conversation ID is required");
        }

        return conversationRepository
                .findById(conversationId)
                .orElseThrow(() ->
                        new ConversationNotFoundException(
                                conversationId));
    }

    private void validateTurn(
            String userMessage,
            ChatResponse assistantResponse) {

        if (guardrails.validateInput(userMessage).isPresent()) {

            throw new IllegalArgumentException(
                    "Invalid user message");
        }

        if (assistantResponse == null
                || assistantResponse.message() == null
                || assistantResponse.message().isBlank()
                || assistantResponse.status() == null) {

            throw new IllegalArgumentException(
                    "Valid assistant response is required");
        }

        if (assistantResponse.status() == Status.BLOCKED) {

            throw new IllegalArgumentException(
                    "Blocked messages cannot be stored");
        }
    }

    private String generateTitle(String message) {

        String normalized =
                message.strip().replaceAll("\\s+", " ");

        int length = normalized.codePointCount(
                0, normalized.length());

        if (length <= MAX_TITLE_LENGTH) {
            return normalized;
        }

        int end = normalized.offsetByCodePoints(
                0, MAX_TITLE_LENGTH - 3);

        return normalized.substring(0, end) + "...";
    }
}
