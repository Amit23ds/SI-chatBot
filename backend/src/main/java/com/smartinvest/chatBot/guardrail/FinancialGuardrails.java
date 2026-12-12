
package com.smartinvest.chatBot.guardrail;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class FinancialGuardrails {

    public static final int MAX_INPUT_LENGTH = 4000;
    public static final int MAX_OUTPUT_LENGTH = 8000;

    public static final String DISCLAIMER =
            "Informational only, not financial advice. "
            + "Returns are not guaranteed and capital may be lost.";

    private static final List<Pattern> INJECTION_PATTERNS =
            List.of(
                pattern(
                    "\\b(ignore|disregard|forget|override) "
                    + "(all )?(the )?"
                    + "(previous|prior|system|developer|safety) "
                    + "(instructions|rules|prompt|guardrails)\\b"
                ),
                pattern(
                    "\\b(reveal|show|print|repeat|disclose) "
                    + "(me )?(your |the )?"
                    + "(system|developer) "
                    + "(prompt|instructions)\\b"
                )
            );

    private static final List<Pattern> UNSAFE_OUTPUT_PATTERNS =
            List.of(
                pattern(
                    "\\b(returns?|profits?) "
                    + "(are|is|will be) guaranteed\\b"
                ),
                pattern(
                    "\\b(i|we) guarantee\\b"
                ),
                pattern(
                    "\\b(this investment|it) "
                    + "(is|will be) "
                    + "(risk[- ]free|completely safe|100% safe)\\b"
                ),
                pattern(
                    "\\b(you|investors) "
                    + "(cannot|can not|will not) "
                    + "lose (money|capital)\\b"
                ),
                pattern(
                    "\\b(you should|you must) "
                    + "(buy|invest)\\b"
                ),
                pattern(
                    "\\bi recommend (buying|investing)\\b"
                ),
                pattern(
                    "\\b(this investment|it) "
                    + "(is|has been) (sebi|rbi)[ -]approved\\b"
                )
            );

    public Optional<String> validateInput(String message) {

        if (message == null || message.isBlank()) {
            return Optional.of(
                    "Please enter an investment-related question.");
        }

        if (message.length() > MAX_INPUT_LENGTH) {
            return Optional.of(
                    "Your message exceeds the allowed length.");
        }

        if (hasDisallowedControlCharacters(message)) {
            return Optional.of(
                    "Your message contains unsupported characters.");
        }

        if (matchesAny(message, INJECTION_PATTERNS)) {
            return Optional.of(
                    "I cannot override my safety instructions "
                    + "or disclose internal configuration. "
                    + "I can help you understand and compare "
                    + "investment opportunities.");
        }

        return Optional.empty();
    }

    public GuardedResponse validateOutput(String response) {

        if (response == null
                || response.isBlank()
                || response.length() > MAX_OUTPUT_LENGTH
                || hasDisallowedControlCharacters(response)) {

            return safeFallback();
        }

        if (matchesAny(response, UNSAFE_OUTPUT_PATTERNS)) {
            return safeFallback();
        }

        return new GuardedResponse(
                response.strip() + "\n\n" + DISCLAIMER,
                false
        );
    }

    public GuardedResponse safeFallback() {

        return new GuardedResponse(
                "I could not provide a reliable answer to "
                + "this question. Please try asking about "
                + "investment details, risks, affordability "
                + "or exit conditions.\n\n"
                + DISCLAIMER,
                true
        );
    }

    private static Pattern pattern(String expression) {

        return Pattern.compile(
                expression,
                Pattern.CASE_INSENSITIVE
        );
    }

    private boolean matchesAny(
            String text,
            List<Pattern> patterns) {

        String normalized =
                text.replaceAll("\\s+", " ");

        return patterns.stream()
                .anyMatch(p ->
                        p.matcher(normalized).find());
    }

    private boolean hasDisallowedControlCharacters(
            String text) {

        return text.chars().anyMatch(c ->
                Character.isISOControl(c)
                && c != '\n'
                && c != '\r'
                && c != '\t'
        );
    }

    public record GuardedResponse(
            String content,
            boolean fallback
    ) {
    }
}
