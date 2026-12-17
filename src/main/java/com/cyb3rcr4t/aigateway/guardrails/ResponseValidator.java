package com.cyb3rcr4t.aigateway.guardrails;

import com.cyb3rcr4t.aigateway.rag.PolicyDocument;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class ResponseValidator {

    private static final Pattern POLICY_ID_PATTERN = Pattern.compile("\\bPOL-[A-Z0-9-]+\\b");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\b\\d+(?:,\\d{2,3})*(?:\\.\\d+)?%?(?!\\w)");

    public ValidationResult validate(String answer, List<PolicyDocument> retrievedDocs) {
        if (answer == null || answer.isBlank() || retrievedDocs.isEmpty()) {
            return new ValidationResult(false, List.of("Empty answer or no retrieved policy context"));
        }

        Set<String> allowedIds = retrievedDocs.stream()
                .map(PolicyDocument::id)
                .collect(Collectors.toSet());

        String combinedContext = retrievedDocs.stream()
                .map(d -> d.id() + " " + d.title() + " " + d.content())
                .collect(Collectors.joining(" "));

        Set<String> allowedNumbers = extractNormalizedNumbers(combinedContext);
        List<String> violations = new ArrayList<>();

        Matcher idMatcher = POLICY_ID_PATTERN.matcher(answer);
        while (idMatcher.find()) {
            String citedId = idMatcher.group();
            if (!allowedIds.contains(citedId)) {
                violations.add("Unknown policy citation: " + citedId);
            }
        }

        Set<String> answerNumbers = extractNormalizedNumbers(answer);
        for (String num : answerNumbers) {
            if (!allowedNumbers.contains(num)) {
                violations.add("Ungrounded numeric claim: " + num);
            }
        }

        return new ValidationResult(violations.isEmpty(), violations);
    }

    private Set<String> extractNormalizedNumbers(String text) {
        Set<String> numbers = new HashSet<>();
        Matcher matcher = NUMBER_PATTERN.matcher(text);
        while (matcher.find()) {
            numbers.add(matcher.group().replace(",", ""));
        }
        return numbers;
    }

    public record ValidationResult(boolean grounded, List<String> violations) {}
}
