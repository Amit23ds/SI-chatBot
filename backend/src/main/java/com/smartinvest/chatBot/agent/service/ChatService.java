
package com.smartinvest.chatBot.agent.service;

import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.google.genai.errors.ApiException;

import com.smartinvest.chatBot.conversation.dto.ConversationMessageDto;
import com.smartinvest.chatBot.conversation.service.ConversationService;

import com.smartinvest.chatBot.guardrail.FinancialGuardrails;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.service.InvestorPreferenceService;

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

    private final InvestorPreferenceService preferenceService;

    public ChatService(
            GeminiChatGateway gateway,
            FinancialGuardrails guardrails,
            ConversationService conversationService,
            InvestorPreferenceService preferenceService) {

        this.gateway = gateway;
        this.guardrails = guardrails;
        this.conversationService = conversationService;
        this.preferenceService = preferenceService;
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

        InvestorPreferences preferences =
                preferenceService.getPreferences(
                        activeConversationId);

        ChatResponse response = generateGuardedResponse(
                activeConversationId,
                normalizedMessage,
                history,
                preferences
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
            List<ConversationMessageDto> history,
            InvestorPreferences preferences) {

        String modelResponse;

        try {

            modelResponse = gateway.generateResponse(
                    message,
                    history,
                    preferences
            );

        } catch (RuntimeException exception) {

            logger.error(
                    "AI response generation failed: exceptionType={}, "
                            + "rootCauseType={}, providerStatusCode={}",
                    exception.getClass().getName(),
                    rootCauseType(exception),
                    providerStatusCode(exception)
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
    private static Integer providerStatusCode(
            Throwable exception) {

        Throwable current = exception;

        for (int i = 0; i < 20 && current != null; i++) {

            if (current instanceof ApiException apiException) {
                return apiException.code();
            }

            Throwable cause = current.getCause();

            if (cause == current) {
                break;
            }

            current = cause;
        }

        return null;
    }
    private static String rootCauseType(
            Throwable exception) {

        Throwable current = exception;

        for (int i = 0; i < 20; i++) {

            Throwable cause = current.getCause();

            if (cause == null || cause == current) {
                break;
            }

            current = cause;
        }

        return current.getClass().getName();
    }
}
