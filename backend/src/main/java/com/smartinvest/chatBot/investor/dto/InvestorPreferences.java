
package com.smartinvest.chatBot.investor.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public record InvestorPreferences(

        @DecimalMin(
                value = "0",
                inclusive = false,
                message = "Budget must be greater than zero")
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Budget exceeds supported precision")
        BigDecimal budget,

        RiskTolerance maxRisk,

        @Min(
                value = 0,
                message = "Maximum lock-in cannot be negative")
        Integer maxLockInMonths
) {

    public enum RiskTolerance {
        LOW,
        MEDIUM,
        HIGH
    }
}
