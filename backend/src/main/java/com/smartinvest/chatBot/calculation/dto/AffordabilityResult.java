package com.smartinvest.chatBot.calculation.dto;

import java.math.BigDecimal;

public record AffordabilityResult(
        String opportunityId,
        BigDecimal budget,
        BigDecimal unitPrice,
        int availableUnits,
        int purchasableUnits,
        BigDecimal investmentAmount,
        BigDecimal remainingBudget,
        boolean limitedByAvailability
) {
}