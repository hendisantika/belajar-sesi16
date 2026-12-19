-- =====================================================================
-- Infrastruktur Spring AI yang dikelola Flyway (initialize-schema dimatikan di aplikasi):
--  1. vector_store : knowledge base RAG (SOP, kebijakan akuntansi) - pgvector, dimensi 768 (nomic-embed-text)
--  2. SPRING_AI_CHAT_MEMORY : riwayat percakapan asisten SOP per user (JdbcChatMemoryRepository)
-- =====================================================================
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE vector_store
(
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    content   TEXT,
    -- metadata wajib berisi company_id (filter retrieval anti kebocoran lintas tenant) & source (sitasi)
    metadata  JSONB,
    embedding VECTOR(768)
);

CREATE INDEX idx_vector_store_embedding ON vector_store USING hnsw (embedding vector_cosine_ops);
CREATE INDEX idx_vector_store_company ON vector_store ((metadata ->> 'company_id'));

CREATE TABLE spring_ai_chat_memory
(
    conversation_id VARCHAR(36) NOT NULL,
    content         TEXT        NOT NULL,
    type            VARCHAR(10) NOT NULL CHECK (type IN ('USER', 'ASSISTANT', 'SYSTEM', 'TOOL')),
    "timestamp"     TIMESTAMP   NOT NULL,
    sequence_id     BIGINT      NOT NULL
);

CREATE INDEX spring_ai_chat_memory_conversation_id_timestamp_idx
    ON spring_ai_chat_memory (conversation_id, "timestamp");
CREATE INDEX spring_ai_chat_memory_conversation_id_sequence_id_idx
    ON spring_ai_chat_memory (conversation_id, sequence_id);
