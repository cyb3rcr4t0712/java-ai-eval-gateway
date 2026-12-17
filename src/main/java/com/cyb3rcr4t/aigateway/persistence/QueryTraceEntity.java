package com.cyb3rcr4t.aigateway.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "query_traces")
public class QueryTraceEntity {

    @Id
    @Column(length = 64)
    private String traceId;

    @Column(nullable = false, length = 1000)
    private String sanitizedQuery;

    @Column(nullable = false)
    private boolean piiRedacted;

    @Column(nullable = false)
    private boolean grounded;

    @Column(nullable = false)
    private boolean hallucinationBlocked;

    @Column(nullable = false)
    private boolean fallbackUsed;

    @Column(nullable = false)
    private int citationCount;

    @Column(nullable = false)
    private long latencyMs;

    @Column(nullable = false, length = 64)
    private String model;

    @Column(nullable = false)
    private Instant createdAt;

    protected QueryTraceEntity() {}

    public QueryTraceEntity(
            String traceId,
            String sanitizedQuery,
            boolean piiRedacted,
            boolean grounded,
            boolean hallucinationBlocked,
            boolean fallbackUsed,
            int citationCount,
            long latencyMs,
            String model
    ) {
        this.traceId = traceId;
        this.sanitizedQuery = sanitizedQuery;
        this.piiRedacted = piiRedacted;
        this.grounded = grounded;
        this.hallucinationBlocked = hallucinationBlocked;
        this.fallbackUsed = fallbackUsed;
        this.citationCount = citationCount;
        this.latencyMs = latencyMs;
        this.model = model;
        this.createdAt = Instant.now();
    }

    public String getTraceId() { return traceId; }
    public String getSanitizedQuery() { return sanitizedQuery; }
    public boolean isPiiRedacted() { return piiRedacted; }
    public boolean isGrounded() { return grounded; }
    public boolean isHallucinationBlocked() { return hallucinationBlocked; }
    public boolean isFallbackUsed() { return fallbackUsed; }
    public int getCitationCount() { return citationCount; }
    public long getLatencyMs() { return latencyMs; }
    public String getModel() { return model; }
    public Instant getCreatedAt() { return createdAt; }
}
