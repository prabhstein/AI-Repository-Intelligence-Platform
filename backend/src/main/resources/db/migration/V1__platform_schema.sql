CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE repositories (
    id UUID PRIMARY KEY,
    name TEXT NOT NULL,
    remote_url TEXT NOT NULL UNIQUE,
    default_branch TEXT,
    local_path TEXT NOT NULL,
    status TEXT NOT NULL,
    last_indexed_at TIMESTAMPTZ,
    indexing_started_at TIMESTAMPTZ,
    indexing_finished_at TIMESTAMPTZ,
    indexing_error TEXT,
    repository_bytes BIGINT NOT NULL DEFAULT 0,
    chunk_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE code_chunks (
    id UUID PRIMARY KEY,
    repository_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    file_path TEXT NOT NULL,
    language TEXT NOT NULL,
    start_line INTEGER NOT NULL,
    end_line INTEGER NOT NULL,
    content TEXT NOT NULL,
    content_hash TEXT NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    embedding vector(1536),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_code_chunks_repo ON code_chunks(repository_id);
CREATE INDEX idx_code_chunks_file ON code_chunks(repository_id, file_path);
CREATE UNIQUE INDEX idx_code_chunks_hash ON code_chunks(repository_id, file_path, content_hash);
CREATE INDEX idx_code_chunks_embedding ON code_chunks USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);

CREATE TABLE architecture_components (
    id UUID PRIMARY KEY,
    repository_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    file_path TEXT NOT NULL,
    component_type TEXT NOT NULL,
    name TEXT NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_architecture_repo ON architecture_components(repository_id);
CREATE INDEX idx_architecture_type ON architecture_components(repository_id, component_type);
