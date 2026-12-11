
package com.smartinvest.chatBot.investment.service;

import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.entity.InvestmentOpportunity;
import com.smartinvest.chatBot.investment.repository.InvestmentOpportunityRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class InvestmentOpportunityServiceTest {

    private InvestmentOpportunityRepository repository;
    private InvestmentOpportunityService service;

    @BeforeEach
    void setUp() {
        repository = mock(InvestmentOpportunityRepository.class);
        service = new InvestmentOpportunityService(repository);
    }

    @Test
    void shouldReturnInvestmentsSortedById() {

        InvestmentOpportunity first =
                createOpportunity("OPP-101", "Low", 40, 24);

        InvestmentOpportunity second =
                createOpportunity("OPP-102", "Medium", 3, 60);

        when(repository.findAll())
                .thenReturn(List.of(second, first));

        assertThat(service.getInvestments(null, false, null))
                .extracting(InvestmentOpportunityDto::id)
                .containsExactly("OPP-101", "OPP-102");

        verify(repository).findAll();
    }

    @Test
    void shouldApplyCombinedFilters() {

        InvestmentOpportunity matching =
                createOpportunity("TEST-001", "Low", 40, 24);

        InvestmentOpportunity highRisk =
                createOpportunity("TEST-002", "High", 50, 24);

        InvestmentOpportunity soldOut =
                createOpportunity("TEST-003", "Low", 0, 24);

        InvestmentOpportunity longLockIn =
                createOpportunity("TEST-004", "Low", 20, 60);

        when(repository.findAll())
                .thenReturn(List.of(
                        matching, highRisk, soldOut, longLockIn));

        assertThat(service.getInvestments("low", true, 24))
                .extracting(InvestmentOpportunityDto::id)
                .containsExactly("TEST-001");
    }

    @Test
    void shouldReturnInvestmentById() {

        InvestmentOpportunity opportunity =
                createOpportunity("OPP-101", "Low", 40, 24);

        when(repository.findById("OPP-101"))
                .thenReturn(Optional.of(opportunity));

        Optional<InvestmentOpportunityDto> result =
                service.getInvestmentById("OPP-101");

        assertThat(result).isPresent();

        assertThat(result.orElseThrow().id())
                .isEqualTo("OPP-101");

        verify(repository).findById("OPP-101");
    }

    @Test
    void shouldReturnEmptyForUnknownInvestment() {

        when(repository.findById("OPP-999"))
                .thenReturn(Optional.empty());

        assertThat(service.getInvestmentById("OPP-999"))
                .isEmpty();
    }

    private InvestmentOpportunity createOpportunity(
            String id,
            String risk,
            int unitsLeft,
            int lockInMonths) {

        InvestmentOpportunity opportunity =
                mock(InvestmentOpportunity.class);

        when(opportunity.getId()).thenReturn(id);
        when(opportunity.getName()).thenReturn("Test Investment");
        when(opportunity.getRisk()).thenReturn(risk);
        when(opportunity.getUnitsLeft()).thenReturn(unitsLeft);
        when(opportunity.getLockInMonths()).thenReturn(lockInMonths);

        when(opportunity.getUnitPrice())
                .thenReturn(new BigDecimal("25000"));

        when(opportunity.getExpectedReturnMin())
                .thenReturn(new BigDecimal("9"));

        when(opportunity.getExpectedReturnMax())
                .thenReturn(new BigDecimal("11"));

        when(opportunity.getExitDescription())
                .thenReturn("Test exit condition");

        return opportunity;
    }
}
