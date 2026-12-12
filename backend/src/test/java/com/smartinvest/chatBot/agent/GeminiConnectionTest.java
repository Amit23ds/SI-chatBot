
package com.smartinvest.chatBot.agent;

import com.smartinvest.chatBot.config.PostgresTestConfiguration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("ai")
@Import(PostgresTestConfiguration.class)
@EnabledIfEnvironmentVariable(
        named = "RUN_GEMINI_SMOKE_TEST",
        matches = "true"
)
class GeminiConnectionTest {

    @Autowired
    private ChatClient.Builder chatClientBuilder;

    @Test
    void shouldConnectToGemini() {

        ChatClient chatClient =
                chatClientBuilder.build();

        String response = chatClient.prompt()
                .system("You are a connectivity test assistant.")
                .user("Reply with exactly one word: PONG")
                .call()
                .content();

        assertThat(response).isNotBlank();

        assertThat(response.trim())
                .isEqualToIgnoringCase("PONG");

        System.out.println("Gemini connection successful.");
        System.out.println("Gemini response: " + response);
    }
}
