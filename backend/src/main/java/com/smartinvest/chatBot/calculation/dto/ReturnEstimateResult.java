package com.smartinvest.chatBot.calculation.dto;

import java.math.BigDecimal;

public record ReturnEstimateResult(
        String opportunityId,
        String opportunityName,
        int units,
        BigDecimal investmentAmount,
        BigDecimal expectedReturnMinPercent,
        BigDecimal expectedReturnMaxPercent,
        BigDecimal illustrativeMinReturn,
        BigDecimal illustrativeMaxReturn,
        BigDecimal illustrativeMinTotal,
        BigDecimal illustrativeMaxTotal,
        String risk,
        int lockInMonths,
        String exit,
        String disclaimer
) {
}