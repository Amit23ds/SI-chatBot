
package com.smartinvest.chatBot.investor.service;

import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences.RiskTolerance;
import com.smartinvest.chatBot.investor.dto.SuitabilityResult;
import com.smartinvest.chatBot.investor.dto.SuitabilityResult.InvestmentAssessment;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class InvestorSuitabilityService {

    private static final String DISCLAIMER =
            "Results reflect only the preferences provided. "
            + "They are not personalized financial advice. "
            + "Matching investments are not necessarily safe. "
            + "Returns are not guaranteed and capital may be lost. "
            + "Lock-in expiry does not guarantee liquidity. "
            + "Currency and return period are unspecified.";

    private final InvestmentOpportunityService investmentService;

    public InvestorSuitabilityService(
            InvestmentOpportunityService investmentService) {

        this.investmentService = investmentService;
    }

    public SuitabilityResult assessInvestments(
            InvestorPreferences preferences) {

        validatePreferences(preferences);

        List<InvestmentAssessment> assessments =
                investmentService
                        .getInvestments(null, false, null)
                        .stream()
                        .map(opportunity ->
                                assessOpportunity(
                                        opportunity, preferences))
                        .toList();

        return new SuitabilityResult(
                preferences,
                assessments,
                DISCLAIMER
        );
    }

    private InvestmentAssessment assessOpportunity(
            InvestmentOpportunityDto opportunity,
            InvestorPreferences preferences) {

        List<String> reasons = new ArrayList<>();

        if (opportunity.unitsLeft() <= 0) {
            reasons.add("No investment units available");
        }

        if (preferences.budget() != null
                && preferences.budget()
                        .compareTo(opportunity.unitPrice()) < 0) {

            reasons.add(
                    "Budget is insufficient for one unit");
        }

        if (preferences.maxRisk() != null) {

            RiskTolerance opportunityRisk =
                    RiskTolerance.valueOf(
                            opportunity.risk()
                                    .toUpperCase(Locale.ROOT));

            if (opportunityRisk.compareTo(
                    preferences.maxRisk()) > 0) {

                reasons.add(
                        "Risk exceeds investor tolerance");
            }
        }

        if (preferences.maxLockInMonths() != null
                && opportunity.lockInMonths()
                        > preferences.maxLockInMonths()) {

            reasons.add(
                    "Lock-in exceeds preferred duration");
        }

        return new InvestmentAssessment(
                opportunity,
                reasons.isEmpty(),
                List.copyOf(reasons)
        );
    }

    private void validatePreferences(
            InvestorPreferences preferences) {

        if (preferences == null) {
            throw new IllegalArgumentException(
                    "Investor preferences are required");
        }

        if (preferences.budget() == null
                && preferences.maxRisk() == null
                && preferences.maxLockInMonths() == null) {

            throw new IllegalArgumentException(
                    "At least one preference is required");
        }

        if (preferences.budget() != null
                && preferences.budget().signum() <= 0) {

            throw new IllegalArgumentException(
                    "Budget must be greater than zero");
        }

        if (preferences.maxLockInMonths() != null
                && preferences.maxLockInMonths() < 0) {

            throw new IllegalArgumentException(
                    "Maximum lock-in cannot be negative");
        }
    }
}
