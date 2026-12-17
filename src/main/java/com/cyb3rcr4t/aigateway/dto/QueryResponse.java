package com.cyb3rcr4t.aigateway.dto;

import java.util.List;

public record QueryResponse(
        String traceId,
        String answer,
        List<Citation> citations,
        String sanitizedQuery,
        boolean piiRedacted,
        boolean grounded,
        boolean hallucinationBlocked,
        boolean fallbackUsed,
        String model,
        long latencyMs
) {}
