
package com.smartinvest.chatBot.investor.service;

import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences.RiskTolerance;
import com.smartinvest.chatBot.investor.dto.SuitabilityResult;
import com.smartinvest.chatBot.investor.dto.SuitabilityResult.InvestmentAssessment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvestorSuitabilityServiceTest {

    private InvestmentOpportunityService investmentService;
    private InvestorSuitabilityService suitabilityService;

    @BeforeEach
    void setUp() {

        investmentService =
                mock(InvestmentOpportunityService.class);

        suitabilityService =
                new InvestorSuitabilityService(investmentService);
    }

    @Test
    void shouldMatchCombinedPreferences() {

        mockInvestments();

        InvestorPreferences preferences =
                new InvestorPreferences(
                        new BigDecimal("100000"),
                        RiskTolerance.MEDIUM,
                        36
                );

        SuitabilityResult result =
                suitabilityService.assessInvestments(preferences);

        assertThat(result.assessments())
                .filteredOn(
                        InvestmentAssessment::matchesPreferences)
                .extracting(a -> a.opportunity().id())
                .containsExactly("OPP-101");

        assertThat(result.assessments().get(1)
                .exclusionReasons())
                .contains("Lock-in exceeds preferred duration");

        assertThat(result.assessments().get(2)
                .exclusionReasons())
                .contains("Risk exceeds investor tolerance");
    }

    @Test
    void shouldAcceptLowerRiskThanMaximum() {

        mockInvestments();

        SuitabilityResult result =
                suitabilityService.assessInvestments(
                        new InvestorPreferences(
                                null,
                                RiskTolerance.MEDIUM,
                                null));

        assertThat(result.assessments())
                .filteredOn(
                        InvestmentAssessment::matchesPreferences)
                .extracting(a -> a.opportunity().id())
                .containsExactly("OPP-101", "OPP-102");
    }

    @Test
    void shouldCheckBudgetAndPreserveRiskWarnings() {

        mockInvestments();

        SuitabilityResult result =
                suitabilityService.assessInvestments(
                        new InvestorPreferences(
                                new BigDecimal("10000"),
                                null,
                                null));

        assertThat(result.assessments())
                .filteredOn(
                        InvestmentAssessment::matchesPreferences)
                .extracting(a -> a.opportunity().id())
                .containsExactly("OPP-103");

        assertThat(result.assessments().get(0)
                .exclusionReasons())
                .contains("Budget is insufficient for one unit");

        assertThat(result.assessments().get(2)
                .opportunity().exit())
                .contains("Capital can be lost");

        assertThat(result.disclaimer())
                .contains("Returns are not guaranteed");
    }

    @Test
    void shouldExcludeSoldOutInvestments() {

        InvestmentOpportunityDto soldOut =
                new InvestmentOpportunityDto(
                        "TEST-001",
                        "Sold Out Test Investment",
                        new BigDecimal("10000"),
                        0,
                        "5-8",
                        "Low",
                        12,
                        "Test exit conditions"
                );

        when(investmentService
                .getInvestments(null, false, null))
                .thenReturn(List.of(soldOut));

        SuitabilityResult result =
                suitabilityService.assessInvestments(
                        new InvestorPreferences(
                                new BigDecimal("100000"),
                                RiskTolerance.LOW,
                                24));

        assertThat(result.assessments().getFirst()
                .matchesPreferences()).isFalse();

        assertThat(result.assessments().getFirst()
                .exclusionReasons())
                .contains("No investment units available");
    }

    @Test
    void shouldRespectMaximumLockIn() {

        mockInvestments();

        SuitabilityResult result =
                suitabilityService.assessInvestments(
                        new InvestorPreferences(
                                null, null, 24));

        assertThat(result.assessments())
                .filteredOn(
                        InvestmentAssessment::matchesPreferences)
                .extracting(a -> a.opportunity().id())
                .containsExactly("OPP-101");
    }

    @Test
    void shouldRejectMissingPreferences() {

        assertThatThrownBy(() ->
                suitabilityService.assessInvestments(null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                suitabilityService.assessInvestments(
                        new InvestorPreferences(
                                null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectInvalidPreferences() {

        assertThatThrownBy(() ->
                suitabilityService.assessInvestments(
                        new InvestorPreferences(
                                BigDecimal.ZERO, null, null)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                suitabilityService.assessInvestments(
                        new InvestorPreferences(
                                new BigDecimal("-1000"),
                                null, null)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                suitabilityService.assessInvestments(
                        new InvestorPreferences(
                                null, null, -1)))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldHandleEmptyInvestmentCatalog() {

        when(investmentService
                .getInvestments(null, false, null))
                .thenReturn(List.of());

        SuitabilityResult result =
                suitabilityService.assessInvestments(
                        new InvestorPreferences(
                                null,
                                RiskTolerance.LOW,
                                null));

        assertThat(result.assessments()).isEmpty();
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

        InvestmentOpportunityDto third =
                new InvestmentOpportunityDto(
                        "OPP-103",
                        "Indie Film Slate 2027",
                        new BigDecimal("10000"),
                        500,
                        "0-30",
                        "High",
                        36,
                        "Returns depend on box office. Capital can be lost."
                );

        when(investmentService
                .getInvestments(null, false, null))
                .thenReturn(List.of(first, second, third));
    }
}
