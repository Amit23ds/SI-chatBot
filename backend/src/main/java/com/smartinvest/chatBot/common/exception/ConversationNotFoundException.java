
package com.smartinvest.chatBot.common.exception;

import java.util.UUID;

public class ConversationNotFoundException
        extends RuntimeException {

    public ConversationNotFoundException(UUID id) {

        super("Conversation not found: " + id);
    }
}
