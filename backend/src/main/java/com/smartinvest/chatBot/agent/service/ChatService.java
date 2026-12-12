
package com.smartinvest.chatBot.agent.service;

import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;

import com.smartinvest.chatBot.guardrail.FinancialGuardrails;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@Profile("ai")
public class ChatService {

    private static final Logger logger =
            LoggerFactory.getLogger(ChatService.class);

    private final GeminiChatGateway gateway;
    private final FinancialGuardrails guardrails;

    public ChatService(
            GeminiChatGateway gateway,
            FinancialGuardrails guardrails) {

        this.gateway = gateway;
        this.guardrails = guardrails;
    }

    public ChatResponse chat(String message) {

        Optional<String> rejection =
                guardrails.validateInput(message);

        if (rejection.isPresent()) {

            return new ChatResponse(
                    rejection.get()
                            + "\n\n"
                            + FinancialGuardrails.DISCLAIMER,
                    Status.BLOCKED
            );
        }

        String modelResponse;

        try {

            modelResponse =
                    gateway.generateResponse(
                            message.strip());

        } catch (RuntimeException exception) {

            logger.error(
                    "AI response generation failed: {}",
                    exception.getClass().getSimpleName()
            );

            return new ChatResponse(
                    "The AI assistant is temporarily unavailable. "
                            + "Please try again later.\n\n"
                            + FinancialGuardrails.DISCLAIMER,
                    Status.UNAVAILABLE
            );
        }

        FinancialGuardrails.GuardedResponse guarded =
                guardrails.validateOutput(modelResponse);

        return new ChatResponse(
                guarded.content(),
                guarded.fallback()
                        ? Status.FALLBACK
                        : Status.OK
        );
    }
}
