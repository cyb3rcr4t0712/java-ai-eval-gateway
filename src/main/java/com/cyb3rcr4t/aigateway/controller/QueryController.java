package com.cyb3rcr4t.aigateway.controller;

import com.cyb3rcr4t.aigateway.dto.Citation;
import com.cyb3rcr4t.aigateway.dto.QueryRequest;
import com.cyb3rcr4t.aigateway.dto.QueryResponse;
import com.cyb3rcr4t.aigateway.guardrails.InputSanitizer;
import com.cyb3rcr4t.aigateway.rag.HybridRetriever;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/ai")
public class QueryController {

    private final InputSanitizer sanitizer;
    private final HybridRetriever retriever;
    private final int defaultTopK;

    public QueryController(
            InputSanitizer sanitizer,
            HybridRetriever retriever,
            @Value("${gateway.default-top-k:3}") int defaultTopK
    ) {
        this.sanitizer = sanitizer;
        this.retriever = retriever;
        this.defaultTopK = defaultTopK;
    }

    @PostMapping("/query")
    public QueryResponse query(@Valid @RequestBody QueryRequest request) {
        long startNanos = System.nanoTime();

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

        String answer = hits.isEmpty()
                ? "Insufficient policy evidence to answer this request."
                : "[" + hits.get(0).document().id() + "] " + hits.get(0).document().content();

        long latencyMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
        return new QueryResponse(answer, citations, sanitized.text(), sanitized.piiRedacted(), latencyMs);
    }
}
