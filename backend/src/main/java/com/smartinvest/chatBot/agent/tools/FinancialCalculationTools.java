
package com.smartinvest.chatBot.agent.tools;

import com.smartinvest.chatBot.calculation.dto.AffordabilityResult;
import com.smartinvest.chatBot.calculation.dto.ReturnEstimateResult;
import com.smartinvest.chatBot.calculation.dto.InvestmentComparisonResult;

import com.smartinvest.chatBot.calculation.service.InvestmentCalculatorService;
import com.smartinvest.chatBot.calculation.service.ReturnCalculatorService;
import com.smartinvest.chatBot.calculation.service.InvestmentComparisonService;

import com.smartinvest.chatBot.common.exception.InvestmentNotFoundException;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.function.Supplier;

@Component
public class FinancialCalculationTools {

    private final InvestmentCalculatorService affordabilityCalculator;
    private final ReturnCalculatorService returnCalculator;
    private final InvestmentComparisonService comparisonService;

    public FinancialCalculationTools(
            InvestmentCalculatorService affordabilityCalculator,
            ReturnCalculatorService returnCalculator,
            InvestmentComparisonService comparisonService) {

        this.affordabilityCalculator = affordabilityCalculator;
        this.returnCalculator = returnCalculator;
        this.comparisonService = comparisonService;
    }

    @Tool(
        name = "calculateAffordability",
        description = """
            Calculate how many whole investment units
            can be afforded using the investor's budget.

            Accounts for current available units,
            total investment amount and remaining budget.

            Always use this tool for affordability calculations.
            Never calculate investment amounts yourself.

            This is informational only and does not
            purchase or reserve investment units.
            """
    )
    public CalculationToolResult<AffordabilityResult>
            calculateAffordability(

            @ToolParam(
                description = "Investment opportunity ID"
            )
            String opportunityId,

            @ToolParam(
                description = "Positive investment budget"
            )
            BigDecimal budget) {

        return execute(() ->
                affordabilityCalculator.calculateAffordability(
                        normalizeId(opportunityId),
                        budget
                ));
    }

    @Tool(
        name = "estimateReturns",
        description = """
            Calculate illustrative investment returns
            for a specified number of available units.

            Uses the expected return percentages stored
            in the SmartInvest database.

            Percentages are applied once without compounding.
            The return period and currency are unspecified.

            Actual returns may fall outside the calculated range.
            Capital may be lost.

            Never describe these results as guaranteed returns,
            guaranteed minimum returns or maturity values.

            Always preserve the returned disclaimer.
            """
    )
    public CalculationToolResult<ReturnEstimateResult>
            estimateReturns(

            @ToolParam(
                description = "Investment opportunity ID"
            )
            String opportunityId,

            @ToolParam(
                description = "Positive number of whole investment units"
            )
            Integer units) {

        return execute(() -> {

            if (units == null) {
                throw new IllegalArgumentException(
                        "Number of units is required");
            }

            return returnCalculator.calculateReturns(
                    normalizeId(opportunityId),
                    units
            );
        });
    }

    @Tool(
        name = "compareInvestments",
        description = """
            Compare two different investment opportunities
            using authoritative investment information.

            Includes price, availability, risk, expected returns,
            lock-in period and exit conditions.

            If the investor provides a budget, calculate
            affordability independently for each opportunity.

            Do not invent a budget if none is provided.

            Explain trade-offs without automatically
            recommending either investment.
            """
    )
    public CalculationToolResult<InvestmentComparisonResult>
            compareInvestments(

            @ToolParam(
                description = "First investment opportunity ID"
            )
            String firstId,

            @ToolParam(
                description = "Second investment opportunity ID"
            )
            String secondId,

            @ToolParam(
                description = "Optional positive investment budget",
                required = false
            )
            BigDecimal budget) {

        return execute(() ->
                comparisonService.compareInvestments(
                        normalizeId(firstId),
                        normalizeId(secondId),
                        budget
                ));
    }

    private String normalizeId(String id) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Investment ID is required");
        }

        return id.trim().toUpperCase(Locale.ROOT);
    }

    private <T> CalculationToolResult<T> execute(
            Supplier<T> operation) {

        try {

            return new CalculationToolResult<>(
                    "OK",
                    operation.get(),
                    "Calculation completed successfully."
            );

        } catch (InvestmentNotFoundException exception) {

            return new CalculationToolResult<>(
                    "NOT_FOUND",
                    null,
                    exception.getMessage()
            );

        } catch (IllegalArgumentException exception) {

            return new CalculationToolResult<>(
                    "INVALID_INPUT",
                    null,
                    exception.getMessage()
            );
        }
    }

    public record CalculationToolResult<T>(
            String status,
            T result,
            String message
    ) {
    }
}
