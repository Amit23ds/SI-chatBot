
package com.smartinvest.chatBot.agent.tools;

import com.smartinvest.chatBot.calculation.service.InvestmentCalculatorService;
import com.smartinvest.chatBot.calculation.service.ReturnCalculatorService;
import com.smartinvest.chatBot.calculation.service.InvestmentComparisonService;

import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class FinancialCalculationToolsTest {

    private InvestmentOpportunityService investmentService;
    private FinancialCalculationTools tools;

    @BeforeEach
    void setUp() {

        investmentService =
                mock(InvestmentOpportunityService.class);

        InvestmentCalculatorService affordability =
                new InvestmentCalculatorService(
                        investmentService);

        ReturnCalculatorService returns =
                new ReturnCalculatorService(
                        investmentService);

        InvestmentComparisonService comparison =
                new InvestmentComparisonService(
                        investmentService,
                        affordability);

        tools = new FinancialCalculationTools(
                affordability,
                returns,
                comparison
        );
    }

    @Test
    void shouldCalculateAffordability() {

        mockInvestments();

        var response = tools.calculateAffordability(
                " opp-102 ",
                new BigDecimal("200000"));

        assertThat(response.status()).isEqualTo("OK");

        assertThat(response.result().purchasableUnits())
                .isEqualTo(3);

        assertThat(response.result().investmentAmount())
                .isEqualByComparingTo("150000");

        assertThat(response.result().remainingBudget())
                .isEqualByComparingTo("50000");

        assertThat(response.result().limitedByAvailability())
                .isTrue();
    }

    @Test
    void shouldEstimateReturns() {

        mockInvestments();

        var response =
                tools.estimateReturns("OPP-101", 4);

        assertThat(response.status()).isEqualTo("OK");

        assertThat(response.result().illustrativeMinReturn())
                .isEqualByComparingTo("9000");

        assertThat(response.result().illustrativeMaxReturn())
                .isEqualByComparingTo("11000");

        assertThat(response.result().disclaimer())
                .contains("Returns are not guaranteed")
                .contains("capital may be lost");
    }

    @Test
    void shouldCompareInvestments() {

        mockInvestments();

        var response = tools.compareInvestments(
                "OPP-101",
                "OPP-102",
                new BigDecimal("200000"));

        assertThat(response.status()).isEqualTo("OK");

        assertThat(response.result().first()
                .affordability().purchasableUnits())
                .isEqualTo(8);

        assertThat(response.result().second()
                .affordability().purchasableUnits())
                .isEqualTo(3);

        var withoutBudget = tools.compareInvestments(
                "OPP-101", "OPP-102", null);

        assertThat(withoutBudget.status())
                .isEqualTo("OK");

        assertThat(withoutBudget.result().first()
                .affordability()).isNull();
    }

    @Test
    void shouldRejectInvalidBudget() {

        assertThat(tools.calculateAffordability(
                "OPP-101", BigDecimal.ZERO).status())
                .isEqualTo("INVALID_INPUT");

        assertThat(tools.calculateAffordability(
                "OPP-101", null).status())
                .isEqualTo("INVALID_INPUT");

        assertThat(tools.calculateAffordability(
                "OPP-101", new BigDecimal("-100"))
                .status()).isEqualTo("INVALID_INPUT");

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectInvalidUnits() {

        mockInvestments();

        assertThat(tools.estimateReturns(
                "OPP-101", null).status())
                .isEqualTo("INVALID_INPUT");

        assertThat(tools.estimateReturns(
                "OPP-101", 0).status())
                .isEqualTo("INVALID_INPUT");

        assertThat(tools.estimateReturns(
                "OPP-102", 4).status())
                .isEqualTo("INVALID_INPUT");
    }

    @Test
    void shouldHandleUnknownInvestment() {

        when(investmentService.getInvestmentById("OPP-999"))
                .thenReturn(Optional.empty());

        var response = tools.calculateAffordability(
                "OPP-999",
                new BigDecimal("100000"));

        assertThat(response.status()).isEqualTo("NOT_FOUND");
        assertThat(response.result()).isNull();

        assertThat(tools.estimateReturns(
                "OPP-999", 1).status())
                .isEqualTo("NOT_FOUND");

        assertThat(tools.compareInvestments(
                "OPP-999", "OPP-101", null).status())
                .isEqualTo("NOT_FOUND");
    }

    @Test
    void shouldRejectMissingInvestmentId() {

        assertThat(tools.calculateAffordability(
                null, new BigDecimal("100000"))
                .status()).isEqualTo("INVALID_INPUT");

        assertThat(tools.estimateReturns(
                " ", 1).status())
                .isEqualTo("INVALID_INPUT");

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectInvalidComparison() {

        assertThat(tools.compareInvestments(
                "OPP-101", "opp-101", null).status())
                .isEqualTo("INVALID_INPUT");

        assertThat(tools.compareInvestments(
                "OPP-101", null, null).status())
                .isEqualTo("INVALID_INPUT");

        assertThat(tools.compareInvestments(
                "OPP-101", "OPP-102", BigDecimal.ZERO)
                .status()).isEqualTo("INVALID_INPUT");

        verifyNoInteractions(investmentService);
    }

    private void mockInvestments() {

        InvestmentOpportunityDto first =
                new InvestmentOpportunityDto(
                        "OPP-101",
                        "Bengaluru Cold Storage Fund",
                        new BigDecimal("25000"),
                        40,
                        "9-11",
                        "Low",
                        24,
                        "Units can be sold back only after the lock-in, "
                        + "subject to buyer availability."
                );

        InvestmentOpportunityDto second =
                new InvestmentOpportunityDto(
                        "OPP-102",
                        "Vintage Whisky Cask Pool",
                        new BigDecimal("50000"),
                        3,
                        "12-16",
                        "Medium",
                        60,
                        "No early exit."
                );

        when(investmentService.getInvestmentById("OPP-101"))
                .thenReturn(Optional.of(first));

        when(investmentService.getInvestmentById("OPP-102"))
                .thenReturn(Optional.of(second));
    }
}
