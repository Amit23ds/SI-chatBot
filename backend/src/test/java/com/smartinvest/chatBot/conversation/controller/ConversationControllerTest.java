
package com.smartinvest.chatBot.conversation.controller;

import com.jayway.jsonpath.JsonPath;

import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;

import com.smartinvest.chatBot.config.PostgresTestConfiguration;

import com.smartinvest.chatBot.conversation.repository.ConversationMessageRepository;
import com.smartinvest.chatBot.conversation.service.ConversationService;

import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences.RiskTolerance;
import com.smartinvest.chatBot.investor.repository.InvestorPreferenceRepository;
import com.smartinvest.chatBot.investor.service.InvestorPreferenceService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@Transactional
class ConversationControllerTest {

    private static final String BASE_URL =
            "/api/v1/conversations";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ConversationService conversationService;

    @Autowired
    private InvestorPreferenceService preferenceService;

    @Autowired
    private ConversationMessageRepository messageRepository;

    @Autowired
    private InvestorPreferenceRepository preferenceRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldCreateConversation() throws Exception {

        var result = mockMvc.perform(post(BASE_URL))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.title")
                        .value("New Conversation"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists())
                .andReturn();

        String response = result.getResponse()
                .getContentAsString();

        String id = JsonPath.read(response, "$.id");

        assertThat(result.getResponse()
                .getHeader("Location"))
                .isEqualTo(BASE_URL + "/" + id);

        flushAndClear();

        assertThat(conversationService
                .getConversation(UUID.fromString(id))
                .title())
                .isEqualTo("New Conversation");
    }

    @Test
    void shouldListConversations() throws Exception {

        UUID first = createConversation();

        UUID second = createConversation();

        flushAndClear();

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id",
                        hasItems(
                                first.toString(),
                                second.toString()
                        )));
    }

    @Test
    void shouldRetrieveConversationDetails()
            throws Exception {

        UUID id = createConversation();

        conversationService.saveTurn(
                id,
                "Tell me about OPP-101",
                new ChatResponse(
                        "Investment information",
                        Status.OK)
        );

        flushAndClear();

        mockMvc.perform(get(endpoint(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(id.toString()))
                .andExpect(jsonPath("$.title")
                        .value("Tell me about OPP-101"));
    }

    @Test
    void shouldRetrieveEmptyHistoryForNewConversation()
            throws Exception {

        UUID id = createConversation();

        mockMvc.perform(get(endpoint(id) + "/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldRetrieveOrderedAndIsolatedHistory()
            throws Exception {

        UUID first = createConversation();

        UUID second = createConversation();

        conversationService.saveTurn(
                first,
                "Tell me about OPP-101",
                new ChatResponse(
                        "OPP-101 has a 24-month lock-in.",
                        Status.OK)
        );

        conversationService.saveTurn(
                second,
                "Tell me about OPP-103",
                new ChatResponse(
                        "OPP-103 has high stated risk.",
                        Status.OK)
        );

        flushAndClear();

        mockMvc.perform(
                get(endpoint(first) + "/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].role")
                        .value("USER"))
                .andExpect(jsonPath("$[0].content")
                        .value("Tell me about OPP-101"))
                .andExpect(jsonPath("$[1].role")
                        .value("ASSISTANT"))
                .andExpect(jsonPath("$[1].status")
                        .value("OK"))
                .andExpect(jsonPath("$[1].content")
                        .value(
                            "OPP-101 has a 24-month lock-in."));
    }

    @Test
    void shouldDeleteConversationMessagesAndPreferences()
            throws Exception {

        UUID id = createConversation();

        conversationService.saveTurn(
                id,
                "Test investment question",
                new ChatResponse(
                        "Test investment answer",
                        Status.OK)
        );

        preferenceService.replacePreferences(
                id,
                new InvestorPreferences(
                        new BigDecimal("100000"),
                        RiskTolerance.LOW,
                        24
                )
        );

        flushAndClear();

        mockMvc.perform(delete(endpoint(id)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        flushAndClear();

        assertThat(messageRepository
                .countByConversationId(id))
                .isZero();

        assertThat(preferenceRepository
                .existsById(id))
                .isFalse();

        mockMvc.perform(get(endpoint(id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CONVERSATION_NOT_FOUND"));
    }

    @Test
    void shouldRejectUnknownAndInvalidConversationIds()
            throws Exception {

        UUID unknownId = UUID.randomUUID();

        mockMvc.perform(get(endpoint(unknownId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CONVERSATION_NOT_FOUND"));

        mockMvc.perform(
                get(endpoint(unknownId) + "/messages"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete(endpoint(unknownId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(BASE_URL + "/invalid-uuid"))
                .andExpect(status().isBadRequest());
    }

    private UUID createConversation() {

        return conversationService
                .createConversation()
                .id();
    }

    private String endpoint(UUID id) {

        return BASE_URL + "/" + id;
    }

    private void flushAndClear() {

        entityManager.flush();
        entityManager.clear();
    }
}
