
package com.smartinvest.chatBot.investor.controller;

import com.smartinvest.chatBot.config.PostgresTestConfiguration;

import com.smartinvest.chatBot.conversation.service.ConversationService;

import com.smartinvest.chatBot.investor.service.InvestorPreferenceService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@Transactional
class InvestorPreferenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ConversationService conversationService;

    @Autowired
    private InvestorPreferenceService preferenceService;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldReturnEmptyPreferencesForNewConversation()
            throws Exception {

        UUID id = createConversation();

        mockMvc.perform(get(endpoint(id)))
                .andExpect(status().isOk());

        var preferences =
                preferenceService.getPreferences(id);

        assertThat(preferences.budget())
                .isNull();

        assertThat(preferences.maxRisk())
                .isNull();

        assertThat(preferences.maxLockInMonths())
                .isNull();
    }

    @Test
    void shouldSaveAndRetrievePreferences()
            throws Exception {

        UUID id = createConversation();

        UUID anotherId = createConversation();

        mockMvc.perform(
                        put(endpoint(id))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                              "budget": 100000,
                              "maxRisk": "LOW",
                              "maxLockInMonths": 24
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxRisk")
                        .value("LOW"));

        flushAndClear();

        mockMvc.perform(get(endpoint(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.budget")
                        .value(100000))
                .andExpect(jsonPath("$.maxRisk")
                        .value("LOW"))
                .andExpect(jsonPath("$.maxLockInMonths")
                        .value(24));

        assertThat(preferenceService
                .getPreferences(anotherId).budget())
                .isNull();

        assertThat(preferenceService
                .getPreferences(anotherId).maxRisk())
                .isNull();

        assertThat(preferenceService
                .getPreferences(anotherId).maxLockInMonths())
                .isNull();
    }

    @Test
    void shouldReplaceExistingPreferences()
            throws Exception {

        UUID id = createConversation();

        saveInitialPreferences(id);

        mockMvc.perform(
                        put(endpoint(id))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                              "budget": 150000,
                              "maxRisk": "MEDIUM"
                            }
                            """))
                .andExpect(status().isOk());

        flushAndClear();

        var preferences =
                preferenceService.getPreferences(id);

        assertThat(preferences.budget())
                .isEqualByComparingTo("150000");

        assertThat(preferences.maxRisk().name())
                .isEqualTo("MEDIUM");

        assertThat(preferences.maxLockInMonths())
                .isNull();
    }

    @Test
    void shouldClearSavedPreferences()
            throws Exception {

        UUID id = createConversation();

        saveInitialPreferences(id);

        mockMvc.perform(
                        put(endpoint(id))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isOk());

        flushAndClear();

        var preferences =
                preferenceService.getPreferences(id);

        assertThat(preferences.budget())
                .isNull();

        assertThat(preferences.maxRisk())
                .isNull();

        assertThat(preferences.maxLockInMonths())
                .isNull();
    }

    @Test
    void shouldRejectInvalidPreferences()
            throws Exception {

        UUID id = createConversation();

        String[] invalidRequests = {

                "{\"budget\":-1000}",

                "{\"budget\":100.123}",

                "{\"budget\":100000000000000000}",

                "{\"maxRisk\":\"EXTREME\"}",

                "{\"maxLockInMonths\":-12}"
        };

        for (String request : invalidRequests) {

            mockMvc.perform(
                            put(endpoint(id))
                                    .contentType(
                                            MediaType.APPLICATION_JSON)
                                    .content(request))
                    .andExpect(status().isBadRequest());
        }

        var preferences =
                preferenceService.getPreferences(id);

        assertThat(preferences.budget())
                .isNull();

        assertThat(preferences.maxRisk())
                .isNull();

        assertThat(preferences.maxLockInMonths())
                .isNull();
    }

    @Test
    void shouldRejectUnknownConversation()
            throws Exception {

        UUID unknownId = UUID.randomUUID();

        mockMvc.perform(get(endpoint(unknownId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CONVERSATION_NOT_FOUND"));

        mockMvc.perform(
                        put(endpoint(unknownId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                              "budget": 100000,
                              "maxRisk": "LOW"
                            }
                            """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CONVERSATION_NOT_FOUND"));
    }

    private UUID createConversation() {

        return conversationService
                .createConversation()
                .id();
    }

    private String endpoint(UUID id) {

        return "/api/v1/conversations/"
                + id
                + "/preferences";
    }

    private void saveInitialPreferences(UUID id)
            throws Exception {

        mockMvc.perform(
                        put(endpoint(id))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                              "budget": 100000,
                              "maxRisk": "LOW",
                              "maxLockInMonths": 24
                            }
                            """))
                .andExpect(status().isOk());

        flushAndClear();
    }

    private void flushAndClear() {

        entityManager.flush();
        entityManager.clear();
    }
}
