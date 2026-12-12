
package com.smartinvest.chatBot.agent.service;

import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.smartinvest.chatBot.agent.prompt.AgentSystemPrompt;
import com.smartinvest.chatBot.agent.tools.InvestmentTools;
import com.smartinvest.chatBot.agent.tools.FinancialCalculationTools;
import com.smartinvest.chatBot.agent.tools.InvestorPreferenceTools;

import com.smartinvest.chatBot.conversation.dto.ConversationMessageDto;
import com.smartinvest.chatBot.conversation.entity.ConversationMessage.Role;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.messages.AssistantMessage;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@Profile("ai")
public class GeminiChatGateway {

    private final ChatClient chatClient;
    private final InvestmentTools investmentTools;
    private final FinancialCalculationTools financialTools;
    private final InvestorPreferenceTools preferenceTools;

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
            List<ConversationMessageDto> history) {

        List<Message> messages =
                buildMessages(history, message);

        return chatClient.prompt()
                .system(AgentSystemPrompt.TEXT)
                .messages(messages)
                .tools(
                        investmentTools,
                        financialTools,
                        preferenceTools
                )
                .call()
                .content();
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
                            new UserMessage(user.content()));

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
