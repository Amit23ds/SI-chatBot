
package com.smartinvest.chatBot.agent.service;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.messages.AssistantMessage;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.smartinvest.chatBot.conversation.dto.ConversationMessageDto;
import com.smartinvest.chatBot.conversation.entity.ConversationMessage.Role;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences;
import com.smartinvest.chatBot.investor.dto.InvestorPreferences.RiskTolerance;

import org.junit.jupiter.api.Test;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.messages.AssistantMessage;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GeminiChatGatewayTest {
    @Test
    void shouldAcceptNormallyCompletedGeneration() {

        ChatResponse response = mockGeneration(
                "STOP",
                "You can afford 4 units."
        );

        assertThat(
                GeminiChatGateway.extractCompletedResponse(
                        response
                )
        ).isEqualTo("You can afford 4 units.");
    }
    @Test
    void shouldRejectTruncatedGeneration() {

        ChatResponse response = mockGeneration(
                "MAX_TOKENS",
                "Here is"
        );

        assertThatThrownBy(
                () -> GeminiChatGateway
                        .extractCompletedResponse(response)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(
                        "AI generation did not complete normally"
                );
    }
    @Test
    void shouldRejectEmptyGeneration() {

        ChatResponse response = mockGeneration(
                "STOP",
                " "
        );

        assertThatThrownBy(
                () -> GeminiChatGateway
                        .extractCompletedResponse(response)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(
                        "AI generation returned empty content"
                );
    }
    private ChatResponse mockGeneration(
            String finishReason,
            String content) {

        ChatResponse response =
                mock(ChatResponse.class);

        Generation generation =
                mock(Generation.class);

        ChatGenerationMetadata metadata =
                mock(ChatGenerationMetadata.class);

        when(response.getResult())
                .thenReturn(generation);

        when(generation.getMetadata())
                .thenReturn(metadata);

        when(metadata.getFinishReason())
                .thenReturn(finishReason);

        when(generation.getOutput())
                .thenReturn(new AssistantMessage(content));

        return response;
    }
    @Test
    void shouldPreserveChronologicalMessagesAndRoles() {

        List<ConversationMessageDto> history = List.of(
                message(
                        1L,
                        Role.USER,
                        "I have 100000.",
                        null),

                message(
                        2L,
                        Role.ASSISTANT,
                        "What is your risk tolerance?",
                        Status.OK)
        );

        List<Message> messages =
                GeminiChatGateway.buildMessages(
                        history,
                        "Low risk");

        assertThat(messages).hasSize(3);

        assertThat(messages.get(0))
                .isInstanceOf(UserMessage.class);

        assertThat(messages.get(1))
                .isInstanceOf(AssistantMessage.class);

        assertThat(messages.get(2))
                .isInstanceOf(UserMessage.class);

        assertThat(messages)
                .extracting(Message::getText)
                .containsExactly(
                        "I have 100000.",
                        "What is your risk tolerance?",
                        "Low risk"
                );
    }

    @Test
    void shouldExcludeFailedConversationTurns() {

        List<ConversationMessageDto> history = List.of(
                message(1L, Role.USER,
                        "First question", null),

                message(2L, Role.ASSISTANT,
                        "First answer", Status.OK),

                message(3L, Role.USER,
                        "Failed question", null),

                message(4L, Role.ASSISTANT,
                        "Service unavailable", Status.UNAVAILABLE),

                message(5L, Role.USER,
                        "Unsafe question", null),

                message(6L, Role.ASSISTANT,
                        "Safe fallback", Status.FALLBACK)
        );

        List<Message> messages =
                GeminiChatGateway.buildMessages(
                        history,
                        "New question");

        assertThat(messages)
                .extracting(Message::getText)
                .containsExactly(
                        "First question",
                        "First answer",
                        "New question"
                );
    }

    @Test
    void shouldIncludeSavedInvestorPreferences() {

        InvestorPreferences preferences =
                new InvestorPreferences(
                        new BigDecimal("100000"),
                        RiskTolerance.LOW,
                        24
                );

        String prompt =
                GeminiChatGateway.buildSystemPrompt(
                        preferences);

        assertThat(prompt)
                .contains("Budget: 100000")
                .contains("Maximum risk: LOW")
                .contains("Maximum lock-in in months: 24")
                .contains("Never guarantee returns");
    }

    @Test
    void shouldNotInventMissingPreferences() {

        InvestorPreferences preferences =
                new InvestorPreferences(
                        null, null, null);

        String prompt =
                GeminiChatGateway.buildSystemPrompt(
                        preferences);

        assertThat(prompt)
                .contains("Budget: Not specified")
                .contains("Maximum risk: Not specified")
                .contains(
                        "Maximum lock-in in months: Not specified");
    }

    private ConversationMessageDto message(
            Long id,
            Role role,
            String content,
            Status status) {

        return new ConversationMessageDto(
                id,
                role,
                content,
                status,
                Instant.now()
        );
    }
}
