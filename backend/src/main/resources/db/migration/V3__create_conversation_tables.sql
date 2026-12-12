
CREATE TABLE conversations (
    id UUID PRIMARY KEY,

    title VARCHAR(255) NOT NULL
        DEFAULT 'New Conversation',

    created_at TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP
);


CREATE TABLE conversation_messages (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    conversation_id UUID NOT NULL,

    role VARCHAR(20) NOT NULL,

    content TEXT NOT NULL,

    status VARCHAR(20),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_message_conversation
        FOREIGN KEY (conversation_id)
        REFERENCES conversations(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_message_role
        CHECK (role IN ('USER', 'ASSISTANT')),

    CONSTRAINT chk_message_content
        CHECK (LENGTH(TRIM(content)) > 0),

    CONSTRAINT chk_message_status
        CHECK (
            (role = 'USER' AND status IS NULL)
            OR
            (
                role = 'ASSISTANT'
                AND status IS NOT NULL
                AND status IN (
                    'OK',
                    'BLOCKED',
                    'FALLBACK',
                    'UNAVAILABLE'
                )
            )
        )
);


CREATE TABLE investor_preferences (
    conversation_id UUID PRIMARY KEY,

    budget NUMERIC(19, 2),

    max_risk VARCHAR(20),

    max_lock_in_months INTEGER,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_preferences_conversation
        FOREIGN KEY (conversation_id)
        REFERENCES conversations(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_preference_budget
        CHECK (budget > 0),

    CONSTRAINT chk_preference_risk
        CHECK (max_risk IN ('LOW', 'MEDIUM', 'HIGH')),

    CONSTRAINT chk_preference_lock_in
        CHECK (max_lock_in_months >= 0)
);


CREATE INDEX idx_messages_conversation_id
    ON conversation_messages (conversation_id, id);


CREATE INDEX idx_conversations_updated_at
    ON conversations (updated_at DESC, id);
