
package com.smartinvest.chatBot.investor.entity;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences.RiskTolerance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "investor_preferences")
public class InvestorPreference {

    @Id
    @Column(name = "conversation_id")
    private UUID conversationId;

    @Column(precision = 19, scale = 2)
    private BigDecimal budget;

    @Enumerated(EnumType.STRING)
    @Column(name = "max_risk", length = 20)
    private RiskTolerance maxRisk;

    @Column(name = "max_lock_in_months")
    private Integer maxLockInMonths;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InvestorPreference() {
    }

    public InvestorPreference(
            UUID conversationId,
            InvestorPreferences preferences) {

        this.conversationId = conversationId;
        update(preferences);
    }

    public void update(InvestorPreferences preferences) {

        this.budget = preferences.budget();
        this.maxRisk = preferences.maxRisk();
        this.maxLockInMonths = preferences.maxLockInMonths();
        this.updatedAt = Instant.now();
    }

    public InvestorPreferences toPreferences() {

        return new InvestorPreferences(
                budget,
                maxRisk,
                maxLockInMonths
        );
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public RiskTolerance getMaxRisk() {
        return maxRisk;
    }

    public Integer getMaxLockInMonths() {
        return maxLockInMonths;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
