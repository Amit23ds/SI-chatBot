
package com.smartinvest.chatBot.calculation.dto;

import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;

import java.math.BigDecimal;

public record InvestmentComparisonResult(
        ComparedInvestment first,
        ComparedInvestment second,
        BigDecimal budget,
        String disclaimer
) {

    public record ComparedInvestment(
            InvestmentOpportunityDto opportunity,
            AffordabilityResult affordability
    ) {
    }
}
