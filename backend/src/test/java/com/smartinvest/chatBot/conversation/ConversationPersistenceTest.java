
package com.smartinvest.chatBot.conversation;

import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.smartinvest.chatBot.config.PostgresTestConfiguration;

import com.smartinvest.chatBot.conversation.entity.Conversation;
import com.smartinvest.chatBot.conversation.entity.ConversationMessage;
import com.smartinvest.chatBot.conversation.entity.ConversationMessage.Role;

import com.smartinvest.chatBot.conversation.repository.ConversationRepository;
import com.smartinvest.chatBot.conversation.repository.ConversationMessageRepository;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences.RiskTolerance;
import com.smartinvest.chatBot.investor.entity.InvestorPreference;
import com.smartinvest.chatBot.investor.repository.InvestorPreferenceRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class ConversationPersistenceTest {

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private ConversationMessageRepository messageRepository;

    @Autowired
    private InvestorPreferenceRepository preferenceRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistConversation() {

        Conversation conversation =
                conversationRepository.saveAndFlush(
                        new Conversation("Investment Discussion"));

        entityManager.clear();

        Conversation saved = conversationRepository
                .findById(conversation.getId())
                .orElseThrow();

        assertThat(saved.getId()).isNotNull();

        assertThat(saved.getTitle())
                .isEqualTo("Investment Discussion");

        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void shouldRetrieveMessagesInOrderAndIsolateConversations() {

        Conversation first =
                conversationRepository.saveAndFlush(
                        new Conversation("First Conversation"));

        Conversation second =
                conversationRepository.saveAndFlush(
                        new Conversation("Second Conversation"));

        messageRepository.saveAllAndFlush(List.of(
                ConversationMessage.user(
                        first.getId(),
                        "Tell me about OPP-101"),

                ConversationMessage.assistant(
                        first.getId(),
                        "It has a 24-month lock-in.",
                        Status.OK),

                ConversationMessage.user(
                        second.getId(),
                        "Tell me about OPP-103")
        ));

        entityManager.clear();

        List<ConversationMessage> messages =
                messageRepository
                        .findByConversationIdOrderByIdAsc(
                                first.getId());

        assertThat(messages).hasSize(2);

        assertThat(messages)
                .extracting(ConversationMessage::getRole)
                .containsExactly(Role.USER, Role.ASSISTANT);

        assertThat(messages.getFirst().getStatus())
                .isNull();

        assertThat(messages.getLast().getStatus())
                .isEqualTo(Status.OK);

        assertThat(messages.getFirst().getContent())
                .isEqualTo("Tell me about OPP-101");

        assertThat(messageRepository
                .countByConversationId(second.getId()))
                .isEqualTo(1);
    }

    @Test
    void shouldRetrieveOnlyLatestTwentyMessages() {

        Conversation conversation =
                conversationRepository.saveAndFlush(
                        new Conversation("Long Conversation"));

        for (int i = 1; i <= 25; i++) {

            messageRepository.save(
                    ConversationMessage.user(
                            conversation.getId(),
                            "Message " + i
                    ));
        }

        entityManager.flush();
        entityManager.clear();

        List<ConversationMessage> messages =
                messageRepository
                        .findTop20ByConversationIdOrderByIdDesc(
                                conversation.getId());

        assertThat(messages).hasSize(20);

        assertThat(messages.getFirst().getContent())
                .isEqualTo("Message 25");

        assertThat(messages.getLast().getContent())
                .isEqualTo("Message 6");
    }

    @Test
    void shouldPersistAndUpdateInvestorPreferences() {

        Conversation conversation =
                conversationRepository.saveAndFlush(
                        new Conversation("Investor Preferences"));

        preferenceRepository.saveAndFlush(
                new InvestorPreference(
                        conversation.getId(),
                        new InvestorPreferences(
                                new BigDecimal("100000"),
                                RiskTolerance.LOW,
                                24
                        )
                )
        );

        entityManager.clear();

        InvestorPreference saved =
                preferenceRepository
                        .findById(conversation.getId())
                        .orElseThrow();

        assertThat(saved.getBudget())
                .isEqualByComparingTo("100000");

        assertThat(saved.getMaxRisk())
                .isEqualTo(RiskTolerance.LOW);

        assertThat(saved.getMaxLockInMonths())
                .isEqualTo(24);

        saved.update(
                new InvestorPreferences(
                        new BigDecimal("150000"),
                        RiskTolerance.MEDIUM,
                        36
                )
        );

        preferenceRepository.saveAndFlush(saved);
        entityManager.clear();

        InvestorPreference updated =
                preferenceRepository
                        .findById(conversation.getId())
                        .orElseThrow();

        assertThat(updated.getBudget())
                .isEqualByComparingTo("150000");

        assertThat(updated.getMaxRisk())
                .isEqualTo(RiskTolerance.MEDIUM);

        assertThat(updated.getMaxLockInMonths())
                .isEqualTo(36);

        assertThat(updated.toPreferences().maxRisk())
                .isEqualTo(RiskTolerance.MEDIUM);
    }

    @Test
    void shouldCascadeDeleteConversationData() {

        Conversation conversation =
                conversationRepository.saveAndFlush(
                        new Conversation("Delete Test"));

        messageRepository.saveAndFlush(
                ConversationMessage.user(
                        conversation.getId(),
                        "Test message"));

        preferenceRepository.saveAndFlush(
                new InvestorPreference(
                        conversation.getId(),
                        new InvestorPreferences(
                                new BigDecimal("50000"),
                                RiskTolerance.LOW,
                                24
                        )
                )
        );

        conversationRepository.deleteById(
                conversation.getId());

        conversationRepository.flush();
        entityManager.clear();

        assertThat(conversationRepository
                .existsById(conversation.getId()))
                .isFalse();

        assertThat(messageRepository
                .countByConversationId(conversation.getId()))
                .isZero();

        assertThat(preferenceRepository
                .findById(conversation.getId()))
                .isEmpty();
    }
}
