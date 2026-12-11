
package com.smartinvest.chatBot.calculation.service;

import com.smartinvest.chatBot.calculation.dto.AffordabilityResult;
import com.smartinvest.chatBot.calculation.dto.InvestmentComparisonResult;
import com.smartinvest.chatBot.calculation.dto.InvestmentComparisonResult.ComparedInvestment;
import com.smartinvest.chatBot.common.exception.InvestmentNotFoundException;
import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class InvestmentComparisonService {

    private static final String DISCLAIMER =
            "Comparison is for informational purposes only. "
            + "Expected returns are not guaranteed. "
            + "Capital may be lost. "
            + "Currency and return period are unspecified. "
            + "Lock-in expiry does not guarantee liquidity. "
            + "Affordability is calculated independently "
            + "for each opportunity using the same budget. "
            + "No investment is recommended or purchased.";

    private final InvestmentOpportunityService investmentService;
    private final InvestmentCalculatorService calculator;

    public InvestmentComparisonService(
            InvestmentOpportunityService investmentService,
            InvestmentCalculatorService calculator) {

        this.investmentService = investmentService;
        this.calculator = calculator;
    }

    public InvestmentComparisonResult compareInvestments(
            String firstId,
            String secondId,
            BigDecimal budget) {

        if (firstId == null || firstId.isBlank()
                || secondId == null || secondId.isBlank()) {

            throw new IllegalArgumentException(
                    "Two investment IDs are required");
        }

        if (firstId.equals(secondId)) {
            throw new IllegalArgumentException(
                    "Select two different investment opportunities");
        }

        if (budget != null && budget.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Budget must be greater than zero");
        }

        InvestmentOpportunityDto first =
                findInvestment(firstId);

        InvestmentOpportunityDto second =
                findInvestment(secondId);

        return new InvestmentComparisonResult(
                createComparedInvestment(first, budget),
                createComparedInvestment(second, budget),
                budget,
                DISCLAIMER
        );
    }

    private InvestmentOpportunityDto findInvestment(String id) {

        return investmentService.getInvestmentById(id)
                .orElseThrow(() ->
                        new InvestmentNotFoundException(id));
    }

    private ComparedInvestment createComparedInvestment(
            InvestmentOpportunityDto opportunity,
            BigDecimal budget) {

        AffordabilityResult affordability = budget == null
                ? null
                : calculator.calculateForOpportunity(
                        opportunity, budget);

        return new ComparedInvestment(
                opportunity,
                affordability
        );
    }
}
