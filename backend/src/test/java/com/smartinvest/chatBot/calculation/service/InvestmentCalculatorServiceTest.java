
package com.smartinvest.chatBot.calculation.service;

import com.smartinvest.chatBot.calculation.dto.AffordabilityResult;
import com.smartinvest.chatBot.common.exception.InvestmentNotFoundException;
import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvestmentCalculatorServiceTest {

    private InvestmentOpportunityService investmentService;
    private InvestmentCalculatorService calculator;

    @BeforeEach
    void setUp() {
        investmentService = mock(
                InvestmentOpportunityService.class);

        calculator = new InvestmentCalculatorService(
                investmentService);
    }

    @Test
    void shouldCalculateAffordableUnits() {

        mockOpportunity("OPP-101", "25000", 40);

        AffordabilityResult result =
                calculator.calculateAffordability(
                        "OPP-101", new BigDecimal("100000"));

        assertThat(result.purchasableUnits()).isEqualTo(4);

        assertThat(result.investmentAmount())
                .isEqualByComparingTo("100000");

        assertThat(result.remainingBudget())
                .isEqualByComparingTo("0");

        assertThat(result.limitedByAvailability()).isFalse();
    }

    @Test
    void shouldRespectAvailableUnits() {

        mockOpportunity("OPP-102", "50000", 3);

        AffordabilityResult result =
                calculator.calculateAffordability(
                        "OPP-102", new BigDecimal("200000"));

        assertThat(result.purchasableUnits()).isEqualTo(3);

        assertThat(result.investmentAmount())
                .isEqualByComparingTo("150000");

        assertThat(result.remainingBudget())
                .isEqualByComparingTo("50000");

        assertThat(result.limitedByAvailability()).isTrue();
    }

    @Test
    void shouldCalculateRemainingBudget() {

        mockOpportunity("OPP-101", "25000", 40);

        AffordabilityResult result =
                calculator.calculateAffordability(
                        "OPP-101", new BigDecimal("60000"));

        assertThat(result.purchasableUnits()).isEqualTo(2);

        assertThat(result.remainingBudget())
                .isEqualByComparingTo("10000");
    }

    @Test
    void shouldReturnZeroUnitsForInsufficientBudget() {

        mockOpportunity("OPP-101", "25000", 40);

        AffordabilityResult result =
                calculator.calculateAffordability(
                        "OPP-101", new BigDecimal("5000"));

        assertThat(result.purchasableUnits()).isZero();

        assertThat(result.remainingBudget())
                .isEqualByComparingTo("5000");
    }

    @Test
    void shouldRejectInvalidBudget() {

        assertThatThrownBy(() ->
                calculator.calculateAffordability(
                        "OPP-101", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                calculator.calculateAffordability(
                        "OPP-101", new BigDecimal("-1000")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                calculator.calculateAffordability(
                        "OPP-101", null))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectUnknownInvestment() {

        when(investmentService.getInvestmentById("OPP-999"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                calculator.calculateAffordability(
                        "OPP-999", new BigDecimal("100000")))
                .isInstanceOf(InvestmentNotFoundException.class);
    }

    @Test
    void shouldHandleSoldOutInvestment() {

        mockOpportunity("TEST-001", "25000", 0);

        AffordabilityResult result =
                calculator.calculateAffordability(
                        "TEST-001", new BigDecimal("100000"));

        assertThat(result.purchasableUnits()).isZero();

        assertThat(result.investmentAmount())
                .isEqualByComparingTo("0");

        assertThat(result.remainingBudget())
                .isEqualByComparingTo("100000");

        assertThat(result.limitedByAvailability()).isTrue();
    }

    private void mockOpportunity(
            String id, String price, int unitsLeft) {

        InvestmentOpportunityDto opportunity = mock(
                InvestmentOpportunityDto.class);
        when(opportunity.id()).thenReturn(id);
        when(opportunity.unitPrice())
                .thenReturn(new BigDecimal(price));

        when(opportunity.unitsLeft())
                .thenReturn(unitsLeft);

        when(investmentService.getInvestmentById(id))
                .thenReturn(Optional.of(opportunity));
    }
}
