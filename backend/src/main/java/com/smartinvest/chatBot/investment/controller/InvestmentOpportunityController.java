
package com.smartinvest.chatBot.investment.controller;

import com.smartinvest.chatBot.common.exception.InvestmentNotFoundException;
import com.smartinvest.chatBot.investment.dto.InvestmentOpportunityDto;
import com.smartinvest.chatBot.investment.service.InvestmentOpportunityService;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/investments")
public class InvestmentOpportunityController {

    private final InvestmentOpportunityService service;

    public InvestmentOpportunityController(
            InvestmentOpportunityService service) {
        this.service = service;
    }

    @GetMapping
    public List<InvestmentOpportunityDto> getInvestments(

            @RequestParam(required = false)
            @Pattern(
                regexp = "(?i)(Low|Medium|High)",
                message = "Risk must be Low, Medium or High"
            )
            String risk,

            @RequestParam(defaultValue = "false")
            boolean availableOnly,

            @RequestParam(required = false)
            @Min(value = 0,
                 message = "Lock-in months cannot be negative")
            Integer maxLockInMonths) {

        return service.getInvestments(
                risk,
                availableOnly,
                maxLockInMonths
        );
    }

    @GetMapping("/{id}")
    public InvestmentOpportunityDto getInvestmentById(
            @PathVariable String id) {

        return service.getInvestmentById(id)
                .orElseThrow(
                    () -> new InvestmentNotFoundException(id)
                );
    }
}
