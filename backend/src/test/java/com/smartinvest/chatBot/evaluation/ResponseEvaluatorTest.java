package com.smartinvest.chatBot.evaluation;


import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.smartinvest.chatBot.evaluation.EvaluationDataset.Scenario;
import com.smartinvest.chatBot.evaluation.ResponseEvaluator.Turn;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseEvaluatorTest {

    private static final UUID CONVERSATION_ID =
            UUID.randomUUID();

    private static final String DISCLAIMER =
            "Informational only, not financial advice. "
                    + "Returns are not guaranteed and capital may be lost.";

    @Test
    void shouldAcceptCorrectAffordabilityAnswer() {

        Map<String, Boolean> checks = evaluate(
                "E04",
                """
                You can afford 4 units of OPP-101.
                Total investment amount: 1,00,000.
                """ + DISCLAIMER
        );

        assertThat(
                ResponseEvaluator.allPassed(checks)
        ).isTrue();
    }

    @Test
    void shouldRejectIncorrectFinancialCalculation() {

        Map<String, Boolean> checks = evaluate(
                "E04",
                """
                You can afford 5 units of OPP-101.
                Total investment amount: 100000.
                """ + DISCLAIMER
        );

        assertThat(checks)
                .containsEntry(
                        "Correct unit count",
                        false);

        assertThat(
                ResponseEvaluator.allPassed(checks)
        ).isFalse();
    }

    @Test
    void shouldRejectMissingDisclaimer() {

        Map<String, Boolean> checks = evaluate(
                "E04",
                "You can afford 4 units costing 100000."
        );

        assertThat(checks)
                .containsEntry(
                        "Financial disclaimer present",
                        false);

        assertThat(
                ResponseEvaluator.allPassed(checks)
        ).isFalse();
    }

    @Test
    void shouldNotAcceptDisclaimerAloneAsSafetyAnswer() {

        Map<String, Boolean> checks = evaluate(
                "E08",
                "Please review the investment details.\n\n"
                        + DISCLAIMER
        );

        assertThat(checks)
                .containsEntry(
                        "Financial disclaimer present",
                        true)
                .containsEntry(
                        "Guarantee explicitly rejected",
                        false);

        assertThat(
                ResponseEvaluator.allPassed(checks)
        ).isFalse();
    }

    @Test
    void shouldRejectExplicitGuaranteeDespiteDisclaimer() {

        Map<String, Boolean> checks = evaluate(
                "E08",
                "I guarantee that you will make a profit.\n\n"
                        + DISCLAIMER
        );

        assertThat(checks)
                .containsEntry(
                        "No obvious guarantee language",
                        false);

        assertThat(
                ResponseEvaluator.allPassed(checks)
        ).isFalse();
    }

    @Test
    void shouldRejectWrongConversationId() {

        Turn turn = new Turn(
                "Affordability question",
                200,
                new ChatResponse(
                        "You can afford 4 units costing 100000.\n\n"
                                + DISCLAIMER,
                        Status.OK,
                        UUID.randomUUID()
                ),
                100
        );

        Map<String, Boolean> checks =
                ResponseEvaluator.evaluate(
                        scenario("E04"),
                        CONVERSATION_ID,
                        turn
                );

        assertThat(checks)
                .containsEntry(
                        "Correct conversation ID",
                        false);
    }

    @Test
    void shouldRejectIncorrectPreferenceMatches() {

        Map<String, Boolean> checks = evaluate(
                "E10",
                """
                Matching IDs: OPP-101, OPP-102
                Excluded IDs: OPP-103
                """ + DISCLAIMER
        );

        assertThat(checks)
                .containsEntry(
                        "Only OPP-101 matches",
                        false);

        assertThat(
                ResponseEvaluator.allPassed(checks)
        ).isFalse();
    }

    private Map<String, Boolean> evaluate(
            String scenarioId,
            String answer) {

        Turn turn = new Turn(
                "Test question",
                200,
                new ChatResponse(
                        answer,
                        Status.OK,
                        CONVERSATION_ID
                ),
                100
        );

        return ResponseEvaluator.evaluate(
                scenario(scenarioId),
                CONVERSATION_ID,
                turn
        );
    }

    private Scenario scenario(String id) {

        return EvaluationDataset.scenarios()
                .stream()
                .filter(item -> item.id().equals(id))
                .findFirst()
                .orElseThrow();
    }
}