
package com.smartinvest.chatBot.investment;
import com.smartinvest.chatBot.config.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.entity.InvestmentOpportunity;
import com.smartinvest.chatBot.investment.repository.InvestmentOpportunityRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class InvestmentOpportunityRepositoryTest {

    @Autowired
    private InvestmentOpportunityRepository repository;

    @Test
    void shouldFindAllInvestmentOpportunities() {

        assertThat(repository.findAll())
                .extracting(InvestmentOpportunity::getId)
                .containsExactlyInAnyOrder(
                        "OPP-101", "OPP-102", "OPP-103");
    }

    @Test
    void shouldFindInvestmentById() {

        InvestmentOpportunity opportunity =
                repository.findById("OPP-101").orElseThrow();

        assertThat(opportunity.getName())
                .isEqualTo("Bengaluru Cold Storage Fund");

        assertThat(opportunity.getUnitPrice())
                .isEqualByComparingTo(new BigDecimal("25000"));

        assertThat(opportunity.getUnitsLeft()).isEqualTo(40);
    }

    @Test
    void shouldFindLowRiskInvestments() {

        assertThat(repository.findByRiskIgnoreCase("low"))
                .extracting(InvestmentOpportunity::getId)
                .containsExactly("OPP-101");
    }

    @Test
    void shouldFindAvailableInvestments() {

        assertThat(repository.findByUnitsLeftGreaterThan(0))
                .hasSize(3);
    }

    @Test
    void shouldFilterByLockInPeriod() {

        assertThat(
                repository.findByLockInMonthsLessThanEqual(24))
                .extracting(InvestmentOpportunity::getId)
                .containsExactly("OPP-101");
    }

    @Test
    void shouldReturnEmptyForUnknownInvestment() {

        assertThat(repository.findById("OPP-999"))
                .isEmpty();
    }

    @Test
    void shouldMapInvestmentToDto() {

        InvestmentOpportunity opportunity =
                repository.findById("OPP-103").orElseThrow();

        InvestmentOpportunityDto dto =
                InvestmentOpportunityDto.from(opportunity);

        assertThat(dto.id()).isEqualTo("OPP-103");

        assertThat(dto.expectedReturnPercent())
                .isEqualTo("0-30");

        assertThat(dto.risk()).isEqualTo("High");

        assertThat(dto.exit())
                .isEqualTo(
                        "Returns depend on box office. Capital can be lost.");
    }
}
