package com.cyb3rcr4t.aigateway;

import com.cyb3rcr4t.aigateway.guardrails.ResponseValidator;
import com.cyb3rcr4t.aigateway.rag.PolicyDocument;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseValidatorTest {

    private final ResponseValidator validator = new ResponseValidator();

    private final List<PolicyDocument> docs = List.of(
            new PolicyDocument(
                    "POL-TAX-194C",
                    "Contractor TDS Withholding (Section 194C)",
                    "tax",
                    List.of("tds", "194c"),
                    "Section 194C attracts 1% TDS for individuals and 2% TDS for companies above Rs. 30,000."
            )
    );

    @Test
    void acceptsGroundedAnswerWithValidCitationAndNumbers() {
        ResponseValidator.ValidationResult result = validator.validate(
                "Per [POL-TAX-194C], Section 194C requires 1% TDS for individuals and 2% for companies above Rs. 30,000.",
                docs
        );

        assertThat(result.grounded()).isTrue();
        assertThat(result.violations()).isEmpty();
    }

    @Test
    void blocksFabricatedPolicyIdAndHallucinatedRate() {
        ResponseValidator.ValidationResult result = validator.validate(
                "Per [POL-FAKE-999], contractor TDS is 18% on all invoices.",
                docs
        );

        assertThat(result.grounded()).isFalse();
        assertThat(result.violations())
                .anyMatch(v -> v.contains("POL-FAKE-999"))
                .anyMatch(v -> v.contains("18%"));
    }
}
