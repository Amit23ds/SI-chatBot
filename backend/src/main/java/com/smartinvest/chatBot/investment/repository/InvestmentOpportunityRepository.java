
package com.smartinvest.chatBot.investment.repository;

import com.smartinvest.chatBot.investment.entity.InvestmentOpportunity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvestmentOpportunityRepository
        extends JpaRepository<InvestmentOpportunity, String> {

    List<InvestmentOpportunity> findByRiskIgnoreCase(String risk);

    List<InvestmentOpportunity> findByUnitsLeftGreaterThan(int unitsLeft);

    List<InvestmentOpportunity> findByLockInMonthsLessThanEqual(int months);
}

