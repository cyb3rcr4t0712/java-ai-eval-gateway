package com.cyb3rcr4t.aigateway.controller;

import com.cyb3rcr4t.aigateway.dto.IngestDocumentRequest;
import com.cyb3rcr4t.aigateway.dto.QueryRequest;
import com.cyb3rcr4t.aigateway.dto.QueryResponse;
import com.cyb3rcr4t.aigateway.persistence.QueryTraceEntity;
import com.cyb3rcr4t.aigateway.persistence.QueryTraceRepository;
import com.cyb3rcr4t.aigateway.rag.HybridRetriever;
import com.cyb3rcr4t.aigateway.rag.PolicyDocument;
import com.cyb3rcr4t.aigateway.rag.PolicyIngestionService;
import com.cyb3rcr4t.aigateway.service.AiQueryService;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/ai")
public class QueryController {

    private final AiQueryService queryService;
    private final PolicyIngestionService ingestionService;
    private final HybridRetriever retriever;
    private final QueryTraceRepository traceRepository;

    public QueryController(
            AiQueryService queryService,
            PolicyIngestionService ingestionService,
            HybridRetriever retriever,
            QueryTraceRepository traceRepository
    ) {
        this.queryService = queryService;
        this.ingestionService = ingestionService;
        this.retriever = retriever;
        this.traceRepository = traceRepository;
    }

    @PostMapping("/query")
    @RateLimiter(name = "aiQuery")
    public QueryResponse query(@Valid @RequestBody QueryRequest request) {
        return queryService.execute(request);
    }

    @PostMapping("/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public PolicyDocument ingestDocument(@Valid @RequestBody IngestDocumentRequest request) {
        PolicyDocument saved = ingestionService.ingest(request);
        retriever.invalidateCache();
        return saved;
    }

    @GetMapping("/traces")
    public List<QueryTraceEntity> recentTraces() {
        return traceRepository.findTop20ByOrderByCreatedAtDesc();
    }
}
