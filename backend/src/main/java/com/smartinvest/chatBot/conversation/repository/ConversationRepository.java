
package com.smartinvest.chatBot.conversation.repository;

import com.smartinvest.chatBot.conversation.entity.Conversation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConversationRepository
        extends JpaRepository<Conversation, UUID> {

    List<Conversation>
    findAllByOrderByUpdatedAtDescIdAsc();
}
