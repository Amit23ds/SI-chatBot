
package com.smartinvest.chatBot.agent.tools;

import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences.RiskTolerance;
import com.smartinvest.chatBot.investor.dto.SuitabilityResult.InvestmentAssessment;
import com.smartinvest.chatBot.investor.service.InvestorSuitabilityService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvestorPreferenceToolsTest {

    private InvestmentOpportunityService investmentService;
    private InvestorPreferenceTools tools;

    @BeforeEach
    void setUp() {

        investmentService =
                mock(InvestmentOpportunityService.class);

        InvestorSuitabilityService suitabilityService =
                new InvestorSuitabilityService(
                        investmentService);

        tools = new InvestorPreferenceTools(
                suitabilityService);
    }

    @Test
    void shouldAssessCombinedPreferences() {

        mockInvestments();

        var response = tools.assessInvestorPreferences(
                new BigDecimal("100000"),
                " medium ",
                36
        );

        assertThat(response.status()).isEqualTo("OK");

        assertThat(response.result().preferences().maxRisk())
                .isEqualTo(RiskTolerance.MEDIUM);

        assertThat(response.result().assessments())
                .filteredOn(
                        InvestmentAssessment::matchesPreferences)
                .extracting(a -> a.opportunity().id())
                .containsExactly("OPP-101");

        assertThat(response.result().assessments().get(1)
                .exclusionReasons())
                .contains("Lock-in exceeds preferred duration");

        assertThat(response.result().assessments().get(2)
                .exclusionReasons())
                .contains("Risk exceeds investor tolerance");

        assertThat(response.result().disclaimer())
                .contains("Returns are not guaranteed");

        verify(investmentService)
                .getInvestments(null, false, null);
    }

    @Test
    void shouldAllowPartialPreferences() {

        mockInvestments();

        var response = tools.assessInvestorPreferences(
                null, "LOW", null);

        assertThat(response.status()).isEqualTo("OK");

        assertThat(response.result().preferences().budget())
                .isNull();

        assertThat(response.result().preferences()
                .maxLockInMonths()).isNull();

        assertThat(response.result().assessments())
                .filteredOn(
                        InvestmentAssessment::matchesPreferences)
                .extracting(a -> a.opportunity().id())
                .containsExactly("OPP-101");
    }

    @Test
    void shouldRejectInvalidRisk() {

        var response = tools.assessInvestorPreferences(
                null, "EXTREME", null);

        assertThat(response.status())
                .isEqualTo("INVALID_INPUT");

        assertThat(response.result()).isNull();

        assertThat(response.message())
                .contains("LOW, MEDIUM or HIGH");

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectMissingPreferences() {

        var response = tools.assessInvestorPreferences(
                null, null, null);

        assertThat(response.status())
                .isEqualTo("INVALID_INPUT");

        assertThat(response.message())
                .contains("At least one preference");

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectInvalidBudget() {

        assertThat(tools.assessInvestorPreferences(
                BigDecimal.ZERO, null, null).status())
                .isEqualTo("INVALID_INPUT");

        assertThat(tools.assessInvestorPreferences(
                new BigDecimal("-100"), null, null).status())
                .isEqualTo("INVALID_INPUT");

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRejectInvalidLockIn() {

        var response = tools.assessInvestorPreferences(
                null, null, -1);

        assertThat(response.status())
                .isEqualTo("INVALID_INPUT");

        assertThat(response.message())
                .contains("Maximum lock-in cannot be negative");

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldHandleNoMatchingInvestments() {

        mockInvestments();

        var response = tools.assessInvestorPreferences(
                new BigDecimal("1000"),
                "LOW",
                12
        );

        assertThat(response.status()).isEqualTo("OK");

        assertThat(response.result().assessments())
                .hasSize(3)
                .noneMatch(
                        InvestmentAssessment::matchesPreferences);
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
