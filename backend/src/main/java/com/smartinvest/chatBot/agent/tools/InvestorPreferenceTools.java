
package com.smartinvest.chatBot.agent.tools;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences.RiskTolerance;
import com.smartinvest.chatBot.investor.dto.SuitabilityResult;
import com.smartinvest.chatBot.investor.service.InvestorSuitabilityService;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;

@Component
public class InvestorPreferenceTools {

    private final InvestorSuitabilityService suitabilityService;

    public InvestorPreferenceTools(
            InvestorSuitabilityService suitabilityService) {

        this.suitabilityService = suitabilityService;
    }

    @Tool(
        name = "assessInvestorPreferences",
        description = """
            Assess fictional investment opportunities against
            the investor's explicitly provided preferences.

            Supports investment budget, maximum acceptable
            risk and maximum lock-in duration in months.

            All parameters are individually optional,
            but at least one preference must be provided.

            Never invent missing investor preferences.

            Medium risk tolerance includes Low and Medium
            risk investments.

            Return matching and excluded investments,
            including the reasons for exclusion.

            Matching preferences does not establish
            financial suitability or guarantee safety.

            Never recommend an investment solely because
            it matches these preferences.

            Always preserve the returned disclaimer.
            """
    )
    public PreferenceToolResult assessInvestorPreferences(

            @ToolParam(
                description = "Positive investment budget, if provided",
                required = false
            )
            BigDecimal budget,

            @ToolParam(
                description = """
                    Maximum acceptable risk:
                    LOW, MEDIUM or HIGH.
                    Omit if not provided.
                    """,
                required = false
            )
            String maxRisk,

            @ToolParam(
                description = """
                    Maximum acceptable lock-in in months.
                    Omit if not provided.
                    """,
                required = false
            )
            Integer maxLockInMonths) {

        try {

            RiskTolerance riskTolerance =
                    parseRiskTolerance(maxRisk);

            InvestorPreferences preferences =
                    new InvestorPreferences(
                            budget,
                            riskTolerance,
                            maxLockInMonths
                    );

            SuitabilityResult result =
                    suitabilityService.assessInvestments(
                            preferences);

            return new PreferenceToolResult(
                    "OK",
                    result,
                    "Investment preference assessment completed."
            );

        } catch (IllegalArgumentException exception) {

            return new PreferenceToolResult(
                    "INVALID_INPUT",
                    null,
                    exception.getMessage()
            );
        }
    }

    private RiskTolerance parseRiskTolerance(String risk) {

        if (risk == null) {
            return null;
        }

        try {

            return RiskTolerance.valueOf(
                    risk.trim().toUpperCase(Locale.ROOT));

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Maximum risk must be LOW, MEDIUM or HIGH");
        }
    }

    public record PreferenceToolResult(
            String status,
            SuitabilityResult result,
            String message
    ) {
    }
}
