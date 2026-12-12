
package com.smartinvest.chatBot.agent.tools;

import com.smartinvest.chatBot.agent.tools.InvestmentTools.InvestmentToolResult;
import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvestmentToolsTest {

    private InvestmentOpportunityService investmentService;
    private InvestmentTools tools;

    @BeforeEach
    void setUp() {

        investmentService =
                mock(InvestmentOpportunityService.class);

        tools = new InvestmentTools(investmentService);
    }

    @Test
    void shouldListInvestmentsWithoutFilters() {

        when(investmentService
                .getInvestments(null, false, null))
                .thenReturn(List.of(createOpportunity()));

        InvestmentToolResult result =
                tools.listInvestments(null, null, null);

        assertThat(result.status()).isEqualTo("OK");

        assertThat(result.opportunities())
                .hasSize(1);

        verify(investmentService)
                .getInvestments(null, false, null);
    }

    @Test
    void shouldPassFiltersToInvestmentService() {

        when(investmentService
                .getInvestments("LOW", true, 24))
                .thenReturn(List.of(createOpportunity()));

        InvestmentToolResult result =
                tools.listInvestments("low", true, 24);

        assertThat(result.status()).isEqualTo("OK");

        assertThat(result.opportunities())
                .hasSize(1);

        verify(investmentService)
                .getInvestments("LOW", true, 24);
    }

    @Test
    void shouldHandleNoMatchingInvestments() {

        when(investmentService
                .getInvestments(null, true, 6))
                .thenReturn(List.of());

        InvestmentToolResult result =
                tools.listInvestments(null, true, 6);

        assertThat(result.status()).isEqualTo("OK");
        assertThat(result.opportunities()).isEmpty();

        assertThat(result.message())
                .contains("No investments match");
    }

    @Test
    void shouldRejectInvalidFilters() {

        assertThat(tools.listInvestments(
                "Extreme", null, null).status())
                .isEqualTo("INVALID_INPUT");

        assertThat(tools.listInvestments(
                null, null, -1).status())
                .isEqualTo("INVALID_INPUT");

        verifyNoInteractions(investmentService);
    }

    @Test
    void shouldRetrieveInvestmentDetails() {

        when(investmentService
                .getInvestmentById("OPP-101"))
                .thenReturn(Optional.of(createOpportunity()));

        InvestmentToolResult result =
                tools.getInvestmentDetails("opp-101");

        assertThat(result.status()).isEqualTo("OK");

        InvestmentOpportunityDto opportunity =
                result.opportunities().getFirst();

        assertThat(opportunity.id())
                .isEqualTo("OPP-101");

        assertThat(opportunity.expectedReturnPercent())
                .isEqualTo("9-11");

        assertThat(opportunity.unitPrice())
                .isEqualByComparingTo("25000");

        assertThat(opportunity.exit())
                .contains("subject to buyer availability");

        verify(investmentService)
                .getInvestmentById("OPP-101");
    }

    @Test
    void shouldHandleUnknownInvestment() {

        when(investmentService
                .getInvestmentById("OPP-999"))
                .thenReturn(Optional.empty());

        InvestmentToolResult result =
                tools.getInvestmentDetails("OPP-999");

        assertThat(result.status())
                .isEqualTo("NOT_FOUND");

        assertThat(result.opportunities()).isEmpty();
    }

    @Test
    void shouldRejectMissingInvestmentId() {

        assertThat(tools.getInvestmentDetails(null).status())
                .isEqualTo("INVALID_INPUT");

        assertThat(tools.getInvestmentDetails(" ").status())
                .isEqualTo("INVALID_INPUT");

        verifyNoInteractions(investmentService);
    }

    private InvestmentOpportunityDto createOpportunity() {

        return new InvestmentOpportunityDto(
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
    }
}
