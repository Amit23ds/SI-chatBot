
package com.smartinvest.chatBot.investment.service;

import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.entity.InvestmentOpportunity;
import com.smartinvest.chatBot.investment.repository.InvestmentOpportunityRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class InvestmentOpportunityService {

    private final InvestmentOpportunityRepository repository;

    public InvestmentOpportunityService(
            InvestmentOpportunityRepository repository) {
        this.repository = repository;
    }

    public List<InvestmentOpportunityDto> getInvestments(
            String risk,
            boolean availableOnly,
            Integer maxLockInMonths) {

        return repository.findAll()
                .stream()
                .filter(opportunity ->
                        risk == null ||
                        opportunity.getRisk().equalsIgnoreCase(risk))
                .filter(opportunity ->
                        !availableOnly ||
                        opportunity.getUnitsLeft() > 0)
                .filter(opportunity ->
                        maxLockInMonths == null ||
                        opportunity.getLockInMonths() <= maxLockInMonths)
                .sorted(Comparator.comparing(
                        InvestmentOpportunity::getId))
                .map(InvestmentOpportunityDto::from)
                .toList();
    }

    public Optional<InvestmentOpportunityDto> getInvestmentById(
            String id) {

        return repository.findById(id)
                .map(InvestmentOpportunityDto::from);
    }
}
