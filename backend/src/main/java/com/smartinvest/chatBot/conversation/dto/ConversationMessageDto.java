
package com.smartinvest.chatBot.conversation.dto;

import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.smartinvest.chatBot.conversation.entity.ConversationMessage;
import com.smartinvest.chatBot.conversation.entity.ConversationMessage.Role;

import java.time.Instant;

public record ConversationMessageDto(
        Long id,
        Role role,
        String content,
        Status status,
        Instant createdAt
) {

    public static ConversationMessageDto from(
            ConversationMessage message) {

        return new ConversationMessageDto(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getStatus(),
                message.getCreatedAt()
        );
    }
}
