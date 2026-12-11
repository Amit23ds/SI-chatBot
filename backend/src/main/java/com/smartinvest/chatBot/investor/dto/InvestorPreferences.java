
package com.smartinvest.chatBot.investor.dto;

import java.math.BigDecimal;

public record InvestorPreferences(
        BigDecimal budget,
        RiskTolerance maxRisk,
        Integer maxLockInMonths
) {

    public enum RiskTolerance {
        LOW,
        MEDIUM,
        HIGH
    }
}
