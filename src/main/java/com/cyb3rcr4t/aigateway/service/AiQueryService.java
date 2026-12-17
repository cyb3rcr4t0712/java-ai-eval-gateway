package com.cyb3rcr4t.aigateway.service;

import com.cyb3rcr4t.aigateway.dto.Citation;
import com.cyb3rcr4t.aigateway.dto.QueryRequest;
import com.cyb3rcr4t.aigateway.dto.QueryResponse;
import com.cyb3rcr4t.aigateway.guardrails.InputSanitizer;
import com.cyb3rcr4t.aigateway.guardrails.ResponseValidator;
import com.cyb3rcr4t.aigateway.llm.LlmClient;
import com.cyb3rcr4t.aigateway.observability.GatewayMetrics;
import com.cyb3rcr4t.aigateway.observability.TraceIdFilter;
import com.cyb3rcr4t.aigateway.persistence.QueryTraceEntity;
import com.cyb3rcr4t.aigateway.persistence.QueryTraceRepository;
import com.cyb3rcr4t.aigateway.rag.HybridRetriever;
import com.cyb3rcr4t.aigateway.rag.PolicyDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class AiQueryService {

    private static final Logger log = LoggerFactory.getLogger(AiQueryService.class);

    private final InputSanitizer sanitizer;
    private final HybridRetriever retriever;
    private final LlmClient llmClient;
    private final ResponseValidator validator;
    private final GatewayMetrics metrics;
    private final QueryTraceRepository traceRepository;
    private final int defaultTopK;

    public AiQueryService(
            InputSanitizer sanitizer,
            HybridRetriever retriever,
            LlmClient llmClient,
            ResponseValidator validator,
            GatewayMetrics metrics,
            QueryTraceRepository traceRepository,
            @Value("${gateway.default-top-k:3}") int defaultTopK
    ) {
        this.sanitizer = sanitizer;
        this.retriever = retriever;
        this.llmClient = llmClient;
        this.validator = validator;
        this.metrics = metrics;
        this.traceRepository = traceRepository;
        this.defaultTopK = defaultTopK;
    }

    public QueryResponse execute(QueryRequest request) {
        long startNanos = System.nanoTime();
        String traceId = MDC.get(TraceIdFilter.MDC_TRACE_ID);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString();
        }

        InputSanitizer.SanitizedInput sanitized = sanitizer.sanitize(request.query());
        int k = request.resolvedTopK(defaultTopK);
        List<HybridRetriever.ScoredDocument> hits = retriever.retrieve(sanitized.text(), k);

        List<Citation> citations = hits.stream()
                .map(hit -> new Citation(
                        hit.document().id(),
                        hit.document().title(),
                        hit.score(),
                        hit.document().content()
                ))
                .toList();

        if (hits.isEmpty()) {
            long latencyMs = elapsedMs(startNanos);
            metrics.recordRequest("no_context", latencyMs);
            persistTrace(traceId, sanitized, false, false, false, 0, latencyMs, "none");
            return new QueryResponse(
                    traceId,
                    "Insufficient policy evidence to answer this request.",
                    List.of(),
                    sanitized.text(),
                    sanitized.piiRedacted(),
                    false,
                    false,
                    false,
                    "none",
                    latencyMs
            );
        }

        List<PolicyDocument> docs = hits.stream().map(HybridRetriever.ScoredDocument::document).toList();
        LlmClient.LlmCompletion completion = llmClient.complete(sanitized.text(), docs);
        if (completion.fallbackUsed()) {
            metrics.recordLlmFallback();
        }

        ResponseValidator.ValidationResult validation = validator.validate(completion.content(), docs);
        boolean hallucinationBlocked = !validation.grounded();
        String finalAnswer = completion.content();

        if (hallucinationBlocked) {
            log.warn("Blocked ungrounded LLM output for traceId={}: {}", traceId, validation.violations());
            metrics.recordHallucinationBlock();
            PolicyDocument top = docs.get(0);
            finalAnswer = "Grounded policy excerpt [" + top.id() + "]: " + top.content();
        }

        long latencyMs = elapsedMs(startNanos);
        String outcome = hallucinationBlocked
                ? "hallucination_blocked"
                : (completion.fallbackUsed() ? "llm_fallback" : "success");
        metrics.recordRequest(outcome, latencyMs);

        persistTrace(
                traceId,
                sanitized,
                true,
                hallucinationBlocked,
                completion.fallbackUsed(),
                citations.size(),
                latencyMs,
                completion.model()
        );

        return new QueryResponse(
                traceId,
                finalAnswer,
                citations,
                sanitized.text(),
                sanitized.piiRedacted(),
                true,
                hallucinationBlocked,
                completion.fallbackUsed(),
                completion.model(),
                latencyMs
        );
    }

    private void persistTrace(
            String traceId,
            InputSanitizer.SanitizedInput sanitized,
            boolean grounded,
            boolean hallucinationBlocked,
            boolean fallbackUsed,
            int citationCount,
            long latencyMs,
            String model
    ) {
        traceRepository.save(new QueryTraceEntity(
                traceId,
                sanitized.text(),
                sanitized.piiRedacted(),
                grounded,
                hallucinationBlocked,
                fallbackUsed,
                citationCount,
                latencyMs,
                model
        ));
    }

    private long elapsedMs(long startNanos) {
        return Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
    }
}
