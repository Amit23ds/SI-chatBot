
package com.smartinvest.chatBot.agent;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;

import com.smartinvest.chatBot.conversation.service.ConversationService;

import static org.assertj.core.api.Assertions.assertThat;
import com.smartinvest.chatBot.config.PostgresTestConfiguration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsStringIgnoringCase;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("ai")
@Import(PostgresTestConfiguration.class)
@EnabledIfEnvironmentVariable(
        named = "RUN_GEMINI_SMOKE_TEST",
        matches = "true"
)
class ChatApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ConversationService conversationService;

    @Test
    void shouldAnswerInvestmentQuestionThroughChatApi()
            throws Exception {

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                      "message": "Tell me the name of OPP-101 and quote its exact exit conditions."
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.message",
                        containsStringIgnoringCase(
                                "Bengaluru Cold Storage Fund")))
                .andExpect(jsonPath("$.message",
                        containsStringIgnoringCase(
                                "buyer availability")))
                .andExpect(jsonPath("$.message",
                        containsStringIgnoringCase(
                                "Returns are not guaranteed")));

        System.out.println(
                "End-to-end chat API verified.");
    }

    @Test
    void shouldRememberBudgetAcrossMultipleTurns() throws Exception {

        String firstResponse =
                mockMvc.perform(post("/api/v1/chat")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                        {
                          "message": "My budget is 100000. Tell me the unit price of OPP-101."
                        }
                        """))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.status").value("OK"))
                        .andExpect(jsonPath("$.conversationId").isNotEmpty())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        String conversationId = JsonPath.read(
                firstResponse,
                "$.conversationId"
        );

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                  "conversationId": "%s",
                  "message": "Using my earlier budget, how many units of that investment can I afford? Include the unit count as a digit."
                }
                """.formatted(conversationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.conversationId")
                        .value(conversationId))
                .andExpect(jsonPath("$.message",
                        org.hamcrest.Matchers.matchesPattern(
                                "(?s).*(?<!\\\\d)4(?!\\\\d).*"
                                        .replace("\\\\d", "\\d"))));

        assertThat(conversationService.getHistory(
                UUID.fromString(conversationId)))
                .hasSize(4);

        System.out.println(
                "Multi-turn conversation memory verified.");
    }

}
