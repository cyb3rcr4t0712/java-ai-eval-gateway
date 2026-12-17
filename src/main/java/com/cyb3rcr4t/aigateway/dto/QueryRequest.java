package com.cyb3rcr4t.aigateway.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QueryRequest(
        @NotBlank(message = "query must not be blank")
        @Size(max = 1000, message = "query must not exceed 1000 characters")
        String query,

        @Min(value = 1, message = "topK must be at least 1")
        @Max(value = 5, message = "topK must not exceed 5")
        Integer topK
) {
    public int resolvedTopK(int defaultTopK) {
        return topK == null ? defaultTopK : topK;
    }
}
