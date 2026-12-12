
package com.smartinvest.chatBot.investor.service;

import com.smartinvest.chatBot.common.exception.ConversationNotFoundException;

import com.smartinvest.chatBot.conversation.repository.ConversationRepository;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.entity.InvestorPreference;
import com.smartinvest.chatBot.investor.repository.InvestorPreferenceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class InvestorPreferenceService {

    private static final BigDecimal BUDGET_LIMIT =
            new BigDecimal("100000000000000000");

    private final ConversationRepository conversationRepository;
    private final InvestorPreferenceRepository preferenceRepository;

    public InvestorPreferenceService(
            ConversationRepository conversationRepository,
            InvestorPreferenceRepository preferenceRepository) {

        this.conversationRepository = conversationRepository;
        this.preferenceRepository = preferenceRepository;
    }

    public InvestorPreferences getPreferences(
            UUID conversationId) {

        ensureConversationExists(conversationId);

        return preferenceRepository
                .findById(conversationId)
                .map(InvestorPreference::toPreferences)
                .orElseGet(() ->
                        new InvestorPreferences(
                                null, null, null));
    }

    @Transactional
    public InvestorPreferences replacePreferences(
            UUID conversationId,
            InvestorPreferences preferences) {

        validatePreferences(preferences);

        ensureConversationExists(conversationId);

        if (preferences.budget() == null
                && preferences.maxRisk() == null
                && preferences.maxLockInMonths() == null) {

            preferenceRepository.deleteById(conversationId);

            return preferences;
        }

        InvestorPreference entity =
                preferenceRepository.findById(conversationId)
                        .orElseGet(() ->
                                new InvestorPreference(
                                        conversationId,
                                        preferences));

        entity.update(preferences);

        return preferenceRepository
                .save(entity)
                .toPreferences();
    }

    private void ensureConversationExists(UUID conversationId) {

        if (conversationId == null) {
            throw new IllegalArgumentException(
                    "Conversation ID is required");
        }

        if (!conversationRepository.existsById(conversationId)) {

            throw new ConversationNotFoundException(
                    conversationId);
        }
    }

    private void validatePreferences(
            InvestorPreferences preferences) {

        if (preferences == null) {
            throw new IllegalArgumentException(
                    "Preferences are required");
        }

        BigDecimal budget = preferences.budget();

        if (budget != null
                && (budget.signum() <= 0
                || budget.scale() > 2
                || budget.compareTo(BUDGET_LIMIT) >= 0)) {

            throw new IllegalArgumentException(
                    "Invalid budget");
        }

        if (preferences.maxLockInMonths() != null
                && preferences.maxLockInMonths() < 0) {

            throw new IllegalArgumentException(
                    "Maximum lock-in cannot be negative");
        }
    }
}
