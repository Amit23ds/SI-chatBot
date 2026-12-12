
package com.smartinvest.chatBot.agent;

import com.smartinvest.chatBot.agent.tools.FinancialCalculationTools;

import com.smartinvest.chatBot.calculation.service.InvestmentCalculatorService;
import com.smartinvest.chatBot.calculation.service.ReturnCalculatorService;
import com.smartinvest.chatBot.calculation.service.InvestmentComparisonService;

import com.smartinvest.chatBot.config.PostgresTestConfiguration;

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
class FinancialToolCallingTest {

    @Autowired
    private ChatClient.Builder chatClientBuilder;

    @Autowired
    private InvestmentCalculatorService affordabilityCalculator;

    @Autowired
    private ReturnCalculatorService returnCalculator;

    @Autowired
    private InvestmentComparisonService comparisonService;

    @Test
    void shouldUseDeterministicFinancialCalculator() {

        InvestmentCalculatorService observedCalculator =
                mock(
                        InvestmentCalculatorService.class,
                        delegatesTo(affordabilityCalculator)
                );

        FinancialCalculationTools tools =
                new FinancialCalculationTools(
                        observedCalculator,
                        returnCalculator,
                        comparisonService
                );

        String response = chatClientBuilder.build()
                .prompt()
                .system("""
                    You are an investment information assistant.

                    Always use financial calculation tools
                    for numerical investment calculations.

                    Never invent financial results.
                    Never guarantee returns.
                    """)
                .user("""
                    I have a budget of 200000.

                    Use calculateAffordability for OPP-102.

                    Report the result using these three fields,
                    with unformatted numeric values:

                    units
                    investmentAmount
                    remainingBudget
                    """)
                .tools(tools)
                .call()
                .content();

        verify(observedCalculator, atLeastOnce())
                .calculateAffordability(
                        eq("OPP-102"),
                        argThat(amount ->
                                amount != null
                                && amount.compareTo(
                                    new BigDecimal("200000")) == 0)
                );

        assertThat(response).isNotBlank();

        assertThat(response)
                .containsPattern("(?<!\\d)3(?!\\d)")
                .containsPattern("(?<!\\d)150000(?!\\d)")
                .containsPattern("(?<!\\d)50000(?!\\d)");

        System.out.println(
                "Financial tool invocation verified.");

        System.out.println(
                "Gemini response: " + response);
    }
}
