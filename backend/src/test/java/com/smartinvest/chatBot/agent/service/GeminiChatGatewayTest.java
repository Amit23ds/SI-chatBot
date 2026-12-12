
package com.smartinvest.chatBot.agent.service;

import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.smartinvest.chatBot.conversation.dto.ConversationMessageDto;
import com.smartinvest.chatBot.conversation.entity.ConversationMessage.Role;

import org.junit.jupiter.api.Test;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.messages.AssistantMessage;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GeminiChatGatewayTest {

    @Test
    void shouldPreserveChronologicalMessagesAndRoles() {

        List<ConversationMessageDto> history = List.of(
                message(1L, Role.USER,
                        "I have 100000.", null),

                message(2L, Role.ASSISTANT,
                        "What is your risk tolerance?", Status.OK)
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
