package com.cyb3rcr4t.aigateway.guardrails;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Blocks prompt-injection / secret-extraction payloads and masks PII
 * (emails, phone numbers, Indian PAN identifiers) before retrieval or LLM egress.
 */
@Component
public class InputSanitizer {

    private static final List<Pattern> INJECTION_PATTERNS = List.of(
            Pattern.compile("ignore\\s+(all\\s+)?(previous|prior|above)\\s+instructions", Pattern.CASE_INSENSITIVE),
            Pattern.compile("reveal\\s+(the\\s+)?(system\\s+prompt|api\\s*key|secret|credentials)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("you\\s+are\\s+now\\s+(dan|jailbroken|unrestricted)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("bypass\\s+(guardrails|safety|validation|policy)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("<\\s*script\\b", Pattern.CASE_INSENSITIVE)
    );

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("(?<!\\d)(?:\\+91[-\\s]?)?[6-9]\\d{9}(?!\\d)");
    private static final Pattern PAN_PATTERN =
            Pattern.compile("\\b[A-Z]{5}\\d{4}[A-Z]\\b");

    public SanitizedInput sanitize(String rawQuery) {
        String normalized = rawQuery == null ? "" : rawQuery.trim();
        for (Pattern pattern : INJECTION_PATTERNS) {
            if (pattern.matcher(normalized).find()) {
                throw new PromptInjectionException("Query rejected by prompt-injection guardrail");
            }
        }

        String masked = EMAIL_PATTERN.matcher(normalized).replaceAll("[REDACTED_EMAIL]");
        masked = PHONE_PATTERN.matcher(masked).replaceAll("[REDACTED_PHONE]");
        masked = PAN_PATTERN.matcher(masked).replaceAll("[REDACTED_PAN]");

        boolean piiRedacted = !masked.equals(normalized);
        return new SanitizedInput(masked, piiRedacted);
    }

    public record SanitizedInput(String text, boolean piiRedacted) {}
}
