
package com.smartinvest.chatBot.investor.repository;

import com.smartinvest.chatBot.investor.entity.InvestorPreference;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InvestorPreferenceRepository
        extends JpaRepository<InvestorPreference, UUID> {
}
