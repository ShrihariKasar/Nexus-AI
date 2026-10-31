-- Nexus AI: PostgreSQL Initialization
-- Enables vector extension for RAG semantic search and creates databases if needed
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "vector";
