
package com.smartinvest.chatBot.agent.service;

import com.smartinvest.chatBot.agent.prompt.AgentSystemPrompt;
import com.smartinvest.chatBot.agent.tools.InvestmentTools;
import com.smartinvest.chatBot.agent.tools.FinancialCalculationTools;
import com.smartinvest.chatBot.agent.tools.InvestorPreferenceTools;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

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

    public String generateResponse(String message) {

        return chatClient.prompt()
                .system(AgentSystemPrompt.TEXT)
                .user(message)
                .tools(
                        investmentTools,
                        financialTools,
                        preferenceTools
                )
                .call()
                .content();
    }
}
