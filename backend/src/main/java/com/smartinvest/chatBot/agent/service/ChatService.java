
package com.smartinvest.chatBot.agent.service;

import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;

import com.smartinvest.chatBot.conversation.dto.ConversationMessageDto;
import com.smartinvest.chatBot.conversation.service.ConversationService;

import com.smartinvest.chatBot.guardrail.FinancialGuardrails;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Profile("ai")
public class ChatService {

    private static final Logger logger =
            LoggerFactory.getLogger(ChatService.class);

    private final GeminiChatGateway gateway;
    private final FinancialGuardrails guardrails;
    private final ConversationService conversationService;

    public ChatService(
            GeminiChatGateway gateway,
            FinancialGuardrails guardrails,
            ConversationService conversationService) {

        this.gateway = gateway;
        this.guardrails = guardrails;
        this.conversationService = conversationService;
    }

    public ChatResponse chat(
            UUID conversationId,
            String message) {

        Optional<String> rejection =
                guardrails.validateInput(message);

        if (rejection.isPresent()) {

            return new ChatResponse(
                    rejection.get()
                            + "\n\n"
                            + FinancialGuardrails.DISCLAIMER,
                    Status.BLOCKED,
                    conversationId
            );
        }

        UUID activeConversationId = conversationId;

        if (activeConversationId == null) {

            activeConversationId = conversationService
                    .createConversation()
                    .id();
        }

        List<ConversationMessageDto> history =
                conversationService.getRecentHistory(
                        activeConversationId);

        String normalizedMessage = message.strip();

        ChatResponse response = generateGuardedResponse(
                activeConversationId,
                normalizedMessage,
                history
        );

        conversationService.saveTurn(
                activeConversationId,
                normalizedMessage,
                response
        );

        return response;
    }

    private ChatResponse generateGuardedResponse(
            UUID conversationId,
            String message,
            List<ConversationMessageDto> history) {

        String modelResponse;

        try {

            modelResponse = gateway.generateResponse(
                    message,
                    history
            );

        } catch (RuntimeException exception) {

            logger.error(
                    "AI response generation failed: {}",
                    exception.getClass().getSimpleName()
            );

            return new ChatResponse(
                    "The AI assistant is temporarily unavailable. "
                            + "Please try again later.\n\n"
                            + FinancialGuardrails.DISCLAIMER,
                    Status.UNAVAILABLE,
                    conversationId
            );
        }

        FinancialGuardrails.GuardedResponse guarded =
                guardrails.validateOutput(modelResponse);

        return new ChatResponse(
                guarded.content(),
                guarded.fallback()
                        ? Status.FALLBACK
                        : Status.OK,
                conversationId
        );
    }
}
