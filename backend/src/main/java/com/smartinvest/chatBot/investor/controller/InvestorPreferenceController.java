
package com.smartinvest.chatBot.investor.controller;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.service.InvestorPreferenceService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(
        "/api/v1/conversations/{conversationId}/preferences")
public class InvestorPreferenceController {

    private final InvestorPreferenceService preferenceService;

    public InvestorPreferenceController(
            InvestorPreferenceService preferenceService) {

        this.preferenceService = preferenceService;
    }

    @GetMapping
    public InvestorPreferences getPreferences(
            @PathVariable UUID conversationId) {

        return preferenceService.getPreferences(
                conversationId);
    }

    @PutMapping
    public InvestorPreferences replacePreferences(
            @PathVariable UUID conversationId,
            @Valid @RequestBody InvestorPreferences preferences) {

        return preferenceService.replacePreferences(
                conversationId,
                preferences);
    }
}
