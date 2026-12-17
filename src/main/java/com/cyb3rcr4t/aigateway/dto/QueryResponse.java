package com.cyb3rcr4t.aigateway.dto;

import java.util.List;

public record QueryResponse(
        String answer,
        List<Citation> citations,
        String sanitizedQuery,
        boolean piiRedacted,
        long latencyMs
) {}
