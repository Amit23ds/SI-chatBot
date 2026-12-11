
package com.smartinvest.chatBot.calculation.service;

import com.smartinvest.chatBot.calculation.dto.ReturnEstimateResult;
import com.smartinvest.chatBot.common.exception.InvestmentNotFoundException;
import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReturnCalculatorServiceTest {

    private InvestmentOpportunityService investmentService;
    private ReturnCalculatorService calculator;

    @BeforeEach
    void setUp() {

        investmentService =
                mock(InvestmentOpportunityService.class);

        calculator =
                new ReturnCalculatorService(investmentService);
    }

    @Test
    void shouldCalculateIllustrativeReturns() {

        mockOpportunity(
                "OPP-101", "25000", 40,
                "9-11", "Low", 24);

        ReturnEstimateResult result =
                calculator.calculateReturns("OPP-101", 4);

        assertThat(result.investmentAmount())
                .isEqualByComparingTo("100000");

        assertThat(result.illustrativeMinReturn())
                .isEqualByComparingTo("9000");

        assertThat(result.illustrativeMaxReturn())
                .isEqualByComparingTo("11000");

        assertThat(result.illustrativeMinTotal())
                .isEqualByComparingTo("109000");

        assertThat(result.illustrativeMaxTotal())
                .isEqualByComparingTo("111000");

        assertThat(result.lockInMonths()).isEqualTo(24);
    }

    @Test
    void shouldPreserveCapitalLossWarning() {

        mockOpportunity(
                "OPP-103", "10000", 500,
                "0-30", "High", 36);

        ReturnEstimateResult result =
                calculator.calculateReturns("OPP-103", 5);

        assertThat(result.illustrativeMinReturn())
                .isEqualByComparingTo("0");

        assertThat(result.illustrativeMaxReturn())
                .isEqualByComparingTo("15000");

        assertThat(result.risk()).isEqualTo("High");

        assertThat(result.disclaimer())
                .contains("capital may be lost")
                .contains("Returns are not guaranteed")
                .contains("return period and currency are unspecified");
    }

    @Test
    void shouldHandleDecimalPercentages() {

        mockOpportunity(
                "TEST-001", "10.05", 10,
                "12.5-16.25", "Medium", 12);

        ReturnEstimateResult result =
                calculator.calculateReturns("TEST-001", 1);

        assertThat(result.illustrativeMinReturn())
                .isEqualByComparingTo("1.26");

        assertThat(result.illustrativeMaxReturn())
                .isEqualByComparingTo("1.63");
    }

    @Test
    void shouldHandleNegativeReturns() {

        mockOpportunity(
                "TEST-002", "10000", 10,
                "-10-20", "High", 12);

        ReturnEstimateResult result =
                calculator.calculateReturns("TEST-002", 1);

        assertThat(result.illustrativeMinReturn())
                .isEqualByComparingTo("-1000");

        assertThat(result.illustrativeMinTotal())
                .isEqualByComparingTo("9000");
    }

    @Test
    void shouldRejectExcessUnits() {

        mockOpportunity(
                "OPP-102", "50000", 3,
                "12-16", "Medium", 60);

        assertThatThrownBy(() ->
                calculator.calculateReturns("OPP-102", 4))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(
                        "Requested units exceed available units");
    }

    @Test
    void shouldRejectNonPositiveUnits() {

        assertThatThrownBy(() ->
                calculator.calculateReturns("OPP-101", 0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                calculator.calculateReturns("OPP-101", -1))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectUnknownInvestment() {

        when(investmentService.getInvestmentById("OPP-999"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                calculator.calculateReturns("OPP-999", 1))
                .isInstanceOf(InvestmentNotFoundException.class);
    }

    @Test
    void shouldRejectInvalidReturnRange() {

        mockOpportunity(
                "TEST-003", "10000", 10,
                "20-10", "High", 12);

        assertThatThrownBy(() ->
                calculator.calculateReturns("TEST-003", 1))
                .isInstanceOf(IllegalStateException.class);
    }

    private void mockOpportunity(
            String id,
            String price,
            int availableUnits,
            String returnRange,
            String risk,
            int lockInMonths) {

        InvestmentOpportunityDto opportunity =
                new InvestmentOpportunityDto(
                        id,
                        "Test Investment",
                        new BigDecimal(price),
                        availableUnits,
                        returnRange,
                        risk,
                        lockInMonths,
                        "Test exit conditions"
                );

        when(investmentService.getInvestmentById(id))
                .thenReturn(Optional.of(opportunity));
    }
}
