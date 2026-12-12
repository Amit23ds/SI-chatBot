
package com.smartinvest.chatBot.conversation.repository;

import com.smartinvest.chatBot.conversation.entity.ConversationMessage;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConversationMessageRepository
        extends JpaRepository<ConversationMessage, Long> {

    List<ConversationMessage>
    findByConversationIdOrderByIdAsc(
            UUID conversationId);

    List<ConversationMessage>
    findTop20ByConversationIdOrderByIdDesc(
            UUID conversationId);

    long countByConversationId(
            UUID conversationId);
}
