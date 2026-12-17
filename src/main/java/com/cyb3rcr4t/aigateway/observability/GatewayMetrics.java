package com.cyb3rcr4t.aigateway.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class GatewayMetrics {

    private final MeterRegistry registry;
    private final Counter hallucinationBlocks;
    private final Counter llmFallbacks;
    private final Timer queryLatency;
    private final AtomicReference<Double> latestEvalRecallAt3 = new AtomicReference<>(1.0);

    public GatewayMetrics(MeterRegistry registry) {
        this.registry = registry;
        this.hallucinationBlocks = Counter.builder("ai_gateway_hallucination_blocks")
                .description("Number of LLM responses blocked by deterministic grounding validation")
                .register(registry);
        this.llmFallbacks = Counter.builder("ai_gateway_llm_fallbacks")
                .description("Number of queries served via Resilience4j deterministic fallback")
                .register(registry);
        this.queryLatency = Timer.builder("ai_gateway_query_latency")
                .description("End-to-end latency of AI query requests")
                .publishPercentiles(0.5, 0.95)
                .register(registry);
        Gauge.builder("ai_gateway_eval_recall_at_3", latestEvalRecallAt3, AtomicReference::get)
                .description("Latest Recall@3 score reported by the evaluation benchmark")
                .register(registry);
    }

    public void recordRequest(String outcome, long latencyMs) {
        Counter.builder("ai_gateway_requests")
                .tag("outcome", outcome)
                .register(registry)
                .increment();
        queryLatency.record(Duration.ofMillis(Math.max(0L, latencyMs)));
    }

    public void recordHallucinationBlock() {
        hallucinationBlocks.increment();
    }

    public void recordLlmFallback() {
        llmFallbacks.increment();
    }

    public void updateEvalRecallAt3(double recall) {
        latestEvalRecallAt3.set(recall);
    }
}
