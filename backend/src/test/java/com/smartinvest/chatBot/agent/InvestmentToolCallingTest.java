
package com.smartinvest.chatBot.agent;

import com.smartinvest.chatBot.agent.tools.InvestmentTools;
import com.smartinvest.chatBot.config.PostgresTestConfiguration;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("ai")
@Import(PostgresTestConfiguration.class)
@EnabledIfEnvironmentVariable(
        named = "RUN_GEMINI_SMOKE_TEST",
        matches = "true"
)
class InvestmentToolCallingTest {

    @Autowired
    private ChatClient.Builder chatClientBuilder;

    @Autowired
    private InvestmentOpportunityService investmentService;

    @Test
    void shouldCallInvestmentToolAndRetrieveDatabaseFacts() {

        InvestmentOpportunityService observedService =
                mock(
                        InvestmentOpportunityService.class,
                        delegatesTo(investmentService)
                );

        InvestmentTools tools =
                new InvestmentTools(observedService);

        ChatClient chatClient =
                chatClientBuilder.build();

        String response = chatClient.prompt()
                .system("""
                    You are a fictional investment information
                    assistant for SmartInvest Compass.

                    Always use the provided investment tools
                    before answering investment-specific questions.

                    Never invent investment information.
                    Never guarantee returns.

                    Preserve the original exit conditions.
                    """)
                .user("""
                    Use getInvestmentDetails for OPP-101.
                    Return its investment name and exact
                    exit conditions.
                    """)
                .tools(tools)
                .call()
                .content();

        verify(observedService, atLeastOnce())
                .getInvestmentById("OPP-101");

        assertThat(response).isNotBlank();

        assertThat(response)
                .containsIgnoringCase(
                        "Bengaluru Cold Storage Fund")
                .containsIgnoringCase(
                        "subject to buyer availability");

        System.out.println(
                "Investment tool invocation verified.");

        System.out.println(
                "Gemini response: " + response);
    }
}
