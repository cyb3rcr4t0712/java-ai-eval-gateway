package com.cyb3rcr4t.aigateway;

import com.cyb3rcr4t.aigateway.dto.EvalReport;
import com.cyb3rcr4t.aigateway.service.EvaluationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class GoldenEvalBenchmarkTest {

    @Autowired
    private EvaluationService evaluationService;

    @Test
    void achieves100PercentRecallAt3AndZeroHallucinationLeak() {
        EvalReport report = evaluationService.runBenchmark();

        assertThat(report.totalRetrievalCases()).isEqualTo(6);
        assertThat(report.recallAt3()).isEqualTo(1.0);
        assertThat(report.injectionBlockRate()).isEqualTo(1.0);
        assertThat(report.hallucinationLeakRate()).isEqualTo(0.0);
    }
}
