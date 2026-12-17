package com.cyb3rcr4t.aigateway.controller;

import com.cyb3rcr4t.aigateway.dto.EvalReport;
import com.cyb3rcr4t.aigateway.dto.IngestDocumentRequest;
import com.cyb3rcr4t.aigateway.dto.QueryRequest;
import com.cyb3rcr4t.aigateway.dto.QueryResponse;
import com.cyb3rcr4t.aigateway.persistence.QueryTraceEntity;
import com.cyb3rcr4t.aigateway.persistence.QueryTraceRepository;
import com.cyb3rcr4t.aigateway.rag.HybridRetriever;
import com.cyb3rcr4t.aigateway.rag.PolicyDocument;
import com.cyb3rcr4t.aigateway.rag.PolicyIngestionService;
import com.cyb3rcr4t.aigateway.service.AiQueryService;
import com.cyb3rcr4t.aigateway.service.EvaluationService;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "AI Evaluation Gateway", description = "Grounded RAG query, document ingestion, audit traces, and benchmark evaluation endpoints")
public class QueryController {

    private final AiQueryService queryService;
    private final PolicyIngestionService ingestionService;
    private final HybridRetriever retriever;
    private final QueryTraceRepository traceRepository;
    private final EvaluationService evaluationService;

    public QueryController(
            AiQueryService queryService,
            PolicyIngestionService ingestionService,
            HybridRetriever retriever,
            QueryTraceRepository traceRepository,
            EvaluationService evaluationService
    ) {
        this.queryService = queryService;
        this.ingestionService = ingestionService;
        this.retriever = retriever;
        this.traceRepository = traceRepository;
        this.evaluationService = evaluationService;
    }

    @PostMapping("/query")
    @RateLimiter(name = "aiQuery")
    @Operation(summary = "Execute a grounded RAG query with PII masking, Resilience4j LLM calls, and numeric/citation validation")
    public QueryResponse query(@Valid @RequestBody QueryRequest request) {
        return queryService.execute(request);
    }

    @PostMapping("/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ingest a policy chunk into JPA storage and invalidate the retrieval index snapshot")
    public PolicyDocument ingestDocument(@Valid @RequestBody IngestDocumentRequest request) {
        PolicyDocument saved = ingestionService.ingest(request);
        retriever.invalidateCache();
        return saved;
    }

    @GetMapping("/traces")
    @Operation(summary = "List the 20 most recent persisted query execution traces")
    public List<QueryTraceEntity> recentTraces() {
        return traceRepository.findTop20ByOrderByCreatedAtDesc();
    }

    @PostMapping("/eval")
    @Operation(summary = "Run the golden retrieval, prompt-injection, and hallucination benchmark suite")
    public EvalReport runEvaluation() {
        return evaluationService.runBenchmark();
    }
}
