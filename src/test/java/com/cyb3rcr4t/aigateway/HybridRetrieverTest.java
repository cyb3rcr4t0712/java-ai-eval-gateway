package com.cyb3rcr4t.aigateway;

import com.cyb3rcr4t.aigateway.rag.HybridRetriever;
import com.cyb3rcr4t.aigateway.rag.PolicyCorpus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HybridRetrieverTest {

    private HybridRetriever retriever;

    @BeforeEach
    void setUp() {
        retriever = new HybridRetriever(new PolicyCorpus());
    }

    @Test
    void ranksSection194CFirstForContractorTdsQuery() {
        List<HybridRetriever.ScoredDocument> results =
                retriever.retrieve("What is the contractor TDS withholding rate under Section 194C?", 3);

        assertThat(results).isNotEmpty();
        assertThat(results.get(0).document().id()).isEqualTo("POL-TAX-194C");
    }

    @Test
    void ranksAuditLockPolicyFirstFor423LockQuery() {
        List<HybridRetriever.ScoredDocument> results =
                retriever.retrieve("When should endpoints return HTTP 423 Locked during an AuditTask?", 3);

        assertThat(results).isNotEmpty();
        assertThat(results.get(0).document().id()).isEqualTo("POL-AUD-LOCK");
    }

    @Test
    void returnsEmptyListForUnrelatedTokens() {
        List<HybridRetriever.ScoredDocument> results = retriever.retrieve("quantum banana telescope", 3);
        assertThat(results).isEmpty();
    }
}
