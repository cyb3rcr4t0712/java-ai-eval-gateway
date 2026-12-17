package com.cyb3rcr4t.aigateway.dto;

public record Citation(
        String policyId,
        String title,
        double score,
        String excerpt
) {}
