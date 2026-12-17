package com.cyb3rcr4t.aigateway.guardrails;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Enforces a pre-parser request body size cap (default 32KB) to block JSON memory-DoS payloads.
 */
@Component
public class PayloadSizeFilter extends OncePerRequestFilter {

    private final long maxPayloadBytes;

    public PayloadSizeFilter(@Value("${gateway.max-payload-bytes:32768}") long maxPayloadBytes) {
        this.maxPayloadBytes = maxPayloadBytes;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        long contentLength = request.getContentLengthLong();
        if (contentLength > maxPayloadBytes) {
            response.setStatus(HttpStatus.PAYLOAD_TOO_LARGE.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"code\":\"PAYLOAD_TOO_LARGE\",\"message\":\"Request body exceeds "
                            + maxPayloadBytes + " byte limit\"}"
            );
            return;
        }
        filterChain.doFilter(request, response);
    }
}
