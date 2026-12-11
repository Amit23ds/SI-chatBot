
package com.smartinvest.chatBot.investment.dto;

import com.smartinvest.chatBot.investment.entity.InvestmentOpportunity;

import java.math.BigDecimal;

public record InvestmentOpportunityDto(
        String id,
        String name,
        BigDecimal unitPrice,
        int unitsLeft,
        String expectedReturnPercent,
        String risk,
        int lockInMonths,
        String exit
) {

    public static InvestmentOpportunityDto from(
            InvestmentOpportunity opportunity) {

        String returnRange =
                opportunity.getExpectedReturnMin()
                        .stripTrailingZeros().toPlainString()
                + "-"
                + opportunity.getExpectedReturnMax()
                        .stripTrailingZeros().toPlainString();

        return new InvestmentOpportunityDto(
                opportunity.getId(),
                opportunity.getName(),
                opportunity.getUnitPrice(),
                opportunity.getUnitsLeft(),
                returnRange,
                opportunity.getRisk(),
                opportunity.getLockInMonths(),
                opportunity.getExitDescription()
        );
    }
}

