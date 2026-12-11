
package com.smartinvest.chatBot.calculation.service;

import com.smartinvest.chatBot.calculation.dto.InvestmentComparisonResult;
import com.smartinvest.chatBot.common.exception.InvestmentNotFoundException;
import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvestmentComparisonServiceTest {

    private InvestmentOpportunityService investmentService;
    private InvestmentComparisonService comparisonService;

    @BeforeEach
    void setUp() {

        investmentService =
                mock(InvestmentOpportunityService.class);

        InvestmentCalculatorService calculator =
                new InvestmentCalculatorService(
                        investmentService);

        comparisonService =
                new InvestmentComparisonService(
                        investmentService, calculator);
    }

    @Test
    void shouldCompareInvestmentDetailsWithoutBudget() {

        mockInvestments();

        InvestmentComparisonResult result =
                comparisonService.compareInvestments(
                        "OPP-101", "OPP-102", null);

        assertThat(result.first().opportunity().id())
                .isEqualTo("OPP-101");

        assertThat(result.second().opportunity().id())
                .isEqualTo("OPP-102");

        assertThat(result.first().opportunity().risk())
                .isEqualTo("Low");

        assertThat(result.second().opportunity().risk())
                .isEqualTo("Medium");

        assertThat(result.first().opportunity().lockInMonths())
                .isEqualTo(24);

        assertThat(result.second().opportunity().lockInMonths())
                .isEqualTo(60);

        assertThat(result.second().opportunity().exit())
                .isEqualTo("No early exit.");

        assertThat(result.first().affordability()).isNull();
        assertThat(result.second().affordability()).isNull();

        assertThat(result.disclaimer())
                .contains("Expected returns are not guaranteed")
                .contains("Capital may be lost");
    }

    @Test
    void shouldCompareAffordabilityUsingSameBudget() {

        mockInvestments();

        InvestmentComparisonResult result =
                comparisonService.compareInvestments(
                        "OPP-101",
                        "OPP-102",
                        new BigDecimal("200000"));

        assertThat(result.first().affordability()
                .purchasableUnits()).isEqualTo(8);

        assertThat(result.second().affordability()
                .purchasableUnits()).isEqualTo(3);

        assertThat(result.second().affordability()
                .investmentAmount())
                .isEqualByComparingTo("150000");

        assertThat(result.second().affordability()
                .remainingBudget())
                .isEqualByComparingTo("50000");

        assertThat(result.second().affordability()
                .limitedByAvailability()).isTrue();

        verify(investmentService).getInvestmentById("OPP-101");
        verify(investmentService).getInvestmentById("OPP-102");

        verifyNoMoreInteractions(investmentService);
    }

    @Test
    void shouldRejectSameInvestment() {

        assertThatThrownBy(() ->
                comparisonService.compareInvestments(
                        "OPP-101", "OPP-101", null))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectMissingInvestmentIds() {

        assertThatThrownBy(() ->
                comparisonService.compareInvestments(
                        null, "OPP-102", null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                comparisonService.compareInvestments(
                        "OPP-101", " ", null))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectInvalidBudget() {

        assertThatThrownBy(() ->
                comparisonService.compareInvestments(
                        "OPP-101", "OPP-102", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                comparisonService.compareInvestments(
                        "OPP-101", "OPP-102",
                        new BigDecimal("-1000")))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectUnknownInvestment() {

        mockInvestments();

        when(investmentService.getInvestmentById("OPP-999"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                comparisonService.compareInvestments(
                        "OPP-101", "OPP-999", null))
                .isInstanceOf(InvestmentNotFoundException.class);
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
