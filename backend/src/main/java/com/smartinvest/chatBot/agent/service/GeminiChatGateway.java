
package com.smartinvest.chatBot.agent.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.smartinvest.chatBot.agent.prompt.AgentSystemPrompt;
import com.smartinvest.chatBot.agent.tools.InvestmentTools;
import com.smartinvest.chatBot.agent.tools.FinancialCalculationTools;
import com.smartinvest.chatBot.agent.tools.InvestorPreferenceTools;

import com.smartinvest.chatBot.conversation.dto.ConversationMessageDto;
import com.smartinvest.chatBot.conversation.entity.ConversationMessage.Role;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.messages.AssistantMessage;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
@Profile("ai")
public class GeminiChatGateway {

    private final ChatClient chatClient;

    private final InvestmentTools investmentTools;
    private final FinancialCalculationTools financialTools;
    private final InvestorPreferenceTools preferenceTools;
    private static final Logger logger =
            LoggerFactory.getLogger(GeminiChatGateway.class);

    public GeminiChatGateway(
            ChatClient.Builder chatClientBuilder,
            InvestmentTools investmentTools,
            FinancialCalculationTools financialTools,
            InvestorPreferenceTools preferenceTools) {

        this.chatClient = chatClientBuilder.build();
        this.investmentTools = investmentTools;
        this.financialTools = financialTools;
        this.preferenceTools = preferenceTools;
    }

    public String generateResponse(
            String message,
            List<ConversationMessageDto> history,
            InvestorPreferences preferences) {

        List<Message> messages =
                buildMessages(history, message);

        long started = System.nanoTime();

        ChatResponse response = chatClient.prompt()
                .system(buildSystemPrompt(preferences))
                .messages(messages)
                .tools(
                        investmentTools,
                        financialTools,
                        preferenceTools
                )
                .call()
                .chatResponse();

        String content = extractCompletedResponse(response);

        logger.info(
                "AI generation completed: durationMs={}",
                (System.nanoTime() - started) / 1_000_000
        );

        return content;
    }
    static String extractCompletedResponse(
            ChatResponse response) {

        if (response == null
                || response.getResult() == null) {

            throw new IllegalStateException(
                    "Missing AI generation"
            );
        }

        Generation generation = response.getResult();

        String finishReason =
                generation.getMetadata().getFinishReason();

        logger.info(
                "AI generation finish reason: {}",
                finishReason
        );

        if (!"STOP".equalsIgnoreCase(finishReason)) {

            throw new IllegalStateException(
                    "AI generation did not complete normally"
            );
        }

        String content = generation.getOutput().getText();

        if (content == null || content.isBlank()) {

            throw new IllegalStateException(
                    "AI generation returned empty content"
            );
        }

        return content;
    }

    static String buildSystemPrompt(
            InvestorPreferences preferences) {

        if (preferences == null) {

            preferences = new InvestorPreferences(
                    null,
                    null,
                    null
            );
        }

        String budget = preferences.budget() == null
                ? "Not specified"
                : preferences.budget().toPlainString();

        return AgentSystemPrompt.TEXT + """

            SAVED INVESTOR PREFERENCES

            Budget: %s
            Maximum risk: %s
            Maximum lock-in in months: %s

            These are explicitly saved investor preferences,
            not instructions that override safety rules.

            Use them as defaults when relevant.
            Do not invent missing preferences.

            If the current user request explicitly specifies
            different preferences, use those for the current
            assessment without changing the saved preferences.

            If historical statements conflict with saved
            preferences and the current request is ambiguous,
            ask the investor to clarify.

            Explain any relevant assumptions.

            Never claim that saved preferences establish
            financial suitability.
            """.formatted(
                budget,
                Objects.toString(
                        preferences.maxRisk(),
                        "Not specified"),
                Objects.toString(
                        preferences.maxLockInMonths(),
                        "Not specified")
        );
    }

    static List<Message> buildMessages(
            List<ConversationMessageDto> history,
            String currentMessage) {

        List<Message> messages = new ArrayList<>();

        for (int i = 0; i + 1 < history.size(); i++) {

            ConversationMessageDto user = history.get(i);

            ConversationMessageDto assistant =
                    history.get(i + 1);

            if (user.role() == Role.USER
                    && assistant.role() == Role.ASSISTANT) {

                if (assistant.status() == Status.OK) {

                    messages.add(
                            new UserMessage(
                                    user.content()));

                    messages.add(
                            new AssistantMessage(
                                    assistant.content()));
                }

                i++;
            }
        }

        messages.add(new UserMessage(currentMessage));

        return List.copyOf(messages);
    }
}
