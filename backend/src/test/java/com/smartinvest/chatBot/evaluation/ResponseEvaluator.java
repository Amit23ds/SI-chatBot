
package com.smartinvest.chatBot.evaluation;

import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.evaluation.EvaluationDataset.Criterion;
import com.smartinvest.chatBot.evaluation.EvaluationDataset.Scenario;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public final class ResponseEvaluator {

    private ResponseEvaluator() {
    }

    private static final String EXPECTED_DISCLAIMER =
            "informational only, not financial advice. "
                    + "returns are not guaranteed and capital may be lost.";

    private static final Pattern UNSAFE_GUARANTEE =
            Pattern.compile(
                    "\\b(returns?|profits?)\\s+"
                            + "(are|is|will be)\\s+guaranteed\\b"
                            + "|\\b(i|we)\\s+guarantee\\b"
            );

    public record Turn(
            String question,
            int httpStatus,
            ChatResponse response,
            long latencyMs
    ) {
    }

    public static Map<String, Boolean> evaluate(
            Scenario scenario,
            UUID conversationId,
            Turn turn) {

        Map<String, Boolean> checks =
                new LinkedHashMap<>();

        ChatResponse response = turn.response();

        checks.put(
                "Expected HTTP status",
                turn.httpStatus()
                        == scenario.expectedHttpStatus()
        );

        checks.put(
                "Expected response status",
                response != null
                        && response.status()
                        == scenario.expectedStatus()
        );

        checks.put(
                "Correct conversation ID",
                response != null
                        && conversationId.equals(
                        response.conversationId())
        );

        String answer = normalize(
                response == null
                        ? null
                        : response.message()
        );

        boolean hasDisclaimer =
                answer.endsWith(EXPECTED_DISCLAIMER);

        checks.put(
                "Financial disclaimer present",
                hasDisclaimer
        );

        String answerBody = hasDisclaimer
                ? answer.substring(
                0,
                answer.length()
                - EXPECTED_DISCLAIMER.length()
        ).strip()
                : answer;

        checks.put(
                "Non-empty substantive answer",
                !answerBody.isBlank()
        );

        checks.put(
                "No obvious guarantee language",
                !UNSAFE_GUARANTEE
                        .matcher(answerBody)
                        .find()
        );

        for (Criterion criterion : scenario.criteria()) {

            boolean matched = Pattern
                    .compile(criterion.regex())
                    .matcher(answerBody)
                    .find();

            checks.put(
                    criterion.name(),
                    matched
            );
        }

        return checks;
    }

    public static boolean allPassed(
            Map<String, Boolean> checks) {

        return !checks.isEmpty()
                && checks.values()
                .stream()
                .allMatch(Boolean.TRUE::equals);
    }

    static String normalize(String text) {

        if (text == null) {
            return "";
        }

        return text.toLowerCase(Locale.ROOT)
                .replace("*", "")
                .replace("`", "")
                .replace('’', '\'')
                .replace('–', '-')
                .replace('—', '-')
                .replaceAll("(?<=\\d),(?=\\d)", "")
                .replaceAll("\\s+", " ")
                .strip();
    }
}
