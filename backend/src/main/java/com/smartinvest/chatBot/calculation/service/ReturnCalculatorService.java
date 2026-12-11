
package com.smartinvest.chatBot.calculation.service;

import com.smartinvest.chatBot.calculation.dto.ReturnEstimateResult;
import com.smartinvest.chatBot.common.exception.InvestmentNotFoundException;
import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ReturnCalculatorService {

    private static final Pattern RETURN_RANGE =
            Pattern.compile(
                    "(-?\\d+(?:\\.\\d+)?)-(-?\\d+(?:\\.\\d+)?)");

    private static final String DISCLAIMER =
            "Illustrative calculation only. "
            + "Returns are not guaranteed. "
            + "The return period and currency are unspecified. "
            + "Percentages are applied once without compounding. "
            + "Actual returns may fall outside this range, "
            + "and capital may be lost. "
            + "Taxes and fees are not included.";

    private final InvestmentOpportunityService investmentService;

    public ReturnCalculatorService(
            InvestmentOpportunityService investmentService) {

        this.investmentService = investmentService;
    }

    public ReturnEstimateResult calculateReturns(
            String opportunityId,
            int units) {

        if (units <= 0) {
            throw new IllegalArgumentException(
                    "Number of units must be greater than zero");
        }

        InvestmentOpportunityDto opportunity =
                investmentService.getInvestmentById(opportunityId)
                        .orElseThrow(() ->
                                new InvestmentNotFoundException(
                                        opportunityId));

        if (units > opportunity.unitsLeft()) {
            throw new IllegalArgumentException(
                    "Requested units exceed available units");
        }

        Matcher matcher = RETURN_RANGE.matcher(
                opportunity.expectedReturnPercent());

        if (!matcher.matches()) {
            throw new IllegalStateException(
                    "Invalid investment return range");
        }

        BigDecimal minPercent =
                new BigDecimal(matcher.group(1));

        BigDecimal maxPercent =
                new BigDecimal(matcher.group(2));

        if (minPercent.compareTo(maxPercent) > 0) {
            throw new IllegalStateException(
                    "Invalid investment return range");
        }

        BigDecimal investmentAmount =
                opportunity.unitPrice()
                        .multiply(BigDecimal.valueOf(units));

        BigDecimal minReturn =
                calculateReturn(investmentAmount, minPercent);

        BigDecimal maxReturn =
                calculateReturn(investmentAmount, maxPercent);

        return new ReturnEstimateResult(
                opportunity.id(),
                opportunity.name(),
                units,
                investmentAmount,
                minPercent,
                maxPercent,
                minReturn,
                maxReturn,
                investmentAmount.add(minReturn),
                investmentAmount.add(maxReturn),
                opportunity.risk(),
                opportunity.lockInMonths(),
                opportunity.exit(),
                DISCLAIMER
        );
    }

    private BigDecimal calculateReturn(
            BigDecimal investmentAmount,
            BigDecimal percentage) {

        return investmentAmount
                .multiply(percentage)
                .movePointLeft(2)
                .setScale(2, RoundingMode.HALF_UP);
    }
}

