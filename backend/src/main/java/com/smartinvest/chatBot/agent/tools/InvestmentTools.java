
package com.smartinvest.chatBot.agent.tools;

import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class InvestmentTools {

    private final InvestmentOpportunityService investmentService;

    public InvestmentTools(
            InvestmentOpportunityService investmentService) {

        this.investmentService = investmentService;
    }

    @Tool(
        name = "listInvestments",
        description = """
            Retrieve fictional investment opportunities from
            the SmartInvest database.

            Use this tool when the investor asks about
            available investments, risk categories,
            unit prices, expected returns or lock-in periods.

            All filters are optional. Do not invent filters
            that the investor has not specified.

            Returned expected returns are not guaranteed.
            Currency and return period are unspecified.
            """
    )
    public InvestmentToolResult listInvestments(

            @ToolParam(
                description = "Risk category: Low, Medium or High",
                required = false
            )
            String risk,

            @ToolParam(
                description = """
                    True to include only investments
                    with available units. Defaults to false.
                    """,
                required = false
            )
            Boolean availableOnly,

            @ToolParam(
                description = "Maximum lock-in duration in months",
                required = false
            )
            Integer maxLockInMonths) {

        String normalizedRisk = null;

        if (risk != null) {

            normalizedRisk = risk.trim()
                    .toUpperCase(Locale.ROOT);

            if (!List.of("LOW", "MEDIUM", "HIGH")
                    .contains(normalizedRisk)) {

                return new InvestmentToolResult(
                        "INVALID_INPUT",
                        List.of(),
                        "Risk must be Low, Medium or High."
                );
            }
        }

        if (maxLockInMonths != null
                && maxLockInMonths < 0) {

            return new InvestmentToolResult(
                    "INVALID_INPUT",
                    List.of(),
                    "Maximum lock-in cannot be negative."
            );
        }

        List<InvestmentOpportunityDto> opportunities =
                investmentService.getInvestments(
                        normalizedRisk,
                        Boolean.TRUE.equals(availableOnly),
                        maxLockInMonths
                );

        return new InvestmentToolResult(
                "OK",
                opportunities,
                opportunities.isEmpty()
                        ? "No investments match the supplied filters."
                        : "Investment opportunities retrieved."
        );
    }

    @Tool(
        name = "getInvestmentDetails",
        description = """
            Retrieve authoritative information about a
            specific fictional investment opportunity
            using its investment ID.

            Use this tool for questions about a particular
            investment's price, availability, expected returns,
            risk, lock-in duration or exit conditions.

            If the investment ID is unknown, use
            listInvestments to discover the correct ID.

            Never invent investment information.
            """
    )
    public InvestmentToolResult getInvestmentDetails(

            @ToolParam(
                description = "Investment ID, for example OPP-101"
            )
            String opportunityId) {

        if (opportunityId == null
                || opportunityId.isBlank()) {

            return new InvestmentToolResult(
                    "INVALID_INPUT",
                    List.of(),
                    "Investment ID is required."
            );
        }

        String normalizedId = opportunityId.trim()
                .toUpperCase(Locale.ROOT);

        return investmentService
                .getInvestmentById(normalizedId)
                .map(opportunity ->
                        new InvestmentToolResult(
                                "OK",
                                List.of(opportunity),
                                "Investment opportunity retrieved."
                        ))
                .orElseGet(() ->
                        new InvestmentToolResult(
                                "NOT_FOUND",
                                List.of(),
                                "Investment opportunity not found."
                        ));
    }

    public record InvestmentToolResult(
            String status,
            List<InvestmentOpportunityDto> opportunities,
            String message
    ) {
    }
}
