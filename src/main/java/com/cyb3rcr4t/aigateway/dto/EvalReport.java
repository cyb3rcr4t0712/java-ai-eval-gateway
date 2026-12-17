package com.cyb3rcr4t.aigateway.dto;

import java.time.Instant;
import java.util.List;

public record EvalReport(
        int totalRetrievalCases,
        int passedRetrievalCases,
        double recallAt3,
        double injectionBlockRate,
        double hallucinationLeakRate,
        double p50LatencyMs,
        double p95LatencyMs,
        List<CaseResult> caseResults,
        Instant evaluatedAt
) {
    public record CaseResult(
            String query,
            String expectedPolicyId,
            List<String> retrievedPolicyIds,
            boolean hitAt3,
            double latencyMs
    ) {}
}
