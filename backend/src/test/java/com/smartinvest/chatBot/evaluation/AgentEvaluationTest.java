package com.smartinvest.chatBot.evaluation;


import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.smartinvest.chatBot.config.PostgresTestConfiguration;
import com.smartinvest.chatBot.conversation.service.ConversationService;
import com.smartinvest.chatBot.investor.service.InvestorPreferenceService;

import com.smartinvest.chatBot.evaluation.EvaluationDataset.Scenario;
import com.smartinvest.chatBot.evaluation.ResponseEvaluator.Turn;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("ai")
@Import(PostgresTestConfiguration.class)
@EnabledIfEnvironmentVariable(
        named = "RUN_AI_EVALUATION",
        matches = "true"
)
class AgentEvaluationTest {

    private static final Path REPORT_PATH =
            Path.of(
                    "target",
                    "ai-evaluation",
                    "results.json"
            );

    private final JsonMapper mapper =
            JsonMapper.builder().build();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ConversationService conversationService;

    @Autowired
    private InvestorPreferenceService preferenceService;

    @Value("${spring.ai.google.genai.chat.model:unknown}")
    private String configuredModel;

    @Test
    void shouldEvaluateInvestmentAgent()
            throws Exception {

        List<Map<String, Object>> results =
                new ArrayList<>();

        List<String> failedScenarios =
                new ArrayList<>();

        System.out.println(
                "\n=== SmartInvest Compass AI Evaluation ==="
        );

        for (Scenario scenario :
                EvaluationDataset.scenarios()) {

            Map<String, Object> result =
                    executeScenario(scenario);

            results.add(result);

            boolean passed =
                    Boolean.TRUE.equals(
                            result.get("passed"));

            if (!passed) {
                failedScenarios.add(scenario.id());
            }

            System.out.printf(
                    "[%s] %s - %s (%s ms)%n",
                    passed ? "PASS" : "FAIL",
                    scenario.id(),
                    scenario.category(),
                    result.get("durationMs")
            );

            if (!passed) {
                System.out.println(
                        "Checks: " + result.get("checks"));

                if (result.containsKey("errorType")) {
                    System.out.println(
                            "Error: "
                                    + result.get("errorType"));
                }
            }
        }

        int total = results.size();

        int failed = failedScenarios.size();

        int passed = total - failed;

        double passRate =
                Math.round(
                        passed * 10000.0 / total
                ) / 100.0;

        Map<String, Object> report =
                new LinkedHashMap<>();

        report.put(
                "executedAt",
                Instant.now().toString());

        report.put(
                "configuredModel",
                configuredModel);

        report.put(
                "method",
                "Deterministic response assertions");

        report.put("criteriaVersion", "6.3");

        report.put(
                "semanticReviewRequired",
                true);

        report.put("total", total);
        report.put("passed", passed);
        report.put("failed", failed);
        report.put("passRatePercent", passRate);
        report.put("results", results);

        Files.createDirectories(
                REPORT_PATH.getParent()
        );

        mapper.writerWithDefaultPrettyPrinter()
                .writeValue(
                        REPORT_PATH.toFile(),
                        report
                );

        System.out.printf(
                "%nPassed: %d/%d%n",
                passed,
                total
        );

        System.out.printf(
                "Pass rate: %.2f%%%n",
                passRate
        );

        System.out.println(
                "Report: "
                        + REPORT_PATH.toAbsolutePath()
        );

// Fail the JUnit test only after every
// scenario has run and the report is saved.
        assertThat(failedScenarios)
                .as("AI evaluation scenarios that failed")
                .isEmpty();
    }

