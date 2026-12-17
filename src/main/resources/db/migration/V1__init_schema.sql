CREATE TABLE policy_chunks (
    id VARCHAR(64) PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(64) NOT NULL,
    tags_csv VARCHAR(512) NOT NULL,
    content VARCHAR(4000) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_policy_chunks_category ON policy_chunks (category);

CREATE TABLE query_traces (
    trace_id VARCHAR(64) PRIMARY KEY,
    sanitized_query VARCHAR(1000) NOT NULL,
    pii_redacted BOOLEAN NOT NULL,
    grounded BOOLEAN NOT NULL,
    hallucination_blocked BOOLEAN NOT NULL,
    fallback_used BOOLEAN NOT NULL,
    citation_count INTEGER NOT NULL,
    latency_ms BIGINT NOT NULL,
    model VARCHAR(64) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_query_traces_created_at ON query_traces (created_at DESC);
