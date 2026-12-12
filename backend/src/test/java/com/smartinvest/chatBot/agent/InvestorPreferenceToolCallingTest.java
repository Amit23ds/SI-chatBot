
package com.smartinvest.chatBot.agent;

import com.smartinvest.chatBot.agent.tools.InvestorPreferenceTools;
import com.smartinvest.chatBot.config.PostgresTestConfiguration;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences.RiskTolerance;
import com.smartinvest.chatBot.investor.service.InvestorSuitabilityService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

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
class InvestorPreferenceToolCallingTest {

    @Autowired
    private ChatClient.Builder chatClientBuilder;

    @Autowired
    private InvestorSuitabilityService suitabilityService;

    @Test
    void shouldExtractPreferencesAndInvokeAssessmentTool() {

        InvestorSuitabilityService observedService =
                mock(
                        InvestorSuitabilityService.class,
                        delegatesTo(suitabilityService)
                );

        InvestorPreferenceTools tools =
                new InvestorPreferenceTools(observedService);

        String response = chatClientBuilder.build()
                .prompt()
                .system("""
                    You are a fictional investment information
                    assistant for SmartInvest Compass.

                    Use the investor preference assessment tool
                    when evaluating investment preferences.

                    Never invent missing preferences.
                    Never guarantee investment returns.

                    Explain matching and excluded investments.
                    Matching preferences is not a recommendation.
                    """)
                .user("""
                    I have a budget of 100000.
                    I accept medium risk or lower.
                    I cannot lock my money for more than 3 years.

                    Assess my preferences and explain which
                    investments match and why the others do not.

                    Include the investment IDs in your answer.
                    """)
                .tools(tools)
                .call()
                .content();

        verify(observedService, atLeastOnce())
                .assessInvestments(
                        argThat(preferences ->
                                preferences != null
                                && preferences.budget() != null
                                && preferences.budget()
                                    .compareTo(
                                        new BigDecimal("100000")) == 0
                                && preferences.maxRisk()
                                    == RiskTolerance.MEDIUM
                                && Integer.valueOf(36).equals(
                                    preferences.maxLockInMonths())
                        )
                );

        assertThat(response).isNotBlank();

        assertThat(response)
                .containsIgnoringCase("OPP-101")
                .containsIgnoringCase("OPP-102")
                .containsIgnoringCase("OPP-103");

        System.out.println(
                "Investor preference tool invocation verified.");

        System.out.println(
                "Gemini response: " + response);
    }
}
