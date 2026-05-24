-- AI Assistant Service — Schema
-- Run against ai_ecommerce_db

CREATE TABLE IF NOT EXISTS ai_chat_sessions (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       VARCHAR(255) NOT NULL,
    session_name  VARCHAR(255),
    session_type  VARCHAR(50) DEFAULT 'GENERAL',
    context_data  TEXT,
    is_active     BOOLEAN DEFAULT TRUE,
    created_at    TIMESTAMP DEFAULT NOW(),
    updated_at    TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_chat_sessions_user ON ai_chat_sessions(user_id);
CREATE INDEX idx_chat_sessions_active ON ai_chat_sessions(is_active);

CREATE TABLE IF NOT EXISTS ai_chat_messages (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id       UUID NOT NULL REFERENCES ai_chat_sessions(id) ON DELETE CASCADE,
    role             VARCHAR(20) NOT NULL,    -- USER, ASSISTANT, SYSTEM
    content          TEXT NOT NULL,
    token_count      INTEGER,
    model_used       VARCHAR(100),
    response_time_ms BIGINT,
    metadata         TEXT,
    created_at       TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_chat_messages_session ON ai_chat_messages(session_id);
CREATE INDEX idx_chat_messages_created ON ai_chat_messages(created_at DESC);

CREATE TABLE IF NOT EXISTS ai_product_recommendations (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             VARCHAR(255) NOT NULL,
    product_id          VARCHAR(255) NOT NULL,
    product_name        VARCHAR(500),
    relevance_score     DECIMAL(5,4),
    recommendation_type VARCHAR(50),
    reason              TEXT,
    session_id          VARCHAR(255),
    is_clicked          BOOLEAN DEFAULT FALSE,
    is_purchased        BOOLEAN DEFAULT FALSE,
    created_at          TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_recommendations_user ON ai_product_recommendations(user_id);
CREATE INDEX idx_recommendations_product ON ai_product_recommendations(product_id);
CREATE INDEX idx_recommendations_score ON ai_product_recommendations(relevance_score DESC);
