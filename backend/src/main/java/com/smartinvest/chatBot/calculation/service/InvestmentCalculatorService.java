
package com.smartinvest.chatBot.calculation.service;

import com.smartinvest.chatBot.calculation.dto.AffordabilityResult;
import com.smartinvest.chatBot.common.exception.InvestmentNotFoundException;
import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class InvestmentCalculatorService {

    private final InvestmentOpportunityService investmentService;

    public InvestmentCalculatorService(
            InvestmentOpportunityService investmentService) {

        this.investmentService = investmentService;
    }

    public AffordabilityResult calculateAffordability(
            String opportunityId,
            BigDecimal budget) {

        if (budget == null || budget.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Budget must be greater than zero");
        }

        InvestmentOpportunityDto opportunity =
                investmentService.getInvestmentById(opportunityId)
                        .orElseThrow(() ->
                                new InvestmentNotFoundException(
                                        opportunityId));

        BigDecimal affordableUnits =
                budget.divideToIntegralValue(
                        opportunity.unitPrice());

        BigDecimal availableUnits =
                BigDecimal.valueOf(opportunity.unitsLeft());

        int purchasableUnits =
                affordableUnits.min(availableUnits)
                        .intValueExact();

        BigDecimal investmentAmount =
                opportunity.unitPrice().multiply(
                        BigDecimal.valueOf(purchasableUnits));

        BigDecimal remainingBudget =
                budget.subtract(investmentAmount);

        boolean limitedByAvailability =
                affordableUnits.compareTo(availableUnits) > 0;

        return new AffordabilityResult(
                opportunityId,
                budget,
                opportunity.unitPrice(),
                opportunity.unitsLeft(),
                purchasableUnits,
                investmentAmount,
                remainingBudget,
                limitedByAvailability
        );
    }
}
