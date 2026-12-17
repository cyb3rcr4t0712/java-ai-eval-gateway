package com.cyb3rcr4t.aigateway.guardrails;

public class PromptInjectionException extends RuntimeException {

    public PromptInjectionException(String message) {
        super(message);
    }
}
