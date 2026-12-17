package com.cyb3rcr4t.aigateway.dto;

import java.time.Instant;

public record ApiError(
        String code,
        String message,
        Instant timestamp
) {
    public static ApiError of(String code, String message) {
        return new ApiError(code, message, Instant.now());
    }
}
