# java-ai-eval-gateway

Enterprise **Java 17 + Spring Boot 3.4** AI/RAG microservice featuring **Spring Data JPA (PostgreSQL / H2)**, **BM25 + Jaccard + RRF hybrid retrieval**, a real **Spring `RestClient` LLM client**, **Resilience4j** (`@CircuitBreaker`, `@Retry`, `@RateLimiter`), **deterministic citation & numeric response validation**, **Micrometer + Prometheus** observability, **WireMock** HTTP integration tests, and a **JUnit 5 golden evaluation gate**.

## Architecture

1. **Ingress Guardrails (`PayloadSizeFilter`, `TraceIdFilter`, `InputSanitizer`):**
   - Pre-parser `32KB` body cap (`HTTP 413`) blocking JSON memory-DoS before Jackson deserialization.
   - `X-Trace-Id` correlation header + SLF4J MDC logging.
   - Prompt-injection / XSS blocking (`HTTP 400`) and PII redaction (email, Indian phone, PAN) before retrieval or LLM egress.
2. **JPA-Backed Policy Corpus & Hybrid Retrieval (`PolicyIngestionService`, `HybridRetriever`):**
   - Seeds Markdown policies from `src/main/resources/policies/*.md` into `policy_chunks` on startup and exposes `POST /v1/ai/documents` for live ingestion.
   - Fuses BM25 lexical scoring and token-set Jaccard overlap via Reciprocal Rank Fusion (RRF).
3. **Resilient LLM Client & Deterministic Response Validation (`LlmClient`, `ResponseValidator`):**
   - Calls any OpenAI-compatible / Ollama / Bedrock-gateway `/v1/chat/completions` endpoint via Spring `RestClient` (`LLM_BASE_URL`, `LLM_API_KEY`, `LLM_MODEL`).
   - Protected by Resilience4j `@Retry` (exponential backoff) and `@CircuitBreaker` with deterministic grounded fallback when upstream fails.
   - Programmatically verifies every cited policy ID and every numeric/percentage claim against retrieved chunks to block hallucinated figures.
4. **Observability & Audit Traces (`GatewayMetrics`, `QueryTraceRepository`):**
   - Persists every query trace (`trace_id`, `grounded`, `hallucination_blocked`, `fallback_used`, `latency_ms`) in `query_traces` (`GET /v1/ai/traces`).
   - Exposes Prometheus metrics at `/actuator/prometheus` (`ai_gateway_requests_total`, `ai_gateway_hallucination_blocks_total`, `ai_gateway_llm_fallbacks_total`, `ai_gateway_query_latency`).

## Endpoints

| Method | Path | Description |
| :--- | :--- | :--- |
| `POST` | `/v1/ai/query` | Sanitize, retrieve, invoke LLM, validate grounding, persist trace |
| `POST` | `/v1/ai/documents` | Dynamically ingest a new policy chunk into JPA storage |
| `GET` | `/v1/ai/traces` | Inspect the 20 most recent persisted query traces |
| `GET` | `/actuator/health` | Service health check |
| `GET` | `/actuator/prometheus` | Prometheus scrape endpoint |

## Quick Start

```bash
# Run unit, WireMock integration, and golden eval tests (zero API cost)
./gradlew test

# Run full stack (App + PostgreSQL 16 + Prometheus)
docker compose up --build
```
