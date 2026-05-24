-- ─────────────────────────────────────────────────────────────────────────
--  AI E-Commerce Platform — Database Initialization
--  Creates all databases + enables pgvector extension for AI service
-- ─────────────────────────────────────────────────────────────────────────

-- Create individual databases per microservice
CREATE DATABASE user_db;
CREATE DATABASE product_db;
CREATE DATABASE order_db;
CREATE DATABASE payment_db;
CREATE DATABASE inventory_db;
CREATE DATABASE notification_db;
CREATE DATABASE ai_ecommerce_db;

-- Enable pgvector in the AI service database (required for embeddings)
\c ai_ecommerce_db;
CREATE EXTENSION IF NOT EXISTS vector;

-- Create the vector store table used by Spring AI PgVectorStore
CREATE TABLE IF NOT EXISTS vector_store (
    id          UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    content     TEXT,
    metadata    JSON,
    embedding   vector(768)   -- nomic-embed-text uses 768 dimensions
);

CREATE INDEX IF NOT EXISTS vector_store_embedding_idx
    ON vector_store USING ivfflat (embedding vector_cosine_ops)
    WITH (lists = 100);

-- Enable pgvector in product_db too (for product search utilities)
\c product_db;
CREATE EXTENSION IF NOT EXISTS vector;

\c ecommerce;
CREATE EXTENSION IF NOT EXISTS vector;
