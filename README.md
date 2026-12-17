# java-ai-eval-gateway

Enterprise **Java 17 + Spring Boot 3.4** AI/RAG microservice featuring **Flyway SQL migrations + Spring Data JPA (PostgreSQL / H2)**, **BM25 + Jaccard + RRF hybrid retrieval**, a real **Spring `RestClient` LLM client**, **Resilience4j** (`@CircuitBreaker`, `@Retry`, `@RateLimiter`), **deterministic citation & numeric response validation**, **Micrometer + Prometheus** observability, **OpenAPI 3 / Swagger UI**, **WireMock** HTTP integration tests, and a live **golden evaluation API + CI gate**.

## Architecture

1. **Ingress Guardrails (`PayloadSizeFilter`, `TraceIdFilter`, `InputSanitizer`):**
   - Stream-bounded `32KB` body cap (`HTTP 413`) blocking both `Content-Length` and chunked JSON memory-DoS payloads before Jackson deserialization.
   - `X-Trace-Id` correlation header + SLF4J MDC logging.
   - Prompt-injection / XSS blocking (`HTTP 400`) and PII redaction (email, Indian phone, PAN) before retrieval or LLM egress.
2. **Flyway-Migrated JPA Corpus & Cached Hybrid Retrieval (`PolicyIngestionService`, `HybridRetriever`):**
   - Schema managed by Flyway (`db/migration/V1__init_schema.sql`) with `spring.jpa.hibernate.ddl-auto: validate`.
   - Seeds Markdown policies from `src/main/resources/policies/*.md` into `policy_chunks` on startup and exposes `POST /v1/ai/documents` for live ingestion.
   - Uses a lock-free `volatile` immutable index snapshot fusing BM25 lexical scoring and token-set Jaccard overlap via Reciprocal Rank Fusion (RRF), invalidated on ingestion.
3. **Resilient LLM Client & Deterministic Response Validation (`LlmClient`, `ResponseValidator`):**
   - Calls any OpenAI-compatible / Ollama / Bedrock-gateway `/v1/chat/completions` endpoint via Spring `RestClient` (`LLM_BASE_URL`, `LLM_API_KEY`, `LLM_MODEL`).
   - Protected by Resilience4j `@Retry` (exponential backoff on 5xx, 429, and network timeouts) and `@CircuitBreaker` with deterministic grounded fallback.
   - Programmatically verifies every cited policy ID and every numeric/percentage claim against retrieved chunks to block hallucinated figures.
4. **Live Evaluation Pipeline, OpenAPI & Observability (`EvaluationService`, `GatewayMetrics`, `QueryTraceRepository`):**
   - Exposes `POST /v1/ai/eval` returning `recallAt3`, `injectionBlockRate`, `hallucinationLeakRate`, `p50LatencyMs`, and `p95LatencyMs`, publishing `ai_gateway_eval_recall_at_3` to Prometheus.
   - Persists every query trace (`trace_id`, `grounded`, `hallucination_blocked`, `fallback_used`, `latency_ms`) in `query_traces` (`GET /v1/ai/traces`).
   - Exposes Prometheus metrics at `/actuator/prometheus` and interactive Swagger UI at `/swagger-ui.html`.

## Endpoints

| Method | Path | Description |
| :--- | :--- | :--- |
| `POST` | `/v1/ai/query` | Sanitize, retrieve, invoke LLM, validate grounding, persist trace |
| `POST` | `/v1/ai/documents` | Dynamically ingest a new policy chunk into JPA storage |
| `GET` | `/v1/ai/traces` | Inspect the 20 most recent persisted query traces |
| `POST` | `/v1/ai/eval` | Run golden retrieval, injection, and hallucination benchmark suite |
| `GET` | `/swagger-ui.html` | Interactive OpenAPI 3 documentation |
| `GET` | `/actuator/health` | Service health check |
| `GET` | `/actuator/prometheus` | Prometheus scrape endpoint |

## Quick Start

```bash
# Run unit, WireMock integration, Flyway schema validation, and golden eval tests (zero API cost)
./gradlew test

# Run full stack (App + PostgreSQL 16 + Prometheus)
docker compose up --build
```