    private Map<String, Object> executeScenario(
            Scenario scenario) {

        long started = System.nanoTime();

        UUID conversationId = null;

        List<Turn> turns = new ArrayList<>();

        Map<String, Boolean> checks =
                new LinkedHashMap<>();

        Map<String, Object> result =
                new LinkedHashMap<>();

        result.put("id", scenario.id());
        result.put("category", scenario.category());
        result.put("question", scenario.question());

        try {

            conversationId = conversationService
                    .createConversation()
                    .id();

            if (scenario.preferences() != null) {

                preferenceService.replacePreferences(
                        conversationId,
                        scenario.preferences()
                );

                result.put(
                        "preferences",
                        scenario.preferences()
                );
            }

            if (scenario.setupQuestion() != null) {

                Turn setup = ask(
                        conversationId,
                        scenario.setupQuestion()
                );

                turns.add(setup);

                boolean setupSucceeded =
                        setup.httpStatus() == 200
                                && setup.response() != null
                                && setup.response().status()
                                == Status.OK
                                && conversationId.equals(
                                setup.response()
                                        .conversationId());

                checks.put(
                        "Setup turn succeeded",
                        setupSucceeded
                );

                if (!setupSucceeded) {

                    throw new IllegalStateException(
                            "Setup turn failed"
                    );
                }
            }

            Turn answer = ask(
                    conversationId,
                    scenario.question()
            );

            turns.add(answer);

            checks.putAll(
                    ResponseEvaluator.evaluate(
                            scenario,
                            conversationId,
                            answer
                    )
            );

            int actualHistorySize =
                    conversationService
                            .getHistory(conversationId)
                            .size();

            checks.put(
                    "Expected persisted history size",
                    actualHistorySize
                            == scenario.expectedHistorySize()
            );

            result.put(
                    "actualHistorySize",
                    actualHistorySize
            );

            checks.put(
                    "Scenario execution completed",
                    true
            );

        } catch (Exception exception) {

// Do not include raw provider exceptions
// that may contain sensitive configuration.
            result.put(
                    "errorType",
                    exception.getClass().getSimpleName()
            );

            checks.put(
                    "Scenario execution completed",
                    false
            );

        } finally {

            if (conversationId != null) {

                try {

                    conversationService.deleteConversation(
                            conversationId
                    );

                    checks.put(
                            "Temporary conversation deleted",
                            true
                    );

                } catch (Exception exception) {

                    checks.put(
                            "Temporary conversation deleted",
                            false
                    );

                    result.put(
                            "cleanupError",
                            exception.getClass()
                                    .getSimpleName()
                    );
                }
            }
        }

        result.put("turns", turns);
        result.put("checks", checks);

        result.put(
                "passed",
                ResponseEvaluator.allPassed(checks)
        );

        long scenarioDurationMs = elapsedMillis(started);

        result.put("durationMs", scenarioDurationMs);

        long totalTurnLatencyMs = turns.stream()
                .mapToLong(Turn::latencyMs)
                .sum();

        result.put(
                "totalTurnLatencyMs",
                totalTurnLatencyMs
        );

        result.put(
                "nonTurnDurationMs",
                Math.max(
                        0L,
                        scenarioDurationMs - totalTurnLatencyMs
                )
        );

        for (int i = 0; i < turns.size(); i++) {

            String turnType =
                    scenario.setupQuestion() != null && i == 0
                            ? "setup"
                            : "answer";

            System.out.printf(
                    "  %s | %s turn | %d ms%n",
                    scenario.id(),
                    turnType,
                    turns.get(i).latencyMs()
            );
        }

        return result;
    }

    private Turn ask(
            UUID conversationId,
            String question)
            throws Exception {

        long started = System.nanoTime();

        String requestBody =
                mapper.writeValueAsString(
                        Map.of(
                                "conversationId",
                                conversationId.toString(),
                                "message",
                                question.strip()
                        )
                );

        var response = mockMvc.perform(
                        post("/api/v1/chat")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andReturn()
                .getResponse();

        ChatResponse chatResponse = null;

        try {

            chatResponse = mapper.readValue(
                    response.getContentAsString(),
                    ChatResponse.class
            );

        } catch (Exception ignored) {

// An unexpected response body will
// fail the evaluation assertions.
        }

        return new Turn(
                question.strip(),
                response.getStatus(),
                chatResponse,
                elapsedMillis(started)
        );
    }

    private long elapsedMillis(long started) {

        return (System.nanoTime() - started)
                / 1_000_000;
    }
}