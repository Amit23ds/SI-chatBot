
package com.smartinvest.chatBot.investor.dto;

import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;

import java.util.List;

public record SuitabilityResult(
        InvestorPreferences preferences,
        List<InvestmentAssessment> assessments,
        String disclaimer
) {

    public record InvestmentAssessment(
            InvestmentOpportunityDto opportunity,
            boolean matchesPreferences,
            List<String> exclusionReasons
    ) {
    }
}
